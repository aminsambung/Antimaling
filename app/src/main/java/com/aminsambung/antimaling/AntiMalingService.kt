package com.aminsambung.antimaling

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.SmsManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.android.gms.location.LocationServices
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AntiMalingService : LifecycleService() {

    private var penerimaCharger: BroadcastReceiver? = null

    companion object {
        private const val ID_NOTIF = 1001
        private const val ID_CHANNEL = "anti_maling_channel"
        private const val AKSI_MULAI = "AKSI_MULAI"
        private const val AKSI_TES = "AKSI_TES"

        fun mulai(context: Context) {
            val intent = Intent(context, AntiMalingService::class.java).setAction(AKSI_MULAI)
            ContextCompat.startForegroundService(context, intent)
        }

        fun tesSekarang(context: Context) {
            val intent = Intent(context, AntiMalingService::class.java).setAction(AKSI_TES)
            ContextCompat.startForegroundService(context, intent)
        }

        fun hentikan(context: Context) {
            context.stopService(Intent(context, AntiMalingService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        buatChannelNotifikasi()
        startForeground(ID_NOTIF, buatNotifikasi("Proteksi aktif, memantau charger..."))
        daftarkanPenerimaCharger()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == AKSI_TES) {
            jalankanTangkapDanKirim()
        }
        return START_STICKY
    }

    private fun daftarkanPenerimaCharger() {
        penerimaCharger = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_POWER_CONNECTED) {
                    jalankanTangkapDanKirim()
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
        ContextCompat.registerReceiver(
            this, penerimaCharger, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun jalankanTangkapDanKirim() {
        val pengaturan = Pengaturan.ambil(this)
        if (!pengaturan.proteksiAktif) return

        if (sedangDiWifiRumah(pengaturan.ssidRumah)) {
            return // HP di rumah, tidak perlu kirim laporan
        }

        ambilFoto { fileFoto ->
            ambilLokasi { teksLokasi ->
                kirimLaporan(pengaturan, fileFoto, teksLokasi)
            }
        }
    }

    private fun sedangDiWifiRumah(ssidRumah: String): Boolean {
        if (ssidRumah.isBlank()) return false
        return try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ssidSaatIni = wifiManager.connectionInfo?.ssid?.replace("\"", "") ?: ""
            ssidSaatIni.equals(ssidRumah, ignoreCase = true)
        } catch (e: Exception) {
            false
        }
    }

    private fun ambilFoto(onSelesai: (File) -> Unit) {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val cameraProvider = providerFuture.get()
                val imageCapture = ImageCapture.Builder().build()
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_FRONT_CAMERA, imageCapture
                )

                val namaFile = "tangkap_" +
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date()) + ".jpg"
                val file = File(cacheDir, namaFile)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(this),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            cameraProvider.unbindAll()
                            onSelesai(file)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            cameraProvider.unbindAll()
                            // Gagal ambil foto, tetap lanjut kirim tanpa foto
                            onSelesai(file)
                        }
                    }
                )
            } catch (e: Exception) {
                // Kamera gagal dibuka sama sekali
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun ambilLokasi(onSelesai: (String) -> Unit) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(this)
            client.lastLocation
                .addOnSuccessListener { lokasi ->
                    if (lokasi != null) {
                        val tautan = "https://maps.google.com/?q=${lokasi.latitude},${lokasi.longitude}"
                        onSelesai(tautan)
                    } else {
                        onSelesai("Lokasi tidak tersedia")
                    }
                }
                .addOnFailureListener {
                    onSelesai("Lokasi gagal diambil")
                }
        } catch (e: SecurityException) {
            onSelesai("Izin lokasi belum diberikan")
        }
    }

    private fun kirimLaporan(pengaturan: Pengaturan, fileFoto: File?, teksLokasi: String) {
        Thread {
            // Kirim email dengan lampiran foto
            if (pengaturan.emailTujuan.isNotBlank() && pengaturan.emailPengirim.isNotBlank()) {
                try {
                    EmailSender.kirim(
                        emailPengirim = pengaturan.emailPengirim,
                        appPassword = pengaturan.appPassword,
                        emailTujuan = pengaturan.emailTujuan,
                        subjek = "Peringatan: HP Anda sedang dicolok charger",
                        isi = "HP Anda terdeteksi dicolok ke charger di luar WiFi rumah.\n\nLokasi: $teksLokasi",
                        lampiran = fileFoto
                    )
                } catch (e: Exception) {
                    // Gagal kirim email, lanjut coba SMS
                }
            }

            // Kirim SMS ke nomor tepercaya
            if (pengaturan.nomorSms.isNotBlank()) {
                try {
                    val smsManager = SmsManager.getDefault()
                    val pesan = "Anti Maling: HP dicolok charger di luar rumah. Lokasi: $teksLokasi"
                    val bagian = smsManager.divideMessage(pesan)
                    smsManager.sendMultipartTextMessage(
                        pengaturan.nomorSms, null, bagian, null, null
                    )
                } catch (e: Exception) {
                    // Gagal kirim SMS
                }
            }
        }.start()
    }

    private fun buatChannelNotifikasi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                ID_CHANNEL, "Proteksi Anti Maling", NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buatNotifikasi(teks: String): android.app.Notification {
        val intentBuka = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intentBuka, PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, ID_CHANNEL)
            .setContentTitle("Anti Maling")
            .setContentText(teks)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        penerimaCharger?.let { unregisterReceiver(it) }
    }
}

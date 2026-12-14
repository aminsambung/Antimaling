package com.aminsambung.antimaling

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var etEmailPengirim: EditText
    private lateinit var etAppPassword: EditText
    private lateinit var etEmailTujuan: EditText
    private lateinit var etNomorSms: EditText
    private lateinit var etSsidRumah: EditText
    private lateinit var switchAktif: Switch
    private lateinit var tvStatus: TextView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        val semuaDiizinkan = hasil.values.all { it }
        if (!semuaDiizinkan) {
            Toast.makeText(
                this,
                "Beberapa izin ditolak. Proteksi butuh izin kamera, lokasi, dan SMS.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etEmailPengirim = findViewById(R.id.etEmailPengirim)
        etAppPassword = findViewById(R.id.etAppPassword)
        etEmailTujuan = findViewById(R.id.etEmailTujuan)
        etNomorSms = findViewById(R.id.etNomorSms)
        etSsidRumah = findViewById(R.id.etSsidRumah)
        switchAktif = findViewById(R.id.switchAktif)
        tvStatus = findViewById(R.id.tvStatus)

        muatPengaturan()
        mintaIzin()

        findViewById<Button>(R.id.btnSimpan).setOnClickListener { simpanPengaturan() }
        findViewById<Button>(R.id.btnTes).setOnClickListener { tesKirimSekarang() }
        findViewById<Button>(R.id.btnBaterai).setOnClickListener { mintaBebasBaterai() }
    }

    private fun mintaIzin() {
        val daftarIzin = mutableListOf(
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.SEND_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            daftarIzin.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(daftarIzin.toTypedArray())
    }

    private fun mintaBebasBaterai() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            intent.data = Uri.parse("package:$packageName")
            startActivity(intent)
        } else {
            Toast.makeText(this, "Sudah bebas optimasi baterai", Toast.LENGTH_SHORT).show()
        }
    }

    private fun muatPengaturan() {
        val prefs = Pengaturan.ambil(this)
        etEmailPengirim.setText(prefs.emailPengirim)
        etAppPassword.setText(prefs.appPassword)
        etEmailTujuan.setText(prefs.emailTujuan)
        etNomorSms.setText(prefs.nomorSms)
        etSsidRumah.setText(prefs.ssidRumah)
        switchAktif.isChecked = prefs.proteksiAktif
    }

    private fun simpanPengaturan() {
        val data = Pengaturan(
            emailPengirim = etEmailPengirim.text.toString().trim(),
            appPassword = etAppPassword.text.toString().trim(),
            emailTujuan = etEmailTujuan.text.toString().trim(),
            nomorSms = etNomorSms.text.toString().trim(),
            ssidRumah = etSsidRumah.text.toString().trim(),
            proteksiAktif = switchAktif.isChecked
        )

        if (data.proteksiAktif && (data.emailPengirim.isEmpty() || data.appPassword.isEmpty())) {
            Toast.makeText(this, "Isi email pengirim dan app password dulu", Toast.LENGTH_SHORT).show()
            return
        }

        Pengaturan.simpan(this, data)

        if (data.proteksiAktif) {
            AntiMalingService.mulai(this)
            tvStatus.text = "Status: proteksi aktif, berjalan di latar belakang."
        } else {
            AntiMalingService.hentikan(this)
            tvStatus.text = "Status: proteksi dimatikan."
        }
        Toast.makeText(this, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
    }

    private fun tesKirimSekarang() {
        simpanPengaturan()
        AntiMalingService.tesSekarang(this)
        tvStatus.text = "Mengambil foto dan lokasi untuk tes..."
    }
}

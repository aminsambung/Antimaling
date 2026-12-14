# Anti Maling (Android)

App yang diam-diam memotret wajah pemegang HP dan mengirim foto + lokasi ke
email dan SMS setiap kali HP dicolok ke charger di luar jaringan WiFi rumah.

## Cara build

1. Buka Android Studio (versi 2024.1 / Koala ke atas disarankan).
2. **File > Open**, pilih folder `AntiMaling` ini.
3. Tunggu proses **Gradle Sync**. Kalau diminta membuat Gradle wrapper,
   pilih **OK** / biarkan Android Studio membuatkannya otomatis — wrapper
   jar sengaja tidak disertakan karena ini file biner.
4. Sambungkan HP Android via USB (aktifkan USB debugging) atau pakai
   emulator, lalu klik **Run**.

## Menyiapkan email pengirim

1. App mengirim email lewat akun **Gmail**, jadi butuh "App Password",
   bukan password Gmail biasa.
2. Di akun Gmail: aktifkan **Verifikasi 2 Langkah**, lalu buka
   `myaccount.google.com/apppasswords` dan buat App Password baru
   (pilih kategori "Mail").
3. Masukkan 16 karakter App Password itu di kolom **App Password** pada app.
4. Sarannya, pakai akun Gmail baru khusus untuk ini, bukan email utamamu,
   supaya kalau App Password bocor dampaknya kecil.

## Izin yang perlu diaktifkan

Saat pertama buka app, app meminta izin **Kamera**, **Lokasi**, dan **SMS**.
Semua harus diizinkan (pilih "Saat menggunakan app" atau "Selalu" untuk
lokasi) supaya proteksi berjalan. Tekan juga tombol **Minta Izin Bebas
Optimasi Baterai**, supaya Android tidak mematikan service ini di latar
belakang.

## Soal WhatsApp

Android (sama seperti iPhone) tidak mengizinkan app pihak ketiga mengirim
pesan WhatsApp sepenuhnya otomatis tanpa WhatsApp Business API berbayar.
Karena itu app ini memakai **SMS biasa** untuk kirim ke orang tepercaya,
yang bisa benar-benar otomatis lewat `SmsManager`. Kalau SIM card tidak
punya pulsa, SMS tidak akan terkirim — pastikan ada pulsa aktif.

## Batasan

- Butuh HP dengan kamera depan dan sudah pernah dibuka sekali sejak dinyalakan.
- Kalau maling langsung mematikan HP sebelum charger terhubung, tidak ada
  yang terkirim.
- App ini bukan pengganti fitur **Find My Device** bawaan Android — aktifkan
  juga itu lewat Pengaturan > Keamanan.
- Jangan pasang app ini di HP orang lain tanpa izin mereka; memata-matai
  tanpa persetujuan melanggar privasi dan bisa kena UU ITE.
- Nama paket masih `com.aminsambung.antimaling` dan nama app "Anti Maling" —
  bilang saja kalau mau diganti.

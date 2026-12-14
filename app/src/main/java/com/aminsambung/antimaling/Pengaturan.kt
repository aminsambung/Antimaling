package com.aminsambung.antimaling

import android.content.Context

data class Pengaturan(
    val emailPengirim: String = "",
    val appPassword: String = "",
    val emailTujuan: String = "",
    val nomorSms: String = "",
    val ssidRumah: String = "",
    val proteksiAktif: Boolean = false
) {
    companion object {
        private const val NAMA_PREFS = "anti_maling_prefs"

        fun ambil(context: Context): Pengaturan {
            val sp = context.getSharedPreferences(NAMA_PREFS, Context.MODE_PRIVATE)
            return Pengaturan(
                emailPengirim = sp.getString("email_pengirim", "") ?: "",
                appPassword = sp.getString("app_password", "") ?: "",
                emailTujuan = sp.getString("email_tujuan", "") ?: "",
                nomorSms = sp.getString("nomor_sms", "") ?: "",
                ssidRumah = sp.getString("ssid_rumah", "") ?: "",
                proteksiAktif = sp.getBoolean("proteksi_aktif", false)
            )
        }

        fun simpan(context: Context, data: Pengaturan) {
            val sp = context.getSharedPreferences(NAMA_PREFS, Context.MODE_PRIVATE)
            sp.edit()
                .putString("email_pengirim", data.emailPengirim)
                .putString("app_password", data.appPassword)
                .putString("email_tujuan", data.emailTujuan)
                .putString("nomor_sms", data.nomorSms)
                .putString("ssid_rumah", data.ssidRumah)
                .putBoolean("proteksi_aktif", data.proteksiAktif)
                .apply()
        }
    }
}

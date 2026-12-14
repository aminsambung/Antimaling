package com.aminsambung.antimaling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pengaturan = Pengaturan.ambil(context)
            if (pengaturan.proteksiAktif) {
                AntiMalingService.mulai(context)
            }
        }
    }
}

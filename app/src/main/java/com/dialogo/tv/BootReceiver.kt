package com.dialogo.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && Prefs.enabled(context)) {
            try {
                context.startForegroundService(Intent(context, AudioBoostService::class.java))
            } catch (t: Throwable) {
                Log.w("DialogoTV", "No se pudo arrancar al iniciar", t)
            }
        }
    }
}

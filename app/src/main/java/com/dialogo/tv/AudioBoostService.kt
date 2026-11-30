package com.dialogo.tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.IBinder
import android.util.Log

/**
 * Aplica efectos de audio a la mezcla global (sesión 0):
 *  - Ecualizador que realza la zona de la voz (1-4 kHz) y recorta graves.
 *  - LoudnessEnhancer para subir el volumen general.
 *  - Compresor + limitador opcional (modo noche).
 */
class AudioBoostService : Service() {

    private var eq: Equalizer? = null
    private var loud: LoudnessEnhancer? = null
    private var dyn: DynamicsProcessing? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        applyEffects()
        return START_STICKY
    }

    override fun onDestroy() {
        releaseEffects()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Diálogo TV", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, CHANNEL)
            .setContentTitle("Diálogo TV activo")
            .setContentText("Reforzando voces y volumen")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    }

    private fun releaseEffects() {
        try { eq?.release() } catch (_: Throwable) {}
        try { loud?.release() } catch (_: Throwable) {}
        try { dyn?.release() } catch (_: Throwable) {}
        eq = null; loud = null; dyn = null
    }

    private fun applyEffects() {
        releaseEffects()
        val voice = Prefs.voice(this)
        val gain = Prefs.gain(this)
        val night = Prefs.night(this)

        // Ecualizador de voz
        try {
            val e = Equalizer(0, 0)
            val range = e.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()
            val boost = (minOf(maxLevel, 1200) * voice / 100f)
            val cut = (minOf(-minLevel, 600) * voice / 100f)
            for (b in 0 until e.numberOfBands) {
                val hz = e.getCenterFreq(b.toShort()) / 1000
                val level = when {
                    hz < 200 -> -cut
                    hz < 500 -> 0f
                    hz < 1000 -> boost * 0.5f
                    hz < 4500 -> boost
                    hz < 8000 -> boost * 0.4f
                    else -> 0f
                }
                e.setBandLevel(b.toShort(), level.toInt().coerceIn(minLevel, maxLevel).toShort())
            }
            e.setEnabled(true)
            eq = e
        } catch (t: Throwable) {
            Log.w(TAG, "Ecualizador no disponible", t)
        }

        // Volumen general
        try {
            val l = LoudnessEnhancer(0)
            l.setTargetGain(gain * 20) // hasta 2000 mB (20 dB)
            l.setEnabled(true)
            loud = l
        } catch (t: Throwable) {
            Log.w(TAG, "LoudnessEnhancer no disponible", t)
        }

        // Modo noche: compresor + limitador
        if (night) {
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2, false, 0, true, 1, false, 0, true
                ).build()
                val d = DynamicsProcessing(0, 0, config)
                val band = d.getMbcBandByChannelIndex(0, 0)
                band.setEnabled(true)
                band.setCutoffFrequency(20000f)
                band.setAttackTime(10f)
                band.setReleaseTime(150f)
                band.setRatio(3f)
                band.setThreshold(-40f)
                band.setKneeWidth(0f)
                band.setNoiseGateThreshold(-90f)
                band.setExpanderRatio(1f)
                band.setPreGain(0f)
                band.setPostGain(6f)
                d.setMbcBandAllChannelsTo(0, band)

                val limiter = d.getLimiterByChannelIndex(0)
                limiter.setEnabled(true)
                limiter.setLinkGroup(1)
                limiter.setAttackTime(1f)
                limiter.setReleaseTime(60f)
                limiter.setRatio(10f)
                limiter.setThreshold(-2f)
                limiter.setPostGain(0f)
                d.setLimiterAllChannelsTo(limiter)

                d.setEnabled(true)
                dyn = d
            } catch (t: Throwable) {
                Log.w(TAG, "DynamicsProcessing no disponible", t)
            }
        }
    }

    companion object {
        private const val TAG = "DialogoTV"
        private const val CHANNEL = "dialogo_tv"
    }
}

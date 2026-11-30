package com.dialogo.tv

import android.content.Context

object Prefs {
    private const val FILE = "dialogo"

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(c: Context) = sp(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("enabled", v).apply()

    /** Refuerzo de voces, 0..100 */
    fun voice(c: Context) = sp(c).getInt("voice", 60)
    fun setVoice(c: Context, v: Int) = sp(c).edit().putInt("voice", v).apply()

    /** Volumen extra, 0..100 */
    fun gain(c: Context) = sp(c).getInt("gain", 50)
    fun setGain(c: Context, v: Int) = sp(c).edit().putInt("gain", v).apply()

    /** Modo noche: comprime la dinámica para igualar voces y efectos */
    fun night(c: Context) = sp(c).getBoolean("night", false)
    fun setNight(c: Context, v: Boolean) = sp(c).edit().putBoolean("night", v).apply()
}

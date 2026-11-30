package com.dialogo.tv

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var voiceLabel: TextView
    private lateinit var gainLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1B2A49"))
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(64), dp(16), dp(64), dp(32))
        }

        root.addView(text("Diálogo TV", 34f, bold = true))
        root.addView(text("Refuerza Netflix, Prime Video y todo el sistema. Por Manuel Real.", 18f))

        val power = toggle("Activar", Prefs.enabled(this)) { on ->
            Prefs.setEnabled(this, on)
            refreshService()
        }
        root.addView(power)

        voiceLabel = text("", 22f)
        root.addView(voiceLabel)
        root.addView(seek(Prefs.voice(this)) { v ->
            Prefs.setVoice(this, v)
            updateLabels()
            refreshService()
        })

        gainLabel = text("", 22f)
        root.addView(gainLabel)
        root.addView(seek(Prefs.gain(this)) { v ->
            Prefs.setGain(this, v)
            updateLabels()
            refreshService()
        })

        root.addView(text("Modo noche: baja las explosiones y sube las voces flojas", 16f))
        root.addView(toggle("Modo noche", Prefs.night(this)) { on ->
            Prefs.setNight(this, on)
            refreshService()
        })

        root.addView(
            text(
                "Si no notas cambio: en los ajustes de sonido de la tele pon la salida " +
                    "digital en PCM y desactiva Dolby/Passthrough, y en Netflix elige audio estéreo.",
                16f
            )
        )

        // Con scroll: si la pantalla es pequeña, el mando baja hasta el último botón
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#1B2A49"))
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
        updateLabels()
        power.requestFocus()
    }

    private fun updateLabels() {
        voiceLabel.text = "Refuerzo de voces: ${Prefs.voice(this)}%"
        gainLabel.text = "Volumen extra: ${Prefs.gain(this)}%"
    }

    private fun refreshService() {
        val intent = Intent(this, AudioBoostService::class.java)
        if (Prefs.enabled(this)) {
            startForegroundService(intent)
        } else {
            stopService(intent)
        }
    }

    /** Botón grande con el texto ACTIVADO / DESACTIVADO, fácil de ver y de usar con el mando. */
    private fun toggle(label: String, initial: Boolean, onChange: (Boolean) -> Unit): Button {
        var state = initial
        val b = Button(this)
        b.textSize = 22f
        b.setTextColor(Color.WHITE)
        b.setAllCaps(false)
        b.isFocusable = true
        b.setPadding(dp(16), dp(8), dp(16), dp(8))
        b.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) }

        fun refresh() {
            b.text = if (state) "$label: ACTIVADO" else "$label: DESACTIVADO"
            val bg = GradientDrawable()
            bg.cornerRadius = dp(12).toFloat()
            bg.setColor(Color.parseColor(if (state) "#2E7D32" else "#455A64"))
            if (b.isFocused) bg.setStroke(dp(4), Color.WHITE)
            b.background = bg
        }

        b.setOnClickListener {
            state = !state
            refresh()
            onChange(state)
        }
        b.setOnFocusChangeListener { _, _ -> refresh() }
        refresh()
        return b
    }

    private fun seek(initial: Int, onChange: (Int) -> Unit) = SeekBar(this).apply {
        max = 100
        progress = initial
        keyProgressIncrement = 5
        setPadding(dp(16), dp(8), dp(16), dp(8))
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) onChange(p)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun text(t: String, size: Float, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(Color.WHITE)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(16), dp(6), dp(16), dp(6))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

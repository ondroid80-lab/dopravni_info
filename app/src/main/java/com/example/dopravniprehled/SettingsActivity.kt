package com.example.dopravniprehled

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.ComponentActivity

/** Obrazovka Nastavení: adresy domova a práce a čas ranní notifikace. */
class SettingsActivity : ComponentActivity() {

    private lateinit var homeInput: EditText
    private lateinit var workInput: EditText
    private lateinit var timePicker: TimePicker
    private lateinit var status: TextView
    private lateinit var saveButton: Button
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = applicationContext

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        col.addView(label("Domov (adresa)"))
        homeInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "např. Vodičkova 1, Praha"
            setText(Prefs.homeAddress(ctx))
        }
        col.addView(homeInput)

        col.addView(label("Práce (adresa)"))
        workInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "např. Pobřežní 3, Praha"
            setText(Prefs.workAddress(ctx))
        }
        col.addView(workInput)

        col.addView(label("Čas ranní notifikace"))
        timePicker = TimePicker(this).apply {
            setIs24HourView(true)
            hour = Prefs.hour(ctx)
            minute = Prefs.minute(ctx)
        }
        col.addView(timePicker)

        saveButton = Button(this).apply { text = "Uložit" }
        col.addView(saveButton)

        status = TextView(this).apply { textSize = 14f }
        col.addView(status)

        setContentView(ScrollView(this).apply {
            addView(col, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        })

        saveButton.setOnClickListener { save() }
    }

    private fun label(text: String) = TextView(this).apply {
        textSize = 16f
        setPadding(0, 32, 0, 8)
        this.text = text
    }

    private fun save() {
        val home = homeInput.text.toString().trim()
        val work = workInput.text.toString().trim()
        if (home.isEmpty() || work.isEmpty()) {
            status.text = "Vyplň obě adresy."
            return
        }
        val hour = timePicker.hour
        val minute = timePicker.minute
        val appCtx = applicationContext

        status.text = "Hledám adresy…"
        saveButton.isEnabled = false

        Thread {
            try {
                val homeP = Api.geocode(home, BuildConfig.TOMTOM_KEY)
                val workP = Api.geocode(work, BuildConfig.TOMTOM_KEY)
                Prefs.save(appCtx, home, homeP, work, workP, hour, minute)
                TrafficWorker.schedule(appCtx)
                mainHandler.post {
                    status.text = "Uloženo."
                    saveButton.isEnabled = true
                    finish()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    status.text = "Chyba: ${e.message}"
                    saveButton.isEnabled = true
                }
            }
        }.start()
    }
}

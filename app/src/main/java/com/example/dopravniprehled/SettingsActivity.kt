package com.example.dopravniprehled

import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.ComponentActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/** Obrazovka Nastavení: adresy domova a práce a čas ranní notifikace. */
class SettingsActivity : ComponentActivity() {

    private lateinit var homeEdit: TextInputEditText
    private lateinit var workEdit: TextInputEditText
    private lateinit var timePicker: TimePicker
    private lateinit var status: TextView
    private lateinit var saveButton: MaterialButton
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = applicationContext
        val green = Ui.color(this, R.color.green_primary)
        val greenSoft = Ui.color(this, R.color.green_soft)
        val blue = Ui.color(this, R.color.blue_info)
        val blueSoft = Ui.color(this, R.color.blue_soft)
        val orange = Ui.color(this, R.color.orange_accent)

        val col = Ui.column(this)
        col.addView(Ui.text(this, "Nastavení ⚙️", 28f, bold = true))
        col.addView(Ui.text(this, "Adresy si najdeme na mapě, nic dalšího nepotřebuju.", 15f))

        // Domov
        homeEdit = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setText(Prefs.homeAddress(ctx))
        }
        col.addView(addressCard("🏠 Domov", "Adresa domova", homeEdit, blue, blueSoft))

        // Práce
        workEdit = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setText(Prefs.workAddress(ctx))
        }
        col.addView(addressCard("💼 Práce", "Adresa práce", workEdit, blue, blueSoft))

        // Čas
        timePicker = TimePicker(this).apply {
            setIs24HourView(true)
            hour = Prefs.hour(ctx)
            minute = Prefs.minute(ctx)
        }
        val timeCol = Ui.inner(this)
        timeCol.addView(Ui.text(this, "⏰ Kdy připomenout", 14f, bold = true, color = green))
        timeCol.addView(timePicker)
        col.addView(Ui.card(this, greenSoft).apply { addView(timeCol) })

        saveButton = MaterialButton(this).apply {
            text = "💾 Uložit"
            cornerRadius = Ui.dp(this@SettingsActivity, 24)
            backgroundTintList = ColorStateList.valueOf(green)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { save() }
        }
        col.addView(saveButton)

        status = Ui.text(this, "", 14f, color = orange)
        col.addView(status)

        setContentView(ScrollView(this).apply { addView(col) })
    }

    private fun addressCard(
        title: String,
        hint: String,
        edit: TextInputEditText,
        accent: Int,
        bg: Int
    ): MaterialCardView {
        val col = Ui.inner(this)
        col.addView(Ui.text(this, title, 14f, bold = true, color = accent))
        val layout = TextInputLayout(this).apply {
            this.hint = hint
            addView(edit)
        }
        col.addView(layout)
        return Ui.card(this, bg).apply { addView(col) }
    }

    private fun save() {
        val home = homeEdit.text?.toString()?.trim().orEmpty()
        val work = workEdit.text?.toString()?.trim().orEmpty()
        if (home.isEmpty() || work.isEmpty()) {
            status.text = "Vyplň obě adresy, ať to můžu spočítat. 🙂"
            return
        }
        val hour = timePicker.hour
        val minute = timePicker.minute
        val appCtx = applicationContext

        status.text = "Hledám adresy… 🔎"
        saveButton.isEnabled = false

        Thread {
            try {
                val homeP = Api.geocode(home, BuildConfig.TOMTOM_KEY)
                val workP = Api.geocode(work, BuildConfig.TOMTOM_KEY)
                Prefs.save(appCtx, home, homeP, work, workP, hour, minute)
                TrafficWorker.schedule(appCtx)
                mainHandler.post {
                    status.text = "Hotovo, uloženo ✅"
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

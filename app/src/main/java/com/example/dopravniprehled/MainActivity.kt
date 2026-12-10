package com.example.dopravniprehled

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var content: LinearLayout
    private val mainHandler = Handler(Looper.getMainLooper())

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* povolení se řeší jen při zobrazení notifikace */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        content = Ui.column(this)
        setContentView(ScrollView(this).apply { addView(content) })

        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        if (Prefs.home(this) == null || Prefs.work(this) == null) {
            startActivity(Intent(this, SettingsActivity::class.java))
        } else {
            TrafficWorker.schedule(this)
        }
    }

    override fun onResume() {
        super.onResume()
        loadBriefing()
    }

    private fun loadBriefing() {
        showMessage("Načítám přehled…")
        val ctx = applicationContext
        Thread {
            var briefing: Briefing? = null
            var error: String? = null
            try {
                briefing = Api.briefing(BuildConfig.TOMTOM_KEY, Prefs.home(ctx), Prefs.work(ctx))
            } catch (e: Exception) {
                error = e.message ?: "neznámá chyba"
            }
            val b = briefing
            val err = error
            mainHandler.post { render(b, err) }
        }.start()
    }

    private fun showMessage(text: String) {
        content.removeAllViews()
        addHeader()
        content.addView(Ui.infoCard(this, "Chvilku strpení", text, Ui.color(this, R.color.blue_info)))
    }

    private fun addHeader() {
        content.addView(Ui.text(this, "Dnes na cestě", 28f, bold = true))
        val date = SimpleDateFormat("EEEE d. MMMM", Locale.forLanguageTag("cs-CZ")).format(Date())
        content.addView(Ui.text(this, date.replaceFirstChar { it.uppercase() }, 15f))
    }

    private fun render(b: Briefing?, error: String?) {
        content.removeAllViews()
        addHeader()

        val green = Ui.color(this, R.color.green_primary)
        val orange = Ui.color(this, R.color.orange_accent)
        val blue = Ui.color(this, R.color.blue_info)

        when {
            error != null -> content.addView(Ui.infoCard(this, "Chyba", error, orange))
            b == null -> content.addView(Ui.infoCard(this, "Chyba", "Přehled se nepodařilo načíst.", orange))
            !b.configured -> content.addView(
                Ui.infoCard(this, "Nastavení", "Zadej adresy domova a práce v Nastavení.", blue)
            )
            else -> {
                content.addView(trafficCard(b, green, orange))
                content.addView(weatherCard(b, blue))
                val time = String.format(
                    Locale.US, "%02d:%02d", Prefs.hour(this), Prefs.minute(this)
                )
                content.addView(
                    Ui.infoCard(
                        this,
                        "Trasa a čas",
                        "Domov: ${Prefs.homeAddress(this)}\nPráce: ${Prefs.workAddress(this)}\n" +
                            "Notifikace každý den v $time",
                        blue
                    )
                )
                if (b.errors.isNotEmpty()) {
                    content.addView(Ui.infoCard(this, "Upozornění", b.errors.joinToString("\n"), orange))
                }
            }
        }

        content.addView(buttonRow(blue, green))
    }

    private fun trafficCard(b: Briefing, green: Int, orange: Int): MaterialCardView {
        val accent = if (b.incidentCount == 0) green else orange
        val col = Ui.inner(this)
        col.addView(Ui.text(this, "🚦  PROVOZ", 13f, bold = true, color = accent))
        col.addView(Ui.text(this, b.incidentCount.toString(), 44f, bold = true, color = accent))
        val detail = if (b.incidentCount == 0) {
            "Na trase nejsou žádné incidenty"
        } else {
            "Incidentů na trase\n${b.incidentDetail}"
        }
        col.addView(Ui.text(this, detail, 15f))
        return Ui.card(this, accent).apply { addView(col) }
    }

    private fun weatherCard(b: Briefing, blue: Int): MaterialCardView {
        val col = Ui.inner(this)
        col.addView(Ui.text(this, "🌤  POČASÍ", 13f, bold = true, color = blue))
        val row = Ui.inner(this, vertical = false).apply { setPadding(0, 0, 0, 0) }
        row.addView(weatherBlock("🏠 Doma", b.home, blue))
        row.addView(weatherBlock("💼 Práce", b.work, blue))
        col.addView(row)
        return Ui.card(this, blue).apply { addView(col) }
    }

    private fun weatherBlock(label: String, w: WeatherNow?, blue: Int): LinearLayout {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(Ui.text(this, label, 14f, bold = true))
        if (w == null) {
            col.addView(Ui.text(this, "nedostupné", 15f))
        } else {
            col.addView(
                Ui.text(this, "${w.icon()} ${String.format(Locale.US, "%.0f °C", w.temp)}", 30f, bold = true, color = blue)
            )
            col.addView(Ui.text(this, String.format(Locale.US, "srážky %.1f mm", w.precip), 14f))
            col.addView(Ui.text(this, String.format(Locale.US, "vítr %.0f km/h", w.gust), 14f))
        }
        return col
    }

    private fun buttonRow(blue: Int, green: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, Ui.dp(this@MainActivity, 8), 0, 0)
        }
        val refresh = MaterialButton(this).apply {
            text = "Obnovit"
            backgroundTintList = ColorStateList.valueOf(green)
            setOnClickListener { loadBriefing() }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val settings = MaterialButton(this).apply {
            text = "Nastavení"
            backgroundTintList = ColorStateList.valueOf(blue)
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = Ui.dp(this@MainActivity, 12)
            }
        }
        row.addView(refresh)
        row.addView(settings)
        return row
    }
}

package com.example.dopravniprehled

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Calendar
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
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ui.color(this@MainActivity, R.color.page))
            addView(content)
        }
        setContentView(scroll)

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
        content.addView(
            Ui.infoCard(
                this, "Chvilku strpení", text,
                Ui.color(this, R.color.blue_info), Ui.color(this, R.color.surface)
            )
        )
    }

    /** Pozdrav podle denní doby a dnešní datum. */
    private fun addHeader() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 11 -> "Dobré ráno"
            hour < 18 -> "Dobré odpoledne"
            else -> "Dobrý večer"
        }
        content.addView(Ui.text(this, greeting, 32f, bold = true))
        val date = SimpleDateFormat("EEEE d. MMMM", Locale.forLanguageTag("cs-CZ")).format(Date())
        content.addView(
            Ui.text(
                this, date.replaceFirstChar { it.uppercase() }, 15f,
                color = Ui.color(this, R.color.muted)
            )
        )
        content.addView(Ui.text(this, " ", 8f))
    }

    private fun render(b: Briefing?, error: String?) {
        content.removeAllViews()
        addHeader()

        val orange = Ui.color(this, R.color.orange_accent)
        val green = Ui.color(this, R.color.green_primary)
        val blue = Ui.color(this, R.color.blue_info)
        val surface = Ui.color(this, R.color.surface)
        val muted = Ui.color(this, R.color.muted)

        when {
            error != null -> content.addView(
                Ui.infoCard(this, "Něco se nepovedlo", error, orange, surface)
            )
            b == null -> content.addView(
                Ui.infoCard(this, "Něco se nepovedlo", "Přehled se nepodařilo načíst.", orange, surface)
            )
            !b.configured -> content.addView(
                Ui.infoCard(this, "Nejdřív nastavení", "Zadej adresy domova a práce v Nastavení.", blue, surface)
            )
            else -> {
                val clear = b.incidentCount == 0
                content.addView(
                    Ui.tile(
                        this,
                        label = "Provoz na trase",
                        value = if (clear) "Klid" else "${b.incidentCount} incidentů",
                        sub = if (clear) "Žádné incidenty, jede se v pohodě." else b.incidentDetail,
                        valueColor = if (clear) green else orange,
                        bg = surface,
                        muted = muted
                    )
                )
                content.addView(
                    twoColumns(
                        weatherTile("Doma", b.home, blue, surface, muted),
                        weatherTile("V práci", b.work, blue, surface, muted)
                    )
                )
                val time = String.format(Locale.US, "%02d:%02d", Prefs.hour(this), Prefs.minute(this))
                content.addView(
                    Ui.infoCard(
                        this,
                        "Ranní připomínka",
                        "Každý den v $time\n${Prefs.homeAddress(this)} → ${Prefs.workAddress(this)}",
                        blue, surface
                    )
                )
                if (b.errors.isNotEmpty()) {
                    content.addView(
                        Ui.infoCard(this, "Upozornění", b.errors.joinToString("\n"), orange, surface)
                    )
                }
            }
        }

        content.addView(buttonRow(orange))
    }

    private fun weatherTile(
        label: String,
        w: WeatherNow?,
        accent: Int,
        surface: Int,
        muted: Int
    ): MaterialCardView {
        return if (w == null) {
            Ui.tile(this, label, "—", "nedostupné", muted, surface, muted)
        } else {
            Ui.tile(
                this,
                label = label,
                value = "${w.icon()} ${String.format(Locale.US, "%.0f °C", w.temp)}",
                sub = String.format(Locale.US, "srážky %.1f mm · vítr %.0f km/h", w.precip, w.gust),
                valueColor = accent,
                bg = surface,
                muted = muted
            )
        }
    }

    /** Dvě karty vedle sebe se stejnou šířkou. */
    private fun twoColumns(a: MaterialCardView, b: MaterialCardView): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = Ui.dp(this, 6)
        a.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            bottomMargin = Ui.dp(this@MainActivity, 12)
            marginEnd = gap
        }
        b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            bottomMargin = Ui.dp(this@MainActivity, 12)
            marginStart = gap
        }
        row.addView(a)
        row.addView(b)
        return row
    }

    private fun buttonRow(orange: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, Ui.dp(this@MainActivity, 12), 0, 0)
        }
        val refresh = Ui.pill(this, "Obnovit", fill = null, accent = orange, textOnFill = orange)
        refresh.setOnClickListener { loadBriefing() }
        val settings = Ui.pill(this, "Nastavení", fill = orange, accent = orange, textOnFill = Ui.color(this, R.color.white))
        settings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        settings.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = Ui.dp(this@MainActivity, 12)
        }
        row.addView(refresh)
        row.addView(settings)
        return row
    }
}

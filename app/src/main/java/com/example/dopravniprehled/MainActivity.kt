package com.example.dopravniprehled

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private lateinit var output: TextView
    private val mainHandler = Handler(Looper.getMainLooper())

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* povolení se řeší jen při zobrazení notifikace */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val refresh = Button(this).apply { text = "Obnovit přehled" }
        val settings = Button(this).apply { text = "Nastavení" }
        output = TextView(this).apply {
            textSize = 16f
            text = "Načítám…"
        }
        val scroll = ScrollView(this).apply {
            addView(output, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        root.addView(refresh)
        root.addView(settings)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)

        refresh.setOnClickListener { loadBriefing() }
        settings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        if (Prefs.home(this) == null || Prefs.work(this) == null) {
            // První spuštění: rovnou otevři Nastavení.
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
        output.text = "Načítám…"
        Thread {
            val text = try {
                Api.briefing(BuildConfig.TOMTOM_KEY, Prefs.home(this), Prefs.work(this)).text()
            } catch (e: Exception) {
                "Chyba: ${e.message}"
            }
            mainHandler.post { output.text = text }
        }.start()
    }
}

package com.example.dopravniprehled

import androidx.activity.ComponentActivity
import android.os.Bundle
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.LinearLayout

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
        output = TextView(this).apply {
            textSize = 16f
            text = "Načítám…"
        }
        val scroll = ScrollView(this).apply {
            addView(output, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        root.addView(refresh)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)

        refresh.setOnClickListener { loadBriefing() }

        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        TrafficWorker.schedule(this)
        loadBriefing()
    }

    private fun loadBriefing() {
        output.text = "Načítám…"
        Thread {
            val text = try {
                Api.briefing(BuildConfig.TOMTOM_KEY).text()
            } catch (e: Exception) {
                "Chyba: ${e.message}"
            }
            mainHandler.post { output.text = text }
        }.start()
    }
}

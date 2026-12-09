package com.example.dopravniprehled

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Výsledek jedné kontroly trasy. */
data class Briefing(
    val incidentCount: Int,
    val incidentLine: String,
    val weatherLines: List<String>,
    val errors: List<String>
) {
    fun text(): String = buildString {
        appendLine(incidentLine)
        weatherLines.forEach { appendLine(it) }
        if (errors.isNotEmpty()) appendLine("Chyby: " + errors.joinToString("; "))
    }.trim()
}

object Api {

    private fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IllegalStateException("HTTP $code ${body.take(120)}")
            return body
        } finally {
            conn.disconnect()
        }
    }

    /** Bounding box kolem trasy: západ, jih, východ, sever. */
    private fun bbox(): String {
        val w = minOf(Config.HOME_LON, Config.WORK_LON) - Config.BOX_PAD
        val e = maxOf(Config.HOME_LON, Config.WORK_LON) + Config.BOX_PAD
        val s = minOf(Config.HOME_LAT, Config.WORK_LAT) - Config.BOX_PAD
        val n = maxOf(Config.HOME_LAT, Config.WORK_LAT) + Config.BOX_PAD
        return String.format(Locale.US, "%.4f,%.4f,%.4f,%.4f", w, s, e, n)
    }

    /**
     * TomTom Orbis v2: incidenty v bounding boxu.
     * Odpověď zatím neověřena na živém API, proto je parsování opatrné.
     */
    fun incidents(key: String): Pair<Int, String> {
        val url = "https://api.tomtom.com/maps/orbis/traffic/incidents/details" +
            "?apiVersion=2&bbox=${bbox()}&timeValidity=present"
        val body = get(
            url,
            mapOf(
                "TomTom-Api-Key" to key,
                "Attributes" to "incidents(properties(iconCategory))"
            )
        )
        val arr = JSONObject(body).optJSONArray("incidents")
            ?: return 0 to "Provoz: žádné incidenty na trase"
        val counts = linkedMapOf<String, Int>()
        for (i in 0 until arr.length()) {
            val cat = arr.getJSONObject(i).optJSONObject("properties")
                ?.opt("iconCategory")?.toString() ?: "ostatní"
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        val detail = counts.entries.joinToString(", ") { "kat. ${it.key}: ${it.value}" }
        val line = if (arr.length() == 0) "Provoz: žádné incidenty na trase"
        else "Provoz: ${arr.length()} incidentů ($detail)"
        return arr.length() to line
    }

    /**
     * Aktuální počasí přes Open-Meteo (model vychází z ČHMÚ ALADIN pro ČR,
     * ale jde o třetí stranu). Výstrahy ČHMÚ zatím nejsou zapojené.
     */
    fun weather(label: String, lat: Double, lon: Double): String {
        val url = "https://api.open-meteo.com/v1/forecast" +
            String.format(Locale.US, "?latitude=%.4f&longitude=%.4f", lat, lon) +
            "&current=temperature_2m,precipitation,wind_gusts_10m&timezone=Europe%2FPrague"
        val cur = JSONObject(get(url)).getJSONObject("current")
        return String.format(
            Locale.US,
            "Počasí %s: %.1f °C, srážky %.1f mm, nárazy větru %.0f km/h",
            label,
            cur.getDouble("temperature_2m"),
            cur.getDouble("precipitation"),
            cur.getDouble("wind_gusts_10m")
        )
    }

    /** Složí přehled. Chyba jednoho zdroje nezastaví ostatní. */
    fun briefing(tomtomKey: String): Briefing {
        val errors = mutableListOf<String>()
        var count = 0
        var incidentLine = "Provoz: data nedostupná"

        if (tomtomKey.isBlank()) {
            errors.add("chybí TOMTOM_KEY v ~/.gradle/gradle.properties")
        } else {
            try {
                val (c, line) = incidents(tomtomKey)
                count = c
                incidentLine = line
            } catch (e: Exception) {
                errors.add("TomTom: ${e.message}")
            }
        }

        val weatherLines = mutableListOf<String>()
        try {
            weatherLines.add(weather("doma", Config.HOME_LAT, Config.HOME_LON))
        } catch (e: Exception) {
            errors.add("počasí doma: ${e.message}")
        }
        try {
            weatherLines.add(weather("v práci", Config.WORK_LAT, Config.WORK_LON))
        } catch (e: Exception) {
            errors.add("počasí v práci: ${e.message}")
        }

        return Briefing(count, incidentLine, weatherLines, errors)
    }
}

package com.example.dopravniprehled

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Aktuální počasí v jednom místě. */
data class WeatherNow(val temp: Double, val precip: Double, val gust: Double) {
    fun icon(): String = when {
        precip > 0.0 -> "🌧️"
        gust >= 50.0 -> "💨"
        temp <= 0.0 -> "❄️"
        temp >= 25.0 -> "☀️"
        else -> "⛅"
    }
}

/** Výsledek jedné kontroly trasy. */
data class Briefing(
    val configured: Boolean,
    val incidentCount: Int,
    val incidentDetail: String,
    val home: WeatherNow?,
    val work: WeatherNow?,
    val errors: List<String>
) {
    fun text(): String {
        if (!configured) return "Nejdřív nastav adresy v Nastavení"
        val lines = mutableListOf<String>()
        lines.add(
            if (incidentCount == 0) "Provoz: bez incidentů na trase"
            else "Provoz: $incidentCount incidentů"
        )
        home?.let { lines.add("Doma ${it.icon()} ${fmt("%.0f", it.temp)} °C, srážky ${fmt("%.1f", it.precip)} mm") }
        work?.let { lines.add("V práci ${it.icon()} ${fmt("%.0f", it.temp)} °C, srážky ${fmt("%.1f", it.precip)} mm") }
        if (errors.isNotEmpty()) lines.add("Chyby: " + errors.joinToString("; "))
        return lines.joinToString("\n")
    }

    private fun fmt(pattern: String, v: Double): String = String.format(Locale.US, pattern, v)
}

object Api {

    /** Návrh z našeptávače: text adresy a její souřadnice. */
    data class Suggestion(val label: String, val point: Prefs.Point)

    /** Našeptávač adres v Česku (TomTom Search, typeahead). */
    fun suggest(query: String, key: String): List<Suggestion> {
        if (key.isBlank() || query.length < 3) return emptyList()
        val q = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val url = "https://api.tomtom.com/search/2/search/$q.json" +
            "?key=$key&typeahead=true&limit=5&countrySet=CZ&idxSet=Addr"
        val arr = JSONObject(get(url)).optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<Suggestion>()
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            val label = r.optJSONObject("address")?.optString("freeformAddress").orEmpty()
            val pos = r.optJSONObject("position") ?: continue
            if (label.isNotBlank()) {
                out.add(Suggestion(label, Prefs.Point(pos.getDouble("lat"), pos.getDouble("lon"))))
            }
        }
        return out
    }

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

    /** Převod adresy na souřadnice (TomTom Search, geocode). */
    fun geocode(address: String, key: String): Prefs.Point {
        require(key.isNotBlank()) { "v aplikaci chybí TomTom klíč" }
        val q = URLEncoder.encode(address, "UTF-8").replace("+", "%20")
        val url = "https://api.tomtom.com/search/2/geocode/$q.json" +
            "?key=$key&limit=1&countrySet=CZ"
        val results = JSONObject(get(url)).optJSONArray("results")
        if (results == null || results.length() == 0) {
            throw IllegalStateException("adresa nenalezena: $address")
        }
        val pos = results.getJSONObject(0).getJSONObject("position")
        return Prefs.Point(pos.getDouble("lat"), pos.getDouble("lon"))
    }

    /** Bounding box kolem trasy: západ, jih, východ, sever. */
    private fun bbox(home: Prefs.Point, work: Prefs.Point): String {
        val w = minOf(home.lon, work.lon) - Config.BOX_PAD
        val e = maxOf(home.lon, work.lon) + Config.BOX_PAD
        val s = minOf(home.lat, work.lat) - Config.BOX_PAD
        val n = maxOf(home.lat, work.lat) + Config.BOX_PAD
        return String.format(Locale.US, "%.4f,%.4f,%.4f,%.4f", w, s, e, n)
    }

    /**
     * TomTom Orbis v2: incidenty v bounding boxu.
     * Odpověď zatím neověřena na živém API, proto je parsování opatrné.
     */
    fun incidents(key: String, home: Prefs.Point, work: Prefs.Point): Pair<Int, String> {
        val url = "https://api.tomtom.com/maps/orbis/traffic/incidents/details" +
            "?apiVersion=2&bbox=${bbox(home, work)}&timeValidity=present"
        val body = get(
            url,
            mapOf(
                "TomTom-Api-Key" to key,
                "Attributes" to "incidents(properties(iconCategory))"
            )
        )
        val arr = JSONObject(body).optJSONArray("incidents") ?: return 0 to ""
        val counts = linkedMapOf<String, Int>()
        for (i in 0 until arr.length()) {
            val cat = arr.getJSONObject(i).optJSONObject("properties")
                ?.opt("iconCategory")?.toString() ?: "ostatní"
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        val detail = counts.entries.joinToString(", ") { "kat. ${it.key}: ${it.value}" }
        return arr.length() to detail
    }

    /**
     * Aktuální počasí přes Open-Meteo (model vychází z ČHMÚ ALADIN pro ČR,
     * ale jde o třetí stranu). Výstrahy ČHMÚ zatím nejsou zapojené.
     */
    fun weather(p: Prefs.Point): WeatherNow {
        val url = "https://api.open-meteo.com/v1/forecast" +
            String.format(Locale.US, "?latitude=%.4f&longitude=%.4f", p.lat, p.lon) +
            "&current=temperature_2m,precipitation,wind_gusts_10m&timezone=Europe%2FPrague"
        val cur = JSONObject(get(url)).getJSONObject("current")
        return WeatherNow(
            temp = cur.getDouble("temperature_2m"),
            precip = cur.getDouble("precipitation"),
            gust = cur.getDouble("wind_gusts_10m")
        )
    }

    /** Složí přehled. Chyba jednoho zdroje nezastaví ostatní. */
    fun briefing(tomtomKey: String, home: Prefs.Point?, work: Prefs.Point?): Briefing {
        if (home == null || work == null) {
            return Briefing(false, 0, "", null, null, emptyList())
        }
        val errors = mutableListOf<String>()

        var count = 0
        var detail = ""
        if (tomtomKey.isBlank()) {
            errors.add("v buildu chybí TOMTOM_KEY")
        } else {
            try {
                val (c, d) = incidents(tomtomKey, home, work)
                count = c
                detail = d
            } catch (e: Exception) {
                errors.add("TomTom: ${e.message}")
            }
        }

        val homeWeather = try {
            weather(home)
        } catch (e: Exception) {
            errors.add("počasí doma: ${e.message}")
            null
        }
        val workWeather = try {
            weather(work)
        } catch (e: Exception) {
            errors.add("počasí v práci: ${e.message}")
            null
        }

        return Briefing(true, count, detail, homeWeather, workWeather, errors)
    }
}

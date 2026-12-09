package com.example.dopravniprehled

import android.content.Context

/** Uložené nastavení: adresy, jejich souřadnice a čas notifikace. */
object Prefs {
    private const val FILE = "dopravni_prehled"

    data class Point(val lat: Double, val lon: Double)

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun homeAddress(ctx: Context): String = sp(ctx).getString("home_addr", "") ?: ""
    fun workAddress(ctx: Context): String = sp(ctx).getString("work_addr", "") ?: ""

    fun home(ctx: Context): Point? = point(ctx, "home")
    fun work(ctx: Context): Point? = point(ctx, "work")

    fun hour(ctx: Context): Int = sp(ctx).getInt("hour", Config.DEFAULT_HOUR)
    fun minute(ctx: Context): Int = sp(ctx).getInt("minute", Config.DEFAULT_MINUTE)

    private fun point(ctx: Context, prefix: String): Point? {
        val p = sp(ctx)
        if (!p.contains("${prefix}_lat") || !p.contains("${prefix}_lon")) return null
        return Point(
            p.getFloat("${prefix}_lat", 0f).toDouble(),
            p.getFloat("${prefix}_lon", 0f).toDouble()
        )
    }

    fun save(
        ctx: Context,
        homeAddr: String, home: Point,
        workAddr: String, work: Point,
        hour: Int, minute: Int
    ) {
        sp(ctx).edit()
            .putString("home_addr", homeAddr)
            .putFloat("home_lat", home.lat.toFloat())
            .putFloat("home_lon", home.lon.toFloat())
            .putString("work_addr", workAddr)
            .putFloat("work_lat", work.lat.toFloat())
            .putFloat("work_lon", work.lon.toFloat())
            .putInt("hour", hour)
            .putInt("minute", minute)
            .apply()
    }
}

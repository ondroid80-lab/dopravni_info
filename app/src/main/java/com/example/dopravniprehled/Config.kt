package com.example.dopravniprehled

/**
 * Nastavení trasy. Zadej své souřadnice (domov a práce).
 * Hodnoty níže jsou jen ukázka v Praze, změň je na svoje.
 */
object Config {
    const val HOME_LAT = 50.0755
    const val HOME_LON = 14.4378
    const val WORK_LAT = 50.1109
    const val WORK_LON = 14.4900

    // Rozšíření bounding boxu kolem trasy ve stupních (~5 km).
    const val BOX_PAD = 0.05

    // Čas ranní připomínky (místní čas).
    const val MORNING_HOUR = 6
    const val MORNING_MINUTE = 30
}

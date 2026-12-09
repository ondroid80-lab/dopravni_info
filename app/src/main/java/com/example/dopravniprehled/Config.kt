package com.example.dopravniprehled

/** Výchozí hodnoty. Adresy a čas se nastavují v aplikaci (obrazovka Nastavení). */
object Config {
    // Rozšíření bounding boxu kolem trasy ve stupních (~5 km).
    const val BOX_PAD = 0.05

    // Výchozí čas ranní připomínky, pokud uživatel nic nenastaví.
    const val DEFAULT_HOUR = 6
    const val DEFAULT_MINUTE = 30
}

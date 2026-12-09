package com.gasolineras.app.domain.util

import java.util.Locale

/** Locale for decimal numbers on screen (1,500 in Spanish, 1.500 in English). Set by the activity. */
object NumberLocale {
    val SPANISH: Locale = Locale("es", "ES")

    @Volatile
    var current: Locale = SPANISH
}

package com.aroa.app.domain.model.enums

import java.util.Locale

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F");

    companion object {
        fun defaultForCurrentLocale(): TemperatureUnit {
            val country = Locale.getDefault().country.uppercase()
            // Countries that officially use Fahrenheit: US, Bahamas, Belize, Cayman Islands, Liberia, Palau
            return if (country in setOf("US", "BS", "BZ", "KY", "LR", "PW")) {
                FAHRENHEIT
            } else {
                CELSIUS
            }
        }
    }
}

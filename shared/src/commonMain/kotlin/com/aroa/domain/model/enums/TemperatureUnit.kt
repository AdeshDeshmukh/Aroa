package com.aroa.domain.model.enums

import com.aroa.util.getCurrentCountryCode

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F");

    companion object {
        fun defaultForCurrentLocale(): TemperatureUnit {
            val country = getCurrentCountryCode()
            // Countries that officially use Fahrenheit: US, Bahamas, Belize, Cayman Islands, Liberia, Palau
            return if (country in setOf("US", "BS", "BZ", "KY", "LR", "PW")) {
                FAHRENHEIT
            } else {
                CELSIUS
            }
        }
    }
}

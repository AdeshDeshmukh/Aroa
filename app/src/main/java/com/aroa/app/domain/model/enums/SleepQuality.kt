package com.aroa.app.domain.model.enums

enum class SleepQuality(val label: String, val emoji: String) {
    GREAT("Restful & Deep", "😴"),
    OKAY("Fair / Average", "🌙"),
    DISTURBED("Restless / Woke Up", "⚡"),
    COULDNT_SLEEP("Insomnia / Sleepless", "😫")
}


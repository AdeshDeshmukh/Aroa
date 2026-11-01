package com.aroa.app.domain.model.enums

enum class FlowIntensity(val visualAlpha: Float) {
    SPOTTING(0.25f),
    LIGHT(0.50f),
    MEDIUM(0.75f),
    HEAVY(1.00f)
}

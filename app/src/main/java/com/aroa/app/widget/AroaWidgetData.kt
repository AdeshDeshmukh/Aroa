package com.aroa.app.widget

data class AroaWidgetData(
    val dayHeadline: String,
    val phaseBadge: String,
    val countdownText: String,
    val dateText: String,
    val actionText: String,
    val isPeriodLoggedToday: Boolean,
    val isDiscreet: Boolean
)

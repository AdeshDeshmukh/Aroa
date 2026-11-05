package com.aroa.util

actual fun currentTimeMillis(): Long = System.currentTimeMillis()
actual fun getCurrentCountryCode(): String = java.util.Locale.getDefault().country.uppercase()



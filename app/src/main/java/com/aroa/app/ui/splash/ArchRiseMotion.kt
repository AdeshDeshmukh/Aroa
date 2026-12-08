package com.aroa.app.ui.splash

internal const val AURORA_EXIT_DURATION_MS = 280

internal fun launchMarkAlpha(progress: Float): Float {
    val fraction = progress.coerceIn(0f, 1f)
    return 1f - fraction * fraction * (3f - 2f * fraction)
}

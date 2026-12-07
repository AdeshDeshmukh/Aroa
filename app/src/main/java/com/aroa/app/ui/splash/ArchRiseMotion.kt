package com.aroa.app.ui.splash

internal const val ARCH_RISE_DURATION_MS = 960

internal data class ArchRiseFrame(
    val launcherAlpha: Float,
    val reveal: Float,
    val dotAlpha: Float,
    val titleAlpha: Float,
    val screenAlpha: Float
)

internal fun archRiseFrame(progress: Float) = ArchRiseFrame(
    launcherAlpha = 1f - easeBetween(progress, 0f, 0.20f),
    reveal = easeBetween(progress, 0f, 0.62f),
    dotAlpha = easeBetween(progress, 0.42f, 0.69f),
    titleAlpha = easeBetween(progress, 0.57f, 0.77f),
    screenAlpha = 1f - easeBetween(progress, 0.81f, 1f)
)

private fun easeBetween(progress: Float, start: Float, end: Float): Float {
    val fraction = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return fraction * fraction * (3f - 2f * fraction)
}

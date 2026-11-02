package com.aroa.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = AroaPrimaryLight,
    onPrimary = AroaOnPrimaryLight,
    primaryContainer = AroaPrimaryContainerLight,
    onPrimaryContainer = AroaOnPrimaryContainerLight,
    secondary = AroaSecondaryLight,
    onSecondary = AroaOnSecondaryLight,
    secondaryContainer = AroaSecondaryContainerLight,
    onSecondaryContainer = AroaOnSecondaryContainerLight,
    tertiary = AroaTertiaryLight,
    onTertiary = AroaOnTertiaryLight,
    tertiaryContainer = AroaTertiaryContainerLight,
    onTertiaryContainer = AroaOnTertiaryContainerLight,
    surface = AroaSurfaceLight,
    onSurface = AroaOnSurfaceLight,
    surfaceVariant = AroaSurfaceVariantLight,
    onSurfaceVariant = AroaOnSurfaceVariantLight,
    outline = AroaOutlineLight
)

private val DarkColorScheme = darkColorScheme(
    primary = AroaPrimaryDark,
    onPrimary = AroaOnPrimaryDark,
    primaryContainer = AroaPrimaryContainerDark,
    onPrimaryContainer = AroaOnPrimaryContainerDark,
    secondary = AroaSecondaryDark,
    onSecondary = AroaOnSecondaryDark,
    secondaryContainer = AroaSecondaryContainerDark,
    onSecondaryContainer = AroaOnSecondaryContainerDark,
    tertiary = AroaTertiaryDark,
    onTertiary = AroaOnTertiaryDark,
    tertiaryContainer = AroaTertiaryContainerDark,
    onTertiaryContainer = AroaOnTertiaryContainerDark,
    surface = AroaSurfaceDark,
    background = AroaSurfaceDark,
    onSurface = AroaOnSurfaceDark,
    onBackground = AroaOnSurfaceDark,
    surfaceVariant = AroaSurfaceVariantDark,
    onSurfaceVariant = AroaOnSurfaceVariantDark,
    outline = AroaOutlineDark
)

private val AmoledColorScheme = darkColorScheme(
    primary = AroaPrimaryDark,
    onPrimary = AroaOnPrimaryDark,
    primaryContainer = AroaPrimaryContainerAmoled,
    onPrimaryContainer = AroaOnPrimaryContainerDark,
    secondary = AroaSecondaryDark,
    onSecondary = AroaOnSecondaryDark,
    surface = AroaSurfaceAmoled,
    background = AroaSurfaceAmoled,
    onSurface = AroaOnSurfaceAmoled,
    onBackground = AroaOnSurfaceAmoled,
    surfaceVariant = Color(0xFF161616),
    onSurfaceVariant = AroaOnSurfaceVariantDark,
    outline = AroaOutlineDark
)

@Composable
fun AroaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isAmoled -> AmoledColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AroaTypography,
        shapes = AroaShapes,
        content = content
    )
}

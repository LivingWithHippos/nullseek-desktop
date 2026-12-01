package com.github.livingwithhippos.nullseek.ui.theme

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.data.repository.ThemeColor
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode

private val SquareShapes =
    Shapes(
        extraSmall = RoundedCornerShape(0.dp),
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp),
        extraLarge = RoundedCornerShape(0.dp),
    )

@Composable
fun shouldUseDarkTheme(themeMode: ThemeMode): Boolean =
    when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

// Pure black surfaces for AMOLED screens; containers stay slightly lighter so cards remain visible.
private fun ColorScheme.toPureBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1C1C1C),
        surfaceContainerHighest = Color(0xFF262626),
    )

/**
 * Accessibility: pure black/white backgrounds, full strength text and visible outlines.
 * The accent colors of the theme are kept, their "on" colors are picked for the best contrast.
 */
internal fun ColorScheme.toHighContrast(darkTheme: Boolean): ColorScheme {
    val background = if (darkTheme) Color.Black else Color.White
    val foreground = if (darkTheme) Color.White else Color.Black
    fun onColorFor(color: Color) = if (color.luminance() > 0.4f) Color.Black else Color.White
    return copy(
        background = background,
        onBackground = foreground,
        surface = background,
        onSurface = foreground,
        surfaceVariant = background,
        onSurfaceVariant = foreground,
        surfaceDim = background,
        surfaceBright = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = background,
        surfaceContainer = background,
        surfaceContainerHigh = if (darkTheme) Color(0xFF141414) else Color(0xFFF2F2F2),
        surfaceContainerHighest = if (darkTheme) Color(0xFF1E1E1E) else Color(0xFFE8E8E8),
        outline = foreground,
        outlineVariant = foreground.copy(alpha = 0.7f).compositeOver(background),
        onPrimary = onColorFor(primary),
        onSecondary = onColorFor(secondary),
        onTertiary = onColorFor(tertiary),
        primaryContainer = primary,
        onPrimaryContainer = onColorFor(primary),
        secondaryContainer = secondary,
        onSecondaryContainer = onColorFor(secondary),
        tertiaryContainer = tertiary,
        onTertiaryContainer = onColorFor(tertiary),
        onError = onColorFor(error),
    )
}

@Composable
fun NullSeekTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeColor: ThemeColor = ThemeColor.SYSTEM,
    pureBlack: Boolean = false,
    standardFont: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val baseColorScheme = themeColor.colorScheme(darkTheme)
    val themed = if (darkTheme && pureBlack) baseColorScheme.toPureBlack() else baseColorScheme
    val colorScheme = if (highContrast) themed.toHighContrast(darkTheme) else themed

    MaterialTheme(
        colorScheme = colorScheme,
        typography = if (standardFont) StandardTypography else Typography,
        shapes = SquareShapes,
        content = content,
    )
}

package com.example.messenger.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

/**
 * Тема приложения.
 * darkTheme = true  — наш тёмно-серый фон и белый текст;
 * darkTheme = false — полностью белый фон и чёрный текст.
 * Цвета меняются плавно.
 */
@Composable
fun MessengerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    @Composable
    fun animated(dark: Color, light: Color, label: String): Color {
        val c by animateColorAsState(
            targetValue = if (darkTheme) dark else light,
            animationSpec = tween(400),
            label = label,
        )
        return c
    }

    val background = animated(DefaultBackground, LightBackground, "background")
    val onBackground = animated(TextPrimary, TextPrimaryLight, "onBackground")
    val surfaceVariant = animated(SurfaceDark, SurfaceLight, "surfaceVariant")
    val onSurfaceVariant = animated(TextSecondary, TextSecondaryLight, "onSurfaceVariant")
    val outline = animated(FieldBorder, OutlineLight, "outline")

    val colors = if (darkTheme) {
        darkColorScheme(
            background = background,
            surface = background,
            onBackground = onBackground,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outline,
            primary = Accent,
            onPrimary = Color.Black,
            error = ErrorColor,
        )
    } else {
        lightColorScheme(
            background = background,
            surface = background,
            onBackground = onBackground,
            onSurface = onBackground,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outline,
            primary = Color.Black,
            onPrimary = Color.White,
            error = ErrorColor,
        )
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}

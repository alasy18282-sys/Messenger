package com.example.messenger.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.messenger.R

/**
 * Переключатель темы.
 * На сером фоне показывает белое солнце (нажатие — белый фон),
 * на белом фоне — чёрную луну (нажатие — наш серый фон).
 * Значки сменяются с поворотом и пружинкой.
 */
@Composable
fun ThemeToggleButton(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    IconButton(
        onClick = onToggleTheme,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction, pressedScale = 0.85f),
    ) {
        AnimatedContent(
            targetState = darkTheme,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.4f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + fadeIn(tween(200))) togetherWith
                    (scaleOut(targetScale = 0.4f, animationSpec = tween(180)) + fadeOut(tween(180)))
            },
            label = "themeIcon",
        ) { dark ->
            Icon(
                painter = painterResource(if (dark) R.drawable.ic_sun else R.drawable.ic_moon),
                contentDescription = if (dark) "Включить светлую тему" else "Включить тёмную тему",
                // Солнце на сером фоне — белое, луна на белом фоне — чёрная
                tint = if (dark) Color.White else Color.Black,
            )
        }
    }
}

package com.example.messenger.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.ui.theme.ButtonGray
import com.example.messenger.ui.theme.Unbounded

/**
 * Главная кнопка внизу экрана — одна и та же на всех экранах:
 * те же отступы (40 dp по бокам, 32 dp снизу), высота 60 dp, серый фон,
 * шрифт Unbounded Bold. При нажатии пружинит.
 * dimmed = true — кнопка приглушена (например, пока номер не введён), но нажимается.
 */
@Composable
fun SpaceButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.5f else 1f,
        animationSpec = tween(250),
        label = "buttonAlpha",
    )
    Button(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 32.dp)
            .height(60.dp)
            .pressScale(interaction)
            .alpha(contentAlpha),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ButtonGray,
            contentColor = Color.Black,
        ),
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontFamily = Unbounded,
            fontWeight = FontWeight.Bold,
        )
    }
}

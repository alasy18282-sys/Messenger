package com.example.messenger.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.theme.SuccessColor

/** Виды настроек: стандартный (плашки), кубики, круги. */
enum class SettingsView(val key: String) {
    List("list"), Cubes("cubes"), Circles("circles");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: List
    }
}

private data class ShapeItem(
    val icon: Int,
    val title: String,
    val sub: String,
    val danger: Boolean = false,
    val active: Boolean = false,   // включённый переключатель (тема) — фигура зелёная
    val onClick: () -> Unit,
)

/**
 * Настройки кругами: по три в ряд, подпись под кругом.
 * Тёмная тема: фигура зелёная, когда включена; «Выйти» — красный значок и подпись.
 */
@Composable
fun SettingsCircles(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit,
) {
    val items = listOf(
        ShapeItem(R.drawable.ic_custom, "Кастомные настройки", "Скоро", onClick = {}),
        ShapeItem(R.drawable.ic_moon, "Тёмная тема", if (darkTheme) "Включена" else "Выключена", active = darkTheme, onClick = onToggleTheme),
        ShapeItem(R.drawable.ic_customize, "Кастоми\u00ADзация", "Скоро", onClick = {}),
        ShapeItem(R.drawable.ic_chat_settings, "Настройки чатов", "Скоро", onClick = {}),
        ShapeItem(R.drawable.ic_bell, "Уведомления", "Скоро", onClick = {}),
        ShapeItem(R.drawable.ic_lock, "Конфиденци­альность", "Скоро", onClick = {}),
        ShapeItem(R.drawable.ic_info, "О Space", "Версия 0.1", onClick = {}),
        ShapeItem(R.drawable.ic_close, "Выйти", "из аккаунта", danger = true, onClick = onLogout),
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val gap = 12.dp
        val cell = (maxWidth - gap * 2) / 3
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            items.chunked(3).forEachIndexed { row, chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                ) {
                    chunk.forEachIndexed { i, item ->
                        Appear(index = row * 3 + i, modifier = Modifier.width(cell)) {
                            CircleCell(item, cell)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleCell(item: ShapeItem, cell: androidx.compose.ui.unit.Dp) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (item.active) SuccessColor else colors.surfaceVariant, tween(250), label = "shapeBg")
    val tint by animateColorAsState(
        when {
            item.active -> Color.White
            item.danger -> ErrorColor
            else -> colors.onSurface
        },
        tween(250),
        label = "shapeTint",
    )
    val size = cell * 0.86f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.92f)
            .clickable(interactionSource = interaction, indication = null, onClick = item.onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            color = if (item.danger) ErrorColor else colors.onBackground,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 16.sp,
            style = TextStyle(hyphens = Hyphens.Auto),
        )
        Text(
            text = item.sub,
            color = if (item.danger) ErrorColor.copy(alpha = 0.7f) else colors.onSurfaceVariant,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

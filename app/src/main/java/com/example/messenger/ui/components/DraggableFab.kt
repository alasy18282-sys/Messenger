package com.example.messenger.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val FabSize = 58.dp
private val FabMargin = 16.dp

/**
 * Круглая плавающая кнопка, которую можно перетаскивать пальцем.
 * Отпустил — кнопка с пружинкой прилипает к ближайшему краю (левому или правому),
 * высота сохраняется. По умолчанию стоит справа внизу, над нижней панелью.
 *
 * Кладётся поверх содержимого (внутри Box на весь экран вкладки).
 * bottomSpace — сколько места снизу занято (нижняя панель).
 */
@Composable
fun DraggableFab(
    icon: Int,
    description: String,
    bottomSpace: Dp,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Где стоит кнопка: сторона (0 — слева, 1 — справа) и высота (0 — верх, 1 — низ)
    var side by rememberSaveable { mutableFloatStateOf(1f) }
    var heightFraction by rememberSaveable { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sizePx = with(density) { FabSize.toPx() }
        val marginPx = with(density) { FabMargin.toPx() }
        val minX = marginPx
        val maxX = with(density) { maxWidth.toPx() } - sizePx - marginPx
        val minY = with(density) { (topInset + 12.dp).toPx() }
        val maxY = with(density) { (maxHeight - bottomSpace).toPx() } - sizePx
        fun place() = Offset(minX + (maxX - minX) * side, minY + (maxY - minY).coerceAtLeast(0f) * heightFraction)

        val position = remember { Animatable(place(), Offset.VectorConverter) }
        // Экран поменял размер (поворот и т. п.) — ставим кнопку на её место
        LaunchedEffect(maxX, maxY) { position.snapTo(place()) }

        val scale by animateFloatAsState(
            targetValue = if (dragging) 1.12f else 1f,
            animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
            label = "fabScale",
        )
        val interaction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .offset { IntOffset(position.value.x.roundToInt(), position.value.y.roundToInt()) }
                .size(FabSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .pressScale(interaction, pressedScale = 0.9f)
                .shadow(elevation = if (dragging) 18.dp else 10.dp, shape = CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(colors.onBackground)
                .pointerInput(minX, maxX, minY, maxY) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            // Прилипаем к ближайшему краю
                            val current = position.value
                            side = if (current.x + sizePx / 2 < (minX + maxX + sizePx) / 2) 0f else 1f
                            heightFraction = if (maxY > minY) ((current.y - minY) / (maxY - minY)).coerceIn(0f, 1f) else 1f
                            scope.launch {
                                position.animateTo(place(), spring(dampingRatio = 0.62f, stiffness = 380f))
                            }
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch { position.animateTo(place(), spring(dampingRatio = 0.62f, stiffness = 380f)) }
                        },
                    ) { change, amount ->
                        change.consume()
                        val next = position.value + amount
                        scope.launch {
                            position.snapTo(Offset(next.x.coerceIn(minX, maxX), next.y.coerceIn(minY, maxY)))
                        }
                    }
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = colors.background,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

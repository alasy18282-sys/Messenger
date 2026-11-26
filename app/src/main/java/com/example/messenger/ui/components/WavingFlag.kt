package com.example.messenger.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val COLUMN = 2

/**
 * Флаг, который развевается на ветру — гладко, без «пикселей».
 *
 * Как это устроено:
 * 1. Эмодзи флага один раз рисуется в картинку.
 * 2. Каждый кадр картинка выводится колонками шириной в 2 пикселя;
 *    каждая колонка сдвигается вверх-вниз по синусоиде на дробное число пикселей
 *    со сглаживанием — поэтому волна плавная, без ступенек.
 * 3. У «древка» (левый край) флаг почти неподвижен, к свободному краю волна сильнее.
 * 4. На гребнях флаг чуть светлее, во впадинах темнее — как складки ткани.
 * 5. Сила ветра плавно меняется — будто налетают порывы.
 *
 * strength — сила ветра (1 — обычная, 0.6 — лёгкий ветерок).
 * phaseOffset — сдвиг волны (0..1), чтобы соседние флаги не колыхались синхронно.
 * active — false: ветер плавно стихает, и флаг замирает. Когда он замер, анимация
 *          полностью останавливается и не тратит кадры (например, пока открыта клавиатура).
 */
@Composable
fun WavingFlag(
    flag: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    strength: Float = 1f,
    phaseOffset: Float = 0f,
    active: Boolean = true,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()

    // 1. Флаг → картинка (пересоздаётся только при смене флага или размера)
    val bitmap = remember(flag, fontSize, density) {
        val layout = measurer.measure(AnnotatedString(flag), style = TextStyle(fontSize = fontSize))
        val w = layout.size.width.coerceAtLeast(1)
        val h = layout.size.height.coerceAtLeast(1)
        val image = ImageBitmap(w, h)
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = GraphicsCanvas(image),
            size = Size(w.toFloat(), h.toFloat()),
        ) {
            drawText(layout)
        }
        image
    }

    // Ветер стихает и снова поднимается плавно, без рывка
    val calm = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(if (active) 600 else 400),
        label = "calm",
    )
    // Перекомпозиция — только когда флаг окончательно замер или снова ожил, а не каждый кадр
    val stillMoving by remember { derivedStateOf { calm.value > 0f } }

    val imgW = bitmap.width
    val imgH = bitmap.height
    // Запас сверху и снизу, чтобы волна не обрезалась
    val canvasH = imgH * 1.3f
    val widthDp = with(density) { imgW.toDp() }
    val heightDp = with(density) { canvasH.toDp() }
    val canvasModifier = modifier.size(widthDp, heightDp)

    if (active || stillMoving) {
        WavingCanvas(bitmap, canvasModifier, strength, phaseOffset) { calm.value }
    } else {
        // Флаг замер: обычная картинка, никаких покадровых перерисовок
        Canvas(modifier = canvasModifier) {
            drawImage(bitmap, topLeft = Offset(0f, (size.height - imgH) / 2f))
        }
    }
}

@Composable
private fun WavingCanvas(
    bitmap: ImageBitmap,
    modifier: Modifier,
    strength: Float,
    phaseOffset: Float,
    calm: () -> Float,
) {
    val wind = rememberInfiniteTransition(label = "wind")
    // Бег волны по флагу
    val phase by wind.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "phase",
    )
    // Порывы: ветер то усиливается, то стихает
    val gust by wind.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gust",
    )

    val imgW = bitmap.width
    val imgH = bitmap.height

    Canvas(
        modifier = modifier
            // Отдельный слой — чтобы свет и тень ложились только на сам флаг
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val top = (size.height - imgH) / 2f
        val force = strength * gust * calm()
        val amplitude = imgH * 0.09f * force
        val twoPi = 2f * PI.toFloat()
        // Колонки по 2 пикселя: волна остаётся гладкой, а работы вдвое меньше
        for (x in 0 until imgW step COLUMN) {
            val w = minOf(COLUMN, imgW - x)
            val t = (x + w / 2f) / imgW                     // 0 — у древка, 1 — свободный край
            val angle = twoPi * (t * 1.1f - phase - phaseOffset)
            val dy = amplitude * t * sin(angle)

            // 2. Колонка в 1 пиксель, сдвинутая на дробное смещение со сглаживанием
            translate(top = top + dy) {
                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset(x, 0),
                    srcSize = IntSize(w, imgH),
                    dstOffset = IntOffset(x, 0),
                    dstSize = IntSize(w, imgH),
                    filterQuality = FilterQuality.Low,
                )
            }

            // 4. Свет и тень на складках — только поверх флага
            val shade = cos(angle) * t * 0.2f * force
            if (shade > 0.005f || shade < -0.005f) {
                drawRect(
                    color = if (shade > 0f) Color.White.copy(alpha = shade) else Color.Black.copy(alpha = -shade),
                    topLeft = Offset(x.toFloat(), 0f),
                    size = Size(w.toFloat(), size.height),
                    blendMode = BlendMode.SrcAtop,
                )
            }
        }
    }
}

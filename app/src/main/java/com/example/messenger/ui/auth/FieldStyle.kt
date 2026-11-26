package com.example.messenger.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.example.messenger.ui.components.pressScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.components.WavingFlag

/*
 * Единая сетка плашек на экране регистрации — всё выровнено по ней:
 *
 *  |12|  круг 40  |12|  подпись / значение ...........  | справа |12|
 *
 * Центр круга — 32 dp от края плашки, текст начинается с 64 dp.
 * Строки раскрывающегося списка стран выровнены по той же сетке.
 */
object FieldMetrics {
    val Height: Dp = 64.dp           // высота свёрнутой плашки и поля номера
    val SidePadding: Dp = 12.dp      // отступ от края плашки
    val LeadingSize: Dp = 40.dp      // круг слева (флаг / трубка)
    val Gap: Dp = 12.dp              // между кругом и текстом
    val Corner: Dp = 20.dp
}

val CardShape: Shape = RoundedCornerShape(FieldMetrics.Corner)

/**
 * Мягкая карточка: заливка, едва заметная рамка.
 * Когда плашка активна (раскрыта или в фокусе), рамка плавно проявляется;
 * при ошибке рамка становится красной.
 */
@Composable
fun Modifier.spaceCard(active: Boolean, error: Boolean = false): Modifier {
    val colors = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = when {
            error -> ErrorColor.copy(alpha = 0.8f)
            active -> colors.onBackground.copy(alpha = 0.5f)
            else -> colors.outline.copy(alpha = 0.3f)
        },
        animationSpec = tween(200),
        label = "cardBorder",
    )
    return this
        .clip(CardShape)
        .background(colors.surfaceVariant)
        .border(width = 1.dp, color = borderColor, shape = CardShape)
}

/**
 * Строка плашки по единой сетке: круг слева, подпись над значением, место справа.
 */
@Composable
fun FieldRow(
    caption: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
    value: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(FieldMetrics.Height)
            .padding(horizontal = FieldMetrics.SidePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(FieldMetrics.LeadingSize), contentAlignment = Alignment.Center) {
            leading()
        }
        Spacer(Modifier.width(FieldMetrics.Gap))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 14.sp,
            )
            Spacer(Modifier.height(2.dp))
            value()
        }
        trailing()
    }
}

/** Место под значок слева в поле — без подложки, только сам значок. */
@Composable
fun LeadingSlot(content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(FieldMetrics.LeadingSize), contentAlignment = Alignment.Center) {
        content()
    }
}

/** Круг-подложка для флага. */
@Composable
fun LeadingCircle(size: Dp = FieldMetrics.LeadingSize, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Анимированный флаг в круге:
 * — флаг развевается, будто дует ветер (см. WavingFlag);
 * — при смене страны новый флаг «выпрыгивает» с пружинкой.
 * windStrength — сила ветра; phaseOffset — сдвиг волны, чтобы флаги в списке не колыхались хором.
 * active — false: флаг плавно замирает и перестаёт тратить кадры.
 */
@Composable
fun AnimatedFlag(
    flag: String,
    size: Dp = FieldMetrics.LeadingSize,
    windStrength: Float = 1f,
    phaseOffset: Float = 0f,
    active: Boolean = true,
) {
    LeadingCircle(size) {
        AnimatedContent(
            targetState = flag,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.3f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + fadeIn(tween(150))) togetherWith
                    (scaleOut(targetScale = 0.3f, animationSpec = tween(150)) + fadeOut(tween(150)))
            },
            label = "flagChange",
        ) { f ->
            WavingFlag(
                flag = f,
                fontSize = (size.value * 0.5f).sp,
                strength = windStrength,
                phaseOffset = phaseOffset,
                active = active,
            )
        }
    }
}

/** «Пилюля» с телефонным кодом. */
@Composable
fun CodePill(code: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = code,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Крестик для очистки поля — просто значок, без подложки. */
@Composable
fun ClearButton(onClick: () -> Unit, contentDescription: String) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(28.dp)
            .pressScale(interaction, pressedScale = 0.8f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

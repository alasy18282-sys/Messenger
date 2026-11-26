package com.example.messenger.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.ui.theme.ButtonGray
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.theme.Unbounded

/**
 * Окно «Вы точно хотите покинуть Space?» по центру экрана.
 * «Да» — слева (выйти), «Нет» — справа (остаться).
 */
@Composable
fun ExitConfirmDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = ConfirmDialog(
    visible = visible,
    title = "Вы точно хотите покинуть Space?",
    text = "Если вы находитесь на этапе регистрации или принятия кода, регистрация будет сброшена.",
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)

/**
 * Окно подтверждения по центру экрана.
 * Появляется плавно: затемнение фона + карточка с пружинкой.
 * Кнопка подтверждения — слева (красный текст), отмена — справа.
 * Нажатие на затемнённый фон — то же, что отмена.
 */
@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = "Да",
    dismissText: String = "Нет",
) {
    val colors = MaterialTheme.colorScheme

    // Затемнение фона
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(200)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    // Карточка по центру
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(
                initialScale = 0.85f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(tween(180)),
            exit = scaleOut(targetScale = 0.9f, animationSpec = tween(150)) + fadeOut(tween(150)),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceVariant)
                    // Нажатия по самой карточке не закрывают окно
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontFamily = Unbounded,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = text,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    fontFamily = Unbounded,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DialogButton(
                        text = confirmText,
                        container = colors.background,
                        content = ErrorColor,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    )
                    DialogButton(
                        text = dismissText,
                        container = ButtonGray,
                        content = Color.Black,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(50.dp)
            .pressScale(interaction)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = content,
            fontSize = 15.sp,
            fontFamily = Unbounded,
            fontWeight = FontWeight.Bold,
        )
    }
}

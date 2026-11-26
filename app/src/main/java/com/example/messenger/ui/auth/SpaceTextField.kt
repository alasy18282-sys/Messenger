package com.example.messenger.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Текстовое поле в стиле плашек Space — по той же сетке, что и выбор страны:
 * круг слева, подпись над значением, крестик очистки справа.
 * prefix — серый текст перед значением (например «@»).
 * isError — красная рамка.
 */
@Composable
fun SpaceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    caption: String,
    placeholder: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val valueStyle = TextStyle(
        color = colors.onSurface,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        interactionSource = interaction,
        textStyle = valueStyle,
        cursorBrush = SolidColor(colors.onSurface),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { innerTextField ->
            FieldRow(
                caption = caption,
                modifier = Modifier.spaceCard(active = focused, error = isError),
                leading = leading,
                trailing = {
                    // Крестик появляется и исчезает с пружинкой
                    AnimatedVisibility(
                        visible = value.isNotEmpty(),
                        enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
                        exit = scaleOut(tween(150)) + fadeOut(tween(150)),
                    ) {
                        Row {
                            Spacer(Modifier.width(8.dp))
                            ClearButton(onClick = { onValueChange("") }, contentDescription = "Очистить")
                        }
                    }
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (prefix != null) {
                        Text(
                            text = prefix,
                            style = valueStyle.copy(color = colors.onSurfaceVariant),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = valueStyle.copy(color = colors.onSurfaceVariant.copy(alpha = 0.45f)),
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                }
            }
        },
    )
}

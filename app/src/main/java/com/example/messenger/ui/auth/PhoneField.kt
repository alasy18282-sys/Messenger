package com.example.messenger.ui.auth

import androidx.compose.runtime.getValue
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R

/**
 * Поле номера телефона — по той же сетке, что и плашка страны:
 * слева трубка в круге, подпись «Номер телефона», ниже «+7  912 345 67 89».
 * Нажатие в любом месте плашки ставит курсор в поле.
 */
@Composable
fun PhoneField(
    country: Country,
    phone: String,
    onPhoneChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    // Ровно столько цифр, сколько положено в номере выбранной страны
    val maxDigits = country.phoneLength
    // Шаблон-подсказка той же длины: для России «000 000 00 00», для Беларуси «000 000 00 0»
    val placeholder = remember(maxDigits) { groupDigits("0".repeat(maxDigits)) }

    val valueStyle = TextStyle(
        color = colors.onSurface,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp,
    )

    BasicTextField(
        value = phone,
        onValueChange = { input -> onPhoneChange(input.filter(Char::isDigit).take(maxDigits)) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        interactionSource = interaction,
        visualTransformation = PhoneGroupingTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
        ),
        textStyle = valueStyle,
        cursorBrush = SolidColor(colors.onSurface),
        decorationBox = { innerTextField ->
            FieldRow(
                caption = "Номер телефона",
                modifier = Modifier.spaceCard(active = focused),
                leading = {
                    LeadingSlot {
                        Icon(
                            painter = painterResource(R.drawable.ic_phone),
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                trailing = {
                    // Крестик появляется и исчезает с пружинкой
                    AnimatedVisibility(
                        visible = phone.isNotEmpty(),
                        enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
                        exit = scaleOut(tween(150)) + fadeOut(tween(150)),
                    ) {
                        Row {
                            Spacer(Modifier.width(8.dp))
                            ClearButton(onClick = { onPhoneChange("") }, contentDescription = "Очистить номер")
                        }
                    }
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Код страны — той же высоты и шрифта, что и номер, но серым
                    Text(
                        text = country.dialCode,
                        style = valueStyle.copy(color = colors.onSurfaceVariant),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (phone.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = valueStyle.copy(color = colors.onSurfaceVariant.copy(alpha = 0.45f)),
                            )
                        }
                        innerTextField()
                    }
                }
            }
        },
    )
}

// Перед цифрой с этим индексом ставится пробел: группы 3-3-2-2-2…
private val GroupBreaks = listOf(3, 6, 8, 10, 12)

/** «9123456789» → «912 345 67 89». */
private fun groupDigits(raw: String): String {
    val out = StringBuilder()
    raw.forEachIndexed { i, c ->
        if (i in GroupBreaks) out.append(' ')
        out.append(c)
    }
    return out.toString()
}

/** Показывает номер группами, не меняя сами цифры. */
private object PhoneGroupingTransformation : VisualTransformation {
    private val breaks = GroupBreaks

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val out = groupDigits(raw)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + breaks.count { it < offset }

            override fun transformedToOriginal(offset: Int): Int =
                (0..raw.length).lastOrNull { originalToTransformed(it) <= offset } ?: 0
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}

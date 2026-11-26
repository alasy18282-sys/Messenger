package com.example.messenger.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.SpaceButton
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.Unbounded
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalFocusManager
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.theme.SuccessColor
import kotlinx.coroutines.launch

/** Бот, через который приходит код. */
const val AUTH_BOT = "SpaceAuthBot"
private const val AUTH_BOT_URL = "https://t.me/$AUTH_BOT"

/** Сколько цифр в коде и через сколько секунд можно запросить его снова. */
private const val CODE_LENGTH = 6
private const val RESEND_SECONDS = 60

/** Сколько держим зелёные клетки перед переходом дальше. */
private const val SUCCESS_HOLD_MS = 2500L

/** Состояние ввода кода. */
private enum class CodeStatus { Typing, Success, Error }

/**
 * Проверка кода.
 * TODO: когда появится сервер — спрашивать его. Пока верный любой код,
 * кроме 000000: на нём можно посмотреть, как выглядит ошибка.
 */
private fun verifyCode(code: String): Boolean = code != "000000"

/**
 * Экран подтверждения: «Проверьте сообщение в Telegram» (код пришёл в бот @SpaceAuthBot)
 * или «Проверьте почту». Код вводится в 6 ячеек; как только введены все цифры —
 * переходим дальше сами.
 */
@Composable
fun CodeScreen(
    method: AuthMethod,
    destination: String,
    onChangeDestination: () -> Unit,
    onVerified: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current

    var code by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(CodeStatus.Typing) }
    var secondsLeft by rememberSaveable { mutableIntStateOf(RESEND_SECONDS) }
    var resendRound by rememberSaveable { mutableIntStateOf(0) }
    val isComplete = code.length == CODE_LENGTH
    val focusManager = LocalFocusManager.current
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun shakeCells() {
        scope.launch {
            for (x in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) shake.animateTo(x, tween(45))
        }
    }

    // Таймер «Отправить снова»
    LaunchedEffect(resendRound) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    // Все цифры введены — проверяем код.
    // Верный: клетки волной становятся зелёными, держим их 2,5 с и идём дальше.
    // Неверный: клетки краснеют, «качаются» и очищаются.
    LaunchedEffect(code) {
        if (code.length == CODE_LENGTH && status == CodeStatus.Typing) {
            delay(250) // чтобы последняя цифра успела «выпрыгнуть»
            if (verifyCode(code)) {
                status = CodeStatus.Success
                focusManager.clearFocus()
                delay(SUCCESS_HOLD_MS)
                onVerified()
            } else {
                status = CodeStatus.Error
                shakeCells()
                delay(900)
                code = ""
                status = CodeStatus.Typing
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-40).dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Appear(index = 0) {
                FloatingBadge()
            }
            Spacer(Modifier.height(20.dp))

            Appear(index = 1) {
                Text(
                    text = if (method == AuthMethod.Phone) "Проверьте сообщение в Telegram" else "Проверьте почту",
                    color = colors.onBackground,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontFamily = Unbounded,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))

            Appear(index = 2) {
                // «@SpaceAuthBot» — ссылка, открывает бота в Telegram
                val description = buildAnnotatedString {
                    if (method == AuthMethod.Phone) {
                        append("Мы отправили сообщение в Telegram. Оно находится в боте ")
                        withLink(
                            LinkAnnotation.Url(
                                url = AUTH_BOT_URL,
                                styles = TextLinkStyles(
                                    style = SpanStyle(color = colors.onBackground, fontWeight = FontWeight.Bold),
                                ),
                            ),
                        ) {
                            append("@$AUTH_BOT")
                        }
                        append(".")
                    } else {
                        append("Мы отправили письмо с кодом. Если его нет во «Входящих», загляните в «Спам».")
                    }
                }
                Text(
                    text = description,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    fontFamily = Unbounded,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))

            // Куда отправили + «Изменить»
            Appear(index = 3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(destination, color = colors.onSurfaceVariant, fontSize = 13.sp)
                    Text("  ·  ", color = colors.onSurfaceVariant, fontSize = 13.sp)
                    Text(
                        text = "Изменить",
                        color = colors.onBackground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onChangeDestination),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            Appear(
                index = 4,
                modifier = Modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
            ) {
                CodeInput(
                    code = code,
                    onCodeChange = { if (status == CodeStatus.Typing) code = it },
                    length = CODE_LENGTH,
                    status = status,
                )
            }
            Spacer(Modifier.height(18.dp))

            if (method == AuthMethod.Phone) {
                Appear(index = 5) {
                    OpenBotButton(onClick = { uriHandler.openUri(AUTH_BOT_URL) })
                }
                Spacer(Modifier.height(14.dp))
            }

            Appear(index = 6) {
                AnimatedContent(
                    targetState = when (status) {
                        CodeStatus.Success -> 2
                        CodeStatus.Error -> 3
                        else -> if (secondsLeft > 0) 1 else 0
                    },
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "resend",
                ) { state ->
                    if (state == 2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = SuccessColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Код подтверждён", color = SuccessColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    } else if (state == 3) {
                        Text("Неверный код, попробуйте ещё раз", color = ErrorColor, fontSize = 13.sp)
                    } else if (state == 1) {
                        Text(
                            text = "Отправить снова через 0:%02d".format(secondsLeft),
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    } else {
                        Text(
                            text = "Отправить код снова",
                            color = colors.onBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                code = ""
                                secondsLeft = RESEND_SECONDS
                                resendRound++
                            },
                        )
                    }
                }
            }
        }

        Appear(
            index = 7,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SpaceButton(
                text = "Подтвердить",
                dimmed = !isComplete || status != CodeStatus.Typing,
                // Код проверяется сам, как только введены все цифры;
                // нажатие раньше времени подсказывает «покачиванием» клеток
                onClick = { if (!isComplete) shakeCells() },
            )
        }
    }
}

/** Круглый значок сверху: ноутбук с телефоном. Мягко «парит». */
@Composable
private fun FloatingBadge() {
    val colors = MaterialTheme.colorScheme
    val float = rememberInfiniteTransition(label = "float")
    val dy by float.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    Box(
        modifier = Modifier
            .graphicsLayer { translationY = dy.dp.toPx() }
            .size(76.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_devices),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(64.dp),
        )
    }
}

/** Кнопка «Открыть @SpaceAuthBot» — открывает бота в Telegram. */
@Composable
private fun OpenBotButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(44.dp)
            .pressScale(interaction)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Открыть @$AUTH_BOT", color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * Ввод кода по ячейкам. Под ячейками — невидимое поле ввода:
 * нажатие в любую ячейку открывает цифровую клавиатуру.
 */
@Composable
private fun CodeInput(
    code: String,
    onCodeChange: (String) -> Unit,
    length: Int,
    status: CodeStatus,
) {
    val focusRequester = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    // Клавиатура открывается сама, когда экран появился
    LaunchedEffect(Unit) {
        delay(600)
        runCatching { focusRequester.requestFocus() }
    }

    BasicTextField(
        value = code,
        onValueChange = { input -> onCodeChange(input.filter(Char::isDigit).take(length)) },
        singleLine = true,
        readOnly = status == CodeStatus.Success,
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        decorationBox = { innerTextField ->
            Box {
                // Само поле прячем — цифры показывают ячейки
                Box(modifier = Modifier.alpha(0f).size(1.dp)) { innerTextField() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(length) { index ->
                        CodeCell(
                            digit = code.getOrNull(index),
                            index = index,
                            status = status,
                            active = status == CodeStatus.Typing && focused &&
                                index == code.length.coerceAtMost(length - 1) &&
                                (code.length < length || index == length - 1),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun CodeCell(
    digit: Char?,
    index: Int,
    status: CodeStatus,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Зелёный и красный включаются волной — каждая следующая клетка чуть позже
    val waveDelay = index * 70
    val borderColor by animateColorAsState(
        targetValue = when (status) {
            CodeStatus.Success -> SuccessColor
            CodeStatus.Error -> ErrorColor
            else -> if (active) colors.onBackground.copy(alpha = 0.6f) else colors.outline.copy(alpha = 0.3f)
        },
        animationSpec = tween(250, delayMillis = if (status == CodeStatus.Typing) 0 else waveDelay),
        label = "cellBorder",
    )
    val background by animateColorAsState(
        targetValue = when (status) {
            CodeStatus.Success -> SuccessColor.copy(alpha = 0.16f)
            CodeStatus.Error -> ErrorColor.copy(alpha = 0.12f)
            else -> colors.surfaceVariant
        },
        animationSpec = tween(250, delayMillis = if (status == CodeStatus.Typing) 0 else waveDelay),
        label = "cellBackground",
    )
    val digitColor by animateColorAsState(
        targetValue = when (status) {
            CodeStatus.Success -> SuccessColor
            CodeStatus.Error -> ErrorColor
            else -> colors.onSurface
        },
        animationSpec = tween(250, delayMillis = if (status == CodeStatus.Typing) 0 else waveDelay),
        label = "cellDigitColor",
    )
    // При успехе клетка «подпрыгивает» вместе с волной
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(status) {
        if (status == CodeStatus.Success) {
            delay(waveDelay.toLong())
            bounce.animateTo(1.1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
            bounce.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        } else {
            bounce.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .height(58.dp)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Цифра «выпрыгивает» с пружинкой
        AnimatedContent(
            targetState = digit,
            transitionSpec = {
                (scaleIn(initialScale = 0.4f, animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) +
                    fadeIn(tween(120))) togetherWith fadeOut(tween(100))
            },
            label = "cellDigit",
        ) { d ->
            if (d != null) {
                Text(
                    text = d.toString(),
                    color = digitColor,
                    fontSize = 24.sp,
                    fontFamily = Unbounded,
                    fontWeight = FontWeight.Bold,
                )
            } else if (active) {
                BlinkingCursor()
            }
        }
    }
}

@Composable
private fun BlinkingCursor() {
    val blink = rememberInfiniteTransition(label = "cursor")
    val alpha by blink.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse),
        label = "cursorAlpha",
    )
    Box(
        modifier = Modifier
            .alpha(alpha)
            .width(2.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.onSurface),
    )
}

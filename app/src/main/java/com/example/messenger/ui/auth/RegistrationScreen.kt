package com.example.messenger.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.SpaceButton
import com.example.messenger.ui.theme.Unbounded
import kotlinx.coroutines.launch

/** Способ входа: код придёт в Telegram (по номеру) или на почту. */
enum class AuthMethod { Phone, Email }

private val EmailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/**
 * Экран регистрации: заголовок, описание, переключатель «Номер телефона / Почта»,
 * поля выбранного способа и «Продолжить» внизу.
 */
@Composable
fun RegistrationScreen(
    onContinue: (method: AuthMethod, destination: String) -> Unit,
) {
    var methodIndex by rememberSaveable { mutableIntStateOf(0) }
    val method = if (methodIndex == 0) AuthMethod.Phone else AuthMethod.Email

    // Храним только ISO-код — его можно сохранить при повороте экрана
    var countryIso by rememberSaveable { mutableStateOf("RU") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var emailSubmitted by rememberSaveable { mutableStateOf(false) }

    val country = countryByIso(countryIso)
    val colors = MaterialTheme.colorScheme
    val phoneComplete = phone.length == country.phoneLength
    val emailValid = EmailRegex.matches(email)
    val isComplete = if (method == AuthMethod.Phone) phoneComplete else emailValid

    // «Покачивание» поля, если нажали «Продолжить» раньше времени
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    fun shakeField(target: Animatable<Float, AnimationVector1D>) {
        scope.launch {
            for (x in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) target.animateTo(x, tween(45))
        }
    }

    fun submit() {
        when {
            !isComplete -> {
                if (method == AuthMethod.Email) emailSubmitted = true
                shakeField(shake)
            }
            method == AuthMethod.Phone -> onContinue(AuthMethod.Phone, "${country.dialCode} $phone")
            else -> onContinue(AuthMethod.Email, email)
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
        ) {
            Appear(index = 0) {
                Text(
                    text = "Регистрация",
                    color = colors.onBackground,
                    fontSize = 26.sp,
                    fontFamily = Unbounded,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Appear(index = 1) {
                // Описание меняется вместе со способом входа
                AnimatedContent(
                    targetState = method,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "regDescription",
                ) { m ->
                    Text(
                        text = if (m == AuthMethod.Phone) {
                            "Зарегистрируйся в Space! Выбери код страны и корректный номер телефона."
                        } else {
                            "Зарегистрируйся в Space! Укажи почту — на неё придёт код подтверждения."
                        },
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
            }
            Spacer(Modifier.height(22.dp))

            Appear(index = 2) {
                MethodSwitch(
                    labels = listOf("Номер телефона", "Почта"),
                    selected = methodIndex,
                    onSelect = { methodIndex = it },
                )
            }
            Spacer(Modifier.height(12.dp))

            Appear(index = 3) {
                // Поля выбранного способа плавно сменяют друг друга
                AnimatedContent(
                    targetState = method,
                    transitionSpec = {
                        val dir = if (targetState == AuthMethod.Email) 1 else -1
                        (slideInHorizontally(tween(300)) { it / 6 * dir } + fadeIn(tween(250))) togetherWith
                            (slideOutHorizontally(tween(250)) { -it / 6 * dir } + fadeOut(tween(150)))
                    },
                    label = "regFields",
                ) { m ->
                    Column(modifier = Modifier.graphicsLayer { translationX = shake.value.dp.toPx() }) {
                        if (m == AuthMethod.Phone) {
                            CountryPicker(
                                selected = country,
                                onSelect = { newCountry ->
                                    countryIso = newCountry.iso
                                    // У новой страны номер может быть короче — лишние цифры отрезаем
                                    phone = phone.take(newCountry.phoneLength)
                                },
                            )
                            Spacer(Modifier.height(12.dp))
                            PhoneField(
                                country = country,
                                phone = phone,
                                onPhoneChange = { phone = it },
                            )
                        } else {
                            SpaceTextField(
                                value = email,
                                onValueChange = { email = it.filterNot(Char::isWhitespace).take(254) },
                                caption = "Почта",
                                placeholder = "name@example.com",
                                isError = emailSubmitted && !emailValid,
                                leading = {
                                    LeadingSlot {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_mail),
                                            contentDescription = null,
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    autoCorrect = false,
                                    imeAction = ImeAction.Done,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // «Продолжить» — на тех же координатах, что и «Начать регистрацию»
        Appear(
            index = 4,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SpaceButton(
                text = "Продолжить",
                dimmed = !isComplete,
                onClick = { submit() },
            )
        }
    }
}

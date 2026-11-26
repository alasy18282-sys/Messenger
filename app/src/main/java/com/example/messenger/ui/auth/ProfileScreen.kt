package com.example.messenger.ui.auth

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.avatarGradient
import com.example.messenger.ui.components.initialsOf
import com.example.messenger.ui.components.SpaceButton
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.ButtonGray
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.theme.SuccessColor
import com.example.messenger.ui.theme.Unbounded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Правила ника: от 5 до 32 символов, латиница, цифры и «_», первая — буква. */
private const val USERNAME_MIN = 5
private const val USERNAME_MAX = 32
private const val NAME_MAX = 64

/**
 * Экран профиля после регистрации: аватар (фото из галереи или инициалы),
 * имя и @ник. «Готово» внизу — на тех же координатах, что и остальные главные кнопки.
 */
@Composable
fun ProfileScreen(
    onDone: (name: String, username: String, avatar: Uri?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var avatarUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    // Ошибки «пустое имя» и «короткий ник» показываем только после нажатия «Готово»
    var submitted by rememberSaveable { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    val nameProblem = name.isBlank()
    val usernameProblem: String? = when {
        username.isEmpty() -> "Придумайте ник"
        !username.first().isLetter() -> "Ник должен начинаться с буквы"
        username.length < USERNAME_MIN -> "Минимум $USERNAME_MIN символов"
        else -> null
    }
    val isValid = !nameProblem && usernameProblem == null

    // Выбор фото из галереи (системный выбор фото, разрешения не нужны)
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri
    }
    val avatar = rememberImageFromUri(avatarUri)

    // «Покачивание» полей с ошибками
    val scope = rememberCoroutineScope()
    val nameShake = remember { Animatable(0f) }
    val userShake = remember { Animatable(0f) }
    fun shake(target: Animatable<Float, AnimationVector1D>) {
        scope.launch {
            for (x in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) target.animateTo(x, tween(45))
        }
    }

    fun submit() {
        if (isValid) {
            focusManager.clearFocus()
            onDone(name.trim(), username, avatarUri)
        } else {
            submitted = true
            if (nameProblem) shake(nameShake)
            if (usernameProblem != null) shake(userShake)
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
                .offset(y = (-44).dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Appear(index = 0) {
                Text(
                    text = "Профиль",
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
                Text(
                    text = "Так тебя будут видеть в Space. Имя и фото можно поменять позже.",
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
            Spacer(Modifier.height(24.dp))

            Appear(index = 2) {
                AvatarPicker(
                    name = name,
                    image = avatar,
                    onClick = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
            }
            Spacer(Modifier.height(24.dp))

            Appear(
                index = 3,
                modifier = Modifier.graphicsLayer { translationX = nameShake.value.dp.toPx() },
            ) {
                SpaceTextField(
                    value = name,
                    onValueChange = { name = it.take(NAME_MAX) },
                    caption = "Имя",
                    placeholder = "Как тебя зовут",
                    isError = submitted && nameProblem,
                    leading = {
                        LeadingSlot {
                            Icon(
                                painter = painterResource(R.drawable.ic_person),
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                )
            }
            Spacer(Modifier.height(12.dp))

            Appear(
                index = 4,
                modifier = Modifier.graphicsLayer { translationX = userShake.value.dp.toPx() },
            ) {
                SpaceTextField(
                    value = username,
                    // Лишние символы (пробелы, кириллица, точки) просто не вводятся
                    onValueChange = { input ->
                        username = input.filter { it.isLetterOrDigit() && it.code < 128 || it == '_' }.take(USERNAME_MAX)
                    },
                    caption = "Ник",
                    placeholder = "username",
                    prefix = "@",
                    isError = (submitted && usernameProblem != null) ||
                        (username.isNotEmpty() && !username.first().isLetter()),
                    leading = {
                        LeadingSlot {
                            Text("@", color = colors.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrect = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
            }
            Spacer(Modifier.height(8.dp))

            Appear(index = 5, modifier = Modifier.fillMaxWidth()) {
                UsernameHint(username = username, problem = usernameProblem, submitted = submitted)
            }
        }

        Appear(
            index = 6,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SpaceButton(
                text = "Готово",
                dimmed = !isValid,
                onClick = { submit() },
            )
        }
    }
}

/**
 * Круглый аватар 104 dp: выбранное фото или инициалы на цветном градиенте.
 * Внизу справа — значок фотоаппарата. Нажатие открывает галерею.
 */
@Composable
private fun AvatarPicker(
    name: String,
    image: ImageBitmap?,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(104.dp)
            .pressScale(interaction, pressedScale = 0.94f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Crossfade(targetState = image, animationSpec = tween(300), label = "avatar") { img ->
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = "Фото профиля",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                val initials = initialsOf(name)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.linearGradient(avatarGradient(name))),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = initials,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "initials",
                    ) { text ->
                        if (text.isEmpty()) {
                            Icon(
                                painter = painterResource(R.drawable.ic_person),
                                contentDescription = "Добавить фото",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(44.dp),
                            )
                        } else {
                            Text(
                                text = text,
                                color = Color.White,
                                fontSize = 34.sp,
                                fontFamily = Unbounded,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
        // Значок фотоаппарата с обводкой цветом фона — «вырезан» из аватара
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(34.dp)
                .clip(CircleShape)
                .background(ButtonGray)
                .border(3.dp, colors.background, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_camera),
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Подсказка под полем ника: правила, ошибка или «всё хорошо». */
@Composable
private fun UsernameHint(username: String, problem: String?, submitted: Boolean) {
    val colors = MaterialTheme.colorScheme
    // Ошибку «начинается не с буквы» показываем сразу, остальные — после «Готово»
    val state = when {
        problem == null -> 2
        username.isNotEmpty() && !username.first().isLetter() -> 1
        submitted -> 1
        else -> 0
    }
    AnimatedContent(
        targetState = state to (problem ?: username),
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
        label = "usernameHint",
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) { (s, text) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            when (s) {
                2 -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = SuccessColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Отлично, @$text", color = SuccessColor, fontSize = 12.sp)
                }
                1 -> Text(text, color = ErrorColor, fontSize = 12.sp)
                else -> Text(
                    "Латиница, цифры и _, от $USERNAME_MIN символов",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** Загружает выбранное фото уменьшенным (до ~512 px), чтобы не тратить память. */
@Composable
fun rememberImageFromUri(uri: Uri?): ImageBitmap? {
    val context = LocalContext.current
    var image by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        image = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    return image
}

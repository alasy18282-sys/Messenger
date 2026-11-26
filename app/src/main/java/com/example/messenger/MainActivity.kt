package com.example.messenger

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import com.example.messenger.data.AccountStore
import com.example.messenger.data.SavedAccount
import com.example.messenger.ui.auth.AuthMethod
import com.example.messenger.ui.auth.CodeScreen
import com.example.messenger.ui.auth.ProfileScreen
import com.example.messenger.ui.auth.RegistrationScreen
import com.example.messenger.ui.components.ExitConfirmDialog
import com.example.messenger.ui.main.MainScreen
import com.example.messenger.ui.main.UserInfo
import com.example.messenger.ui.theme.MessengerTheme
import com.example.messenger.ui.welcome.WelcomeScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    /** Временная локальная база: аккаунт и тема. */
    private val store by lazy { AccountStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Аккаунт и тема читаются из маленького файла мгновенно —
        // сразу понятно, с какого экрана начинать
        val savedAccount = store.loadAccount()
        val savedDark = store.loadDarkTheme()

        enableEdgeToEdge(
            statusBarStyle = barStyle(savedDark),
            navigationBarStyle = barStyle(savedDark),
        )
        super.onCreate(savedInstanceState)
        setContent {
            // true — чёрный фон, false — белый
            var darkTheme by rememberSaveable { mutableStateOf(savedDark) }

            // Значки статус-бара: светлые на чёрном фоне, тёмные на белом
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(statusBarStyle = barStyle(darkTheme), navigationBarStyle = barStyle(darkTheme))
            }

            MessengerTheme(darkTheme = darkTheme) {
                MessengerApp(
                    store = store,
                    savedAccount = savedAccount,
                    darkTheme = darkTheme,
                    onToggleTheme = {
                        darkTheme = !darkTheme
                        store.saveDarkTheme(darkTheme)
                    },
                )
            }
        }
    }

    private fun barStyle(dark: Boolean): SystemBarStyle =
        if (dark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
}

/** Экраны приложения по порядку появления. */
enum class Screen { Welcome, Registration, Code, Profile, Chats }

@Composable
fun MessengerApp(
    store: AccountStore,
    savedAccount: SavedAccount?,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    // Surface красит весь экран цветом фона из темы и задаёт цвет текста
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        // Если аккаунт уже сохранён — сразу открываем чаты, без регистрации
        var screen by rememberSaveable {
            mutableStateOf(if (savedAccount != null) Screen.Chats else Screen.Welcome)
        }
        val screenStates = rememberSaveableStateHolder()
        val scope = rememberCoroutineScope()

        // Куда отправили код: номер телефона или почта
        var authMethod by rememberSaveable { mutableStateOf(AuthMethod.Phone) }
        var destination by rememberSaveable { mutableStateOf(savedAccount?.contact.orEmpty()) }
        var userName by rememberSaveable { mutableStateOf(savedAccount?.name.orEmpty()) }
        var userHandle by rememberSaveable { mutableStateOf(savedAccount?.username.orEmpty()) }
        var userAvatar by rememberSaveable {
            mutableStateOf(savedAccount?.avatarPath?.let { Uri.fromFile(File(it)) })
        }

        // Дата регистрации
        var createdAt by rememberSaveable { mutableStateOf(savedAccount?.createdAt ?: 0L) }
        // Фон баннера профиля
        var bannerColor by rememberSaveable { mutableStateOf(savedAccount?.bannerColor ?: -1) }
        var bannerImage by rememberSaveable { mutableStateOf(savedAccount?.bannerImage) }

        // Окно «Вы точно хотите покинуть Space?»
        var showExitDialog by rememberSaveable { mutableStateOf(false) }
        val activity = LocalContext.current as? Activity

        // Свайп «назад» или кнопка «Назад» на нижней панели — показываем окно
        BackHandler(enabled = !showExitDialog) { showExitDialog = true }
        // Если окно уже открыто — «назад» просто закрывает его
        BackHandler(enabled = showExitDialog) { showExitDialog = false }

        // Данные пользователя для главного экрана — пересоздаются, только когда меняются
        val user = remember(userName, userHandle, destination, userAvatar, createdAt, bannerColor, bannerImage) {
            UserInfo(
                name = userName,
                username = userHandle,
                contact = destination,
                avatar = userAvatar,
                createdAt = createdAt,
                bannerColor = bannerColor,
                bannerImage = bannerImage,
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Плавный переход между экранами: новый экран мягко выезжает и проявляется,
            // старый — уезжает в другую сторону и гаснет. Назад — в обратную сторону.
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    val slide = tween<IntOffset>(durationMillis = 400, easing = FastOutSlowInEasing)
                    (slideInHorizontally(slide) { width -> direction * width / 4 } +
                        fadeIn(tween(350, delayMillis = 60))) togetherWith
                        (slideOutHorizontally(slide) { width -> -direction * width / 4 } +
                            fadeOut(tween(200)))
                },
                label = "screen",
            ) { target ->
                // Каждый экран помнит своё состояние — например, введённый номер
                // остаётся на месте, если вернуться с экрана кода через «Изменить»
                screenStates.SaveableStateProvider(target.name) {
                    when (target) {
                        Screen.Welcome -> WelcomeScreen(
                            darkTheme = darkTheme,
                            onToggleTheme = onToggleTheme,
                            onStartRegistration = { screen = Screen.Registration },
                        )

                        // Номер телефона или почта; «Продолжить» ведёт к вводу кода
                        Screen.Registration -> RegistrationScreen(
                            onContinue = { method, dest ->
                                authMethod = method
                                destination = dest
                                screen = Screen.Code
                            },
                        )

                        // «Проверьте сообщение в Telegram» / «Проверьте почту»
                        Screen.Code -> CodeScreen(
                            method = authMethod,
                            destination = destination,
                            onChangeDestination = {
                                // Экран кода откроется заново: пустые ячейки и новый таймер
                                screenStates.removeState(Screen.Code.name)
                                screen = Screen.Registration
                            },
                            onVerified = { screen = Screen.Profile },
                        )

                        // Аватар, имя и ник; «Готово» сохраняет аккаунт и ведёт к чатам
                        Screen.Profile -> ProfileScreen(
                            onDone = { name, handle, avatar ->
                                userName = name
                                userHandle = handle
                                userAvatar = avatar
                                createdAt = System.currentTimeMillis()
                                screen = Screen.Chats
                                // Сохраняем в базу в фоне: фото копируется к себе
                                val contact = destination
                                scope.launch(Dispatchers.IO) {
                                    val avatarPath = avatar?.let { store.copyAvatar(it) }
                                    store.saveAccount(SavedAccount(name, handle, contact, avatarPath))
                                }
                            },
                        )

                        // Главный экран: вкладки и нижняя панель
                        Screen.Chats -> MainScreen(
                            user = user,
                            darkTheme = darkTheme,
                            onToggleTheme = onToggleTheme,
                            onBanner = { id, image ->
                                bannerColor = id
                                bannerImage = image
                                scope.launch(Dispatchers.IO) { store.saveBanner(id, image) }
                            },
                            onChangeAvatar = { uri ->
                                // Фото копируется к себе в фоне, потом показывается везде
                                scope.launch {
                                    val path = withContext(Dispatchers.IO) { store.updateAvatar(uri) }
                                    if (path != null) userAvatar = Uri.fromFile(File(path))
                                }
                            },
                            onLogout = {
                                // Выход: стираем аккаунт и начинаем заново
                                store.clearAccount()
                                userName = ""
                                userHandle = ""
                                userAvatar = null
                                destination = ""
                                createdAt = 0L
                                bannerColor = -1
                                bannerImage = null
                                listOf(Screen.Registration, Screen.Code, Screen.Profile, Screen.Chats)
                                    .forEach { screenStates.removeState(it.name) }
                                screen = Screen.Welcome
                            },
                        )
                    }
                }
            }

            ExitConfirmDialog(
                visible = showExitDialog,
                // «Да» — выходим из приложения. Незаконченная регистрация сбрасывается,
                // а сохранённый аккаунт остаётся — при следующем запуске сразу откроются чаты
                onConfirm = {
                    showExitDialog = false
                    activity?.finish()
                },
                // «Нет» — остаёмся там же
                onDismiss = { showExitDialog = false },
            )
        }
    }
}

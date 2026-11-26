package com.example.messenger.ui.main

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import androidx.compose.runtime.Immutable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.messenger.ui.auth.rememberImageFromUri
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.pressScale
import androidx.activity.compose.BackHandler
import com.example.messenger.ui.components.ConfirmDialog

/** Вкладки нижней плашки — в том порядке, в каком они стоят на экране. */
enum class MainTab(val title: String, val icon: Int) {
    Home("Главная", R.drawable.ic_home),       // домик — главное меню: посты в стиле Twitter
    Chats("Чаты", R.drawable.ic_chats),
    Feed("Лента", R.drawable.ic_compass),     // здесь пишут посты
    Settings("Настройки", R.drawable.ic_settings),
    Contacts("Мои контакты", R.drawable.ic_contacts),
    Profile("Профиль", R.drawable.ic_account), // на панели вместо значка — аватар
}

/** Данные пользователя, которые он ввёл при регистрации. */
@Immutable
data class UserInfo(
    val name: String,
    val username: String,
    val contact: String,
    val avatar: Uri?,
    val createdAt: Long = 0L,
    val bannerColor: Int = -1,
    val bannerImage: String? = null,   // свой фон баннера (путь к PNG/JPG); важнее цвета
)

/** Заголовок на всех вкладках — название приложения. */
const val AppTitle = "Space"

/** Отступ снизу у содержимого вкладок, чтобы плашка его не закрывала. */
val BottomBarSpace = 86.dp

/**
 * Главный экран после регистрации: содержимое выбранной вкладки
 * и парящая плашка со скруглёнными краями внизу.
 */
@Composable
fun MainScreen(
    user: UserInfo,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit,
    onChangeAvatar: (Uri) -> Unit,
    onBanner: (colorId: Int, imagePath: String?) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.Home) }
    var bannerSheet by rememberSaveable { mutableStateOf(false) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = confirmLogout) { confirmLogout = false }
    val userPhoto = rememberImageFromUri(user.avatar)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(250)) + scaleIn(initialScale = 0.97f, animationSpec = tween(250))) togetherWith
                    fadeOut(tween(150))
            },
            label = "mainTab",
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) { current ->
            when (current) {
                MainTab.Profile -> ProfileTab(
                    user = user,
                    photo = userPhoto,
                    onChangeAvatar = onChangeAvatar,
                    onChangeBanner = { bannerSheet = true },
                )
                MainTab.Home -> HomeTab(user = user, photo = userPhoto, onOpenFeed = { tab = MainTab.Feed })
                MainTab.Chats -> ChatsTab(user)
                MainTab.Feed -> FeedTab(user = user, photo = userPhoto, onOpenHome = { tab = MainTab.Home })
                MainTab.Settings -> SettingsTab(darkTheme = darkTheme, onToggleTheme = onToggleTheme, onLogout = { confirmLogout = true })
                MainTab.Contacts -> ContactsTab(user)
            }
        }

        SpaceBottomBar(
            selected = tab,
            onSelect = { tab = it },
            unread = remember(user.name) { unreadTotal(user.name) },
            userName = user.name,
            userPhoto = userPhoto,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
        )

        // «Вы точно хотите выйти?» — по центру, поверх нижней панели
        ConfirmDialog(
            visible = confirmLogout,
            title = "Вы точно хотите выйти?",
            text = "Перед выходом из аккаунта рекомендуется запомнить свой двухфакторный пароль (2FA) " +
                "или не терять доступ к аккаунту в Telegram или к почте.",
            confirmText = "Выйти",
            dismissText = "Отмена",
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false },
        )

        // «Изменить фон» — экран на весь экран: предпросмотр сверху, цвета снизу
        BannerColorScreen(
            visible = bannerSheet,
            selected = user.bannerColor,
            selectedImage = user.bannerImage,
            userName = user.name,
            photo = userPhoto,
            onApply = onBanner,
            onDismiss = { bannerSheet = false },
        )
    }
}

/**
 * Нижняя панель — компактная «таблетка» по центру, только значки, без подписей.
 * Выбранная вкладка подсвечивается капсулой; при смене вкладки
 * подсветка «переползает» к новой.
 * У «Чатов» — счётчик непрочитанных, у «Профиля» — аватар вместо значка.
 */
@Composable
private fun SpaceBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    unread: Int,
    userName: String,
    userPhoto: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(29.dp)
    Box(
        modifier = modifier
            .width(BarItemWidth * MainTab.entries.size + 8.dp)
            .height(58.dp)
            .shadow(elevation = 16.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(colors.surfaceVariant.copy(alpha = 0.96f))
            .border(1.dp, colors.outline.copy(alpha = 0.3f), shape)
            .padding(4.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val count = MainTab.entries.size
            val itemWidth = maxWidth / count
            val target = selected.ordinal

            // «Переползание» подсветки: передний край бежит к новой вкладке быстро,
            // задний подтягивается медленнее — подсветка растягивается, как гусеница,
            // а на месте мягко сжимается с пружинкой
            var previous by remember { mutableIntStateOf(target) }
            val movingRight = target >= previous
            val fast = spring<Dp>(dampingRatio = 0.75f, stiffness = 700f)
            val slow = spring<Dp>(dampingRatio = 0.75f, stiffness = 200f)
            val left by animateDpAsState(
                targetValue = itemWidth * target,
                animationSpec = if (movingRight) slow else fast,
                label = "indicatorLeft",
            )
            val right by animateDpAsState(
                targetValue = itemWidth * (target + 1),
                animationSpec = if (movingRight) fast else slow,
                label = "indicatorRight",
            )
            SideEffect { previous = target }

            // Общая подсветка под выбранной вкладкой
            Box(
                modifier = Modifier
                    .offset(x = left)
                    .width((right - left).coerceAtLeast(0.dp))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(25.dp))
                    .background(colors.onSurface.copy(alpha = 0.10f)),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { item ->
                    BottomBarItem(
                        tab = item,
                        selected = item == selected,
                        onClick = { onSelect(item) },
                        badge = if (item == MainTab.Chats) unread else 0,
                        userName = userName,
                        userPhoto = userPhoto,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    badge: Int,
    userName: String,
    userPhoto: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val tint by animateColorAsState(
        targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
        animationSpec = tween(200),
        label = "tabTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "tabIcon",
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .pressScale(interaction, pressedScale = 0.88f)
            .clip(RoundedCornerShape(25.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        ) {
            if (tab == MainTab.Profile) {
                // Аватар вместо значка; у выбранной вкладки — тонкое кольцо
                GradientAvatar(
                    name = userName,
                    size = 24.dp,
                    image = userPhoto,
                    modifier = Modifier.border(
                        width = if (selected) 1.5.dp else 0.dp,
                        color = if (selected) colors.onSurface else Color.Transparent,
                        shape = CircleShape,
                    ),
                )
            } else {
                Icon(
                    painter = painterResource(tab.icon),
                    contentDescription = tab.title,
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
            if (badge > 0) {
                // Счётчик непрочитанных на значке
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 10.dp, y = (-6).dp)
                        .height(16.dp)
                        .widthIn(min = 16.dp)
                        .clip(CircleShape)
                        .background(colors.onBackground)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (badge > 999) "999+" else badge.toString(),
                        color = colors.background,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Ширина одной вкладки на панели. */
private val BarItemWidth = 52.dp

/** Заголовок вкладки: крупный, слева; справа — место под кнопки. */
@Composable
fun TabHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            fontFamily = com.example.messenger.ui.theme.Unbounded,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

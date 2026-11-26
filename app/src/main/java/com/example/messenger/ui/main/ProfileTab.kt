package com.example.messenger.ui.main

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.layout.ContentScale
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.example.messenger.data.AccountStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.lerp
import java.util.Calendar
import com.example.messenger.R
import com.example.messenger.ui.auth.rememberImageFromUri
import java.io.File
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.Unbounded

/** Доля высоты экрана под баннер сверху. */
private const val BannerFraction = 0.19f

/** Размер аватара в профиле. */
private val AvatarSize = 100.dp

/** Цвета в духе Discord: кнопка «Изменить профиль» и точка «в сети». */
private val DiscordBlurple = Color(0xFF5865F2)
private val DiscordOnline = Color(0xFF23A55A)

/** Discord-дизайн: аватар слева, высота баннера под строкой состояния. */
private val DiscordAvatarSize = 92.dp
private val DiscordBannerHeight = 116.dp

/**
 * Вкладка «Профиль». Два дизайна, переключаются в меню из трёх точек:
 *
 * Обычный (Space): баннер-карточка со скруглёнными краями (~19% экрана), аватар по центру
 * на его нижней границе, имя под ним и плашка «Имя / Юзернейм / Номер».
 *
 * Discord-дизайн: баннер во всю ширину, аватар слева с точкой «в сети», имя и юзернейм слева,
 * кнопка «Изменить профиль», карточки «В Space с» и «Аккаунт».
 *
 * Фон баннера — как в Telegram: радиальный градиент из-за аватара (центр — второй цвет, края — первый),
 * или своё изображение. В меню из трёх точек: «Изменить фон» и «Discord-дизайн».
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ProfileTab(
    user: UserInfo,
    photo: ImageBitmap?,
    onChangeAvatar: (Uri) -> Unit,
    onChangeBanner: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { AccountStore(context) }
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var discord by rememberSaveable { mutableStateOf(store.loadProfileStyle() == "discord") }
    BackHandler(enabled = menuOpen) { menuOpen = false }

    // Цвета баннера; смена — плавная, как в Telegram (350 мс, EASE_OUT_QUINT)
    val profileColor = profileColorById(user.bannerColor)
    // Свой фон (PNG/JPG) важнее цвета
    val bannerImage = rememberImageFromUri(user.bannerImage?.let { Uri.fromFile(File(it)) })
    val edge by animateColorAsState(
        targetValue = profileColor?.edge(dark) ?: colors.surfaceVariant,
        animationSpec = tween(350, easing = EaseOutQuint),
        label = "bannerEdge",
    )
    val center by animateColorAsState(
        targetValue = profileColor?.center(dark) ?: colors.surfaceVariant,
        animationSpec = tween(350, easing = EaseOutQuint),
        label = "bannerCenter",
    )
    val banner = BannerLook(
        center = { center },
        edge = { edge },
        image = bannerImage,
        filled = profileColor != null || user.bannerImage != null,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 6.dp
        val screenHeight = maxHeight

        Crossfade(
            targetState = discord,
            animationSpec = tween(300),
            label = "profileStyle",
        ) { isDiscord ->
            if (isDiscord) {
                DiscordProfile(
                    user = user,
                    photo = photo,
                    banner = banner,
                    onMore = { menuOpen = !menuOpen },
                )
            } else {
                SpaceProfile(
                    user = user,
                    photo = photo,
                    banner = banner,
                    screenHeight = screenHeight,
                    top = top,
                    onMore = { menuOpen = !menuOpen },
                )
            }
        }

        // Окошко из трёх точек: тап мимо закрывает
        if (menuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        menuOpen = false
                    },
            )
        }
        MoreMenu(
            visible = menuOpen,
            discord = discord,
            onChangeBanner = {
                menuOpen = false
                onChangeBanner()
            },
            onToggleDiscord = {
                menuOpen = false
                discord = !discord
                store.saveProfileStyle(if (discord) "discord" else "space")
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = top + 48.dp, end = 14.dp),
        )
    }
}

/** Как выглядит баннер: цвета градиента (читаются при отрисовке), своё изображение, есть ли заливка. */
private class BannerLook(
    val center: () -> Color,
    val edge: () -> Color,
    val image: ImageBitmap?,
    val filled: Boolean,
)

/** Радиальный градиент Telegram: радиус 192dp, центр — за аватаром (focusX — его положение по горизонтали). */
private fun Modifier.bannerGradient(banner: BannerLook, focusX: Density.(width: Float) -> Float): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            colors = listOf(banner.center(), banner.edge()),
            center = Offset(this.focusX(size.width), size.height),
            radius = 192.dp.toPx(),
        ),
    )
}

/** Кнопка «три точки». В Discord-дизайне — на тёмном полупрозрачном кружке. */
@Composable
private fun MoreButton(tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier, backdrop: Color? = null) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(if (backdrop != null) 36.dp else 44.dp)
            .pressScale(interaction, pressedScale = 0.85f)
            .clip(CircleShape)
            .then(if (backdrop != null) Modifier.background(backdrop) else Modifier)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_more),
            contentDescription = "Ещё",
            tint = tint,
            modifier = Modifier.size(if (backdrop != null) 20.dp else 24.dp),
        )
    }
}

/** Обычный дизайн Space: всё по центру. */
@Composable
private fun SpaceProfile(
    user: UserInfo,
    photo: ImageBitmap?,
    banner: BannerLook,
    screenHeight: Dp,
    top: Dp,
    onMore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cardHeight = (screenHeight * BannerFraction - top).coerceAtLeast(56.dp)
    val bannerBottom = top + cardHeight

    Box(modifier = Modifier.fillMaxSize()) {
        // Баннер: радиальный градиент с центром за аватаром, радиус 192dp — как в Telegram
        Box(
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp, top = top)
                .fillMaxWidth()
                .height(cardHeight)
                .clip(RoundedCornerShape(24.dp))
                .bannerGradient(banner) { it / 2f },
        ) {
            BannerImageLayer(banner.image)
            // Три точки справа сверху
            MoreButton(
                tint = if (banner.filled) Color.White else colors.onSurface,
                onClick = onMore,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp),
            )
        }

        // Аватар по центру, наполовину заходит на баннер; кольцо цвета фона отделяет его
        Appear(
            index = 0,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = bannerBottom - (AvatarSize / 2) - 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(AvatarSize + 8.dp)
                    .clip(CircleShape)
                    .background(colors.background)
                    .padding(4.dp),
            ) {
                GradientAvatar(name = user.name, size = AvatarSize, image = photo)
            }
        }

        // Имя — по центру, чуть ниже аватара
        Appear(
            index = 1,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = bannerBottom + (AvatarSize / 2) + 4.dp + 12.dp)
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = user.name,
                color = colors.onBackground,
                fontSize = 20.sp,
                fontFamily = Unbounded,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Имя, юзернейм и номер — плашка со скруглёнными краями под именем
        Appear(
            index = 2,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = bannerBottom + (AvatarSize / 2) + 4.dp + 12.dp + 28.dp + 20.dp),
        ) {
            ProfileInfoCard(user)
        }
    }
}

/**
 * Discord-дизайн: баннер во всю ширину (заходит под строку состояния), аватар слева с точкой «в сети»,
 * имя и юзернейм слева, кнопка «Изменить профиль», карточки «В Space с» и «Аккаунт».
 */
@Composable
private fun DiscordProfile(
    user: UserInfo,
    photo: ImageBitmap?,
    banner: BannerLook,
    onMore: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val ring = 6.dp
    val avatarBox = DiscordAvatarSize + ring * 2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // Баннер во всю ширину; центр градиента — за аватаром слева
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBar + DiscordBannerHeight)
                .clipToBounds()
                .bannerGradient(banner) { 16.dp.toPx() + avatarBox.toPx() / 2f },
        ) {
            BannerImageLayer(banner.image)
            MoreButton(
                tint = Color.White,
                backdrop = Color.Black.copy(alpha = 0.35f),
                onClick = onMore,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusBar + 8.dp, end = 12.dp),
            )
        }

        // Аватар слева: верхняя половина — на баннере, кольцо цвета фона, точка «в сети»
        Box(modifier = Modifier.fillMaxWidth().height(avatarBox / 2)) {
            Appear(
                index = 0,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .offset(y = -(avatarBox / 2)),
            ) {
                Box(modifier = Modifier.size(avatarBox)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(colors.background)
                            .padding(ring),
                    ) {
                        GradientAvatar(name = user.name, size = DiscordAvatarSize, image = photo)
                    }
                    // В сети
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-4).dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.background)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(DiscordOnline),
                    )
                }
            }
        }

        // Имя и юзернейм — слева
        Appear(index = 1) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Text(
                    text = user.name,
                    color = colors.onBackground,
                    fontSize = 22.sp,
                    fontFamily = Unbounded,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                // Юзернейм: с собачкой, чуть крупнее и чуть левее — по линии буквы имени
                Text(
                    text = "@" + user.username,
                    color = colors.onSurfaceVariant,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(x = (-2).dp),
                )
            }
        }

        // Кнопка «Изменить профиль»
        Appear(index = 2) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    .fillMaxWidth()
                    .height(42.dp)
                    .pressScale(interaction, pressedScale = 0.97f)
                    .clip(RoundedCornerShape(21.dp))
                    .background(DiscordBlurple)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current) {
                        Toast.makeText(context, "Скоро появится", Toast.LENGTH_SHORT).show()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Изменить профиль", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // «В Space с» — дата создания аккаунта и сколько уже в Space
        if (user.createdAt > 0L) {
            Appear(index = 3) {
                JoinedCard(
                    createdAt = user.createdAt,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp),
                )
            }
        }

        // «Аккаунт» — имя, юзернейм и номер
        Appear(index = 4) {
            Column(modifier = Modifier.padding(top = 20.dp)) {
                DiscordHeader("Аккаунт", modifier = Modifier.padding(start = 32.dp, bottom = 8.dp))
                ProfileInfoCard(user)
            }
        }

        Spacer(Modifier.height(BottomBarSpace + 16.dp))
    }
}

/**
 * Плашка «В Space с»: дата создания аккаунта крупно, под ней — сколько уже в Space
 * («Первый день в Space», «5 дней в Space», «1 год и 2 месяца в Space»).
 * Справа — календарь на подложке цвета Discord; фон плашки слегка переливается к нему.
 */
@Composable
private fun JoinedCard(createdAt: Long, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val date = remember(createdAt) {
        SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(Date(createdAt))
    }
    val age = remember(createdAt) { spaceAge(createdAt) }
    val accent = if (dark) Color(0xFF8C95FF) else DiscordBlurple
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(colors.surfaceVariant, lerp(colors.surfaceVariant, DiscordBlurple, if (dark) 0.16f else 0.10f)),
                ),
            )
            .border(1.dp, DiscordBlurple.copy(alpha = if (dark) 0.22f else 0.16f), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            DiscordHeader("В Space с")
            Spacer(Modifier.height(6.dp))
            Text(
                text = date,
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(7.dp))
                Text(age, color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        // Календарь справа — на подложке цвета Discord
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DiscordBlurple.copy(alpha = if (dark) 0.22f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_line),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** Сколько уже в Space: по календарным дням, с правильными окончаниями. */
private fun spaceAge(createdAt: Long): String {
    fun startOfDay(ms: Long) = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val days = ((startOfDay(System.currentTimeMillis()) - startOfDay(createdAt)) / 86_400_000L).toInt()
    fun plural(n: Int, one: String, few: String, many: String): String {
        val m100 = n % 100
        val m10 = n % 10
        return when {
            m100 in 11..14 -> many
            m10 == 1 -> one
            m10 in 2..4 -> few
            else -> many
        }
    }
    return when {
        days <= 0 -> "Первый день в Space"
        days < 30 -> "$days ${plural(days, "день", "дня", "дней")} в Space"
        days < 365 -> {
            val months = days / 30
            "$months ${plural(months, "месяц", "месяца", "месяцев")} в Space"
        }
        else -> {
            val years = days / 365
            val months = (days % 365) / 30
            val y = "$years ${plural(years, "год", "года", "лет")}"
            if (months > 0) "$y и $months ${plural(months, "месяц", "месяца", "месяцев")} в Space" else "$y в Space"
        }
    }
}

/** Заголовок раздела в стиле Discord: мелкие заглавные буквы. */
@Composable
private fun DiscordHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        modifier = modifier,
    )
}

/**
 * Окошко рядом с тремя точками: вырастает из угла с пружинкой, сжимается обратно при закрытии.
 * Пункты: «Изменить фон» и «Discord-дизайн» (галочка — включён).
 */
@Composable
private fun MoreMenu(
    visible: Boolean,
    discord: Boolean,
    onChangeBanner: () -> Unit,
    onToggleDiscord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val corner = TransformOrigin(1f, 0f)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(
            initialScale = 0.6f,
            transformOrigin = corner,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        ) + fadeIn(tween(160)),
        exit = scaleOut(targetScale = 0.6f, transformOrigin = corner, animationSpec = tween(160)) + fadeOut(tween(140)),
    ) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = 220.dp)
                .shadow(elevation = 18.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.outline.copy(alpha = 0.3f), shape)
                .padding(vertical = 6.dp),
        ) {
            MenuItem(R.drawable.ic_palette, "Изменить фон", onClick = onChangeBanner)
            MenuItem(R.drawable.ic_profile_layout, "Discord-дизайн", checked = discord, onClick = onToggleDiscord)
        }
    }
}

@Composable
private fun MenuItem(icon: Int, title: String, onClick: () -> Unit, checked: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(title, color = colors.onSurface, fontSize = 16.sp, modifier = Modifier.weight(1f))
        // Место под галочку есть всегда, чтобы ширина окошка не прыгала
        Box(modifier = Modifier.padding(start = 12.dp).size(20.dp), contentAlignment = Alignment.Center) {
            if (checked) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "Включён",
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Своё изображение на баннере: обрезается по размеру баннера и плавно проявляется. */
@Composable
fun BoxScope.BannerImageLayer(image: ImageBitmap?) {
    Crossfade(
        targetState = image,
        animationSpec = tween(350, easing = EaseOutQuint),
        modifier = Modifier.matchParentSize(),
        label = "bannerImage",
    ) { img ->
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Плашка с данными аккаунта: имя, юзернейм, номер (или почта). Нажатие копирует значение. */
@Composable
private fun ProfileInfoCard(user: UserInfo) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    fun copy(text: String, done: String) {
        clipboard.setText(AnnotatedString(text))
        // С Android 13 система сама показывает, что текст скопирован
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
        }
    }
    val isEmail = '@' in user.contact
    SettingsGroup {
        InfoRow(R.drawable.ic_person_line, user.name, "Имя") { copy(user.name, "Имя скопировано") }
        InfoDivider()
        val handle = "@" + user.username
        InfoRow(R.drawable.ic_at, handle, "Юзернейм") { copy(handle, "Юзернейм скопирован") }
        if (user.contact.isNotBlank()) {
            InfoDivider()
            if (isEmail) {
                InfoRow(R.drawable.ic_mail_line, user.contact, "Почта") { copy(user.contact, "Почта скопирована") }
            } else {
                InfoRow(R.drawable.ic_phone_line, user.contact, "Номер телефона") { copy(user.contact, "Номер скопирован") }
            }
        }
    }
}

/** Строка плашки: значок, значение и подпись под ним. */
@Composable
private fun InfoRow(icon: Int, value: String, caption: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                color = colors.onSurface,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                color = colors.onSurfaceVariant,
                fontSize = 12.5.sp,
            )
        }
    }
}

@Composable
private fun InfoDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        modifier = Modifier.padding(start = 54.dp),
    )
}

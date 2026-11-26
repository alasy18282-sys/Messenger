package com.example.messenger.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.ErrorColor
import com.example.messenger.ui.theme.SuccessColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.messenger.data.AccountStore
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Вкладка «Настройки». Справа в шапке: кубики, круг, плашки — вид настроек
 * (плитки, круги, стандартный список плашками), за ними луна — тема. Вид запоминается.
 */
@Composable
fun SettingsTab(darkTheme: Boolean, onToggleTheme: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AccountStore(context) }
    var view by remember { mutableStateOf(SettingsView.of(store.loadSettingsView())) }
    fun pick(v: SettingsView) {
        if (view == v) return
        view = v
        store.saveSettingsView(v.key)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabHeader(title = AppTitle) {
            ViewModeIcon(R.drawable.ic_grid, "Плитки", view == SettingsView.Cubes) { pick(SettingsView.Cubes) }
            ViewModeIcon(R.drawable.ic_shape_circle, "Круги", view == SettingsView.Circles) { pick(SettingsView.Circles) }
            ViewModeIcon(R.drawable.ic_list, "Стандартный режим", view == SettingsView.List) { pick(SettingsView.List) }
            ThemeMoonButton(darkTheme = darkTheme, onToggle = onToggleTheme)
        }
        Spacer(Modifier.height(8.dp))
        AnimatedContent(
            targetState = view,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 60)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = EaseOutQuint))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 1.03f, animationSpec = tween(160)))
            },
            label = "settingsView",
        ) { v ->
            when (v) {
                SettingsView.List -> SettingsList(darkTheme, onToggleTheme, onLogout)
                SettingsView.Cubes -> SettingsTiles(darkTheme, onToggleTheme, onLogout)
                SettingsView.Circles -> SettingsCircles(darkTheme, onToggleTheme, onLogout)
            }
        }
        Spacer(Modifier.height(BottomBarSpace))
    }
}

/**
 * Значок вида в шапке: без подложки; у выбранного снизу маленькая точка,
 * при выборе значок слегка «подпрыгивает».
 */
@Composable
private fun ViewModeIcon(icon: Int, description: String, active: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val dot by animateFloatAsState(if (active) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "modeDot")
    val bump by animateFloatAsState(if (active) 1.12f else 1f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "modeBump")
    Box(
        modifier = Modifier
            .size(40.dp)
            .pressScale(interaction, pressedScale = 0.85f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = bump
                    scaleY = bump
                },
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .size(5.dp)
                .graphicsLayer {
                    scaleX = dot
                    scaleY = dot
                    alpha = dot
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onBackground),
        )
    }
}

@Composable
private fun ThemeSwitch(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    Switch(
        checked = darkTheme,
        onCheckedChange = { onToggleTheme() },
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = SuccessColor,
            checkedBorderColor = SuccessColor,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = MaterialTheme.colorScheme.outline,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

/** Стандартный вид — плашками, по разделам с мини-заголовками. */
@Composable
private fun SettingsList(darkTheme: Boolean, onToggleTheme: () -> Unit, onLogout: () -> Unit) {
    Column {
        Appear(index = 0) {
            Column {
                SectionTitle("Кастомные функции")
                SettingsGroup {
                    SettingsRow(
                        icon = R.drawable.ic_custom,
                        title = "Кастомные настройки",
                        subtitle = "Дополнительные функции Space",
                        value = "Скоро",
                        onClick = {},
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Appear(index = 1) {
            Column {
                SectionTitle("Аккаунт")
                SettingsGroup {
                    SettingsRow(
                        icon = R.drawable.ic_lock,
                        title = "Конфиденциальность",
                        subtitle = "Время онлайна, скрытие номера и т. д.",
                        value = "Скоро",
                        onClick = {},
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = R.drawable.ic_profile_edit,
                        title = "Изменение профиля",
                        subtitle = "Смена имени и юзернейма, описание",
                        value = "Скоро",
                        onClick = {},
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = R.drawable.ic_devices,
                        title = "Сессии",
                        subtitle = "Сессии в аккаунте, завершение сессий",
                        value = "Скоро",
                        onClick = {},
                    )
                    SettingsDivider()
                    // Сначала спросит «Вы точно хотите выйти?»
                    SettingsRow(
                        icon = R.drawable.ic_close,
                        title = "Выйти из аккаунта",
                        titleColor = ErrorColor,
                        onClick = onLogout,
                        trailing = {},
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Appear(index = 2) {
            Column {
                SectionTitle("Оформление")
                SettingsGroup {
                    SettingsRow(
                        icon = R.drawable.ic_moon,
                        title = "Тёмная тема",
                        onClick = onToggleTheme,
                        trailing = { ThemeSwitch(darkTheme, onToggleTheme) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = R.drawable.ic_customize,
                        title = "Кастомизация мессенджера",
                        subtitle = "Цвета, значок приложения и внешний вид",
                        value = "Скоро",
                        onClick = {},
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = R.drawable.ic_chat_settings,
                        title = "Настройки чатов",
                        subtitle = "Фон, размер текста, вид сообщений",
                        value = "Скоро",
                        onClick = {},
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Appear(index = 3) {
            Column {
                SectionTitle("Приложение")
                SettingsGroup {
                    SettingsRow(
                        icon = R.drawable.ic_bell,
                        title = "Уведомления",
                        subtitle = "Звук, включение и выключение уведомлений",
                        value = "Скоро",
                        onClick = {},
                    )
                    SettingsDivider()
                    SettingsRow(icon = R.drawable.ic_info, title = "О Space", value = "0.1", onClick = {})
                }
            }
        }
    }
}

/** Мини-заголовок раздела над плашкой. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 32.dp, bottom = 8.dp),
    )
}

/** Вид плитками: большие квадратные карточки по две в ряд, «Кастомные настройки» и «Выйти» — во всю ширину. */
@Composable
private fun SettingsTiles(darkTheme: Boolean, onToggleTheme: () -> Unit, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Appear(index = 0) {
            WideTile(R.drawable.ic_custom, "Кастомные настройки", value = "Скоро", onClick = {})
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Appear(index = 1, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_moon, "Тёмная тема", if (darkTheme) "Включена" else "Выключена", onClick = onToggleTheme) {
                    ThemeSwitch(darkTheme, onToggleTheme)
                }
            }
            Appear(index = 2, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_customize, "Кастоми\u00ADзация мессен\u00ADджера", "Скоро", onClick = {})
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Appear(index = 3, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_chat_settings, "Настройки чатов", "Скоро", onClick = {})
            }
            Appear(index = 4, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_bell, "Уведомления", "Скоро", onClick = {})
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Appear(index = 5, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_lock, "Конфиденци\u00ADальность", "Скоро", onClick = {})
            }
            Appear(index = 6, modifier = Modifier.weight(1f)) {
                SettingsTile(R.drawable.ic_info, "О Space", "Версия 0.1", onClick = {})
            }
        }
        Appear(index = 7) {
            WideTile(R.drawable.ic_close, "Выйти из аккаунта", tint = ErrorColor, onClick = onLogout)
        }
    }
}

/** Широкая плашка во всю ширину: значок, название и (если есть) значение справа. */
@Composable
private fun WideTile(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    value: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .pressScale(interaction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceVariant)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            title,
            color = tint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(value, color = colors.onSurfaceVariant, fontSize = 14.sp)
        }
    }
}

/** Плитка: значок сверху слева, справа сверху — доп. элемент (переключатель), внизу название и значение. */
@Composable
private fun SettingsTile(
    icon: Int,
    title: String,
    value: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceVariant)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(30.dp))
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.weight(1f))
        Text(
            title,
            color = colors.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 20.sp,
            // Длинные слова переносятся по слогам («Конфиденци-альность»)
            style = TextStyle(hyphens = Hyphens.Auto),
        )
        Spacer(Modifier.height(2.dp))
        Text(value, color = colors.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
    }
}

/** Значок в шапке вкладки: без подложки, мягкое нажатие. */
@Composable
fun HeaderIcon(icon: Int, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .pressScale(interaction, pressedScale = 0.85f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Луна в шапке: показывает текущую тему (тёмная — луна, светлая — солнце)
 * и переключает её; значки сменяются с пружинкой и поворотом.
 */
@Composable
private fun ThemeMoonButton(darkTheme: Boolean, onToggle: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .pressScale(interaction, pressedScale = 0.85f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = darkTheme,
            transitionSpec = {
                (scaleIn(initialScale = 0.4f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f)) +
                    fadeIn(tween(200))) togetherWith (scaleOut(targetScale = 0.4f, animationSpec = tween(160)) + fadeOut(tween(160)))
            },
            label = "headerMoon",
        ) { dark ->
            Icon(
                painter = painterResource(if (dark) R.drawable.ic_moon else R.drawable.ic_sun),
                contentDescription = if (dark) "Тёмная тема включена" else "Светлая тема включена",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Группа строк настроек — одна скруглённая плашка. */
@Composable
fun SettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        modifier = Modifier.padding(start = 54.dp),
    )
}

/** Строка настроек: значок (без подложки), название, значение или переключатель справа. */
@Composable
fun SettingsRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
    } else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = titleColor ?: colors.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor ?: colors.onSurface,
                fontSize = 16.sp,
            )
            // Описание — чуть ниже названия, мелко и серым
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (value != null) {
            Text(value, color = colors.onSurfaceVariant, fontSize = 14.sp, maxLines = 1)
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

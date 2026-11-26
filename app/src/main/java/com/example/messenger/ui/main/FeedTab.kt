package com.example.messenger.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.data.AccountStore
import com.example.messenger.data.HomePost
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.ErrorColor
import kotlinx.coroutines.delay

/** 1240 → «1,2K», 48000 → «48K». */
fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000f).replace('.', ',').replace(",0M", "M")
    n >= 10_000 -> "${n / 1000}K"
    n >= 1_000 -> String.format("%.1fK", n / 1000f).replace('.', ',').replace(",0K", "K")
    else -> n.toString()
}

/** Зелёная галочка «опубликовано». */
private val DoneGreen = Color(0xFF00BA7C)

/**
 * Вкладка «Лента» (компас) — здесь пишут посты.
 * Плашка «Новый пост» в стиле Twitter: аватар, поле «Что нового?», кружок-счётчик до 280 символов
 * и синяя «Опубликовать». Опубликованный пост появляется на «Главной» (домик).
 */
@Composable
fun FeedTab(user: UserInfo, photo: ImageBitmap?, onOpenHome: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AccountStore(context) }
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    var text by rememberSaveable { mutableStateOf("") }
    // Сколько постов опубликовано за этот заход — плашка «Опубликовано» показывается после каждого
    var publishedCount by remember { mutableIntStateOf(0) }
    var showDone by remember { mutableStateOf(false) }
    LaunchedEffect(publishedCount) {
        if (publishedCount > 0) {
            showDone = true
            delay(5000)
            showDone = false
        }
    }

    val trimmed = text.trim()
    val canPost = trimmed.isNotEmpty() && text.length <= PostLimit
    fun publish() {
        val time = System.currentTimeMillis()
        // Новый пост — сверху; сохраняется сразу, «Главная» прочитает его при открытии
        store.saveHomePosts(listOf(HomePost(id = time, text = trimmed, time = time)) + store.loadHomePosts())
        text = ""
        focusManager.clearFocus()
        publishedCount++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TabHeader(title = AppTitle)

        Appear(index = 0) {
            Text(
                text = "Новый пост",
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 32.dp, top = 4.dp, bottom = 8.dp),
            )
        }

        // Плашка нового поста
        Appear(index = 1) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceVariant)
                    .padding(16.dp),
            ) {
                Row {
                    GradientAvatar(name = user.name, size = 42.dp, image = photo)
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 110.dp)
                            .padding(top = 9.dp),
                    ) {
                        if (text.isEmpty()) {
                            Text("Что нового?", color = colors.onSurfaceVariant, fontSize = 19.sp)
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            textStyle = TextStyle(color = colors.onSurface, fontSize = 19.sp, lineHeight = 25.sp),
                            cursorBrush = SolidColor(TwitterBlue),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 101.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.outline.copy(alpha = 0.35f))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    val left = PostLimit - text.length
                    if (left < 20) {
                        Text(
                            text = left.toString(),
                            color = if (left < 0) ErrorColor else colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    LimitRing(used = text.length)
                    Spacer(Modifier.width(14.dp))
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (canPost) TwitterBlue else TwitterBlue.copy(alpha = 0.45f),
                        animationSpec = tween(200),
                        label = "publish",
                    )
                    Box(
                        modifier = Modifier
                            .pressScale(interaction, pressedScale = 0.95f)
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .clickable(
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                                enabled = canPost,
                                onClick = { publish() },
                            )
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text("Опубликовать", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // «Опубликовано» — с кнопкой «Открыть» на главную
        AnimatedVisibility(
            visible = showDone,
            enter = expandVertically(spring(dampingRatio = 0.8f)) + fadeIn(),
            exit = shrinkVertically(tween(250)) + fadeOut(tween(200)),
        ) {
            Row(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceVariant)
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(DoneGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text("Пост опубликован на главной", color = colors.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(
                    text = "Открыть",
                    color = TwitterBlue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenHome)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        // Подсказка: где появятся посты
        Appear(index = 2) {
            Row(
                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_home),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Опубликованные посты появляются на главной",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }

        Spacer(Modifier.height(BottomBarSpace + 16.dp))
    }
}

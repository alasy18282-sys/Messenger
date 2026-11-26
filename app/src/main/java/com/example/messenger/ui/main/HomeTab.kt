package com.example.messenger.ui.main

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.data.AccountStore
import com.example.messenger.data.HomePost
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.ErrorColor
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Цвета Twitter: синий для кнопок и закладок, розовый «нравится», зелёный репост. */
internal val TwitterBlue = Color(0xFF1D9BF0)
private val TwitterPink = Color(0xFFF91880)
private val TwitterGreen = Color(0xFF00BA7C)

/** Сколько символов можно в посте — как в Twitter. */
internal const val PostLimit = 280

private enum class HomeFeed(val title: String) { ForYou("Для вас"), Following("Подписки") }

/**
 * Вкладка «Главная» (домик): здесь посты в стиле Twitter.
 * Сверху — «Для вас» и «Подписки» с подчёркиванием, ниже — посты: аватар слева, имя, @юзернейм · время,
 * текст и строка действий (ответить, репост, нравится, просмотры, закладка, поделиться).
 * Писать посты — во вкладке «Лента»; опубликованные появляются здесь. Посты хранятся на телефоне.
 */
@Composable
fun HomeTab(user: UserInfo, photo: ImageBitmap?, onOpenFeed: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AccountStore(context) }
    val posts = remember { mutableStateListOf<HomePost>().apply { addAll(store.loadHomePosts()) } }
    var feed by rememberSaveable { mutableStateOf(HomeFeed.ForYou) }

    // «Сейчас» для подписей времени: обновляется раз в 30 секунд
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    // Сохранение быстрое (SharedPreferences пишет на диск в фоне сам), поэтому сразу —
    // пост не потеряется, даже если тут же переключить вкладку
    fun save() = store.saveHomePosts(posts.toList())
    fun update(id: Long, change: (HomePost) -> HomePost) {
        val i = posts.indexOfFirst { it.id == id }
        if (i >= 0) {
            posts[i] = change(posts[i])
            save()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabHeader(title = AppTitle)
            FeedTabs(selected = feed, onSelect = { feed = it })
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            AnimatedContent(
                targetState = feed,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "homeFeed",
                modifier = Modifier.weight(1f),
            ) { current ->
                when {
                    current == HomeFeed.Following -> EmptyFeed(
                        icon = R.drawable.ic_contacts,
                        title = "Пока нет подписок",
                        text = "Когда вы подпишетесь на людей, их посты появятся здесь.",
                    )
                    posts.isEmpty() -> EmptyFeed(
                        icon = R.drawable.ic_home,
                        title = "Здесь пока пусто",
                        text = "Напишите пост в «Ленте» — он появится здесь.",
                        action = "Написать в ленте",
                        onAction = onOpenFeed,
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(bottom = BottomBarSpace + 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(posts, key = { it.id }, contentType = { "post" }) { post ->
                            Column(modifier = Modifier.animateItem()) {
                                TweetRow(
                                    post = post,
                                    user = user,
                                    photo = photo,
                                    now = now,
                                    onLike = {
                                        update(post.id) {
                                            it.copy(liked = !it.liked, likes = it.likes + if (it.liked) -1 else 1)
                                        }
                                    },
                                    onRepost = {
                                        update(post.id) {
                                            it.copy(reposted = !it.reposted, reposts = it.reposts + if (it.reposted) -1 else 1)
                                        }
                                    },
                                    onBookmark = { update(post.id) { it.copy(bookmarked = !it.bookmarked) } },
                                    onReply = {
                                        Toast.makeText(context, "Скоро появится", Toast.LENGTH_SHORT).show()
                                    },
                                    onShare = {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, post.text)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Поделиться постом"))
                                    },
                                    onDelete = {
                                        posts.removeAll { it.id == post.id }
                                        save()
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }

    }
}

/** «Для вас» и «Подписки»: подчёркивание переезжает под выбранную вкладку, как в Twitter. */
@Composable
private fun FeedTabs(selected: HomeFeed, onSelect: (HomeFeed) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(48.dp)) {
        val tabWidth = maxWidth / HomeFeed.entries.size
        val indicatorX by animateDpAsState(
            targetValue = tabWidth * selected.ordinal,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "tabIndicator",
        )
        Row(modifier = Modifier.fillMaxSize()) {
            HomeFeed.entries.forEach { item ->
                val active = item == selected
                val color by animateColorAsState(
                    targetValue = if (active) colors.onBackground else colors.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "tabText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                        ) { onSelect(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.title,
                        color = color,
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        // Подчёркивание: короткая скруглённая полоска под текстом
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = indicatorX + (tabWidth - 56.dp) / 2)
                .size(width = 56.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(TwitterBlue),
        )
    }
}

/** Пустая лента: значок, заголовок, пояснение и (если есть) кнопка. */
@Composable
private fun EmptyFeed(
    icon: Int,
    title: String,
    text: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp)
            .padding(bottom = BottomBarSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = colors.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, color = colors.onSurfaceVariant, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 20.sp)
        if (action != null) {
            Spacer(Modifier.height(22.dp))
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .pressScale(interaction, pressedScale = 0.95f)
                    .clip(RoundedCornerShape(50))
                    .background(TwitterBlue)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onAction)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Text(action, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Пост в стиле Twitter. */
@Composable
private fun TweetRow(
    post: HomePost,
    user: UserInfo,
    photo: ImageBitmap?,
    now: Long,
    onLike: () -> Unit,
    onRepost: () -> Unit,
    onBookmark: () -> Unit,
    onReply: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Row(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp)) {
        GradientAvatar(name = user.name, size = 42.dp, image = photo)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            // Имя · @юзернейм · время, справа — «⋯»
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.name,
                    color = colors.onBackground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "@${user.username} · ${postAge(post.time, now)}",
                    color = colors.onSurfaceVariant,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    Icon(
                        painter = painterResource(R.drawable.ic_more),
                        contentDescription = "Ещё",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { menu = true }
                            .padding(7.dp)
                            .rotate(90f),
                    )
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = colors.surfaceVariant,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Удалить пост", color = ErrorColor, fontSize = 15.sp) },
                            onClick = {
                                menu = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Text(
                text = post.text,
                color = colors.onBackground,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(end = 8.dp),
            )
            // Действия: ответить, репост, нравится, просмотры, закладка + поделиться
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TweetAction(R.drawable.ic_reply, 0, active = false, activeColor = TwitterBlue, onClick = onReply)
                TweetAction(R.drawable.ic_repost, post.reposts, active = post.reposted, activeColor = TwitterGreen, onClick = onRepost)
                TweetAction(
                    icon = if (post.liked) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                    count = post.likes,
                    active = post.liked,
                    activeColor = TwitterPink,
                    bounce = true,
                    onClick = onLike,
                )
                TweetAction(R.drawable.ic_views, post.views, active = false, activeColor = TwitterBlue, onClick = null)
                Row {
                    TweetAction(
                        icon = if (post.bookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_line,
                        count = 0,
                        active = post.bookmarked,
                        activeColor = TwitterBlue,
                        bounce = true,
                        onClick = onBookmark,
                    )
                    TweetAction(R.drawable.ic_share_line, 0, active = false, activeColor = TwitterBlue, onClick = onShare)
                }
            }
        }
    }
}

/** Значок действия со счётчиком: нажатие красит в цвет действия, счётчик меняется «прокруткой». */
@Composable
private fun TweetAction(
    icon: Int,
    count: Int,
    active: Boolean,
    activeColor: Color,
    onClick: (() -> Unit)?,
    bounce: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        targetValue = if (active) activeColor else colors.onSurfaceVariant,
        animationSpec = tween(200),
        label = "actionTint",
    )
    // Пружинка при включении — как сердечко в Twitter
    var pop by remember { mutableStateOf(false) }
    val popScale by animateFloatAsState(
        targetValue = if (pop) 1.25f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 700f),
        finishedListener = { pop = false },
        label = "actionPop",
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (bounce && !active) pop = true
                        onClick()
                    }
                } else Modifier,
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(18.dp)
                .scale(popScale),
        )
        if (count > 0) {
            Spacer(Modifier.width(4.dp))
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                        (slideOutVertically { if (up) -it else it } + fadeOut())
                },
                label = "actionCount",
            ) { n ->
                Text(compactCount(n), color = tint, fontSize = 13.sp)
            }
        }
    }
}

/** Кружок-счётчик символов: заполняется синим, к концу — жёлтым, сверх лимита — красным. */
@Composable
internal fun LimitRing(used: Int) {
    val colors = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(
        targetValue = (used.toFloat() / PostLimit).coerceIn(0f, 1f),
        animationSpec = tween(150),
        label = "limit",
    )
    val left = PostLimit - used
    val ringColor = when {
        left < 0 -> ErrorColor
        left < 20 -> Color(0xFFFFD400)
        else -> TwitterBlue
    }
    val track = colors.outline.copy(alpha = 0.5f)
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = 2.5.dp.toPx()
        val r = size.minDimension / 2f - stroke / 2f
        drawCircle(color = track, radius = r, style = Stroke(stroke))
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * fraction,
            useCenter = false,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

/** Время поста, как в Twitter: «сейчас», «5 мин», «2 ч», «3 д», затем дата. */
private fun postAge(time: Long, now: Long): String {
    val diff = (now - time).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> "сейчас"
        minutes < 60 -> "$minutes мин"
        minutes < 60 * 24 -> "${minutes / 60} ч"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} д"
        else -> SimpleDateFormat("d MMM", Locale("ru")).format(Date(time)).trimEnd('.')
    }
}

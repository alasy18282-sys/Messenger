package com.example.messenger.ui.main

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import androidx.compose.runtime.Immutable
import com.example.messenger.ui.components.DraggableFab
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.pressScale

/** Один чат в списке. */
@Immutable
data class ChatPreview(
    val id: String,
    val title: String,
    val lastMessage: String,
    val time: String,
    val unread: Int = 0,
    val pinned: Boolean = false,
    val readByThem: Boolean = false,  // последнее сообщение моё и оно прочитано
    val icon: Int? = null,
    val avatarColors: List<Color>? = null,
)

/**
 * Пример чатов, чтобы было видно, как выглядит список.
 * ДЕМО-ДАННЫЕ: когда появится сервер, список будет приходить оттуда.
 */
internal fun demoChats(userName: String): List<ChatPreview> = listOf(
    ChatPreview(
        id = "saved", title = "Избранное", lastMessage = "Сохраняйте сюда сообщения, фото и ссылки",
        time = "", pinned = true, icon = R.drawable.ic_bookmark,
        avatarColors = listOf(Color(0xFF72D5FD), Color(0xFF2A9EF1)),
    ),
    ChatPreview(
        id = "space", title = "Space", lastMessage = "Добро пожаловать в Space, ${userName.ifBlank { "друг" }}! 👋",
        time = "сейчас", unread = 1, pinned = true,
        avatarColors = listOf(Color(0xFF5A5A5F), Color(0xFF2C2C2E)),
    ),
    ChatPreview("alina", "Алина Морозова", "Увидимся завтра в 10?", "18:42", unread = 2),
    ChatPreview("team", "Команда проекта", "Макс: скинул макеты в общую папку", "17:05", unread = 5),
    ChatPreview("dima", "Дмитрий", "Ок, договорились 👍", "15:30", readByThem = true),
    ChatPreview("mom", "Мама", "Позвони, как освободишься", "Вчера"),
    ChatPreview("nikita", "Никита Орлов", "Голосовое сообщение", "Пн", readByThem = true),
    ChatPreview("sport", "Футбол по четвергам", "Сергей: кто сегодня идёт?", "Вс"),
)

/** Сколько всего непрочитанных — для счётчика на нижней панели. */
fun unreadTotal(userName: String): Int = demoChats(userName).sumOf { it.unread }

/** Вкладка «Чаты»: список чатов с поиском и плавающая кнопка «Новый чат». */
@Composable
fun ChatsTab(user: UserInfo) {
    val colors = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    val chats = remember(user.name) { demoChats(user.name) }
    val shown = remember(query, chats) {
        if (query.isBlank()) chats
        else chats.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(title = AppTitle)

        SearchBar(query = query, onQuery = { query = it })
        Spacer(Modifier.height(8.dp))

        if (shown.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text("Ничего не найдено", color = colors.onSurfaceVariant, fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = BottomBarSpace),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Строки без анимации появления — список листается без лишней работы
                items(shown, key = { it.id }, contentType = { "chat" }) { chat ->
                    ChatRow(chat = chat, onClick = {})
                }
            }
        }
    }

    // Кнопка «Новый чат» — внизу справа, её можно перетаскивать
    DraggableFab(
        icon = R.drawable.ic_edit,
        description = "Новый чат",
        bottomSpace = BottomBarSpace,
        onClick = {},
    )
    }
}

@Composable
private fun ChatRow(chat: ChatPreview, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GradientAvatar(name = chat.title, size = 54.dp, icon = chat.icon, colors = chat.avatarColors)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.title,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.weight(1f))
                if (chat.readByThem) {
                    Icon(
                        painter = painterResource(R.drawable.ic_done_all),
                        contentDescription = "Прочитано",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(chat.time, color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat.lastMessage,
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (chat.unread > 0) {
                    Spacer(Modifier.width(8.dp))
                    // Счётчик непрочитанных
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .widthIn(min = 22.dp)
                            .clip(CircleShape)
                            .background(colors.onBackground)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = chat.unread.toString(),
                            color = colors.background,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (chat.pinned) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_pin),
                        contentDescription = "Закреплён",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

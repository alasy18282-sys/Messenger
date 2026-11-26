package com.example.messenger.ui.main

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.theme.AccentBlue
import com.example.messenger.ui.theme.SuccessColor

@Immutable
data class Contact(val id: Int, val name: String, val online: Boolean, val status: String)

/** Демо-контакты (пока нет сервера): сначала те, кто в сети, потом — по давности. */
val DemoContacts = listOf(
    Contact(1, "Алина Морозова", true, "в сети"),
    Contact(2, "Дмитрий", true, "в сети"),
    Contact(3, "Полина Ким", true, "в сети"),
    Contact(4, "Мама", false, "была 5 минут назад"),
    Contact(5, "Никита Орлов", false, "был 20 минут назад"),
    Contact(6, "Екатерина Белова", false, "была час назад"),
    Contact(7, "Артём Волков", false, "был сегодня в 14:10"),
    Contact(8, "Сергей Ковалёв", false, "был вчера"),
    Contact(9, "Ольга Смирнова", false, "была недавно"),
    Contact(10, "Иван Петров", false, "был на этой неделе"),
)

/** Вкладка «Мои контакты»: поиск, «Добавить контакт», «Пригласить друзей», список с онлайн-статусом. */
@Composable
fun ContactsTab(user: UserInfo) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        if (query.isBlank()) DemoContacts
        else DemoContacts.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    val online = DemoContacts.count { it.online }

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(title = AppTitle)
        SearchBar(query = query, onQuery = { query = it }, hint = "Поиск контактов")
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = BottomBarSpace),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (query.isBlank()) {
                item(key = "actions") {
                    SettingsGroup {
                        ActionRow(R.drawable.ic_person_add, "Добавить контакт") {
                            Toast.makeText(context, "Скоро появится", Toast.LENGTH_SHORT).show()
                        }
                        HorizontalDivider(
                            color = colors.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 56.dp),
                        )
                        ActionRow(R.drawable.ic_share, "Пригласить друзей") {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Пиши мне в Space: @${user.username}")
                            }
                            context.startActivity(Intent.createChooser(send, "Пригласить в Space"))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "Никого не нашли",
                        color = colors.onSurfaceVariant,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 36.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                item(key = "label") {
                    Text(
                        text = if (query.isBlank()) "В Space · ${DemoContacts.size} · в сети $online" else "Найдено: ${shown.size}",
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 32.dp, bottom = 8.dp),
                    )
                }
                itemsIndexed(shown, key = { _, c -> c.id }, contentType = { _, _ -> "contact" }) { i, contact ->
                    // Строки вместе выглядят как одна скруглённая карточка
                    val top = if (i == 0) 20.dp else 0.dp
                    val bottom = if (i == shown.lastIndex) 20.dp else 0.dp
                    Column(
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                            .background(colors.surfaceVariant),
                    ) {
                        ContactRow(contact)
                        if (i != shown.lastIndex) {
                            HorizontalDivider(
                                color = colors.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(start = 76.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(icon: Int, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = AccentBlue, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, color = AccentBlue, fontSize = 16.sp)
    }
}

@Composable
private fun ContactRow(contact: Contact) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {}
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            GradientAvatar(name = contact.name, size = 46.dp)
            if (contact.online) {
                // Зелёная точка «в сети» с кольцом цвета карточки
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 1.dp, y = 1.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(SuccessColor)
                        .border(3.dp, colors.surfaceVariant, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                contact.name,
                color = colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                contact.status,
                color = if (contact.online) AccentBlue else colors.onSurfaceVariant,
                fontSize = 13.sp,
            )
        }
    }
}

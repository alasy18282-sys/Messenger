package com.example.messenger.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.theme.Unbounded

/**
 * Круглый аватар: фото, если есть, иначе инициалы на цветном градиенте
 * (цвет зависит от имени — у каждого свой, как в мессенджерах).
 * icon — значок вместо инициалов (например, закладка у «Избранного»).
 */
@Composable
fun GradientAvatar(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    image: ImageBitmap? = null,
    icon: Int? = null,
    colors: List<Color>? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors ?: avatarGradient(name))),
        contentAlignment = Alignment.Center,
    ) {
        when {
            image != null -> Image(
                bitmap = image,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
            icon != null -> Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.45f),
            )
            initialsOf(name).isEmpty() -> Icon(
                painter = painterResource(R.drawable.ic_person),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.45f),
            )
            else -> Text(
                text = initialsOf(name),
                color = Color.White,
                fontSize = (size.value * 0.34f).sp,
                fontFamily = Unbounded,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** «Иван Петров» → «ИП», «анна» → «А». */
fun initialsOf(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

/** Градиент аватара по имени. */
fun avatarGradient(name: String): List<Color> {
    val key = name.trim().lowercase()
    if (key.isEmpty()) return listOf(Color(0xFF5A5A5F), Color(0xFF3A3A3C))
    return AvatarPalettes[(key.hashCode() and Int.MAX_VALUE) % AvatarPalettes.size]
}

val AvatarPalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFFF885E), Color(0xFFFF516A)),
    listOf(Color(0xFFFFCD6A), Color(0xFFFFA85C)),
    listOf(Color(0xFF82B1FF), Color(0xFF665FFF)),
    listOf(Color(0xFFA0DE7E), Color(0xFF54CB68)),
    listOf(Color(0xFF53EDD6), Color(0xFF28C9B7)),
    listOf(Color(0xFF72D5FD), Color(0xFF2A9EF1)),
    listOf(Color(0xFFE0A2F3), Color(0xFFD669ED)),
)

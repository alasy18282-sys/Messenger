package com.example.messenger.ui.main

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.messenger.data.AccountStore
import com.example.messenger.ui.auth.rememberImageFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.GradientAvatar
import com.example.messenger.ui.components.SpaceButton
import com.example.messenger.ui.components.pressScale
import com.example.messenger.ui.theme.Unbounded

/** Плавность Telegram для выбора цвета: EASE_OUT_QUINT. */
val EaseOutQuint = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Высота баннера и размер аватара в предпросмотре — как в самом профиле. */
private val PreviewBannerHeight = 124.dp
private val PreviewAvatarSize = 100.dp

/**
 * Экран «Фон профиля» — на весь экран, как в Telegram:
 * сверху предпросмотр профиля (баннер, аватар, имя), под ним — плашка со скруглёнными краями:
 * 16 цветов Telegram и «Своё изображение» (PNG или JPG). Внизу — «Готово».
 * Выбор сначала виден только в предпросмотре; в профиль он попадает по «Готово».
 * «Назад» — выйти без изменений.
 */
@Composable
fun BannerColorScreen(
    visible: Boolean,
    selected: Int,
    selectedImage: String?,
    userName: String,
    photo: ImageBitmap?,
    onApply: (colorId: Int, imagePath: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { AccountStore(context) }
    val scope = rememberCoroutineScope()

    // Выбор на экране — черновик: при каждом открытии начинается с текущего фона
    var draftColor by rememberSaveable { mutableIntStateOf(selected) }
    var draftImage by rememberSaveable { mutableStateOf(selectedImage) }
    var importing by remember { mutableStateOf(false) }
    // Сброс черновика только при новом открытии (после поворота экрана выбор сохраняется)
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible && !opened) {
            draftColor = selected
            draftImage = selectedImage
        }
        opened = visible
    }

    // Выход без сохранения: копии картинок, которые так и не применили, удаляются
    fun cancel() {
        onDismiss()
        scope.launch(Dispatchers.IO) { store.deleteBannerImages(keep = selectedImage) }
    }
    BackHandler(enabled = visible) { cancel() }

    // Выбор файла: только PNG и JPG
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            scope.launch {
                val path = withContext(Dispatchers.IO) { store.importBannerImage(uri) }
                importing = false
                if (path != null) {
                    draftImage = path
                } else {
                    Toast.makeText(context, "Не удалось открыть изображение", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(tween(380, easing = EaseOutQuint)) { it / 4 } + fadeIn(tween(250)),
        exit = slideOutHorizontally(tween(250)) { it / 4 } + fadeOut(tween(200)),
    ) {
        val colors = MaterialTheme.colorScheme
        val dark = colors.background.luminance() < 0.5f
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                // Тапы не проходят на профиль под экраном
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            TopBar(
                canReset = draftColor >= 0 || draftImage != null,
                onBack = { cancel() },
                onReset = {
                    draftColor = -1
                    draftImage = null
                },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Предпросмотр — сверху
                ProfilePreview(
                    colorId = draftColor,
                    imagePath = draftImage,
                    dark = dark,
                    userName = userName,
                    photo = photo,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = "Так фон будет выглядеть в профиле",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 6.dp, bottom = 16.dp),
                )

                // Плашка со скруглёнными краями: цвета и своё изображение
                BackgroundPanel(
                    selectedColor = if (draftImage == null) draftColor else -1,
                    imagePath = draftImage,
                    importing = importing,
                    dark = dark,
                    onSelectColor = {
                        draftColor = it
                        draftImage = null
                    },
                    onPickImage = { pickImage.launch(arrayOf("image/png", "image/jpeg")) },
                )
            }

            SpaceButton(
                text = "Готово",
                onClick = {
                    val image = draftImage
                    onApply(if (image != null) -1 else draftColor, image)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun TopBar(canReset: Boolean, onBack: () -> Unit, onReset: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val backInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .pressScale(backInteraction, pressedScale = 0.85f)
                .clip(CircleShape)
                .clickable(interactionSource = backInteraction, indication = null, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = "Назад",
                tint = colors.onBackground,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Фон профиля",
            color = colors.onBackground,
            fontSize = 18.sp,
            fontFamily = Unbounded,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(visible = canReset, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
            Text(
                text = "Сбросить",
                color = colors.onSurfaceVariant,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/** Мини-копия шапки профиля: баннер с градиентом Telegram, аватар на его краю и имя. */
@Composable
private fun ProfilePreview(
    colorId: Int,
    imagePath: String?,
    dark: Boolean,
    userName: String,
    photo: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val profileColor = profileColorById(colorId)
    // Смена цвета — плавная, как в профиле (350 мс, EASE_OUT_QUINT)
    val edge by animateColorAsState(
        targetValue = profileColor?.edge(dark) ?: colors.surfaceVariant,
        animationSpec = tween(350, easing = EaseOutQuint),
        label = "previewEdge",
    )
    val center by animateColorAsState(
        targetValue = profileColor?.center(dark) ?: colors.surfaceVariant,
        animationSpec = tween(350, easing = EaseOutQuint),
        label = "previewCenter",
    )
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .fillMaxWidth()
                .height(PreviewBannerHeight)
                .clip(RoundedCornerShape(24.dp))
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(center, edge),
                            center = Offset(size.width / 2f, size.height),
                            radius = 192.dp.toPx(),
                        ),
                    )
                },
        ) {
            BannerImageLayer(rememberImageFromUri(imagePath?.let { Uri.fromFile(File(it)) }))
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = PreviewBannerHeight - PreviewAvatarSize / 2 - 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(PreviewAvatarSize + 8.dp)
                    .clip(CircleShape)
                    .background(colors.background)
                    .padding(4.dp),
            ) {
                GradientAvatar(name = userName, size = PreviewAvatarSize, image = photo)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = userName,
                color = colors.onBackground,
                fontSize = 20.sp,
                fontFamily = Unbounded,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

/** Плашка со скруглёнными краями: сетка цветов Telegram (8 в ряд) и «Своё изображение». */
@Composable
private fun BackgroundPanel(
    selectedColor: Int,
    imagePath: String?,
    importing: Boolean,
    dark: Boolean,
    onSelectColor: (Int) -> Unit,
    onPickImage: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val panelColor = colors.surfaceVariant
    Column(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(panelColor),
    ) {
        Text(
            text = "Цвет",
            color = colors.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 12.dp),
        )
        // Сетка цветов: как в Telegram — 8 колонок, размер кружка от ширины
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            val columns = 8
            val icon = min(54.dp, maxWidth / (columns + (columns + 1) * 0.28947f))
            val hGap = min(icon * 0.28947f, 8.dp)
            val vGap = min(icon * 0.315789474f, 11.33.dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(vGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileColors.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                        row.forEach { color ->
                            ColorCircle(
                                color = color,
                                dark = dark,
                                selected = color.id == selectedColor,
                                ringColor = panelColor,
                                size = icon,
                                onClick = { onSelectColor(color.id) },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(
            color = colors.outline.copy(alpha = 0.3f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        ImageRow(imagePath = imagePath, importing = importing, onClick = onPickImage)
    }
}

/** Строка «Своё изображение»: справа миниатюра выбранной картинки или стрелка. */
@Composable
private fun ImageRow(imagePath: String?, importing: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val thumb = rememberImageFromUri(imagePath?.let { Uri.fromFile(File(it)) })
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = !importing, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_image),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (imagePath != null) "Сменить изображение" else "Своё изображение",
                color = colors.onSurface,
                fontSize = 16.sp,
            )
            Text(
                text = "PNG или JPG",
                color = colors.onSurfaceVariant,
                fontSize = 12.5.sp,
            )
        }
        when {
            importing -> CircularProgressIndicator(
                color = colors.onSurface,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
            thumb != null -> Image(
                bitmap = thumb,
                contentDescription = "Выбранное изображение",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 52.dp, height = 34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(2.dp, colors.onSurface, RoundedCornerShape(9.dp)),
            )
            else -> Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Кружок цвета, как PeerColorGrid.ColorButton в Telegram:
 * первый цвет на весь круг, второй — нижний правый треугольник (по диагонали);
 * у выбранного — кольцо цвета фона толщиной 2dp, плавно «въезжающее» внутрь (320 мс, EASE_OUT_QUINT);
 * при нажатии кружок чуть пружинит.
 */
@Composable
private fun ColorCircle(
    color: ProfileColor,
    dark: Boolean,
    selected: Boolean,
    ringColor: Color,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val selectT by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(320, easing = EaseOutQuint),
        label = "colorSelect",
    )
    val interaction = remember { MutableInteractionSource() }
    val first = color.edge(dark)
    val second = color.center(dark)
    val two = color.twoColors(dark)
    Canvas(
        modifier = Modifier
            .size(size)
            .pressScale(interaction, pressedScale = 0.95f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        val r = this.size.minDimension / 2f
        // Размеры холста снимаем заранее: внутри Path().apply { } имя `size`
        // перекрывается параметром функции ColorCircle(size: Dp), и size.width не резолвится.
        val w = this.size.width
        val h = this.size.height
        val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, r)) }
        clipPath(circle) {
            drawRect(first)
            if (two) {
                val tri = Path().apply {
                    moveTo(w, 0f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(tri, second)
            }
        }
        if (selectT > 0f) {
            val stroke = 2.dp.toPx()
            // Как в Telegram: радиус = r + stroke * lerp(0.5, -2, t)
            val ringRadius = r + stroke * (0.5f + (-2f - 0.5f) * selectT)
            drawCircle(
                color = ringColor.copy(alpha = selectT),
                radius = ringRadius,
                center = Offset(this.size.width / 2f, this.size.height / 2f),
                style = Stroke(width = stroke),
            )
        }
    }
}

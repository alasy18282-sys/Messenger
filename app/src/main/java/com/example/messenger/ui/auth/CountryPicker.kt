package com.example.messenger.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.messenger.R
import com.example.messenger.ui.components.pressScale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Строки списка: 6 (отступ списка) + 8 (отступ строки) + 36/2 = 32 dp до центра флага —
// ровно под флагом в шапке; текст начинается с 6 + 8 + 36 + 14 = 64 dp — ровно под названием.
private val ListOuterPadding = 6.dp
private val RowInnerPadding = 8.dp
private val ListFlagSize = 36.dp
private val ListGap = 14.dp
private val RowHeight = 52.dp

// Высота списка постоянная: при вводе в поиск плашка не меняет размер,
// и экран не перестраивается на каждую букву.
private val ListHeight = 264.dp

/**
 * Раскрывающаяся плашка выбора страны.
 * Свёрнута — покачивающийся флаг, подпись «Страна», название, код в «пилюле».
 * Раскрыта — поиск и список стран; выбранная страна подсвечена.
 *
 * Почему не тормозит:
 * — список и поиск собираются заранее, вскоре после открытия экрана, а не в момент нажатия;
 * — раскрытие анимирует только высоту на этапе разметки, без перекомпозиции каждый кадр;
 * — пока открыта клавиатура, флаг в шапке замирает и не тратит кадры.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountryPicker(
    selected: Country,
    onSelect: (Country) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    // Пока открыта клавиатура (поиск или ввод номера), флаг в шапке замирает
    // и не тратит кадры, пока система двигает экран
    val keyboardOpen = WindowInsets.isImeVisible
    // Список собирается заранее, пока пользователь ещё смотрит на экран
    var prepared by remember { mutableStateOf(expanded) }
    LaunchedEffect(Unit) {
        delay(900)
        prepared = true
    }

    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme

    // Плашка чуть «проседает» при нажатии и пружинит обратно
    val interaction = remember { MutableInteractionSource() }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(250),
        label = "arrow",
    )

    // 0 — свёрнута, 1 — раскрыта. Значение читается только при разметке и отрисовке.
    val progress = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
        } else {
            progress.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        }
    }

    fun close() {
        expanded = false
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .spaceCard(active = expanded),
    ) {
        // Шапка — выбранная страна
        FieldRow(
            caption = "Страна",
            leading = { AnimatedFlag(selected.flag, active = !keyboardOpen) },
            modifier = Modifier.clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                if (expanded) {
                    close()
                } else {
                    prepared = true
                    expanded = true
                }
            },
            trailing = {
                Spacer(Modifier.width(8.dp))
                CodePill(selected.dialCode)
                Spacer(Modifier.width(6.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = if (expanded) "Свернуть" else "Выбрать страну",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.rotate(arrowRotation),
                )
            },
        ) {
            Text(
                text = selected.name,
                color = colors.onSurface,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (prepared) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    // Высота раскрытия меняется без перекомпозиции — только разметка
                    .layout { measurable, constraints ->
                        // Содержимое меряется без ограничения по высоте: когда выезжает клавиатура
                        // и места становится меньше, список не перестраивается каждый кадр —
                        // плашка просто обрезается снизу.
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
                        )
                        val p = progress.value.coerceIn(0f, 1f)
                        val height = (placeable.height * p).roundToInt()
                            .coerceIn(constraints.minHeight, constraints.maxHeight)
                        layout(placeable.width, height) {
                            if (height > 0) placeable.placeRelative(0, 0)
                        }
                    }
                    .graphicsLayer { alpha = ((progress.value - 0.15f) / 0.55f).coerceIn(0f, 1f) }
                    .then(if (expanded) Modifier else Modifier.clearAndSetSemantics { }),
            ) {
                CountryDropdown(
                    expanded = expanded,
                    selectedIso = selected.iso,
                    onPick = { country ->
                        onSelect(country)
                        close()
                    },
                )
            }
        }
    }
}

/**
 * Поиск и список. Строка поиска живёт здесь же, поэтому при вводе
 * перекомпонуется только список, а шапка плашки и весь экран остаются как есть.
 */
@Composable
private fun CountryDropdown(
    expanded: Boolean,
    selectedIso: String,
    onPick: (Country) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query) { searchCountries(query) }
    val listState = rememberLazyListState()

    // Новый запрос — список с начала
    LaunchedEffect(query) { listState.scrollToItem(0) }
    // Поиск сбрасывается, когда плашка уже свернулась, — без мигания списка во время сворачивания
    LaunchedEffect(expanded) {
        if (!expanded && query.isNotEmpty()) {
            delay(300)
            query = ""
        }
    }

    Column {
        HorizontalDivider(
            color = colors.outline.copy(alpha = 0.4f),
            modifier = Modifier.padding(horizontal = FieldMetrics.SidePadding),
        )
        Spacer(Modifier.height(8.dp))

        // Поиск: значок по центру той же колонки, что и флаг, текст — с той же линии, что и название
        Row(
            modifier = Modifier
                .padding(horizontal = FieldMetrics.SidePadding)
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.background),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(FieldMetrics.LeadingSize), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(FieldMetrics.Gap))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Поиск страны или кода", color = colors.onSurfaceVariant, fontSize = 15.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(colors.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        // В свёрнутой плашке поле не получает фокус
                        .focusProperties { canFocus = expanded },
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
                exit = scaleOut(tween(150)) + fadeOut(tween(150)),
            ) {
                ClearButton(onClick = { query = "" }, contentDescription = "Очистить поиск")
            }
            Spacer(Modifier.width(10.dp))
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ListHeight),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ListHeight)
                    .padding(horizontal = ListOuterPadding)
                    .padding(bottom = ListOuterPadding),
            ) {
                items(results, key = { it.iso }, contentType = { "country" }) { country ->
                    CountryRow(
                        country = country,
                        isSelected = country.iso == selectedIso,
                        onClick = { onPick(country) },
                    )
                }
            }
            if (results.isEmpty()) {
                Text(
                    text = "Ничего не найдено",
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun CountryRow(
    country: Country,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .pressScale(interaction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) colors.onSurface.copy(alpha = 0.08f) else colors.surfaceVariant)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = RowInnerPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // В списке все флаги неподвижные — список открывается и листается без рывков.
        // Развевается только флаг в шапке.
        LeadingCircle(size = ListFlagSize) {
            Text(country.flag, fontSize = (ListFlagSize.value * 0.5f).sp)
        }
        Spacer(Modifier.width(ListGap))
        Text(
            text = country.name,
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // Коды — ровной колонкой по правому краю
        Text(
            text = country.dialCode,
            color = colors.onSurfaceVariant,
            fontSize = 14.sp,
            modifier = Modifier.width(52.dp),
            textAlign = TextAlign.End,
        )
        Spacer(Modifier.width(10.dp))
        // Место под галочку есть всегда, чтобы колонка кодов не прыгала
        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "Выбрано",
                    tint = colors.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}

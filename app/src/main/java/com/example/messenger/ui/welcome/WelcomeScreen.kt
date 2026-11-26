package com.example.messenger.ui.welcome

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.messenger.R
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import com.example.messenger.ui.components.Appear
import com.example.messenger.ui.components.SpaceButton
import com.example.messenger.ui.components.ThemeToggleButton
import com.example.messenger.ui.theme.Unbounded
import kotlin.math.absoluteValue

/** Одна страница приветствия: анимация, заголовок и описание. */
@Immutable
private data class OnboardingPage(
    @RawRes val animation: Int,
    val title: String,
    val text: String,
)

private val Pages = listOf(
    OnboardingPage(
        animation = R.raw.space_animation,
        title = "Space!",
        text = "Space — мессенджер на случай, если ваш Telegram не работает. Это прекрасная замена!",
    ),
    OnboardingPage(
        animation = R.raw.onboarding_security,
        title = "Безопасность",
        text = "Безопасность превыше всего! Поэтому у нас стоит шифрование — ваши переписки и данные не раскроются.",
    ),
    OnboardingPage(
        animation = R.raw.onboarding_stability,
        title = "Стабильность",
        text = "Стабильность нашего мессенджера очень хорошая: мы не допустим DDoS-атак на наш сервер, он будет стабилен.",
    ),
    OnboardingPage(
        animation = R.raw.onboarding_reliability,
        title = "Надёжность",
        text = "Мы не закроемся, получив донаты, ведь мы планируем сильно расширяться!",
    ),
)

/**
 * Стартовый экран со свайпами: Space → Безопасность → Стабильность → Надёжность.
 * Сверху справа — переключатель темы, внизу — точки страниц и «Начать регистрацию».
 */
@Composable
fun WelcomeScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onStartRegistration: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { Pages.size })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Appear(index = 0, modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                // Соседние страницы готовятся заранее — свайп без рывков
                beyondViewportPageCount = 1,
                key = { it },
            ) { index ->
                PageContent(page = Pages[index], index = index, pagerState = pagerState)
            }
        }

        // Переключатель темы — сверху справа, поверх страниц
        ThemeToggleButton(
            darkTheme = darkTheme,
            onToggleTheme = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        )

        // Точки страниц — над кнопкой
        Appear(
            index = 1,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 128.dp),
        ) {
            PagerDots(pagerState = pagerState)
        }

        // Кнопка внизу экрана — на прежнем месте
        Appear(
            index = 2,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SpaceButton(
                text = "Начать регистрацию",
                onClick = onStartRegistration,
            )
        }
    }
}

@Composable
private fun PageContent(page: OnboardingPage, index: Int, pagerState: PagerState) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(page.animation))
    // Анимация играет только на видимой странице — остальные стоят и не тратят силы
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = pagerState.currentPage == index,
    )
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            // При свайпе уходящая страница слегка уменьшается и гаснет.
            // Значения читаются прямо при отрисовке — без лишних перерисовок экрана.
            .graphicsLayer {
                val offset = ((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction)
                    .absoluteValue.coerceIn(0f, 1f)
                alpha = 1f - offset * 0.6f
                val scale = 1f - offset * 0.1f
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.offset(y = (-48).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.size(180.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = page.title,
                color = colors.onBackground,
                fontSize = if (index == 0) 32.sp else 28.sp,
                fontFamily = Unbounded,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = page.text,
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontFamily = Unbounded,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
            )
        }
    }
}

/**
 * «Ползунок» страниц. Точки ничем не перекрываются — они сами плавно меняются за пальцем:
 * текущая сжимается обратно в кружок и тускнеет, следующая вытягивается в пилюлю
 * и становится яркой, соседние мягко раздвигаются. Общая ширина не меняется — ползунок
 * не прыгает. Рисуется прямо на холсте и читает положение свайпа при отрисовке —
 * экран при этом не перестраивается. Нажатие на точку — переход к её странице.
 */
@Composable
private fun PagerDots(pagerState: PagerState) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val count = pagerState.pageCount
    val dot = 8.dp        // диаметр точки
    val extra = 14.dp     // на сколько вытягивается выбранная точка (8 + 14 = 22)
    val gap = 6.dp        // промежуток между точками
    val dotColor = colors.outline
    val activeColor = colors.onBackground

    val totalWidth = dot * count + extra + gap * (count - 1)

    Canvas(
        modifier = Modifier
            .size(width = totalWidth, height = dot)
            .pointerInput(count) {
                detectTapGestures { offset ->
                    // Примерно: какая точка ближе к месту нажатия
                    val index = (offset.x / (size.width.toFloat() / count)).toInt().coerceIn(0, count - 1)
                    scope.launch { pagerState.animateScrollToPage(index) }
                }
            },
    ) {
        val dotPx = dot.toPx()
        val extraPx = extra.toPx()
        val gapPx = gap.toPx()
        val r = dotPx / 2
        val position = pagerState.currentPage + pagerState.currentPageOffsetFraction

        var x = 0f
        for (i in 0 until count) {
            // 1 — точка выбрана, 0 — далеко; между ними — плавно, прямо за пальцем
            val k = FastOutSlowInEasing.transform((1f - abs(position - i)).coerceIn(0f, 1f))
            val w = dotPx + extraPx * k
            drawRoundRect(
                color = lerp(dotColor, activeColor, k),
                topLeft = Offset(x, 0f),
                size = Size(w, size.height),
                cornerRadius = CornerRadius(r, r),
            )
            x += w + gapPx
        }
    }
}

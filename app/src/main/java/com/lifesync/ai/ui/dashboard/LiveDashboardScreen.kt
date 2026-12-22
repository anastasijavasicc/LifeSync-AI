package com.lifesync.ai.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val Ink = Color(0xFF282331)
private val Secondary = Color(0xFF817989)
private val Lavender = Color(0xFF9279DE)
private val Rose = Color(0xFFE5A4C0)
private val Mint = Color(0xFF70C8AA)
private val Base = Color(0xFFFCF9FC)
private val Glass = Color.White.copy(alpha = .64f)
private val Curve = RoundedCornerShape(27.dp)

@Composable
fun LiveDashboardRoute(onCheckIn: () -> Unit = {}, onSettings: () -> Unit = {}, onAssistant: () -> Unit = {}) {
    val context = LocalContext.current
    val factory = remember(context) { LiveDashboardViewModel.Factory(context.applicationContext) }
    val vm: LiveDashboardViewModel = viewModel(factory = factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.selectDate(vm.uiState.value.selectedDate)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LiveDashboardScreen(
        state = state,
        onDateSelected = vm::selectDate,
        onTodayClick = vm::refreshToday,
        onRefresh = { vm.selectDate(vm.uiState.value.selectedDate) },
        onCheckIn = onCheckIn,
        onSettings = onSettings,
        onAssistant = onAssistant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveDashboardScreen(
    state: LiveDashboardUiState,
    onDateSelected: (LocalDate) -> Unit,
    onTodayClick: () -> Unit,
    onRefresh: () -> Unit,
    onCheckIn: () -> Unit = {},
    onSettings: () -> Unit = {},
    onAssistant: () -> Unit = {}
) {
    val context = LocalContext.current
    var datePickerOpen by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val isToday = state.selectedDate == LocalDate.now()
    var outlookScore by remember(state.selectedDate) { mutableStateOf<Int?>(null) }
    var weekly by remember { mutableStateOf<List<WeeklyWellnessPoint>>(emptyList()) }
    LaunchedEffect(state.selectedDate, state.isLoading) {
        weekly = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            HomeWeeklyRepository.read(context.applicationContext, state.selectedDate)
        }
    }
    LaunchedEffect(state.selectedDate) {
        visible = false
        visible = true
    }
    var viewportBounds by remember { mutableStateOf<Rect?>(null) }
    Box(Modifier.fillMaxSize().background(Base)
        .onGloballyPositioned { viewportBounds = it.boundsInWindow() }) {
        // Continuous painterly backdrop. Organic ribbons and soft radial glows, no bitmap dependency.
        AuroraBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 19.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(43.dp).shadow(10.dp, CircleShape).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFE5DBFF), Color(0xFFFFD9E9))))
                        .clickable(onClick = onSettings),
                    contentAlignment = Alignment.Center
                ) { Text("L", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Medium) }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.clickable { datePickerOpen = true }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(state.selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH)),
                        color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(17.dp), tint = Ink)
                }
                WeatherInlineChip()
            }
            AnimatedVisibility(visible, enter = fadeIn(tween(600)) + slideInVertically(tween(700)) { it / 6 }) {
                BalanceHero(state, viewportBounds, outlookScore)
            }
            AnimatedVisibility(visible, enter = fadeIn(tween(750, delayMillis = 130))) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TomorrowStoryCard(
                        selectedDate = state.selectedDate,
                        onCheckIn = onCheckIn,
                        onAssistant = onAssistant,
                        onScoreLoaded = { outlookScore = it }
                    )
                }
            }
            if (!isToday) TextButton(onClick = onTodayClick) { Text("Back to today", color = Lavender) }
            if (state.isLoading) LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                color = Lavender, trackColor = Color.Transparent
            )
            state.error?.let { Text(it, color = Color(0xFFB94B66), fontSize = 12.sp) }
            AnimatedVisibility(visible, enter = fadeIn(tween(850, delayMillis = 250)) + slideInVertically(tween(750, delayMillis = 250)) { it / 8 }) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Essentials(state)
                    MoodRibbon(onCheckIn)
                    WeeklyAnalytics(weekly, viewportBounds)
                    if (state.screenTimeTopApps.isNotEmpty()) DigitalBalance(state.screenTimeTopApps, state.screenTimeMinutes)
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
    if (datePickerOpen) HistoryCalendar(state.selectedDate, { datePickerOpen = false }) {
        onDateSelected(it); datePickerOpen = false
    }
}

@Composable
private fun AuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val shift by transition.animateFloat(
        initialValue = -.08f, targetValue = .08f,
        animationSpec = infiniteRepeatable(tween(11000), repeatMode = RepeatMode.Reverse), label = "auroraShift"
    )
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF4EDFF), Color(0xFFFFF6F9), Color(0xFFF7F5FB), Base)))
        drawCircle(Brush.radialGradient(listOf(Color(0x77DBC8FF), Color.Transparent)),
            radius = size.width * .84f, center = Offset(size.width * (.78f + shift), size.height * .10f))
        drawCircle(Brush.radialGradient(listOf(Color(0x66F2BDDD), Color.Transparent)),
            radius = size.width * .65f, center = Offset(size.width * (.12f - shift), size.height * .27f))
        drawCircle(Brush.radialGradient(listOf(Color(0x55B8ECD8), Color.Transparent)),
            radius = size.width * .60f, center = Offset(size.width * .91f, size.height * .47f))
        val wave = Path().apply {
            moveTo(0f, size.height * .18f)
            cubicTo(size.width * .25f, size.height * .13f, size.width * .42f, size.height * .32f,
                size.width, size.height * .19f)
            lineTo(size.width, size.height * .29f)
            cubicTo(size.width * .65f, size.height * .37f, size.width * .22f, size.height * .23f,
                0f, size.height * .30f)
            close()
        }
        drawPath(wave, Brush.horizontalGradient(listOf(Color(0x1FD2B7F8), Color(0x22F1B8D4), Color(0x20BFE7DE))))
    }
}

/** A simple habit index: no ML claim or clinical interpretation. */
private fun balanceScore(state: LiveDashboardUiState): Int? {
    if (state.isLoading || state.error != null) return null
    val parts = buildList {
        state.wearable?.steps?.let { add((it.toDouble() / 8000.0).coerceIn(0.0, 1.0) * 100) }
        state.wearable?.sleepMinutes?.let { add((it.toDouble() / 480.0).coerceIn(0.0, 1.0) * 100) }
        state.screenTimeMinutes?.let { add(((600.0 - it.toDouble()) / 420.0).coerceIn(0.0, 1.0) * 100) }
    }
    return if (parts.size >= 2) parts.average().roundToInt() else null
}

@Composable
private fun BalanceHero(state: LiveDashboardUiState, viewportBounds: Rect?, outlookScore: Int?) {
    val score = outlookScore
    val progress = remember { Animatable(0f) }
    var heroBounds by remember { mutableStateOf<Rect?>(null) }
    val isOnScreen = remember(heroBounds, viewportBounds) {
        val hero = heroBounds
        val viewport = viewportBounds
        if (hero == null || viewport == null || hero.height <= 0f) false
        else {
            val visibleHeight = (minOf(hero.bottom, viewport.bottom) -
                    maxOf(hero.top, viewport.top)).coerceAtLeast(0f)
            visibleHeight >= hero.height * 0.35f
        }
    }

    // Replay on first appearance, whenever scrolled back into view, and every 30s while visible.
    // Only the animation changes. The underlying balance score remains unchanged.
    LaunchedEffect(score, state.selectedDate, isOnScreen) {
        if (!isOnScreen || score == null) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(score.toFloat(), tween(1900, easing = FastOutSlowInEasing))
        while (true) {
            delay(30_000L)
            progress.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
            progress.animateTo(score.toFloat(), tween(1900, easing = FastOutSlowInEasing))
        }
    }

    Box(
        Modifier.fillMaxWidth().height(170.dp)
            .onGloballyPositioned { heroBounds = it.boundsInWindow() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply {
                moveTo(-size.width * .07f, size.height * .72f)
                cubicTo(size.width * .28f, size.height * .27f, size.width * .43f, size.height * .86f,
                    size.width * .77f, size.height * .52f)
                cubicTo(size.width * .94f, size.height * .32f, size.width * 1.08f, size.height * .54f,
                    size.width * 1.07f, size.height * .90f)
                lineTo(size.width * 1.03f, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(Color(0x32D9AAF2), Color(0x38F5C7DD), Color.Transparent)))
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 6.dp).fillMaxWidth(.53f)) {
            Text("Daily Balance", color = Ink, fontFamily = FontFamily.Serif,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                fontSize = 28.sp, fontWeight = FontWeight.Normal, lineHeight = 33.sp, maxLines = 2)
            Spacer(Modifier.height(5.dp))
            Text("A snapshot of your daily habits", fontSize = 11.sp, color = Secondary, lineHeight = 15.sp)
        }
        Box(
            Modifier.align(Alignment.CenterEnd)
                .size(width = 160.dp, height = 140.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 22.dp.toPx()
                val startAngle = 180f
                val totalSweep = 180f
                val arcWidth = size.width * 0.91f
                val arcHeight = size.height * 0.98f
                val arcTopLeft = Offset(
                    (size.width - arcWidth) / 2f,
                    size.height * 0.08f
                )
                val sweep = totalSweep * (progress.value / 100f)

                drawIntoCanvas { canvas ->
                    val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = stroke
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        color = android.graphics.Color.argb(52, 92, 88, 106)
                        maskFilter = android.graphics.BlurMaskFilter(14.dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                    val shadowBounds = android.graphics.RectF(
                        arcTopLeft.x,
                        arcTopLeft.y + 2.dp.toPx(),
                        arcTopLeft.x + arcWidth,
                        arcTopLeft.y + arcHeight + 2.dp.toPx()
                    )
                    canvas.nativeCanvas.drawArc(shadowBounds, startAngle, totalSweep, false, shadowPaint)
                }

                drawArc(
                    color = Color.White.copy(alpha = .88f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = Size(arcWidth, arcHeight),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )

                val arcBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF7F83DE),
                        Color(0xFFA4A5EA),
                        Color(0xFFCFCBFA),
                        Color(0xFFF6F3FE)
                    ),
                    start = Offset(size.width * .08f, size.height * .82f),
                    end = Offset(size.width * .88f, size.height * .06f)
                )
                if (sweep > 0f) {
                    drawArc(
                        brush = arcBrush,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(arcWidth, arcHeight),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                    Text(
                        if (score == null) "—" else "$score",
                        color = Ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 31.sp
                    )
                    Text("/100", color = Secondary, fontSize = 14.sp, modifier = Modifier.padding(start = 3.dp, bottom = 5.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        score == null -> "Not enough data"
                        score >= 75 -> "Good balance"
                        score >= 50 -> "Steady rhythm"
                        else -> "Take it gently"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF498C71),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun MoodRibbon(onCheckIn: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("How are you feeling?", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val moods = listOf(
                Triple("😊", "Happy", Color(0xFFE6F5EB)), Triple("😔", "Upset", Color(0xFFFFF0DF)),
                Triple("😢", "Sad", Color(0xFFE7F0FD)), Triple("😆", "Excited", Color(0xFFFFE8DE)),
                Triple("😠", "Angry", Color(0xFFFCE6EA))
            )
            moods.forEachIndexed { index, (emoji, title, color) ->
                var pressed by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(if (pressed) 1.07f else 1f, spring(), label = "mood-$index")
                Column(Modifier.weight(1f).scale(scale).shadow(4.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                lerp(Color.White, color, 0.34f),
                                color
                            )
                        )
                    )
                    .clickable { pressed = !pressed; onCheckIn() }
                    .padding(vertical = 12.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(emoji, fontSize = 25.sp)
                    Text(title, fontSize = 9.sp, color = Ink, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WeeklyAnalytics(data: List<WeeklyWellnessPoint>, viewportBounds: Rect?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("This Week Average", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WeeklyCard(data, true, viewportBounds, Modifier.weight(1f))
            WeeklyCard(data, false, viewportBounds, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WeeklyCard(
    days: List<WeeklyWellnessPoint>,
    sleep: Boolean,
    viewportBounds: Rect?,
    modifier: Modifier
) {
    val values = days.map { if (sleep) it.sleepMinutes?.toFloat()?.div(60f) else it.steps?.toFloat() }
    val known = values.filterNotNull()
    val avg = known.takeIf { it.isNotEmpty() }?.average()

    // Each column has its own progress so it grows after the previous column.
    val barProgress = remember { List(7) { Animatable(0f) } }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    val isOnScreen = remember(cardBounds, viewportBounds) {
        val card = cardBounds
        val window = viewportBounds
        if (card == null || window == null || card.height <= 0f) false
        else {
            val visibleHeight = (minOf(card.bottom, window.bottom) -
                    maxOf(card.top, window.top)).coerceAtLeast(0f)
            visibleHeight >= card.height * 0.35f
        }
    }

    LaunchedEffect(isOnScreen, days, sleep) {
        if (!isOnScreen) return@LaunchedEffect

        // Staggered overlapping animation: each bar begins while earlier bars are still growing.
        // Animations run concurrently and never change the underlying measurements.
        barProgress.forEach { it.snapTo(0f) }
        coroutineScope {
            values.take(7).forEachIndexed { index, value ->
                if (value != null) launch {
                    delay(index * 115L)
                    barProgress[index].animateTo(
                        1f, tween(durationMillis = 1450, easing = FastOutSlowInEasing)
                    )
                }
            }
        }

        // Replay every 30 seconds, only while this card is in the visible viewport.
        while (true) {
            delay(30_000L)
            coroutineScope {
                values.take(7).forEachIndexed { index, value ->
                    if (value != null) launch {
                        delay(index * 105L)
                        barProgress[index].animateTo(
                            0.12f, tween(durationMillis = 250, easing = FastOutSlowInEasing)
                        )
                        barProgress[index].animateTo(
                            1f, tween(durationMillis = 1450, easing = FastOutSlowInEasing)
                        )
                    }
                }
            }
        }
    }
    val chartShape = RoundedCornerShape(27.dp)
    val cardGradient = if (sleep) {
        Brush.linearGradient(
            listOf(Color(0xFFF7F0FE), Color(0xFFF0ECFA), Color(0xFFFFF6FB))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFFEFFAF5), Color(0xFFE6F4F0), Color(0xFFF8FCFA))
        )
    }
    Column(
        modifier = modifier
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(27.dp),
                clip = false
            )

            .clip(chartShape)
            .background(cardGradient)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(29.dp).clip(CircleShape)
                    .background(if (sleep) Color(0xFFE8DAFB) else Color(0xFFDDF5EC)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (sleep) Icons.Outlined.NightsStay else Icons.Outlined.DirectionsWalk,
                    contentDescription = null,
                    tint = if (sleep) Lavender else Mint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(if (sleep) "Sleep" else "Steps", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            when {
                avg == null -> "Not recorded"
                sleep -> "${avg.toInt()}h ${((avg % 1) * 60).roundToInt()}m avg"
                else -> "${String.format(Locale.US, "%,.0f", avg)} avg"
            }, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium
        )
        // All chart marks are drawn DIRECTLY on the card. No nested Surface, no white chart background.
        val maximum = if (sleep) 10f else kotlin.math.max(10000f, known.maxOrNull() ?: 0f)
        val barTop = if (sleep) Color(0xFFAA83E6) else Color(0xFF63CBAA)
        val barBottom = if (sleep) Color(0xFFE7D5F8) else Color(0xFFCCF1E4)
        Canvas(Modifier.fillMaxWidth().height(92.dp)) {
            val count = 7
            val lane = size.width / count
            val barWidth = lane * .57f
            values.take(count).forEachIndexed { i, value ->
                val left = i * lane + (lane - barWidth) / 2f
                if (value == null) {
                    val tickHeight = 3.dp.toPx()
                    drawRoundRect(
                        color = Color(0x229B88BD),
                        topLeft = Offset(left, size.height - tickHeight),
                        size = Size(barWidth, tickHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(tickHeight / 2f)
                    )
                } else {
                    val fraction = (value / maximum).coerceIn(0f, 1f) * barProgress[i].value
                    val height = (size.height * fraction).coerceAtLeast(1f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(barTop, barBottom),
                            startY = size.height - height,
                            endY = size.height
                        ),
                        topLeft = Offset(left, size.height - height),
                        size = Size(barWidth, height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.take(7).forEach {
                Text(it.day.dayOfWeek.name.take(1), color = Secondary, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun RecentActivityIllustrated(onCheckIn: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("A mindful moment", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().shadow(8.dp, Curve).clip(Curve)
            .background(Color.White.copy(alpha = .7f)).clickable { onCheckIn() }
            .padding(13.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MindfulIllustration(Modifier.size(68.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("How did today feel?", fontSize = 14.sp, color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Take a moment for your check-in", fontSize = 11.sp, color = Secondary, lineHeight = 15.sp)
            }
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Ink), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.NorthEast, "Open check-in", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MindfulIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(17.dp)).background(Color(0xFFF8E9DE))) {
        drawCircle(Color(0xFFFFE7B9), radius = size.width*.26f, center = Offset(size.width*.70f,size.height*.32f))
        drawOval(Color(0xFFBFDCC2), topLeft=Offset(size.width*.03f,size.height*.64f), size=Size(size.width*.95f,size.height*.34f))
        drawCircle(Color(0xFFB88169), radius=size.width*.09f, center=Offset(size.width*.50f,size.height*.41f))
        drawOval(Color(0xFFDE9D88), topLeft=Offset(size.width*.36f,size.height*.51f), size=Size(size.width*.28f,size.height*.28f))
        drawOval(Color(0xFF5B596D), topLeft=Offset(size.width*.15f,size.height*.76f), size=Size(size.width*.70f,size.height*.16f))
        drawArc(Color(0xFF5C514C), startAngle=175f, sweepAngle=195f, useCenter=false,
            topLeft=Offset(size.width*.40f,size.height*.28f), size=Size(size.width*.20f,size.height*.20f),
            style=Stroke(size.width*.07f, cap=StrokeCap.Round))
        drawLine(Color(0xFFDE9D88),Offset(size.width*.41f,size.height*.63f),Offset(size.width*.23f,size.height*.81f),strokeWidth=size.width*.045f,cap=StrokeCap.Round)
        drawLine(Color(0xFFDE9D88),Offset(size.width*.59f,size.height*.63f),Offset(size.width*.77f,size.height*.81f),strokeWidth=size.width*.045f,cap=StrokeCap.Round)
    }
}

@Composable
private fun Essentials(state: LiveDashboardUiState) {
    val w = state.wearable
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Your daily essentials", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text("A little closer to understanding your day", color = Secondary, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.AutoAwesome, null, tint = Lavender, modifier = Modifier.size(21.dp))
        }
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MovementLandscape(
                steps = w?.steps,
                modifier = Modifier.weight(1f).height(204.dp)
            )
            SleepLandscape(
                sleepMinutes = w?.sleepMinutes,
                modifier = Modifier.weight(1f).height(204.dp)
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            EssentialCapsule("Heart rate", w?.averageHeartRate?.let { "$it bpm" } ?: "—",
                Icons.Outlined.FavoriteBorder, Rose, Modifier.weight(1f))
            EssentialCapsule("Blood oxygen", w?.oxygenSaturation?.let { "%.1f%%".format(Locale.US,it) } ?: "—",
                Icons.Outlined.MonitorHeart, Mint, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            EssentialCapsule("Active energy", w?.activeCalories?.let { "%.0f kcal".format(Locale.US,it) } ?: "—",
                Icons.Outlined.LocalFireDepartment, Color(0xFFDCA27B), Modifier.weight(1f))
            EssentialCapsule("Screen time", state.screenTimeMinutes?.let { "${it/60}h ${it%60}m" } ?: "—",
                Icons.Outlined.Smartphone, Lavender, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MovementLandscape(steps: Long?, modifier: Modifier = Modifier) {
    val fraction = ((steps ?: 0L).toFloat() / 8000f).coerceIn(0f, 1f)
    val animated by animateFloatAsState(fraction, animationSpec = tween(1100, delayMillis = 260), label = "step-path")
    Box(modifier
        .shadow(
            elevation = 8.dp,
            shape = RoundedCornerShape(30.dp),
            clip = false
        )
        .clip(RoundedCornerShape(30.dp))
        .background(Brush.linearGradient(listOf(Color(0xFFE4F5EC), Color(0xFFE8F0F8), Color(0xFFFCF9F5))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color(0x77FFFFFF), size.width * .37f, Offset(size.width * .85f, size.height * .18f))
            val hill = Path().apply {
                moveTo(0f, size.height * .79f)
                cubicTo(size.width*.24f,size.height*.58f,size.width*.47f,size.height*.96f,size.width,size.height*.55f)
                lineTo(size.width,size.height)
                lineTo(0f,size.height)
                close()
            }
            drawPath(hill, Brush.verticalGradient(listOf(Color(0x8877C8AF),Color(0x5574B5AF))))
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, tint = Color(0xFF418E7B), modifier = Modifier.size(19.dp))
                Text("MOVEMENT", color = Color(0xFF477F72), fontSize=10.sp, fontWeight=FontWeight.Bold, letterSpacing=.5.sp)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(132.dp)) {
                    val stroke = 10.dp.toPx()
                    val arcSize = Size(size.width * .76f, size.width * .76f)
                    val topLeft = Offset((size.width - arcSize.width) / 2f, (size.height - arcSize.height) / 2f)
                    drawArc(
                        color = Color.White.copy(alpha = .72f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Mint, Color(0xFF5CA89A), Mint)),
                        startAngle = -90f,
                        sweepAngle = 360f * animated,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        steps?.let { "%,d".format(Locale.US, it) } ?: "—",
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center
                    )
                    Text("steps today", color = Ink.copy(alpha = .72f), fontSize = 11.sp)
                }
            }
            Text(
                "${(fraction*100).roundToInt()}% of daily goal",
                fontSize = 10.sp,
                color = Color(0xFF477F72),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SleepLandscape(sleepMinutes: Long?, modifier: Modifier = Modifier) {
    Box(modifier
        .shadow(
            elevation = 8.dp,
            shape = RoundedCornerShape(30.dp),
            clip = false
        )
        .clip(RoundedCornerShape(30.dp))
        .background(Brush.linearGradient(listOf(Color(0xFFECE5FA),Color(0xFFF9E9F2),Color(0xFFFFF7F5))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color(0x44FFFFFF), size.width*.47f, Offset(size.width*.82f,size.height*.22f))
            drawCircle(Color(0xFFB5A1E8), size.width*.16f, Offset(size.width*.72f,size.height*.34f))
            drawCircle(Color(0xFFEFE8FB), size.width*.15f, Offset(size.width*.78f,size.height*.28f))
            listOf(Offset(.22f,.26f),Offset(.48f,.17f),Offset(.83f,.62f)).forEach {
                drawCircle(Color.White, 2.dp.toPx(), Offset(size.width*it.x,size.height*it.y))
            }
            val cloud = Path().apply {
                moveTo(0f,size.height*.73f)
                cubicTo(size.width*.28f,size.height*.56f,size.width*.49f,size.height*.92f,size.width,size.height*.70f)
                lineTo(size.width,size.height)
                lineTo(0f,size.height)
                close()
            }
            drawPath(cloud, Brush.verticalGradient(listOf(Color(0x80C5B2EC),Color(0x55FFFFFF))))
        }
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.SpaceBetween) {
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.NightsStay, null, tint = Color(0xFF8C73C8), modifier=Modifier.size(19.dp))
                Text("SLEEP", color=Color(0xFF8770AF),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=.5.sp)
            }
            Column {
                Text(sleepMinutes?.let { "${it/60}h ${it%60}m" } ?: "—",
                    color=Ink,fontWeight=FontWeight.Bold,fontSize=27.sp)
                Text("last night",color=Ink.copy(alpha=.72f),fontSize=11.sp)
                Spacer(Modifier.height(9.dp))
                Text(if (sleepMinutes == null) "No sleep record" else if (sleepMinutes >= 420) "A restful night" else "Give yourself time to rest",
                    color=Color(0xFF8672B1),fontSize=10.sp,fontWeight=FontWeight.Medium,maxLines=2)
            }
        }
    }
}

@Composable
private fun EssentialCapsule(title: String, value: String, symbol: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Row(modifier.height(79.dp)
        .shadow(
            elevation = 8.dp,
            shape = RoundedCornerShape(25.dp),
            clip = false
        )
        .clip(RoundedCornerShape(25.dp))
        .background(
            Brush.horizontalGradient(
                listOf(
                    lerp(Color.White, accent, 0.05f),
                    lerp(Color.White, accent, 0.12f),
                    lerp(Color.White, accent, 0.22f)
                )
            )
        )
        .padding(horizontal=12.dp), verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(37.dp).clip(CircleShape).background(lerp(Color.White, accent, 0.22f)),contentAlignment=Alignment.Center) {
            Icon(symbol,null,tint=accent,modifier=Modifier.size(20.dp))
        }
        Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title, color=Secondary,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(value, color=Ink,fontSize=15.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DigitalBalance(apps: List<Pair<String, Long>>, total: Long?) {
    val social = apps.filter { it.first.lowercase() in setOf("instagram","tiktok","facebook","snapchat") }.sumOf { it.second }
    val communication = apps.filter { it.first.lowercase() in setOf("whatsapp","viber","telegram","messages") }.sumOf { it.second }
    Column(Modifier.fillMaxWidth().clip(Curve).background(Color.White.copy(alpha=.72f)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Digital Balance",color=Ink,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.Smartphone,null,tint=Lavender)
        }
        if (total != null && total > 0) {
            Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFFEAE5F1))) {
                if (social > 0) Box(Modifier.fillMaxHeight().weight(social.toFloat().coerceAtLeast(1f)).background(Rose))
                if (communication > 0) Box(Modifier.fillMaxHeight().weight(communication.toFloat().coerceAtLeast(1f)).background(Mint))
                val remaining = (total-social-communication).coerceAtLeast(0)
                if (remaining > 0) Box(Modifier.fillMaxHeight().weight(remaining.toFloat()).background(Color(0xFFBDB4D0)))
            }
        }
        if (social > 0) DigitalCategory("Social networks", social, Rose)
        if (communication > 0) DigitalCategory("Communication", communication, Mint)
        Text("Categories reflect only recorded applications, not estimated usage.",fontSize=10.sp,color=Secondary)
    }
}

@Composable
private fun DigitalCategory(name:String,minutes:Long,color:Color) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(9.dp))
        Text(name,color=Ink,fontSize=12.sp)
        Spacer(Modifier.weight(1f))
        Text("${minutes/60}h ${minutes%60}m",color=Secondary,fontSize=12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryCalendar(selected: LocalDate, onDismiss: () -> Unit, onChoose: (LocalDate) -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now())
        }
    )
    DatePickerDialog(onDismissRequest=onDismiss,
        confirmButton={ TextButton(onClick={
            picker.selectedDateMillis?.let { onChoose(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
        }) { Text("Show day") } },
        dismissButton={ TextButton(onClick=onDismiss) { Text("Cancel") } }) { DatePicker(state=picker) }
}

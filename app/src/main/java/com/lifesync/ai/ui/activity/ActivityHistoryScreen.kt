package com.lifesync.ai.ui.activity

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.wearable.DailyHistoryPoint
import com.lifesync.ai.ui.theme.LifeSyncScreenTitle
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ink = Color(0xFF302942)
private val Violet = Color(0xFF7455AB)
private val Lilac = Color(0xFFAA8BE3)
private val Pink = Color(0xFFD78FC5)
private val Mint = Color(0xFF50AF99)
private val Muted = Color(0xFF82788F)
private val Milk = Color(0xFFF8F2FD)
private val Pearl = Color(0xFFFAF4FC)

@Composable
fun ActivityHistoryRoute() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val factory = remember(context) {
        ActivityHistoryViewModel.Factory(context.applicationContext)
    }
    val vm: ActivityHistoryViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsState()
    // Historical measurements are refreshed when returning to the application.
    DisposableEffect(owner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    ActivityHistoryScreen(
        state = state,
        onModeChange = vm::setMode,
        onMonthChange = vm::changeMonth,
        onDaySelected = vm::selectDate,
        onRefresh = vm::refresh
    )
}

@Composable
private fun ActivityHistoryScreen(
    state: ActivityHistoryUiState,
    onModeChange: (HistoryMode) -> Unit,
    onMonthChange: (Long) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRefresh: () -> Unit
) {
    val selectedDay = state.days.firstOrNull { it.date == state.selectedDate }
    val stepsAvailable = state.days.mapNotNull { it.steps }
    val sleepAvailable = state.days.mapNotNull { it.sleepMinutes }

    Box(Modifier.fillMaxSize().background(Pearl)) {
        ActivityAuroraBackground()
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(43.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .40f))
                        .border(1.2.dp, Color.White.copy(alpha = .90f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null,
                        tint = Violet, modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Activity",
                        style = LifeSyncScreenTitle
                    )
                    Text("Your movement, rest & daily rhythm", color = Muted,
                        fontSize = 12.sp, lineHeight = 18.sp)
                }
                Box(
                    Modifier.size(43.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .46f))
                        .border(1.dp, Color.White.copy(alpha = .84f), CircleShape)
                        .clickable(onClick = onRefresh), contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh activity",
                        tint = Violet, modifier = Modifier.size(23.dp))
                }
            }

            ActivityPeriodTabs(state.mode, onModeChange)

            if (state.mode == HistoryMode.MONTH) {
                ActivityCalendar(state.month, state.selectedDate, state.days,
                    onMonthChange, onDaySelected)
            } else {
                ActivityDateStrip(state.days, state.selectedDate, onDaySelected)
            }

            if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth(),
                    color = Violet, trackColor = Color.White.copy(alpha = .45f))
            }
            state.error?.let { error ->
                ActivityGlassPanel {
                    Text("Couldn't load activity history", color = Ink,
                        fontWeight = FontWeight.SemiBold)
                    Text(error, color = Muted, fontSize = 12.sp)
                    TextButton(onClick = onRefresh) { Text("Try again", color = Violet) }
                }
            }

            if (!state.loading && state.error == null) {
                ActivityGlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null,
                            tint = Violet, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("SELECTED DAY", color = Violet, fontSize = 11.sp,
                            letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(state.selectedDate.format(DateTimeFormatter.ofPattern(
                        "EEEE, d MMMM yyyy", Locale.ENGLISH)), color = Ink,
                        fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    if (state.selectedDate == LocalDate.now()) {
                        Text("Today's readings may still change.", color = Muted, fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DayHeroTile(Modifier.weight(1f), Icons.Outlined.DirectionsWalk,
                            "Steps", selectedDay?.steps?.let { formatSteps(it) } ?: "—",
                            "on this day", Lilac)
                        DayHeroTile(Modifier.weight(1f), Icons.Outlined.Bedtime,
                            "Sleep", selectedDay?.sleepMinutes?.let { minutesText(it) } ?: "—",
                            "on this day", Pink)
                    }
                }

                ActivityBarChart(
                    title = "Steps over time",
                    subtitle = "Period average · " + (stepsAvailable.takeIf { it.isNotEmpty() }
                        ?.let { "${formatSteps(it.average().toLong())} steps (${it.size} days)" }
                        ?: "not available"),
                    days = state.days,
                    selectedDate = state.selectedDate,
                    accent = Lilac,
                    icon = Icons.Outlined.DirectionsWalk,
                    referenceMax = 8000L,
                    valueOf = { it.steps },
                    valueText = { "${formatSteps(it)} steps" },
                    onDaySelected = onDaySelected
                )

                ActivityBarChart(
                    title = "Sleep over time",
                    subtitle = "Period average · " + (sleepAvailable.takeIf { it.isNotEmpty() }
                        ?.let { "${minutesText(it.average().toLong())} (${it.size} days)" }
                        ?: "not available"),
                    days = state.days,
                    selectedDate = state.selectedDate,
                    accent = Pink,
                    icon = Icons.Outlined.Bedtime,
                    referenceMax = 540L,
                    valueOf = { it.sleepMinutes },
                    valueText = { minutesText(it) },
                    onDaySelected = onDaySelected
                )

                ActivityGlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null,
                            tint = Violet, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("More about this day", color = Ink, fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                    Text("Additional Health Connect readings for the selected date",
                        color = Muted, fontSize = 12.sp)
                    DayDetailRow(Icons.Outlined.FavoriteBorder, "Average heart rate",
                        state.selectedDetails?.averageHeartRate?.let { "$it bpm" } ?: "No reading", Pink)
                    DayDetailRow(Icons.Outlined.WaterDrop, "Blood oxygen (last reading)",
                        state.selectedDetails?.oxygenSaturation?.let {
                            "%.1f%%".format(Locale.US, it)
                        } ?: "No reading", Mint)
                    DayDetailRow(Icons.Outlined.LocalFireDepartment, "Active calories",
                        state.selectedDetails?.activeCalories?.let {
                            "%.0f kcal".format(Locale.US, it)
                        } ?: "No reading", Lilac)
                }

                Text(
                    "Daily values are separate from period averages. Sleep is assigned to the " +
                            "date the session ended; unavailable measurements aren't treated as zero.",
                    color = Muted, fontSize = 11.sp, lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            Spacer(Modifier.height(108.dp))
        }
    }
}

@Composable
private fun ActivityAuroraBackground() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(
            Color(0xFFF8E1F5), Color(0xFFEDE1FC),
            Color(0xFFF8EAF4), Color(0xFFE2F9F2)
        )))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF8CBE9).copy(alpha = .64f),
            Color.Transparent), center = Offset(size.width * .14f, size.height * .19f),
            radius = size.width * .74f), size.width * .74f,
            Offset(size.width * .14f, size.height * .19f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFCDB7F8).copy(alpha = .61f),
            Color.Transparent), center = Offset(size.width * .92f, size.height * .39f),
            radius = size.width * .79f), size.width * .79f,
            Offset(size.width * .92f, size.height * .39f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .43f),
            Color.Transparent), center = Offset(size.width * .18f, size.height * .52f),
            radius = size.width * .56f), size.width * .56f,
            Offset(size.width * .18f, size.height * .52f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFBFF1E6).copy(alpha = .53f),
            Color.Transparent), center = Offset(size.width * .90f, size.height * .86f),
            radius = size.width * .81f), size.width * .81f,
            Offset(size.width * .90f, size.height * .86f))
    }
}

@Composable
private fun ActivityPeriodTabs(mode: HistoryMode, onModeChange: (HistoryMode) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(55.dp))
        .background(Color.White.copy(alpha = .36f))
        .border(1.3.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(55.dp))
        .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            HistoryMode.LAST_7 to "7 days",
            HistoryMode.LAST_30 to "30 days",
            HistoryMode.MONTH to "Calendar"
        ).forEach { (option, title) ->
            val selected = mode == option
            Box(Modifier.weight(1f).clip(RoundedCornerShape(50.dp))
                .background(if (selected) Ink else Color.Transparent)
                .clickable { if (!selected) onModeChange(option) }
                .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(title, color = if (selected) Color.White else Violet,
                    fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ActivityDateStrip(
    days: List<DailyHistoryPoint>, selected: LocalDate, onSelect: (LocalDate) -> Unit
) {
    val scroll = rememberScrollState()
    LaunchedEffect(days.size) {
        // Show the most recent days when the 30-day strip is wider than the device.
        kotlinx.coroutines.delay(120)
        scroll.scrollTo(scroll.maxValue)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEach { point ->
            val active = point.date == selected
            Column(
                Modifier.width(49.dp).clip(RoundedCornerShape(19.dp))
                    .background(if (active) Ink else Color.White.copy(alpha = .39f))
                    .border(1.dp, if (active) Color.White.copy(alpha = .7f) else Color.White.copy(alpha = .8f), RoundedCornerShape(19.dp))
                    .clickable { onSelect(point.date) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(point.date.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)),
                    fontSize = 10.sp, color = if (active) Color.White.copy(alpha = .8f) else Muted)
                Text("${point.date.dayOfMonth}", fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else Ink)
                Box(Modifier.size(4.dp).background(
                    if (point.steps != null || point.sleepMinutes != null) {
                        if (active) Color.White else Mint
                    } else Color.Transparent, CircleShape))
            }
        }
    }
}

@Composable
private fun ActivityCalendar(
    month: YearMonth, selected: LocalDate, days: List<DailyHistoryPoint>,
    onMonthChange: (Long) -> Unit, onDaySelected: (LocalDate) -> Unit
) {
    val available = remember(days) { days.associateBy { it.date } }
    val leading = month.atDay(1).dayOfWeek.value - 1 // Monday first.
    val cells = (leading + month.lengthOfMonth() + 6) / 7 * 7
    ActivityGlassPanel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { onMonthChange(-1L) }) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", tint = Violet)
            }
            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 16.sp)
            IconButton(onClick = { onMonthChange(1L) }, enabled = month.isBefore(YearMonth.now())) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month",
                    tint = if (month.isBefore(YearMonth.now())) Violet else Muted.copy(alpha = .30f))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 11.sp, color = Muted)
                }
            }
        }
        repeat(cells / 7) { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(7) { weekday ->
                    val dayIndex = week * 7 + weekday - leading + 1
                    val date = if (dayIndex in 1..month.lengthOfMonth()) month.atDay(dayIndex) else null
                    val allowed = date != null && date in available
                    val active = date != null && date == selected
                    Box(Modifier.weight(1f).height(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (active) Ink else Color.White.copy(alpha = if (allowed) .25f else .08f))
                        .then(if (allowed && date != null) Modifier.clickable { onDaySelected(date) } else Modifier),
                        contentAlignment = Alignment.Center) {
                        if (date != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${date.dayOfMonth}", fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else if (allowed) Ink else Muted.copy(alpha = .32f))
                                if (allowed && (available[date]?.steps != null || available[date]?.sleepMinutes != null)) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.size(4.dp).background(if (active) Color.White else Mint, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("Tap a date to inspect its measurements · dots indicate recorded data",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun ActivityGlassPanel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Column(Modifier.fillMaxWidth()
        .shadow(12.dp, shape, ambientColor = Color(0x448F68C0),
            spotColor = Color(0x338967B0))
        .clip(shape)
        .background(Brush.linearGradient(listOf(
            Color(0xE9F6EAFE), Color(0xDBFCECF7), Color(0xD6E8FAF4)
        )))
        .border(1.4.dp, Color.White.copy(alpha = .89f), shape)
        .padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp),
        content = content)
}

@Composable
private fun DayHeroTile(
    modifier: Modifier, icon: ImageVector, title: String, value: String,
    subtitle: String, accent: Color
) {
    Column(modifier.clip(RoundedCornerShape(24.dp))
        .background(Color.White.copy(alpha = .42f))
        .border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(24.dp))
        .padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(37.dp).clip(CircleShape)
            .background(accent.copy(alpha = .23f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Violet,
                modifier = Modifier.size(21.dp))
        }
        Text(title, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 23.sp,
            fontWeight = FontWeight.Bold, maxLines = 1)
        Text(subtitle, color = Violet, fontSize = 10.sp)
    }
}

@Composable
private fun ActivityBarChart(
    title: String,
    subtitle: String,
    days: List<DailyHistoryPoint>,
    selectedDate: LocalDate,
    accent: Color,
    icon: ImageVector,
    referenceMax: Long,
    valueOf: (DailyHistoryPoint) -> Long?,
    valueText: (Long) -> String,
    onDaySelected: (LocalDate) -> Unit
) {
    val max = maxOf(referenceMax, days.mapNotNull(valueOf).maxOrNull() ?: 0L, 1L)
    val selected = days.firstOrNull { it.date == selectedDate }?.let(valueOf)
    val chartScroll = rememberScrollState()
    LaunchedEffect(days.size) {
        kotlinx.coroutines.delay(120)
        chartScroll.scrollTo(chartScroll.maxValue)
    }
    var show by remember(days) { mutableStateOf(false) }
    LaunchedEffect(days) { show = true }

    ActivityGlassPanel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(39.dp).clip(CircleShape)
                .background(accent.copy(alpha = .20f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Violet,
                    modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 11.sp,
                    lineHeight = 16.sp)
            }
        }
        if (days.isEmpty()) {
            Text("No history has been recorded yet.", color = Muted, fontSize = 13.sp)
        } else {
            Row(Modifier.fillMaxWidth().horizontalScroll(chartScroll),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.Bottom) {
                days.forEach { point ->
                    val value = valueOf(point)
                    val active = point.date == selectedDate
                    val fraction = if (value == null) 0f else
                        (value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                    val animated by animateFloatAsState(
                        if (show) fraction else 0f,
                        animationSpec = tween(durationMillis = 880, easing = FastOutSlowInEasing),
                        label = "activityDayBar"
                    )
                    Column(Modifier.width(28.dp).clickable { onDaySelected(point.date) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.height(133.dp).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.width(18.dp).fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = .32f)))
                            if (value != null) {
                                Box(Modifier.width(18.dp)
                                    .height((127f * animated).coerceAtLeast(3f).dp)
                                    .shadow(if (active) 6.dp else 2.dp,
                                        RoundedCornerShape(12.dp), spotColor = accent.copy(alpha = .38f))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(listOf(
                                        if (active) Violet else accent,
                                        if (active) Color(0xFFB79BEC) else accent.copy(alpha = .64f)
                                    ))))
                            } else {
                                Text("·", color = Muted, fontSize = 22.sp)
                            }
                        }
                        Text("${point.date.dayOfMonth}", fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) Ink else Muted)
                        if (active) Box(Modifier.size(4.dp).background(Violet, CircleShape))
                        else Spacer(Modifier.height(4.dp))
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = .62f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Selected day", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(selected?.let(valueText) ?: "No reading", color = Violet,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DayDetailRow(icon: ImageVector, label: String, value: String, accent: Color) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
        .background(Color.White.copy(alpha = .28f))
        .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(CircleShape)
            .background(accent.copy(alpha = .20f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Violet, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(11.dp))
        Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun formatSteps(steps: Long): String = "%,d".format(Locale.US, steps)
private fun minutesText(minutes: Long): String = "${minutes / 60}h ${minutes % 60}m"

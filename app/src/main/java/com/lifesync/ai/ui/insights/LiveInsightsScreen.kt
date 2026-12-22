package com.lifesync.ai.ui.insights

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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.local.WellbeingPredictionStore
import com.lifesync.ai.ui.live.rememberLiveWellnessViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val Ink = Color(0xFF2F2940)
private val Violet = Color(0xFF7852AF)
private val Lilac = Color(0xFFAD8DE8)
private val Pink = Color(0xFFDA91CD)
private val Mint = Color(0xFF5DBB9C)
private val Muted = Color(0xFF83778E)
private val FineWhite = Color.White.copy(alpha = .82f)

/** Overview keeps the existing Health Connect live seven-day readings,
 * and joins them to stored real measurements and Stage 13 saved ML outlooks.
 */
@Composable
fun LiveInsightsRoute(rangeDays: Int = 7, refreshSignal: Int = 0) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val liveVM = rememberLiveWellnessViewModel()
    val live by liveVM.state.collectAsState()
    val factory = remember(context) { InsightsOverviewViewModel.Factory(context.applicationContext) }
    val vm: InsightsOverviewViewModel = viewModel(key = "insights_overview_v14", factory = factory)
    val history by vm.state.collectAsState()
    val range = rangeDays.coerceIn(7, 90)

    DisposableEffect(owner, vm) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        owner.lifecycle.addObserver(listener)
        onDispose { owner.lifecycle.removeObserver(listener) }
    }
    LaunchedEffect(refreshSignal) {
        if (refreshSignal > 0) {
            vm.refresh()
            liveVM.refresh()
        }
    }
    val today = LocalDate.now()
    val start = today.minusDays((range - 1).toLong())
    val observed = remember(history.days, live.records, range, today) {
        history.days.filter { !it.date.isBefore(start) }.map { stored ->
            // Never replace a real observation with a null live value.
            val fresh = live.records[stored.date]
            if (fresh == null) stored else stored.copy(
                steps = fresh.steps ?: stored.steps,
                sleepMinutes = fresh.sleepMinutes ?: stored.sleepMinutes,
                heartRate = fresh.averageHeartRate ?: stored.heartRate,
                oxygen = fresh.oxygenSaturation ?: stored.oxygen
            )
        }
    }
    val predictions = remember(history.outlooks, range, today) {
        history.outlooks.filter { !it.assessmentDate.isBefore(start) && !it.assessmentDate.isAfter(today.plusDays(1)) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Spacer(Modifier.height(5.dp))
        if (history.loading || live.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Violet, trackColor = Color.White.copy(alpha = .5f))
        }
        history.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        live.error?.let { Text("Live data: $it", color = Muted, fontSize = 11.sp) }

        PredictionsTrendCard(predictions)
        ShortInsightCard(observed, predictions)
        Text(
            "Outlooks are estimates, not promises. New entries appear after a saved daily Check-in.",
            fontSize = 11.sp, lineHeight = 16.sp, color = Muted,
            modifier = Modifier.padding(horizontal = 5.dp)
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AuroraGlass(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(29.dp)
    Column(
        modifier.fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Color(0x55835EAD), spotColor = Color(0x33835EAD))
            .clip(shape)
            .background(Brush.linearGradient(listOf(
                Color(0xEDEFDFFF), Color(0xDCFDE5F3), Color(0xCFE1F8F1)
            )))
            .border(1.5.dp, Color.White.copy(alpha = .85f), shape)
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content
    )
}

@Composable
private fun PredictionsTrendCard(predictions: List<WellbeingPredictionStore.Entry>) {
    AuroraGlass {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Outlined.ShowChart, contentDescription=null, tint=Violet)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("Wellbeing outlook", color=Ink, fontWeight=FontWeight.Bold, fontSize=18.sp)
                Text("Saved estimates for upcoming days", fontSize=11.sp, color=Muted)
            }
        }
        if (predictions.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha=.29f), RoundedCornerShape(20.dp)).padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Your story starts here ✧", fontWeight=FontWeight.Bold, color=Ink)
                Text("Save a daily Check-in to see your first outlook. Your trend will grow as new estimates are recorded.",
                    fontSize=12.sp, lineHeight=18.sp, color=Muted)
            }
        } else {
            val last = predictions.last()
            Row(verticalAlignment=Alignment.Bottom) {
                Text("${last.score.roundToInt()}", fontWeight=FontWeight.Light, fontSize=42.sp, color=Ink)
                Text(" / 100", fontSize=18.sp, color=Violet, modifier=Modifier.padding(bottom=6.dp))
                Spacer(Modifier.weight(1f))
                Text("For ${last.assessmentDate.format(DateTimeFormatter.ofPattern("d MMM",Locale.ENGLISH))}", color=Muted, fontSize=11.sp, modifier=Modifier.padding(bottom=9.dp))
            }
            if (predictions.size < 2) {
                Text("Your first outlook is saved. A trend line will form after more daily estimates.", fontSize=12.sp, color=Muted, lineHeight=17.sp)
            }
            if (predictions.size == 1) {
                SingleOutlookBar(last.score)
            } else {
                PredictionLineChart(predictions)
            }
            Text("A gentle guide for tomorrow, not a guarantee of how you will feel.",
                fontSize=10.5f.sp, color=Muted, lineHeight=15.sp)
            if (predictions.size > 1) {
                HorizontalDivider(color = Color.White.copy(alpha=.52f))
                Text("Recent outlooks", color=Ink, fontWeight=FontWeight.SemiBold, fontSize=13.sp)
                predictions.asReversed().take(3).forEach { entry ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                        Text("${entry.assessmentDate.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH))}",
                            modifier=Modifier.weight(1f), color=Muted, fontSize=12.sp)
                        Text("${entry.score.roundToInt()} / 100", color=Violet, fontSize=13.sp,
                            fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionLineChart(records: List<WellbeingPredictionStore.Entry>) {
    if (records.isEmpty()) return
    val sorted = records.sortedBy { it.assessmentDate }
    val minWidth = (sorted.size * 52).dp.coerceAtLeast(280.dp)
    var show by remember(sorted) { mutableStateOf(false) }
    LaunchedEffect(sorted) { show = true }
    val fraction by animateFloatAsState(if(show) 1f else 0f, animationSpec = tween(1100), label="insightsLineReveal")
    Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Box(Modifier.width(minWidth).height(168.dp)) {
            Canvas(Modifier.fillMaxSize().padding(horizontal=10.dp, vertical=12.dp)) {
                val w = size.width; val h = size.height
                for (v in 0..4) {
                    val y = h * v / 4f
                    drawLine(Color.White.copy(alpha=.45f), Offset(0f,y), Offset(w,y), 1.dp.toPx())
                }
                fun px(i: Int) = if (sorted.size == 1) w / 2 else (w * i / (sorted.size - 1).toFloat())
                fun py(value: Double) = h * (1f - (value.toFloat() / 100f).coerceIn(0f,1f))
                if(sorted.size > 1) {
                    val path = Path()
                    sorted.forEachIndexed { i, entry ->
                        val pos = Offset(px(i), py(entry.score))
                        if(i==0) path.moveTo(pos.x,pos.y) else path.lineTo(pos.x,pos.y)
                    }
                    // Reveal the line left-to-right without fabricating intervening daily values.
                    clipRect(right = w * fraction) {
                        drawPath(path, color=Violet, style=Stroke(width=3.dp.toPx(), cap=StrokeCap.Round))
                        sorted.forEachIndexed { i, item ->
                            if(px(i) <= w * fraction) {
                                drawCircle(Color.White, radius=6.dp.toPx(), center=Offset(px(i),py(item.score)))
                                drawCircle(Violet, radius=3.7.dp.toPx(), center=Offset(px(i),py(item.score)))
                            }
                        }
                    }
                } else {
                    drawCircle(Color.White, radius=8.dp.toPx(), center=Offset(w/2,py(sorted[0].score)))
                    drawCircle(Violet, radius=5.dp.toPx(), center=Offset(w/2,py(sorted[0].score)))
                }
            }
        }
        Row(Modifier.width(minWidth), horizontalArrangement=Arrangement.SpaceBetween) {
            if (sorted.size == 1) {
                Text(sorted[0].assessmentDate.format(DateTimeFormatter.ofPattern("d MMM",Locale.ENGLISH)),color=Muted,fontSize=10.sp)
            } else sorted.forEachIndexed { index, item ->
                if (index == 0 || index == sorted.lastIndex || (sorted.size <= 7 || index % 4 == 0))
                    Text(item.assessmentDate.dayOfMonth.toString(),fontSize=10.sp,color=Muted)
                else Spacer(Modifier.width(1.dp))
            }
        }
    }
}

@Composable
private fun SingleOutlookBar(score: Double) {
    val fraction = (score / 100.0).coerceIn(0.0, 1.0).toFloat()
    var animate by remember { mutableStateOf(false) }
    LaunchedEffect(score) { animate = true }
    val progress by animateFloatAsState(
        targetValue = if (animate) fraction else 0f,
        animationSpec = tween(1100), label = "savedOutlookBar"
    )
    Box(
        Modifier.fillMaxWidth().height(15.dp)
            .clip(RoundedCornerShape(50.dp))
            .background(Color.White.copy(alpha = .72f))
            .border(1.dp, Color.White.copy(alpha = .87f), RoundedCornerShape(50.dp))
            .padding(2.dp)
    ) {
        Box(
            Modifier.fillMaxWidth(progress).fillMaxHeight()
                .clip(RoundedCornerShape(40.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFCF99E9), Color(0xFF9675DF))))
        )
    }
}

@Composable
private fun ShortInsightCard(days: List<InsightDay>, outlooks: List<WellbeingPredictionStore.Entry>) {
    val paired = days.filter { it.energy in 1..5 && it.sleepMinutes != null }
    val longSleep = paired.filter { it.sleepMinutes!! >= 420L }
    val shortSleep = paired.filter { it.sleepMinutes!! < 420L }
    val description = when {
        longSleep.size >= 3 && shortSleep.size >= 3 -> {
            val a=longSleep.map { it.energy!!.toDouble() }.average()
            val b=shortSleep.map { it.energy!!.toDouble() }.average()
            "On ${longSleep.size} days with 7+ hours of recorded sleep, your same-day energy rating averaged ${"%.1f".format(Locale.US,a)}/5; on ${shortSleep.size} shorter-sleep days it averaged ${"%.1f".format(Locale.US,b)}/5. This is an association, not proof of cause."
        }
        paired.size >= 1 -> "You have ${paired.size} day${if(paired.size==1) "" else "s"} with both sleep data and a personal Check-in. More days will help reveal meaningful connections."
        outlooks.isNotEmpty() -> "Your outlook history has started. Keep adding real Check-ins to see how your estimates change over time."
        else -> "Your insights will grow as Health Connect records activity and you complete daily Check-ins."
    }
    AuroraGlass {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Color(0xFFF6DAF3).copy(alpha=.78f),CircleShape),contentAlignment=Alignment.Center) {
                Icon(Icons.Outlined.AutoAwesome,contentDescription=null,tint=Violet)
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text("Behind your outlook",color=Ink,fontSize=17.sp,fontWeight=FontWeight.Bold)
                Text("Small observations that can help you reflect", color=Muted,fontSize=11.sp)
            }
        }
        Text(description, color=Ink.copy(alpha=.86f),fontSize=13.sp,lineHeight=19.sp)
    }
}

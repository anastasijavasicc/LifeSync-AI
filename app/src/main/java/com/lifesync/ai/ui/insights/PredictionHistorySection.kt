package com.lifesync.ai.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val Purple = Color(0xFF64518F)
private val Lilac = Color(0xFF9B86CB)
private val Green = Color(0xFF4C9D81)
private val Ink = Color(0xFF302A40)
private val Muted = Color(0xFF8F899E)

/** Place this near the top of LiveInsightsScreen, before the existing insight cards. */
@Composable
fun PredictionHistorySection() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val factory = remember(context) {
        PredictionHistoryViewModel.Factory(context.applicationContext)
    }
    val vm: PredictionHistoryViewModel = viewModel(
        key = "lifesync_prediction_history",
        factory = factory
    )
    val state by vm.state.collectAsState()

    DisposableEffect(owner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tomorrow outlook", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Your progress over time", fontSize = 12.sp, color = Muted)
                }
                TextButton(onClick = vm::refresh) { Text("Refresh") }
            }

            when {
                state.isLoading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                state.error != null -> Text(state.error ?: "Error", color = MaterialTheme.colorScheme.error)
                state.comparisons.isEmpty() -> {
                    Text("Your outlook history will appear here after your first check-in.", color = Muted, fontSize = 13.sp)
                }
                else -> {
                    val latest = state.comparisons.last()
                    Surface(color = Color(0xFFF0EBFC), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("Latest prediction for ${formatDate(latest.targetDate)}", color = Purple, fontSize = 12.sp)
                            Text("${formatScore(latest.predicted)} / 100", fontWeight = FontWeight.Bold, color = Purple, fontSize = 29.sp)
                            Text(
                                latest.actual?.let { "Reported satisfaction: $it / 100" }
                                    ?: "Actual satisfaction: not reported yet",
                                fontSize = 12.sp, color = Ink
                            )
                        }
                    }

                    Text("Prediction vs. reported satisfaction", fontWeight = FontWeight.SemiBold, color = Ink)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(Purple, "Predicted")
                        LegendDot(Green, "Reported next day")
                    }
                    // Last 14 predictions. Missing actual check-ins never become zero.
                    val chartRows = state.comparisons.takeLast(14)
                    PredictionChart(chartRows)

                    val matched = state.comparisons.mapNotNull { comparison ->
                        comparison.actual?.let { abs(comparison.predicted - it) }
                    }
                    if (matched.isNotEmpty()) {
                        Text(
                            "Average absolute difference across ${matched.size} matched day(s): " +
                                    "${formatScore(matched.average())} points",
                            fontSize = 12.sp, color = Muted
                        )
                    } else {
                        Text("To compare, enter your satisfaction again tomorrow.", color = Muted, fontSize = 12.sp)
                    }

                    HorizontalDivider()
                    Text("Recent predictions", fontWeight = FontWeight.SemiBold, color = Ink)
                    state.comparisons.asReversed().take(7).forEach { comparison ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatDate(comparison.predictionDate) + " → " + formatDate(comparison.targetDate), color = Ink, fontSize = 12.sp)
                                Text(formatScore(comparison.predicted), color = Purple, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                comparison.actual?.let { "Next-day reported: $it / 100" }
                                    ?: "No next-day check-in available",
                                color = Muted, fontSize = 11.sp
                            )
                        }
                    }

                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(color = color, shape = RoundedCornerShape(50), modifier = Modifier.size(9.dp)) {}
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun PredictionChart(rows: List<PredictionComparison>) {
    if (rows.isEmpty()) return
    val minWidth = (rows.size * 46).dp.coerceAtLeast(280.dp)
    Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Box(Modifier.width(minWidth).height(148.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val margin = 14.dp.toPx()
                val widthAvailable = size.width - 2f * margin
                val heightAvailable = size.height - 2f * margin
                fun x(i: Int): Float = margin +
                        if (rows.size == 1) widthAvailable / 2f
                        else i.toFloat() / (rows.size - 1) * widthAvailable
                fun y(value: Double): Float = margin + (1f - (value.toFloat() / 100f)) * heightAvailable
                for (line in listOf(0.0, 50.0, 100.0)) {
                    drawLine(Color(0xFFEEEAF4), Offset(margin, y(line)), Offset(size.width - margin, y(line)), 1.dp.toPx())
                }
                val predictedPath = Path()
                rows.forEachIndexed { i, row ->
                    if (i == 0) predictedPath.moveTo(x(i), y(row.predicted))
                    else predictedPath.lineTo(x(i), y(row.predicted))
                }
                drawPath(predictedPath, Purple, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                rows.forEachIndexed { i, row ->
                    drawCircle(Purple, 3.5.dp.toPx(), Offset(x(i), y(row.predicted)))
                    row.actual?.let { actual ->
                        drawCircle(Green, 4.dp.toPx(), Offset(x(i), y(actual.toDouble())))
                    }
                }
                // Actual values: connect only adjacent dates with observations.
                for (i in 1 until rows.size) {
                    val previous = rows[i - 1].actual
                    val current = rows[i].actual
                    if (previous != null && current != null) {
                        drawLine(
                            Green,
                            Offset(x(i - 1), y(previous.toDouble())),
                            Offset(x(i), y(current.toDouble())),
                            strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
        Row(Modifier.width(minWidth), horizontalArrangement = Arrangement.SpaceBetween) {
            rows.forEach { row ->
                Text(row.targetDate.dayOfMonth.toString(), fontSize = 9.sp, color = Muted)
            }
        }
    }
}

private fun formatScore(value: Double): String = String.format(Locale.US, "%.1f", value)
private fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))

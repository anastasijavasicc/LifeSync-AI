
package com.lifesync.ai.ui.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.repository.WellbeingRepositoryImpl
import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.ui.components.DateSelector
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Lavender = Color(0xFF9785CB)
private val DeepPurple = Color(0xFF64518F)
private val Ink = Color(0xFF302A40)
private val Muted = Color(0xFF8F899E)
private val Background = Color(0xFFFAF8FD)
private val Lilac = Color(0xFFF0EBFC)
private val Mint = Color(0xFFE6F6EE)

@Composable
fun ActivityRoute() {
    val factory = remember {
        ActivityViewModel.Factory(
            repository = WellbeingRepositoryImpl()
        )
    }

    val viewModel: ActivityViewModel = viewModel(
        factory = factory
    )

    ActivityScreen(
        state = viewModel.uiState,
        onDateSelected = viewModel::selectDate
    )
}

@Composable
fun ActivityScreen(
    state: ActivityUiState,
    onDateSelected: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "LIFESYNC AI",
            color = Lavender,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Text(
            "Activity & Sleep",
            color = Ink,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Your weekly wellness overview",
            color = Muted,
            fontSize = 13.sp
        )

        Text(
            "Last 7 days",
            color = Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )

        DateSelector(
            dates = state.weeklyData.map { it.date },
            selectedDate = state.selectedDate,
            onDateSelected = onDateSelected
        )

        if (state.weeklyData.isEmpty()) {
            Text(
                "No activity data available.",
                color = Muted
            )
        } else {
            SleepChartCard(
                data = state.weeklyData,
                averageMinutes = state.averageSleepMinutes,
                selectedDate = state.selectedDate
            )

            StepsChartCard(
                data = state.weeklyData,
                averageSteps = state.averageSteps,
                selectedDate = state.selectedDate
            )

            state.selectedDay?.let { day ->
                SelectedDayCard(day)
            }
        }

        Text(
            "DEMO DATA · SIR PROTOTYPE",
            color = Muted,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SleepChartCard(
    data: List<DailyWellbeingData>,
    averageMinutes: Int,
    selectedDate: LocalDate
) {
    WellnessCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Average sleep",
                    color = Muted,
                    fontSize = 13.sp
                )
                Text(
                    formatMinutes(averageMinutes),
                    color = Ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Icon(
                Icons.Outlined.NightsStay,
                contentDescription = null,
                tint = Lavender,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { day ->
                val selected = day.date == selectedDate

                val progress = (
                        day.sleepMinutes / 600f
                        ).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .fillMaxHeight(progress)
                                .background(
                                    if (selected) DeepPurple
                                    else Color(0xFFDCD1F2),
                                    RoundedCornerShape(
                                        topStart = 10.dp,
                                        topEnd = 10.dp
                                    )
                                )
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        day.date.format(
                            DateTimeFormatter.ofPattern(
                                "EEE",
                                Locale.ENGLISH
                            )
                        ),
                        fontSize = 10.sp,
                        color = if (selected) DeepPurple
                        else Muted,
                        fontWeight = if (selected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            "Sleep duration across the last 7 days",
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun StepsChartCard(
    data: List<DailyWellbeingData>,
    averageSteps: Int,
    selectedDate: LocalDate
) {
    WellnessCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Average daily steps",
                    color = Muted,
                    fontSize = 13.sp
                )

                Text(
                    "%,d".format(Locale.US, averageSteps),
                    color = Ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Mint,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.DirectionsWalk,
                    contentDescription = null,
                    tint = Color(0xFF519C79)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        val maxSteps = (
                data.maxOfOrNull { it.steps } ?: 1
                ).coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            if (data.size < 2) return@Canvas

            val leftPadding = 8.dp.toPx()
            val rightPadding = 8.dp.toPx()
            val topPadding = 12.dp.toPx()
            val bottomPadding = 12.dp.toPx()

            val chartWidth = size.width -
                    leftPadding - rightPadding

            val chartHeight = size.height -
                    topPadding - bottomPadding

            val points = data.mapIndexed { index, item ->
                val x = leftPadding +
                        index * chartWidth / (data.size - 1)

                val y = topPadding +
                        chartHeight * (
                        1f - item.steps.toFloat() / maxSteps
                        )

                Offset(x, y)
            }

            for (i in 0 until points.lastIndex) {
                drawLine(
                    color = Lavender,
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            points.forEachIndexed { index, point ->
                drawCircle(
                    color = if (
                        data[index].date == selectedDate
                    ) DeepPurple else Lavender,
                    radius = if (
                        data[index].date == selectedDate
                    ) 6.dp.toPx() else 4.dp.toPx(),
                    center = point
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEach { day ->
                Text(
                    day.date.format(
                        DateTimeFormatter.ofPattern(
                            "EEE",
                            Locale.ENGLISH
                        )
                    ),
                    fontSize = 10.sp,
                    color = if (day.date == selectedDate) {
                        DeepPurple
                    } else {
                        Muted
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Daily movement trend · Demo",
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun SelectedDayCard(
    data: DailyWellbeingData
) {
    WellnessCard {
        Text(
            "Selected day",
            color = Ink,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            data.date.format(
                DateTimeFormatter.ofPattern(
                    "EEEE, MMM d",
                    Locale.ENGLISH
                )
            ),
            color = Muted,
            fontSize = 13.sp
        )

        HorizontalDivider(
            color = Color(0xFFF1EDF6)
        )

        DetailRow(
            "Sleep",
            formatMinutes(data.sleepMinutes)
        )

        DetailRow(
            "Steps",
            "%,d".format(Locale.US, data.steps)
        )

        DetailRow(
            "Average heart rate",
            "${data.averageHeartRate} bpm"
        )

        Text(
            "Values are simulated for the SIR demo.",
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 13.sp)

        Text(
            value,
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WellnessCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

private fun formatMinutes(minutes: Int): String =
    "${minutes / 60}h ${minutes % 60}m"

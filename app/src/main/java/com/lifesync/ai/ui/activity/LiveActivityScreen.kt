
package com.lifesync.ai.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifesync.ai.ui.live.LiveWellnessUiState
import com.lifesync.ai.ui.live.rememberLiveWellnessViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Purple = Color(0xFF64518F)
private val Lavender = Color(0xFF9785CB)
private val Ink = Color(0xFF302A40)
private val Muted = Color(0xFF8F899E)
private val Bg = Color(0xFFFAF8FD)

@Composable
fun LiveActivityRoute() {
    val vm = rememberLiveWellnessViewModel()
    val state by vm.state.collectAsState()

    LiveActivityScreen(
        state = state,
        onSelectDate = vm::selectDate,
        onRefresh = vm::refresh
    )
}

@Composable
private fun LiveActivityScreen(
    state: LiveWellnessUiState,
    onSelectDate: (LocalDate) -> Unit,
    onRefresh: () -> Unit
) {
    val available = state.days.mapNotNull {
        state.records[it]
    }

    val averageSteps = available
        .mapNotNull { it.steps }
        .takeIf { it.isNotEmpty() }
        ?.average()

    val averageSleep = available
        .mapNotNull { it.sleepMinutes }
        .takeIf { it.isNotEmpty() }
        ?.average()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(14.dp))

        Text(
            "LIFESYNC AI",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Lavender
        )

        Text(
            "Activity & Sleep",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )

        Text(
            "Real measurements from Health Connect",
            color = Muted,
            fontSize = 12.sp
        )

        OutlinedButton(onClick = onRefresh) {
            Text("Refresh data")
        }

        if (state.loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (!state.loading && state.error == null) {

            DailyHistoryCard(
                title = "Daily steps",
                average = averageSteps?.let {
                    "Average: ${it.toLong()} steps"
                } ?: "No step records",
                state = state,
                onSelectDate = onSelectDate,
                color = Lavender,
                maxReference = 8000L,
                readValue = { it.steps },
                formatValue = { "$it steps" }
            )

            DailyHistoryCard(
                title = "Daily sleep",
                average = averageSleep?.let {
                    "Average: ${formatMinutes(it.toLong())}"
                } ?: "No sleep records",
                state = state,
                onSelectDate = onSelectDate,
                color = Color(0xFF8584C5),
                maxReference = 540L,
                readValue = { it.sleepMinutes },
                formatValue = { formatMinutes(it) }
            )

            val selected = state.selected

            DataCard {
                Text(
                    "Selected day",
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Text(
                    state.selectedDate.format(
                        DateTimeFormatter.ofPattern(
                            "EEEE, d MMMM yyyy",
                            Locale.ENGLISH
                        )
                    ),
                    color = Purple
                )

                HorizontalDivider()

                DetailRow(
                    "Steps",
                    selected?.steps?.let {
                        "$it steps"
                    } ?: "No data"
                )

                DetailRow(
                    "Sleep",
                    selected?.sleepMinutes?.let {
                        formatMinutes(it)
                    } ?: "No data"
                )

                DetailRow(
                    "Average heart rate",
                    selected?.averageHeartRate?.let {
                        "$it bpm"
                    } ?: "No data"
                )

                DetailRow(
                    "SpO₂",
                    selected?.oxygenSaturation?.let {
                        "%.1f%%".format(Locale.US, it)
                    } ?: "No data"
                )

                DetailRow(
                    "Active calories",
                    selected?.activeCalories?.let {
                        "%.0f kcal".format(Locale.US, it)
                    } ?: "No data"
                )
            }

            Text(
                "Sleep is assigned to the date when " +
                        "the sleep session ended. Missing days " +
                        "are excluded from averages.",
                fontSize = 11.sp,
                color = Muted
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DailyHistoryCard(
    title: String,
    average: String,
    state: LiveWellnessUiState,
    onSelectDate: (LocalDate) -> Unit,
    color: Color,
    maxReference: Long,
    readValue: (
        com.lifesync.ai.data.wearable.WearableSnapshot
    ) -> Long?,
    formatValue: (Long) -> String
) {
    val values = state.days.mapNotNull { date ->
        state.records[date]?.let(readValue)
    }

    val maxValue = maxOf(
        maxReference,
        values.maxOrNull() ?: 0L,
        1L
    )

    DataCard {
        Text(
            title,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )

        Text(
            average,
            fontSize = 12.sp,
            color = Muted
        )

        state.days.forEach { date ->
            val value = state.records[date]?.let(readValue)
            val selected = date == state.selectedDate

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (selected) {
                            Color(0xFFF1ECFA)
                        } else {
                            Color.Transparent
                        },
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        onSelectDate(date)
                    }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween
                ) {
                    Text(
                        date.format(
                            DateTimeFormatter.ofPattern(
                                "EEE, d MMM",
                                Locale.ENGLISH
                            )
                        ),
                        color = if (selected) Purple else Ink,
                        fontWeight = if (selected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        fontSize = 13.sp
                    )

                    Text(
                        value?.let(formatValue) ?: "No data",
                        color = Purple,
                        fontSize = 12.sp
                    )
                }

                if (value != null) {
                    LinearProgressIndicator(
                        progress = {
                            (value.toFloat() /
                                    maxValue.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp),
                        color = color,
                        trackColor = Color(0xFFF1EDF7)
                    )
                } else {
                    Text(
                        "No recorded measurement",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DataCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
            content = content
        )
    }
}

@Composable
private fun DetailRow(
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Muted, fontSize = 13.sp)
        Text(
            value,
            color = Ink,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}

private fun formatMinutes(minutes: Long): String =
    "${minutes / 60}h ${minutes % 60}m"

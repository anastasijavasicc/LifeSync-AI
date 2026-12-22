
package com.lifesync.ai.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.repository.WellbeingRepositoryImpl
import com.lifesync.ai.domain.model.HabitInsight
import com.lifesync.ai.domain.model.InsightType
import com.lifesync.ai.domain.model.WellbeingScore
import com.lifesync.ai.domain.usecase.CalculateWellbeingScoreUseCase
import com.lifesync.ai.domain.usecase.GenerateInsightsUseCase
import com.lifesync.ai.ui.components.DateSelector
import java.time.LocalDate

private val Lavender = Color(0xFF9785CB)
private val DeepPurple = Color(0xFF64518F)
private val Ink = Color(0xFF302A40)
private val Muted = Color(0xFF8F899E)
private val Background = Color(0xFFFAF8FD)
private val Lilac = Color(0xFFF0EBFC)
private val Mint = Color(0xFFE6F6EE)
private val Peach = Color(0xFFFFF2E6)

@Composable
fun InsightsRoute() {
    val factory = remember {
        InsightsViewModel.Factory(
            repository = WellbeingRepositoryImpl(),
            calculateScore = CalculateWellbeingScoreUseCase(),
            generateInsights = GenerateInsightsUseCase()
        )
    }

    val viewModel: InsightsViewModel = viewModel(
        factory = factory
    )

    InsightsScreen(
        state = viewModel.uiState,
        onDateSelected = viewModel::selectDate
    )
}

@Composable
fun InsightsScreen(
    state: InsightsUiState,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Your insights",
                    color = Ink,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "Understand your daily habits",
                    color = Muted,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Lilac, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = DeepPurple
                )
            }
        }

        DateSelector(
            dates = state.availableDates,
            selectedDate = state.selectedDate,
            onDateSelected = onDateSelected
        )

        val score = state.wellbeingScore

        if (score == null) {
            Text(
                "No data available for this day.",
                color = Muted
            )
        } else {
            ScoreBreakdownCard(score)

            Text(
                "Personalized suggestions",
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Based on your daily demo scores",
                color = Muted,
                fontSize = 12.sp
            )

            state.insights.forEach { insight ->
                InsightCard(insight)
            }

            EnergyPredictionCard()
        }

        Text(
            "SIR DEMO · RULE-BASED ANALYSIS",
            color = Muted,
            fontSize = 10.sp,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ScoreBreakdownCard(
    score: WellbeingScore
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Wellness breakdown",
                    color = Ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = Lilac,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "${score.totalScore}/100",
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        ),
                        color = DeepPurple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            ScoreProgressRow(
                label = "Sleep",
                value = score.sleepScore,
                icon = Icons.Outlined.NightsStay,
                color = Lavender
            )

            ScoreProgressRow(
                label = "Activity",
                value = score.activityScore,
                icon = Icons.Outlined.DirectionsWalk,
                color = Color(0xFF7DB99A)
            )

            ScoreProgressRow(
                label = "Digital habits",
                value = score.digitalScore,
                icon = Icons.Outlined.Smartphone,
                color = Color(0xFFDAA07D)
            )

            Text(
                "Scores are calculated from predefined " +
                        "demo targets, not from an ML model.",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ScoreProgressRow(
    label: String,
    value: Int,
    icon: ImageVector,
    color: Color
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(21.dp)
            )

            Spacer(Modifier.width(10.dp))

            Text(
                label,
                modifier = Modifier.weight(1f),
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                "$value/100",
                color = DeepPurple,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        LinearProgressIndicator(
            progress = {
                value.coerceIn(0, 100) / 100f
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp),
            color = color,
            trackColor = Color(0xFFF1EDF7),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

@Composable
private fun InsightCard(insight: HabitInsight) {

    val icon = when (insight.type) {
        InsightType.SLEEP -> Icons.Outlined.NightsStay
        InsightType.ACTIVITY -> Icons.Outlined.DirectionsWalk
        InsightType.DIGITAL -> Icons.Outlined.Smartphone
        InsightType.POSITIVE -> Icons.Outlined.FavoriteBorder
    }

    val iconBackground = when (insight.type) {
        InsightType.SLEEP -> Lilac
        InsightType.ACTIVITY -> Mint
        InsightType.DIGITAL -> Peach
        InsightType.POSITIVE -> Lilac
    }

    val iconTint = when (insight.type) {
        InsightType.SLEEP -> DeepPurple
        InsightType.ACTIVITY -> Color(0xFF519C79)
        InsightType.DIGITAL -> Color(0xFFDAA07D)
        InsightType.POSITIVE -> Lavender
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        iconBackground,
                        RoundedCornerShape(15.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    insight.title,
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    insight.description,
                    color = Muted,
                    fontSize = 13.sp
                )

                Text(
                    "RULE-BASED · DEMO",
                    color = Lavender,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun EnergyPredictionCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Lilac
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = DeepPurple
                )

                Text(
                    "Energy prediction",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
            }

            Text(
                "A machine learning model will estimate " +
                        "the user's energy level from daily " +
                        "habits and previous check-ins.",
                fontSize = 13.sp,
                color = Muted
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White
            ) {
                Text(
                    "ML MODEL NOT YET INTEGRATED",
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 9.dp
                    ),
                    color = DeepPurple,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}


package com.lifesync.ai.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.repository.WellbeingRepositoryImpl
import com.lifesync.ai.domain.usecase.CalculateWellbeingScoreUseCase
import com.lifesync.ai.ui.components.DateSelector
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Lavender = Color(0xFF9785CB)
private val DeepPurple = Color(0xFF64518F)
private val Ink = Color(0xFF302A40)
private val Muted = Color(0xFF8F899E)
private val Lilac = Color(0xFFF0EBFC)
private val Mint = Color(0xFFE6F6EE)
private val Pink = Color(0xFFFFEAF0)

@Composable
fun DashboardRoute(
    onOpenCheckIn: () -> Unit
) {
    val factory = remember {
        DashboardViewModel.Factory(
            repository = WellbeingRepositoryImpl(),
            calculateScore = CalculateWellbeingScoreUseCase()
        )
    }

    val viewModel: DashboardViewModel = viewModel(
        factory = factory
    )

    DashboardScreen(
        state = viewModel.uiState,
        onDateSelected = viewModel::selectDate,
        onOpenCheckIn = onOpenCheckIn
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onDateSelected: (java.time.LocalDate) -> Unit,
    onOpenCheckIn: () -> Unit
) {
    val data = state.dailyData
    val score = state.wellbeingScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8FD))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            "LIFESYNC AI",
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold,
            color = Lavender
        )

        Text(
            "Your wellbeing",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )

        Text(
            "A little progress every day",
            fontSize = 13.sp,
            color = Muted
        )

        DateSelector(
            dates = state.availableDates,
            selectedDate = state.selectedDate,
            onDateSelected = onDateSelected
        )

        if (data == null || score == null) {
            Text(
                "No data available for this day.",
                color = Muted
            )
        } else {

            BalanceCard(
                totalScore = score.totalScore,
                sleepScore = score.sleepScore,
                activityScore = score.activityScore,
                digitalScore = score.digitalScore
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Daily overview",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Text(
                    state.selectedDate.format(
                        DateTimeFormatter.ofPattern(
                            "MMM d",
                            Locale.ENGLISH
                        )
                    ),
                    fontSize = 12.sp,
                    color = Lavender
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    DashboardMetricCard(
                        title = "Sleep",
                        value = formatMinutes(data.sleepMinutes),
                        subtitle = "Last night",
                        icon = Icons.Outlined.NightsStay,
                        iconBackground = Lilac,
                        iconColor = DeepPurple
                    )
                }

                Box(Modifier.weight(1f)) {
                    DashboardMetricCard(
                        title = "Steps",
                        value = "%,d".format(data.steps),
                        subtitle = "Daily movement",
                        icon = Icons.Outlined.DirectionsWalk,
                        iconBackground = Mint,
                        iconColor = Color(0xFF519C79)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    DashboardMetricCard(
                        title = "Heart rate",
                        value = "${data.averageHeartRate} bpm",
                        subtitle = "Daily average",
                        icon = Icons.Outlined.FavoriteBorder,
                        iconBackground = Pink,
                        iconColor = Color(0xFFCA7991)
                    )
                }

                Box(Modifier.weight(1f)) {
                    DashboardMetricCard(
                        title = "Screen Time",
                        value = formatMinutes(
                            data.screenTimeMinutes
                        ),
                        subtitle = "Digital habits",
                        icon = Icons.Outlined.Smartphone,
                        iconBackground = Color(0xFFFFF2E6),
                        iconColor = Color(0xFFD3A06D)
                    )
                }
            }

            CheckInPrompt(
                onClick = onOpenCheckIn
            )

            RecommendationCard(
                sleepScore = score.sleepScore,
                activityScore = score.activityScore,
                digitalScore = score.digitalScore
            )
        }

        Text(
            "DEMO DATA · SIR PROTOTYPE",
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = Muted
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BalanceCard(
    totalScore: Int,
    sleepScore: Int,
    activityScore: Int,
    digitalScore: Int
) {
    Card(
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Lavender
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFB5A2E3),
                            Color(0xFF8B75C1),
                            Color(0xFF7561AE)
                        )
                    )
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Your daily balance",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )

            AnimatedScoreRing(totalScore)

            Text(
                "Based on your daily habits",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreChip("Sleep", sleepScore, Modifier.weight(1f))
                ScoreChip("Move", activityScore, Modifier.weight(1f))
                ScoreChip("Digital", digitalScore, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AnimatedScoreRing(score: Int) {
    val progress by animateFloatAsState(
        targetValue = score.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 650),
        label = "wellbeingProgress"
    )

    Box(
        modifier = Modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()

            val circleSize = Size(
                size.width - stroke,
                size.height - stroke
            )

            val circleOffset = Offset(
                stroke / 2,
                stroke / 2
            )

            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = circleOffset,
                size = circleSize,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round
                )
            )

            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = progress * 360f,
                useCenter = false,
                topLeft = circleOffset,
                size = circleSize,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "$score",
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "out of 100",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun ScoreChip(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(14.dp)
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "$value",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        )

        Text(
            label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconBackground: Color,
    iconColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        iconBackground,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            Text(
                title,
                fontSize = 12.sp,
                color = Muted
            )

            Text(
                value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )

            Text(
                subtitle,
                fontSize = 10.sp,
                color = Muted
            )
        }
    }
}

@Composable
private fun CheckInPrompt(
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Lilac
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = Lavender
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    "How are you feeling?",
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )

                Text(
                    "Take your daily check-in",
                    color = Muted,
                    fontSize = 12.sp
                )
            }

            Icon(
                Icons.Outlined.ArrowForward,
                contentDescription = null,
                tint = DeepPurple
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    sleepScore: Int,
    activityScore: Int,
    digitalScore: Int
) {
    val recommendation = when {
        sleepScore < 70 ->
            "Your sleep duration was below the demo target. " +
                    "Try keeping a consistent sleep schedule."

        activityScore < 60 ->
            "A little movement can make a difference. " +
                    "Consider taking a short walk today."

        digitalScore < 50 ->
            "You have spent more time on your phone than " +
                    "your demo goal. Consider taking a screen break."

        else ->
            "You're making steady progress. " +
                    "Keep building your daily habits!"
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Lavender,
                modifier = Modifier.size(28.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Daily suggestion",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Text(
                    recommendation,
                    fontSize = 13.sp,
                    color = Muted
                )

                Text(
                    "Rule-based suggestion · Demo",
                    color = Lavender,
                    fontSize = 10.sp
                )
            }
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    return "${minutes / 60}h ${minutes % 60}m"
}

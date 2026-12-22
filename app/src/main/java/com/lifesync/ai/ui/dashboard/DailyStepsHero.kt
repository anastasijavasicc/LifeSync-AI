package com.lifesync.ai.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

private val HeroInk = Color(0xFF302A40)
private val HeroPurple = Color(0xFF64518F)
private val HeroMuted = Color(0xFF8F899E)

/** Compact replacement for the old oversized goal ring. Pass actual step count. */
@Composable
fun DailyStepsHero(steps: Long?, goal: Long = 8000L) {
    val safeGoal = goal.coerceAtLeast(1L)
    val progress = ((steps ?: 0L).toFloat() / safeGoal).coerceIn(0f, 1f)
    val fmt = NumberFormat.getIntegerInstance(Locale.ENGLISH)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Today's movement", fontSize = 17.sp, color = HeroInk,
                    fontWeight = FontWeight.SemiBold)
                Text("✦", fontSize = 22.sp, color = HeroPurple)
            }
            if (steps == null) {
                Text("Steps will appear after syncing your watch.",
                    fontSize = 13.sp, color = HeroMuted)
            } else {
                Row(verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(fmt.format(steps), fontSize = 34.sp,
                        fontWeight = FontWeight.Bold, color = HeroInk)
                    Text("steps", fontSize = 14.sp, color = HeroMuted,
                        modifier = Modifier.padding(bottom = 6.dp))
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = HeroPurple,
                    trackColor = Color(0xFFF0EBFC),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
                Text(
                    if (steps >= safeGoal) "You've reached your daily goal!"
                    else "${fmt.format((safeGoal - steps).coerceAtLeast(0L))} steps to your goal",
                    fontSize = 12.sp, color = HeroMuted
                )
            }
        }
    }
}

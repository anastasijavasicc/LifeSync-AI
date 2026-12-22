package com.lifesync.ai.ui.patterns

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF2E293E)
private val Dim = Color(0xFF7F738C)
private val Violet = Color(0xFF9171D4)
private val Rose = Color(0xFFD790C8)
private val Mint = Color(0xFF56B59D)

/** Only real Check-ins and recorded device data are read by PatternsRepository. */
@Composable
fun MyPatternsRoute(
    embedded: Boolean = false,
    rangeDays: Int? = null,
    refreshSignal: Int = 0
) {
    val context = LocalContext.current
    var localRange by remember { mutableIntStateOf(7) }
    val range = rangeDays ?: localRange
    var snapshot by remember { mutableStateOf<PatternsSnapshot?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(range, refreshSignal) {
        loading = true
        error = null
        try {
            snapshot = withContext(Dispatchers.IO) {
                PatternsRepository(context.applicationContext).load(range)
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not read history"
        } finally {
            loading = false
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        if (!embedded) {
            Text("My Patterns", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Your habits, feelings and small discoveries.", color = Dim, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7 to "7D", 30 to "30D", 90 to "3M").forEach { (days, title) ->
                    val selected = range == days
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(50.dp))
                        .background(if (selected) Violet else Color.White.copy(alpha = .42f))
                        .clickable { localRange = days }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center) {
                        Text(title, color = if (selected) Color.White else Ink, fontSize = 12.sp)
                    }
                }
            }
        }
        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = Violet)
            error != null -> PremiumPanel {
                Text("Unable to open history", color = Ink, fontWeight = FontWeight.Bold)
                Text(error.orEmpty(), color = Dim, fontSize = 12.sp)
            }
            snapshot != null -> {
                val s = snapshot!!
                FindingsPanel(s)
                EmotionalCheckInsPanel(s)
                DigitalBalancePanel(s)
                Text(
                    "These patterns describe your own recorded days. They are not guaranteed causes or medical conclusions.",
                    fontSize = 11.sp, color = Dim, lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FindingsPanel(snapshot: PatternsSnapshot) {
    PremiumPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Violet)
            Spacer(Modifier.width(10.dp))
            Text("Your personal discoveries", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Text("Connections based on matching real days and your Check-ins", color = Dim, fontSize = 12.sp)
        snapshot.findings.forEachIndexed { index, finding ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(42.dp).background(Color.White.copy(alpha = .50f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(finding.icon, fontSize = 20.sp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(finding.title, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
                    Text(finding.detail, color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                    Text("Based on ${finding.sampleSize} ${if (finding.sampleSize == 1) "observation" else "observations"}",
                        color = Violet, fontSize = 11.sp)
                }
            }
            if (index != snapshot.findings.lastIndex) HorizontalDivider(color = Color.White.copy(alpha = .55f))
        }
    }
}

@Composable
private fun EmotionalCheckInsPanel(snapshot: PatternsSnapshot) {
    val recorded = snapshot.days.filter { it.mood in 1..5 || it.energy in 1..5 }
    PremiumPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Rose)
            Spacer(Modifier.width(9.dp))
            Text("How you've been feeling", fontSize = 18.sp, color = Ink, fontWeight = FontWeight.Bold)
        }
        Text("Mood and energy · your own ratings from 1 to 5", color = Dim, fontSize = 12.sp)
        if (recorded.isEmpty()) {
            EmptyNote("Add your first daily Check-in to see how your feelings change over time.")
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot("Mood", Violet)
                LegendDot("Energy", Mint)
                Spacer(Modifier.weight(1f))
                Text("${recorded.size} saved", color = Dim, fontSize = 11.sp)
            }
            recorded.takeLast(7).asReversed().forEach { day ->
                Column(
                    Modifier.fillMaxWidth().background(Color.White.copy(alpha = .38f), RoundedCornerShape(19.dp))
                        .border(1.dp, Color.White.copy(alpha = .73f), RoundedCornerShape(19.dp))
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(day.date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)),
                        color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    RatingBar("Mood", day.mood, Violet)
                    RatingBar("Energy", day.energy, Mint)
                }
            }
            if (recorded.size > 7) {
                Text("Showing the latest 7 of ${recorded.size} real Check-ins in this period.",
                    color = Dim, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun RatingBar(label: String, score: Int?, accent: Color) {
    val progress by animateFloatAsState(
        targetValue = (score?.coerceIn(0, 5) ?: 0) / 5f,
        animationSpec = tween(750), label = "ratingBar"
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(label, color = Dim, fontSize = 11.sp, modifier = Modifier.width(44.dp))
        Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(50.dp))
            .background(Color.White.copy(alpha = .80f))) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                .background(accent, RoundedCornerShape(50.dp)))
        }
        Text(score?.let { "$it/5" } ?: "—", color = Ink, fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp, modifier = Modifier.width(33.dp))
    }
}

@Composable
private fun DigitalBalancePanel(snapshot: PatternsSnapshot) {
    val complete = snapshot.days.filter { !it.partialScreen && it.screenMinutes != null }
    PremiumPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = Violet)
            Spacer(Modifier.width(9.dp))
            Text("Digital balance", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text("Daily screen-time totals, without overlapping chart lines", color = Dim, fontSize = 12.sp)
        if (complete.isEmpty()) {
            EmptyNote("Complete screen-time days will appear here when they are recorded.")
        } else {
            val avg = complete.mapNotNull { it.screenMinutes }.average()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatUsage(avg), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Violet)
                Spacer(Modifier.width(9.dp))
                Column {
                    Text("average daily use", fontSize = 12.sp, color = Dim)
                    Text("${complete.size} recorded day${if (complete.size == 1) "" else "s"}",
                        color = Dim, fontSize = 11.sp)
                }
            }
            val social = complete.mapNotNull { it.socialMinutes }
            val message = complete.mapNotNull { it.communicationMinutes }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CategoryPill(Modifier.weight(1f), "Instagram + TikTok", social, Rose)
                CategoryPill(Modifier.weight(1f), "WhatsApp", message, Mint)
            }
            Text("Recent complete days", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            val recent = complete.takeLast(7).asReversed()
            val maximum = recent.mapNotNull { it.screenMinutes }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            recent.forEach { day ->
                val minutes = day.screenMinutes ?: return@forEach
                val progress by animateFloatAsState(
                    targetValue = (minutes.toFloat() / maximum.toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(750), label = "screenDayBar"
                )
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(day.date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)),
                        fontSize = 11.sp, color = Dim, modifier = Modifier.width(42.dp))
                    Box(Modifier.weight(1f).height(11.dp).clip(RoundedCornerShape(50.dp))
                        .background(Color.White.copy(alpha = .78f))) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Rose, Violet)), RoundedCornerShape(50.dp)))
                    }
                    Text(formatUsage(minutes.toDouble()), fontSize = 11.sp, color = Ink,
                        fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
                }
            }
            if (complete.size > 7) Text("Showing the latest 7 recorded days in this period.",
                color = Dim, fontSize = 11.sp)
            Text("App categories cover only the named apps where data is available. Missing values are not treated as zero.",
                color = Dim, fontSize = 10.5f.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun CategoryPill(modifier: Modifier, name: String, minutes: List<Long>, tint: Color) {
    Column(
        modifier.background(Color.White.copy(alpha = .42f), RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = .75f), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(name, color = Dim, fontSize = 10.sp, maxLines = 1)
        Text(if (minutes.isEmpty()) "—" else formatUsage(minutes.average()),
            color = tint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyNote(message: String) {
    Text(message,
        modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = .36f), RoundedCornerShape(19.dp))
            .padding(16.dp),
        color = Dim, fontSize = 12.sp, lineHeight = 18.sp)
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, color = Dim, fontSize = 11.sp)
    }
}

private fun formatUsage(minutes: Double): String {
    val value = minutes.toLong()
    return "${value / 60}h ${value % 60}m"
}

@Composable
private fun PremiumPanel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth()
            .shadow(13.dp, shape, ambientColor = Color(0x407E60B7), spotColor = Color(0x307E60B7))
            .clip(shape)
            .background(Brush.linearGradient(listOf(
                Color(0xEDEEDFFB), Color(0xE6FAE6F5), Color(0xD8E5F9F1)
            )))
            .border(1.5.dp, Color.White.copy(alpha = .90f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp), content = content
    )
}

package com.lifesync.ai.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lifesync.ai.data.local.WellbeingPredictionStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val StoryInk = Color(0xFF332840)
private val StoryMuted = Color(0xFF776B81)
private val StoryLilac = Color(0xFF8A66B7)

/**
 * Home preview of the EXACT same persisted GLOBEM wearable estimate used by Insights.
 * Deliberately DOES NOT read legacy Open-Play LifeSatisfaction data.
 * Date matching prevents an old estimate appearing as tomorrow's forecast.
 * It never starts inference, generates scores, or sends data to Gemini.
 */
@Composable
fun TomorrowStoryCard(
    selectedDate: LocalDate,
    onCheckIn: () -> Unit,
    onAssistant: () -> Unit,
    onScoreLoaded: (Int?) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var entry by remember(selectedDate) { mutableStateOf<WellbeingPredictionStore.Entry?>(null) }
    var loading by remember(selectedDate) { mutableStateOf(true) }
    var revision by remember { mutableIntStateOf(0) }
    val targetDate = selectedDate.plusDays(1)
    val selectedIsToday = selectedDate == LocalDate.now()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(targetDate, revision) {
        loading = true
        entry = withContext(Dispatchers.IO) {
            runCatching {
                WellbeingPredictionStore(context.applicationContext).use { store ->
                    store.forDate(targetDate)
                }
            }.getOrNull()
        }
        loading = false
    }

    val score = entry?.score?.takeIf { it.isFinite() && it in 0.0..100.0 }
    LaunchedEffect(selectedDate, loading, score) {
        if (!loading) onScoreLoaded(score?.roundToInt())
    }
    val dateLabel = targetDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
    val headline = when {
        loading -> "A little look ahead"
        score == null && !selectedIsToday -> "No saved outlook"
        score == null -> "Tomorrow in focus"
        score >= 72.0 -> "A brighter outlook ahead"
        score >= 45.0 -> "A gentle, balanced outlook"
        else -> "A softer pace may help"
    }
    val subtitle = when {
        loading -> "Reading your saved ML outlook…"
        score == null && selectedIsToday -> "Your next outlook will appear after it is calculated."
        score == null -> "No ML outlook was saved for this date."
        else -> "Emotional balance estimate · wearable ML"
    }
    val ctaLabel = when {
        score != null -> "Discuss with AI"
        selectedIsToday -> "Open Check-in"
        else -> "Open Assistant"
    }
    val onOpen: () -> Unit = {
        if (score == null && selectedIsToday) onCheckIn() else onAssistant()
    }

    val shape = RoundedCornerShape(34.dp)
    Box(
        Modifier.fillMaxWidth()
            .height(228.dp)
            .shadow(12.dp, shape, ambientColor = Color(0x3FA781C0), spotColor = Color(0x30A781C0))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFF4DCF4),
                        Color(0xFFF0DFFB),
                        Color(0xFFFBE4F0),
                        Color(0xFFE3F4EE)
                    )
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = .87f), shape)
            .clickable(onClick = onOpen)
    ) {
        // Soft, lively aurora illustration – avoids the old opaque yellow disc.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xB5E4B9F5), Color(0x32DAB7EF), Color.Transparent),
                    center = Offset(w * .79f, h * .37f),
                    radius = w * .55f
                ), radius = w * .55f, center = Offset(w * .79f, h * .37f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xB8F8BADB), Color(0x45F4CADF), Color.Transparent),
                    center = Offset(w * .26f, h * .87f),
                    radius = w * .67f
                ), radius = w * .67f, center = Offset(w * .26f, h * .87f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xB8BFEFE2), Color(0x33DBF5EA), Color.Transparent),
                    center = Offset(w * .90f, h * .90f),
                    radius = w * .43f
                ), radius = w * .43f, center = Offset(w * .90f, h * .90f)
            )
            val glow = Path().apply {
                moveTo(w * .53f, -h * .12f)
                cubicTo(w * .91f, -h * .09f, w * 1.17f, h * .18f, w * 1.03f, h * .54f)
                cubicTo(w * .91f, h * .79f, w * .68f, h * .80f, w * .54f, h * .48f)
                cubicTo(w * .37f, h * .16f, w * .35f, h * .05f, w * .53f, -h * .12f)
                close()
            }
            drawPath(
                glow,
                Brush.linearGradient(
                    listOf(Color(0x86DFC4FF), Color(0x66FFD0E9), Color(0x65FFFFFF))
                )
            )
            drawCircle(Color.White.copy(alpha = .40f), radius = w * .17f,
                center = Offset(w * .83f, h * .39f))
            drawCircle(Color.White.copy(alpha = .38f), radius = w * .145f,
                center = Offset(w * .83f, h * .39f),
                style = Stroke(1.2.dp.toPx()))
            listOf(.68f to .26f, .90f to .22f, .80f to .60f).forEach { (x, y) ->
                drawCircle(Color.White.copy(alpha = .82f), 2.dp.toPx(), Offset(w * x, h * y))
            }
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 19.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null,
                        tint = StoryLilac, modifier = Modifier.size(18.dp))
                    Text(
                        if (selectedIsToday) "TOMORROW'S OUTLOOK" else "SAVED OUTLOOK",
                        color = Color(0xFF775D8D),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = .8.sp,
                        fontSize = 9.5f.sp
                    )
                }
                Box(
                    Modifier.clip(CircleShape)
                        .background(Color.White.copy(alpha = .38f))
                        .border(1.dp, Color.White.copy(alpha = .75f), CircleShape)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(dateLabel, fontSize = 10.sp, color = StoryInk, fontWeight = FontWeight.Medium)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(.86f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    headline,
                    color = StoryInk,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Normal,
                    fontSize = 24.sp,
                    lineHeight = 27.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(subtitle, color = StoryMuted, fontSize = 10.5f.sp,
                    lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                AnimatedVisibility(visible = !loading && score != null, enter = fadeIn(tween(600))) {
                    Row(verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${score?.roundToInt() ?: "—"}", fontSize = 29.sp,
                            fontWeight = FontWeight.SemiBold, color = Color(0xFF6C509F))
                        Text("/ 100", color = StoryLilac, fontSize = 15.sp,
                            modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Experimental ML estimate · not a diagnosis",
                    color = StoryMuted, fontSize = 9.sp,
                    modifier = Modifier.weight(1f), maxLines = 2, lineHeight = 12.sp
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.clip(CircleShape)
                        .background(Color.White.copy(alpha = .62f))
                        .border(1.dp, Color.White.copy(alpha = .85f), CircleShape)
                        .padding(start = 12.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(ctaLabel, fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold, color = StoryInk)
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Open $ctaLabel",
                        tint = StoryLilac, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

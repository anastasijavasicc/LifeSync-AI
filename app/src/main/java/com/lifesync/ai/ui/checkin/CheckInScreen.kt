package com.lifesync.ai.ui.checkin

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.ml.recommendations.PersonalizedAdviceEngine
import com.lifesync.ai.ml.globem.GlobemLstmInference
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val Ink = Color(0xFF2D293B)
private val Violet = Color(0xFF65518D)
private val Lilac = Color(0xFFB49CEB)
private val Muted = Color(0xFF827B8E)
private val Soft = Color(0xFFF2EBFA)
private val Mint = Color(0xFFE5F7F0)
private val Page = Color(0xFFF0DCF6)
private val Glass = Color(0xEFFFFFFF)
private val Aurora = Brush.verticalGradient(listOf(Color(0xFFF4ECFC), Color(0xFFFCF2F9), Color(0xFFF0FBF8)))
private val Tags = listOf("Work", "Study", "Social", "Exercise", "Rest")

@Composable
fun CheckInRoute() {
    val context = LocalContext.current
    val db = remember(context) { CheckInDatabaseHelper(context.applicationContext) }
    val factory = remember(db) { CheckInViewModel.Factory(db, context.applicationContext) }
    val vm: CheckInViewModel = viewModel(factory = factory)
    CheckInScreen(
        state = vm.uiState,
        onMoodSelected = vm::updateMood,
        onEnergyChanged = vm::updateEnergy,
        onStressChanged = vm::updateStress,
        onFatigueChanged = vm::updateFatigue,
        onMotivationChanged = vm::updateMotivation,
        onNoteChanged = vm::updateNote,
        onTagToggle = vm::toggleTag,
        onPanasChanged = vm::updatePanasAnswer,
        onSatisfactionChanged = vm::updateSatisfaction,
        onAffectiveValenceChanged = vm::updateAffectiveValence,
        onSleepQualityChanged = vm::updateSleepQuality,
        onHadStressChanged = vm::updateHadStress,
        onPlayedGamesChanged = vm::updatePlayedGames,
        onSave = vm::save,
        onSaveDailyOnly = vm::saveDailyOnly,
        onRefreshGlobem = vm::refreshGlobem
    )
}

@Composable
fun CheckInScreen(
    state: CheckInUiState,
    onMoodSelected: (Int) -> Unit,
    onEnergyChanged: (Int) -> Unit,
    onStressChanged: (Int) -> Unit,
    onFatigueChanged: (Int) -> Unit,
    onMotivationChanged: (Int) -> Unit,
    onNoteChanged: (String) -> Unit,
    onTagToggle: (String) -> Unit,
    onPanasChanged: (Int, Int) -> Unit,
    onSatisfactionChanged: (Int) -> Unit,
    onAffectiveValenceChanged: (Int) -> Unit,
    onSleepQualityChanged: (String) -> Unit,
    onHadStressChanged: (String) -> Unit,
    onPlayedGamesChanged: (String) -> Unit,
    onSave: () -> Unit,
    onSaveDailyOnly: () -> Unit,
    onRefreshGlobem: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    var saveRequested by remember { mutableStateOf(false) }
    var showResearch by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(state.isSaved, state.isSaving, saveRequested) {
        if (saveRequested && state.isSaved && !state.isSaving) {
            page = 3
            saveRequested = false
        }
    }
    LaunchedEffect(page) { scroll.scrollTo(0) }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    Color(0xFFF1DBF3),
                    Color(0xFFEADCF8),
                    Color(0xFFF4DAED),
                    Color(0xFFE6E3F7),
                    Color(0xFFDEF1EE)
                )
            )
        )
    ) {
        AuroraPageBackground()
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(scroll)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Feel", "Mind & Body", "Reflect", "Summary").forEachIndexed { index, name ->
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(30.dp))
                        .background(if (page == index) Ink else Soft)
                        .clickable { if (index <= page || (index == 3 && state.isSaved)) page = index }
                        .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(name, color = if (page == index) Color.White else Muted,
                            fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            if (state.isLoading) {
                CircularProgressIndicator(color = Lilac)
            } else {
                when (page) {
                    0 -> {
                        Header("Daily Check-in", "Today, ${LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))}")
                        GlassCard {
                            Text("How are you feeling today?", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Spacer(Modifier.height(18.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(5 to "🥰", 4 to "🙂", 3 to "😐", 2 to "😟", 1 to "😞").forEach { (rating, emoji) ->
                                    val label = when (rating) { 5 -> "Great"; 4 -> "Good"; 3 -> "Okay"; 2 -> "Low"; else -> "Rough" }
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                        .background(if (state.mood == rating) Soft else Color(0xFFF9F7FC))
                                        .border(if (state.mood == rating) 1.4.dp else 0.dp, Lilac, RoundedCornerShape(18.dp))
                                        .clickable { onMoodSelected(rating) }.padding(vertical = 13.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(emoji, fontSize = 27.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(label, fontSize = 10.sp, color = Ink, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        GlassCard {
                            Text("Today so far", color = Violet, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Spacer(Modifier.height(12.dp))
                            DataLine("☾", "Sleep", state.todayWearable?.sleepMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "Not available")
                            DataLine("♧", "Steps", state.todayWearable?.steps?.let { "%,d".format(Locale.US, it) } ?: "Not available")
                            Text("Measurements are from Health Connect when available.", fontSize = 11.sp, color = Muted)
                        }
                        PrimaryButton("Continue to check-in  →", enabled = state.mood in 1..5) { page = 1 }
                    }
                    1 -> {
                        Header("Mind & Body", "Rate how you've been feeling today (1 = very low, 5 = very high).")
                        listOf(
                            Triple("⚡ Energy", state.energy, onEnergyChanged),
                            Triple("〰 Stress", state.stress, onStressChanged),
                            Triple("☾ Fatigue", state.fatigue, onFatigueChanged),
                            Triple("✧ Motivation", state.motivation, onMotivationChanged)
                        ).forEach { (label, score, callback) ->
                            GlassCard { RatingRow(label, score, callback) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Back", Modifier.weight(1f)) { page = 0 }
                            Box(Modifier.weight(2f)) {
                                PrimaryButton("Next  →", enabled = listOf(state.energy, state.stress, state.fatigue, state.motivation).all { it in 1..5 }) { page = 2 }
                            }
                        }
                    }
                    2 -> {
                        Header("Reflection", "What influenced how you felt today? You can leave this blank.")
                        GlassCard {
                            Text("A moment for yourself", fontWeight = FontWeight.Bold, color = Violet)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = state.note, onValueChange = onNoteChanged,
                                placeholder = { Text("What affected your day?", color = Muted, fontSize = 13.sp) },
                                minLines = 5, maxLines = 8,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(19.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Lilac, unfocusedBorderColor = Soft)
                            )
                            Text("${state.note.length} / 500", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(15.dp))
                            Text("Tags (optional)", fontWeight = FontWeight.SemiBold, color = Ink)
                            Spacer(Modifier.height(7.dp))
                            Tags.forEach { tag ->
                                FilterChip(selected = tag in state.tags, onClick = { onTagToggle(tag) },
                                    label = { Text(tag, fontSize = 12.sp) }, modifier = Modifier.padding(end = 5.dp),
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Soft, selectedLabelColor = Violet))
                            }
                        }
                        GlassCard {
                            Text("PANAS · Emotional check-in", color = Violet, fontSize = 17.sp,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("For each feeling, select how strongly you experienced it today. " +
                                    "0 = not at all, 4 = extremely. All answers are optional until you save.",
                                color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
                            Spacer(Modifier.height(15.dp))
                            val feelings = listOf(
                                "Alert", "Inspired", "Determined", "Attentive", "Active",
                                "Upset", "Hostile", "Ashamed", "Nervous", "Afraid"
                            )
                            feelings.forEachIndexed { index, feeling ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                    Text(feeling, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Ink)
                                    Spacer(Modifier.height(6.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        (0..4).forEach { value ->
                                            val selected = state.panasAnswers.getOrNull(index) == value
                                            Box(Modifier.weight(1f).height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) Violet else Soft)
                                                .clickable { onPanasChanged(index, value) },
                                                contentAlignment = Alignment.Center) {
                                                Text(value.toString(), fontSize = 12.sp,
                                                    color = if (selected) Color.White else Ink)
                                            }
                                        }
                                    }
                                }
                            }
                            Text("Completed: ${state.panasAnswers.count { it != null }}/10",
                                color = Violet, fontSize = 11.sp)
                        }
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Soft).padding(14.dp)) {
                            Text("🔒 Your check-in stays in local storage. Cloud AI only receives selected data when you consent in the assistant.", color = Violet, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Back", Modifier.weight(1f)) { page = 1 }
                            Box(Modifier.weight(2f)) {
                                PrimaryButton(if (state.isSaving) "Saving…" else "Save check-in", enabled = !state.isSaving) {
                                    saveRequested = true
                                    onSaveDailyOnly()
                                }
                            }
                        }
                    }
                    else -> {
                        SummaryTitleBlock()
                        TomorrowHero(state, onRefreshGlobem)
                        SavedCheckInCard(state)
                        CompactReflectionCard(state)
                        SecondaryButton("Edit today's check-in", Modifier.fillMaxWidth()) { page = 0 }
                    }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SummaryTitleBlock() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(34.dp)
                    .shadow(
                        13.dp, RoundedCornerShape(50),
                        ambientColor = Color.White.copy(alpha = .86f),
                        spotColor = Color(0xFFC79FEF).copy(alpha = .57f)
                    )
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = .86f), Color(0xFFEAC7F8).copy(alpha = .66f))
                        ), RoundedCornerShape(50)
                    )
                    .border(1.2.dp, Color.White.copy(alpha = .86f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Text("✧", color = Violet, fontSize = 24.sp, lineHeight = 28.sp)
            }
            Spacer(Modifier.width(11.dp))
            Text(
                "A LITTLE LOOK AHEAD",
                fontSize = 10.sp,
                letterSpacing = 2.1.sp,
                fontWeight = FontWeight.SemiBold,
                color = Violet.copy(alpha = .90f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 2.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                "Tomorrow",
                color = Ink,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 39.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
            Text(
                "outlook",
                color = Violet,
                fontSize = 29.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.9).sp,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun AuroraPageBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Full-screen pastel atmosphere. The base itself is tinted, so no blank white bands remain.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF0D9F4),
                    Color(0xFFE8D9F8),
                    Color(0xFFF3D7EB),
                    Color(0xFFE5E6FA),
                    Color(0xFFDDF2EB)
                ),
                startY = 0f,
                endY = h
            )
        )
        // Pink aurora drift — these are actual color clouds, not white wash overlays.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF5BFE4).copy(alpha = .75f), Color(0xFFF2C8E9).copy(alpha = .27f), Color.Transparent),
                center = Offset(w * .12f, h * .18f), radius = w * .80f
            ), radius = w * .80f, center = Offset(w * .12f, h * .18f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFCDB5F7).copy(alpha = .83f), Color(0xFFDBC8FA).copy(alpha = .38f), Color.Transparent),
                center = Offset(w * .91f, h * .36f), radius = w * .78f
            ), radius = w * .78f, center = Offset(w * .91f, h * .36f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF6C2E6).copy(alpha = .68f), Color(0xFFEAD6F7).copy(alpha = .26f), Color.Transparent),
                center = Offset(w * .25f, h * .59f), radius = w * .70f
            ), radius = w * .70f, center = Offset(w * .25f, h * .59f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFBCE9DF).copy(alpha = .80f), Color(0xFFD6F1ED).copy(alpha = .38f), Color.Transparent),
                center = Offset(w * .93f, h * .81f), radius = w * .82f
            ), radius = w * .82f, center = Offset(w * .93f, h * .81f)
        )
        // Localized pearl reflections, rather than a white film over everything.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = .36f), Color.Transparent),
                center = Offset(w * .32f, h * .26f), radius = w * .30f
            ), radius = w * .30f, center = Offset(w * .32f, h * .26f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = .28f), Color.Transparent),
                center = Offset(w * .70f, h * .68f), radius = w * .29f
            ), radius = w * .29f, center = Offset(w * .70f, h * .68f)
        )
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Text("✧ $title", fontWeight = FontWeight.Bold, fontSize = 27.sp, color = Ink)
    Text(subtitle, fontSize = 13.sp, color = Muted, lineHeight = 19.sp)
}

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(Aurora)
        .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(27.dp))
        .padding(18.dp), content = content)
}

@Composable
private fun DataLine(symbol: String, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(18.dp))
        .background(Glass).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(symbol, color = Violet, fontSize = 21.sp)
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f), color = Ink, fontSize = 13.sp)
        Text(value, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RatingRow(label: String, score: Int, onChange: (Int) -> Unit) {
    Text(label, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Spacer(Modifier.height(11.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..5).forEach { n ->
            Box(Modifier.weight(1f).height(41.dp).clip(RoundedCornerShape(14.dp))
                .background(if (score == n) Lilac else Color.White.copy(alpha = .75f))
                .border(1.dp, if (score == n) Violet else Color(0xFFE2DBEB), RoundedCornerShape(14.dp))
                .clickable { onChange(n) }, contentAlignment = Alignment.Center) {
                Text(n.toString(), color = if (score == n) Ink else Muted, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Very low", color = Muted, fontSize = 10.sp)
        Text("Very high", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(55.dp),
        shape = RoundedCornerShape(27.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White)) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(55.dp),
        shape = RoundedCornerShape(27.dp), border = BorderStroke(1.dp, Lilac)) {
        Text(text, color = Ink)
    }
}

@Composable
private fun ResearchScale(label: String, value: Int?, onChange: (Int) -> Unit) {
    Spacer(Modifier.height(8.dp))
    Text(label, color = Ink, fontSize = 13.sp)
    Text(value?.let { "$it / 100" } ?: "Move slider to answer", color = Violet, fontSize = 12.sp)
    Slider(value = (value ?: 50).toFloat(), onValueChange = { onChange(it.toInt()) },
        valueRange = 0f..100f, steps = 99,
        colors = SliderDefaults.colors(thumbColor = Lilac, activeTrackColor = Violet))
}

@Composable
private fun ResearchChoices(label: String, selected: String?, choices: List<String>, onChange: (String) -> Unit) {
    Spacer(Modifier.height(8.dp))
    Text(label, color = Ink, fontSize = 13.sp)
    if (choices.isEmpty()) Text("Options unavailable", color = Muted, fontSize = 12.sp)
    choices.forEach { choice ->
        FilterChip(selected = selected == choice, onClick = { onChange(choice) },
            label = { Text(choice, fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Soft))
    }
}


// Aurora outlook: decorative paths are intentionally organic, not a rectangular card.
// The prediction continues to come exclusively from the existing trained ML model.
private val HeroLilac = Color(0xFFAA8DE8)
private val HeroPink = Color(0xFFF6CFEA)
private val HeroMint = Color(0xFFE0F6EE)

@Composable
private fun TomorrowHero(state: CheckInUiState, onRefreshGlobem: () -> Unit) {
    val prediction = (state.globemOutcome as? GlobemLstmInference.Outcome.Ready)?.prediction
    val score = prediction?.wellbeingScore?.coerceIn(0.0, 100.0)

    // Animate on entrance/re-entry, and every 30 seconds while the visual is on screen.
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val upperBound = with(density) { 90.dp.toPx() }
    val lowerBound = with(density) { (configuration.screenHeightDp.dp - 125.dp).toPx() }
    var inViewport by remember { mutableStateOf(false) }
    var cycle by remember { mutableIntStateOf(0) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(inViewport) {
        if (inViewport) {
            cycle++
            while (true) { delay(30_000L); cycle++ }
        }
    }
    LaunchedEffect(cycle, inViewport, score) {
        if (inViewport && cycle > 0) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(durationMillis = 1750, easing = FastOutSlowInEasing))
        }
    }

    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                val rect = coordinates.boundsInWindow()
                inViewport = rect.bottom > upperBound && rect.top < lowerBound
            }
    ) {
        // Soft radiance is deliberately allowed to extend into the page: no clipping to a card.
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Floating milky lilac/pink translucent aurora with pearl-white light.
            val blob = Path().apply {
                moveTo(-w * .07f, h * .16f)
                cubicTo(w * .07f, -h * .01f, w * .33f, h * .035f, w * .50f, h * .04f)
                cubicTo(w * .76f, -h * .05f, w * .97f, h * .055f, w * 1.025f, h * .20f)
                cubicTo(w * 1.10f, h * .32f, w * .83f, h * .39f, w * .77f, h * .48f)
                cubicTo(w * .53f, h * .60f, w * .21f, h * .56f, -w * .04f, h * .44f)
                cubicTo(-w * .11f, h * .31f, -w * .12f, h * .23f, -w * .07f, h * .16f)
                close()
            }
            drawPath(blob, Brush.linearGradient(
                listOf(Color(0xFFF9B8E1).copy(alpha = .91f),
                    Color(0xFFD6B7FA).copy(alpha = .87f),
                    Color(0xFFC7EAE8).copy(alpha = .82f)),
                start = Offset(0f, h * .20f), end = Offset(w, h * .44f)))
            // White pearl edge and a second soft halo that creates the reflective depth.
            drawPath(blob, Color.White.copy(alpha = .74f), style = Stroke(1.5.dp.toPx()))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = .28f), Color.White.copy(alpha = 0f)),
                    center = Offset(w * .35f, h * .18f), radius = w * .56f),
                radius = w * .56f, center = Offset(w * .35f, h * .18f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFB8F0E5).copy(alpha = .47f), Color.Transparent),
                    center = Offset(w * .90f, h * .77f), radius = w * .67f),
                radius = w * .67f, center = Offset(w * .90f, h * .77f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFF8BFE9).copy(alpha = .45f), Color.Transparent),
                    center = Offset(w * .12f, h * .62f), radius = w * .48f),
                radius = w * .48f, center = Offset(w * .12f, h * .62f)
            )
        }

        Column(
            Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("✦     ✧     ✦", color = Color.White.copy(alpha = .98f), fontSize = 22.sp)
            Spacer(Modifier.height(7.dp))
            if (state.globemLoading) {
                CircularProgressIndicator(color = HeroLilac)
                Spacer(Modifier.height(12.dp))
                Text("Preparing your outlook…", color = Ink, fontSize = 14.sp)
            } else if (score != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(score.roundToInt().toString(), fontSize = 74.sp, lineHeight = 78.sp,
                        color = Ink, fontWeight = FontWeight.Light)
                    Text("/100", fontSize = 34.sp, lineHeight = 39.sp, color = Ink,
                        fontWeight = FontWeight.Light, modifier = Modifier.padding(bottom = 9.dp))
                }
                Spacer(Modifier.height(10.dp))
                // Thick translucent pearl track with genuine white halo and slow animated fill.
                Box(Modifier.fillMaxWidth(.77f).height(17.dp)
                    .shadow(11.dp, RoundedCornerShape(50),
                        ambientColor = Color.White.copy(alpha = .92f),
                        spotColor = Color(0xFFE6D2FF).copy(alpha = .82f))
                    .background(Color.White.copy(alpha = .80f), RoundedCornerShape(50))
                    .border(2.dp, Color.White.copy(alpha = .95f), RoundedCornerShape(50))
                    .padding(2.dp)) {
                    Box(Modifier.fillMaxWidth((score / 100.0 * reveal.value).toFloat().coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(
                            Color(0xFFD8A0F0), Color(0xFF9E86E9), Color(0xFFB299F5))),
                            RoundedCornerShape(50)))
                }
                Spacer(Modifier.height(20.dp))
                Text(when {
                    score >= 75.0 -> "A brighter day may be ahead."
                    score >= 55.0 -> "You may feel moderately balanced tomorrow."
                    score >= 35.0 -> "Tomorrow may call for a gentler pace."
                    else -> "Give yourself extra care tomorrow."
                }, color = Ink, fontSize = 20.sp, lineHeight = 26.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp))
            } else {
                Text("Your outlook is taking shape", color = Ink, fontSize = 22.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Text("More activity and sleep history is needed for your score.", color = Muted,
                    fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(26.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                OutlookMetric(Icons.Filled.Bolt, "Energy", state.energy, HeroLilac, reveal.value)
                OutlookMetric(Icons.Filled.NightsStay, "Fatigue", state.fatigue, Color(0xFFB59AEA), reveal.value)
                OutlookMetric(Icons.Filled.Eco, "Motivation", state.motivation, Color(0xFFAD8BE4), reveal.value)
            }
            Spacer(Modifier.height(27.dp))
            val tips = remember(state.energy, state.fatigue, state.stress,
                state.motivation, state.todayWearable?.steps, state.todayWearable?.sleepMinutes) {
                tomorrowTips(state)
            }
            tips.forEachIndexed { index, tip ->
                OutlookAdviceRow(tip)
                if (index < tips.lastIndex) Spacer(Modifier.height(11.dp))
            }
            if (score == null) {
                Spacer(Modifier.height(16.dp))
                SecondaryButton("Refresh outlook", Modifier.fillMaxWidth(), onRefreshGlobem)
            }
        }
    }
}

@Composable
private fun OutlookMetric(icon: ImageVector, title: String, value: Int,
                          ringColor: Color, reveal: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(88.dp)) {
        Box(Modifier.size(78.dp)
            .shadow(12.dp, RoundedCornerShape(50),
                ambientColor = Color.White.copy(alpha = .85f),
                spotColor = Color(0xFFD7BCF5).copy(alpha = .38f)),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                val stroke = 5.3.dp.toPx()
                drawArc(Color.White.copy(alpha = .96f), 0f, 360f, false,
                    style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(ringColor, -90f,
                    360f * (value.coerceIn(0, 5) / 5f) * reveal,
                    false, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Icon(icon, contentDescription = title, tint = Violet, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(if (value in 1..5) "$value/5" else "—", fontSize = 13.sp, color = Violet)
    }
}

private data class OutlookTip(val icon: ImageVector, val title: String, val detail: String, val tint: Color)

private fun tomorrowTips(state: CheckInUiState): List<OutlookTip> {
    val tips = mutableListOf<OutlookTip>()
    val steps = state.todayWearable?.steps
    val sleep = state.todayWearable?.sleepMinutes
    tips += if (steps != null && steps < 6000) OutlookTip(Icons.Filled.DirectionsWalk, "Take a slightly longer walk today",
        "A little movement may help you feel more energetic tomorrow.", Color(0xFFE8DDFA))
    else OutlookTip(Icons.Filled.DirectionsWalk, "Keep movement in your day",
        "A comfortable walk can help maintain your routine.", Color(0xFFE8DDFA))
    tips += if ((sleep != null && sleep < 420L) || state.fatigue >= 4) OutlookTip(Icons.Filled.Hotel, "Aim for an earlier bedtime",
        "Extra rest may help you feel refreshed tomorrow.", Color(0xFFFBE3EE))
    else OutlookTip(Icons.Filled.Hotel, "Keep a steady sleep schedule",
        "A consistent bedtime may help you feel more rested.", Color(0xFFFBE3EE))
    tips += if (state.stress >= 4) OutlookTip(Icons.Filled.WbSunny, "Plan a slower morning",
        "Give yourself a few calm minutes before your day gets busy.", Color(0xFFDFF4ED))
    else if (state.energy in 1..2) OutlookTip(Icons.Filled.WbSunny, "Start with a gentle routine",
        "An easy morning and short breaks may help you manage your energy.", Color(0xFFDFF4ED))
    else OutlookTip(Icons.Filled.WbSunny, "Plan a calm morning routine",
        "A gentle start may set a positive tone for your day.", Color(0xFFDFF4ED))
    return tips
}

@Composable
private fun OutlookAdviceRow(tip: OutlookTip) {
    val capsule = RoundedCornerShape(36.dp)
    Row(
        Modifier.fillMaxWidth()
            .shadow(12.dp, capsule,
                ambientColor = Color.White.copy(alpha = .85f),
                spotColor = Color(0xFFAD8FD1).copy(alpha = .36f))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFFEEFB).copy(alpha = .58f),
                        Color(0xFFEDE0FF).copy(alpha = .49f),
                        Color(0xFFE1F7EE).copy(alpha = .51f)
                    )
                ), capsule)
            .border(1.5.dp, Color.White.copy(alpha = .88f), capsule)
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(Modifier.size(55.dp).background(tip.tint.copy(alpha = .84f),
            RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
            Icon(tip.icon, contentDescription = null, tint = Violet,
                modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tip.title, color = Ink, fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp, lineHeight = 17.sp)
            Text(tip.detail, color = Color(0xFF635C72), fontSize = 11.5.sp,
                lineHeight = 16.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null,
            tint = Violet.copy(alpha = .80f), modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun SavedCheckInCard(state: CheckInUiState) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp))
        .background(Brush.linearGradient(listOf(Color(0xE9DDF5EB), Color(0xE7F2DDF6), Color(0xE7E4D9F8))))
        .border(1.dp, Color.White, RoundedCornerShape(27.dp)).padding(17.dp)) {
        Text("✓  Daily check-in saved", color = Color(0xFF23866B), fontSize = 17.sp,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text("Mood ${state.mood}/5  ·  Energy ${state.energy}/5  ·  Stress ${state.stress}/5",
            color = Ink, fontSize = 12.sp, lineHeight = 20.sp)
        Text("Fatigue ${state.fatigue}/5  ·  Motivation ${state.motivation}/5",
            color = Ink, fontSize = 12.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun CompactReflectionCard(state: CheckInUiState) {
    val line = when {
        state.fatigue >= 4 -> "You reported higher fatigue today. Try balancing rest with gentle movement."
        state.stress >= 4 -> "Today felt stressful. A few peaceful breaks may be helpful."
        state.energy in 1..2 -> "Your energy was lower today. Give yourself room to recharge."
        else -> "Your daily check-in is saved. Keep noticing what helps you feel your best."
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Aurora).border(1.dp, Color.White, RoundedCornerShape(26.dp))
        .padding(18.dp)) {
        Text("✧  A little note for you", color = Violet, fontSize = 17.sp,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(line, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

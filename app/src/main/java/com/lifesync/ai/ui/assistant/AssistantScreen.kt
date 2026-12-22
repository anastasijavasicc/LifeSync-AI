package com.lifesync.ai.ui.assistant

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.data.assistant.AssistantChatMessage
import com.lifesync.ai.data.assistant.AssistantContext
import com.lifesync.ai.ui.theme.LifeSyncScreenTitle
import java.util.Locale

private val Ink = Color(0xFF292735)
private val Muted = Color(0xFF7F788A)
private val Lilac = Color(0xFF9976D9)
private val Mint = Color(0xFF5FBFA5)
private val Pink = Color(0xFFE6A3C5)
private val Rounding = RoundedCornerShape(28.dp)

@Composable
fun LifeSyncAssistantRoute() {
    val vm: AssistantViewModel = viewModel()
    val state by vm.ui.collectAsState()
    var message by remember { mutableStateOf("") }
    var showConsent by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    LaunchedEffect(state.messages.size) { if (state.messages.isNotEmpty()) scrollState.animateScrollTo(scrollState.maxValue) }

    Box(Modifier.fillMaxSize().background(Color(0xFFFCF9FF))) {
        AssistantAurora(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(scrollState)
            .padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.clip(CircleShape).background(Color.White.copy(alpha = .74f))
                    .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = Lilac, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("LifeSync Assistant", color = Color(0xFF6C5497), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Row {
                    IconButton(onClick = vm::reload) { Icon(Icons.Outlined.Refresh, "Refresh data", tint = Lilac) }
                    IconButton(onClick = { showDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Clear conversation", tint = Muted) }
                }
            }
            Box(Modifier.fillMaxWidth().height(165.dp)) {
                Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.66f)) {
                    Text(
                        text = "Your wellness\nassistant",
                        style = LifeSyncScreenTitle.copy(
                            fontSize = 31.sp,
                            lineHeight = 35.sp
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("A little guidance for a more balanced day.", color = Muted, fontSize = 12.sp,
                        lineHeight = 18.sp)
                }
                LifeSyncOrb(Modifier.align(Alignment.CenterEnd).size(148.dp))
            }

            AssistantCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Insights, null, tint = Lilac)
                    Spacer(Modifier.width(7.dp))
                    Text("Today at a glance", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(13.dp))
                val c = state.context
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    MiniMetric(Icons.Outlined.NightsStay, "Sleep", c?.sleepMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "—", Color(0xFFEFE6FC), Lilac)
                    MiniMetric(Icons.Outlined.DirectionsWalk, "Steps", c?.steps?.let { "%,d".format(Locale.US, it) } ?: "—", Color(0xFFE6F5EF), Mint)
                    MiniMetric(Icons.Outlined.FavoriteBorder, "Heart", c?.heartRate?.let { "$it bpm" } ?: "—", Color(0xFFFCEAF3), Pink)
                    MiniMetric(Icons.Outlined.Smartphone, "Screen", c?.screenMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "—", Color(0xFFF0E9FD), Lilac)
                    MiniMetric(Icons.Outlined.WbCloudy, "Weather", c?.weather?.substringAfter(": ")?.take(12) ?: "—", Color(0xFFE9F2FF), Color(0xFF79A5D1))
                }
            }

            Box(Modifier.fillMaxWidth().shadow(7.dp, Rounding).clip(Rounding)
                .background(Brush.linearGradient(listOf(Color(0xFFFFEDF8), Color(0xFFF4EAFD), Color(0xFFE9ECFF))))) {
                GuidanceHills(Modifier.fillMaxWidth().height(166.dp).align(Alignment.BottomCenter))
                Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = Lilac)
                        Spacer(Modifier.width(7.dp))
                        Text("Today's guidance", color = Color(0xFF684A98), fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                    if (state.generating && state.guidance == null) {
                        LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = Lilac)
                        Text("Personalizing your guidance…", color = Muted, fontSize = 13.sp)
                    } else {
                        Text(state.guidance ?: "Your personalized daily suggestions will appear here after you enable cloud AI.",
                            color = Ink, fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (state.consent) vm.generateDaily(force = true) else showConsent = true }) {
                            Icon(Icons.Outlined.Refresh, null, tint = Lilac, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Refresh guidance", color = Color(0xFF6D529D), fontSize = 12.sp)
                        }
                    }
                }
            }

            AssistantCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFBDA1EF), Color(0xFFE7B7DD)))),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.AutoGraph, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("What I noticed", fontSize = 15.sp, color = Ink, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(state.context?.patterns ?: "Patterns appear after enough days with recorded check-ins and wearable data.",
                            fontSize = 12.sp, color = Muted, lineHeight = 17.sp)
                    }
                    TinyBars()
                }
            }

            Text("✧  Quick actions", fontSize = 19.sp, color = Ink, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("Ask about\nmy day", Icons.Outlined.ChatBubbleOutline, Color(0xFFF0E7FC), Modifier.weight(1f)) { if(state.consent) vm.ask("How did my day look based on the available data?") else showConsent = true }
                QuickAction("Build\na routine", Icons.Outlined.Layers, Color(0xFFE4F6F0), Modifier.weight(1f)) { if(state.consent) vm.ask("Help me build a realistic daily wellbeing routine.") else showConsent = true }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("Why am\nI tired?", Icons.Outlined.HelpOutline, Color(0xFFFCECF0), Modifier.weight(1f)) { if(state.consent) vm.ask("What could my available sleep, activity and check-ins suggest about low energy? Avoid diagnoses.") else showConsent = true }
                QuickAction("Evening\nplan", Icons.Outlined.NightsStay, Color(0xFFF0E9FB), Modifier.weight(1f)) { if(state.consent) vm.ask("Create a gentle evening wellbeing plan based on my available data.") else showConsent = true }
            }

            if (state.messages.isNotEmpty()) {
                Text("Conversation", fontSize = 19.sp, color = Ink, fontWeight = FontWeight.SemiBold)
                state.messages.forEach { ChatBubble(it) }
            }
            state.error?.let { e ->
                Text(e, color = Color(0xFFAB4466), fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFEDF3)).padding(12.dp))
            }
            if (state.consent) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = .69f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Share tomorrow outlook with AI", color = Ink,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Optional: send your experimental 0–100 estimate with Gemini prompts. Off by default.",
                            color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    Switch(
                        checked = state.shareOutlook,
                        onCheckedChange = vm::setShareOutlook,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Lilac
                        )
                    )
                }
            }
            TextButton(onClick = { if (state.consent) vm.allowCloud(false) else showConsent = true }) {
                Icon(Icons.Outlined.Shield, null, tint = Lilac)
                Spacer(Modifier.width(5.dp))
                Text(if (state.consent) "Disable cloud sharing" else "Enable personalized cloud AI", color = Lilac)
            }
            Row(Modifier.fillMaxWidth().shadow(5.dp, CircleShape).clip(CircleShape)
                .background(Color.White.copy(alpha = .92f)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = Lilac, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = message,
                    onValueChange = { if (it.length <= 500) message = it },
                    modifier = Modifier.weight(1f), singleLine = false, maxLines = 4,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = Ink),
                    decorationBox = { inner ->
                        Box {
                            if (message.isBlank()) Text("Ask me anything about your habits…", fontSize = 12.sp, color = Muted)
                            inner()
                        }
                    }
                )
                Spacer(Modifier.width(5.dp))
                Box(Modifier.size(44.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFCDA8F1), Lilac)))
                    .clickable(enabled = !state.generating && message.isNotBlank()) {
                        focusManager.clearFocus()
                        if (!state.consent) showConsent = true else { vm.ask(message); message = "" }
                    }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Send, "Send message", tint = Color.White)
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }

    if (showConsent) AlertDialog(
        onDismissRequest = { showConsent = false },
        title = { Text("Enable cloud assistant?") },
        text = { Text("LifeSync sends a short summary of available wellness measurements, check-in answers and your question to Google's Gemini cloud service. Your experimental tomorrow outlook score is shared only if you enable its separate switch. No exact GPS coordinates, Reflection notes or synthetic questionnaires are sent. The AI may be inaccurate. You can disable cloud sharing anytime. Continue?") },
        confirmButton = { TextButton(onClick = { vm.allowCloud(true); showConsent = false }) { Text("I agree") } },
        dismissButton = { TextButton(onClick = { showConsent = false }) { Text("Not now") } },
        containerColor = Color(0xFFFDF9FF), shape = RoundedCornerShape(28.dp)
    )
    if (showDelete) AlertDialog(
        onDismissRequest = { showDelete = false }, title = { Text("Delete AI history?") },
        text = { Text("This deletes locally stored chat messages and generated guidance. It doesn't delete Health Connect or Check-in data.") },
        confirmButton = { TextButton(onClick = { vm.clearHistory(); showDelete = false }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
    )
}

@Composable
private fun AssistantCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().shadow(6.dp, Rounding).clip(Rounding)
        .background(Color(0xFFFEFCFF)).padding(17.dp), content = content)
}

@Composable
private fun MiniMetric(icon: ImageVector, title: String, value: String, background: Color, accent: Color) {
    Column(Modifier.width(99.dp).height(102.dp).clip(RoundedCornerShape(20.dp))
        .background(background).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Icon(icon, null, modifier = Modifier.size(21.dp), tint = accent)
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(title, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier, action: () -> Unit) {
    Column(modifier.shadow(4.dp, RoundedCornerShape(23.dp)).clip(RoundedCornerShape(23.dp))
        .background(tint).clickable(onClick = action).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Icon(icon, null, tint = Lilac, modifier = Modifier.size(25.dp))
        Text(label, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 17.sp)
    }
}

@Composable
private fun ChatBubble(msg: AssistantChatMessage) {
    val mine = msg.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Text(msg.text, color = Ink, fontSize = 13.sp, lineHeight = 19.sp,
            modifier = Modifier.fillMaxWidth(if (mine) .84f else .94f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (mine) Color(0xFFE9DEFC) else Color.White)
                .padding(14.dp))
    }
}

@Composable
private fun TinyBars() {
    Canvas(Modifier.size(width = 43.dp, height = 49.dp)) {
        listOf(.25f,.50f,.72f,.98f).forEachIndexed { i, f ->
            drawRoundRect(color = Color(0xFFB8A1E8).copy(alpha = .4f + i*.12f),
                topLeft = Offset(i * size.width / 4f, size.height * (1f - f)),
                size = Size(size.width / 5.5f, size.height * f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 9f))
        }
    }
}

@Composable
private fun LifeSyncOrb(modifier: Modifier = Modifier) {
    val phase by rememberInfiniteTransition(label = "orb").animateFloat(
        initialValue = -.04f, targetValue = .04f,
        animationSpec = infiniteRepeatable(tween(4200), repeatMode = RepeatMode.Reverse), label = "glide")
    Canvas(modifier) {
        val cx = size.width * (.49f + phase)
        val cy = size.height * .5f
        val r = size.minDimension * .37f
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEFFA), Color(0xFFDDACF4), Color(0xFF9896E8), Color(0x99B7DEFA)),
            center = Offset(cx * .83f, cy * .83f), radius = r * 1.9f), radius = r, center = Offset(cx,cy))
        drawOval(Brush.linearGradient(listOf(Color(0x77FFFFFF), Color.Transparent)),
            topLeft = Offset(cx - r*.75f, cy-r*.86f), size = Size(r*1.15f, r*.42f))
        drawOval(Color.White.copy(alpha = .85f), topLeft = Offset(size.width*.08f,size.height*.43f),
            size = Size(size.width*.84f, size.height*.19f), style = Stroke(width = 1.7.dp.toPx()))
        drawCircle(Color.White, radius = 3.dp.toPx(), center = Offset(size.width*.89f, size.height*.22f))
    }
}

@Composable
private fun GuidanceHills(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val p = Path().apply {
            moveTo(0f,size.height*.72f)
            cubicTo(size.width*.30f,size.height*.42f,size.width*.52f,size.height*.88f,size.width,size.height*.47f)
            lineTo(size.width,size.height);lineTo(0f,size.height);close()
        }
        drawPath(p, Brush.verticalGradient(listOf(Color(0x33B7A3EF),Color(0x11FFFFFF))))
        drawCircle(Color(0x77FFFFFF), radius = size.width*.095f, center = Offset(size.width*.83f,size.height*.34f))
    }
}

@Composable
private fun AssistantAurora(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF4EAFE), Color(0xFFFFF4FC), Color(0xFFF8F7FD))))
        drawCircle(Brush.radialGradient(listOf(Color(0x66DCBDFB),Color.Transparent)),
            radius = size.width * .8f, center = Offset(size.width*.85f,size.height*.13f))
        drawCircle(Brush.radialGradient(listOf(Color(0x4AB6EBDD),Color.Transparent)),
            radius = size.width*.78f, center = Offset(size.width*.15f,size.height*.38f))
    }
}

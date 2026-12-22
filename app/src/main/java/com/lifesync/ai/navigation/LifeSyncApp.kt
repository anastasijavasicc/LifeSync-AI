
package com.lifesync.ai.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

import com.lifesync.ai.data.mock.MockWellbeingDataSource
import com.lifesync.ai.ui.activity.ActivityHistoryRoute
import com.lifesync.ai.ui.activity.ActivityRoute
import com.lifesync.ai.ui.activity.LiveActivityRoute
import com.lifesync.ai.ui.checkin.CheckInRoute
import com.lifesync.ai.ui.components.PlaceholderScreen
import com.lifesync.ai.ui.dashboard.DashboardRoute
import com.lifesync.ai.ui.dashboard.DashboardScreen
import com.lifesync.ai.ui.dashboard.LiveDashboardRoute
import com.lifesync.ai.ui.insights.InsightsRoute
import com.lifesync.ai.ui.insights.LiveInsightsRoute
import com.lifesync.ai.ui.patterns.MyPatternsRoute
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifesync.ai.ui.settings.SettingsRoute
import com.lifesync.ai.ui.assistant.LifeSyncAssistantRoute

@Composable
fun LifeSyncApp() {
    var selectedScreen by remember {
        mutableStateOf(Screen.HOME)
    }

    Scaffold(
        containerColor = Color(0xFFFAF8FD),
        bottomBar = {
            LifeSyncBottomBar(
                selectedScreen = selectedScreen,
                onNavigate = { selectedScreen = it }
            )
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedScreen) {
                Screen.HOME -> LiveDashboardRoute(
                    onCheckIn = { selectedScreen = Screen.CHECK_IN },
                    onSettings = { selectedScreen = Screen.SETTINGS },
                    onAssistant = { selectedScreen = Screen.ASSISTANT }
                )

                Screen.ASSISTANT -> LifeSyncAssistantRoute()

                Screen.ACTIVITY -> ActivityHistoryRoute()

                Screen.INSIGHTS -> LifeSyncInsightsTabs()

                Screen.CHECK_IN -> CheckInRoute()


                Screen.SETTINGS -> SettingsRoute(onOpenAssistant = { selectedScreen = Screen.ASSISTANT })
            }
        }
    }
}


/** One shared range control: selection survives switching between Overview and My Patterns. */
@Composable
private fun SharedInsightsPeriodBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        listOf(7 to "7D", 30 to "30D", 90 to "3M").forEach { (days, label) ->
            val active = selected == days
            val shape = RoundedCornerShape(50.dp)
            Box(
                Modifier.weight(1f).height(47.dp)
                    .shadow(6.dp, shape,
                        ambientColor = if (active) Color(0x447A56B5) else Color.Transparent)
                    .clip(shape)
                    .background(
                        if (active) Brush.horizontalGradient(listOf(Color(0xFF9C70CF), Color(0xFF7952AD)))
                        else Brush.horizontalGradient(listOf(Color.White.copy(alpha = .34f), Color(0xFFF7E9FD).copy(alpha = .30f)))
                    )
                    .border(1.3.dp, Color.White.copy(alpha = .88f), shape)
                    .clickable { onSelect(days) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else Color(0xFF59456B))
            }
        }
        val refreshShape = RoundedCornerShape(50.dp)
        IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(47.dp).clip(refreshShape)
                .background(Color.White.copy(alpha = .28f))
                .border(1.3.dp, Color.White.copy(alpha = .88f), refreshShape)
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh insights", tint = Color(0xFF7751A7))
        }
    }
}

/** Shared premium Insights shell. Only the content scrolls; the header stays clear. */
@Composable
private fun LifeSyncInsightsTabs() {
    var patterns by remember { mutableStateOf(false) }
    var period by remember { mutableIntStateOf(7) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(Color(0xFFF5E9F9))) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.verticalGradient(listOf(
                Color(0xFFF5DFF5), Color(0xFFEEDCFB), Color(0xFFF4E6F7), Color(0xFFE4F5F5)
            )))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFF4C4DF).copy(alpha = .79f), Color.Transparent),
                    center = Offset(size.width * .14f, size.height * .28f), radius = size.width * .70f
                ), radius = size.width * .70f,
                center = Offset(size.width * .14f, size.height * .28f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFCEC5FB).copy(alpha = .72f), Color.Transparent),
                    center = Offset(size.width * .89f, size.height * .47f), radius = size.width * .62f
                ), radius = size.width * .62f,
                center = Offset(size.width * .89f, size.height * .47f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFB7F2E3).copy(alpha = .45f), Color.Transparent),
                    center = Offset(size.width * .82f, size.height * .90f), radius = size.width * .63f
                ), radius = size.width * .63f,
                center = Offset(size.width * .82f, size.height * .90f)
            )
        }
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✧", color = Color(0xFF8256A5), fontSize = 33.sp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Insights", style = com.lifesync.ai.ui.theme.LifeSyncScreenTitle)
                    Text("Your patterns, progress and little discoveries.",
                        color = Color(0xFF756780), fontSize = 11.5f.sp)
                }
            }
            val frame = RoundedCornerShape(50.dp)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)
                    .shadow(10.dp, frame, ambientColor = Color(0x509469C1), spotColor = Color(0x439469C1))
                    .clip(frame).background(Color.White.copy(alpha = .30f))
                    .border(1.5.dp, Color.White.copy(alpha = .88f), frame).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(false to "Overview", true to "My Patterns").forEach { (selected, label) ->
                    val active = patterns == selected
                    val shape = RoundedCornerShape(40.dp)
                    Box(Modifier.weight(1f).clip(shape)
                        .background(if (active) Brush.horizontalGradient(listOf(Color(0xFF765296), Color(0xFF46315F)))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                        .clickable { patterns = selected }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center) {
                        Text(label, color = if (active) Color.White else Color(0xFF604C75),
                            fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            SharedInsightsPeriodBar(
                selected = period,
                onSelect = { period = it },
                onRefresh = { refreshCounter++ }
            )
            Box(Modifier.weight(1f).clipToBounds()) {
                if (patterns) MyPatternsRoute(
                    embedded = true, rangeDays = period, refreshSignal = refreshCounter
                ) else LiveInsightsRoute(rangeDays = period, refreshSignal = refreshCounter)
            }
        }
    }
}

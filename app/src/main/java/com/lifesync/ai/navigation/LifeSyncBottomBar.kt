package com.lifesync.ai.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Charcoal = Color(0xFF292735)
private val Lavender = Color(0xFFC0A8FF)
private data class NavChoice(val screen: Screen, val text: String, val image: ImageVector)
private val navigation = listOf(
    NavChoice(Screen.HOME, "Home", Icons.Outlined.Home),
    NavChoice(Screen.ASSISTANT, "Assistant", Icons.Outlined.AutoAwesome),
    NavChoice(Screen.ACTIVITY, "Activity", Icons.Outlined.DirectionsWalk),
    NavChoice(Screen.INSIGHTS, "Insights", Icons.Outlined.AutoAwesome)
)

@Composable
fun LifeSyncBottomBar(selectedScreen: Screen, onNavigate: (Screen) -> Unit) {
    Box(Modifier.fillMaxWidth().height(91.dp).padding(bottom = 9.dp),
        contentAlignment = Alignment.BottomCenter) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(66.dp)
            .shadow(15.dp, CircleShape, ambientColor = Color(0x33292735), spotColor = Color(0x33292735))
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Charcoal, Color(0xFF383344), Charcoal)))
            .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            navigation.take(2).forEach { item ->
                NavTab(item, selectedScreen == item.screen, Modifier.weight(1f)) { onNavigate(item.screen) }
            }
            Spacer(Modifier.width(62.dp))
            navigation.drop(2).forEach { item ->
                NavTab(item, selectedScreen == item.screen, Modifier.weight(1f)) { onNavigate(item.screen) }
            }
        }
        val pressSource = remember { MutableInteractionSource() }
        val pressed by pressSource.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) .90f else 1f,
            animationSpec = spring(dampingRatio = .60f), label = "plusPress")
        Box(Modifier.align(Alignment.TopCenter).size(67.dp).scale(scale)
            .shadow(13.dp, CircleShape, spotColor = Color(0x559F7ED4))
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFDDB4F3), Color(0xFFAD9EED), Color(0xFFF3B8D2))))
            .padding(5.dp)
            .clip(CircleShape)
            .background(Charcoal)
            .clickable(interactionSource = pressSource, indication = null) { onNavigate(Screen.CHECK_IN) },
            contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, "New check-in", tint = Color.White, modifier = Modifier.size(31.dp))
        }
    }
}

@Composable
private fun NavTab(item: NavChoice, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = .7f), label = "navTabScale")
    Column(modifier.fillMaxHeight().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Icon(item.image, item.text, modifier = Modifier.size(22.dp).scale(scale),
            tint = if (selected) Lavender else Color(0xFFCCC8D1))
        Spacer(Modifier.height(3.dp))
        Text(item.text, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFFC6BECE))
    }
}

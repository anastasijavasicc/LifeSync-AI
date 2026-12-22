package com.lifesync.ai.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifesync.ai.context.PlacesActivity
import com.lifesync.ai.data.preferences.SettingsRepository
import com.lifesync.ai.ui.weather.WeatherSettingsActivity
import java.util.Locale

internal val SettingsInk = Color(0xFF302942)
internal val SettingsViolet = Color(0xFF71549F)
internal val SettingsLilac = Color(0xFFB59AE7)
internal val SettingsMuted = Color(0xFF81758C)
internal val SettingsMint = Color(0xFF2D9B83)
private val Shell = RoundedCornerShape(29.dp)

@Composable
fun SettingsRoute(onOpenAssistant: () -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context.applicationContext) }
    val factory = remember(repository) { SettingsViewModel.Factory(repository) }
    val viewModel: SettingsViewModel = viewModel(factory = factory)

    SettingsScreen(
        state = viewModel.uiState,
        onStepsChanged = viewModel::updateSteps,
        onScreenTimeChanged = viewModel::updateScreenTime,
        onSave = viewModel::save,
        onOpenAssistant = onOpenAssistant
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onStepsChanged: (Int) -> Unit,
    onScreenTimeChanged: (Int) -> Unit,
    onSave: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color(0xFFF1E7F7))) {
        SettingsAuroraBackground()
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(45.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .42f))
                        .border(1.2.dp, Color.White.copy(alpha = .92f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = SettingsViolet,
                        modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text(
                        "Settings",
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 33.sp,
                        lineHeight = 39.sp,
                        color = SettingsInk
                    )
                    Text("Your space, your pace", color = SettingsMuted,
                        fontSize = 12.sp)
                }
            }

            // Organic, pastel introduction; decorative only, no invented statistics.
            Box(
                modifier = Modifier.fillMaxWidth().shadow(13.dp, Shell,
                    ambientColor = Color(0xFFCEB4EB).copy(alpha = .20f),
                    spotColor = Color(0xFFCC9FDF).copy(alpha = .18f))
                    .clip(Shell)
                    .background(Brush.linearGradient(listOf(
                        Color(0xFFE6D2F9).copy(alpha = .89f),
                        Color(0xFFF4D7EE).copy(alpha = .86f),
                        Color(0xFFD8F5EA).copy(alpha = .87f)
                    )))
                    .border(1.5.dp, Color.White.copy(alpha = .82f), Shell)
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White.copy(alpha=.62f), Color.Transparent),
                            center=Offset(size.width * .77f,size.height * .13f),radius=size.width * .46f),
                        radius=size.width * .46f,center=Offset(size.width*.77f,size.height*.13f)
                    )
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xFFD7BCF7).copy(alpha=.46f),Color.Transparent),
                            center=Offset(size.width * .11f,size.height * .85f),radius=size.width * .45f),
                        radius=size.width*.45f,center=Offset(size.width*.11f,size.height*.85f)
                    )
                }
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("MADE FOR YOUR WELLBEING", color=SettingsViolet,
                            fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.15.sp)
                        Text("A little more you.", color=SettingsInk,
                            fontFamily=FontFamily.Serif,fontStyle=FontStyle.Italic,
                            fontSize=26.sp,lineHeight=31.sp)
                        Text("Choose your goals, manage your data and keep your insights personal.",
                            color=Color(0xFF655876),fontSize=12.sp,lineHeight=18.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(63.dp).shadow(10.dp, CircleShape,
                        ambientColor=Color.White.copy(alpha=.70f),
                        spotColor=Color(0xFFAF8CD8).copy(alpha=.25f))
                        .background(Color.White.copy(alpha=.50f),CircleShape)
                        .border(1.dp, Color.White.copy(alpha=.95f),CircleShape),
                        contentAlignment=Alignment.Center) {
                        Icon(Icons.Outlined.FavoriteBorder,null,tint=SettingsViolet,
                            modifier=Modifier.size(30.dp))
                    }
                }
            }

            SettingsSection(
                icon=Icons.Outlined.Watch,
                title="Connected data",
                subtitle="Real permissions and readings from your devices"
            ) {
                WearableDataCard()
                ScreenTimeExperimentCard()
                InfoStrip(Icons.Outlined.FavoriteBorder, "Daily check-in",
                    "Your answers are saved locally on this phone.")
            }

            SettingsSection(
                icon=Icons.Outlined.Flag,
                title="Daily goals",
                subtitle="Personal targets you can change whenever you like"
            ) {
                GoalSelector(
                    title="Daily steps",
                    icon=Icons.Outlined.DirectionsWalk,
                    description=String.format(Locale.US,"%,d steps",state.goals.dailySteps),
                    options=listOf(6000 to "6k",8000 to "8k",10000 to "10k"),
                    selected=state.goals.dailySteps,
                    onSelected=onStepsChanged
                )
                HorizontalDivider(color=Color.White.copy(alpha=.60f))
                GoalSelector(
                    title="Screen time goal",
                    icon=Icons.Outlined.Smartphone,
                    description="${state.goals.screenTimeMinutes / 60} hours",
                    options=listOf(120 to "2h",180 to "3h",240 to "4h"),
                    selected=state.goals.screenTimeMinutes,
                    onSelected=onScreenTimeChanged
                )
                Text("Targets are stored locally. They do not change the trained ML model.",
                    color=SettingsMuted,fontSize=11.sp,lineHeight=17.sp)
                Button(
                    onClick=onSave,
                    enabled=state.hasUnsavedChanges && !state.isSaving,
                    modifier=Modifier.fillMaxWidth().height(51.dp),
                    shape=RoundedCornerShape(24.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=SettingsInk,
                        contentColor=Color.White)
                ) {
                    Icon(Icons.Outlined.CheckCircleOutline,null,modifier=Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isSaving) "Saving..." else "Save my goals",
                        fontWeight=FontWeight.SemiBold)
                }
                state.message?.let { message ->
                    Text(message, fontSize=12.sp,
                        color=if (message.startsWith("Preferences saved")) SettingsMint
                        else MaterialTheme.colorScheme.error)
                }
            }

            SettingsSection(
                icon=Icons.Outlined.Shield,
                title="Privacy & AI",
                subtitle="Decide what your assistant can use"
            ) {
                AssistantPrivacyStatus()
                InfoStrip(Icons.Outlined.Lock, "Private by default",
                    "Check-in notes and saved predictions stay on your device. " +
                            "Selected information is sent to Gemini only with your consent.")
                SettingsActionRow(
                    icon=Icons.Outlined.AutoAwesome,
                    title="Manage AI sharing",
                    subtitle="Cloud consent and tomorrow outlook",
                    onClick=onOpenAssistant
                )
            }

            SettingsSection(
                icon=Icons.Outlined.Cloud,
                title="Location & context",
                subtitle="Weather and your saved familiar places"
            ) {
                SettingsActionRow(
                    icon=Icons.Outlined.WbSunny,
                    title="Weather settings",
                    subtitle="Automatic location and weather context",
                    onClick={ context.startActivity(Intent(context, WeatherSettingsActivity::class.java)) }
                )
                SettingsActionRow(
                    icon=Icons.Outlined.Place,
                    title="Saved places",
                    subtitle="Location-based reminders and places",
                    onClick={ context.startActivity(Intent(context, PlacesActivity::class.java)) }
                )
            }

            SettingsSection(
                icon=Icons.Outlined.Storage,
                title="Data & permissions",
                subtitle="Know where your information is kept"
            ) {
                InfoStrip(Icons.Outlined.Storage, "Local history",
                    "Your check-ins, wellbeing scores and cached readings are stored on this device.")
                SettingsActionRow(
                    icon=Icons.Outlined.Settings,
                    title="Android app permissions",
                    subtitle="Review access in your phone's settings",
                    onClick={
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"))
                        )
                    }
                )
                Text("Uninstalling or clearing app storage may remove locally saved data.",
                    color=SettingsMuted,fontSize=11.sp,lineHeight=17.sp)
            }

            Text("LIFESYNC AI  ·  MASTER PROTOTYPE",
                color=SettingsViolet.copy(alpha=.64f),fontSize=10.sp,
                fontWeight=FontWeight.SemiBold,letterSpacing=1.5.sp,
                modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
            Spacer(Modifier.height(25.dp))
        }
    }
}

@Composable
internal fun SettingsGlassSection(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier=Modifier.fillMaxWidth().shadow(13.dp, Shell,
            ambientColor=Color(0xFFCEB4E4).copy(alpha=.14f),
            spotColor=Color(0xFFD0A8DB).copy(alpha=.12f))
            .background(Brush.linearGradient(listOf(
                Color(0xFFFBF4FF).copy(alpha=.78f),
                Color(0xFFFFF4FC).copy(alpha=.63f),
                Color(0xFFF4FFFB).copy(alpha=.67f)
            )),Shell)
            .border(1.3.dp,Color.White.copy(alpha=.85f),Shell)
            .padding(17.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp),
        content=content
    )
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    SettingsGlassSection {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(
                Color(0xFFEADDF9).copy(alpha=.74f), RoundedCornerShape(15.dp)),
                contentAlignment=Alignment.Center) {
                Icon(icon,null,tint=SettingsViolet,modifier=Modifier.size(22.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(title,color=SettingsInk,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                Text(subtitle,color=SettingsMuted,fontSize=11.sp,lineHeight=16.sp)
            }
        }
        content()
    }
}

@Composable
internal fun SettingsDataPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier=Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(
                Color.White.copy(alpha=.45f),
                Color(0xFFF1E9FC).copy(alpha=.42f),
                Color(0xFFF1FCF9).copy(alpha=.38f)
            )),RoundedCornerShape(22.dp))
            .border(1.dp,Color.White.copy(alpha=.80f),RoundedCornerShape(22.dp))
            .padding(13.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp),
        content=content
    )
}

@Composable
internal fun SettingsMetricLine(label:String,value:String) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=SettingsMuted,fontSize=12.sp,modifier=Modifier.weight(1f))
        Text(value,color=SettingsInk,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
internal fun SettingsStatusPill(text:String,positive:Boolean) {
    Box(Modifier.clip(RoundedCornerShape(30.dp))
        .background(if(positive) Color(0xFFDCF4E9) else Color(0xFFF3E6F9))
        .padding(horizontal=10.dp,vertical=6.dp)) {
        Text(text,color=if(positive) Color(0xFF247F68) else SettingsViolet,
            fontSize=10.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable
private fun GoalSelector(
    title:String, icon:ImageVector, description:String,
    options:List<Pair<Int,String>>,selected:Int,onSelected:(Int)->Unit
) {
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(icon,null,tint=SettingsViolet,modifier=Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title,color=SettingsInk,fontWeight=FontWeight.Medium,
                fontSize=13.sp,modifier=Modifier.weight(1f))
            Text(description,color=SettingsViolet,fontSize=12.sp,
                fontWeight=FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            options.forEach { (amount,label) ->
                val active=amount==selected
                Box(Modifier.weight(1f).clip(RoundedCornerShape(19.dp))
                    .background(if(active) Brush.horizontalGradient(listOf(
                        Color(0xFF7E63A8),Color(0xFF604783)))
                    else Brush.horizontalGradient(listOf(
                        Color.White.copy(alpha=.43f),Color.White.copy(alpha=.30f))))
                    .border(1.dp,if(active) Color(0xFF6F56A2)
                    else Color.White.copy(alpha=.84f),RoundedCornerShape(19.dp))
                    .clickable { onSelected(amount) }
                    .padding(vertical=12.dp),contentAlignment=Alignment.Center) {
                    Text(label,color=if(active)Color.White else SettingsViolet,
                        fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun InfoStrip(icon:ImageVector,title:String,detail:String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(Color.White.copy(alpha=.34f))
        .padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=SettingsViolet,modifier=Modifier.size(21.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title,color=SettingsInk,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
            Text(detail,color=SettingsMuted,fontSize=11.sp,lineHeight=16.sp)
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon:ImageVector,title:String,subtitle:String,onClick:()->Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha=.41f))
            .border(1.dp,Color.White.copy(alpha=.63f),RoundedCornerShape(20.dp))
            .clickable(onClick=onClick).padding(12.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Box(Modifier.size(37.dp).background(Color(0xFFE9DDF7).copy(alpha=.78f),
            RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center) {
            Icon(icon,null,tint=SettingsViolet,modifier=Modifier.size(20.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title,fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=SettingsInk)
            Text(subtitle,fontSize=11.sp,color=SettingsMuted,lineHeight=16.sp)
        }
        Icon(Icons.Outlined.ChevronRight,null,tint=SettingsViolet,
            modifier=Modifier.size(21.dp))
    }
}

@Composable
private fun AssistantPrivacyStatus() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("lifesync_ai_consent",0)
    }
    var consent by remember { mutableStateOf(prefs.getBoolean("cloud_enabled",false)) }
    var outlook by remember { mutableStateOf(prefs.getBoolean("cloud_outlook_opt_in",false)) }
    DisposableEffect(owner,prefs) {
        val listener=LifecycleEventObserver { _,event ->
            if(event==Lifecycle.Event.ON_RESUME) {
                consent=prefs.getBoolean("cloud_enabled",false)
                outlook=prefs.getBoolean("cloud_outlook_opt_in",false)
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose { owner.lifecycle.removeObserver(listener) }
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Gemini cloud assistant",color=SettingsInk,fontSize=13.sp,
            modifier=Modifier.weight(1f))
        SettingsStatusPill(if(consent) "Enabled" else "Off",consent)
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Share wellbeing outlook",color=SettingsInk,fontSize=13.sp,
            modifier=Modifier.weight(1f))
        SettingsStatusPill(if(consent&&outlook) "Enabled" else "Off",consent&&outlook)
    }
}

@Composable
private fun SettingsAuroraBackground() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(
            Color(0xFFEADAF5),Color(0xFFF4DFF0),
            Color(0xFFE9E2F5),Color(0xFFDEF3EC)
        )))
        val w=size.width;val h=size.height
        drawCircle(Brush.radialGradient(listOf(
            Color(0xFFD6B3F1).copy(alpha=.73f),Color.Transparent),
            center=Offset(w*.88f,h*.14f),radius=w*.75f),
            radius=w*.75f,center=Offset(w*.88f,h*.14f))
        drawCircle(Brush.radialGradient(listOf(
            Color(0xFFF4C2E4).copy(alpha=.70f),Color.Transparent),
            center=Offset(w*.10f,h*.46f),radius=w*.85f),
            radius=w*.85f,center=Offset(w*.10f,h*.46f))
        drawCircle(Brush.radialGradient(listOf(
            Color(0xFFD4F5E8).copy(alpha=.77f),Color.Transparent),
            center=Offset(w*.85f,h*.88f),radius=w*.76f),
            radius=w*.76f,center=Offset(w*.85f,h*.88f))
        drawCircle(Brush.radialGradient(listOf(
            Color.White.copy(alpha=.46f),Color.Transparent),
            center=Offset(w*.25f,h*.18f),radius=w*.55f),
            radius=w*.55f,center=Offset(w*.25f,h*.18f))
    }
}

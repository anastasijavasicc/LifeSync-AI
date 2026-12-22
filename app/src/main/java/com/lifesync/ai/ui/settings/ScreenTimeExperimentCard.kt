package com.lifesync.ai.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lifesync.ai.data.screentime.AndroidUsageDataSource
import com.lifesync.ai.data.screentime.ScreenTimeResult

@Composable
fun ScreenTimeExperimentCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val owner = LocalLifecycleOwner.current
    val dataSource=remember(context){ AndroidUsageDataSource(context.applicationContext) }
    var permission by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ScreenTimeResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    fun refresh() {
        permission=dataSource.hasUsageAccess()
        if(!permission){ result=null;error=null;return }
        try { result=dataSource.getTodayScreenTime();error=null }
        catch(e:Exception){result=null;error=e.message?:"Unable to read usage data"}
    }
    DisposableEffect(owner,dataSource){
        val observer=LifecycleEventObserver{_,event->
            if(event==Lifecycle.Event.ON_RESUME)refresh()
        }
        owner.lifecycle.addObserver(observer)
        refresh()
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    SettingsDataPanel {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Outlined.Smartphone,null,tint=SettingsViolet,
                modifier=Modifier.size(23.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)){
                Text("Screen time",fontSize=13.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color=SettingsInk)
                Text("Android Usage Access",fontSize=11.sp,color=SettingsMuted)
            }
            SettingsStatusPill(if(permission) "Allowed" else "Permission needed",permission)
        }
        if(!permission) {
            Text("Grant access to view app use on this Android phone.",
                fontSize=11.sp,color=SettingsMuted)
            OutlinedButton(onClick={ context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                shape=RoundedCornerShape(19.dp)) { Text("Open usage settings") }
        } else {
            result?.let { usage ->
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Today",fontSize=12.sp,color=SettingsMuted,
                        modifier=Modifier.weight(1f))
                    Text(formatUsage(usage.totalMinutes),fontSize=18.sp,
                        color=SettingsViolet,
                        fontWeight=androidx.compose.ui.text.font.FontWeight.Bold)
                }
                if(expanded){
                    if(usage.apps.isEmpty())Text("No app usage found for today.",
                        fontSize=11.sp,color=SettingsMuted)
                    usage.apps.take(4).forEach { app ->
                        SettingsMetricLine(app.displayName,formatUsage(app.durationMinutes))
                        val fraction=if(usage.totalMinutes>0L)
                            (app.durationMinutes.toFloat()/usage.totalMinutes.toFloat()).coerceIn(0f,1f)
                        else 0f
                        LinearProgressIndicator(progress={fraction},
                            modifier=Modifier.fillMaxWidth().height(6.dp),
                            color=SettingsLilac,trackColor=Color.White.copy(alpha=.47f))
                    }
                    Text("Aggregated foreground app usage; may differ from Digital Wellbeing.",
                        color=SettingsMuted,fontSize=10.sp,lineHeight=15.sp)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                TextButton(onClick={expanded=!expanded}){
                    Text(if(expanded)"Hide details" else "View details",color=SettingsViolet)
                }
                TextButton(onClick={refresh()}){
                    Icon(Icons.Outlined.Refresh,null,tint=SettingsViolet,modifier=Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Refresh",color=SettingsViolet)
                }
            }
        }
        error?.let { Text(it,fontSize=11.sp,color=MaterialTheme.colorScheme.error) }
    }
}
private fun formatUsage(minutes:Long):String {
    val h=minutes/60; val m=minutes%60
    return if(h>0)"${h}h ${m}m" else "${m}m"
}

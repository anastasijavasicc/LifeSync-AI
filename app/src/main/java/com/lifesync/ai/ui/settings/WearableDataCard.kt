package com.lifesync.ai.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import com.lifesync.ai.data.wearable.HealthConnectDataSource
import com.lifesync.ai.data.wearable.WearableSnapshot
import kotlinx.coroutines.launch

private val wearablePermissions = setOf(
    HealthPermission.getReadPermission(StepsRecord::class),
    HealthPermission.getReadPermission(HeartRateRecord::class),
    HealthPermission.getReadPermission(SleepSessionRecord::class),
    HealthPermission.getReadPermission(OxygenSaturationRecord::class),
    HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
)

@Composable
fun WearableDataCard() {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val sdkStatus=remember(context){ HealthConnectClient.getSdkStatus(context) }
    val source=remember(context,sdkStatus) {
        if(sdkStatus==HealthConnectClient.SDK_AVAILABLE)HealthConnectDataSource(context)
        else null
    }
    var granted by remember { mutableStateOf(emptySet<String>()) }
    var snapshot by remember { mutableStateOf<WearableSnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    fun refresh() {
        val reader=source ?: return
        scope.launch {
            loading=true
            try {
                val permissions=reader.getGrantedPermissions()
                granted=permissions
                if(permissions.containsAll(wearablePermissions)) {
                    snapshot=reader.readSnapshot()
                    error=null
                } else { snapshot=null;error=null }
            }catch(e:Exception){snapshot=null;error=e.message?:"Unable to read Health Connect"}
            finally{loading=false}
        }
    }
    val launcher=rememberLauncherForActivityResult(
        contract=PermissionController.createRequestPermissionResultContract()
    ) { permissions->
        granted=permissions
        refresh()
    }
    LaunchedEffect(source){ if(source!=null)refresh() }
    val ready=source!=null && granted.containsAll(wearablePermissions)

    SettingsDataPanel {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Outlined.Watch,null,tint=SettingsViolet,
                modifier=Modifier.size(23.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)){
                Text("Wearable health data",fontSize=13.sp,
                    fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,color=SettingsInk)
                Text("Health Connect · synced device readings",
                    fontSize=11.sp,color=SettingsMuted)
            }
            SettingsStatusPill(
                when {
                    source==null -> "Unavailable"
                    ready -> "Allowed"
                    else -> "Permission needed"
                },ready
            )
        }
        when {
            source==null -> Text("Health Connect is unavailable or needs an update.",
                fontSize=11.sp,color=SettingsMuted)
            !ready -> {
                Text("Allow access to steps, sleep, heart rate, oxygen and active calories.",
                    fontSize=11.sp,color=SettingsMuted)
                OutlinedButton(onClick={launcher.launch(wearablePermissions)},
                    shape=RoundedCornerShape(19.dp)) { Text("Connect health data") }
            }
            else -> {
                Text("Required data permissions are granted. Data availability depends on sync.",
                    fontSize=11.sp,color=SettingsMuted,lineHeight=17.sp)
                if(expanded) {
                    snapshot?.let { data ->
                        SettingsMetricLine("Steps",data.steps?.toString()?:"No data")
                        SettingsMetricLine("Average heart rate",data.averageHeartRate?.let{"$it bpm"}?:"No data")
                        SettingsMetricLine("Last sleep session",data.sleepMinutes?.let{"${it/60}h ${it%60}m"}?:"No data")
                        SettingsMetricLine("Last SpO₂",data.oxygenSaturation?.let{"%.1f%%".format(it)}?:"No data")
                        SettingsMetricLine("Active calories",data.activeCalories?.let{"%.0f kcal".format(it)}?:"No data")
                    }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick={expanded=!expanded}) {
                        Text(if(expanded)"Hide readings" else "View readings",color=SettingsViolet)
                    }
                    TextButton(onClick={refresh()},enabled=!loading) {
                        Icon(Icons.Outlined.Refresh,null,tint=SettingsViolet,modifier=Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(if(loading)"Loading..." else "Refresh",color=SettingsViolet)
                    }
                }
            }
        }
        error?.let{ Text(it,fontSize=11.sp,color=MaterialTheme.colorScheme.error) }
    }
}

package com.lifesync.ai.context

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.lifesync.ai.ui.theme.LifeSyncAITheme
import java.util.UUID

class PlacesActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState)
        setContent { LifeSyncAITheme { PlacesContent() } }
    }
    @Composable private fun PlacesContent() {
        val store=remember{ContextStore(this)}
        val registrar=remember{GeofenceRegistrar(this)}
        var places by remember{mutableStateOf(store.allPlaces())}
        var selected by remember{mutableStateOf("Gym")}
        var customName by remember{mutableStateOf("")}
        var radius by remember { mutableFloatStateOf(180f) }
        var status by remember{mutableStateOf("Allow location in settings, then save a place.")}
        var busy by remember{mutableStateOf(false)}
        val foreground=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            status=if(granted) "Precise location granted. Next enable 'Allow all the time' in app settings." else "Location permission not granted."
        }
        val notifications=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            status=if(granted) "Notifications allowed." else "Notification permission not granted."
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Your places",style=MaterialTheme.typography.headlineMedium)
            Text("Register familiar locations. When you arrive, LifeSync asks you to confirm your activity; after leaving it invites a short check-in.")
            Text("Precise location and background location are required for automatic arrival alerts. Your saved coordinates stay on this phone.")
            Button(onClick={foreground.launch(Manifest.permission.ACCESS_FINE_LOCATION)}) {Text("1. Allow precise location")}
            Button(onClick={
                if(android.os.Build.VERSION.SDK_INT>=33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else status="Notification permission is not needed on this Android version."
            }) {Text("2. Allow notifications")}
            OutlinedButton(onClick={startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))}) {
                Text("3. App settings → Location → Allow all the time")
            }
            Text("Choose label:")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Gym","Home","Faculty").forEach{ label ->
                    FilterChip(selected=selected==label,onClick={selected=label},label={Text(label)})
                }
            }
            OutlinedTextField(customName,onValueChange={customName=it},label={Text("Optional name (e.g. My gym)")},modifier=Modifier.fillMaxWidth())
            Text("Detection radius: ${radius.toInt()} m")
            Slider(value=radius,onValueChange={radius=it},valueRange=100f..500f,steps=7)
            Button(enabled=!busy,onClick={
                if(!registrar.hasPermissions()) {status="First grant precise and background location permissions."}
                else {
                    busy=true
                    try {
                        @Suppress("MissingPermission")
                        val task=LocationServices.getFusedLocationProviderClient(this@PlacesActivity)
                            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,CancellationTokenSource().token)
                        task.addOnSuccessListener { location ->
                            busy=false
                            if(location==null) status="GPS location unavailable. Turn on Location and try outdoors."
                            else {
                                val place=SavedPlace(UUID.randomUUID().toString(),customName.trim().ifBlank{selected},location.latitude,location.longitude,radius)
                                store.save(place);places=store.allPlaces()
                                registrar.refresh { status=it }
                            }
                        }.addOnFailureListener {busy=false;status="Location error: ${it.message}"}
                    }catch(e:SecurityException){busy=false;status="Location permission missing."}
                }
            }) {Text(if(busy) "Locating..." else "Save current location as place")}
            Text(status,style=MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Text("Saved places",style=MaterialTheme.typography.titleLarge)
            if(places.isEmpty()) Text("No places saved yet")
            places.forEach { p ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text(p.label,style=MaterialTheme.typography.titleMedium)
                    Text("Radius ${p.radius.toInt()} m · monitoring",style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={store.remove(p.id);places=store.allPlaces();registrar.refresh {status=it}}){Text("Remove")}
                } }
            }
            OutlinedButton(onClick={registrar.refresh{status=it}}){Text("Refresh monitored places")}
        }
    }
}

package com.lifesync.ai.ui.weather

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lifesync.ai.ui.theme.LifeSyncAITheme

class WeatherSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
        setContent { LifeSyncAITheme {
            var granted by remember { mutableStateOf(WeatherRepository.hasLocationPermission(this)) }
            val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                granted = WeatherRepository.hasLocationPermission(this)
            }
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF2EDFF), Color(0xFFFFF1F7), Color(0xFFF0FCF4)))).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Spacer(Modifier.height(26.dp))
                Text("Weather & location", style = MaterialTheme.typography.headlineMedium)
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.75f))) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("☀️  Automatic city detection", style = MaterialTheme.typography.titleMedium)
                        Text("LifeSync detects the city from your phone's location and shows its weather on Home. There is no city selection to maintain.")
                        Text(if (granted) "Location permission granted" else "Location permission required", style = MaterialTheme.typography.bodyMedium)
                        if (!granted) Button(onClick = { launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }) { Text("Allow location") }
                    }
                }
                Text("Approximate location is enough for weather. Background location is requested separately for arrival reminders at your saved places.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { finish() }) { Text("Back") }
            }
        } }
    }
}

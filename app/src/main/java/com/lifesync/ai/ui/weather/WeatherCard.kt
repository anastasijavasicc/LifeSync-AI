package com.lifesync.ai.ui.weather

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LifeSyncWeatherCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var granted by remember { mutableStateOf(WeatherRepository.hasLocationPermission(context)) }
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var city by remember { mutableStateOf<WeatherCity?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = WeatherRepository.hasLocationPermission(context)
        if (granted) refresh++
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                val now = WeatherRepository.hasLocationPermission(context)
                if (granted != now) { granted = now; refresh++ }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(granted, refresh) {
        if (!granted) return@LaunchedEffect
        loading = true; error = null
        try {
            val detected = WeatherRepository.detectCity(context.applicationContext)
            if (detected == null) error = "Location is not available. Turn on GPS and try again."
            else { city = detected; weather = WeatherRepository.fetch(context.applicationContext, detected) }
        } catch (_: Exception) { error = "Weather unavailable. Check your connection." }
        finally { loading = false }
    }
    Card(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
        Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFFF0E9FF), Color(0xFFFFEAF1), Color(0xFFE8F8EF)))).padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("WEATHER · YOUR LOCATION", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF706489))
            if (!granted) {
                Text("Weather that follows you", style = MaterialTheme.typography.titleMedium)
                Text("Allow location to automatically detect your city and show local weather.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }) { Text("Enable location") }
            } else {
                Text(city?.display ?: "Finding your city…", style = MaterialTheme.typography.titleMedium)
                AnimatedContent(weather, label = "weather-forecast") { w ->
                    if (w != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${WeatherRepository.symbol(w.code)}  ${String.format(Locale.US, "%.0f", w.temp)}°C", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF302A40))
                            Text("${WeatherRepository.condition(w.code)} · Humidity ${w.humidity}%", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else Text(if (loading) "Checking local weather…" else error ?: "No weather data")
                }
                TextButton(onClick = { weather = null; refresh++ }, enabled = !loading) { Text("Refresh weather") }
            }
        }
    }
}

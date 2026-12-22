package com.lifesync.ai.ui.dashboard

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lifesync.ai.ui.weather.WeatherCity
import com.lifesync.ai.ui.weather.WeatherRepository
import com.lifesync.ai.ui.weather.WeatherSnapshot
import java.util.Locale
import kotlin.math.roundToInt

private val WeatherInk = Color(0xFF312A3E)
private val WeatherMuted = Color(0xFF857D91)
private val WeatherPurple = Color(0xFF9C87D7)

/** No surrounding weather card: an icon and temperature in the home header. */
@Composable
fun WeatherInlineChip(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(WeatherRepository.hasLocationPermission(context)) }
    var city by remember { mutableStateOf<WeatherCity?>(null) }
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = WeatherRepository.hasLocationPermission(context)
        if (granted) refresh++
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val value = WeatherRepository.hasLocationPermission(context)
                if (granted != value) {
                    granted = value
                    if (value) refresh++
                }
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(granted, refresh) {
        if (!granted) return@LaunchedEffect
        loading = true
        error = null
        try {
            val location = WeatherRepository.detectCity(context.applicationContext)
            if (location == null) {
                error = "Location temporarily unavailable"
            } else {
                city = location
                weather = WeatherRepository.fetch(context.applicationContext, location)
            }
        } catch (_: Exception) {
            error = "Weather could not be updated"
        } finally {
            loading = false
        }
    }
    val scale by animateFloatAsState(if (detailsOpen) 0.96f else 1f, label = "weather-press")
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                if (!granted) permissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                ) else detailsOpen = true
            }
            .scale(scale)
            .semantics {
                contentDescription = if (!granted) "Enable local weather" else "Weather details"
            }
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        WeatherConditionIcon(
            code = weather?.code ?: 1,
            isDay = weather?.isDay ?: true,
            modifier = Modifier.size(28.dp)
        )
        AnimatedContent(
            targetState = when {
                !granted -> "Enable"
                weather != null -> "${weather!!.temp.roundToInt()}°"
                loading -> "…"
                error != null -> "—"
                else -> "…"
            },
            label = "weather-temperature"
        ) { label ->
            Text(label, color = WeatherInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (detailsOpen) {
        WeatherDetailsDialog(
            city = city,
            weather = weather,
            error = error,
            loading = loading,
            onDismiss = { detailsOpen = false },
            onRefresh = { refresh++ }
        )
    }
}

@Composable
private fun WeatherDetailsDialog(
    city: WeatherCity?,
    weather: WeatherSnapshot?,
    error: String?,
    loading: Boolean,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF2ECFF), Color(0xFFFFF4F8), Color(0xFFF8FAFA))
                    )
                )
                .padding(23.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("WEATHER RIGHT NOW", fontSize = 10.sp, color = WeatherPurple, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, null, Modifier.size(15.dp), tint = WeatherMuted)
                        Spacer(Modifier.width(3.dp))
                        Text(city?.display ?: "Your location", fontSize = 14.sp, color = WeatherInk,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Close", tint = WeatherInk) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(82.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .57f)), contentAlignment = Alignment.Center
                ) {
                    WeatherConditionIcon(weather?.code ?: 1, weather?.isDay ?: true, Modifier.size(66.dp))
                }
                Column {
                    Text(if (weather == null) "—" else "${weather.temp.roundToInt()}°C",
                        color = WeatherInk, fontSize = 42.sp, fontWeight = FontWeight.SemiBold)
                    Text(weather?.let { WeatherRepository.condition(it.code) } ?: "Weather unavailable",
                        color = WeatherMuted, fontSize = 13.sp)
                }
            }
            HorizontalDivider(color = Color(0x1C5D4B78))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherDetailItem("Feels like", weather?.feelsLike?.let { "${it.roundToInt()}°" } ?: "—",
                    Icons.Outlined.DeviceThermostat, Modifier.weight(1f))
                WeatherDetailItem("Humidity", weather?.let { "${it.humidity}%" } ?: "—",
                    Icons.Outlined.Opacity, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherDetailItem("Wind", weather?.windKmh?.let { "${it.roundToInt()} km/h" } ?: "—",
                    Icons.Outlined.Air, Modifier.weight(1f))
                val tempRange = if (weather?.minTemp != null && weather.maxTemp != null)
                    "${weather.minTemp.roundToInt()}°–${weather.maxTemp.roundToInt()}°" else "—"
                WeatherDetailItem("Today", tempRange, Icons.Outlined.DeviceThermostat, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when { loading -> "Updating…"; error != null -> error; else -> "Updated: ${weather?.observedAt?.replace('T', ' ') ?: "—"}" },
                    modifier = Modifier.weight(1f), color = WeatherMuted, fontSize = 10.sp
                )
                IconButton(onClick = onRefresh, enabled = !loading) {
                    Icon(Icons.Outlined.Refresh, "Refresh weather", tint = WeatherPurple)
                }
            }
        }
    }
}

@Composable
private fun WeatherDetailItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(modifier.clip(RoundedCornerShape(17.dp))
        .background(Color.White.copy(alpha = .60f))
        .padding(horizontal = 11.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, Modifier.size(18.dp), tint = WeatherPurple)
        Text(label, fontSize = 10.sp, color = WeatherMuted)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = WeatherInk, maxLines = 1)
    }
}

/** Crisp vector-like weather artwork rendered without fonts, emojis or external assets. */
@Composable
fun WeatherConditionIcon(code: Int, isDay: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 64f
        val sy = size.height / 64f
        val cloud = Color(0xFFBAC1D7)
        val cloudLight = Color(0xFFF0F2FB)
        val sun = Color(0xFFFFD58D)
        val rain = Color(0xFF80ACDC)
        val snow = Color(0xFF8DBBDD)
        val night = Color(0xFFA18FD5)
        val storm = code in listOf(95,96,99)
        val snowy = code in listOf(71,73,75,77,85,86)
        val rainy = code in listOf(51,53,55,56,57,61,63,65,66,67,80,81,82)
        val cloudy = code !in listOf(0)
        val drawCloud = cloudy || rainy || snowy || storm
        // Soft sun or crescent behind the cloud.
        if (isDay) {
            drawCircle(Brush.radialGradient(listOf(sun, Color(0xFFFFE7B6))), 13*sx, Offset(29*sx, 22*sy))
            if (code == 0) {
                for (i in 0..7) {
                    val a = Math.PI * i / 4
                    val x1 = 29*sx + kotlin.math.cos(a).toFloat()*17*sx
                    val y1 = 22*sy + kotlin.math.sin(a).toFloat()*17*sy
                    val x2 = 29*sx + kotlin.math.cos(a).toFloat()*21*sx
                    val y2 = 22*sy + kotlin.math.sin(a).toFloat()*21*sy
                    drawLine(sun, Offset(x1,y1), Offset(x2,y2), 2.2f*sx, cap = StrokeCap.Round)
                }
            }
        } else {
            drawCircle(night, 15*sx, Offset(28*sx,22*sy))
            drawCircle(Color(0xFFF4F0FB), 13*sx, Offset(34*sx,17*sy))
        }
        if (drawCloud) {
            val path = Path().apply {
                moveTo(12*sx, 44*sy)
                cubicTo(5*sx, 39*sy, 9*sx, 29*sy, 19*sx, 28*sy)
                cubicTo(19*sx, 16*sy, 39*sx, 15*sy, 43*sx, 28*sy)
                cubicTo(54*sx, 26*sy, 59*sx, 40*sy, 50*sx, 45*sy)
                cubicTo(42*sx, 50*sy, 21*sx, 49*sy, 12*sx, 44*sy)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(cloudLight, cloud)))
        }
        if (rainy) {
            for (x in listOf(21f, 33f, 45f)) drawLine(rain,
                Offset(x*sx,49*sy), Offset((x-2)*sx,58*sy), 2.5f*sx, cap=StrokeCap.Round)
        }
        if (snowy) {
            for (x in listOf(22f, 34f, 46f)) {
                val p = Offset(x*sx,55*sy)
                drawLine(snow, Offset(p.x-3*sx,p.y), Offset(p.x+3*sx,p.y), 1.7f*sx)
                drawLine(snow, Offset(p.x,p.y-3*sy), Offset(p.x,p.y+3*sy), 1.7f*sx)
            }
        }
        if (storm) {
            val bolt = Path().apply {
                moveTo(36*sx,43*sy); lineTo(25*sx,55*sy); lineTo(34*sx,55*sy)
                lineTo(28*sx,63*sy); lineTo(45*sx,49*sy); lineTo(35*sx,49*sy); close()
            }
            drawPath(bolt, Color(0xFFE8B068))
        }
    }
}

package com.lifesync.ai.ui.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.lifesync.ai.context.ContextStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class WeatherCity(val name: String, val latitude: Double, val longitude: Double, val country: String = "") {
    val display: String get() = if (country.isBlank()) name else "$name, $country"
}

data class WeatherSnapshot(
    val temp: Double,
    val humidity: Int,
    val code: Int,
    val observedAt: String,
    val isDay: Boolean = true,
    val feelsLike: Double? = null,
    val windKmh: Double? = null,
    val minTemp: Double? = null,
    val maxTemp: Double? = null
)

object WeatherRepository {
    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private suspend fun <T> Task<T>.awaitNullable(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { if (cont.isActive) cont.resume(it) }
        addOnFailureListener { if (cont.isActive) cont.resume(null) }
        addOnCanceledListener { if (cont.isActive) cont.resume(null) }
    }

    @Suppress("MissingPermission")
    suspend fun detectCity(context: Context): WeatherCity? {
        if (!hasLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val location: Location = withTimeoutOrNull(16000L) {
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token).awaitNullable()
                ?: client.lastLocation.awaitNullable()
        } ?: return null
        val name = withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                val result = Geocoder(context, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)
                val address = result?.firstOrNull()
                val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea
                val country = address?.countryName.orEmpty()
                if (city.isNullOrBlank()) "Current location" to "" else city to country
            } catch (_: Exception) { "Current location" to "" }
        }
        return WeatherCity(name.first, location.latitude, location.longitude, name.second)
    }

    suspend fun fetch(context: Context, city: WeatherCity): WeatherSnapshot = withContext(Dispatchers.IO) {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        try {
            if (conn.responseCode !in 200..299) error("Weather HTTP ${conn.responseCode}")
            val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val current = root.getJSONObject("current")
            val daily = root.optJSONObject("daily")
            val snapshot = WeatherSnapshot(
                temp = current.getDouble("temperature_2m"),
                humidity = current.getInt("relative_humidity_2m"),
                code = current.getInt("weather_code"),
                observedAt = current.getString("time"),
                isDay = current.optInt("is_day", 1) == 1,
                feelsLike = current.optDouble("apparent_temperature").takeIf { !it.isNaN() },
                windKmh = current.optDouble("wind_speed_10m").takeIf { !it.isNaN() },
                minTemp = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.takeIf { !it.isNaN() },
                maxTemp = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.takeIf { !it.isNaN() }
            )
            ContextStore(context).use {
                it.weather(snapshot.observedAt, city.display, snapshot.temp, snapshot.humidity, snapshot.code)
            }
            snapshot
        } finally { conn.disconnect() }
    }

    fun condition(code: Int) = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable weather"
    }
    fun symbol(code: Int) = when (code) {
        0 -> "☀️"; 1, 2 -> "⛅"; 3 -> "☁️"; 45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"; 95, 96, 99 -> "⛈️"; else -> "🌤️"
    }
}

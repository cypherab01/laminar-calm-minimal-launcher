package com.cypherab01.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class Weather(
    val temperatureC: Double,
    val code: Int,
    val fetchedAt: Long,
    /** Today's high / low; null in caches written before v0.3. */
    val highC: Double? = null,
    val lowC: Double? = null,
)

sealed interface WeatherState {
    data object NoPermission : WeatherState
    data object Unavailable : WeatherState
    data class Ready(val weather: Weather) : WeatherState
}

/** Current temperature from Open-Meteo (no API key) at the device's coarse location. */
class WeatherRepository(private val context: Context, private val prefs: Prefs) {
    private val locationManager = context.getSystemService(LocationManager::class.java)

    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    fun cached(): WeatherState =
        if (!hasPermission()) WeatherState.NoPermission
        else prefs.cachedWeather()?.let(WeatherState::Ready) ?: WeatherState.Unavailable

    suspend fun refresh(force: Boolean = false): WeatherState {
        if (!hasPermission()) return WeatherState.NoPermission
        val cached = prefs.cachedWeather()
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < MAX_AGE_MS) {
            return WeatherState.Ready(cached)
        }
        val location = location() ?: return cached?.let(WeatherState::Ready) ?: WeatherState.Unavailable
        val fresh = withContext(Dispatchers.IO) { runCatching { fetch(location) }.getOrNull() }
        if (fresh != null) prefs.cacheWeather(fresh)
        return (fresh ?: cached)?.let(WeatherState::Ready) ?: WeatherState.Unavailable
    }

    @SuppressLint("MissingPermission")
    private suspend fun location(): Location? {
        val providers = runCatching { locationManager.getProviders(true) }.getOrDefault(emptyList())
        val last = providers.mapNotNull { runCatching { locationManager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) return last
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = listOf(LocationManager.NETWORK_PROVIDER, "fused" /* FUSED_PROVIDER, API 31 */, LocationManager.GPS_PROVIDER)
            .firstOrNull { it in providers } ?: return null
        return withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    locationManager.getCurrentLocation(provider, null, context.mainExecutor) { cont.resume(it) }
                }.onFailure { cont.resume(null) }
            }
        }
    }

    private fun fetch(location: Location): Weather {
        // Two decimals (~1 km) is plenty for weather and avoids sending a precise position.
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto",
            location.latitude, location.longitude,
        )
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val daily = json.optJSONObject("daily")
            fun first(name: String): Double? = daily?.optJSONArray(name)?.optDouble(0)?.takeUnless { it.isNaN() }
            return Weather(
                temperatureC = current.getDouble("temperature_2m"),
                code = current.getInt("weather_code"),
                fetchedAt = System.currentTimeMillis(),
                highC = first("temperature_2m_max"),
                lowC = first("temperature_2m_min"),
            )
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val MAX_AGE_MS = 30 * 60 * 1000L
    }
}

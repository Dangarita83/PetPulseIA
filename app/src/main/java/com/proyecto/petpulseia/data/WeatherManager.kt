package com.proyecto.petpulseia.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class WeatherInfo(
    val city: String = "Tu ubicación",
    val temperature: Float = 18f,
    val isSunny: Boolean = true,
    val description: String = "Soleado",
    val asphaltTemp: Float = 32f,
    val riskLevel: String = "BAJO", // BAJO, MEDIO, ALTO
    val recommendation: String = "Condiciones perfectas para pasear.",
    val humidity: Int = 62,
    val windSpeed: Float = 10f,
)

class WeatherManager private constructor(private val context: Context) {
    companion object {
        @Volatile
        private var INSTANCE: WeatherManager? = null

        fun getInstance(context: Context): WeatherManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WeatherManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val _weatherState = MutableStateFlow<WeatherInfo?>(null)
    val weatherState = _weatherState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    suspend fun refreshWeather() {
        _isLoading.value = true
        withContext(Dispatchers.IO) {
            try {
                var lat: Float? = null
                var lon: Float? = null
                var city: String? = null

                // 1. GPS del dispositivo (ubicación real del usuario)
                LocationHelper.getCurrentLocation(context)?.let { geo ->
                    lat = geo.latitude
                    lon = geo.longitude
                    city = geo.city
                }

                // 2. Si no hay GPS, intentar geolocalización por IP (sin asumir Bogotá)
                if (lat == null || lon == null) {
                    fetchIpGeolocation()?.let { ip ->
                        lat = ip.latitude
                        lon = ip.longitude
                        if (city.isNullOrBlank()) {
                            city = ip.city
                        }
                    }
                }

                if (lat == null || lon == null) {
                    throw IllegalStateException("No se pudo obtener la ubicación")
                }

                val resolvedCity = city?.takeIf { it.isNotBlank() } ?: "Cerca de ti"
                val weather = fetchOpenMeteoWeather(lat!!, lon!!, resolvedCity)
                _weatherState.value = weather
            } catch (e: Exception) {
                e.printStackTrace()
                _weatherState.value = WeatherInfo(
                    city = if (LocationHelper.hasLocationPermission(context)) {
                        "Ubicación no disponible"
                    } else {
                        "Activa ubicación en ajustes"
                    },
                    temperature = 22f,
                    isSunny = true,
                    description = "Sin datos de clima",
                    asphaltTemp = 30f,
                    riskLevel = "BAJO",
                    recommendation = "Activa el permiso de ubicación y pulsa Actualizar para ver el clima de tu zona.",
                    humidity = 60,
                    windSpeed = 8f,
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    private data class IpGeoResult(val latitude: Float, val longitude: Float, val city: String?)

    private fun fetchIpGeolocation(): IpGeoResult? {
        val endpoints = listOf(
            "https://ipapi.co/json/" to IpParser.IPAPI,
            "https://ipwho.is/" to IpParser.IPWHO,
        )
        for ((endpoint, parser) in endpoints) {
            try {
                val json = httpGetJson(endpoint) ?: continue
                parser.parse(json)?.let { return it }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }

    private enum class IpParser {
        IPAPI {
            override fun parse(json: JSONObject): IpGeoResult? {
                if (json.optBoolean("error", false)) return null
                val lat = json.optDouble("latitude", Double.NaN)
                val lon = json.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return null
                return IpGeoResult(
                    latitude = lat.toFloat(),
                    longitude = lon.toFloat(),
                    city = json.optString("city").takeIf { it.isNotBlank() },
                )
            }
        },
        IPWHO {
            override fun parse(json: JSONObject): IpGeoResult? {
                if (!json.optBoolean("success", true)) return null
                val lat = json.optDouble("latitude", Double.NaN)
                val lon = json.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return null
                return IpGeoResult(
                    latitude = lat.toFloat(),
                    longitude = lon.toFloat(),
                    city = json.optString("city").takeIf { it.isNotBlank() },
                )
            }
        };

        abstract fun parse(json: JSONObject): IpGeoResult?
    }

    private fun fetchOpenMeteoWeather(lat: Float, lon: Float, city: String): WeatherInfo {
        val weatherUrl = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&current_weather=true&hourly=relativehumidity_2m",
        )
        val conn = weatherUrl.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 5000
        conn.readTimeout = 5000

        if (conn.responseCode != 200) {
            throw Exception("Failed to fetch weather: ${conn.responseCode}")
        }

        val reader = BufferedReader(InputStreamReader(conn.inputStream))
        val response = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            response.append(line)
        }
        reader.close()

        val json = JSONObject(response.toString())
        val currentWeather = json.getJSONObject("current_weather")
        val temp = currentWeather.optDouble("temperature", 18.0).toFloat()
        val weatherCode = currentWeather.optInt("weathercode", 0)
        val wind = currentWeather.optDouble("windspeed", 10.0).toFloat()
        // Misma celda meteorológica que `temperature`; 1 = día, 0 = noche (Open-Meteo)
        val isDay = currentWeather.optInt("is_day", 1) == 1

        var humidity = 62
        try {
            if (json.has("hourly")) {
                val hourly = json.getJSONObject("hourly")
                val humArray = hourly.optJSONArray("relativehumidity_2m")
                    ?: hourly.optJSONArray("relative_humidity_2m")
                if (humArray != null && humArray.length() > 0) {
                    humidity = humArray.optInt(0, 62)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val clearOrPartlyClear = weatherCode in 0..3
        val isSunny = clearOrPartlyClear
        val desc = when (weatherCode) {
            0 -> "Cielo despejado"
            1, 2, 3 -> "Parcialmente nublado"
            45, 48 -> "Niebla"
            51, 53, 55 -> "Llovizna"
            61, 63, 65 -> "Lluvia"
            71, 73, 75 -> "Nevada"
            80, 81, 82 -> "Lluvia intensa"
            95, 96, 99 -> "Tormenta"
            else -> "Soleado"
        }

        // Asfalto: estimación a partir de la MISMA temperatura ambiente del punto (lat/lon) y el código de tiempo.
        // De noche o con lluvia/niebla el pavimento se acerca al aire; con sol de día un incremento moderado y acotado.
        val rainOrDrizzleOrStorm = weatherCode in 51..57 || weatherCode in 61..67 || weatherCode in 80..82 || weatherCode in 95..99
        val fog = weatherCode in 45..48
        val solarBonus = when {
            !isDay -> 1f
            fog -> 1.5f
            rainOrDrizzleOrStorm -> 0.5f
            clearOrPartlyClear && temp >= 32f -> 6f + (temp - 32f) * 0.25f
            clearOrPartlyClear && temp >= 26f -> 4.5f + (temp - 26f) * 0.3f
            clearOrPartlyClear && temp >= 18f -> 3f + (temp - 18f) * 0.22f
            clearOrPartlyClear -> 2f + (temp - 8f).coerceAtLeast(0f) * 0.12f
            else -> 1.5f
        }
        val asphaltRaw = temp + solarBonus
        // Tope suave: que no se separe demasiado del valor de ciudad que ya mostramos (misma fuente).
        val asphalt = asphaltRaw.coerceIn(temp + 0.5f, temp + 12f)

        val risk = when {
            asphalt >= 45f -> "ALTO"
            asphalt >= 35f -> "MEDIO"
            else -> "BAJO"
        }

        val rec = when (risk) {
            "ALTO" -> "¡Asfalto muy caliente (estimado desde el clima local, ~${temp.toInt()}°C ambiente)! Riesgo de quemaduras en almohadillas. Pospón el paseo al atardecer o camina sobre césped."
            "MEDIO" -> "Asfalto templado respecto al ambiente (~${temp.toInt()}°C). Pasea con precaución, sombra o césped, y lleva agua."
            else -> "Buen clima local (~${temp.toInt()}°C ambiente). Asfalto estimado en rango cómodo para almohadillas. ¡Disfruten el paseo!"
        }

        return WeatherInfo(
            city = city,
            temperature = temp,
            isSunny = isSunny,
            description = desc,
            asphaltTemp = asphalt,
            riskLevel = risk,
            recommendation = rec,
            humidity = humidity,
            windSpeed = wind,
        )
    }

    private fun httpGetJson(url: String): JSONObject? {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.setRequestProperty("User-Agent", "PetpulseIA/1.0")

        if (conn.responseCode != 200) return null

        val reader = BufferedReader(InputStreamReader(conn.inputStream))
        val response = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            response.append(line)
        }
        reader.close()
        return JSONObject(response.toString())
    }
}

package com.toobeloong.trove.data.weather

import com.toobeloong.trove.data.Outfit
import com.toobeloong.trove.data.WardrobeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class WeatherSnapshot(
    val city: String,
    val temperature: Double,
    val apparentTemperature: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitationProbability: Int,
    val temperatureMax: Double,
    val temperatureMin: Double,
    val windSpeed: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

data class WeatherUiState(
    val city: String = "北京",
    val loading: Boolean = false,
    val weather: WeatherSnapshot? = null,
    val error: String? = null
)

data class WeatherAdvice(
    val headline: String,
    val detail: String,
    val recommendedOutfitName: String? = null
)

class WeatherException(message: String) : Exception(message)

data class IpLocation(
    val city: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

private const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
private const val IP_LOCATION_URL = "http://ip-api.com/json/"
private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
private const val CONNECT_TIMEOUT = 8000
private const val READ_TIMEOUT = 8000

suspend fun fetchWeather(city: String): WeatherSnapshot = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(city, "UTF-8")
    val geoUrl = "$GEOCODING_URL?name=$encoded&count=1&language=zh&format=json"
    val geoJson = httpGetJson(geoUrl)
    val results = geoJson.optJSONArray("results")
    if (results == null || results.length() == 0) {
        throw WeatherException("没有找到这个城市，换个名称试试")
    }
    val first = results.getJSONObject(0)
    fetchForecast(
        latitude = first.getDouble("latitude"),
        longitude = first.getDouble("longitude"),
        resolvedName = first.optString("name", city)
    )
}

suspend fun fetchIpLocation(): IpLocation = withContext(Dispatchers.IO) {
    val json = httpGetJson("$IP_LOCATION_URL?lang=zh-CN&fields=status,city,regionName,lat,lon")
    if (json.optString("status") != "success") {
        throw WeatherException("定位失败，请检查网络")
    }
    val city = json.optString("city").ifBlank { json.optString("regionName") }
    if (city.isBlank()) {
        throw WeatherException("定位失败，请检查网络")
    }
    IpLocation(
        city = city,
        region = json.optString("regionName"),
        latitude = json.optDouble("lat", Double.NaN),
        longitude = json.optDouble("lon", Double.NaN)
    )
}

suspend fun fetchWeatherAt(location: IpLocation): WeatherSnapshot =
    if (location.latitude.isNaN() || location.longitude.isNaN()) {
        fetchWeather(location.city)
    } else {
        fetchForecast(location.latitude, location.longitude, location.city)
    }

private suspend fun fetchForecast(
    latitude: Double,
    longitude: Double,
    resolvedName: String
): WeatherSnapshot = withContext(Dispatchers.IO) {
    val forecastUrl = "$FORECAST_URL?latitude=$latitude&longitude=$longitude" +
        "&current=temperature_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
        "&timezone=auto&forecast_days=1"
    val forecastJson = httpGetJson(forecastUrl)
    val current = forecastJson.getJSONObject("current")
    val daily = forecastJson.getJSONObject("daily")
    val tempMaxArr = daily.getJSONArray("temperature_2m_max")
    val tempMinArr = daily.getJSONArray("temperature_2m_min")
    val precipArr = daily.getJSONArray("precipitation_probability_max")

    WeatherSnapshot(
        city = resolvedName,
        temperature = current.getDouble("temperature_2m"),
        apparentTemperature = current.getDouble("apparent_temperature"),
        weatherCode = current.getInt("weather_code"),
        isDay = current.getInt("is_day") == 1,
        precipitationProbability = precipArr.getInt(0),
        temperatureMax = tempMaxArr.getDouble(0),
        temperatureMin = tempMinArr.getDouble(0),
        windSpeed = current.getDouble("wind_speed_10m")
    )
}

private fun httpGetJson(urlStr: String): JSONObject {
    var conn: HttpURLConnection? = null
    try {
        val conn0 = URL(urlStr).openConnection() as HttpURLConnection
        conn = conn0
        conn.connectTimeout = CONNECT_TIMEOUT
        conn.readTimeout = READ_TIMEOUT
        conn.requestMethod = "GET"
        val code = conn.responseCode
        if (code !in 200..299) {
            throw WeatherException("天气加载失败，请稍后重试")
        }
        val sb = StringBuilder()
        BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).use { reader ->
            var line: String? = reader.readLine()
            while (line != null) {
                sb.append(line)
                line = reader.readLine()
            }
        }
        return JSONObject(sb.toString())
    } catch (e: WeatherException) {
        throw e
    } catch (e: Exception) {
        throw WeatherException("天气加载失败，请稍后重试")
    } finally {
        conn?.disconnect()
    }
}

fun weatherAdvice(
    weather: WeatherSnapshot,
    outfits: List<Outfit>,
    items: List<WardrobeItem>
): WeatherAdvice {
    val temp = weather.temperature
    val requiredCategories: Set<String>
    val headline: String
    when {
        temp <= 5 -> {
            requiredCategories = setOf("外套", "上装", "下装")
            headline = "今天很冷，穿厚外套"
        }
        temp <= 12 -> {
            requiredCategories = setOf("外套", "上装", "下装")
            headline = "微凉，记得加外套"
        }
        temp <= 20 -> {
            requiredCategories = setOf("上装", "下装")
            headline = "舒适，薄外套刚好"
        }
        temp <= 27 -> {
            requiredCategories = setOf("上装", "下装")
            headline = "温暖，轻薄上装"
        }
        else -> {
            requiredCategories = setOf("上装", "下装")
            headline = "炎热，穿透气一点"
        }
    }

    val detailBuilder = StringBuilder()
        .append("体感 ").append(weather.apparentTemperature.toInt()).append("°")
        .append(" · 最高 ").append(weather.temperatureMax.toInt()).append("°")
        .append(" / 最低 ").append(weather.temperatureMin.toInt()).append("°")
        .append(" · 降水 ").append(weather.precipitationProbability).append("%")

    val needUmbrella = weather.precipitationProbability >= 50 ||
        weather.weatherCode in 51..67 ||
        weather.weatherCode in 71..77 ||
        weather.weatherCode in 80..86 ||
        weather.weatherCode in 95..99
    if (needUmbrella) {
        detailBuilder.append("，记得带伞")
    }
    val detail = detailBuilder.toString()

    val itemById = items.associateBy { it.id }
    val recommendedOutfitName = matchOutfit(outfits, itemById, requiredCategories, temp)

    return WeatherAdvice(
        headline = headline,
        detail = detail,
        recommendedOutfitName = recommendedOutfitName
    )
}

private fun matchOutfit(
    outfits: List<Outfit>,
    itemById: Map<String, WardrobeItem>,
    requiredCategories: Set<String>,
    temp: Double
): String? {
    if (outfits.isEmpty() || itemById.isEmpty()) return null

    var bestName: String? = null
    var bestScore = Int.MIN_VALUE
    var bestCoversAll = false

    for (outfit in outfits) {
        val outfitItems = outfit.itemIdList.mapNotNull { itemById[it] }
        if (outfitItems.isEmpty()) continue
        val presentCategories = outfitItems.map { it.category }.toSet()

        var score = 0
        var coversAll = true
        for (cat in requiredCategories) {
            if (cat in presentCategories) {
                score += 10
            } else {
                coversAll = false
                score -= 10
            }
        }
        if (temp <= 20 && "外套" in presentCategories) {
            score += 3
        }
        if (temp >= 21 && "裙装" in presentCategories) {
            score += 3
        }

        if (coversAll && (!bestCoversAll || score > bestScore)) {
            bestName = outfit.name
            bestScore = score
            bestCoversAll = true
        } else if (!bestCoversAll && score > bestScore) {
            bestName = outfit.name
            bestScore = score
            bestCoversAll = coversAll
        }
    }

    return if (bestCoversAll) bestName else null
}

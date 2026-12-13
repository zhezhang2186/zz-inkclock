package com.example.einkclock

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/**
 * MET Norway Locationforecast 2.0 compact 接口的原生解析。
 * 与原 WebView 版使用完全相同的数据源与算法（体感温度公式一致）。
 */
object WeatherRepository {
    private const val BASE = "https://api.met.no/weatherapi/locationforecast/2.0/compact"
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun urlFor(p: Place) =
        "$BASE?lat=${String.format(Locale.US, "%.4f", p.lat)}&lon=${String.format(Locale.US, "%.4f", p.lon)}"

    fun fetchCurrent(place: Place): CurrentWeather? {
        val text = Net.get(urlFor(place)) ?: return null
        return try {
            val root = JSONObject(text)
            val series = root.getJSONObject("properties").getJSONArray("timeseries")
            val now = System.currentTimeMillis()
            var best = series.getJSONObject(0)
            var bestDiff = Long.MAX_VALUE
            for (i in 0 until series.length()) {
                val e = series.getJSONObject(i)
                val diff = kotlin.math.abs(isoFmt.parse(e.getString("time")).time - now)
                if (diff < bestDiff) { bestDiff = diff; best = e }
            }
            val data = best.getJSONObject("data")
            val d = data.getJSONObject("instant").getJSONObject("details")
            val symbol = data.optJSONObject("next_1_hours")
                ?.optJSONObject("summary")?.optString("symbol_code")
                ?: data.optJSONObject("next_6_hours")
                    ?.optJSONObject("summary")?.optString("symbol_code")
                ?: "clearsky_day"
            val temp = d.getDouble("air_temperature")
            val wind = d.getDouble("wind_speed") * 3.6
            val feels = if (temp <= 10 && wind >= 4.8)
                13.12 + 0.6215 * temp - 11.37 * Math.pow(wind, 0.16) + 0.3965 * temp * Math.pow(wind, 0.16)
            else temp
            CurrentWeather(temp, symbol, feels, d.getDouble("relative_humidity"), wind)
        } catch (_: Exception) { null }
    }

    fun fetchWeekly(place: Place): List<DayWeather> {
        val text = Net.get(urlFor(place)) ?: return emptyList()
        return try {
            val root = JSONObject(text)
            val series = root.getJSONObject("properties").getJSONArray("timeseries")
            val groups = LinkedHashMap<String, MutableList<JSONObject>>()
            for (i in 0 until series.length()) {
                val e = series.getJSONObject(i)
                val key = dateFmt.format(isoFmt.parse(e.getString("time")))
                groups.getOrPut(key) { mutableListOf() }.add(e)
            }
            val todayKey = dateFmt.format(Date())
            groups.keys.sorted().take(7).mapIndexed { _, key ->
                val entries = groups[key]!!
                val temps = entries.map { it.getJSONObject("data").getJSONObject("instant")
                    .getJSONObject("details").getDouble("air_temperature") }
                val mid = entries[entries.size / 2]
                val data = mid.getJSONObject("data")
                val symbol = data.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code")
                    ?: data.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code")
                    ?: data.optJSONObject("next_12_hours")?.optJSONObject("summary")?.optString("symbol_code")
                    ?: "clearsky_day"
                val cal = Calendar.getInstance().apply { time = dateFmt.parse(key) }
                DayWeather(
                    isToday = key == todayKey,
                    dayOfWeek = cal.get(Calendar.DAY_OF_WEEK),
                    symbolCode = symbol,
                    maxTemp = temps.maxOrNull() ?: 0.0,
                    minTemp = temps.minOrNull() ?: 0.0
                )
            }
        } catch (_: Exception) { emptyList() }
    }
}

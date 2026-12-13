package com.example.einkclock

/** 地点：名称 + 经纬度 */
data class Place(val name: String, val lat: Double, val lon: Double)

/** 当前天气 */
data class CurrentWeather(
    val temp: Double,
    val symbolCode: String,
    val feelsLike: Double,
    val humidity: Double,
    val windKmh: Double
)

/** 未来一天的天气 */
data class DayWeather(
    val isToday: Boolean,
    val dayOfWeek: Int,
    val symbolCode: String,
    val maxTemp: Double,
    val minTemp: Double
)

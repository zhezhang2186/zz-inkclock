package com.example.einkclock

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Nominatim 地名搜索与逆地理编码，替代原 WebView 的 fetch()。 */
object GeoRepository {
    private const val BASE = "https://nominatim.openstreetmap.org"

    fun search(query: String, lang: String = "zh-CN"): List<Place> {
        // 1) 优先离线内置城市库（国内网络通常无法访问 Nominatim）
        val local = CityData.search(query)
        if (local.isNotEmpty()) return local

        // 2) 离线未命中再回退网络搜索（缩短超时，避免长时间卡在"搜索中"）
        val url = "$BASE/search?q=${URLEncoder.encode(query, "UTF-8")}" +
                "&format=json&limit=6&accept-language=$lang"
        val text = Net.get(url, timeoutMs = 6000) ?: return emptyList()
        return try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Place(
                    name = o.optString("name").ifBlank { o.optString("display_name").split(",").take(2).joinToString(",") },
                    lat = o.getDouble("lat"),
                    lon = o.getDouble("lon")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    /** GPS 坐标 → 附近的区/市名称 */
    fun reverseName(lat: Double, lon: Double, lang: String = "zh-CN"): String? {
        val url = "$BASE/reverse?lat=$lat&lon=$lon&format=json&accept-language=$lang&zoom=18"
        val text = Net.get(url) ?: return null
        return try {
            val a = JSONObject(text).optJSONObject("address") ?: return null
            listOf("city_district", "borough", "town", "village", "city", "county")
                .map { a.optString(it) }.firstOrNull { it.isNotBlank() }
        } catch (_: Exception) { null }
    }
}

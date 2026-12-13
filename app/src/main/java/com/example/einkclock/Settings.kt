package com.example.einkclock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * 用 SharedPreferences 完整替代原 WebView 版的 localStorage。
 * 所有键名都与原版对应，方便对照迁移。
 */
class Settings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("einkclock_native", Context.MODE_PRIVATE)

    /** 语言代码："" 表示跟随系统；否则 zh/en/ko */
    var language: String
        get() = prefs.getString("eink_lang", "") ?: ""
        set(value) = prefs.edit().putString("eink_lang", value).apply()

    /** true = 模拟时钟，false = 数字时钟 */
    var analogMode: Boolean
        get() = prefs.getBoolean("eink_cmode", false)
        set(value) = prefs.edit().putBoolean("eink_cmode", value).apply()

    /** -1 = 按时间自动（7:00-18:00 为浅色），0 = 深色，1 = 浅色 */
    private var lightPref: Int
        get() = prefs.getInt("eink_light", -1)
        set(value) = prefs.edit().putInt("eink_light", value).apply()

    val lightMode: Boolean
        get() = when (val v = lightPref) {
            1 -> true
            0 -> false
            else -> {
                val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                h in 7..17
            }
        }

    fun setLightMode(light: Boolean) { lightPref = if (light) 1 else 0 }

    var locked: Boolean
        get() = prefs.getBoolean("eink_locked", false)
        set(value) = prefs.edit().putBoolean("eink_locked", value).apply()

    /** 屏幕旋转 0/1/2/3 对应 0°/90°/180°/270° */
    var orientation: Int
        get() = prefs.getInt("eink_orient", 0) % 4
        set(value) = prefs.edit().putInt("eink_orient", ((value % 4) + 4) % 4).apply()

    /** 模拟时钟样式 0..11 */
    var analogState: Int
        get() = prefs.getInt("eink_astate", 0) % 12
        set(value) = prefs.edit().putInt("eink_astate", ((value % 12) + 12) % 12).apply()

    /** 指针样式 0..5 */
    var handMode: Int
        get() = prefs.getInt("eink_hmode", 0) % 6
        set(value) = prefs.edit().putInt("eink_hmode", ((value % 6) + 6) % 6).apply()

    /** 省电模式：只显示时:分，不每秒重绘（墨水屏友好） */
    var powerSave: Boolean
        get() = prefs.getBoolean("eink_powersave", false)
        set(value) = prefs.edit().putBoolean("eink_powersave", value).apply()

    var weeklyLocationIndex: Int
        get() = prefs.getInt("eink_wloc", 0).coerceIn(0, 1)
        set(value) = prefs.edit().putInt("eink_wloc", value.coerceIn(0, 1)).apply()

    fun loadPlaces(): MutableList<Place> {
        val raw = prefs.getString("eink_locs", null) ?: return mutableListOf(
            Place("南京", 32.0603, 118.7969),
            Place("栟茶", 32.52284, 120.89137)
        )
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Place(o.getString("name"), o.getDouble("lat"), o.getDouble("lon"))
            }.toMutableList()
        } catch (_: Exception) {
            mutableListOf(Place("南京", 32.0603, 118.7969), Place("栟茶", 32.52284, 120.89137))
        }
    }

    fun savePlaces(places: List<Place>) {
        val arr = org.json.JSONArray()
        places.forEach { p ->
            val o = org.json.JSONObject()
            o.put("name", p.name); o.put("lat", p.lat); o.put("lon", p.lon)
            arr.put(o)
        }
        prefs.edit().putString("eink_locs", arr.toString()).apply()
    }
}

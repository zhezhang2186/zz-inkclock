package com.example.einkclock

import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import java.util.Calendar
import java.util.Locale

/**
 * 公历 -> 农历日期文本。
 * 使用系统 ICU 的 ChineseCalendar（API 24+ 自带，无需第三方依赖），
 * 避免手写 1900-2100 农历数据表带来的抄写误差。
 */
object LunarCalendar {

    private val monthNames = arrayOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )

    private val dayNames = arrayOf(
        "",
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    /**
     * 例如：农历冬月初四 / 农历闰二月十五
     * ICU 不可用时返回空串，界面上留空而不崩溃。
     */
    fun format(day: Calendar): String = try {
        // 取当天中午，避开时区/日界导致的跨日误差
        val noon = Calendar.getInstance().apply {
            timeInMillis = day.timeInMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cc = ChineseCalendar(TimeZone.getDefault(), Locale.CHINA)
        cc.timeInMillis = noon.timeInMillis
        val month = cc.get(Calendar.MONTH)                       // 0-based
        val date = cc.get(Calendar.DAY_OF_MONTH)                 // 1..30
        val leap = cc.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        val m = if (month in monthNames.indices) monthNames[month] else ""
        val d = if (date in dayNames.indices) dayNames[date] else ""
        buildString {
            append("农历")
            if (leap) append("闰")
            append(m)
            append(d)
        }
    } catch (_: Throwable) {
        ""
    }
}

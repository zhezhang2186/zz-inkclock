package com.example.einkclock

import java.net.HttpURLConnection
import java.net.URL

/** 极简 HTTP 客户端，替代 WebView 中的 fetch()。 */
object Net {
    private const val UA = "EinkClockNative/1.2.2 (native Kotlin; contact: github.com/TypoStudio/einkclock)"

    fun get(url: String, timeoutMs: Int = 6000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

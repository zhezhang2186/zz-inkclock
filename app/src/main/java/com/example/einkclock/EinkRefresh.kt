package com.example.einkclock

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * 墨水屏全屏刷新（消除残影）。
 *
 * 在小米多看电纸书 / Inkpalm 5（型号 EPD106，平台 sun8iw15p1 / virgo_perf1，
 * Android 8.1，驱动 sunxihwc_eink）上实测有效：
 * 发送 android.eink.force.refresh 会触发 EINK_GC16_MODE 全屏刷新。
 *
 * 该广播是 Allwinner 墨水屏设备的通用做法，其他设备若无接收者则静默无效，
 * 不会影响普通手机/模拟器运行。
 */
object EinkRefresh {

    private const val ACTION = "android.eink.force.refresh"
    private val handler = Handler(Looper.getMainLooper())
    private val token = Any()

    /**
     * 延迟全刷。连续调用会合并为最后一次，避免频繁闪烁。
     * 延迟是为了等新内容先绘制到屏幕，再全刷清残影。
     */
    fun request(context: Context, delayMs: Long = 250L) {
        handler.removeCallbacksAndMessages(token)
        handler.postAtTime(
            { send(context.applicationContext) },
            token,
            SystemClock.uptimeMillis() + delayMs
        )
    }

    /** 立即全刷（用于定时任务，内容早已稳定）。 */
    fun now(context: Context) {
        send(context.applicationContext)
    }

    /** 取消排队中的全刷（Activity 销毁时调用）。 */
    fun cancel() {
        handler.removeCallbacksAndMessages(token)
    }

    private fun send(context: Context) {
        try {
            context.sendBroadcast(Intent(ACTION))
        } catch (_: Exception) {
            // 无接收者或系统拒绝时静默忽略，普通 Android 设备不会出现异常
        }
    }
}

package com.example.einkclock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * 原生 Canvas 模拟时钟 —— iOS 时钟 App 风格数字表盘。
 *
 * 特征：外圈细环 + 60 分钟刻度 + 12 个阿拉伯数字时标 + 细长三针 + 中心圆点。
 * 墨水屏优化：纯黑白高对比（跟随明/暗主题），无渐变、无半透明、无彩色。
 *
 * - analogState 0..11：控制分钟刻度密度（部分状态为简洁模式）
 * - handMode 0..5：指针组合（三针 / 时分 / 时针 / 加粗 / 大配重秒针 / 极简）
 */
class AnalogClockView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var analogState: Int = 0
    var handMode: Int = 0
    var darkMode: Boolean = true

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val cx = w / 2f; val cy = h / 2f
        // 758×1024 屏幕上 r≈318px，表盘直径≈636px，数字约 41px 高——充分利用分辨率
        val r = minOf(w, h) * 0.42f
        val fg = if (darkMode) Color.WHITE else Color.BLACK

        linePaint.color = fg
        fillPaint.color = fg
        numberPaint.color = fg

        drawFace(canvas, cx, cy, r, fg)
        drawHourNumbers(canvas, cx, cy, r)

        val now = Calendar.getInstance()
        val hour = (now.get(Calendar.HOUR) % 12).toFloat() + now.get(Calendar.MINUTE) / 60f
        val minute = now.get(Calendar.MINUTE).toFloat() + now.get(Calendar.SECOND) / 60f
        val second = now.get(Calendar.SECOND).toFloat()
        drawHands(canvas, cx, cy, r, hour, minute, second)
    }

    /** iOS 风格表盘：外圈细环 + 60 分钟刻度（每小时刻度更长） */
    private fun drawFace(canvas: Canvas, cx: Float, cy: Float, r: Float, fg: Int) {
        linePaint.color = fg
        linePaint.strokeWidth = (r * 0.012f).coerceAtLeast(1.5f)
        canvas.drawCircle(cx, cy, r, linePaint)

        // 部分状态用简洁模式（只有 12 个时刻度），其余为完整 60 分钟刻度
        val count = if (analogState % 4 == 2) 12 else 60
        for (i in 0 until count) {
            val ang = Math.toRadians(i * (360.0 / count) - 90.0)
            val major = i % (count / 12) == 0
            val outer = r * 0.975f
            val inner = r * if (major) 0.895f else 0.920f
            // 墨水屏灰阶少，细分刻度需足够粗才看得见
            linePaint.strokeWidth = if (major) (r * 0.016f).coerceAtLeast(2f)
                                    else (r * 0.009f).coerceAtLeast(1.8f)
            canvas.drawLine(
                cx + (inner * cos(ang)).toFloat(), cy + (inner * sin(ang)).toFloat(),
                cx + (outer * cos(ang)).toFloat(), cy + (outer * sin(ang)).toFloat(),
                linePaint
            )
        }
    }

    /** 12 个阿拉伯数字时标（iOS 时钟的标志性特征） */
    private fun drawHourNumbers(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        numberPaint.textSize = r * 0.13f
        val fm = numberPaint.fontMetrics
        val centerOff = (fm.ascent + fm.descent) / 2f
        val nr = r * 0.755f
        for (h in 1..12) {
            val ang = Math.toRadians(h * 30.0 - 90.0)
            val x = cx + (nr * cos(ang)).toFloat()
            val y = cy + (nr * sin(ang)).toFloat() - centerOff
            canvas.drawText(h.toString(), x, y, numberPaint)
        }
    }

    /** 带尾部配重的指针（iOS 风格） */
    private fun needle(canvas: Canvas, cx: Float, cy: Float, length: Float,
                       tail: Float, angle: Double, width: Float) {
        linePaint.strokeWidth = width.coerceAtLeast(1f)
        val dx = cos(angle).toFloat(); val dy = sin(angle).toFloat()
        canvas.drawLine(cx - tail * dx, cy - tail * dy,
            cx + length * dx, cy + length * dy, linePaint)
    }

    private fun drawHands(canvas: Canvas, cx: Float, cy: Float, r: Float,
                          hour: Float, minute: Float, second: Float) {
        val ha = Math.toRadians(hour / 12.0 * 360.0 - 90.0)
        val ma = Math.toRadians(minute / 60.0 * 360.0 - 90.0)
        val sa = Math.toRadians(second / 60.0 * 360.0 - 90.0)

        when (handMode % 6) {
            0 -> { // 经典三针：短时针、长分针、细秒针
                needle(canvas, cx, cy, r * 0.50f, r * 0.10f, ha, r * 0.030f)
                needle(canvas, cx, cy, r * 0.72f, r * 0.12f, ma, r * 0.020f)
                needle(canvas, cx, cy, r * 0.84f, r * 0.18f, sa, r * 0.008f)
                drawSecondCounterweight(canvas, cx, cy, r, sa, r * 0.030f)
            }
            1 -> { // 时分两针
                needle(canvas, cx, cy, r * 0.52f, r * 0.10f, ha, r * 0.030f)
                needle(canvas, cx, cy, r * 0.76f, r * 0.12f, ma, r * 0.020f)
            }
            2 -> { // 只有时针
                needle(canvas, cx, cy, r * 0.58f, r * 0.12f, ha, r * 0.036f)
            }
            3 -> { // 加粗三针
                needle(canvas, cx, cy, r * 0.50f, r * 0.10f, ha, r * 0.044f)
                needle(canvas, cx, cy, r * 0.72f, r * 0.12f, ma, r * 0.030f)
                needle(canvas, cx, cy, r * 0.84f, r * 0.18f, sa, r * 0.012f)
                drawSecondCounterweight(canvas, cx, cy, r, sa, r * 0.038f)
            }
            4 -> { // 大配重秒针
                needle(canvas, cx, cy, r * 0.50f, r * 0.10f, ha, r * 0.028f)
                needle(canvas, cx, cy, r * 0.72f, r * 0.12f, ma, r * 0.018f)
                needle(canvas, cx, cy, r * 0.86f, r * 0.22f, sa, r * 0.010f)
                drawSecondCounterweight(canvas, cx, cy, r, sa, r * 0.055f)
            }
            else -> { // 极简：时针 + 分针 + 短秒针
                needle(canvas, cx, cy, r * 0.50f, 0f, ha, r * 0.026f)
                needle(canvas, cx, cy, r * 0.74f, 0f, ma, r * 0.016f)
                needle(canvas, cx, cy, r * 0.62f, 0f, sa, r * 0.008f)
            }
        }
        canvas.drawCircle(cx, cy, (r * 0.028f).coerceAtLeast(2f), fillPaint)
    }

    /** 秒针尾端配重圆点 */
    private fun drawSecondCounterweight(canvas: Canvas, cx: Float, cy: Float, r: Float,
                                        sa: Double, radius: Float) {
        val tx = cx - (r * 0.18f * cos(sa)).toFloat()
        val ty = cy - (r * 0.18f * sin(sa)).toFloat()
        canvas.drawCircle(tx, ty, radius.coerceAtLeast(2f), fillPaint)
    }

    fun refresh(state: Int, mode: Int, isDark: Boolean) {
        analogState = state; handMode = mode; darkMode = isDark
        invalidate()
    }
}

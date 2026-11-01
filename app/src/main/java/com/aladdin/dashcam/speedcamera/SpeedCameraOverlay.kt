package com.aladdin.dashcam.speedcamera

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

internal class SpeedCameraOverlay(private val context: Context) {
    private val manager = context.getSystemService(WindowManager::class.java)
    private var card: TextView? = null
    fun render(alert: CameraAlert?) {
        if (alert == null) { close(); return }
        val view = card ?: TextView(context).apply {
            textSize = 24f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }.also { view ->
            val params = WindowManager.LayoutParams(context.resources.displayMetrics.widthPixels - dp(24), WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(56)
                alpha = 0.8f; title = "AladdinSpeedCamera"
            }
            manager.addView(view, params); card = view
        }
        val limit = alert.camera.limit.takeIf { it.isNotBlank() && it != "0" } ?: "未提供"
        view.text = "${if (alert.urgent) "⚠ 注意測速" else "前方測速"} ${alert.distance} 公尺\n速限 $limit km/h\n${alert.camera.road}"
        view.textSize = if (alert.urgent) 27f else 24f
        view.background = GradientDrawable().apply {
            setColor(if (alert.urgent) 0xffbd1827.toInt() else 0xff805000.toInt())
            cornerRadius = dp(18).toFloat(); setStroke(dp(if (alert.urgent) 4 else 2), Color.WHITE)
        }
    }
    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    fun close() { card?.let { manager.removeView(it) }; card = null }
}

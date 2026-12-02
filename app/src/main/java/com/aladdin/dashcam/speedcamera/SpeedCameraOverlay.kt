package com.aladdin.dashcam.speedcamera

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.*

internal class SpeedCameraOverlay(private val context: Context, private val onMark: (() -> Unit)? = null) {
    private val manager = context.getSystemService(WindowManager::class.java)
    private var card: LinearLayout? = null
    private lateinit var distance: TextView
    private lateinit var details: TextView
    private lateinit var mark: Button
    private var expanded = false
    private var position = -1
    private var viewport = 0
    fun render(alert: CameraAlert?, state: String? = null, feedback: String = "標記事件") {
        if (alert == null && state == null) { close(); return }
        val prefs = context.getSharedPreferences("speed_camera_ui", 0)
        val nextPosition = prefs.getInt("position", 0)
        val nextExpanded = alert != null
        val width = if (android.os.Build.VERSION.SDK_INT >= 30) manager.currentWindowMetrics.bounds.width() else context.resources.displayMetrics.widthPixels
        if (card != null && (expanded != nextExpanded || position != nextPosition || viewport != width)) close()
        val view = card ?: LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            distance = TextView(context).apply { setTextColor(Color.WHITE); gravity = Gravity.CENTER; textSize = if (nextExpanded) 36f else 15f }
            details = TextView(context).apply { setTextColor(Color.WHITE); textSize = 18f; gravity = Gravity.CENTER; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }
            addView(distance); addView(details)
            mark = Button(context).apply {
                text = feedback; isAllCaps = false; minHeight = dp(56)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply { setColor(0xff2456a6.toInt()); cornerRadius = dp(12).toFloat() }
                setOnClickListener { onMark?.invoke() }
            }
            if (onMark != null) addView(mark)
        }.also {
            expanded = nextExpanded; position = nextPosition; viewport = width
            val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                (if (onMark == null) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0)
            val params = WindowManager.LayoutParams(if (nextExpanded) minOf(width - dp(24), dp(420)) else minOf(width - dp(24), dp(220)),
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT).apply {
                gravity = (if (position == 1) Gravity.BOTTOM else Gravity.TOP) or Gravity.END
                y = dp(if (position == 1) 100 else 64); x = dp(12); alpha = 0.8f; title = "AladdinSpeedCamera"
            }
            manager.addView(it, params); card = it
        }
        distance.text = alert?.let { "${it.distance} 公尺" } ?: state
        details.visibility = if (alert == null) android.view.View.GONE else android.view.View.VISIBLE
        details.text = alert?.let { "${if (it.urgent) "⚠ 注意測速" else "前方測速"} · 速限 ${it.camera.limit.takeIf { limit -> limit.isNotBlank() && limit != "0" } ?: "未知"}\n${it.camera.road}" }
        mark.text = feedback
        view.background = GradientDrawable().apply {
            setColor(if (alert?.urgent == true) 0xffbd1827.toInt() else if (alert != null) 0xff805000.toInt() else 0xff182b3a.toInt())
            cornerRadius = dp(18).toFloat(); setStroke(dp(if (alert?.urgent == true) 4 else 2), Color.WHITE)
        }
    }
    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    fun close() { card?.let { manager.removeView(it) }; card = null }
}

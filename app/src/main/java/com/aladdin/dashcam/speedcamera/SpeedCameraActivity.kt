package com.aladdin.dashcam.speedcamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aladdin.dashcam.R
import com.aladdin.dashcam.ui.AppAppearance
import com.aladdin.dashcam.ui.UiKit
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class SpeedCameraActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var statusBadge: TextView
    private lateinit var permSummary: TextView
    private lateinit var dataStatus: TextView
    private lateinit var toggle: MaterialButton
    private lateinit var speed: TextView
    private var awaitingOverlay = false
    private var preview: SpeedCameraOverlay? = null
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it } && hasLocation()) startReminder()
        else Toast.makeText(this, "請允許精確位置與通知，才能啟用測速提醒", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(context, R.color.bg_dark))
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(ContextCompat.getColor(context, R.color.bg_dark))
            addView(rows)
        })
        AppAppearance.applyContentInsets(rows, 16, 8, 16, 24)

        rows.addView(UiKit.topBar(this, "測速提醒", "全程靜音・100m 警示 / 50m 加強") { finish() })

        // Hero Speed & Status Card
        val (heroCard, hero) = UiKit.card(this, paddingDp = 18, topMarginDp = 8, highlighted = true)
        val topRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        status = UiKit.bodyText(this, "尚未啟用", secondary = false, sizeSp = 15f).apply {
            setTypeface(typeface, Typeface.BOLD)
        }
        topRow.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        statusBadge = UiKit.pill(this, "待命", R.color.surface_elevated, R.color.text_secondary)
        topRow.addView(statusBadge)
        hero.addView(topRow)

        speed = TextView(this).apply {
            text = "— km/h"
            textSize = 52f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(context, 18), 0, UiKit.dp(context, 12))
        }
        hero.addView(speed)

        permSummary = UiKit.bodyText(this, "", secondary = true, sizeSp = 13f).apply {
            gravity = Gravity.CENTER
        }
        hero.addView(permSummary)

        toggle = UiKit.primaryButton(this, "開始騎乘 · 全程靜音", minHeightDp = 58) {
            if (SpeedCameraService.running.value) stopService(Intent(this, SpeedCameraService::class.java)) else startReminder()
        }.apply {
            textSize = 17f
            (layoutParams as LinearLayout.LayoutParams).topMargin = UiKit.dp(context, 16)
        }
        hero.addView(toggle)
        rows.addView(heroCard)

        // Quick Action Card: Events Center + Rules
        val (infoCard, infoBox) = UiKit.card(this, paddingDp = 16, topMarginDp = 12)
        infoBox.addView(UiKit.bodyText(
            this,
            "停留在座艙內時改以頂部橫幅提醒；切換至 Google Maps 導航時自動啟用懸浮警示與標記鍵。標記僅保存手機時間紀錄，請停車後下載影片。",
            secondary = true,
            sizeSp = 13f
        ))
        infoBox.addView(UiKit.secondaryButton(this, "前往事件中心 · 下載與製作證據") {
            startActivity(Intent(this, com.aladdin.dashcam.events.MarkedEventsActivity::class.java))
        })
        rows.addView(infoCard)

        // Collapsible Parked Settings Card
        val (settingsCard, settingsOuter) = UiKit.card(this, paddingDp = 14, topMarginDp = 12)
        val settingsContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, UiKit.dp(context, 8), 0, 0)
        }
        val settingsToggle = UiKit.textButton(this, "停車設定與資料來源 ▾") {
            val open = settingsContent.visibility != View.VISIBLE
            settingsContent.visibility = if (open) View.VISIBLE else View.GONE
        }.apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        }
        settingsToggle.setOnClickListener {
            val open = settingsContent.visibility != View.VISIBLE
            settingsContent.visibility = if (open) View.VISIBLE else View.GONE
            settingsToggle.text = if (open) "收起停車設定 ▴" else "停車設定與資料來源 ▾"
        }
        settingsOuter.addView(settingsToggle)

        val prefs = getSharedPreferences("speed_camera_ui", 0)
        settingsContent.addView(UiKit.sectionTitle(this, "外部導航浮窗位置", topMarginDp = 4))
        val positions = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        listOf("右上方", "右下方").forEachIndexed { index, label ->
            positions.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                isChecked = prefs.getInt("position", 0) == index
                setPadding(0, 0, UiKit.dp(context, 20), 0)
                setOnClickListener { prefs.edit().putInt("position", index).apply(); preview?.close() }
            })
        }
        settingsContent.addView(positions)

        settingsContent.addView(UiKit.secondaryButton(this, "預覽警示位置（停車時使用）") {
            if (!Settings.canDrawOverlays(this)) {
                awaitingOverlay = false
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else if (SpeedCameraService.running.value) {
                Toast.makeText(this, "請先停止騎乘，再預覽位置", Toast.LENGTH_LONG).show()
            } else {
                preview?.close()
                preview = SpeedCameraOverlay(this).also {
                    it.render(CameraAlert(SpeedCamera("preview", 0.0, 0.0, "位置預覽・非真實測速點", "雙向", "50"), 50, true))
                }
                rows.postDelayed({ preview?.close(); preview = null }, 4000)
            }
        })

        settingsContent.addView(UiKit.divider(this, verticalMarginDp = 12))
        dataStatus = UiKit.bodyText(this, "", secondary = false, sizeSp = 13f)
        settingsContent.addView(dataStatus)
        settingsContent.addView(UiKit.secondaryButton(this, "立即更新測速點") { SpeedCameraData.refresh(this) })
        settingsContent.addView(UiKit.bodyText(
            this,
            "每次開啟 App 自動更新官方測速點；無網路或資料不完整時沿用已保存資料。來源：警政署，排除國道及標示區間測速資料。方向不明的定點不自動提醒。\n離線也能提醒；未提供區間平均速度、臨時移動測速。GPS 誤差及平行道路可能影響提醒，請以現場標誌為準。\n位置使用說明：開始提醒後，即使切換至其他 App，仍會透過前景服務取得精確位置來判斷距離；測速提醒不儲存或上傳你的行程，按停止即停止此功能的定位。",
            secondary = true,
            sizeSp = 12f
        ).apply { setPadding(0, UiKit.dp(context, 10), 0, UiKit.dp(context, 4)) })
        settingsContent.addView(UiKit.textButton(this, "官方測速點資料與授權") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://data.gov.tw/dataset/7320")))
        })

        settingsOuter.addView(settingsContent)
        rows.addView(settingsCard)

        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                launch { SpeedCameraService.status.collect { render() } }
                launch { SpeedCameraService.running.collect { render() } }
                launch { SpeedCameraService.speed.collect { speed.text = "${it?.toString() ?: "—"} km/h" } }
                launch { SpeedCameraData.status.collect { dataStatus.text = it } }
            }
        }
    }

    private fun hasLocation() = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun startReminder() {
        if (!Settings.canDrawOverlays(this)) {
            awaitingOverlay = true
            Toast.makeText(this, "步驟 1：允許浮窗，返回後繼續設定定位與通知", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (!hasLocation()) {
            permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissions.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            return
        }
        try { ContextCompat.startForegroundService(this, Intent(this, SpeedCameraService::class.java)) }
        catch (error: RuntimeException) {
            android.util.Log.e("SpeedCameraActivity", "Cannot start reminder", error)
            Toast.makeText(this, "無法開始提醒，請檢查定位與背景執行權限", Toast.LENGTH_LONG).show()
        }
    }

    private fun render() {
        val running = SpeedCameraService.running.value
        toggle.text = if (running) "結束騎乘 · 停止提醒" else "開始騎乘 · 全程靜音"
        toggle.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, if (running) R.color.cockpit_rec_bg else R.color.accent_blue)
        )
        toggle.setTextColor(ContextCompat.getColor(this, if (running) R.color.white else R.color.accent_blue_dark))
        status.text = SpeedCameraService.status.value
        statusBadge.text = if (running) "運作中" else "待命"
        statusBadge.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(ContextCompat.getColor(this@SpeedCameraActivity, if (running) R.color.cockpit_success_bg else R.color.surface_elevated))
            cornerRadius = UiKit.dp(this@SpeedCameraActivity, 999).toFloat()
        }
        statusBadge.setTextColor(ContextCompat.getColor(this, if (running) R.color.white else R.color.text_secondary))
        permSummary.text = "浮動視窗：${if (Settings.canDrawOverlays(this)) "已允許" else "尚未允許"}  ·  精確位置：${if (hasLocation()) "已允許" else "尚未允許"}"
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) render()
        if (awaitingOverlay) {
            awaitingOverlay = false
            if (Settings.canDrawOverlays(this)) startReminder()
        }
    }

    override fun onStop() { preview?.close(); preview = null; super.onStop() }
    override fun onDestroy() { preview?.close(); super.onDestroy() }
}

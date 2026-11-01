package com.aladdin.dashcam.speedcamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aladdin.dashcam.ui.AppAppearance
import kotlinx.coroutines.launch

class SpeedCameraActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var dataStatus: TextView
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it } && hasLocation()) startReminder()
        else Toast.makeText(this, "請允許精確位置與通知，才能啟用測速提醒", Toast.LENGTH_LONG).show()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setContentView(ScrollView(this).apply { addView(rows) })
        AppAppearance.applyContentInsets(rows, 20, 20, 20, 20)
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label; isAllCaps = false; minHeight = (52 * resources.displayMetrics.density).toInt()
            setOnClickListener { action() }; rows.addView(this)
        }
        button("‹ 測速提醒") { finish() }
        rows.addView(TextView(this).apply {
            text = "全程靜音\n前方約 100 公尺：醒目提示\n前方約 50 公尺：紅色加強顯示\n通過後自動收起，切到導航也能顯示。"
            textSize = 18f
        })
        status = TextView(this).apply { textSize = 16f; setPadding(0, 24, 0, 24) }; rows.addView(status)
        dataStatus = TextView(this).apply { textSize = 14f }; rows.addView(dataStatus)
        button("立即更新測速點") { SpeedCameraData.refresh(this) }
        button("開啟浮動視窗權限") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        button("開始測速提醒") { startReminder() }
        button("停止測速提醒") { stopService(Intent(this, SpeedCameraService::class.java)) }
        rows.addView(TextView(this).apply {
            text = "每次開啟 App 自動更新官方測速點；無網路或資料不完整時沿用已保存資料。來源：警政署，排除國道及標示區間測速資料。方向不明的定點不自動提醒。\n離線也能提醒；未提供區間平均速度、臨時移動測速。GPS 誤差及平行道路可能影響提醒，請以現場標誌為準。\n位置使用說明：開始提醒後，即使切換至其他 App，仍會透過前景服務取得精確位置來判斷距離；測速提醒不儲存或上傳你的行程，按停止即停止此功能的定位。"
            textSize = 14f
        })
        button("官方測速點資料與授權") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://data.gov.tw/dataset/7320")))
        }
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                launch { SpeedCameraService.status.collect { render() } }
                launch { SpeedCameraData.status.collect { dataStatus.text = it } }
            }
        }
    }
    private fun hasLocation() = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    private fun startReminder() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "請先開啟浮動視窗權限，再按開始", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return
        }
        if (!hasLocation()) {
            permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)); return
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissions.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS)); return
        }
        try { ContextCompat.startForegroundService(this, Intent(this, SpeedCameraService::class.java)) }
        catch (error: RuntimeException) {
            android.util.Log.e("SpeedCameraActivity", "Cannot start reminder", error)
            Toast.makeText(this, "無法開始提醒，請檢查定位與背景執行權限", Toast.LENGTH_LONG).show()
        }
    }
    private fun render() {
        status.text = "${SpeedCameraService.status.value}\n浮動視窗：${if (Settings.canDrawOverlays(this)) "已允許" else "尚未允許"}\n精確位置：${if (hasLocation()) "已允許" else "尚未允許"}"
    }
    override fun onResume() { super.onResume(); if (::status.isInitialized) render() }
}

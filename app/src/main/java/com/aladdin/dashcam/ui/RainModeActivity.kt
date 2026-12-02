package com.aladdin.dashcam.ui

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
import com.aladdin.dashcam.R
import com.aladdin.dashcam.rain.RainGuardService
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class RainModeActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var statusPill: TextView
    private lateinit var start: MaterialButton
    private lateinit var stop: MaterialButton
    private var pendingStart = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val requested = pendingStart; pendingStart = false
        if (allowed && requested) arm()
        else if (!allowed) Toast.makeText(this, R.string.rain_permissions_required, Toast.LENGTH_LONG).show()
        render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("stop", false)) stopService(Intent(this, RainGuardService::class.java))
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

        rows.addView(UiKit.topBar(this, getString(R.string.rain_title), "防止雨滴在導航畫面誤觸") { finish() })

        // Status & Controls Card
        val (mainCard, mainBox) = UiKit.card(this, paddingDp = 16, topMarginDp = 8, highlighted = true)
        val statusRow = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL }
        status = UiKit.bodyText(this, "", secondary = false, sizeSp = 15f).apply {
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        statusRow.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        statusPill = UiKit.pill(this, "待命", R.color.surface_elevated, R.color.text_secondary)
        statusRow.addView(statusPill)
        mainBox.addView(statusRow)
        mainBox.addView(UiKit.bodyText(this, getString(R.string.rain_description), secondary = true, sizeSp = 13f).apply {
            setPadding(0, UiKit.dp(context, 8), 0, UiKit.dp(context, 6))
        })
        start = UiKit.primaryButton(this, getString(R.string.rain_start), minHeightDp = 54) { arm() }
        stop = UiKit.secondaryButton(this, getString(R.string.rain_stop)) {
            stopService(Intent(this, RainGuardService::class.java))
        }
        mainBox.addView(start)
        mainBox.addView(stop)
        rows.addView(mainCard)

        // Permissions Card
        rows.addView(UiKit.sectionTitle(this, "權限與系統設定"))
        val (permCard, permBox) = UiKit.card(this, paddingDp = 14, topMarginDp = 6)
        permBox.addView(UiKit.secondaryButton(this, getString(R.string.rain_overlay_permission)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        permBox.addView(UiKit.secondaryButton(this, getString(R.string.rain_notification_permission)) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                pendingStart = false
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        })
        permBox.addView(UiKit.divider(this, verticalMarginDp = 10))
        permBox.addView(UiKit.bodyText(this, getString(R.string.rain_pinning_help), secondary = true, sizeSp = 13f))
        permBox.addView(UiKit.textButton(this, getString(R.string.rain_security_settings)) {
            try { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
            catch (_: android.content.ActivityNotFoundException) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })
        rows.addView(permCard)

        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) { RainGuardService.state.collect { render() } }
        }
    }

    private fun arm() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.rain_permissions_required, Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (!RainGuardService.notificationsReady(this)) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                pendingStart = true
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else Toast.makeText(this, R.string.rain_permissions_required, Toast.LENGTH_LONG).show()
            return
        }
        try { RainGuardService.arm(this) }
        catch (error: Exception) { android.util.Log.e("RainMode", "Cannot start rain guard", error); Toast.makeText(this, R.string.rain_start_failed, Toast.LENGTH_LONG).show() }
    }

    private fun render() {
        if (!::status.isInitialized) return
        val state = RainGuardService.state.value
        status.text = getString(when (state) {
            RainGuardService.State.ARMING -> R.string.rain_arming
            RainGuardService.State.LOCKED -> R.string.rain_locked
            RainGuardService.State.OFF -> if (RainGuardService.ready(this)) R.string.rain_ready else R.string.rain_permissions_required
        })
        val active = state != RainGuardService.State.OFF
        statusPill.text = when (state) {
            RainGuardService.State.LOCKED -> "已鎖定"
            RainGuardService.State.ARMING -> "準備中"
            RainGuardService.State.OFF -> "待命"
        }
        statusPill.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(ContextCompat.getColor(this@RainModeActivity, if (active) R.color.cockpit_success_bg else R.color.surface_elevated))
            cornerRadius = UiKit.dp(this@RainModeActivity, 999).toFloat()
        }
        statusPill.setTextColor(ContextCompat.getColor(this, if (active) R.color.white else R.color.text_secondary))
        start.isEnabled = state == RainGuardService.State.OFF
        start.alpha = if (start.isEnabled) 1f else 0.45f
        stop.isEnabled = active
        stop.alpha = if (active) 1f else 0.45f
    }

    override fun onResume() { super.onResume(); render() }
}

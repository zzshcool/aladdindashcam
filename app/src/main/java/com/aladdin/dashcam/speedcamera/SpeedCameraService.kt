package com.aladdin.dashcam.speedcamera

import android.app.*
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.aladdin.dashcam.R
import com.aladdin.dashcam.gps.GpsSpeedometer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpeedCameraService : Service() {
    companion object {
        private val mutableSpeed = MutableStateFlow<Int?>(null)
        val speed = mutableSpeed.asStateFlow()
        private val mutableRunning = MutableStateFlow(false)
        val running = mutableRunning.asStateFlow()
        private val mutableStatus = MutableStateFlow("尚未啟用")
        val status = mutableStatus.asStateFlow()
        private val mutableAlert = MutableStateFlow<CameraAlert?>(null)
        val activeAlert = mutableAlert.asStateFlow()
        @Volatile var inAppCockpit: Boolean = false
        private const val CHANNEL = "speed_camera_silent"
        private const val NOTIFICATION = 72
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var gps: GpsSpeedometer
    private lateinit var overlay: SpeedCameraOverlay
    private var monitoring: Job? = null
    private var markFeedback = "標記事件"
    private var feedbackUntil = 0L
    private var lastMarkAt = -1000L
    private fun markEvent() {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastMarkAt < 1000) return
        lastMarkAt = elapsed
        val now = System.currentTimeMillis()
        val recorder = (application as com.aladdin.dashcam.AladdinApp).recorder
        val device = recorder.registeredDevices.value.firstOrNull { it.isSelected }
        val state = recorder.deviceStatus.value
        val confirmed = recorder.connectionStatus.value == com.aladdin.dashcam.model.ConnectionStatus.CONNECTED &&
            state.recordingStatus == com.aladdin.dashcam.model.RecordingStatus.RECORDING && now - state.lastUpdatedTimestamp in 0..10000
        runCatching {
            val repo = com.aladdin.dashcam.events.MarkedEvents(this)
            val event = repo.mark(device?.id ?: "session_${recorder.targetIdentity.value.epoch}", device?.name ?: "目前記錄器",
                gps.gpsStatus.value, now, SystemClock.elapsedRealtime(), recorder.rtcSyncState.value.let { if (it.isSuccess) it.lastAttemptTime else 0L })
            event.put("recordingConfirmed", confirmed)
            repo.save(event)
            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.TAIWAN).format(java.util.Date(now))
            markFeedback = "已標記 $time · ${repo.list().size} 筆" + if (confirmed) "" else "\n僅手機時間・錄影未確認"
        }.onFailure { markFeedback = "儲存失敗，請重試" }
        feedbackUntil = SystemClock.elapsedRealtime() + 8000
    }
    override fun onCreate() {
        super.onCreate()
        gps = GpsSpeedometer(this, scope)
        overlay = SpeedCameraOverlay(this) { markEvent() }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "測速提醒（靜音）", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null); enableVibration(false)
            })
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        val open = PendingIntent.getActivity(this, 0, Intent(this, SpeedCameraActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, SpeedCameraService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        startForeground(NOTIFICATION, NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_tab_live)
            .setContentTitle("測速提醒已啟用・全程靜音").setContentText("100 公尺提醒／50 公尺加強；點此管理")
            .setSilent(true).setOngoing(true).setContentIntent(open).addAction(0, "停止提醒", stop).build())
        mutableStatus.value = "正在啟動定位…"
        mutableRunning.value = true
        if (monitoring != null) return START_NOT_STICKY
        monitoring = scope.launch {
            try {
                var cameras = withContext(Dispatchers.IO) { SpeedCameraDetector.load(this@SpeedCameraService) }
                var revision = SpeedCameraData.revision.value
                val detector = SpeedCameraDetector(cameras)
                gps.startListening()
                while (isActive) {
                    if (revision != SpeedCameraData.revision.value) {
                        revision = SpeedCameraData.revision.value
                        cameras = withContext(Dispatchers.IO) { SpeedCameraDetector.load(this@SpeedCameraService) }
                        detector.update(cameras)
                    }
                    if (!Settings.canDrawOverlays(this@SpeedCameraService)) { stopSelf(); break }
                    val fix = gps.gpsStatus.value
                    mutableSpeed.value = fix.speedKmh.takeIf { fix.isLocked && SystemClock.elapsedRealtime() - fix.lastUpdateElapsedRealtime in 0..3500 }
                    if (!fix.hasPermission) {
                        mutableAlert.value = null
                        mutableStatus.value = "定位權限未開啟"
                        if (inAppCockpit) overlay.close() else overlay.render(null, mutableStatus.value, markFeedback)
                    } else {
                        val alert = detector.observe(fix, SystemClock.elapsedRealtime())
                        mutableAlert.value = alert
                        mutableStatus.value = when {
                            !fix.isLocked || SystemClock.elapsedRealtime() - fix.lastUpdateElapsedRealtime > 3500 -> "定位中，請移至戶外"
                            (fix.accuracyMeters ?: Float.MAX_VALUE) > 25 -> "GPS 精度不足，暫停判斷測速點"
                            alert != null -> "前方測速 ${alert.distance} 公尺"
                            else -> "提醒中・${cameras.size} 個定點・全程靜音"
                        }
                        if (SystemClock.elapsedRealtime() > feedbackUntil) markFeedback = "標記事件"
                        if (inAppCockpit) overlay.close() else overlay.render(alert, mutableStatus.value, markFeedback)
                    }
                    delay(500)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                android.util.Log.e("SpeedCameraService", "Reminder unavailable", error)
                mutableStatus.value = "無法啟用提醒，請重新開啟"; stopSelf()
            }
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        mutableSpeed.value = null
        mutableRunning.value = false
        mutableAlert.value = null
        overlay.close(); gps.stopListening(); scope.cancel()
        if (mutableStatus.value != "無法啟用提醒，請重新開啟") mutableStatus.value = "尚未啟用"
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}



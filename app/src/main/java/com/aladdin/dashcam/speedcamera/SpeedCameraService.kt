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
        private val mutableStatus = MutableStateFlow("尚未啟用")
        val status = mutableStatus.asStateFlow()
        private const val CHANNEL = "speed_camera_silent"
        private const val NOTIFICATION = 72
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var gps: GpsSpeedometer
    private lateinit var overlay: SpeedCameraOverlay
    private var monitoring: Job? = null
    override fun onCreate() {
        super.onCreate()
        gps = GpsSpeedometer(this, scope)
        overlay = SpeedCameraOverlay(this)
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
                    if (!fix.hasPermission) { mutableStatus.value = "定位權限未開啟"; overlay.render(null) }
                    else {
                        val alert = detector.observe(fix, SystemClock.elapsedRealtime())
                        mutableStatus.value = when {
                            !fix.isLocked || SystemClock.elapsedRealtime() - fix.lastUpdateElapsedRealtime > 3500 -> "定位中，請移至戶外"
                            (fix.accuracyMeters ?: Float.MAX_VALUE) > 25 -> "GPS 精度不足，暫停判斷測速點"
                            alert != null -> "前方測速 ${alert.distance} 公尺"
                            else -> "提醒中・${cameras.size} 個定點・全程靜音"
                        }
                        overlay.render(alert)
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
        overlay.close(); gps.stopListening(); scope.cancel()
        if (mutableStatus.value != "無法啟用提醒，請重新開啟") mutableStatus.value = "尚未啟用"
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}



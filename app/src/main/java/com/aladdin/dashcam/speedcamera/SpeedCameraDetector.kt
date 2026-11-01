package com.aladdin.dashcam.speedcamera

import android.content.Context
import android.location.Location
import com.aladdin.dashcam.gps.GpsStatus
import kotlin.math.*

data class SpeedCamera(val id: String, val latitude: Double, val longitude: Double,
    val road: String, val direction: String, val limit: String)
data class CameraAlert(val camera: SpeedCamera, val distance: Int, val urgent: Boolean)

class SpeedCameraDetector(private var cameras: List<SpeedCamera>) {
    companion object {
        const val EARLY_METERS = 100
        const val URGENT_METERS = 50
        fun load(context: Context): List<SpeedCamera> {
            val array = SpeedCameraData.load(context)
            return (0 until array.length()).map { index -> array.getJSONObject(index).let {
                SpeedCamera(it.getString("id"), it.getDouble("lat"), it.getDouble("lon"),
                    it.getString("road"), it.getString("direction"), it.getString("limit"))
            } }
        }
        private fun difference(a: Double, b: Double) = abs((a - b + 540) % 360 - 180)
        internal fun directions(text: String): List<Double>? {
            val values = mapOf("北" to 0.0, "東北" to 45.0, "東" to 90.0, "東南" to 135.0,
                "南" to 180.0, "西南" to 225.0, "西" to 270.0, "西北" to 315.0)
            if (text.contains("南北") || text.contains("北南")) return listOf(0.0, 180.0)
            if (text.contains("東西") || text.contains("西東")) return listOf(90.0, 270.0)
            if (text.contains("雙向")) return emptyList()
            val end = Regex("(?:向|往)(東北|東南|西北|西南|東|西|南|北)(?:方向|向)?$").find(text.trim())?.groupValues?.get(1)
                ?: Regex("^(東北|東南|西北|西南|東|西|南|北)向$").find(text.trim())?.groupValues?.get(1)
                ?: when { text.contains("北上") -> "北"; text.contains("南下") -> "南"; else -> null }
            return values[end]?.let { listOf(it) }
        }
    }
    private var active: SpeedCamera? = null
    private var minimumDistance = Double.MAX_VALUE
    private var urgent = false
    private val passed = mutableSetOf<String>()
    fun update(cameras: List<SpeedCamera>) {
        this.cameras = cameras
        active = active?.let { old -> cameras.firstOrNull { it.id == old.id } }
    }
    fun observe(status: GpsStatus, now: Long): CameraAlert? {
        if (!status.isLocked || status.latitude == null || status.longitude == null ||
            status.accuracyMeters == null || status.accuracyMeters > 25f ||
            now - status.lastUpdateElapsedRealtime !in 0..3500 || status.bearingDegrees == null) return null
        val heading = status.bearingDegrees.toDouble()
        fun geometry(camera: SpeedCamera): Pair<Double, Double> {
            val result = FloatArray(3)
            Location.distanceBetween(status.latitude, status.longitude, camera.latitude, camera.longitude, result)
            return result[0].toDouble() to difference(heading, (result[1].toDouble() + 360) % 360)
        }
        passed.removeAll { id -> cameras.firstOrNull { it.id == id }?.let { geometry(it).first > 300 } ?: true }
        active?.let { camera ->
            val (distance, angle) = geometry(camera)
            if (distance > 160 || (distance > 20 && angle > 100)) {
                passed.add(camera.id); active = null; minimumDistance = Double.MAX_VALUE; urgent = false
            } else {
                minimumDistance = min(minimumDistance, distance)
                urgent = urgent || distance <= URGENT_METERS
                return CameraAlert(camera, distance.roundToInt(), urgent)
            }
        }
        if ((status.speedKmh ?: 0) < 5) return null
        val nearest = cameras.asSequence().filter { it.id !in passed }.map { it to geometry(it) }
            .filter { (camera, geo) ->
                val (distance, angle) = geo
                distance <= EARLY_METERS && angle <= 55 && distance * sin(Math.toRadians(angle)) <= 25 &&
                    (directions(camera.direction)?.let { values -> values.isEmpty() || values.any { difference(heading, it) <= 65 } } == true)
            }.minByOrNull { it.second.first } ?: return null
        active = nearest.first; minimumDistance = nearest.second.first
        urgent = minimumDistance <= URGENT_METERS
        return CameraAlert(nearest.first, minimumDistance.roundToInt(), urgent)
    }
}

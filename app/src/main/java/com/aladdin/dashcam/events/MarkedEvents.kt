package com.aladdin.dashcam.events

import android.content.Context
import com.aladdin.dashcam.gps.GpsStatus
import com.aladdin.dashcam.model.MediaItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class MarkedEvents(context: Context) {
    private val prefs = context.getSharedPreferences("marked_events", 0)
    fun list(): List<JSONObject> = prefs.all.values.mapNotNull { value -> runCatching { JSONObject(value as String) }.getOrNull() }
        .sortedByDescending { it.optLong("pressedAt") }
    fun get(id: String): JSONObject? = prefs.getString(id, null)?.let(::JSONObject)
    fun save(event: JSONObject) { check(prefs.edit().putString(event.getString("id"), event.toString()).commit()) }
    fun remove(id: String) { check(prefs.edit().remove(id).commit()) }
    fun mark(deviceId: String, deviceName: String, gps: GpsStatus, now: Long, elapsed: Long, syncAt: Long): JSONObject {
        val event = JSONObject().put("id", UUID.randomUUID().toString()).put("deviceId", deviceId).put("deviceName", deviceName)
            .put("pressedAt", now).put("eventTime", now).put("recorderTime", now).put("syncAcceptedAt", syncAt)
            .put("timeConfirmed", false).put("previewDelayKnown", false)
        if (gps.isLocked && gps.latitude != null && gps.longitude != null && elapsed - gps.lastUpdateElapsedRealtime in 0..3500) {
            event.put("lat", gps.latitude).put("lon", gps.longitude).put("accuracy", gps.accuracyMeters)
                .put("gpsTime", gps.fixTimestampMillis)
        }
        save(event); return event
    }
    companion object {
        const val WINDOW_MS = 30000L
        fun candidates(media: List<MediaItem>, deviceId: String, eventTime: Long): List<MediaItem> {
            val items = media.filter { it.sourceDeviceId == deviceId && it.isVideo && it.timestampMillis > 0 }.sortedBy { it.timestampMillis }
            val from = eventTime - WINDOW_MS; val until = eventTime + WINDOW_MS
            val previousUnknown = items.lastOrNull { it.timestampMillis < from && it.durationSeconds <= 0 }
            return items.filter {
                it.timestampMillis in from..until || (it.durationSeconds > 0 && it.timestampMillis < from && it.timestampMillis + it.durationSeconds * 1000L > from) ||
                    (it === previousUnknown && items.none { next -> next.timestampMillis in (it.timestampMillis + 1)..from })
            }
        }
        fun media(item: MediaItem) = JSONObject().put("id", item.id).put("name", item.fileName).put("size", item.sizeBytes)
            .put("duration", item.durationSeconds).put("time", item.timestampMillis).put("device", item.sourceDeviceId)
            .put("epoch", item.sourceEpoch).put("index", item.deviceIndex).put("emergency", item.isEmergency)
        fun media(json: JSONObject) = MediaItem(json.getString("id"), json.getString("name"), json.getLong("size"), json.optInt("duration"),
            json.getLong("time"), true, json.optBoolean("emergency"), deviceIndex = json.optInt("index"), sourceDeviceId = json.getString("device"), sourceEpoch = json.optLong("epoch"))
        fun files(event: JSONObject): List<MediaItem> = event.optJSONArray("files")?.let { array -> (0 until array.length()).map { media(array.getJSONObject(it)) } } ?: emptyList()
    }
}

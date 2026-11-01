package com.aladdin.dashcam.speedcamera

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.AtomicFile
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SpeedCameraData {
    private const val SOURCE = "https://opdadm.moi.gov.tw/api/v1/no-auth/resource/api/dataset/EA5E6FCD-B82D-43B7-A5CF-E9893253187E/resource/43CE043C-0B77-4A83-AD98-F5989115151A/download"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var update: Job? = null
    private val mutableStatus = MutableStateFlow("內建資料：2026-10-28")
    val status = mutableStatus.asStateFlow()
    private val mutableRevision = MutableStateFlow(0L)
    val revision = mutableRevision.asStateFlow()
    private fun store(context: Context) = AtomicFile(File(context.filesDir, "speed_cameras_cache.json"))
    internal fun load(context: Context): JSONArray {
        val cached = runCatching { store(context).openRead().bufferedReader().use { JSONObject(it.readText()).getJSONArray("cameras") } }.getOrNull()
        val bundled = context.assets.open("speed_cameras.json").bufferedReader().use { JSONArray(it.readText().removePrefix("\uFEFF")) }
        if (cached != null && runCatching { validateUpdate(cached, bundled) }.isSuccess) return cached
        return bundled
    }
    private fun savedDate(context: Context): String = runCatching {
        val time = store(context).openRead().bufferedReader().use { JSONObject(it.readText()).getLong("downloadedAt") }
        "上次下載：${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.TAIWAN).format(Date(time))}"
    }.getOrDefault("內建資料：2026-10-28")
    @Synchronized fun refresh(context: Context): Job {
        update?.takeIf { it.isActive }?.let { return it }
        val app = context.applicationContext
        return scope.launch {
            mutableStatus.value = "正在更新官方測速點…\n${savedDate(app)}"
            try {
                val connectivity = app.getSystemService(ConnectivityManager::class.java)
                val network = connectivity.allNetworks.firstOrNull { candidate -> connectivity.getNetworkCapabilities(candidate)?.let {
                    it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                } == true }
                val url = URL(SOURCE)
                val connection = (network?.openConnection(url) ?: url.openConnection()) as HttpURLConnection
                val cameras = try {
                    connection.connectTimeout = 10000; connection.readTimeout = 15000
                    check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
                    val bytes = connection.inputStream.use { input ->
                        val buffer = java.io.ByteArrayOutputStream()
                        val block = ByteArray(8192)
                        while (true) {
                            val count = input.read(block); if (count < 0) break
                            check(buffer.size() + count <= 5_000_000) { "Unexpected data size" }
                            buffer.write(block, 0, count)
                        }
                        buffer.toByteArray()
                    }
                    parse(String(bytes, Charsets.UTF_8))
                } finally { connection.disconnect() }
                validateUpdate(cameras, load(app))
                val downloaded = System.currentTimeMillis()
                val payload = JSONObject().put("downloadedAt", downloaded).put("cameras", cameras).toString().toByteArray()
                val file = store(app); val stream = file.startWrite()
                try { stream.write(payload); file.finishWrite(stream) }
                catch (error: Exception) { file.failWrite(stream); throw error }
                val unknown = (0 until cameras.length()).count { SpeedCameraDetector.directions(cameras.getJSONObject(it).getString("direction")) == null }
                mutableStatus.value = "已更新 ${cameras.length()} 個定點（方向不明 $unknown 個不自動提醒）\n${savedDate(app)}"
                mutableRevision.value = downloaded
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                android.util.Log.w("SpeedCameraData", "Keep last usable camera data", error)
                mutableStatus.value = "更新失敗或資料不完整，繼續使用已保存資料\n${savedDate(app)}"
            }
        }.also { update = it }
    }
    internal fun validateUpdate(candidate: JSONArray, previous: JSONArray) {
        // Reject suspicious nationwide data loss before replacing the last usable snapshot.
        check(candidate.length() >= 1000 && candidate.length() >= previous.length() * 0.9) { "Incomplete nationwide camera snapshot" }
    }
    internal fun parse(csv: String): JSONArray {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>(); val cell = StringBuilder(); var quoted = false; var index = 0
        val text = csv.removePrefix("\uFEFF")
        while (index < text.length) {
            val c = text[index]
            when {
                c == '"' && quoted && index + 1 < text.length && text[index + 1] == '"' -> { cell.append('"'); index++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { row.add(cell.toString()); cell.clear() }
                c == '\n' && !quoted -> { row.add(cell.toString().trimEnd('\r')); cell.clear(); rows.add(row); row = mutableListOf() }
                else -> cell.append(c)
            }
            index++
        }
        check(!quoted) { "Incomplete CSV" }
        if (cell.isNotEmpty() || row.isNotEmpty()) { row.add(cell.toString().trimEnd('\r')); rows.add(row) }
        val header = rows.firstOrNull() ?: error("Empty response")
        val required = listOf("CityName", "RegionName", "Address", "DeptNm", "Longitude", "Latitude", "direct", "limit")
        check(header.containsAll(required)) { "Unexpected CSV fields" }
        val positions = required.associateWith { header.indexOf(it) }
        val output = JSONArray(); val ids = mutableSetOf<String>()
        for (fields in rows.drop(1)) {
            if (fields.all { it.isBlank() }) continue
            check(fields.size == header.size) { "Incomplete CSV record" }
            fun value(name: String) = fields.getOrNull(positions.getValue(name))?.trim().orEmpty()
            val department = value("DeptNm"); val direction = value("direct"); val address = value("Address")
            if (department.contains("國道") || direction.contains("區間") || address.contains("區間測速")) continue
            val lat = value("Latitude").toDoubleOrNull() ?: continue
            val lon = value("Longitude").toDoubleOrNull() ?: continue
            if (!lat.isFinite() || !lon.isFinite() || lat !in 21.0..27.0 || lon !in 118.0..123.0) continue
            val id = "$department|$lon|$lat|$direction"
            if (!ids.add(id)) continue
            output.put(JSONObject().put("id", id).put("lat", lat).put("lon", lon)
                .put("road", "${value("CityName")}${value("RegionName")} $address").put("direction", direction).put("limit", value("limit")))
        }
        return output
    }
}

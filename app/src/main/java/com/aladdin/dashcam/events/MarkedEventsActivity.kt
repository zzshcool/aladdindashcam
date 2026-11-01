package com.aladdin.dashcam.events

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aladdin.dashcam.AladdinApp
import com.aladdin.dashcam.model.ConnectionStatus
import com.aladdin.dashcam.model.MediaItem
import com.aladdin.dashcam.ui.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MarkedEventsActivity : AppCompatActivity() {
    private val recorder get() = (application as AladdinApp).recorder
    private val events by lazy { MarkedEvents(this) }
    private lateinit var rows: LinearLayout
    private var work: Job? = null
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { isLenient = false }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setContentView(ScrollView(this).apply { addView(rows) })
        AppAppearance.applyContentInsets(rows, 16, 16, 16, 16)
    }
    override fun onResume() { super.onResume(); render() }
    private fun text(value: String) = TextView(this).apply { text = value; textSize = 16f; setPadding(0, 16, 0, 8); rows.addView(this) }
    private fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; isAllCaps = false; setOnClickListener { action() }; rows.addView(this) }
    private fun render() {
        rows.removeAllViews(); button("‹ 已標記事件") { finish() }
        text("標記不等於已備份。請在記憶卡循環覆寫前保存影片；預設尋找事件前後各 30 秒，跨檔會一起列出。")
        val list = events.list()
        if (list.isEmpty()) text("尚無事件。直播時按「標記事件」，騎完再來下載。")
        for (event in list) {
            val files = MarkedEvents.files(event)
            val saved = files.count { recorder.getLocalMediaFile(it) != null }
            text("${format.format(Date(event.getLong("eventTime")))} · ${event.getString("deviceName")}\n" +
                if (event.has("lat")) "按下標記時 GPS：${event.getDouble("lat")}, ${event.getDouble("lon")}\n" else "按下標記時無有效 GPS\n")
            text(when { files.isEmpty() -> "待下載"; saved == files.size -> "所選 $saved 個影片已保存"; else -> "已保存 $saved/${files.size}，尚未完整下載" })
            text(if (event.optBoolean("timeConfirmed")) "已確認事件與記錄器時間" else "時間待確認；直播延遲未量測。${if (event.optLong("syncAcceptedAt") > 0) "標記前曾送出校時。" else "標記時無校時紀錄。"}")
            button("確認／調整事件時間") { editTime(event) }
            button("尋找並下載事件影片") { if (work?.isActive != true) chooseFiles(event) }
            for (item in files) {
                val file = recorder.getLocalMediaFile(item)
                if (file != null) button("製作檢舉資料 · ${item.fileName}") {
                    val recorderTime = event.getLong("recorderTime")
                    val offset = recorderTime - event.getLong("eventTime")
                    val rawPosition = recorderTime - item.timestampMillis
                    val position = rawPosition.coerceAtLeast(0).let { if (item.durationSeconds > 0) it.coerceAtMost(item.durationSeconds * 1000L - 1) else it }
                    val intent = Intent(this, MediaToolsActivity::class.java).putExtra("path", file.absolutePath)
                        .putExtra("key", item.sourceDeviceId + ":" + item.fileName).putExtra("time", item.timestampMillis - offset)
                        .putExtra("position", position).putExtra("event_id", event.getString("id"))
                        .putExtra("range_start", (rawPosition - MarkedEvents.WINDOW_MS).coerceAtLeast(0))
                        .putExtra("range_end", (rawPosition + MarkedEvents.WINDOW_MS).coerceAtLeast(1))
                    startActivity(intent)
                }
            }
            button("刪除這筆標記") {
                if (work?.isActive == true) { Toast.makeText(this, "處理中，請稍後刪除", Toast.LENGTH_SHORT).show(); return@button }
                AlertDialog.Builder(this).setMessage("只刪除標記，已下載影片仍保留。").setPositiveButton("刪除") { _, _ -> events.remove(event.getString("id")); render() }
                    .setNegativeButton("取消", null).show()
            }
        }
    }
    private fun editTime(event: JSONObject) {
        if (work?.isActive == true) { Toast.makeText(this, "處理中，請稍後修改時間", Toast.LENGTH_SHORT).show(); return }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 0, 32, 0) }
        fun field(label: String, value: String): EditText {
            body.addView(TextView(this).apply { text = label })
            return EditText(this).apply { setText(value); body.addView(this) }
        }
        val realTime = field("事件實際時間（手機時間）", format.format(Date(event.getLong("eventTime"))))
        val deviceTime = field("對應記錄器畫面時間（含直播延遲修正）", format.format(Date(event.getLong("recorderTime"))))
        body.addView(TextView(this).apply { text = "格式 yyyy-MM-dd HH:mm:ss。比對影片浮水印修正時間；不知道差異時可先保留建議值，再核對候選影片。" })
        val dialog = AlertDialog.Builder(this).setTitle("確認時間").setView(body).setPositiveButton("確認", null).setNegativeButton("取消", null).create()
        dialog.setOnShowListener { dialog.getButton(-1).setOnClickListener {
            fun parse(input: EditText): Long? { val p = java.text.ParsePosition(0); return format.parse(input.text.toString(), p)?.time?.takeIf { p.index == input.text.length } }
            val real = parse(realTime); val device = parse(deviceTime)
            if (real == null || device == null) { realTime.error = "請填完整有效時間"; return@setOnClickListener }
            if (work?.isActive == true) { Toast.makeText(this, "下載處理中，請稍後修改", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (event.getLong("recorderTime") != device) event.remove("files")
            event.put("eventTime", real).put("recorderTime", device).put("timeConfirmed", true)
                .put("clockOffsetMs", device - real)
            events.save(event); dialog.dismiss(); render()
        } }; dialog.show()
    }
    private fun chooseFiles(event: JSONObject) {
        if (!event.optBoolean("timeConfirmed")) { editTime(event); return }
        val selected = recorder.registeredDevices.value.firstOrNull { it.isSelected }
        val currentId = selected?.id ?: "session_${recorder.targetIdentity.value.epoch}"
        if (recorder.connectionStatus.value != ConnectionStatus.CONNECTED || event.getString("deviceId") != currentId) {
            Toast.makeText(this, "請先連線此事件的記錄器：${event.getString("deviceName")}", Toast.LENGTH_LONG).show(); return
        }
        AlertDialog.Builder(this).setTitle("讀取記錄器影片")
            .setMessage("接下來會暫停錄影並讀取相簿。請在停車後操作。")
            .setNegativeButton("取消", null).setPositiveButton("繼續") { _, _ ->
                work = lifecycleScope.launch {
                    val progress = text("正在尋找事件影片…")
                    try {
                        recorder.enterRemoteAlbumBrowsing().getOrThrow()
                        val media = try { recorder.fetchRemoteFileList().getOrThrow() }
                            finally { withContext(NonCancellable) { recorder.exitRemoteAlbumBrowsing().getOrThrow() } }
                        check((recorder.registeredDevices.value.firstOrNull { it.isSelected }?.id ?: "session_${recorder.targetIdentity.value.epoch}") == event.getString("deviceId")) { "記錄器已切換，請重新操作" }
                        val candidates = MarkedEvents.candidates(media, event.getString("deviceId"), event.getLong("recorderTime"))
                        if (candidates.isEmpty()) { progress.text = "找不到符合時間的影片；可能尚未寫入、已覆寫或時間不同，請核對事件時間。"; return@launch }
                        progress.text = "找到 ${candidates.size} 個候選影片，請核對。"
                        val checks = BooleanArray(candidates.size) { true }
                        AlertDialog.Builder(this@MarkedEventsActivity).setTitle("確認事件前後影片")
                            .setMultiChoiceItems(candidates.map { "${it.fileName}\n${format.format(Date(it.timestampMillis))}${if (it.durationSeconds <= 0) "・長度未知，請核對" else "・${it.durationSeconds}秒"}" }.toTypedArray(), checks) { _, index, value -> checks[index] = value }
                            .setNegativeButton("取消", null).setPositiveButton("下載所選影片") { _, _ -> download(event, candidates.filterIndexed { i, _ -> checks[i] }) }.show()
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (error: Exception) { progress.text = "讀取失敗：${error.message}" }
                }
            }.show()
    }
    private fun download(event: JSONObject, files: List<MediaItem>) {
        if (files.isEmpty()) return
        val latest = events.get(event.getString("id")) ?: return
        latest.put("files", JSONArray(files.map { MarkedEvents.media(it) })); events.save(latest)
        work = lifecycleScope.launch {
            val status = text("下載事件影片中，請保持記錄器連線；可在下載頁查看進度。")
            try {
                val jobs = files.filter { recorder.getLocalMediaFile(it) == null }.map { recorder.startPermanentDownload(it) }
                jobs.joinAll()
                render()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { status.text = "下載未完成：${error.message}，可從下載頁重試。" }
        }
    }
}

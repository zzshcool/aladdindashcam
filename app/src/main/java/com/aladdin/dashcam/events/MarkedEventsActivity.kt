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
    private lateinit var section: LinearLayout
    private lateinit var scroll: ScrollView
    private var scrollPosition = 0
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { isLenient = false }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        rows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, com.aladdin.dashcam.R.color.bg_dark))
        }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, com.aladdin.dashcam.R.color.bg_dark))
            addView(rows)
        }
        setContentView(scroll)
        scrollPosition = state?.getInt("scroll") ?: 0
        AppAppearance.applyContentInsets(rows, 16, 8, 16, 24)
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putInt("scroll", scroll.scrollY); super.onSaveInstanceState(outState) }
    override fun onPause() { scrollPosition = scroll.scrollY; super.onPause() }
    override fun onResume() { super.onResume(); render(); scroll.post { scroll.scrollTo(0, scrollPosition) } }
    private fun text(value: String, secondary: Boolean = false, sizeSp: Float = 14f) =
        UiKit.bodyText(this, value, secondary = secondary, sizeSp = sizeSp).apply {
            setPadding(0, UiKit.dp(context, 4), 0, UiKit.dp(context, 4))
            section.addView(this)
        }
    private fun render() {
        rows.removeAllViews()
        section = rows
        rows.addView(UiKit.topBar(this, "事件中心", "停車後下載片段與製作檢舉資料") { finish() })

        val (tipCard, tipBox) = UiKit.card(this, paddingDp = 14, topMarginDp = 6)
        tipBox.addView(UiKit.bodyText(
            this,
            "標記不等於已備份。請在記憶卡循環覆寫前保存影片；預設尋找事件前後各 30 秒，跨檔會一起列出。",
            secondary = true,
            sizeSp = 13f
        ))
        rows.addView(tipCard)

        val list = events.list()
        if (list.isEmpty()) {
            val (emptyCard, emptyBox) = UiKit.card(this, paddingDp = 24, topMarginDp = 12)
            emptyBox.addView(UiKit.bodyText(this, "尚無事件標記", secondary = false, sizeSp = 16f).apply {
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
            })
            emptyBox.addView(UiKit.bodyText(this, "在座艙或測速浮窗按下「標記事件」，停車後回到這裡處理。", secondary = true, sizeSp = 13f).apply {
                gravity = android.view.Gravity.CENTER
                setPadding(0, UiKit.dp(context, 6), 0, 0)
            })
            rows.addView(emptyCard)
        }
        for (event in list) {
            val files = MarkedEvents.files(event)
            val saved = files.count { recorder.getLocalMediaFile(it) != null }
            val local = files.firstNotNullOfOrNull { recorder.getLocalMediaFile(it) }
            val drafts = getSharedPreferences("report_drafts", 0)
            val hasDraft = drafts.all.keys.any { it.endsWith("::event:${event.getString("id")}") }
            val stageDone = files.isNotEmpty() && saved == files.size
            val (card, box) = UiKit.card(this, paddingDp = 16, topMarginDp = 12, highlighted = !stageDone || hasDraft)
            section = box
            rows.addView(card)

            val stageText = when {
                !event.optBoolean("timeConfirmed") -> "1 / 4 · 待確認時間"
                files.isEmpty() -> "2 / 4 · 待尋找影片"
                saved != files.size -> "2 / 4 · 影片未完整保存（$saved/${files.size}）"
                hasDraft -> "4 / 4 · 已建立草稿"
                else -> "3 / 4 · 影片已保存，可製作檢舉資料"
            }
            val stagePillBg = when {
                hasDraft -> com.aladdin.dashcam.R.color.cockpit_success_bg
                stageDone -> com.aladdin.dashcam.R.color.accent_blue_subtle
                else -> com.aladdin.dashcam.R.color.surface_elevated
            }
            val stagePillFg = when {
                hasDraft -> com.aladdin.dashcam.R.color.white
                stageDone -> com.aladdin.dashcam.R.color.accent_blue
                else -> com.aladdin.dashcam.R.color.text_secondary
            }
            section.addView(UiKit.pill(this, stageText, stagePillBg, stagePillFg).apply {
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = UiKit.dp(context, 10) }
            })

            if (local != null) {
                val image = ImageView(this).apply { contentDescription = "事件影片預覽"; scaleType = ImageView.ScaleType.CENTER_CROP }
                section.addView(image, LinearLayout.LayoutParams(-1, UiKit.dp(this, 148)).apply { bottomMargin = UiKit.dp(this@MarkedEventsActivity, 10) })
                lifecycleScope.launch {
                    delay(100)
                    while (image.isAttachedToWindow && !image.getGlobalVisibleRect(android.graphics.Rect())) delay(200)
                    if (!image.isAttachedToWindow) return@launch
                    val bitmap = withContext(Dispatchers.IO) {
                        val retriever = android.media.MediaMetadataRetriever()
                        try { retriever.setDataSource(local.absolutePath); retriever.getScaledFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 270) }
                        catch (_: Exception) { null } finally { retriever.release() }
                    }
                    if (image.isAttachedToWindow) image.setImageBitmap(bitmap) else bitmap?.recycle()
                }
            }

            text("${format.format(Date(event.getLong("eventTime")))} · ${event.getString("deviceName")}", secondary = false, sizeSp = 15f).apply {
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            text(
                if (event.has("lat")) "標記位置：${String.format(Locale.US, "%.5f, %.5f", event.getDouble("lat"), event.getDouble("lon"))}"
                else "按下標記時無有效 GPS",
                secondary = true,
                sizeSp = 13f
            )
            if (files.size > 1) text("共 ${files.size} 段影片・逐段製作證據", secondary = true, sizeSp = 13f)
            if (event.has("recordingConfirmed") && !event.optBoolean("recordingConfirmed")) {
                text("標記時未確認記錄器錄影；這筆僅保存手機事件時間。", secondary = true, sizeSp = 12f)
            }

            if (files.isEmpty() || saved != files.size) {
                section.addView(UiKit.primaryButton(this, "繼續處理 · ${if (event.optBoolean("timeConfirmed")) "尋找並下載影片" else "確認時間"}") {
                    if (work?.isActive == true) Toast.makeText(this, "正在處理，請稍候", Toast.LENGTH_SHORT).show()
                    else chooseFiles(event)
                })
            }
            for (item in files) {
                val file = recorder.getLocalMediaFile(item)
                if (file != null) section.addView(UiKit.primaryButton(this, "製作檢舉資料 · ${item.fileName}") {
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
                })
            }
            section.addView(UiKit.secondaryButton(this, "更多 · 時間與刪除") {
                AlertDialog.Builder(this).setItems(arrayOf("確認／調整事件時間", "刪除此標記")) { _, action ->
                    if (action == 0) editTime(event) else confirmDelete(event)
                }.show()
            })
        }
        section = rows
    }
    private fun confirmDelete(event: JSONObject) {
        if (work?.isActive == true) { Toast.makeText(this, "處理中，請稍後刪除", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setMessage("只刪除標記，已下載影片與草稿仍保留。")
            .setPositiveButton("刪除") { _, _ -> events.remove(event.getString("id")); render() }
            .setNegativeButton("取消", null).show()
    }
    private fun editTime(event: JSONObject, continueDownload: Boolean = false) {
        if (work?.isActive == true) { Toast.makeText(this, "處理中，請稍後修改時間", Toast.LENGTH_SHORT).show(); return }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 0, 32, 0) }
        fun field(label: String, value: String): EditText {
            body.addView(TextView(this).apply { text = label })
            return EditText(this).apply { setText(value); body.addView(this) }
        }
        textForDialog(body, "先比對事件畫面；可前後微調秒數。進階設定才需輸入完整日期時間。")
        val realTime = field("事件實際時間（手機時間）", format.format(Date(event.getLong("eventTime"))))
        val deviceTime = field("對應記錄器畫面時間（含直播延遲修正）", format.format(Date(event.getLong("recorderTime"))))
        val times = listOf(realTime, deviceTime)
        val timeLabels = listOf(body.getChildAt(1), body.getChildAt(3))
        timeLabels.forEach { it.visibility = android.view.View.GONE }
        times.forEach { it.visibility = android.view.View.GONE }
        val summary = TextView(this).apply { text = "事件：${realTime.text}\n記錄器：${deviceTime.text}" }; body.addView(summary)
        val adjustments = LinearLayout(this)
        listOf(-10, -1, 1, 10).forEach { seconds ->
            adjustments.addView(Button(this).apply {
                text = "${if (seconds > 0) "+" else ""}${seconds}秒"
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setOnClickListener {
                    times.forEach { input -> runCatching { format.parse(input.text.toString()) }.getOrNull()?.let { input.setText(format.format(Date(it.time + seconds * 1000))) } }
                    summary.text = "事件：${realTime.text}\n記錄器：${deviceTime.text}"
                }
            })
        }
        body.addView(adjustments)
        body.addView(Button(this).apply { text = "進階 · 分別調整日期與記錄器時間"; setOnClickListener { times.forEach { it.visibility = android.view.View.VISIBLE }; timeLabels.forEach { it.visibility = android.view.View.VISIBLE } } })
        body.addView(TextView(this).apply { text = "格式 yyyy-MM-dd HH:mm:ss。比對影片浮水印修正時間；不知道差異時可先保留建議值，再核對候選影片。" })
        val dialog = AlertDialog.Builder(this).setTitle("確認時間").setView(ScrollView(this).apply { addView(body) }).setPositiveButton(if (continueDownload) "確認並尋找影片" else "確認", null).setNegativeButton("取消", null).create()
        dialog.setOnShowListener { dialog.getButton(-1).setOnClickListener {
            fun parse(input: EditText): Long? { val p = java.text.ParsePosition(0); return format.parse(input.text.toString(), p)?.time?.takeIf { p.index == input.text.length } }
            val real = parse(realTime); val device = parse(deviceTime)
            if (real == null || device == null) { realTime.error = "請填完整有效時間"; return@setOnClickListener }
            if (work?.isActive == true) { Toast.makeText(this, "下載處理中，請稍後修改", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            if (event.getLong("recorderTime") != device) event.remove("files")
            event.put("eventTime", real).put("recorderTime", device).put("timeConfirmed", true)
                .put("clockOffsetMs", device - real)
            events.save(event); dialog.dismiss(); render()
            if (continueDownload) chooseFiles(event)
        } }; dialog.show()
    }
    private fun textForDialog(body: LinearLayout, value: String) { body.addView(TextView(this).apply { text = value }) }
    private fun chooseFiles(event: JSONObject) {
        if (!event.optBoolean("timeConfirmed")) { editTime(event, continueDownload = true); return }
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

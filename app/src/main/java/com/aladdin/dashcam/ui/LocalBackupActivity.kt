package com.aladdin.dashcam.ui

import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.aladdin.dashcam.R
import com.aladdin.dashcam.backup.LocalBackup
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.*
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocalBackupActivity : AppCompatActivity() {
    private lateinit var export: MaterialButton
    private lateinit var restore: MaterialButton
    private lateinit var status: TextView
    private var pendingExport: File? = null
    private var preview: LocalBackup.Preview? = null
    private var confirmation: AlertDialog? = null
    private val createDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val file = pendingExport
        pendingExport = null
        if (uri == null || file == null) {
            file?.delete(); busy(false); status.setText(R.string.backup_cancelled)
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    requireNotNull(contentResolver.openOutputStream(uri, "w")).use { out -> file.inputStream().use { it.copyTo(out) } }
                }
                status.setText(R.string.backup_export_done)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { fail(error, R.string.backup_export_failed) }
            finally { file.delete(); busy(false) }
        }
    }
    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        busy(true)
        lifecycleScope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    requireNotNull(contentResolver.openInputStream(uri)).use { LocalBackup.inspect(this@LocalBackupActivity, it) }
                }
                preview?.discard(); preview = data
                confirm(data)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { fail(error, R.string.backup_invalid) }
            finally { busy(false) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingExport = savedInstanceState?.getString("export_file")?.let { File(it) }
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

        rows.addView(UiKit.topBar(this, getString(R.string.backup_title), "騎乘與保養紀錄匯出還原") { finish() })

        val (card, box) = UiKit.card(this, paddingDp = 16, topMarginDp = 8)
        box.addView(UiKit.bodyText(this, getString(R.string.backup_description), secondary = true, sizeSp = 14f))
        export = UiKit.primaryButton(this, getString(R.string.backup_export), minHeightDp = 52) {
            busy(true)
            lifecycleScope.launch {
                try {
                    val file = withContext(Dispatchers.IO) { LocalBackup.export(this@LocalBackupActivity) }
                    pendingExport = file
                    val date = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                    createDocument.launch("AladdinDashCam-$date.zip")
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) { busy(false); fail(error, R.string.backup_export_failed) }
            }
        }
        restore = UiKit.secondaryButton(this, getString(R.string.backup_import), minHeightDp = 50) {
            openDocument.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed"))
        }
        box.addView(export)
        box.addView(restore)
        status = UiKit.bodyText(this, "", secondary = true, sizeSp = 13f).apply {
            setPadding(0, UiKit.dp(context, 12), 0, 0)
        }
        box.addView(status)
        rows.addView(card)

        busy(pendingExport != null)
    }

    private fun busy(value: Boolean) {
        export.isEnabled = !value; restore.isEnabled = !value
        export.alpha = if (value) 0.45f else 1f
        restore.alpha = if (value) 0.45f else 1f
        if (value) status.setText(R.string.backup_working)
    }

    private fun confirm(data: LocalBackup.Preview) {
        val settings = CheckBox(this).apply { setText(R.string.backup_restore_settings); isChecked = true }
        var started = false
        confirmation = AlertDialog.Builder(this).setTitle(R.string.backup_import)
            .setMessage(getString(R.string.backup_preview,
                DateFormat.getDateTimeInstance().format(Date(data.createdAt)), data.records.size, data.rides.size, data.plates.size))
            .setView(settings).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.backup_merge) { _, _ ->
                started = true; preview = null; busy(true)
                lifecycleScope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) { LocalBackup.mergeImport(this@LocalBackupActivity, data) }
                        status.text = getString(R.string.backup_import_done, result.maintenance, result.rides, result.skipped, result.plates)
                        Toast.makeText(this@LocalBackupActivity, status.text, Toast.LENGTH_LONG).show()
                        if (settings.isChecked) LocalBackup.applyPreferences(this@LocalBackupActivity, data.settings)
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (error: Exception) { fail(error, R.string.backup_import_failed) }
                    finally { data.discard(); busy(false) }
                }
            }.create().also { dialog ->
                dialog.setOnDismissListener {
                    if (!started) { data.discard(); preview = null; status.setText(R.string.backup_cancelled) }
                }
                dialog.show()
            }
    }

    private fun fail(error: Exception, message: Int) {
        android.util.Log.e("LocalBackup", "Local backup operation failed", error)
        status.setText(if (error.message == "ride_active") R.string.backup_ride_active else message)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("export_file", pendingExport?.absolutePath)
    }

    override fun onDestroy() {
        confirmation?.dismiss(); preview?.discard()
        if (isFinishing) pendingExport?.delete()
        super.onDestroy()
    }
}

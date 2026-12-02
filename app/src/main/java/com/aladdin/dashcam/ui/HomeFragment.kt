package com.aladdin.dashcam.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aladdin.dashcam.R
import com.aladdin.dashcam.databinding.FragmentHomeBinding
import com.aladdin.dashcam.events.MarkedEvents
import com.aladdin.dashcam.events.MarkedEventsActivity
import com.aladdin.dashcam.model.ConnectionStatus
import com.aladdin.dashcam.model.RecordingStatus
import com.aladdin.dashcam.speedcamera.SpeedCameraActivity
import com.aladdin.dashcam.speedcamera.SpeedCameraService
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DashCamViewModel by lazy { (requireActivity().application as com.aladdin.dashcam.AladdinApp).recorder }
    private var togglingRecording = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        setupClickListeners()
        observeDashboardState()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(SpeedCameraService.running, SpeedCameraService.status) { running, status ->
                    running to status
                }.collect { (running, status) ->
                    binding.tvHomeSpeedCameraStatus.text = status
                    binding.tvHomeSpeedCameraBadge.text = if (running) "運作中" else "待命"
                    val bgColor = ContextCompat.getColor(
                        requireContext(),
                        if (running) R.color.cockpit_success_bg else R.color.surface_elevated
                    )
                    val txtColor = ContextCompat.getColor(
                        requireContext(),
                        if (running) R.color.white else R.color.text_secondary
                    )
                    binding.tvHomeSpeedCameraBadge.background = GradientDrawable().apply {
                        setColor(bgColor)
                        cornerRadius = UiKit.dp(requireContext(), 999).toFloat()
                    }
                    binding.tvHomeSpeedCameraBadge.setTextColor(txtColor)
                    binding.btnHomeSpeedCamera.strokeColor = ContextCompat.getColor(
                        requireContext(),
                        if (running) R.color.card_stroke_focused else R.color.border_subtle
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val events = MarkedEvents(requireContext()).list()
        val count = events.size
        binding.tvHomeMarkedEventsCount.text = "$count 筆"
        binding.tvHomeMarkedEventsSub.text = events.firstOrNull()?.let {
            "最近：" + SimpleDateFormat("MM/dd HH:mm", Locale.TAIWAN).format(Date(it.optLong("eventTime")))
        } ?: "停車後整理標記片段與證據"
        val hasEvents = count > 0
        binding.btnHomeMarkedEvents.strokeColor = ContextCompat.getColor(
            requireContext(),
            if (hasEvents) R.color.card_stroke_focused else R.color.border_subtle
        )
        binding.tvHomeMarkedEventsCount.background = GradientDrawable().apply {
            setColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (hasEvents) R.color.accent_blue_subtle else R.color.surface_elevated
                )
            )
            cornerRadius = UiKit.dp(requireContext(), 999).toFloat()
        }
        binding.tvHomeMarkedEventsCount.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (hasEvents) R.color.accent_blue else R.color.text_secondary
            )
        )
    }

    private fun setupClickListeners() {
        binding.btnHomeMarkedEvents.setOnClickListener {
            startActivity(Intent(requireContext(), MarkedEventsActivity::class.java))
        }
        binding.btnHomeSpeedCamera.setOnClickListener {
            startActivity(Intent(requireContext(), SpeedCameraActivity::class.java))
        }
        binding.btnManageRecorders.setOnClickListener {
            (activity as? MainActivity)?.showMyDashCamDialog()
        }
        binding.btnAddRecorder.setOnClickListener {
            (activity as? MainActivity)?.promptAddDevice()
        }
        binding.btnHomeMap.setOnClickListener {
            (activity as? MainActivity)?.openLive(R.id.btn_mode_split)
        }
        binding.btnHomeRides.setOnClickListener {
            startActivity(Intent(requireContext(), RideHistoryActivity::class.java))
        }
        binding.btnHomeMaintenance.setOnClickListener {
            startActivity(Intent(requireContext(), MaintenanceActivity::class.java))
        }
        binding.btnHomeBackup.setOnClickListener {
            startActivity(Intent(requireContext(), LocalBackupActivity::class.java))
        }
        binding.btnHomeRain.setOnClickListener {
            startActivity(Intent(requireContext(), RainModeActivity::class.java))
        }
        binding.btnHomeConnect.setOnClickListener {
            if (viewModel.connectionStatus.value == ConnectionStatus.CONNECTED) {
                (activity as? MainActivity)?.openLive(UiKit.lastLiveModeId(requireContext()))
            } else {
                startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
        }
        binding.btnHomeSecondaryAction.setOnClickListener {
            if (viewModel.connectionStatus.value == ConnectionStatus.CONNECTED) {
                toggleRecordingFromHome()
            } else {
                (activity as? MainActivity)?.openLive(UiKit.lastLiveModeId(requireContext()))
            }
        }
    }

    private fun toggleRecordingFromHome() {
        if (togglingRecording) return
        val isRecording = viewModel.deviceStatus.value.recordingStatus == RecordingStatus.RECORDING
        val targetDesired = !isRecording
        togglingRecording = true
        binding.btnHomeSecondaryAction.isEnabled = false
        binding.btnHomeSecondaryAction.text = if (isRecording) getString(R.string.btn_stopping_recording) else getString(R.string.btn_starting_recording)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val ok = viewModel.ensureRecording(targetDesired)
                if (!ok && isAdded) {
                    Toast.makeText(
                        requireContext(),
                        if (isRecording) getString(R.string.live_recording_did_not_stop_or_the) else getString(R.string.live_recording_did_not_start),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                togglingRecording = false
                if (_binding != null) {
                    binding.btnHomeSecondaryAction.isEnabled = true
                    renderHeroButtons(
                        viewModel.connectionStatus.value == ConnectionStatus.CONNECTED,
                        viewModel.recordingTimerDisplay.value
                    )
                }
            }
        }
    }

    private fun renderHeroButtons(isConnected: Boolean, timer: RecordingTimerDisplay) {
        if (_binding == null) return
        val ctx = requireContext()
        if (isConnected) {
            binding.btnHomeConnect.text = "進入座艙"
            val isRec = timer.status == RecordingStatus.RECORDING
            binding.btnHomeSecondaryAction.text = when {
                togglingRecording -> binding.btnHomeSecondaryAction.text
                isRec -> "停止錄影"
                else -> "開始錄影"
            }
            binding.btnHomeSecondaryAction.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(ctx, if (isRec) R.color.cockpit_rec_bg else R.color.cockpit_success_bg)
            )
            binding.btnHomeSecondaryAction.setTextColor(ContextCompat.getColor(ctx, R.color.white))
            binding.btnHomeSecondaryAction.strokeWidth = 0

            val seconds = timer.displaySeconds.coerceAtLeast(0L)
            val recBadgeText = when (timer.status) {
                RecordingStatus.RECORDING -> String.format(Locale.US, "REC %02d:%02d", seconds / 60, seconds % 60)
                RecordingStatus.STOPPED -> "未錄影"
                RecordingStatus.UNKNOWN -> "待確認"
            }
            val badgeBg = when (timer.status) {
                RecordingStatus.RECORDING -> R.color.cockpit_rec_bg
                RecordingStatus.STOPPED -> R.color.cockpit_idle_bg
                RecordingStatus.UNKNOWN -> R.color.surface_elevated
            }
            val badgeFg = when (timer.status) {
                RecordingStatus.RECORDING -> R.color.white
                RecordingStatus.STOPPED -> R.color.cockpit_idle_text
                RecordingStatus.UNKNOWN -> R.color.text_secondary
            }
            binding.tvHomeRecBadge.text = recBadgeText
            binding.tvHomeRecBadge.background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(ctx, badgeBg))
                cornerRadius = UiKit.dp(ctx, 999).toFloat()
            }
            binding.tvHomeRecBadge.setTextColor(ContextCompat.getColor(ctx, badgeFg))
        } else {
            binding.btnHomeConnect.text = "連接 Wi-Fi"
            binding.btnHomeSecondaryAction.text = "離線座艙"
            binding.btnHomeSecondaryAction.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.surface_elevated)
            )
            binding.btnHomeSecondaryAction.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            binding.btnHomeSecondaryAction.strokeWidth = UiKit.dp(ctx, 1)

            val conn = viewModel.connectionStatus.value
            binding.tvHomeRecBadge.text = when (conn) {
                ConnectionStatus.CONNECTING -> "連線中"
                ConnectionStatus.STREAM_INTERRUPTED -> "中斷"
                else -> "離線"
            }
            binding.tvHomeRecBadge.background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(ctx, R.color.surface_elevated))
                cornerRadius = UiKit.dp(ctx, 999).toFloat()
            }
            binding.tvHomeRecBadge.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (conn == ConnectionStatus.CONNECTING) R.color.warning_yellow else R.color.text_secondary
                )
            )
        }
    }

    private fun observeDashboardState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    viewModel.registeredDevices,
                    viewModel.connectionStatus,
                    viewModel.recordingTimerDisplay
                ) { devices, status, timer ->
                    Triple(devices.firstOrNull { it.isSelected } ?: devices.firstOrNull(), status, timer)
                }.collect { (device, status, timer) ->
                    val isConnected = status == ConnectionStatus.CONNECTED && device != null
                    binding.layoutEmptyGuidance.visibility = if (device == null) View.VISIBLE else View.GONE
                    binding.tvHomeDevice.text = device?.name ?: getString(R.string.home_device_none)
                    binding.tvHomeConnection.text = when {
                        isConnected -> getString(R.string.home_connected_recorder_ready)
                        status == ConnectionStatus.CONNECTING -> getString(R.string.device_status_connecting)
                        status == ConnectionStatus.STREAM_INTERRUPTED -> getString(R.string.device_status_stream_interrupted)
                        device == null -> getString(R.string.home_device_none_desc)
                        else -> getString(R.string.home_offline_check_recorder_wi_fi)
                    }
                    binding.tvHomeConnection.setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            if (isConnected) R.color.status_green else R.color.text_secondary
                        )
                    )
                    binding.cardHomeDevice.strokeColor = ContextCompat.getColor(
                        requireContext(),
                        if (isConnected) R.color.card_stroke_focused else R.color.border_subtle
                    )
                    renderHeroButtons(isConnected, timer)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    viewModel.deviceStatus,
                    viewModel.storageEstimate,
                    viewModel.connectionStatus
                ) { devStatus, storageEst, connStatus ->
                    Triple(devStatus, storageEst, connStatus)
                }.collect { (devStatus, storageEst, connStatus) ->
                    val isConnected = connStatus == ConnectionStatus.CONNECTED
                    binding.layoutDeviceTelemetry.visibility = View.VISIBLE
                    if (isConnected) {
                        val batteryText = if (devStatus.isCharging) {
                            "${getString(R.string.battery_charging_prefix)}${devStatus.batteryLevel}/4"
                        } else {
                            getString(R.string.home_battery_s, devStatus.batteryLevel)
                        }
                        binding.tvHomeBattery.text = batteryText
                        val batteryDrawable = if (devStatus.isCharging) {
                            when (devStatus.batteryLevel) {
                                4 -> R.drawable.ic_battery_charging_4
                                3 -> R.drawable.ic_battery_charging_3
                                2 -> R.drawable.ic_battery_charging_2
                                1 -> R.drawable.ic_battery_charging_1
                                else -> R.drawable.ic_battery_charging_0
                            }
                        } else {
                            when (devStatus.batteryLevel) {
                                4 -> R.drawable.ic_battery_4
                                3 -> R.drawable.ic_battery_3
                                2 -> R.drawable.ic_battery_2
                                1 -> R.drawable.ic_battery_1
                                else -> R.drawable.ic_battery_0
                            }
                        }
                        binding.ivTelemetryBattery.setImageResource(batteryDrawable)
                        binding.tvHomeBattery.contentDescription = if (devStatus.isCharging) {
                            getString(R.string.home_s_s_bars, getString(R.string.battery_cd_charging_prefix), devStatus.batteryLevel)
                        } else {
                            getString(R.string.home_battery_s_bars, devStatus.batteryLevel)
                        }

                        val mins = storageEst.minutesUntilOverwrite
                        val capacity = if (storageEst.freeBytes >= 0 && storageEst.totalBytes > 0) {
                            val freeGb = storageEst.freeBytes / (1024.0 * 1024.0 * 1024.0)
                            val totalGb = storageEst.totalBytes / (1024.0 * 1024.0 * 1024.0)
                            String.format(Locale.US, getString(R.string.home_free_f_f_gb), freeGb, totalGb)
                        } else {
                            storageEst.statusText
                        }
                        val estimate = if (mins >= 0) "\n${getString(R.string.sd_remaining_format, mins.toInt())}" else ""
                        binding.tvHomeSd.text = "SD：$capacity$estimate"
                    } else {
                        binding.tvHomeBattery.text = getString(R.string.home_battery_unknown)
                        binding.ivTelemetryBattery.setImageResource(R.drawable.ic_battery_unknown)
                        binding.tvHomeSd.text = getString(R.string.home_sd_offline)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

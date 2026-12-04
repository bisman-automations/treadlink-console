package com.bismanautomations.treadlink.console

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.bismanautomations.treadlink.console.HaProtocol.PairResult

/** Pairing with Home Assistant, and what is being sent. */
class MainActivity : Activity() {
    private lateinit var settings: Settings
    private lateinit var discovery: HaDiscovery
    private val main = Handler(Looper.getMainLooper())
    private val found = LinkedHashMap<String, HaServer>()

    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var storageWarning: TextView
    private lateinit var pairSection: View
    private lateinit var pairedSection: View
    private lateinit var pairedTo: TextView
    private lateinit var servers: LinearLayout
    private lateinit var searching: TextView
    private lateinit var url: EditText
    private lateinit var code: EditText
    private lateinit var name: EditText
    private lateinit var pairButton: Button
    private lateinit var pairMessage: TextView
    private lateinit var controlSection: View
    private lateinit var controlEnable: Switch
    private lateinit var shizukuStatus: TextView
    private lateinit var shizukuGrant: Button
    private lateinit var overlayStatus: TextView
    private lateinit var overlayGrant: Button
    private lateinit var calibrateStatus: TextView

    private val refresh = object : Runnable {
        override fun run() {
            showStatus()
            if (settings.isPaired) updateControlUi()
            main.postDelayed(this, 1_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)

        status = findViewById(R.id.status)
        details = findViewById(R.id.details)
        storageWarning = findViewById(R.id.storage_warning)
        pairSection = findViewById(R.id.pair_section)
        pairedSection = findViewById(R.id.paired_section)
        pairedTo = findViewById(R.id.paired_to)
        servers = findViewById(R.id.servers)
        searching = findViewById(R.id.searching)
        url = findViewById(R.id.url)
        code = findViewById(R.id.code)
        name = findViewById(R.id.name)
        pairButton = findViewById(R.id.pair)
        pairMessage = findViewById(R.id.pair_message)
        controlSection = findViewById(R.id.control_section)
        controlEnable = findViewById(R.id.control_enable)
        shizukuStatus = findViewById(R.id.shizuku_status)
        shizukuGrant = findViewById(R.id.shizuku_grant)
        overlayStatus = findViewById(R.id.overlay_status)
        overlayGrant = findViewById(R.id.overlay_grant)
        calibrateStatus = findViewById(R.id.calibrate_status)
        findViewById<TextView>(R.id.version).text = getString(R.string.version, BuildConfig.VERSION_NAME)

        name.setText(settings.name)
        pairButton.setOnClickListener { pair() }
        findViewById<Button>(R.id.unpair).setOnClickListener { unpair() }
        controlEnable.setOnClickListener { onControlToggled(controlEnable.isChecked) }
        shizukuGrant.setOnClickListener { ShizukuShell.requestPermission() }
        overlayGrant.setOnClickListener { requestOverlayPermission() }
        ShizukuShell.addPermissionListener { runOnUiThread { updateControlUi() } }
        discovery = HaDiscovery(this, ::onFound)

        askForPermissions()
        if (settings.isPaired) TreadLinkService.start(this)
    }

    override fun onResume() {
        super.onResume()
        showSections()
        main.post(refresh)
    }

    override fun onPause() {
        main.removeCallbacks(refresh)
        discovery.stop()
        super.onPause()
    }

    private fun askForPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.R &&
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        }
    }

    private fun canReadStorage(): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Environment.isExternalStorageManager()
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        else -> true
    }

    private fun showSections() {
        val paired = settings.isPaired
        pairSection.visibility = if (paired) View.GONE else View.VISIBLE
        pairedSection.visibility = if (paired) View.VISIBLE else View.GONE
        controlSection.visibility = if (paired) View.VISIBLE else View.GONE
        pairedTo.text = getString(R.string.paired_to, settings.baseUrl.orEmpty())
        if (paired) updateControlUi()
        if (paired) discovery.stop() else discovery.start()
    }

    private fun onControlToggled(enabled: Boolean) {
        settings.overlayEnabled = enabled
        if (enabled && !canDrawOverlays()) requestOverlayPermission()
        // Restart the service so it shows or hides the panel and updates the
        // notification's Calibrate action.
        if (settings.isPaired) {
            TreadLinkService.stop(this)
            TreadLinkService.start(this)
        }
        updateControlUi()
    }

    private fun canDrawOverlays(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || android.provider.Settings.canDrawOverlays(this)

    private fun requestOverlayPermission() {
        if (canDrawOverlays()) return
        startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName"),
            ),
        )
    }

    private fun updateControlUi() {
        controlEnable.isChecked = settings.overlayEnabled
        when (ShizukuShell.availability()) {
            ShizukuShell.Availability.READY -> {
                shizukuStatus.setText(R.string.shizuku_ready)
                shizukuGrant.visibility = View.GONE
            }
            ShizukuShell.Availability.NEEDS_PERMISSION -> {
                shizukuStatus.setText(R.string.shizuku_needs_permission)
                shizukuGrant.visibility = View.VISIBLE
            }
            ShizukuShell.Availability.NO_SHIZUKU -> {
                shizukuStatus.setText(R.string.shizuku_missing)
                shizukuGrant.visibility = View.GONE
            }
        }
        val overlayOk = canDrawOverlays()
        overlayStatus.setText(if (overlayOk) R.string.overlay_permission_ok else R.string.overlay_permission_needed)
        overlayGrant.visibility = if (overlayOk) View.GONE else View.VISIBLE
        calibrateStatus.setText(
            if (settings.isCalibrated) R.string.calibrate_status_done else R.string.calibrate_status_missing,
        )
    }

    private fun showStatus() {
        storageWarning.visibility = if (canReadStorage()) View.GONE else View.VISIBLE
        val readings = Status.readings
        status.text = when {
            !settings.isPaired -> getString(R.string.status_not_paired)
            !Status.running -> getString(R.string.status_stopped)
            Status.lastResult == HaProtocol.SendResult.NOT_PAIRED -> getString(R.string.status_unknown_to_ha)
            Status.lastResult == HaProtocol.SendResult.FAILED -> getString(R.string.status_cant_reach)
            Status.lastResult == HaProtocol.SendResult.OK -> getString(R.string.status_sending)
            else -> getString(R.string.status_starting)
        }
        val lines = ArrayList<String>()
        lines += Status.logFile?.let { getString(R.string.log_file, it) } ?: getString(R.string.no_log)
        Status.readError?.let { lines += getString(R.string.read_error, it) }
        readings[ReadingKind.SPEED]?.let { lines += getString(R.string.speed, it) }
        readings[ReadingKind.INCLINE]?.let { lines += getString(R.string.incline, it) }
        readings[ReadingKind.HEART_RATE]?.let { lines += getString(R.string.heart_rate, it) }
        readings[ReadingKind.WATTS]?.let { lines += getString(R.string.watts, it) }
        readings[ReadingKind.CADENCE]?.let { lines += getString(R.string.cadence, it) }
        readings[ReadingKind.RESISTANCE]?.let { lines += getString(R.string.resistance, it) }
        if (Status.lastSentAt > 0) {
            lines += getString(
                R.string.last_sent,
                DateUtils.getRelativeTimeSpanString(Status.lastSentAt, System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS),
            )
        }
        details.text = lines.joinToString("\n")
    }

    private fun onFound(server: HaServer) {
        if (found.put(server.url, server) != null) return
        searching.visibility = View.GONE
        if (url.text.isBlank()) url.setText(server.url)
        val button = Button(this).apply {
            text = getString(R.string.found_server, server.name, server.url)
            isAllCaps = false
            setOnClickListener { url.setText(server.url) }
        }
        servers.addView(button)
    }

    private fun pair() {
        val baseUrl = HaProtocol.normalizeUrl(url.text.toString())
        val typed = HaProtocol.normalizeCode(code.text.toString())
        val treadmillName = name.text.toString().trim().ifEmpty { "Treadmill" }
        if (baseUrl == null) {
            pairMessage.setText(R.string.error_url)
            return
        }
        if (typed.length != 6) {
            pairMessage.setText(R.string.error_code)
            return
        }
        settings.name = treadmillName
        pairButton.isEnabled = false
        pairMessage.setText(R.string.pairing)
        val consoleId = settings.consoleId
        Thread {
            val result = HaClient().pair(baseUrl, typed, consoleId, treadmillName)
            runOnUiThread { onPaired(baseUrl, result) }
        }.start()
    }

    private fun onPaired(baseUrl: String, result: PairResult) {
        if (isFinishing) return
        pairButton.isEnabled = true
        when (result) {
            is PairResult.Paired -> {
                settings.savePairing(baseUrl, result.webhookId)
                code.setText("")
                pairMessage.text = ""
                Status.lastResult = null
                TreadLinkService.start(this)
                showSections()
            }
            PairResult.WrongCode -> pairMessage.setText(R.string.error_wrong_code)
            PairResult.TooManyAttempts -> pairMessage.setText(R.string.error_too_many)
            PairResult.NotWaiting -> pairMessage.setText(R.string.error_not_waiting)
            is PairResult.Failed -> pairMessage.text = getString(R.string.error_failed, result.message)
        }
    }

    private fun unpair() {
        TreadLinkService.stop(this)
        settings.forgetPairing()
        Status.lastResult = null
        Status.lastSentAt = 0
        showSections()
    }
}

package com.bismanautomations.treadlink.console

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

/**
 * Follows the treadmill software's log and posts the latest values to Home Assistant. Runs in
 * the foreground so Android keeps it alive. Only reads: it never writes to
 * the treadmill software's files or sends anything to the treadmill.
 */
class TreadLinkService : Service() {
    @Volatile private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        val settings = Settings(this)
        if (!settings.isPaired) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_CALIBRATE) {
            captureForCalibration()
            return START_STICKY
        }
        if (worker == null) {
            worker = Thread({ work(settings) }, "TreadLink").also { it.start() }
        }
        return START_STICKY
    }

    /**
     * Grabs the treadmill's screen for calibration and opens [CalibrationActivity].
     * Triggered from the notification so the treadmill app is what's showing, not us.
     */
    private fun captureForCalibration() {
        Thread {
            // Let the notification shade finish closing so we capture the treadmill.
            try {
                Thread.sleep(600)
            } catch (e: InterruptedException) {
                return@Thread
            }
            val target = File(getExternalFilesDir(null), "cal.png")
            val ok = ShizukuShell.run(this, ShellCommands.screencap(target.absolutePath))
            CalibrationActivity.launch(this, if (ok) target.absolutePath else null)
        }.start()
    }

    override fun onDestroy() {
        worker?.interrupt()
        worker = null
        OverlayController.hide()
        Status.running = false
        super.onDestroy()
    }

    private fun startInForeground() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(open)
            .setOngoing(true)
        if (Settings(this).overlayEnabled) {
            val capture = PendingIntent.getService(
                this,
                1,
                Intent(this, TreadLinkService::class.java).setAction(ACTION_CALIBRATE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, getString(R.string.calibrate_action), capture)
        }
        val notification = builder.build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )
    }

    private fun work(settings: Settings) {
        val client = HaClient()
        val tailer = LogTailer()
        val state = ConsoleState()
        val policy = SendPolicy()
        var file: File? = null
        var nextSearch = 0L
        Status.running = true
        Status.readings = emptyMap()
        // Show the floating control panel if the user turned it on and granted the
        // overlay permission. It reads the live values from Status while shown.
        val canOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            android.provider.Settings.canDrawOverlays(this)
        if (settings.overlayEnabled && canOverlay) {
            OverlayController.show(this)
        }
        try {
            while (!Thread.currentThread().isInterrupted) {
                val now = SystemClock.elapsedRealtime()
                if (file == null || now >= nextSearch) {
                    // A new session can start a new log file.
                    file = LogFinder.find()
                    nextSearch = now + SEARCH_EVERY_MS
                    Status.logFile = file?.path
                }
                file?.let { log ->
                    try {
                        val starting = tailer.file != log
                        var changed = false
                        for (line in tailer.poll(log)) {
                            val reading = LogParser.parseLine(line) ?: continue
                            if (state.apply(reading)) changed = true
                        }
                        // An old log's last speed isn't the belt's speed now.
                        if (starting && System.currentTimeMillis() - log.lastModified() > STALE_LOG_MS) {
                            if (state.apply(Reading(ReadingKind.SPEED, 0.0))) changed = true
                        }
                        if (changed) {
                            policy.changed()
                            Status.readings = state.snapshot()
                        }
                        Status.readError = null
                    } catch (e: IOException) {
                        Log.w(TAG, "Can't read ${log.path}", e)
                        Status.readError = e.message ?: e.javaClass.simpleName
                        file = null
                    } catch (e: SecurityException) {
                        Status.readError = e.message ?: e.javaClass.simpleName
                        file = null
                    }
                }

                val baseUrl = settings.baseUrl
                val webhookId = settings.webhookId
                if (baseUrl == null || webhookId == null) break
                if (policy.shouldSend(now)) {
                    val body = HaProtocol.readingsBody(state.toJson(), BuildConfig.VERSION_NAME)
                    val result = client.send(baseUrl, webhookId, body)
                    Status.lastResult = result
                    if (result == HaProtocol.SendResult.OK) {
                        policy.sent(SystemClock.elapsedRealtime())
                        Status.lastSentAt = System.currentTimeMillis()
                    } else {
                        policy.failed(SystemClock.elapsedRealtime())
                    }
                }
                Thread.sleep(POLL_MS)
            }
        } catch (e: InterruptedException) {
            // Stopping.
        } finally {
            OverlayController.hide()
            Status.running = false
        }
        stopSelf()
    }

    companion object {
        private const val TAG = "TreadLink"
        private const val CHANNEL = "treadlink"
        const val ACTION_CALIBRATE = "com.bismanautomations.treadlink.console.CALIBRATE"
        private const val NOTIFICATION_ID = 1
        private const val POLL_MS = 500L
        private const val SEARCH_EVERY_MS = 30_000L
        private const val STALE_LOG_MS = 120_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TreadLinkService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TreadLinkService::class.java))
        }
    }
}

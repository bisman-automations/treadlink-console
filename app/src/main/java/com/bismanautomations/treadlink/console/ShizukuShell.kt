package com.bismanautomations.treadlink.console

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Runs shell lines through Shizuku, which must be installed and started (over ADB)
 * on the console. This is how the console presses the treadmill's own controls and
 * does tablet actions without root. If Shizuku isn't available or permission hasn't
 * been granted, [run] just reports it can't, and read-only operation is unaffected.
 */
object ShizukuShell {
    private const val TAG = "TreadLinkShizuku"
    const val PERMISSION_REQUEST_CODE = 71

    @Volatile private var service: IUserService? = null
    @Volatile private var binding = false

    enum class Availability { READY, NO_SHIZUKU, NEEDS_PERMISSION }

    /** Whether Shizuku is running and we're allowed to use it. */
    fun availability(): Availability = when {
        !pingQuietly() -> Availability.NO_SHIZUKU
        Shizuku.isPreV11() -> Availability.NO_SHIZUKU
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> Availability.READY
        else -> Availability.NEEDS_PERMISSION
    }

    fun isReady(): Boolean = availability() == Availability.READY

    /** Ask the user (from an Activity) to allow Shizuku. Result comes back via [addPermissionListener]. */
    fun requestPermission() {
        if (pingQuietly() && !Shizuku.isPreV11()) Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
    }

    fun addPermissionListener(listener: (granted: Boolean) -> Unit) {
        Shizuku.addRequestPermissionResultListener { code, result ->
            if (code == PERMISSION_REQUEST_CODE) listener(result == PackageManager.PERMISSION_GRANTED)
        }
    }

    /**
     * Runs one shell line, binding the helper service the first time. Blocking;
     * call off the main thread. Returns true when the line ran and reported success.
     */
    @Synchronized
    fun run(context: Context, line: String): Boolean {
        val bound = service ?: bind(context.applicationContext) ?: return false
        return try {
            val error = bound.exec(line)
            if (error.isNotEmpty()) Log.w(TAG, "Command failed ($line): $error")
            error.isEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Shizuku exec threw, dropping binding", e)
            service = null
            false
        }
    }

    private fun bind(context: Context): IUserService? {
        if (!isReady()) return null
        if (binding) return null
        binding = true
        val latch = CountDownLatch(1)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder?) {
                service = if (binder != null && binder.pingBinder()) IUserService.Stub.asInterface(binder) else null
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                service = null
            }
        }
        val args = Shizuku.UserServiceArgs(ComponentName(context, ShellUserService::class.java))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
        return try {
            Shizuku.bindUserService(args, connection)
            latch.await(10, TimeUnit.SECONDS)
            service
        } catch (e: Exception) {
            Log.w(TAG, "Failed to bind Shizuku user service", e)
            null
        } finally {
            binding = false
        }
    }

    private fun pingQuietly(): Boolean = try {
        Shizuku.pingBinder()
    } catch (e: Exception) {
        false
    }
}

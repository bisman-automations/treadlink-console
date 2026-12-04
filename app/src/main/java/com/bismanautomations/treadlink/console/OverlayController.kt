package com.bismanautomations.treadlink.console

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

/**
 * The floating control panel shown over the treadmill's own screen. Its buttons
 * press the treadmill's real controls through [Controller] (calibrated taps via
 * Shizuku), so the treadmill's software still runs the motor and keeps its limits
 * and stop. The panel is small and draggable so it can sit clear of the controls
 * it taps. Shown only when the user turns control on and has granted the overlay
 * permission.
 *
 * All window changes run on the main thread; taps run on a background thread
 * because [ShizukuShell] blocks.
 */
object OverlayController {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    private var windowManager: WindowManager? = null
    private var root: View? = null
    private var controller: Controller? = null
    private var settings: Settings? = null

    private var readoutView: TextView? = null
    private var messageView: TextView? = null
    private var startArmed = false

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            if (root != null) main.postDelayed(this, 500)
        }
    }

    fun isShown(): Boolean = root != null

    fun show(context: Context) {
        main.post { attach(context.applicationContext) }
    }

    fun hide() {
        main.post { detach() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attach(context: Context) {
        if (root != null) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val set = Settings(context)
        controller = Controller(context, set)
        settings = set

        val panel = buildPanel(context)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 160
        }
        dragHandle?.setOnTouchListener(DragListener(wm, params))

        try {
            wm.addView(panel, params)
        } catch (e: Exception) {
            // No permission or window error; stay read-only.
            return
        }
        windowManager = wm
        root = panel
        Status.overlayShown = true
        main.post(tick)
    }

    private fun detach() {
        main.removeCallbacks(tick)
        root?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (e: Exception) {
                // Already gone.
            }
        }
        root = null
        windowManager = null
        controller = null
        Status.overlayShown = false
    }

    private var dragHandle: View? = null

    private fun buildPanel(context: Context): View {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

        val title = TextView(context).apply {
            text = context.getString(R.string.overlay_title)
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        dragHandle = title

        val readout = TextView(context).apply {
            setTextColor(Color.parseColor("#BBBBBB"))
            textSize = 12f
            setPadding(dp(10), 0, dp(10), dp(6))
        }
        readoutView = readout

        messageView = TextView(context).apply {
            setTextColor(Color.parseColor("#FFD54F"))
            textSize = 11f
            setPadding(dp(10), 0, dp(10), dp(6))
            visibility = View.GONE
        }

        val speedRow = row(
            context,
            button(context, context.getString(R.string.control_speed_down)) { press(ControlAction.SPEED_DOWN) },
            button(context, context.getString(R.string.control_speed_up)) { press(ControlAction.SPEED_UP) },
        )
        val inclineRow = row(
            context,
            button(context, context.getString(R.string.control_incline_down)) { press(ControlAction.INCLINE_DOWN) },
            button(context, context.getString(R.string.control_incline_up)) { press(ControlAction.INCLINE_UP) },
        )
        val runRow = row(
            context,
            button(context, context.getString(R.string.control_start)) { press(ControlAction.START) },
            button(context, context.getString(R.string.control_stop)) { press(ControlAction.STOP) }.apply {
                setTextColor(Color.parseColor("#FF5252"))
            },
        )
        val openRow = row(
            context,
            button(context, context.getString(R.string.overlay_open_treadmill)) { press(ControlAction.LAUNCH_TREADMILL) },
        )
        val tabletRow = row(
            context,
            button(context, context.getString(R.string.overlay_screen_off)) { press(ControlAction.SCREEN_OFF) },
            button(context, context.getString(R.string.overlay_vol_down)) { press(ControlAction.VOLUME_DOWN) },
            button(context, context.getString(R.string.overlay_vol_up)) { press(ControlAction.VOLUME_UP) },
        )
        val hideBtn = button(context, context.getString(R.string.overlay_hide)) {
            settings?.overlayEnabled = false
            hide()
        }

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E6111318"))
            layoutParams = LinearLayout.LayoutParams(dp(260), LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(title)
            addView(readout)
            addView(messageView)
            addView(speedRow)
            addView(inclineRow)
            addView(runRow)
            addView(openRow)
            addView(tabletRow)
            addView(hideBtn)
        }
    }

    private fun row(context: Context, vararg buttons: View): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            buttons.forEach {
                addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
        }

    private fun button(context: Context, label: String, onClick: () -> Unit): Button =
        Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setOnClickListener { onClick() }
        }

    private fun press(action: ControlAction) {
        val set = settings ?: return
        val speed = Status.readings[ReadingKind.SPEED]
        when (ControlPolicy.decide(action, speed)) {
            ControlPolicy.Decision.REFUSE_BELT_STOPPED -> {
                flash(root?.context?.getString(R.string.overlay_belt_stopped))
                return
            }
            ControlPolicy.Decision.NEEDS_CONFIRM -> {
                if (!startArmed) {
                    startArmed = true
                    flash(root?.context?.getString(R.string.overlay_confirm_start))
                    main.postDelayed({ startArmed = false }, 3_000)
                    return
                }
                startArmed = false
            }
            ControlPolicy.Decision.ALLOW -> Unit
        }
        if (!ShizukuShell.isReady()) {
            flash(root?.context?.getString(R.string.overlay_no_shizuku))
            return
        }
        val controller = this.controller ?: return
        worker.execute {
            val result = controller.execute(Command(action))
            if (result != Controller.Result.DONE) {
                main.post { flash(resultMessage(result)) }
            }
        }
    }

    private fun resultMessage(result: Controller.Result): String? {
        val ctx = root?.context ?: return null
        return when (result) {
            Controller.Result.NOT_CALIBRATED -> ctx.getString(R.string.overlay_not_calibrated)
            Controller.Result.NO_SHIZUKU -> ctx.getString(R.string.overlay_no_shizuku)
            Controller.Result.FAILED -> ctx.getString(R.string.overlay_failed)
            Controller.Result.DONE -> null
        }
    }

    private fun flash(text: String?) {
        val view = messageView ?: return
        if (text == null) {
            view.visibility = View.GONE
            return
        }
        view.text = text
        view.visibility = View.VISIBLE
        main.postDelayed({ view.visibility = View.GONE }, 2_500)
    }

    private fun refresh() {
        val ctx = root?.context ?: return
        val r = Status.readings
        val speed = r[ReadingKind.SPEED]
        val incline = r[ReadingKind.INCLINE]
        val heart = r[ReadingKind.HEART_RATE]
        readoutView?.text = ctx.getString(
            R.string.overlay_readout,
            speed ?: 0.0,
            incline ?: 0.0,
            heart?.toInt() ?: 0,
        )
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private class DragListener(
        private val wm: WindowManager,
        private val params: WindowManager.LayoutParams,
    ) : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    val parent = v.rootView
                    try {
                        wm.updateViewLayout(parent, params)
                    } catch (e: Exception) {
                        // View detached.
                    }
                }
            }
            return true
        }
    }
}

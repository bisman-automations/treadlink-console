package com.bismanautomations.treadlink.console

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Shows a screenshot of the treadmill's workout screen and asks the user to tap
 * each control once, recording where it is. Those points are what [Controller]
 * taps when Home Assistant sends a command. Launched from the service's
 * "Calibrate controls" notification action, so the screenshot is the treadmill's
 * screen and not this app.
 */
class CalibrationActivity : Activity() {
    private lateinit var settings: Settings
    private lateinit var prompt: TextView
    private lateinit var view: CalibrationView
    private val steps = Settings.CALIBRATABLE
    private var index = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)

        val path = intent.getStringExtra(EXTRA_PATH)
        val bitmap = path?.let { BitmapFactory.decodeFile(it) }
        if (bitmap == null) {
            Toast.makeText(this, R.string.calibrate_no_capture, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        prompt = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#CC000000"))
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(32, 24, 32, 24)
        }
        view = CalibrationView(this).apply {
            setBackgroundColor(Color.BLACK)
            setScreenshot(bitmap)
            onTap = { x, y -> record(x, y) }
        }
        val skip = Button(this).apply {
            text = getString(R.string.calibrate_skip)
            isAllCaps = false
            setOnClickListener { advance() }
        }
        val done = Button(this).apply {
            text = getString(R.string.calibrate_done)
            isAllCaps = false
            setOnClickListener { finish() }
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            addView(skip)
            addView(done)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(prompt, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(view, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(buttons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        setContentView(root)
        showStep()
    }

    private fun showStep() {
        if (index >= steps.size) {
            Toast.makeText(this, R.string.calibrate_saved, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        prompt.text = getString(R.string.calibrate_prompt, label(steps[index]), index + 1, steps.size)
    }

    private fun record(x: Int, y: Int) {
        if (index >= steps.size) return
        settings.saveTapTarget(steps[index], TapTarget(x, y))
        view.addMarker(x, y)
        advance()
    }

    private fun advance() {
        index++
        showStep()
    }

    private fun label(action: ControlAction): String = getString(
        when (action) {
            ControlAction.STOP -> R.string.control_stop
            ControlAction.PAUSE -> R.string.control_pause
            ControlAction.SPEED_UP -> R.string.control_speed_up
            ControlAction.SPEED_DOWN -> R.string.control_speed_down
            ControlAction.INCLINE_UP -> R.string.control_incline_up
            ControlAction.INCLINE_DOWN -> R.string.control_incline_down
            else -> R.string.app_name
        },
    )

    companion object {
        private const val EXTRA_PATH = "screenshot_path"

        fun launch(context: Context, screenshotPath: String?) {
            val intent = Intent(context, CalibrationActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_PATH, screenshotPath)
            context.startActivity(intent)
        }
    }
}

package dev.getup

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

class RingActivity : Activity(), SensorEventListener {
    private val goal = 30
    private var steps = 0
    private var solved = 0
    private lateinit var label: TextView
    private lateinit var sensors: SensorManager
    private var detector: Sensor? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        steps = state?.getInt("steps") ?: 0
        sensors = getSystemService(SensorManager::class.java)
        val allowed = Build.VERSION.SDK_INT < 29 || checkSelfPermission(
            Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        detector = if (allowed) sensors.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) else null

        label = TextView(this).apply { textSize = 40f; gravity = Gravity.CENTER }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            addView(label)
        }
        setContentView(box)
        if (detector != null) showSteps() else mathFallback(box)
    }

    private fun showSteps() { label.text = "Walk!\n$steps / $goal" }

    /** Used only when the phone can't count steps: solve 5 sums. */
    private fun mathFallback(box: LinearLayout) {
        var a = 0
        var b = 0
        fun next() {
            a = (13..99).random()
            b = (13..99).random()
            label.text = "$a + $b = ?\n$solved / 5"
        }
        val input = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER }
        val ok = Button(this).apply {
            text = "OK"
            setOnClickListener {
                if (input.text.toString().toIntOrNull() == a + b) solved++
                input.text.clear()
                if (solved >= 5) done() else next()
            }
        }
        box.addView(input)
        box.addView(ok)
        next()
    }

    override fun onResume() {
        super.onResume()
        detector?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_FASTEST) }
    }

    override fun onPause() {
        sensors.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(e: SensorEvent) {
        steps++
        if (steps >= goal) done() else showSteps()
    }

    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}

    override fun onSaveInstanceState(out: Bundle) {
        out.putInt("steps", steps)
        super.onSaveInstanceState(out)
    }

    @Deprecated("Back must not dismiss the alarm")
    override fun onBackPressed() {}

    private fun done() {
        sensors.unregisterListener(this)
        stopService(Intent(this, AlarmService::class.java))
        Toast.makeText(this, "You're up. Well done.", Toast.LENGTH_LONG).show()
        finish()
    }
}

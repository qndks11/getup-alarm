package dev.getup

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val status = TextView(this).apply { textSize = 20f; gravity = Gravity.CENTER }
        val picker = TimePicker(this)
        Alarm.time(this)?.let { picker.hour = it.first; picker.minute = it.second }

        fun refresh() {
            status.text = Alarm.time(this)
                ?.let { "Daily alarm: %02d:%02d".format(it.first, it.second) } ?: "No alarm"
        }
        fun button(t: String, f: () -> Unit) = Button(this).apply {
            text = t
            setOnClickListener { f() }
        }

        setContentView(ScrollView(this).apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 96, 48, 48)
                addView(status)
                addView(picker)
                addView(button("Set alarm") {
                    Alarm.set(this@MainActivity, picker.hour, picker.minute)
                    refresh()
                })
                addView(button("Turn off") { Alarm.cancel(this@MainActivity); refresh() })
                addView(button("Test now") {
                    startForegroundService(Intent(this@MainActivity, AlarmService::class.java))
                    startActivity(Intent(this@MainActivity, RingActivity::class.java))
                })
            })
        })
        refresh()
        askPermissions()
    }

    private fun askPermissions() {
        val wanted = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 29) wanted += Manifest.permission.ACTIVITY_RECOGNITION
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        if (wanted.isNotEmpty()) requestPermissions(wanted.toTypedArray(), 1)

        if (Build.VERSION.SDK_INT >= 34 &&
            !getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) {
            startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:$packageName")))
        }
    }
}

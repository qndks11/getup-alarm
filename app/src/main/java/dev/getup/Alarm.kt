package dev.getup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Alarm {
    private fun prefs(c: Context) = c.getSharedPreferences("alarm", Context.MODE_PRIVATE)

    fun time(c: Context): Pair<Int, Int>? {
        val p = prefs(c)
        return if (p.contains("h")) p.getInt("h", 7) to p.getInt("m", 0) else null
    }

    fun set(c: Context, hour: Int, minute: Int) {
        prefs(c).edit().putInt("h", hour).putInt("m", minute).apply()
        schedule(c)
    }

    /** Schedules the next occurrence of the saved time. Repeats daily. */
    fun schedule(c: Context) {
        val (h, m) = time(c) ?: return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val show = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        c.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(next, show), fire(c))
    }

    fun cancel(c: Context) {
        prefs(c).edit().clear().apply()
        c.getSystemService(AlarmManager::class.java).cancel(fire(c))
    }

    private fun fire(c: Context) = PendingIntent.getBroadcast(
        c, 1, Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Alarm.schedule(c)
        c.startForegroundService(Intent(c, AlarmService::class.java))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Alarm.schedule(c)
}

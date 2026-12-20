package com.carmultimedia.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.preference.PreferenceManager

/**
 * «Ύπνος» αντί για πλήρες σβήσιμο: όταν κόβεται το ρεύμα το κινητό σβήνει μόνο την οθόνη
 * (και προαιρετικά τα ασύρματα) ώστε να ανάψει ακαριαία στην επόμενη μίζα. Αν μείνει
 * χωρίς ρεύμα για πολλές ώρες, σβήνει εντελώς για να μην αδειάσει η μπαταρία.
 */
object SleepManager {
    private const val TAG = "SleepManager"
    private const val KEY_SLEEPING = "state_sleeping"
    private const val KEY_WIFI = "state_sleep_wifi"
    private const val KEY_DATA = "state_sleep_data"
    private const val KEY_BT = "state_sleep_bt"
    private const val REQ_SHUTDOWN = 77

    private fun sp(c: Context) = PreferenceManager.getDefaultSharedPreferences(c)

    fun isSleeping(c: Context) = sp(c).getBoolean(KEY_SLEEPING, false)

    private fun globalInt(c: Context, key: String): Int = try {
        Settings.Global.getInt(c.contentResolver, key)
    } catch (e: Exception) {
        0
    }

    /** Μπαίνει σε ύπνο και προγραμματίζει πλήρες σβήσιμο μετά από [hours] ώρες. */
    fun enterSleep(c: Context, hours: Int) {
        val cmds = mutableListOf<String>()
        val edit = sp(c).edit().putBoolean(KEY_SLEEPING, true)
        if (Prefs.sleepRadiosOff(c)) {
            val wifi = globalInt(c, "wifi_on") != 0
            val data = globalInt(c, "mobile_data") != 0
            val bt = globalInt(c, "bluetooth_on") != 0
            edit.putBoolean(KEY_WIFI, wifi).putBoolean(KEY_DATA, data).putBoolean(KEY_BT, bt)
            if (wifi) cmds += "svc wifi disable"
            if (data) cmds += "svc data disable"
            if (bt) cmds += "svc bluetooth disable"
        } else {
            edit.putBoolean(KEY_WIFI, false).putBoolean(KEY_DATA, false).putBoolean(KEY_BT, false)
        }
        edit.apply()
        cmds += "input keyevent 223"
        RootShell.runAsync(*cmds.toTypedArray())
        scheduleShutdown(c, hours)
        Log.i(TAG, "sleep, shutdown in $hours h")
    }

    /** Ξυπνά από τον ύπνο: ακυρώνει το σβήσιμο και επαναφέρει τα ασύρματα. */
    fun wake(c: Context) {
        cancelShutdown(c)
        restoreRadios(c)
    }

    /** Επαναφέρει τα ασύρματα αν είχαν κλείσει από τον ύπνο (και μετά από επανεκκίνηση). */
    fun restoreRadios(c: Context) {
        val p = sp(c)
        if (!p.getBoolean(KEY_SLEEPING, false)) return
        val cmds = mutableListOf<String>()
        if (p.getBoolean(KEY_WIFI, false)) cmds += "svc wifi enable"
        if (p.getBoolean(KEY_DATA, false)) cmds += "svc data enable"
        if (p.getBoolean(KEY_BT, false)) cmds += "svc bluetooth enable"
        p.edit().putBoolean(KEY_SLEEPING, false).apply()
        if (cmds.isNotEmpty()) RootShell.runAsync(*cmds.toTypedArray())
    }

    private fun shutdownIntent(c: Context) = PendingIntent.getBroadcast(
        c, REQ_SHUTDOWN, Intent(c, ShutdownReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun scheduleShutdown(c: Context, hours: Int) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val at = System.currentTimeMillis() + hours * 3_600_000L
        // Μη ακριβές alarm: λίγα λεπτά απόκλιση δεν πειράζουν και δεν χρειάζεται ειδική άδεια.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, shutdownIntent(c))
    }

    private fun cancelShutdown(c: Context) {
        c.getSystemService(AlarmManager::class.java)?.cancel(shutdownIntent(c))
    }
}

/** Πλήρες σβήσιμο όταν τελειώσει ο χρόνος ύπνου χωρίς ρεύμα. */
class ShutdownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Power.isCharging(context)) return
        val pending = goAsync()
        Thread {
            try {
                RootShell.run("svc power shutdown || reboot -p")
            } finally {
                pending.finish()
            }
        }.start()
    }
}

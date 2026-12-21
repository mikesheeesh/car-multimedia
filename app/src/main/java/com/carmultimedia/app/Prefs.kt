package com.carmultimedia.app

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

object Prefs {
    private fun sp(c: Context): SharedPreferences = PreferenceManager.getDefaultSharedPreferences(c)
    private fun str(c: Context, key: String, def: String): String = sp(c).getString(key, def) ?: def

    // Dashcam
    fun quality(c: Context) = str(c, "dc_quality", "720")
    fun segmentMinutes(c: Context) = str(c, "dc_segment", "3").toIntOrNull()?.coerceIn(1, 30) ?: 3
    fun maxStorageBytes(c: Context) = (str(c, "dc_max_gb", "4").toLongOrNull() ?: 4L) * 1024L * 1024L * 1024L
    fun useSdCard(c: Context) = sp(c).getBoolean("dc_sdcard", true)
    fun recordAudio(c: Context) = sp(c).getBoolean("dc_audio", false)
    fun overlay(c: Context) = sp(c).getBoolean("dc_overlay", true)
    fun fixedFocus(c: Context) = sp(c).getBoolean("dc_fixed_focus", true)
    fun gSensorThreshold(c: Context) = str(c, "dc_gsensor", "2.5").toFloatOrNull() ?: 2.5f

    // Αυτόματη λειτουργία
    fun autoMode(c: Context) = sp(c).getBoolean("auto_enabled", true)
    fun autoDashcam(c: Context) = sp(c).getBoolean("auto_dashcam", true)
    fun autoOpenHome(c: Context) = sp(c).getBoolean("auto_open_home", true)
    fun stopDelayMs(c: Context) = (str(c, "auto_stop_delay", "15").toLongOrNull() ?: 15L) * 1000L
    fun keepScreenOn(c: Context) = sp(c).getBoolean("keep_screen_on", true)

    // Λοιπά
    fun navApp(c: Context) = str(c, "nav_app", "auto")
    fun useRoot(c: Context) = sp(c).getBoolean("use_root", false)
    fun powerOffOnUnplug(c: Context) = sp(c).getBoolean("power_off", true)
    /** Ώρες ύπνου πριν το πλήρες σβήσιμο. 0 = σβήνει αμέσως. */
    fun sleepHours(c: Context) = str(c, "sleep_hours", "12").toIntOrNull()?.coerceIn(0, 72) ?: 12
    fun sleepRadiosOff(c: Context) = sp(c).getBoolean("sleep_radios_off", true)

    // Εσωτερική κατάσταση: αν η εφαρμογή κλείσει από το σύστημα, συνεχίζει την εγγραφή.
    fun wasRecording(c: Context) = sp(c).getBoolean("state_was_recording", false)
    fun setWasRecording(c: Context, value: Boolean) {
        sp(c).edit().putBoolean("state_was_recording", value).apply()
    }
}

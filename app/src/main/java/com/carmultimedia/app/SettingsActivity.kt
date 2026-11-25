package com.carmultimedia.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        title = "Ρυθμίσεις"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, SettingsFragment())
                .commit()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)
            val ctx = requireContext().applicationContext

            findPreference<Preference>("auto_enabled")?.setOnPreferenceChangeListener { _, value ->
                if (value == true) PowerWatcherService.start(ctx, fromBoot = false) else PowerWatcherService.stop(ctx)
                true
            }
            onClick("perm_overlay") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }
            onClick("perm_battery") {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
                )
            }
            onClick("miui_autostart") { openAutostart() }
            onClick("root_test") {
                runInBackground("Έλεγχος root…") {
                    if (RootShell.isAvailable()) "Το root λειτουργεί ✔" else "Δεν βρέθηκε root ή δεν δόθηκε άδεια"
                }
            }
            onClick("root_grant") {
                runInBackground("Δίνονται άδειες…") { grantWithRoot(ctx.packageName) }
            }
            findPreference<Preference>("about")?.summary = "Έκδοση ${BuildConfig.VERSION_NAME}"
        }

        override fun onResume() {
            super.onResume()
            updatePermissionSummaries()
        }

        private fun updatePermissionSummaries() {
            val ctx = context ?: return
            findPreference<Preference>("perm_overlay")?.summary =
                if (Settings.canDrawOverlays(ctx)) "Δόθηκε ✔"
                else "Χρειάζεται για να ανοίγει μόνη της με το ρεύμα"
            val pm = ctx.getSystemService(PowerManager::class.java)
            findPreference<Preference>("perm_battery")?.summary =
                if (pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true) "Δόθηκε ✔"
                else "Για να μη σταματά το dashcam στο παρασκήνιο"
        }

        private fun onClick(key: String, action: () -> Unit) {
            findPreference<Preference>(key)?.setOnPreferenceClickListener {
                try {
                    action()
                } catch (e: Exception) {
                    context?.toast("Δεν άνοιξε: ${e.message}")
                }
                true
            }
        }

        private fun openAutostart() {
            val ctx = requireContext()
            val miui = Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            )
            try {
                startActivity(miui)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
            }
        }

        private fun runInBackground(progress: String, work: () -> String) {
            val ctx = requireContext().applicationContext
            ctx.toast(progress)
            Thread {
                val message = work()
                Handler(Looper.getMainLooper()).post {
                    ctx.toast(message)
                    if (isAdded) updatePermissionSummaries()
                }
            }.start()
        }

        private fun grantWithRoot(pkg: String): String {
            val permissions = listOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            )
            val commands = permissions.map { "pm grant $pkg $it" } + listOf(
                "appops set $pkg SYSTEM_ALERT_WINDOW allow",
                "appops set $pkg RUN_IN_BACKGROUND allow",
                "dumpsys deviceidle whitelist +$pkg",
            )
            return if (RootShell.run(*commands.toTypedArray()) != null) "Οι άδειες δόθηκαν ✔"
            else "Αποτυχία: δεν υπάρχει root ή δεν δόθηκε άδεια"
        }
    }
}

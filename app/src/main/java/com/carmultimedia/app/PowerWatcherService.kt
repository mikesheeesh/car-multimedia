package com.carmultimedia.app

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Τρέχει στο παρασκήνιο και ακούει πότε συνδέεται/αποσυνδέεται το ρεύμα
 * (ο αναπτήρας του αυτοκινήτου ανάβει με το κλειδί).
 */
class PowerWatcherService : Service() {

    companion object {
        private const val TAG = "PowerWatcher"
        private const val EXTRA_FROM_BOOT = "from_boot"

        fun start(context: Context, fromBoot: Boolean) {
            try {
                val i = Intent(context, PowerWatcherService::class.java).putExtra(EXTRA_FROM_BOOT, fromBoot)
                ContextCompat.startForegroundService(context, i)
            } catch (e: Exception) {
                Log.w(TAG, "start failed", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PowerWatcherService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var poweredSession = false
    private val powerLost = Runnable { onPowerLost() }
    private val shutdown = Runnable {
        if (!poweredSession && !Power.isCharging(this)) {
            val hours = Prefs.sleepHours(this)
            if (hours > 0) SleepManager.enterSleep(this, hours)
            else RootShell.runAsync("svc power shutdown || reboot -p")
        }
    }
    private val screenOff = Runnable {
        if (!poweredSession) RootShell.runAsync("input keyevent 223")
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> onPowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> {
                    // Καθυστέρηση: στη μίζα το ρεύμα κόβεται για λίγο.
                    handler.removeCallbacks(powerLost)
                    handler.postDelayed(powerLost, Prefs.stopDelayMs(this@PowerWatcherService))
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        // Αν το κινητό είχε σβήσει από τον ύπνο, ξανανοίγουν τα ασύρματα.
        if (Prefs.useRoot(this) && Power.isCharging(this)) SleepManager.restoreRadios(this)
        // Αν ανοίξει ενώ ήδη φορτίζει (π.χ. στο σπίτι), δεν ξεκινά τίποτα μόνο του.
        poweredSession = Power.isCharging(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (intent?.getBooleanExtra(EXTRA_FROM_BOOT, false) == true && Power.isCharging(this)) {
            poweredSession = false
            onPowerConnected()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun onPowerConnected() {
        handler.removeCallbacks(powerLost)
        handler.removeCallbacks(shutdown)
        handler.removeCallbacks(screenOff)
        if (poweredSession) return
        poweredSession = true
        if (Prefs.useRoot(this)) {
            SleepManager.wake(this)
            RootShell.runAsync("input keyevent 224")
        }
        if (Prefs.autoOpenHome(this)) launchHome()
        if (Prefs.autoDashcam(this) && hasPerm(Manifest.permission.CAMERA)) {
            DashcamService.send(this, DashcamService.ACTION_START)
        }
    }

    private fun onPowerLost() {
        poweredSession = false
        if (Prefs.autoDashcam(this)) DashcamService.instance?.requestStop()
        PlaybackService.pauseAll()
        if (Prefs.useRoot(this)) {
            if (Prefs.powerOffOnUnplug(this)) {
                // Χρόνος για να ολοκληρωθεί και να αποθηκευτεί το τελευταίο αρχείο του dashcam.
                val hours = Prefs.sleepHours(this)
                toast(
                    if (hours > 0) "Ύπνος σε 10 δευτερόλεπτα (σβήνει εντελώς μετά από $hours ώρες)"
                    else "Το κινητό θα απενεργοποιηθεί σε 10 δευτερόλεπτα"
                )
                handler.postDelayed(shutdown, 10_000)
            } else {
                handler.postDelayed(screenOff, 4000)
            }
        }
    }

    private fun launchHome() {
        val intent = Intent(this, HomeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(HomeActivity.EXTRA_FROM_POWER, true)
        if (Settings.canDrawOverlays(this)) {
            try {
                startActivity(intent)
                return
            } catch (e: Exception) {
                Log.w(TAG, "direct launch failed", e)
            }
        }
        // Εναλλακτικά: ειδοποίηση πλήρους οθόνης (ανοίγει την εφαρμογή με σβηστή/κλειδωμένη οθόνη).
        val pi = PendingIntent.getActivity(
            this, 5, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(this, Notifications.CH_LAUNCH)
            .setSmallIcon(R.drawable.ic_car)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Πάτα για να ανοίξει η αρχική οθόνη")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java)?.notify(Notifications.ID_LAUNCH, n)
    }

    private fun startAsForeground() {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, HomeActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, Notifications.CH_WATCH)
            .setSmallIcon(R.drawable.ic_car)
            .setContentTitle("Αυτόματη λειτουργία ενεργή")
            .setContentText("Περιμένει να συνδεθεί ή να κοπεί το ρεύμα")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Notifications.ID_WATCH, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notifications.ID_WATCH, n)
        }
    }
}

package com.carmultimedia.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.preference.PreferenceManager

class CarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PreferenceManager.setDefaultValues(this, R.xml.preferences, false)
        Notifications.createChannels(this)
    }
}

object Notifications {
    const val CH_DASHCAM = "dashcam"
    const val CH_WATCH = "watcher"
    const val CH_LAUNCH = "launch"

    const val ID_DASHCAM = 101
    const val ID_WATCH = 102
    const val ID_LAUNCH = 103

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_DASHCAM, "Dashcam", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CH_WATCH, "Αυτόματη λειτουργία", NotificationManager.IMPORTANCE_MIN),
                NotificationChannel(CH_LAUNCH, "Άνοιγμα με το ρεύμα", NotificationManager.IMPORTANCE_HIGH),
            )
        )
    }
}

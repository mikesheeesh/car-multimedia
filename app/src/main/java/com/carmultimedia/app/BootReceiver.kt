package com.carmultimedia.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Prefs.autoMode(context)) PowerWatcherService.start(context, fromBoot = true)
    }
}

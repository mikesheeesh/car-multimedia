package com.carmultimedia.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/** Κοινή πηγή ταχύτητας GPS για την αρχική οθόνη και το dashcam. Καλείται μόνο από το main thread. */
object LocationHub {
    @Volatile private var speedKmh = 0f
    @Volatile private var lastFix = 0L
    private var users = 0
    private var requested = false
    private var manager: LocationManager? = null

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            speedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
            lastFix = SystemClock.elapsedRealtime()
        }

        override fun onProviderEnabled(provider: String) {}

        override fun onProviderDisabled(provider: String) {
            lastFix = 0L
        }

        // Πρέπει να υπάρχει: στο Android 9/10 η μέθοδος δεν έχει default υλοποίηση.
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    /** Ταχύτητα σε km/h ή -1 αν δεν υπάρχει πρόσφατο σήμα GPS. */
    fun currentSpeed(): Float {
        val fix = lastFix
        return if (fix == 0L || SystemClock.elapsedRealtime() - fix > 5000) -1f else speedKmh
    }

    fun acquire(context: Context) {
        users++
        if (manager == null) manager = context.applicationContext.getSystemService(LocationManager::class.java)
        request(context)
    }

    fun release() {
        if (users > 0) users--
        if (users == 0 && requested) {
            manager?.removeUpdates(listener)
            requested = false
            lastFix = 0L
        }
    }

    /** Ξαναδοκιμάζει μετά από νέα άδεια τοποθεσίας. */
    fun refresh(context: Context) {
        if (users > 0) request(context)
    }

    @SuppressLint("MissingPermission")
    private fun request(context: Context) {
        if (requested || !context.hasPerm(Manifest.permission.ACCESS_FINE_LOCATION)) return
        val lm = manager ?: return
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
            requested = true
        } catch (e: Exception) {
            Log.w("LocationHub", "GPS unavailable", e)
        }
    }
}

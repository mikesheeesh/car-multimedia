package com.carmultimedia.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri

object Navigation {
    private val known = listOf(
        "com.generalmagic.magicearth",
        "app.organicmaps",
        "com.waze",
        "com.google.android.apps.maps",
    )

    fun open(activity: Activity) {
        val pref = Prefs.navApp(activity)
        val order = if (pref == "auto") known else listOf(pref) + known.filter { it != pref }
        for (pkg in order) {
            val launch = activity.packageManager.getLaunchIntentForPackage(pkg) ?: continue
            activity.startActivity(launch)
            return
        }
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))
        } catch (e: ActivityNotFoundException) {
            activity.toast("Δεν βρέθηκε εφαρμογή πλοήγησης. Εγκατέστησε Magic Earth, Organic Maps, Waze ή Google Maps.")
        }
    }
}

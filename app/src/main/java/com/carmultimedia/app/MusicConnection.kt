package com.carmultimedia.app

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

/** Σύνδεση μιας οθόνης με το PlaybackService. */
class MusicConnection(private val context: Context, private val onChanged: () -> Unit) {

    private var future: ListenableFuture<MediaController>? = null

    var controller: MediaController? = null
        private set

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            onChanged()
        }
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            if (future !== f) return@addListener
            try {
                val c = f.get()
                c.addListener(listener)
                controller = c
                onChanged()
            } catch (e: Exception) {
                Log.e("Music", "connect failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        controller?.removeListener(listener)
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
    }
}

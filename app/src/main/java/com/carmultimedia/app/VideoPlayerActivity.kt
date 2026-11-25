package com.carmultimedia.app

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.File

/** Αναπαραγωγή εγγραφών dashcam μέσα στην εφαρμογή (χωρίς εξωτερικό player). */
class VideoPlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PATH = "path"
    }

    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private var position = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video)
        playerView = findViewById(R.id.player_view)
        position = savedInstanceState?.getLong("pos") ?: 0L
    }

    override fun onStart() {
        super.onStart()
        val path = intent.getStringExtra(EXTRA_PATH)
        if (path == null || !File(path).exists()) {
            toast("Το βίντεο δεν βρέθηκε")
            finish()
            return
        }
        val p = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .build()
        p.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
        p.seekTo(position)
        p.prepare()
        p.playWhenReady = true
        playerView.player = p
        player = p
    }

    override fun onStop() {
        player?.let { position = it.currentPosition }
        playerView.player = null
        player?.release()
        player = null
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("pos", player?.currentPosition ?: position)
    }
}

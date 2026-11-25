package com.carmultimedia.app

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Αρχική οθόνη: ρολόι, ταχύτητα, κατάσταση dashcam, μίνι player και μεγάλα κουμπιά. */
class HomeActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FROM_POWER = "from_power"
    }

    private data class Tile(val icon: Int, val label: String, val action: () -> Unit)

    private lateinit var speedText: TextView
    private lateinit var recPill: TextView
    private lateinit var miniTitle: TextView
    private lateinit var miniArtist: TextView
    private lateinit var miniPlay: ImageButton
    private lateinit var music: MusicConnection

    private val handler = Handler(Looper.getMainLooper())
    private var ticks = 0
    private val ticker = object : Runnable {
        override fun run() {
            updateSpeed()
            if (ticks++ % 5 == 0) updateKeepScreenOn()
            handler.postDelayed(this, 1000)
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            LocationHub.refresh(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        handlePowerLaunch(intent)

        speedText = findViewById(R.id.speed)
        recPill = findViewById(R.id.rec_pill)
        miniTitle = findViewById(R.id.mini_title)
        miniArtist = findViewById(R.id.mini_artist)
        miniPlay = findViewById(R.id.mini_play)

        buildTiles()

        music = MusicConnection(this) { updateMiniPlayer() }
        findViewById<View>(R.id.mini_info).setOnClickListener { open(MusicActivity::class.java) }
        findViewById<View>(R.id.mini_prev).setOnClickListener { music.controller?.seekToPrevious() }
        findViewById<View>(R.id.mini_next).setOnClickListener { music.controller?.seekToNextMediaItem() }
        miniPlay.setOnClickListener {
            val c = music.controller
            when {
                c == null || c.mediaItemCount == 0 -> open(MusicActivity::class.java)
                c.isPlaying -> c.pause()
                else -> {
                    c.prepare()
                    c.play()
                }
            }
        }
        recPill.setOnClickListener { toggleDashcam() }

        // Ως αρχική οθόνη (launcher), το «πίσω» δεν κλείνει την εφαρμογή.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                DashcamState.recording.collect { updateRecPill(it) }
            }
        }

        requestStartupPermissions()
        if (Prefs.autoMode(this)) PowerWatcherService.start(this, fromBoot = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handlePowerLaunch(intent)
    }

    override fun onStart() {
        super.onStart()
        LocationHub.acquire(this)
        music.connect()
        handler.post(ticker)
    }

    override fun onResume() {
        super.onResume()
        getSystemService(NotificationManager::class.java)?.cancel(Notifications.ID_LAUNCH)
    }

    override fun onStop() {
        handler.removeCallbacks(ticker)
        music.disconnect()
        LocationHub.release()
        super.onStop()
    }

    private fun handlePowerLaunch(i: Intent?) {
        if (i?.getBooleanExtra(EXTRA_FROM_POWER, false) != true) return
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
    }

    private fun buildTiles() {
        val tiles = listOf(
            Tile(R.drawable.ic_music, "Μουσική") { open(MusicActivity::class.java) },
            Tile(R.drawable.ic_navigation, "Πλοήγηση") { Navigation.open(this) },
            Tile(R.drawable.ic_videocam, "Dashcam") { open(DashcamActivity::class.java) },
            Tile(R.drawable.ic_phone, "Τηλέφωνο") { openDialer() },
            Tile(R.drawable.ic_apps, "Εφαρμογές") { open(AppsActivity::class.java) },
            Tile(R.drawable.ic_settings, "Ρυθμίσεις") { open(SettingsActivity::class.java) },
        )
        val container = findViewById<LinearLayout>(R.id.tiles)
        val inflater = LayoutInflater.from(this)
        val margin = (5 * resources.displayMetrics.density).toInt()
        tiles.chunked(3).forEach { rowTiles ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            rowTiles.forEach { tile ->
                val view = inflater.inflate(R.layout.item_tile, row, false)
                view.findViewById<ImageView>(R.id.tile_icon).setImageResource(tile.icon)
                view.findViewById<TextView>(R.id.tile_label).text = tile.label
                view.setOnClickListener { tile.action() }
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                lp.setMargins(margin, margin, margin, margin)
                row.addView(view, lp)
            }
        }
    }

    private fun open(cls: Class<*>) {
        startActivity(Intent(this, cls))
    }

    private fun openDialer() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL))
        } catch (e: ActivityNotFoundException) {
            toast("Δεν βρέθηκε εφαρμογή τηλεφώνου")
        }
    }

    private fun requestStartupPermissions() {
        val wanted = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        val missing = wanted.filter { !hasPerm(it) }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    private fun toggleDashcam() {
        if (!hasPerm(Manifest.permission.CAMERA)) {
            open(DashcamActivity::class.java)
            return
        }
        DashcamService.send(
            this,
            if (DashcamService.isRecording()) DashcamService.ACTION_STOP else DashcamService.ACTION_START
        )
    }

    private fun updateSpeed() {
        val speed = LocationHub.currentSpeed()
        speedText.text = if (speed < 0) "--" else speed.roundToInt().toString()
    }

    private fun updateKeepScreenOn() {
        if (Prefs.keepScreenOn(this) && Power.isCharging(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun updateRecPill(recording: Boolean) {
        recPill.text = if (recording) "● REC  Dashcam ενεργό" else "● Dashcam: ανενεργό"
        recPill.setBackgroundResource(if (recording) R.drawable.pill_rec else R.drawable.pill_off)
    }

    private fun updateMiniPlayer() {
        val c = music.controller
        val hasItems = c != null && c.mediaItemCount > 0
        val meta = c?.mediaMetadata
        miniTitle.text = if (hasItems) (meta?.title ?: "Άγνωστο τραγούδι") else "Δεν παίζει μουσική"
        miniArtist.text = if (hasItems) (meta?.artist ?: "") else "Πάτα για να διαλέξεις"
        miniPlay.setImageResource(if (c?.isPlaying == true) R.drawable.ic_pause else R.drawable.ic_play)
    }
}

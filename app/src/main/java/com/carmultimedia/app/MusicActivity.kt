package com.carmultimedia.app

import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.ImageButton
import android.widget.ListView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.Player

class MusicActivity : AppCompatActivity() {

    private lateinit var music: MusicConnection
    private lateinit var titleText: TextView
    private lateinit var artistText: TextView
    private lateinit var posText: TextView
    private lateinit var durText: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var playButton: ImageButton
    private lateinit var shuffleButton: ImageButton
    private lateinit var repeatButton: ImageButton
    private lateinit var emptyText: TextView
    private lateinit var folderSpinner: Spinner
    private lateinit var listView: ListView

    private var all: List<Track> = emptyList()
    private var shown: List<Track> = emptyList()
    private var currentId: String? = null
    private var userSeeking = false
    private val adapter = TrackAdapter()

    private val handler = Handler(Looper.getMainLooper())
    private val progressTicker = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, 500)
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadLibrary()
            else emptyText.text = "Χρειάζεται άδεια πρόσβασης στη μουσική του κινητού."
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_music)

        titleText = findViewById(R.id.title)
        artistText = findViewById(R.id.artist)
        posText = findViewById(R.id.pos)
        durText = findViewById(R.id.dur)
        seekBar = findViewById(R.id.seek)
        playButton = findViewById(R.id.btn_play)
        shuffleButton = findViewById(R.id.btn_shuffle)
        repeatButton = findViewById(R.id.btn_repeat)
        emptyText = findViewById(R.id.empty)
        folderSpinner = findViewById(R.id.folders)
        listView = findViewById(R.id.list)
        listView.adapter = adapter

        music = MusicConnection(this) { updateUi() }

        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_prev).setOnClickListener { music.controller?.seekToPrevious() }
        findViewById<View>(R.id.btn_next).setOnClickListener { music.controller?.seekToNextMediaItem() }
        playButton.setOnClickListener {
            val c = music.controller ?: return@setOnClickListener
            when {
                c.mediaItemCount == 0 -> if (shown.isNotEmpty()) playFrom(0)
                c.isPlaying -> c.pause()
                else -> {
                    if (c.playbackState == Player.STATE_IDLE) c.prepare()
                    c.play()
                }
            }
        }
        shuffleButton.setOnClickListener {
            music.controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
        }
        repeatButton.setOnClickListener {
            music.controller?.let {
                it.repeatMode = when (it.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) posText.text = formatTime(progress.toLong())
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {
                userSeeking = true
            }

            override fun onStopTrackingTouch(bar: SeekBar?) {
                userSeeking = false
                music.controller?.seekTo(seekBar.progress.toLong())
            }
        })
        listView.setOnItemClickListener { _, _, position, _ -> playFrom(position) }

        if (hasPerm(audioReadPermission())) loadLibrary() else permissionLauncher.launch(audioReadPermission())
    }

    override fun onStart() {
        super.onStart()
        music.connect()
        handler.post(progressTicker)
    }

    override fun onStop() {
        handler.removeCallbacks(progressTicker)
        music.disconnect()
        super.onStop()
    }

    private fun loadLibrary() {
        emptyText.visibility = View.VISIBLE
        emptyText.text = "Φόρτωση…"
        Thread {
            val tracks = MusicLibrary.load(applicationContext)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                all = tracks
                setupFolders()
            }
        }.start()
    }

    private fun setupFolders() {
        val folders = all.map { it.folder }.filter { it.isNotEmpty() }.distinct().sortedBy { it.lowercase() }
        val labels = listOf("Όλα τα τραγούδια (${all.size})") + folders
        val spinnerAdapter = ArrayAdapter(this, R.layout.item_spinner, labels)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        folderSpinner.adapter = spinnerAdapter
        folderSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                shown = if (position == 0) all else all.filter { it.folder == folders[position - 1] }
                adapter.notifyDataSetChanged()
                updateEmpty()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        shown = all
        adapter.notifyDataSetChanged()
        updateEmpty()
    }

    private fun updateEmpty() {
        if (shown.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            emptyText.text = "Δεν βρέθηκε μουσική.\nΑντίγραψε MP3 στον φάκελο Music του κινητού ή της κάρτας SD."
        } else {
            emptyText.visibility = View.GONE
        }
    }

    private fun playFrom(index: Int) {
        val c = music.controller ?: return
        if (index !in shown.indices) return
        c.setMediaItems(shown.map(MusicLibrary::toMediaItem), index, 0L)
        c.prepare()
        c.play()
    }

    private fun updateUi() {
        val c = music.controller
        val meta = c?.mediaMetadata
        val hasItems = c != null && c.mediaItemCount > 0
        titleText.text = if (hasItems) (meta?.title ?: "Άγνωστο τραγούδι") else "Διάλεξε τραγούδι"
        artistText.text = if (hasItems) (meta?.artist ?: "") else ""
        playButton.setImageResource(if (c?.isPlaying == true) R.drawable.ic_pause else R.drawable.ic_play)
        tint(shuffleButton, c?.shuffleModeEnabled == true)
        val repeat = c?.repeatMode ?: Player.REPEAT_MODE_OFF
        repeatButton.setImageResource(if (repeat == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat)
        tint(repeatButton, repeat != Player.REPEAT_MODE_OFF)
        val id = c?.currentMediaItem?.mediaId
        if (id != currentId) {
            currentId = id
            adapter.notifyDataSetChanged()
        }
        updateProgress()
    }

    private fun updateProgress() {
        val c = music.controller ?: return
        val duration = c.duration
        if (!userSeeking) {
            if (duration > 0) {
                seekBar.max = duration.toInt()
                seekBar.progress = c.currentPosition.toInt()
            } else {
                seekBar.progress = 0
            }
            posText.text = formatTime(c.currentPosition)
        }
        durText.text = if (duration > 0) formatTime(duration) else "0:00"
    }

    private fun tint(button: ImageButton, active: Boolean) {
        val color = ContextCompat.getColor(this, if (active) R.color.accent else R.color.text_secondary)
        button.imageTintList = ColorStateList.valueOf(color)
    }

    private inner class TrackAdapter : BaseAdapter() {
        override fun getCount(): Int = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_track, parent, false)
            val track = shown[position]
            val title = view.findViewById<TextView>(R.id.track_title)
            title.text = track.title
            view.findViewById<TextView>(R.id.track_artist).text = track.artist.ifEmpty { track.folder }
            val playing = track.uri.toString() == currentId
            title.setTextColor(ContextCompat.getColor(this@MusicActivity, if (playing) R.color.accent else R.color.text))
            return view
        }
    }
}

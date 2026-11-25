package com.carmultimedia.app

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class DashcamActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var recordButton: ImageButton
    private lateinit var recLabel: TextView
    private lateinit var statusText: TextView
    private lateinit var hint: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var ticks = 0
    private var lastLockCount = -1
    private var errorText: String? = null

    private val ticker = object : Runnable {
        override fun run() {
            updateTimer()
            if (ticks++ % 5 == 0) updateStatus()
            handler.postDelayed(this, 1000)
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            LocationHub.refresh(this)
            if (hasPerm(Manifest.permission.CAMERA)) {
                hint.visibility = View.GONE
                attachPreview()
            } else {
                hint.visibility = View.VISIBLE
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashcam)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        previewView = findViewById(R.id.preview)
        previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        previewView.scaleType = PreviewView.ScaleType.FIT_CENTER
        recordButton = findViewById(R.id.btn_record)
        recLabel = findViewById(R.id.rec_label)
        statusText = findViewById(R.id.status)
        hint = findViewById(R.id.hint)

        recordButton.setOnClickListener {
            if (!hasPerm(Manifest.permission.CAMERA)) {
                requestPermissions()
            } else {
                DashcamService.send(
                    this,
                    if (DashcamService.isRecording()) DashcamService.ACTION_STOP else DashcamService.ACTION_START
                )
            }
        }
        findViewById<View>(R.id.btn_lock).setOnClickListener {
            if (DashcamService.isRecording()) DashcamService.instance?.requestLock()
            else toast("Η εγγραφή δεν είναι ενεργή")
        }
        findViewById<View>(R.id.btn_files).setOnClickListener {
            startActivity(Intent(this, RecordingsActivity::class.java))
        }
        findViewById<View>(R.id.btn_home).setOnClickListener { finish() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { DashcamState.recording.collect { updateRecording(it) } }
                launch {
                    DashcamState.lockEvents.collect { n ->
                        if (lastLockCount >= 0 && n != lastLockCount) toast("Το βίντεο κλειδώθηκε 🔒")
                        lastLockCount = n
                    }
                }
                launch {
                    DashcamState.error.collect {
                        errorText = it
                        updateStatus()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (hasPerm(Manifest.permission.CAMERA)) {
            hint.visibility = View.GONE
            attachPreview()
        } else {
            hint.visibility = View.VISIBLE
            requestPermissions()
        }
        LocationHub.acquire(this)
        handler.post(ticker)
    }

    override fun onStop() {
        DashcamService.hidePreview()
        LocationHub.release()
        handler.removeCallbacks(ticker)
        super.onStop()
    }

    private fun requestPermissions() {
        val wanted = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION)
        if (Prefs.recordAudio(this)) wanted += Manifest.permission.RECORD_AUDIO
        val missing = wanted.filter { !hasPerm(it) }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    private fun attachPreview() {
        @Suppress("DEPRECATION")
        val displayRotation = windowManager.defaultDisplay.rotation
        DashcamService.showPreview(this, previewView.surfaceProvider, displayRotation)
    }

    private fun updateRecording(recording: Boolean) {
        recordButton.setImageResource(if (recording) R.drawable.ic_stop else R.drawable.ic_record)
        recLabel.setBackgroundResource(if (recording) R.drawable.pill_rec else R.drawable.pill_off)
        updateTimer()
    }

    private fun updateTimer() {
        val since = DashcamState.recordingSince.value
        recLabel.text = if (since > 0) "● REC  ${formatTime(SystemClock.elapsedRealtime() - since)}" else "Αναμονή"
    }

    private fun updateStatus() {
        val err = errorText
        if (err != null) {
            statusText.text = err
            return
        }
        val dir = DashcamStorage.baseDir(this)
        val where = if (DashcamStorage.isOnSdCard(this)) "κάρτα SD" else "μνήμη τηλεφώνου"
        val speed = LocationHub.currentSpeed()
        val gps = if (speed < 0) "GPS: αναζήτηση" else "GPS: OK"
        statusText.text = "Ελεύθερα ${formatSize(dir.usableSpace)} ($where) · $gps"
    }
}

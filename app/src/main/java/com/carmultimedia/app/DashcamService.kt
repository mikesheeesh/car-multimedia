package com.carmultimedia.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dashcam: κρατά την κάμερα ανοιχτή και γράφει συνεχόμενα αρχεία (loop recording).
 * Τρέχει ως foreground service ώστε να συνεχίζει με σβηστή οθόνη ή άλλη εφαρμογή ανοιχτή.
 */
class DashcamService : LifecycleService() {

    companion object {
        private const val TAG = "Dashcam"
        const val ACTION_PREVIEW = "com.carmultimedia.app.dashcam.PREVIEW"
        const val ACTION_START = "com.carmultimedia.app.dashcam.START"
        const val ACTION_STOP = "com.carmultimedia.app.dashcam.STOP"
        const val ACTION_LOCK = "com.carmultimedia.app.dashcam.LOCK"

        @Volatile
        var instance: DashcamService? = null
            private set

        var surfaceProvider: Preview.SurfaceProvider? = null
            private set

        var rotation: Int = Surface.ROTATION_90
            private set

        fun send(context: Context, action: String) {
            val intent = Intent(context, DashcamService::class.java).setAction(action)
            ContextCompat.startForegroundService(context, intent)
        }

        fun isRecording(): Boolean = instance?.wantRecording == true

        fun showPreview(context: Context, provider: Preview.SurfaceProvider, displayRotation: Int) {
            surfaceProvider = provider
            if (displayRotation == Surface.ROTATION_90 || displayRotation == Surface.ROTATION_270) {
                rotation = displayRotation
            }
            val service = instance
            if (service == null) {
                send(context, ACTION_PREVIEW)
            } else {
                service.applyRotation()
                service.applyPreview()
            }
        }

        fun hidePreview() {
            surfaceProvider = null
            instance?.let {
                it.applyPreview()
                it.stopIfIdle()
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var cameraProvider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var overlayEffect: OverlayEffect? = null
    private var overlayThread: HandlerThread? = null
    private var binding = false
    private var cameraBound = false

    private var recording: Recording? = null
    private var wantRecording = false
    private var lockSegments = 0
    private var lastFinishedFile: File? = null

    /** Το αρχείο που γράφεται αυτή τη στιγμή (για να μη σβηστεί/ανοιχτεί). */
    var currentFile: File? = null
        private set

    private var wakeLock: PowerManager.WakeLock? = null
    private var impactDetector: ImpactDetector? = null
    private var holdingLocation = false
    private var tone: ToneGenerator? = null

    private val segmentRunnable = Runnable { startSegment() }

    override fun onCreate() {
        super.onCreate()
        instance = this
        startAsForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        startAsForeground()
        if (!hasPerm(Manifest.permission.CAMERA)) {
            toast("Dashcam: δεν έχει δοθεί άδεια κάμερας")
            stopSelfClean()
            return START_NOT_STICKY
        }
        if (!cameraBound && !binding) bindCamera()
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_STOP -> requestStop()
            ACTION_LOCK -> requestLock()
            ACTION_PREVIEW -> mainHandler.post { stopIfIdle() }
            null -> if (Prefs.wasRecording(this)) startRecording() else mainHandler.post { stopIfIdle() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        instance = null
        mainHandler.removeCallbacksAndMessages(null)
        wantRecording = false
        try {
            recording?.stop()
        } catch (_: Exception) {
        }
        recording = null
        impactDetector?.stop()
        impactDetector = null
        if (holdingLocation) {
            LocationHub.release()
            holdingLocation = false
        }
        releaseWakeLock()
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
        }
        releaseOverlay()
        tone?.release()
        tone = null
        DashcamState.recording.value = false
        DashcamState.recordingSince.value = 0L
        DashcamState.cameraReady.value = false
        super.onDestroy()
    }

    // ---------- Κάμερα ----------

    private fun bindCamera() {
        binding = true
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            binding = false
            if (instance !== this) return@addListener
            val provider = try {
                future.get()
            } catch (e: Exception) {
                Log.e(TAG, "camera provider", e)
                DashcamState.error.value = "Η κάμερα δεν είναι διαθέσιμη"
                return@addListener
            }
            cameraProvider = provider
            val ok = bindUseCases(provider, Prefs.overlay(this)) || bindUseCases(provider, false)
            cameraBound = ok
            DashcamState.cameraReady.value = ok
            if (!ok) {
                DashcamState.error.value = "Αποτυχία σύνδεσης με την κάμερα"
                return@addListener
            }
            DashcamState.error.value = null
            if (wantRecording && recording == null) startSegment()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindUseCases(provider: ProcessCameraProvider, withOverlay: Boolean): Boolean {
        return try {
            provider.unbindAll()
            releaseOverlay()
            val fullHd = Prefs.quality(this) == "1080"
            val recorder = Recorder.Builder()
                .setQualitySelector(
                    QualitySelector.from(
                        if (fullHd) Quality.FHD else Quality.HD,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                )
                .setTargetVideoEncodingBitRate(if (fullHd) 8_000_000 else 4_000_000)
                .build()
            val vc = VideoCapture.Builder(recorder).setTargetRotation(rotation).build()
            val pv = Preview.Builder().setTargetRotation(rotation).build()
            pv.setSurfaceProvider(surfaceProvider)
            val group = UseCaseGroup.Builder().addUseCase(pv).addUseCase(vc)
            if (withOverlay) createOverlayEffect()?.let { group.addEffect(it) }
            val camera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, group.build())
            applyFocus(camera)
            preview = pv
            videoCapture = vc
            true
        } catch (e: Exception) {
            Log.e(TAG, "bind failed (overlay=$withOverlay)", e)
            releaseOverlay()
            false
        }
    }

    /**
     * Εστίαση για dashcam: σταθερή στο άπειρο (χωρίς «ανάσες» της αυτόματης εστίασης με τους
     * κραδασμούς ή όταν μπαίνει κάτι κοντινό στο κάδρο). Αν ο φακός δεν δέχεται χειροκίνητη
     * εστίαση, ή αν το έχει κλείσει ο χρήστης, χρησιμοποιείται η ομαλή αυτόματη εστίαση βίντεο.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    private fun applyFocus(camera: Camera) {
        try {
            val info = Camera2CameraInfo.from(camera.cameraInfo)
            val minFocus = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
            val afModes = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: IntArray(0)
            val options = CaptureRequestOptions.Builder()
            val mode: String
            if (Prefs.fixedFocus(this) && minFocus > 0f) {
                options.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                options.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, 0f) // 0 = άπειρο
                mode = "fixed-infinity"
            } else if (afModes.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)) {
                options.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                )
                mode = "continuous-video"
            } else {
                Log.i(TAG, "focus: unchanged (minFocus=$minFocus, afModes=${afModes.toList()})")
                return
            }
            Camera2CameraControl.from(camera.cameraControl).setCaptureRequestOptions(options.build())
            Log.i(TAG, "focus: $mode (minFocus=$minFocus, afModes=${afModes.toList()})")
        } catch (e: Exception) {
            Log.w(TAG, "focus setup failed", e)
        }
    }

    fun applyPreview() {
        preview?.setSurfaceProvider(surfaceProvider)
    }

    fun applyRotation() {
        preview?.setTargetRotation(rotation)
        videoCapture?.setTargetRotation(rotation)
    }

    // ---------- Overlay ημερομηνίας/ώρας/ταχύτητας ----------

    private fun createOverlayEffect(): OverlayEffect? {
        return try {
            val thread = HandlerThread("dashcam-overlay").also { it.start() }
            overlayThread = thread
            val effect = OverlayEffect(CameraEffect.VIDEO_CAPTURE, 0, Handler(thread.looper)) { t ->
                Log.e(TAG, "overlay error", t)
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val bgPaint = Paint().apply { color = Color.argb(140, 0, 0, 0) }
            val format = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
            var lastSecond = -1L
            var label = ""
            effect.setOnDrawListener { frame ->
                val canvas = frame.overlayCanvas
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                val now = System.currentTimeMillis()
                if (now / 1000 != lastSecond) {
                    lastSecond = now / 1000
                    val speed = LocationHub.currentSpeed()
                    val speedText = if (speed < 0) "-- km/h" else "${speed.roundToInt()} km/h"
                    label = "${format.format(Date(now))}   $speedText"
                }
                drawLabel(
                    canvas,
                    frame.size.width.toFloat(),
                    frame.size.height.toFloat(),
                    frame.rotationDegrees,
                    label,
                    textPaint,
                    bgPaint
                )
                true
            }
            overlayEffect = effect
            effect
        } catch (t: Throwable) {
            Log.e(TAG, "overlay unavailable", t)
            releaseOverlay()
            null
        }
    }

    /** Ζωγραφίζει την ετικέτα κάτω αριστερά, όρθια ως προς το τελικό βίντεο. */
    private fun drawLabel(
        canvas: Canvas, w: Float, h: Float, rotationDegrees: Int,
        text: String, textPaint: Paint, bgPaint: Paint,
    ) {
        canvas.save()
        val uprightHeight: Float
        when (rotationDegrees) {
            90 -> { canvas.translate(0f, h); canvas.rotate(-90f); uprightHeight = w }
            180 -> { canvas.translate(w, h); canvas.rotate(180f); uprightHeight = h }
            270 -> { canvas.translate(w, 0f); canvas.rotate(90f); uprightHeight = w }
            else -> uprightHeight = h
        }
        textPaint.textSize = uprightHeight * 0.045f
        val pad = textPaint.textSize * 0.4f
        val textWidth = textPaint.measureText(text)
        val bottom = uprightHeight - pad
        val top = bottom - textPaint.textSize - pad * 1.5f
        canvas.drawRect(pad, top, pad * 3 + textWidth, bottom, bgPaint)
        canvas.drawText(text, pad * 2, bottom - pad, textPaint)
        canvas.restore()
    }

    private fun releaseOverlay() {
        overlayEffect?.let {
            try {
                it.close()
            } catch (_: Throwable) {
            }
        }
        overlayEffect = null
        overlayThread?.quitSafely()
        overlayThread = null
    }

    // ---------- Εγγραφή ----------

    private fun startRecording() {
        if (wantRecording) return
        wantRecording = true
        Prefs.setWasRecording(this, true)
        DashcamState.recordingSince.value = SystemClock.elapsedRealtime()
        DashcamState.recording.value = true
        acquireWakeLock()
        if (!holdingLocation) {
            LocationHub.acquire(this)
            holdingLocation = true
        }
        impactDetector = ImpactDetector(this, Prefs.gSensorThreshold(this)) { requestLock() }.also { it.start() }
        startAsForeground()
        if (videoCapture != null && recording == null) startSegment()
    }

    @SuppressLint("MissingPermission")
    private fun startSegment() {
        val vc = videoCapture ?: return
        if (!wantRecording || recording != null) return
        try {
            DashcamStorage.enforceLimit(this)
            val file = DashcamStorage.newSegmentFile(this)
            val options = FileOutputOptions.Builder(file)
                .setDurationLimitMillis(Prefs.segmentMinutes(this) * 60_000L)
                .build()
            var pending = vc.output.prepareRecording(this, options)
            if (Prefs.recordAudio(this) && hasPerm(Manifest.permission.RECORD_AUDIO)) {
                pending = pending.withAudioEnabled()
            }
            currentFile = file
            recording = pending.start(ContextCompat.getMainExecutor(this)) { event -> onRecordEvent(file, event) }
        } catch (e: Exception) {
            Log.e(TAG, "start segment", e)
            DashcamState.error.value = "Σφάλμα εγγραφής: ${e.message}"
            recording = null
            currentFile = null
            mainHandler.removeCallbacks(segmentRunnable)
            mainHandler.postDelayed(segmentRunnable, 3000)
        }
    }

    private fun onRecordEvent(file: File, event: VideoRecordEvent) {
        if (event !is VideoRecordEvent.Finalize) return
        recording = null
        if (currentFile == file) currentFile = null
        val error = event.error
        val normalEnd = error == VideoRecordEvent.Finalize.ERROR_NONE ||
            error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED ||
            error == VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED
        if (!normalEnd) {
            Log.w(TAG, "finalize error $error", event.cause)
            when (error) {
                VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA -> file.delete()
                VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE ->
                    DashcamState.error.value = "Δεν υπάρχει ελεύθερος χώρος"
            }
        } else {
            DashcamState.error.value = null
        }
        if (file.exists() && file.length() > 0) {
            if (lockSegments > 0) {
                lockSegments--
                DashcamStorage.lock(this, file)
            } else {
                lastFinishedFile = file
            }
        }
        if (wantRecording) {
            mainHandler.removeCallbacks(segmentRunnable)
            mainHandler.postDelayed(segmentRunnable, if (normalEnd) 0L else 2000L)
        } else {
            stopIfIdle()
        }
    }

    fun requestStop() {
        if (wantRecording) {
            wantRecording = false
            Prefs.setWasRecording(this, false)
            mainHandler.removeCallbacks(segmentRunnable)
            DashcamState.recording.value = false
            DashcamState.recordingSince.value = 0L
            impactDetector?.stop()
            impactDetector = null
            if (holdingLocation) {
                LocationHub.release()
                holdingLocation = false
            }
            releaseWakeLock()
            recording?.stop()
            startAsForeground()
        }
        stopIfIdle()
    }

    /** Κλειδώνει το προηγούμενο, το τρέχον και το επόμενο αρχείο. */
    fun requestLock() {
        if (!wantRecording) return
        lastFinishedFile?.let { if (it.exists()) DashcamStorage.lock(this, it) }
        lastFinishedFile = null
        lockSegments = 2
        DashcamState.lockEvents.value = DashcamState.lockEvents.value + 1
        beep()
    }

    fun stopIfIdle() {
        if (!wantRecording && recording == null && surfaceProvider == null) stopSelfClean()
    }

    private fun stopSelfClean() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
        }
        releaseOverlay()
        preview = null
        videoCapture = null
        cameraBound = false
        DashcamState.cameraReady.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // ---------- Βοηθητικά ----------

    private fun beep() {
        try {
            val t = tone ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).also { tone = it }
            t.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock != null) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CarMultimedia:dashcam").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            var types = 0
            if (hasPerm(Manifest.permission.CAMERA)) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            if (hasPerm(Manifest.permission.ACCESS_FINE_LOCATION)) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if (Prefs.recordAudio(this) && hasPerm(Manifest.permission.RECORD_AUDIO)) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            startForeground(Notifications.ID_DASHCAM, notification, types)
        } else {
            startForeground(Notifications.ID_DASHCAM, notification)
        }
    }

    private fun buildNotification(): Notification {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(this, 0, Intent(this, DashcamActivity::class.java), flags)
        val toggle = PendingIntent.getForegroundService(
            this, 1,
            Intent(this, DashcamService::class.java).setAction(if (wantRecording) ACTION_STOP else ACTION_START),
            flags
        )
        val builder = NotificationCompat.Builder(this, Notifications.CH_DASHCAM)
            .setSmallIcon(R.drawable.ic_videocam)
            .setContentTitle(if (wantRecording) "Dashcam: εγγραφή" else "Dashcam: αναμονή")
            .setContentText(if (wantRecording) "Η καταγραφή είναι ενεργή" else "Η κάμερα είναι έτοιμη")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, if (wantRecording) "Διακοπή" else "Έναρξη", toggle)
        if (wantRecording) {
            val lock = PendingIntent.getForegroundService(
                this, 2, Intent(this, DashcamService::class.java).setAction(ACTION_LOCK), flags
            )
            builder.addAction(0, "Κλείδωμα", lock)
        }
        return builder.build()
    }
}

package com.carmultimedia.app

import kotlinx.coroutines.flow.MutableStateFlow

/** Κατάσταση του dashcam που παρακολουθούν οι οθόνες. */
object DashcamState {
    val recording = MutableStateFlow(false)
    val recordingSince = MutableStateFlow(0L)
    val cameraReady = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val lockEvents = MutableStateFlow(0)
}

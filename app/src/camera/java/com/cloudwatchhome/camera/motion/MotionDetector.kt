package com.cloudwatchhome.camera.motion

import android.graphics.Bitmap
import kotlinx.coroutines.*

class MotionDetector(
    private val config: MotionConfig,
    private val onMotionDetected: (Bitmap) -> Unit
) {
    private val frameDiffDetector = FrameDiffDetector()
    private val tfliteDetector = TFLiteDetector(null)
    private var isRunning = false
    private var detectionJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + Job())

    fun startDetection(getFrame: () -> Bitmap?) {
        isRunning = true
        detectionJob = scope.launch {
            while (isRunning) {
                val frame = getFrame() ?: continue
                if (frameDiffDetector.detect(frame, config.sensitivity.frameDiffThreshold)) {
                    if (tfliteDetector.detectPerson(frame, config.sensitivity.tfliteConfidence)) {
                        onMotionDetected(frame)
                    }
                }
                delay(config.detectionIntervalMs)
            }
        }
    }

    fun stopDetection() {
        isRunning = false
        detectionJob?.cancel()
        scope.cancel()
        tfliteDetector.close()
    }
}

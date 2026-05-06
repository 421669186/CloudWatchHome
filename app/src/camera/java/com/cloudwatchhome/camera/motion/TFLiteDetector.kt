package com.cloudwatchhome.camera.motion

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.channels.FileChannel

class TFLiteDetector(private val context: Context?) {
    private var interpreter: Interpreter? = null

    fun loadModel(modelPath: String = "mobilenet_ssd.tflite") {
        val assetFileDescriptor = context?.assets?.openFd(modelPath)
        val fileInputStream = FileInputStream(assetFileDescriptor?.fileDescriptor)
        val fileChannel = fileInputStream.channel
        val startOffset = assetFileDescriptor?.startOffset ?: 0
        val declaredLength = assetFileDescriptor?.declaredLength ?: 0
        val modelBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
        interpreter = Interpreter(modelBuffer)
    }

    fun detectPerson(bitmap: android.graphics.Bitmap, confidenceThreshold: Float): Boolean {
        val input = preprocessImage(bitmap)
        val output = Array(1) { Array(10) { FloatArray(4) } }
        interpreter?.run(input, output)
        return output[0].any { it[0] > confidenceThreshold }
    }

    private fun preprocessImage(bitmap: android.graphics.Bitmap): Any {
        return android.graphics.Bitmap.createScaledBitmap(bitmap, 300, 300, false)
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}

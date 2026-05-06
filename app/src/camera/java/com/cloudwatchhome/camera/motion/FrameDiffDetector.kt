package com.cloudwatchhome.camera.motion

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

class FrameDiffDetector {
    private var previousFrame: Bitmap? = null

    fun detect(currentFrame: Bitmap, threshold: Int): Boolean {
        val grayCurrent = toGrayscale(currentFrame)
        val grayPrevious = previousFrame

        if (grayPrevious == null) {
            previousFrame = grayCurrent
            return false
        }

        val diffCount = calculateDiff(grayCurrent, grayPrevious, threshold)
        previousFrame = grayCurrent

        return diffCount > 500
    }

    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val width = bitmap.width / 2
        val height = bitmap.height / 2
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, false)
        val gray = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (x in 0 until width) {
            for (y in 0 until height) {
                val pixel = scaled.getPixel(x, y)
                val grayValue = (Color.red(pixel) * 0.299 + Color.green(pixel) * 0.587 + Color.blue(pixel) * 0.114).toInt()
                gray.setPixel(x, y, Color.rgb(grayValue, grayValue, grayValue))
            }
        }
        return gray
    }

    private fun calculateDiff(current: Bitmap, previous: Bitmap, threshold: Int): Int {
        var diffCount = 0
        for (x in 0 until current.width) {
            for (y in 0 until current.height) {
                val pixel1 = Color.red(current.getPixel(x, y))
                val pixel2 = Color.red(previous.getPixel(x, y))
                val diff = abs(pixel1 - pixel2)
                if (diff > threshold) diffCount++
            }
        }
        return diffCount
    }
}

package com.cloudwatchhome.camera.motion

import android.graphics.Bitmap
import android.graphics.Bitmap.Config
import org.junit.Test
import org.junit.Assert.*

class FrameDiffDetectorTest {
    @Test
    fun `detect returns false on first frame`() {
        val detector = FrameDiffDetector()
        val fakeBitmap = Bitmap.createBitmap(320, 240, Config.ARGB_8888)
        assertFalse(detector.detect(fakeBitmap, 30))
    }
}

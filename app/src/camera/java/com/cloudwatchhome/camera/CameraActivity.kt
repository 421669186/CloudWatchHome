package com.cloudwatchhome.camera

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.cloudwatchhome.camera.camera.Camera2Wrapper

class CameraActivity : AppCompatActivity() {
    private lateinit var cameraWrapper: Camera2Wrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        cameraWrapper = Camera2Wrapper(this)
        val cameraIds = cameraWrapper.getCameraIds()
        if (cameraIds.isNotEmpty()) {
            // 后续实现预览
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}

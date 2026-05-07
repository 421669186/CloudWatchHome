package com.cloudwatchhome.camera.camera

import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.util.Size
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class Camera2Wrapper(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null

    fun getCameraIds(): List<String> {
        return cameraManager.cameraIdList.filter { id ->
            val characteristics = cameraManager.getCameraCharacteristics(id)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            facing == CameraCharacteristics.LENS_FACING_BACK
        }
    }

    fun openCamera(cameraId: String): Flow<CameraDevice> = callbackFlow {
        val stateCallback = object : CameraDevice.StateCallback() {
            override fun onOpened(device: CameraDevice) {
                cameraDevice = device
                trySend(device)
            }

            override fun onDisconnected(device: CameraDevice) {
                device.close()
                cameraDevice = null
                close()
            }

            override fun onError(device: CameraDevice, error: Int) {
                device.close()
                cameraDevice = null
                close()
            }
        }

        cameraManager.openCamera(cameraId, stateCallback, null)
        awaitClose { cameraDevice?.close() }
    }

    fun createPreviewSession(surfaceTexture: SurfaceTexture, previewSize: Size): Flow<CameraCaptureSession> = callbackFlow {
        val surface = Surface(surfaceTexture)
        cameraDevice?.createCaptureSession(
            listOf(surface),
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    trySend(session)
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    close()
                }
            },
            null
        )
        awaitClose { captureSession?.close() }
    }
}

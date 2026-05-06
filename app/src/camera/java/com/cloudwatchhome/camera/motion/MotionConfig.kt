package com.cloudwatchhome.camera.motion

enum class SensitivityLevel(val frameDiffThreshold: Int, val tfliteConfidence: Float) {
    HIGH(20, 0.5f),
    MEDIUM(30, 0.6f),
    LOW(40, 0.7f)
}

data class MotionConfig(
    var sensitivity: SensitivityLevel = SensitivityLevel.MEDIUM,
    val detectionIntervalMs: Long = 200L,
    val minContourArea: Int = 500
)

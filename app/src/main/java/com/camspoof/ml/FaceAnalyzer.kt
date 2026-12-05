package com.camspoof.ml

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*

data class FaceData(
    val hasFace: Boolean,
    val leftEyeOpenProb: Float,
    val rightEyeOpenProb: Float,
    val headEulerY: Float,
    val headEulerX: Float
)

class FaceAnalyzer {
    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
    )

    fun analyze(bitmap: Bitmap, onResult: (FaceData) -> Unit) {
        val image = InputImage.fromBitmap(bitmap, 0)
        detector.process(image)
            .addOnSuccessListener { faces ->
                if (faces.isEmpty()) {
                    onResult(FaceData(false, 1f, 1f, 0f, 0f))
                } else {
                    val face = faces[0]
                    onResult(FaceData(
                        hasFace = true,
                        leftEyeOpenProb = face.leftEyeOpenProbability ?: 1f,
                        rightEyeOpenProb = face.rightEyeOpenProbability ?: 1f,
                        headEulerY = face.headEulerAngleY,
                        headEulerX = face.headEulerAngleX
                    ))
                }
            }
    }

    fun close() = detector.close()
}

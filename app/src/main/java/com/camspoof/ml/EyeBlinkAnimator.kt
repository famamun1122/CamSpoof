package com.camspoof.ml

import android.graphics.*
import kotlinx.coroutines.delay

class EyeBlinkAnimator {
    fun generateBlinkFrames(
        originalBitmap: Bitmap,
        faceData: FaceData,
        leftEyePos: PointF,
        rightEyePos: PointF
    ): List<Bitmap> {
        val frames = mutableListOf<Bitmap>()
        listOf(0f, 0.3f, 0.6f, 1.0f, 0.6f, 0.3f, 0f).forEach { closeness ->
            val frame = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(frame)
            drawEyelid(canvas, leftEyePos, closeness, originalBitmap.width / 15f)
            drawEyelid(canvas, rightEyePos, closeness, originalBitmap.width / 15f)
            frames.add(frame)
        }
        return frames
    }

    private fun drawEyelid(canvas: Canvas, eyePos: PointF, closeness: Float, eyeRadius: Float) {
        val paint = Paint().apply {
            isAntiAlias = true
            color = Color.argb((closeness * 255).toInt(), 200, 170, 140)
        }
        canvas.drawOval(RectF(
            eyePos.x - eyeRadius,
            eyePos.y - eyeRadius,
            eyePos.x + eyeRadius,
            eyePos.y - eyeRadius + (eyeRadius * 2 * closeness)
        ), paint)
    }

    suspend fun autoBlinkLoop(
        getBitmap: () -> Bitmap?,
        getFaceData: () -> FaceData?,
        getEyePositions: () -> Pair<PointF, PointF>?,
        onFrameReady: (Bitmap) -> Unit
    ) {
        while (true) {
            delay((2000L..5000L).random())
            val bitmap = getBitmap() ?: continue
            val faceData = getFaceData() ?: FaceData(true, 1f, 1f, 0f, 0f)
            val eyePos = getEyePositions() ?: Pair(
                PointF(bitmap.width * 0.35f, bitmap.height * 0.4f),
                PointF(bitmap.width * 0.65f, bitmap.height * 0.4f)
            )
            generateBlinkFrames(bitmap, faceData, eyePos.first, eyePos.second)
                .forEach { frame -> onFrameReady(frame); delay(22) }
        }
    }
}

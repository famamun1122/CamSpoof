package com.camspoof.camera

import android.content.Context
import android.graphics.*

class FrameInjector(private val context: Context) {
    var panX = 0f
    var panY = 0f
    var zoomScale = 1.0f

    fun pushFrame(bitmap: Bitmap) {
        val processed = applyTransform(bitmap)
        VirtualCameraSession.pushBitmap(processed)
    }

    private fun applyTransform(bitmap: Bitmap): Bitmap {
        val matrix = Matrix()
        matrix.postScale(zoomScale, zoomScale, bitmap.width / 2f, bitmap.height / 2f)
        matrix.postTranslate(panX, panY)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

object VirtualCameraSession {
    var frameInjectorRef: FrameInjector? = null
    private var outputBitmap: Bitmap? = null
    private val listeners = mutableListOf<(Bitmap) -> Unit>()

    fun pushBitmap(bitmap: Bitmap) {
        outputBitmap = bitmap
        listeners.forEach { it(bitmap) }
    }

    fun addListener(listener: (Bitmap) -> Unit) = listeners.add(listener)
    fun removeListener(listener: (Bitmap) -> Unit) = listeners.remove(listener)
    fun getLatestFrame() = outputBitmap
}

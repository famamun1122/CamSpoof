package com.camspoof.render

import android.graphics.*
import com.camspoof.ml.FaceData

class PhotoRenderer {
    fun applyParallax(
        bitmap: Bitmap,
        faceData: FaceData,
        directionX: Float,
        directionY: Float
    ): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        return if (faceData.hasFace) {
            val matrix = Matrix()
            matrix.postRotate(directionX * 15f, bitmap.width / 2f, bitmap.height / 2f)
            canvas.drawBitmap(bitmap, matrix, paint)
            result
        } else {
            val strength = 30f
            val topHalf = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height / 2)
            val bottomHalf = Bitmap.createBitmap(
                bitmap, 0, bitmap.height / 2, bitmap.width, bitmap.height / 2)
            canvas.drawBitmap(bottomHalf, 0f, bitmap.height / 2f, paint)
            canvas.drawBitmap(topHalf, directionX * strength, directionY * strength, paint)
            result
        }
    }
}

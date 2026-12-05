package com.camspoof.camera

import android.app.*
import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class VirtualCameraService : Service() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isRunning = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotification())
        val mediaUri = intent?.getStringExtra("media_uri") ?: return START_NOT_STICKY
        val mediaType = intent.getStringExtra("media_type") ?: return START_NOT_STICKY
        val injector = FrameInjector(this)
        VirtualCameraSession.frameInjectorRef = injector
        isRunning = true
        scope.launch {
            if (mediaType == "photo") injectPhoto(Uri.parse(mediaUri), injector)
            else injectVideo(Uri.parse(mediaUri), injector)
        }
        return START_STICKY
    }

    private suspend fun injectPhoto(uri: Uri, injector: FrameInjector) {
        val bitmap = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return
        while (isRunning) {
            injector.pushFrame(bitmap)
            delay(33)
        }
    }

    private suspend fun injectVideo(uri: Uri, injector: FrameInjector) {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(this, uri)
        val duration = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
        val frameInterval = 1000000L / 30L
        while (isRunning) {
            var timeUs = 0L
            while (timeUs < duration * 1000 && isRunning) {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?.let { injector.pushFrame(it) }
                timeUs += frameInterval
                delay(33)
            }
        }
        retriever.release()
    }

    private fun buildNotification(): Notification {
        val channelId = "camspoof_channel"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(
                channelId, "CamSpoof Active", NotificationManager.IMPORTANCE_LOW))
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("CamSpoof")
            .setContentText("Virtual camera active")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

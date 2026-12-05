package com.camspoof.ui

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.IBinder
import android.view.*
import android.widget.*
import com.camspoof.camera.VirtualCameraSession
import com.camspoof.ml.EyeBlinkAnimator
import com.camspoof.ml.FaceAnalyzer
import com.camspoof.render.PhotoRenderer
import kotlinx.coroutines.*

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val faceAnalyzer = FaceAnalyzer()
    private val blinkAnimator = EyeBlinkAnimator()
    private val photoRenderer = PhotoRenderer()
    private var mediaType = "photo"
    private var autoBlinkJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        mediaType = intent?.getStringExtra("media_type") ?: "photo"
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        setupOverlay()
        return START_STICKY
    }

    private fun setupOverlay() {
        val inflater = LayoutInflater.from(this)
        overlayView = inflater.inflate(
            resources.getIdentifier("overlay_controls", "layout", packageName), null
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = 100 }

        fun btn(id: String) = overlayView.findViewById<ImageButton>(
            resources.getIdentifier(id, "id", packageName)
        )

        btn("btn_up").setOnClickListener { handleDirection(0f, -1f) }
        btn("btn_down").setOnClickListener { handleDirection(0f, 1f) }
        btn("btn_left").setOnClickListener { handleDirection(-1f, 0f) }
        btn("btn_right").setOnClickListener { handleDirection(1f, 0f) }
        btn("btn_zoom_in").setOnClickListener {
            VirtualCameraSession.frameInjectorRef?.let {
                it.zoomScale = (it.zoomScale + 0.1f).coerceAtMost(3f)
            }
        }
        btn("btn_zoom_out").setOnClickListener {
            VirtualCameraSession.frameInjectorRef?.let {
                it.zoomScale = (it.zoomScale - 0.1f).coerceAtLeast(0.5f)
            }
        }

        if (mediaType == "photo") {
            btn("btn_blink").apply {
                visibility = View.VISIBLE
                setOnClickListener { triggerBlink() }
            }
            overlayView.findViewById<Switch>(
                resources.getIdentifier("switch_auto_blink", "id", packageName)
            ).apply {
                visibility = View.VISIBLE
                setOnCheckedChangeListener { _, checked ->
                    if (checked) startAutoBlink() else autoBlinkJob?.cancel()
                }
            }
        }
        windowManager.addView(overlayView, params)
    }

    private fun handleDirection(x: Float, y: Float) {
        val injector = VirtualCameraSession.frameInjectorRef ?: return
        val bitmap = VirtualCameraSession.getLatestFrame() ?: return
        if (mediaType == "video") {
            injector.panX += x * 20f
            injector.panY += y * 20f
        } else {
            scope.launch(Dispatchers.IO) {
                faceAnalyzer.analyze(bitmap) { faceData ->
                    val rendered = photoRenderer.applyParallax(bitmap, faceData, x, y)
                    VirtualCameraSession.pushBitmap(rendered)
                }
            }
        }
    }

    private fun triggerBlink() {
        scope.launch(Dispatchers.IO) {
            val bitmap = VirtualCameraSession.getLatestFrame() ?: return@launch
            faceAnalyzer.analyze(bitmap) { faceData ->
                if (!faceData.hasFace) return@analyze
                val leftEye = PointF(bitmap.width * 0.35f, bitmap.height * 0.4f)
                val rightEye = PointF(bitmap.width * 0.65f, bitmap.height * 0.4f)
                val frames = blinkAnimator.generateBlinkFrames(bitmap, faceData, leftEye, rightEye)
                frames.forEach { frame ->
                    VirtualCameraSession.pushBitmap(frame)
                    Thread.sleep(22)
                }
            }
        }
    }

    private fun startAutoBlink() {
        autoBlinkJob = scope.launch(Dispatchers.IO) {
            blinkAnimator.autoBlinkLoop(
                getBitmap = { VirtualCameraSession.getLatestFrame() },
                getFaceData = { null },
                getEyePositions = {
                    val bmp = VirtualCameraSession.getLatestFrame() ?: return@autoBlinkLoop
                    Pair(
                        PointF(bmp.width * 0.35f, bmp.height * 0.4f),
                        PointF(bmp.width * 0.65f, bmp.height * 0.4f)
                    )
                },
                onFrameReady = { VirtualCameraSession.pushBitmap(it) }
            )
        }
    }

    override fun onDestroy() {
        scope.cancel()
        faceAnalyzer.close()
        if (::overlayView.isInitialized) windowManager.removeView(overlayView)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

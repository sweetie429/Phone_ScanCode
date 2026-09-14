package com.smartscan.ime.scanner

import android.content.Context
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.smartscan.ime.model.ScanSettings
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import timber.log.Timber

class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val settingsProvider: () -> ScanSettings,
    private val onBarcode: (ScanResult) -> Unit
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var analysis: ImageAnalysis? = null
    private var analyzer: BarcodeAnalyzer? = null
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    var isRunning: Boolean = false
        private set

    fun start() {
        if (isRunning) return

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                val provider = providerFuture.get()
                cameraProvider = provider
                bind(provider)
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun stop() {
        isRunning = false
        analysis?.clearAnalyzer()
        analyzer?.close()
        analyzer = null
        analysis = null
        cameraProvider?.unbindAll()
        camera = null
    }

    fun destroy() {
        stop()
        analysisExecutor.shutdown()
    }

    fun updateRotation() {
        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        analysis?.targetRotation = rotation
    }

    fun toggleTorch(): Boolean {
        val current = camera?.cameraInfo?.torchState?.value == TorchState.ON
        val next = !current
        camera?.cameraControl?.enableTorch(next)
        return next
    }

    private fun bind(provider: ProcessCameraProvider) {
        provider.unbindAll()

        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        val preview = Preview.Builder()
            .setTargetRotation(rotation)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        val barcodeAnalyzer = BarcodeAnalyzer(
            settingsProvider = settingsProvider,
            previewSizeProvider = { previewView.width to previewView.height },
            previewTransformProvider = { previewView.outputTransform },
            onBarcode = onBarcode
        )
        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetRotation(rotation)
            .build()
            .also { it.setAnalyzer(analysisExecutor, barcodeAnalyzer) }

        analyzer = barcodeAnalyzer
        analysis = imageAnalysis

        camera = try {
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
        } catch (error: RuntimeException) {
            Timber.e(error, "Camera binding failed")
            null
        }

        isRunning = camera != null
        triggerCenterMetering()
    }

    private fun triggerCenterMetering() {
        val width = previewView.width.takeIf { it > 0 } ?: return
        val height = previewView.height.takeIf { it > 0 } ?: return
        val factory = SurfaceOrientedMeteringPointFactory(width.toFloat(), height.toFloat())
        val point = factory.createPoint(width / 2f, height / 2f)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }
}

package com.smartscan.ime.scanner

import android.graphics.Rect
import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import androidx.camera.view.transform.OutputTransform
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.smartscan.ime.model.ScanSettings
import java.util.concurrent.atomic.AtomicBoolean
import timber.log.Timber

class BarcodeAnalyzer(
    private val settingsProvider: () -> ScanSettings,
    private val previewSizeProvider: () -> Pair<Int, Int>,
    private val previewTransformProvider: () -> OutputTransform?,
    private val onBarcode: (ScanResult) -> Unit
) : ImageAnalysis.Analyzer {
    private val imageProxyTransformFactory = ImageProxyTransformFactory().apply {
        setUsingCropRect(true)
        setUsingRotationDegrees(true)
    }
    private val processing = AtomicBoolean(false)
    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_PDF417,
                Barcode.FORMAT_AZTEC,
                Barcode.FORMAT_DATA_MATRIX
            )
            .build()
    )

    private var lastRawValue: String? = null
    private var lastEmittedAt: Long = 0L

    override fun analyze(imageProxy: ImageProxy) {
        if (!processing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            processing.set(false)
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val barcode = barcodes.firstOrNull { barcode ->
                    !barcode.rawValue.isNullOrBlank() && isInsideScanFrame(barcode.boundingBox, imageProxy)
                } ?: return@addOnSuccessListener
                val rawValue = barcode.rawValue.orEmpty()
                if (canEmit(rawValue)) {
                    onBarcode(
                        ScanResult(
                            text = rawValue,
                            format = barcode.format.toBarcodeFormatName()
                        )
                    )
        }
    }
            .addOnFailureListener { error ->
                Timber.w(error, "Barcode analysis failed")
            }
            .addOnCompleteListener {
                processing.set(false)
                imageProxy.close()
            }
    }

    fun close() {
        scanner.close()
    }

    private fun canEmit(rawValue: String): Boolean {
        val now = System.currentTimeMillis()
        val delay = settingsProvider().scanDelayMs.coerceAtLeast(1L)
        if (lastRawValue == rawValue && now - lastEmittedAt < delay) {
            return false
        }
        lastRawValue = rawValue
        lastEmittedAt = now
        return true
    }

    private fun isInsideScanFrame(boundingBox: Rect?, imageProxy: ImageProxy): Boolean {
        if (boundingBox == null) {
            return false
        }

        val previewSize = previewSizeProvider()
        val previewWidth = previewSize.first.takeIf { it > 0 } ?: return false
        val previewHeight = previewSize.second.takeIf { it > 0 } ?: return false
        val previewTransform = previewTransformProvider() ?: return false
        val imageTransform = imageProxyTransformFactory.getOutputTransform(imageProxy) ?: return false
        val previewBarcodeRect = RectF(boundingBox)

        CoordinateTransform(imageTransform, previewTransform).mapRect(previewBarcodeRect)

        val scanFrame = ScanOverlayView.scanFrame(previewWidth.toFloat(), previewHeight.toFloat())
        return scanFrame.contains(previewBarcodeRect.centerX(), previewBarcodeRect.centerY()) &&
            insideRatio(previewBarcodeRect, scanFrame) >= MIN_BARCODE_INSIDE_FRAME_RATIO
    }

    private fun insideRatio(rect: RectF, container: RectF): Float {
        val intersection = RectF(rect)
        if (!intersection.intersect(container)) {
            return 0f
        }

        val rectArea = (rect.width() * rect.height()).takeIf { it > 0f } ?: return 0f
        return (intersection.width() * intersection.height()) / rectArea
    }

    private companion object {
        const val MIN_BARCODE_INSIDE_FRAME_RATIO = 0.7f
    }
}

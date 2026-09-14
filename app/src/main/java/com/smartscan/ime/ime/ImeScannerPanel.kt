package com.smartscan.ime.ime

import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.lifecycle.LifecycleOwner
import com.smartscan.ime.R
import com.smartscan.ime.databinding.ViewImeScannerPanelBinding
import com.smartscan.ime.model.ScanSettings
import com.smartscan.ime.scanner.CameraManager
import com.smartscan.ime.scanner.ScanResult

class ImeScannerPanel(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    settingsProvider: () -> ScanSettings,
    private val onBarcode: (ScanResult) -> Unit,
    private val onClose: () -> Unit
) : FrameLayout(context) {
    private val binding = ViewImeScannerPanelBinding.inflate(LayoutInflater.from(context), this, true)
    private val cameraManager = CameraManager(
        context = context.applicationContext,
        lifecycleOwner = lifecycleOwner,
        previewView = binding.previewView,
        settingsProvider = settingsProvider,
        onBarcode = { result -> post { onBarcode(result) } }
    )

    init {
        binding.closeButton.setOnClickListener { onClose() }
        binding.torchButton.setOnClickListener {
            val torchOn = cameraManager.toggleTorch()
            binding.torchButton.setImageResource(
                if (torchOn) R.drawable.ic_flash_off_24 else R.drawable.ic_flash_on_24
            )
        }
    }

    fun start() {
        binding.statusText.setText(R.string.scan_status_ready)
        binding.footerText.setText(R.string.scan_status_ready)
        cameraManager.start()
    }

    fun stop() {
        cameraManager.stop()
    }

    fun destroy() {
        cameraManager.destroy()
    }

    fun showSuccess(result: ScanResult, count: Int) {
        binding.statusText.text = context.getString(
            R.string.scan_status_success,
            result.format,
            count
        )
        binding.footerText.text = result.text
    }
}

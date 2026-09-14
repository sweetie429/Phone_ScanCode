package com.smartscan.ime.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import com.smartscan.ime.R
import com.smartscan.ime.appContainer
import com.smartscan.ime.databinding.ActivityScannerBinding
import com.smartscan.ime.model.ScanSettings
import com.smartscan.ime.util.ScanResultBus
import kotlinx.coroutines.launch

class ScannerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityScannerBinding
    private lateinit var cameraManager: CameraManager
    private lateinit var feedback: ScannerFeedback
    private var currentSettings = ScanSettings()
    private var singleScanAccepted = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val viewModel: ScannerViewModel by viewModels {
        ScannerViewModel.Factory(appContainer.settingsRepository)
    }

    private val cameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            showPermissionDenied()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        feedback = ScannerFeedback(this)
        cameraManager = CameraManager(
            context = this,
            lifecycleOwner = this,
            previewView = binding.previewView,
            settingsProvider = { currentSettings },
            onBarcode = ::handleBarcode
        )

        binding.closeButton.setOnClickListener { finish() }
        binding.torchButton.setOnClickListener {
            val torchOn = cameraManager.toggleTorch()
            binding.torchButton.setImageResource(
                if (torchOn) R.drawable.ic_flash_off_24 else R.drawable.ic_flash_on_24
            )
        }

        observeState()
        ensureCameraPermission()
    }

    override fun onResume() {
        super.onResume()
        if (hasCameraPermission() && !cameraManager.isRunning && !singleScanAccepted) {
            startCamera()
        }
    }

    override fun onPause() {
        if (!currentSettings.keepCameraAlive) {
            cameraManager.stop()
        }
        super.onPause()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        cameraManager.updateRotation()
    }

    override fun onDestroy() {
        cameraManager.destroy()
        feedback.release()
        super.onDestroy()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.settings.collect { settings ->
                        currentSettings = settings
                    }
                }
                launch {
                    viewModel.uiState.collect { state ->
                        if (state.scanCount > 0) {
                            binding.statusText.text = getString(
                                R.string.scan_status_success,
                                state.lastFormat,
                                state.scanCount
                            )
                        }
                    }
                }
            }
        }
    }

    private fun ensureCameraPermission() {
        if (hasCameraPermission()) {
            startCamera()
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {
        binding.statusText.setText(R.string.scan_status_ready)
        cameraManager.start()
    }

    private fun handleBarcode(result: ScanResult) {
        runOnUiThread {
            if (!currentSettings.continuousScan && singleScanAccepted) {
                return@runOnUiThread
            }

            viewModel.onScanResult(result)
            feedback.play(currentSettings)

            if (!currentSettings.continuousScan) {
                singleScanAccepted = true
                if (currentSettings.autoCloseScanner) {
                    closeScannerAndNotifyInput(result)
                } else {
                    ScanResultBus.publish(result)
                    cameraManager.stop()
                    binding.statusText.text = getString(R.string.scan_status_single_done, result.format)
                }
            } else {
                ScanResultBus.publish(result)
            }
        }
    }

    private fun showPermissionDenied() {
        binding.statusText.setText(R.string.camera_permission_denied)
        Snackbar.make(binding.root, R.string.camera_permission_denied, Snackbar.LENGTH_INDEFINITE)
            .setAction(R.string.open_system_settings) {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                    )
                )
            }
            .show()
    }

    private fun closeScannerAndNotifyInput(result: ScanResult) {
        ScanResultBus.enqueue(result)
        cameraManager.stop()
        mainHandler.postDelayed(
            { ScanResultBus.notifyPending() },
            RETURN_TO_INPUT_DELAY_MS
        )
        finishAndRemoveTask()
    }

    private companion object {
        const val RETURN_TO_INPUT_DELAY_MS = 450L
    }
}

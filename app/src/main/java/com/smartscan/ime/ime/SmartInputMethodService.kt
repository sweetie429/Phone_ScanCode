package com.smartscan.ime.ime

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.view.ContextThemeWrapper
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.inputmethodservice.InputMethodService
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.smartscan.ime.R
import com.smartscan.ime.appContainer
import com.smartscan.ime.model.ScanSettings
import com.smartscan.ime.scanner.ScanResult
import com.smartscan.ime.scanner.ScannerFeedback
import com.smartscan.ime.scanner.ScannerActivity
import com.smartscan.ime.settings.SettingsActivity
import com.smartscan.ime.util.ScanResultBus
import com.smartscan.ime.util.ScanResultProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

class SmartInputMethodService : InputMethodService(), KeyboardView.Callback, LifecycleOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val processor = ScanResultProcessor()
    private var settings = ScanSettings()
    private var keyboardView: KeyboardView? = null
    private var inlineScannerPanel: ImeScannerPanel? = null
    private lateinit var feedback: ScannerFeedback
    private var inlineScanCount = 0
    private var pendingCommitJob: Job? = null
    private var restoreKeyboardJob: Job? = null
    private var restoreKeyboardDeadlineAt = 0L
    private var pendingRetryCount = 0

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        feedback = ScannerFeedback(this)
        observeSettings()
        observeScanResults()
    }

    override fun onCreateInputView(): View {
        val themedContext = ContextThemeWrapper(this, R.style.Theme_SmartScanIME_IME)
        return KeyboardView(themedContext).apply {
            callback = this@SmartInputMethodService
            keyboardView = this
        }
    }

    override fun onEvaluateInputViewShown(): Boolean {
        return true
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        return false
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        schedulePendingCommit(delayMs = 80L, resetRetries = true)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        schedulePendingCommit(delayMs = 80L, resetRetries = true)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        schedulePendingCommit(delayMs = 80L, resetRetries = true)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        scheduleRestoreIfWithinGracePeriod()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        closeInlineScanner(showKeyboard = false)
        scheduleRestoreIfWithinGracePeriod()
    }

    override fun onDestroy() {
        closeInlineScanner(showKeyboard = false)
        pendingCommitJob?.cancel()
        restoreKeyboardJob?.cancel()
        feedback.release()
        serviceScope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    override fun onCommitText(text: String): Boolean {
        return currentInputConnection?.commitText(text, 1) == true
    }

    override fun onSetComposingText(text: String): Boolean {
        return currentInputConnection?.setComposingText(text, 1) == true
    }

    override fun onCommitComposingText(text: String): Boolean {
        val connection = currentInputConnection ?: return false
        connection.beginBatchEdit()
        val composed = connection.setComposingText(text, 1)
        if (composed) {
            connection.finishComposingText()
        }
        val committed = if (composed) true else connection.commitText(text, 1)
        connection.endBatchEdit()
        return committed
    }

    override fun onFinishComposingText(): Boolean {
        return currentInputConnection?.finishComposingText() == true
    }

    override fun onBackspace() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    override fun onClearInput() {
        val connection = currentInputConnection ?: return
        val extractedText = connection.getExtractedText(ExtractedTextRequest(), 0)
        connection.beginBatchEdit()
        if (extractedText?.text != null) {
            val textLength = extractedText.text.length
            val selectionStart = extractedText.selectionStart.coerceIn(0, textLength)
            val selectionEnd = extractedText.selectionEnd.coerceIn(selectionStart, textLength)
            connection.deleteSurroundingText(selectionStart, textLength - selectionEnd)
        } else {
            connection.deleteSurroundingText(Int.MAX_VALUE, Int.MAX_VALUE)
        }
        connection.endBatchEdit()
    }

    override fun onEnter() {
        sendHardwareKey(KeyEvent.KEYCODE_ENTER)
    }

    override fun onLanguage() {
        getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
    }

    override fun onOpenSettings() {
        startActivity(
            Intent(this, SettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    override fun onScan() {
        if (hasCameraPermission()) {
            openInlineScanner()
            return
        }

        startActivity(
            Intent(this, ScannerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        )
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    private fun openInlineScanner() {
        val view = keyboardView ?: return
        inlineScanCount = 0
        restoreKeyboardJob?.cancel()
        restoreKeyboardDeadlineAt = 0L

        val panel = inlineScannerPanel ?: ImeScannerPanel(
            context = view.context,
            lifecycleOwner = this,
            settingsProvider = { settings },
            onBarcode = ::handleInlineScanResult,
            onClose = { closeInlineScanner(showKeyboard = true) }
        ).also { inlineScannerPanel = it }

        view.showScanner(panel)
        panel.start()
    }

    private fun closeInlineScanner(showKeyboard: Boolean) {
        inlineScannerPanel?.destroy()
        inlineScannerPanel = null
        keyboardView?.showKeyboard()
        if (showKeyboard) {
            requestShowSelf(0)
            runCatching { showWindow(true) }
                .onFailure { error -> Timber.w(error, "Unable to show keyboard after inline scanner") }
        }
    }

    private fun handleInlineScanResult(result: ScanResult) {
        val connection = currentInputConnection ?: return
        val committed = commitScanResult(connection, result) ?: return
        if (!committed) {
            return
        }

        inlineScanCount++
        inlineScannerPanel?.showSuccess(result, inlineScanCount)
        feedback.play(settings)

        if (!settings.continuousScan) {
            closeInlineScanner(showKeyboard = true)
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            appContainer.settingsRepository.settings.collect { current ->
                settings = current
            }
        }
    }

    private fun observeScanResults() {
        serviceScope.launch {
            ScanResultBus.signals.collect {
                schedulePendingCommit(delayMs = 120L, resetRetries = true)
            }
        }
    }

    private fun schedulePendingCommit(delayMs: Long, resetRetries: Boolean = false) {
        if (!ScanResultBus.hasPending()) {
            return
        }
        if (resetRetries) {
            pendingRetryCount = 0
        }
        pendingCommitJob?.cancel()
        pendingCommitJob = serviceScope.launch {
            delay(delayMs)
            commitPendingScans()
        }
    }

    private fun commitPendingScans() {
        val connection = currentInputConnection
        if (connection == null) {
            retryPendingCommit("InputConnection is not ready")
            return
        }

        var committedCount = 0
        var shouldRestoreKeyboard = false
        while (committedCount < MAX_PENDING_COMMITS_PER_PASS) {
            val result = ScanResultBus.peek() ?: return
            val now = System.currentTimeMillis()
            val processed = processor.process(
                rawText = result.text,
                settings = settings,
                now = now,
                rememberAccepted = false
            )

            if (processed == null) {
                ScanResultBus.removeHead()
                continue
            }

            val committed = commitProcessedScan(connection, result, processed, now)
            if (!committed) {
                retryPendingCommit("InputConnection refused scan commit")
                return
            }

            ScanResultBus.removeHead()
            committedCount++
            shouldRestoreKeyboard = shouldRestoreKeyboard || shouldRestoreKeyboardAfterScan()
        }

        if (ScanResultBus.hasPending()) {
            schedulePendingCommit(delayMs = 50L)
        } else if (shouldRestoreKeyboard) {
            restoreKeyboardAfterScan()
        }
    }

    private fun shouldRestoreKeyboardAfterScan(): Boolean {
        return settings.autoCloseScanner && !settings.continuousScan
    }

    private fun restoreKeyboardAfterScan() {
        restoreKeyboardDeadlineAt = System.currentTimeMillis() + RESTORE_KEYBOARD_GRACE_PERIOD_MS
        restoreKeyboardJob?.cancel()
        restoreKeyboardJob = serviceScope.launch {
            RESTORE_KEYBOARD_DELAYS_MS.forEach { delayMs ->
                delay(delayMs)
                requestKeyboardWindow()
            }
        }
    }

    private fun scheduleRestoreIfWithinGracePeriod() {
        if (System.currentTimeMillis() >= restoreKeyboardDeadlineAt) {
            return
        }
        restoreKeyboardJob?.cancel()
        restoreKeyboardJob = serviceScope.launch {
            delay(HIDDEN_WINDOW_RESTORE_DELAY_MS)
            requestKeyboardWindow()
        }
    }

    private fun requestKeyboardWindow() {
        if (currentInputConnection == null || System.currentTimeMillis() >= restoreKeyboardDeadlineAt) {
            return
        }

        requestShowSelf(0)
        requestShowSelf(InputMethodManager.SHOW_IMPLICIT)
        runCatching { showWindow(true) }
            .onFailure { error -> Timber.w(error, "Unable to restore IME window") }
    }

    private fun retryPendingCommit(reason: String) {
        if (pendingRetryCount < MAX_PENDING_RETRY_COUNT) {
            pendingRetryCount++
            schedulePendingCommit(delayMs = 250L)
        } else {
            Timber.w("%s, pending scan will wait for next input focus", reason)
        }
    }

    private fun commitScanResult(connection: InputConnection, result: ScanResult): Boolean? {
        val now = System.currentTimeMillis()
        val processed = processor.process(
            rawText = result.text,
            settings = settings,
            now = now,
            rememberAccepted = false
        ) ?: return null

        return commitProcessedScan(connection, result, processed, now)
    }

    private fun commitProcessedScan(
        connection: InputConnection,
        result: ScanResult,
        processed: com.smartscan.ime.util.ProcessedScan,
        timestamp: Long
    ): Boolean {
        val committed = connection.commitText(processed.committedText, 1)
        if (!committed) {
            return false
        }

        processor.remember(processed.coreText, timestamp)

        if (settings.autoEnter) {
            sendHardwareKey(connection, KeyEvent.KEYCODE_ENTER)
        }
        if (settings.autoTab) {
            sendHardwareKey(connection, KeyEvent.KEYCODE_TAB)
        }

        serviceScope.launch(Dispatchers.IO) {
            appContainer.historyRepository.add(
                content = processed.committedText,
                format = result.format
            )
        }
        return true
    }

    private fun sendHardwareKey(keyCode: Int) {
        val connection = currentInputConnection ?: return
        sendHardwareKey(connection, keyCode)
    }

    private fun sendHardwareKey(connection: InputConnection, keyCode: Int) {
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private companion object {
        const val MAX_PENDING_COMMITS_PER_PASS = 16
        const val MAX_PENDING_RETRY_COUNT = 20
        const val RESTORE_KEYBOARD_GRACE_PERIOD_MS = 3_000L
        const val HIDDEN_WINDOW_RESTORE_DELAY_MS = 160L
        val RESTORE_KEYBOARD_DELAYS_MS = longArrayOf(120L, 240L, 480L, 960L)
    }
}

package com.smartscan.ime.ime

import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START
import com.google.android.material.button.MaterialButton
import com.smartscan.ime.R
import com.smartscan.ime.databinding.ViewImeKeyboardBinding
import com.smartscan.ime.ime.engine.ChineseCandidate
import com.smartscan.ime.ime.engine.ChineseInputState
import com.smartscan.ime.ime.engine.HybridChineseInputEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    interface Callback {
        fun onCommitText(text: String): Boolean
        fun onSetComposingText(text: String): Boolean
        fun onCommitComposingText(text: String): Boolean
        fun onFinishComposingText(): Boolean
        fun onBackspace()
        fun onClearInput()
        fun onEnter()
        fun onLanguage()
        fun onOpenSettings()
        fun onScan()
    }

    private val binding = ViewImeKeyboardBinding.inflate(LayoutInflater.from(context), this, true)
    private val controller = KeyboardController()
    private val viewScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val keyBackground = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.keyboard_key_background))
    private val keyForeground = ContextCompat.getColor(context, R.color.keyboard_key_foreground)
    private val actionBackground = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.keyboard_action_background))
    private val scanBackground = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.keyboard_scan_background))
    private val scanForeground = ContextCompat.getColor(context, R.color.keyboard_scan_foreground)
    private val chineseEngine = HybridChineseInputEngine(context.applicationContext)
    private var currentState = KeyboardState()
    private var pinyinBuffer = ""
    private var candidateItems = emptyList<ChineseCandidate>()
    private var targetHasComposingText = false

    var callback: Callback? = null

    init {
        orientation = VERTICAL
        viewScope.launch {
            controller.state.collect { state ->
                val shouldClearComposing = pinyinBuffer.isNotEmpty() &&
                    (state.inputLanguage != InputLanguage.CHINESE || state.mode != KeyboardMode.LETTERS)
                currentState = state
                if (shouldClearComposing) {
                    clearPinyinBuffer(finishComposing = true)
                } else {
                    updateCandidateBar()
                }
                render(controller.rows(state))
            }
        }
    }

    override fun onDetachedFromWindow() {
        viewScope.cancel()
        super.onDetachedFromWindow()
    }

    private fun render(rows: List<List<KeySpec>>) {
        binding.keyboardRowsContainer.removeAllViews()
        rows.forEach { row ->
            val rowView = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                isBaselineAligned = false
                weightSum = row.sumOf { it.weight.toDouble() }.toFloat()
            }
            val rowParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(currentState.heightLevel.rowHeightDp)
            ).apply {
                topMargin = dp(2)
                bottomMargin = dp(2)
            }
            binding.keyboardRowsContainer.addView(rowView, rowParams)

            row.forEach { key ->
                rowView.addView(createButton(key), LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, key.weight).apply {
                    leftMargin = dp(2)
                    rightMargin = dp(2)
                })
            }
        }
    }

    fun showScanner(scannerView: View) {
        binding.scannerContainer.updateLayoutParams<FrameLayout.LayoutParams> {
            height = scannerHeight()
        }
        if (scannerView.parent != binding.scannerContainer) {
            binding.scannerContainer.removeAllViews()
            binding.scannerContainer.addView(
                scannerView,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        }
        binding.typingContainer.isVisible = false
        binding.scannerContainer.isVisible = true
        requestLayout()
    }

    fun showKeyboard() {
        binding.scannerContainer.removeAllViews()
        binding.scannerContainer.isVisible = false
        binding.scannerContainer.updateLayoutParams<FrameLayout.LayoutParams> {
            height = 0
        }
        binding.typingContainer.isVisible = true
        requestLayout()
    }

    private fun createButton(key: KeySpec): MaterialButton {
        return MaterialButton(context).apply {
            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(8)
            gravity = Gravity.CENTER
            isAllCaps = false
            text = key.label
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            textSize = when {
                key.label.length <= 1 -> 20f
                key.label.length <= 5 -> 14f
                else -> 12f
            }
            setPadding(dp(2), 0, dp(2), 0)
            setTextColor(if (key.action == KeyAction.SCAN) scanForeground else keyForeground)
            backgroundTintList = when (key.action) {
                KeyAction.SCAN -> scanBackground
                KeyAction.BACKSPACE,
                KeyAction.ENTER,
                KeyAction.SHIFT,
                KeyAction.MODE_LETTERS,
                KeyAction.MODE_NUMBERS,
                KeyAction.MODE_SYMBOLS,
                KeyAction.LANGUAGE,
                KeyAction.SETTINGS -> actionBackground
                else -> keyBackground
            }
            key.iconRes?.let { iconId ->
                icon = AppCompatResources.getDrawable(context, iconId)
                iconGravity = ICON_GRAVITY_TEXT_START
                iconPadding = 0
                iconSize = if (key.action == KeyAction.SCAN) dp(32) else dp(22)
            }
            contentDescription = when (key.action) {
                KeyAction.SCAN -> context.getString(R.string.action_scan)
                KeyAction.SETTINGS -> context.getString(R.string.action_settings)
                KeyAction.BACKSPACE -> context.getString(R.string.action_backspace)
                KeyAction.HEIGHT -> context.getString(R.string.action_keyboard_height)
                KeyAction.TOGGLE_CHINESE -> context.getString(R.string.action_chinese_toggle)
                else -> key.label
            }
            if (key.action == KeyAction.BACKSPACE) {
                configureBackspaceGesture(this, key)
            } else {
                setOnClickListener {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    handleKeyClick(key)
                }
            }
        }
    }

    private fun configureBackspaceGesture(button: MaterialButton, key: KeySpec) {
        var downY = 0f
        var longPressReady = false
        var clearTriggered = false
        val longPressRunnable = Runnable {
            longPressReady = true
            button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        fun triggerClearInput(view: View) {
            clearTriggered = true
            view.removeCallbacks(longPressRunnable)
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            clearPinyinBuffer(finishComposing = true)
            callback?.onClearInput()
        }

        button.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    longPressReady = false
                    clearTriggered = false
                    view.isPressed = true
                    view.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (longPressReady && !clearTriggered && downY - event.rawY >= dp(CLEAR_INPUT_SWIPE_UP_DP)) {
                        triggerClearInput(view)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.removeCallbacks(longPressRunnable)
                    view.isPressed = false
                    if (longPressReady && !clearTriggered && downY - event.rawY >= dp(CLEAR_INPUT_SWIPE_UP_DP)) {
                        triggerClearInput(view)
                    } else if (!longPressReady && !clearTriggered) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        handleKeyClick(key)
                    }
                    longPressReady = false
                    clearTriggered = false
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.removeCallbacks(longPressRunnable)
                    view.isPressed = false
                    longPressReady = false
                    clearTriggered = false
                    true
                }
                else -> true
            }
        }
    }

    private fun handleKeyClick(key: KeySpec) {
        if (handleChineseKey(key)) {
            return
        }

        val command = controller.handle(key)
        if (command == KeyboardCommand.LanguageModeChanged) {
            clearPinyinBuffer(finishComposing = true)
        }
        dispatch(command)
    }

    private fun handleChineseKey(key: KeySpec): Boolean {
        if (currentState.inputLanguage != InputLanguage.CHINESE || currentState.mode != KeyboardMode.LETTERS) {
            return false
        }

        when (key.action) {
            KeyAction.TEXT -> {
                val letter = key.output.lowercase()
                if (letter.length == 1 && letter[0] in 'a'..'z') {
                    applyChineseState(chineseEngine.inputLetter(letter[0]))
                    return true
                }
            }
            KeyAction.BACKSPACE -> {
                if (pinyinBuffer.isNotEmpty() || candidateItems.isNotEmpty()) {
                    applyChineseState(chineseEngine.backspace())
                    return true
                }
            }
            KeyAction.SPACE -> {
                if (pinyinBuffer.isNotEmpty() || candidateItems.isNotEmpty()) {
                    commitCandidate(index = 0)
                    return true
                }
            }
            KeyAction.ENTER -> {
                if (pinyinBuffer.isNotEmpty() || candidateItems.isNotEmpty()) {
                    commitCandidate(index = 0)
                    callback?.onEnter()
                    return true
                }
            }
            else -> Unit
        }
        return false
    }

    private fun updateCandidateBar() {
        val showCandidates = currentState.inputLanguage == InputLanguage.CHINESE &&
            currentState.mode == KeyboardMode.LETTERS &&
            pinyinBuffer.isNotEmpty()

        binding.candidateScroll.isVisible = showCandidates
        binding.candidateScroll.updateLayoutParams<LayoutParams> {
            height = if (showCandidates) dp(currentState.heightLevel.candidateHeightDp) else 0
        }
        binding.candidateContainer.removeAllViews()

        if (!showCandidates) {
            return
        }

        val items = candidateItems.ifEmpty {
            listOf(ChineseCandidate(text = pinyinBuffer, commitText = pinyinBuffer))
        }
        items.distinctBy { it.text to it.commitText }.forEachIndexed { index, candidate ->
            val button = MaterialButton(context).apply {
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                insetTop = 0
                insetBottom = 0
                cornerRadius = dp(8)
                isAllCaps = false
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
                text = when {
                    candidate.text == pinyinBuffer && candidate.comment.isBlank() -> "${candidate.text}'"
                    candidate.comment.isBlank() -> candidate.text
                    else -> "${candidate.text} ${candidate.comment}"
                }
                textSize = if (candidate.text.length <= 2) 18f else 16f
                setTextColor(keyForeground)
                backgroundTintList = if (index == 0 && candidate.text != pinyinBuffer) actionBackground else keyBackground
                setPadding(dp(12), 0, dp(12), 0)
                setOnClickListener {
                    commitCandidate(index)
                }
            }
            binding.candidateContainer.addView(
                button,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
                    leftMargin = dp(2)
                    rightMargin = dp(2)
                }
            )
        }
    }

    private fun applyChineseState(state: ChineseInputState) {
        if (state.committedText.isNotBlank()) {
            commitChineseText(state.committedText)
        }

        pinyinBuffer = state.composingText
        candidateItems = state.candidates
        if (pinyinBuffer.isNotBlank()) {
            targetHasComposingText = callback?.onSetComposingText(pinyinBuffer) == true
        } else if (targetHasComposingText) {
            clearTargetComposingText()
        }
        updateCandidateBar()
    }

    private fun commitCandidate(index: Int) {
        val fallbackText = candidateItems.getOrNull(index)?.commitText ?: pinyinBuffer
        val state = chineseEngine.selectCandidate(index)
        val committedText = state.committedText.ifBlank { fallbackText }
        if (committedText.isNotBlank()) {
            commitChineseText(committedText)
        }
        pinyinBuffer = state.composingText
        candidateItems = state.candidates
        if (pinyinBuffer.isBlank()) {
            targetHasComposingText = false
        }
        updateCandidateBar()
    }

    private fun commitChineseText(text: String): Boolean {
        val committed = if (targetHasComposingText) {
            callback?.onCommitComposingText(text) == true
        } else {
            callback?.onCommitText(text) == true
        }
        if (!committed && targetHasComposingText) {
            finishTargetComposingText()
            return callback?.onCommitText(text) == true
        }
        targetHasComposingText = false
        return committed
    }

    private fun clearPinyinBuffer(finishComposing: Boolean) {
        val hadComposingText = pinyinBuffer.isNotEmpty()
        chineseEngine.reset()
        pinyinBuffer = ""
        candidateItems = emptyList()
        if (finishComposing && hadComposingText && targetHasComposingText) {
            clearTargetComposingText()
        }
        targetHasComposingText = false
        updateCandidateBar()
    }

    private fun finishTargetComposingText() {
        callback?.onFinishComposingText()
        targetHasComposingText = false
    }

    private fun clearTargetComposingText() {
        callback?.onSetComposingText("")
        callback?.onFinishComposingText()
        targetHasComposingText = false
    }

    private fun dispatch(command: KeyboardCommand?) {
        when (command) {
            is KeyboardCommand.Commit -> callback?.onCommitText(command.text)
            KeyboardCommand.Backspace -> callback?.onBackspace()
            KeyboardCommand.Enter -> callback?.onEnter()
            KeyboardCommand.Language -> callback?.onLanguage()
            KeyboardCommand.LanguageModeChanged -> Unit
            KeyboardCommand.Settings -> callback?.onOpenSettings()
            KeyboardCommand.Scan -> callback?.onScan()
            null -> Unit
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun scannerHeight(): Int {
        val screenHeight = resources.displayMetrics.heightPixels
        val maxHeight = (screenHeight * 0.68f).toInt().coerceAtLeast(dp(220))
        val minHeight = minOf(dp(320), maxHeight)
        return dp(460).coerceIn(minHeight, maxHeight)
    }

    private companion object {
        const val CLEAR_INPUT_SWIPE_UP_DP = 36
    }
}

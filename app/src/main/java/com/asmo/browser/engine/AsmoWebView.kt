package com.asmo.browser.engine

import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import kotlin.math.hypot
import org.wpewebkit.wpeview.WPEView

class AsmoWebView : WPEView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val inputMethodManager: InputMethodManager?
        get() = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

    var onScrollDirectionChanged: ((WebScrollDirection) -> Unit)? = null

    private var activeInputState: WebInputState = WebInputState()
    private var activeInputConnection: AsmoInputConnection? = null
    private var cachedBeforeCursor: String = ""
    private var lastEditTimestampMs: Long = 0L
    private var isPollingActive: Boolean = false
    private var lastScrollSeq: Int = 0
    private var isScrollTrackingActive: Boolean = false
    private var scrollStopAtMs: Long = 0L

    private var downX: Float = 0f
    private var downY: Float = 0f
    private var isPotentialTap: Boolean = false

    private val delayedRefreshShort = Runnable { refreshDomInputState(showKeyboardIfEditable = true) }
    private val delayedRefreshLong = Runnable { refreshDomInputState(showKeyboardIfEditable = true) }
    private val focusPollRunnable = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow || !hasWindowFocus() || !isFocused || !activeInputState.editable) {
                isPollingActive = false
                return
            }
            refreshDomInputState(showKeyboardIfEditable = false)
            mainHandler.postDelayed(this, FOCUS_POLL_INTERVAL_MS)
        }
    }
    private val scrollPollRunnable = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow || SystemClock.uptimeMillis() >= scrollStopAtMs) {
                isScrollTrackingActive = false
                return
            }
            pollScrollDirection()
            mainHandler.postDelayed(this, SCROLL_POLL_INTERVAL_MS)
        }
    }

    override fun onCheckIsTextEditor(): Boolean = true

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
        configureEditorInfo(outAttrs, activeInputState)
        val connection = AsmoInputConnection(this)
        activeInputConnection = connection
        refreshDomInputState(showKeyboardIfEditable = false)
        return connection
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!isFocused) {
                    requestFocus()
                }
                downX = ev.x
                downY = ev.y
                isPotentialTap = true
                cancelDelayedRefreshes()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                isPotentialTap = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (hypot(ev.x - downX, ev.y - downY) > touchSlop) {
                    isPotentialTap = false
                    scheduleScrollTracking(TOUCH_SCROLL_TRACK_MS)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isPotentialTap && ev.pointerCount == 1) {
                    refreshDomInputState(showKeyboardIfEditable = true)
                    mainHandler.postDelayed(delayedRefreshShort, TAP_REFRESH_SHORT_MS)
                    mainHandler.postDelayed(delayedRefreshLong, TAP_REFRESH_LONG_MS)
                } else {
                    scheduleScrollTracking(FLING_SCROLL_TRACK_MS)
                }
                isPotentialTap = false
            }
            MotionEvent.ACTION_CANCEL -> {
                isPotentialTap = false
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        if (!focused) {
            cancelDelayedRefreshes()
            stopFocusPolling()
            activeInputConnection?.resetComposing()
        } else {
            refreshDomInputState(showKeyboardIfEditable = false)
        }
    }

    override fun onDetachedFromWindow() {
        cancelDelayedRefreshes()
        stopFocusPolling()
        stopScrollTracking()
        activeInputConnection = null
        super.onDetachedFromWindow()
    }

    fun onPageFinished() {
        lastScrollSeq = 0
        evaluateJavascript(WebImeJsScripts.INSTALL_BRIDGE_JS, null)
        evaluateJavascript(WebScrollJsScripts.INSTALL_SCROLL_LISTENER_JS, null)
        refreshDomInputState(showKeyboardIfEditable = false)
    }

    internal fun isDomEditableActive(): Boolean = activeInputState.editable

    internal fun shouldSubmitOnEnter(): Boolean {
        return activeInputState.isSearch || (activeInputState.editable && !activeInputState.isMultiline)
    }

    internal fun getCachedTextBeforeCursor(maxLength: Int): CharSequence {
        if (maxLength <= 0 || activeInputState.isPassword || cachedBeforeCursor.isEmpty()) {
            return ""
        }
        return cachedBeforeCursor.takeLast(maxLength)
    }

    internal fun replaceDomText(prevLen: Int, newText: String, isComposing: Boolean) {
        lastEditTimestampMs = SystemClock.uptimeMillis()
        updateLocalBeforeCursorOnReplace(prevLen, newText)
        val script = WebImeJsScripts.buildReplaceComposingCall(prevLen, newText, isComposing)
        evaluateJavascript(script) { result ->
            runOnMainThread {
                if (isNoActiveResult(result)) {
                    activeInputConnection?.resetComposing()
                }
            }
        }
    }

    internal fun deleteDomSurroundingText(beforeLength: Int, afterLength: Int) {
        if (!activeInputState.editable) {
            if (beforeLength > 0) {
                repeat(beforeLength) { fallbackBackspace() }
            }
            return
        }

        lastEditTimestampMs = SystemClock.uptimeMillis()
        updateLocalBeforeCursorOnDelete(beforeLength)
        val script = WebImeJsScripts.buildDeleteSurroundingCall(beforeLength, afterLength)
        evaluateJavascript(script) { result ->
            runOnMainThread {
                if (isNoActiveResult(result) && beforeLength > 0) {
                    repeat(beforeLength) { fallbackBackspace() }
                }
            }
        }
    }

    internal fun submitActiveFormAndHideKeyboard() {
        evaluateJavascript(WebImeJsScripts.SUBMIT_FORM_CALL, null)
        hideSoftKeyboard()
        refreshDomInputState(showKeyboardIfEditable = false)
    }

    private fun fallbackBackspace() {
        super.onKeyUp(
            KeyEvent.KEYCODE_DEL,
            KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL),
        )
    }

    private fun refreshDomInputState(showKeyboardIfEditable: Boolean) {
        evaluateJavascript(WebImeJsScripts.ENSURE_AND_GET_STATE_CALL) { raw ->
            val parsed = WebInputState.parseFromJsResult(raw) ?: return@evaluateJavascript
            runOnMainThread {
                applyDomInputState(parsed, showKeyboardIfEditable)
            }
        }
    }

    private fun applyDomInputState(newState: WebInputState, showKeyboardIfEditable: Boolean) {
        if (!isAttachedToWindow) return

        val oldState = activeInputState
        val imeConfigChanged = !oldState.hasSameImeConfiguration(newState)
        activeInputState = newState

        if (newState.isPassword) {
            cachedBeforeCursor = ""
        } else if (imeConfigChanged ||
            (SystemClock.uptimeMillis() - lastEditTimestampMs) > RECENT_EDIT_GRACE_MS
        ) {
            cachedBeforeCursor = newState.beforeCursor
        }

        if (newState.editable) {
            startFocusPollingIfNeeded()
            if (imeConfigChanged) {
                activeInputConnection?.resetComposing()
                inputMethodManager?.restartInput(this)
            }
            if (showKeyboardIfEditable && (isFocused || requestFocus())) {
                inputMethodManager?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
            }
        } else {
            stopFocusPolling()
            if (oldState.editable) {
                activeInputConnection?.resetComposing()
                inputMethodManager?.restartInput(this)
                hideSoftKeyboard()
            } else if (showKeyboardIfEditable) {
                hideSoftKeyboard()
            }
        }
    }

    private fun configureEditorInfo(outAttrs: EditorInfo, state: WebInputState) {
        outAttrs.inputType = if (state.isPassword || state.category == WebInputCategory.PASSWORD) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        } else {
            when (state.category) {
                WebInputCategory.EMAIL ->
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                WebInputCategory.URL ->
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                WebInputCategory.NUMBER ->
                    InputType.TYPE_CLASS_NUMBER
                WebInputCategory.TEL ->
                    InputType.TYPE_CLASS_PHONE
                WebInputCategory.PASSWORD ->
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                WebInputCategory.SEARCH,
                WebInputCategory.TEXT,
                WebInputCategory.NONE,
                -> InputType.TYPE_CLASS_TEXT
            }
        }

        val imeAction = if (state.isSearch) {
            EditorInfo.IME_ACTION_SEARCH
        } else {
            EditorInfo.IME_ACTION_GO
        }
        outAttrs.imeOptions = imeAction or EditorInfo.IME_FLAG_NO_EXTRACT_UI
    }

    private fun updateLocalBeforeCursorOnReplace(prevLen: Int, newText: String) {
        if (activeInputState.isPassword) {
            cachedBeforeCursor = ""
            return
        }
        val keepCount = (cachedBeforeCursor.length - prevLen).coerceAtLeast(0)
        cachedBeforeCursor = (cachedBeforeCursor.take(keepCount) + newText).takeLast(MAX_CACHED_CURSOR_CHARS)
    }

    private fun updateLocalBeforeCursorOnDelete(beforeLength: Int) {
        if (activeInputState.isPassword || beforeLength <= 0) return
        val keepCount = (cachedBeforeCursor.length - beforeLength).coerceAtLeast(0)
        cachedBeforeCursor = cachedBeforeCursor.take(keepCount)
    }

    private fun hideSoftKeyboard() {
        val token = windowToken ?: return
        inputMethodManager?.hideSoftInputFromWindow(token, 0)
    }

    private fun startFocusPollingIfNeeded() {
        if (isPollingActive || !isAttachedToWindow || !hasWindowFocus() || !isFocused) return
        isPollingActive = true
        mainHandler.postDelayed(focusPollRunnable, FOCUS_POLL_INTERVAL_MS)
    }

    private fun stopFocusPolling() {
        if (!isPollingActive) return
        isPollingActive = false
        mainHandler.removeCallbacks(focusPollRunnable)
    }

    private fun cancelDelayedRefreshes() {
        mainHandler.removeCallbacks(delayedRefreshShort)
        mainHandler.removeCallbacks(delayedRefreshLong)
    }

    private fun scheduleScrollTracking(durationMs: Long) {
        if (!isAttachedToWindow || onScrollDirectionChanged == null) return
        val newDeadline = SystemClock.uptimeMillis() + durationMs
        if (newDeadline > scrollStopAtMs) {
            scrollStopAtMs = newDeadline
        }
        if (!isScrollTrackingActive) {
            isScrollTrackingActive = true
            pollScrollDirection()
            mainHandler.postDelayed(scrollPollRunnable, SCROLL_POLL_INTERVAL_MS)
        }
    }

    private fun stopScrollTracking() {
        if (!isScrollTrackingActive) return
        isScrollTrackingActive = false
        mainHandler.removeCallbacks(scrollPollRunnable)
    }

    private fun pollScrollDirection() {
        if (!isAttachedToWindow) return
        evaluateJavascript(WebScrollJsScripts.READ_SCROLL_STATE_CALL) { raw ->
            val cleaned = raw?.trim()?.trim('"') ?: return@evaluateJavascript
            val parts = cleaned.split(':')
            if (parts.size != 2) return@evaluateJavascript
            val seq = parts[1].toIntOrNull() ?: return@evaluateJavascript
            if (seq <= lastScrollSeq) return@evaluateJavascript

            val direction = when (parts[0]) {
                "down" -> WebScrollDirection.DOWN
                "up" -> WebScrollDirection.UP
                else -> return@evaluateJavascript
            }
            lastScrollSeq = seq
            runOnMainThread {
                onScrollDirectionChanged?.invoke(direction)
            }
        }
    }

    private inline fun runOnMainThread(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    private fun isNoActiveResult(rawResult: String?): Boolean {
        val trimmed = rawResult?.trim()?.trim('"')
        return trimmed == "no_active"
    }

    private companion object {
        const val TAP_REFRESH_SHORT_MS = 80L
        const val TAP_REFRESH_LONG_MS = 220L
        const val FOCUS_POLL_INTERVAL_MS = 250L
        const val SCROLL_POLL_INTERVAL_MS = 90L
        const val TOUCH_SCROLL_TRACK_MS = 350L
        const val FLING_SCROLL_TRACK_MS = 950L
        const val RECENT_EDIT_GRACE_MS = 300L
        const val MAX_CACHED_CURSOR_CHARS = 64
    }
}

package com.asmo.browser.engine

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.SurfaceView
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import kotlin.math.hypot
import kotlin.math.roundToInt
import org.wpewebkit.wpeview.WPEContext
import org.wpewebkit.wpeview.WPEView

class AsmoWebView : WPEView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(wpeContext: WPEContext) : super(wpeContext)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val inputMethodManager: InputMethodManager?
        get() = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

    var onScrollDirectionChanged: ((WebScrollDirection) -> Unit)? = null
    var onPageAtTopChanged: ((Boolean) -> Unit)? = null
    var onScrollYChanged: ((Int) -> Unit)? = null
    var onScrollIdle: (() -> Unit)? = null
    var onLongPressWindowReached: (() -> Unit)? = null

    var isPageAtTop: Boolean = true
        private set
    var lastScrollY: Int = 0
        private set
    val isActivelyScrolling: Boolean
        get() = isScrollTrackingActive || isPinching || isZoomPanning

    private var activeInputState: WebInputState = WebInputState()
    private var activeInputConnection: AsmoInputConnection? = null
    private var cachedBeforeCursor: String = ""
    private var lastEditTimestampMs: Long = 0L
    private var isPollingActive: Boolean = false
    private var lastScrollSeq: Int = 0
    private var isScrollTrackingActive: Boolean = false
    private var scrollStopAtMs: Long = 0L
    private var isDestroyedView: Boolean = false

    private var downX: Float = 0f
    private var downY: Float = 0f
    private var isPotentialTap: Boolean = false

    // Optical focal-point zoom state (applied directly to PageSurfaceView without CSS layout reflow)
    private var visualScale: Float = 1f
    private var visualTx: Float = 0f
    private var visualTy: Float = 0f
    private var isPinching: Boolean = false
    private var isZoomPanning: Boolean = false
    private var hadMultiTouch: Boolean = false
    private var canceledSuperForZoom: Boolean = false
    private var prevFocusX: Float = 0f
    private var prevFocusY: Float = 0f
    private var lastPanX: Float = 0f
    private var lastPanY: Float = 0f
    private var zoomAnimator: ValueAnimator? = null
    private var cachedSurfaceView: SurfaceView? = null

    init {
        clipChildren = true
        clipToPadding = true
    }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                zoomAnimator?.cancel()
                isPinching = true
                hadMultiTouch = true
                prevFocusX = detector.focusX
                prevFocusY = detector.focusY
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val oldScale = visualScale.coerceAtLeast(0.5f)
                val newScale = (oldScale * detector.scaleFactor).coerceIn(MIN_PINCH_RUBBERBAND, MAX_PINCH_SCALE)
                val fx = detector.focusX
                val fy = detector.focusY
                val newTx = fx - ((prevFocusX - visualTx) / oldScale) * newScale
                val newTy = fy - ((prevFocusY - visualTy) / oldScale) * newScale
                visualScale = newScale
                clampAndApplyTransform(newTx, newTy)
                prevFocusX = fx
                prevFocusY = fy
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                isPinching = false
                if (visualScale < SNAP_BACK_MIN_SCALE) {
                    animateVisualTransform(1f, 0f, 0f)
                } else {
                    clampAndApplyTransform(visualTx, visualTy)
                }
            }
        },
    ).apply {
        isQuickScaleEnabled = false
    }

    private val doubleTapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (isDomEditableActive() || hadMultiTouch) return false
                cancelDelayedRefreshes()
                if (visualScale > DOUBLE_TAP_RESET_THRESHOLD) {
                    animateVisualTransform(1f, 0f, 0f)
                } else {
                    val targetScale = DOUBLE_TAP_TARGET_SCALE
                    val rawTx = e.x - e.x * targetScale
                    val rawTy = e.y - e.y * targetScale
                    val (clampedTx, clampedTy) = clampOffsets(rawTx, rawTy, targetScale)
                    animateVisualTransform(targetScale, clampedTx, clampedTy)
                }
                return true
            }
        },
    )

    private val delayedRefreshShort = Runnable { refreshDomInputState(showKeyboardIfEditable = true) }
    private val delayedLongPressCheck = Runnable {
        if (!isDestroyedView && isAttachedToWindow) {
            onLongPressWindowReached?.invoke()
        }
    }
    private val delayedScrollIdle = Runnable {
        if (!isDestroyedView && isAttachedToWindow) {
            onScrollIdle?.invoke()
        }
    }
    private val focusPollRunnable = object : Runnable {
        override fun run() {
            if (isDestroyedView || !isAttachedToWindow || !hasWindowFocus() || !isFocused || !activeInputState.editable) {
                isPollingActive = false
                return
            }
            refreshDomInputState(showKeyboardIfEditable = false)
            mainHandler.postDelayed(this, FOCUS_POLL_INTERVAL_MS)
        }
    }
    private val scrollPollRunnable = object : Runnable {
        override fun run() {
            if (isDestroyedView || !isAttachedToWindow) {
                isScrollTrackingActive = false
                return
            }
            if (SystemClock.uptimeMillis() >= scrollStopAtMs) {
                isScrollTrackingActive = false
                scheduleIdleSnapshot()
                return
            }
            pollScrollDirection()
            mainHandler.postDelayed(this, SCROLL_POLL_INTERVAL_MS)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (visualScale > 1.001f) {
            clampAndApplyTransform(visualTx, visualTy)
        }
    }

    fun resetVisualZoom() {
        zoomAnimator?.cancel()
        visualScale = 1f
        visualTx = 0f
        visualTy = 0f
        applyVisualTransform()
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
        if (isDestroyedView) return false
        if (ev.pointerCount >= 2 || isPinching || hadMultiTouch || ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            scaleDetector.onTouchEvent(ev)
        }
        if (isPotentialTap && visualScale <= SNAP_BACK_MIN_SCALE &&
            (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_UP)
        ) {
            doubleTapDetector.onTouchEvent(ev)
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                mainHandler.removeCallbacks(delayedScrollIdle)
                mainHandler.removeCallbacks(delayedLongPressCheck)
                if (!isFocused) {
                    requestFocus()
                }
                downX = ev.x
                downY = ev.y
                lastPanX = ev.x
                lastPanY = ev.y
                isPotentialTap = true
                hadMultiTouch = false
                isZoomPanning = false
                canceledSuperForZoom = false
                cancelDelayedRefreshes()
                if (ev.pointerCount == 1 && visualScale <= SNAP_BACK_MIN_SCALE) {
                    mainHandler.postDelayed(delayedLongPressCheck, LONG_PRESS_CHECK_MS)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                mainHandler.removeCallbacks(delayedScrollIdle)
                mainHandler.removeCallbacks(delayedLongPressCheck)
                isPotentialTap = false
                hadMultiTouch = true
                cancelDelayedRefreshes()
                sendCancelToSuperOnce(ev)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                mainHandler.removeCallbacks(delayedLongPressCheck)
                if (ev.pointerCount >= 2) {
                    val remainingIdx = if (ev.actionIndex == 0) 1 else 0
                    lastPanX = ev.getX(remainingIdx)
                    lastPanY = ev.getY(remainingIdx)
                }
                if (hadMultiTouch || isPinching) {
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (ev.pointerCount >= 2 || isPinching || hadMultiTouch) {
                    mainHandler.removeCallbacks(delayedLongPressCheck)
                    sendCancelToSuperOnce(ev)
                    return true
                }
                if (hypot(ev.x - downX, ev.y - downY) > LONG_PRESS_MOVE_SLOP_PX) {
                    mainHandler.removeCallbacks(delayedLongPressCheck)
                }
                if (visualScale > SNAP_BACK_MIN_SCALE) {
                    val movedPastSlop = hypot(ev.x - downX, ev.y - downY) > touchSlop
                    if (!isZoomPanning && movedPastSlop) {
                        isPotentialTap = false
                        isZoomPanning = true
                        sendCancelToSuperOnce(ev)
                    }
                    if (isZoomPanning) {
                        val dx = ev.x - lastPanX
                        val dy = ev.y - lastPanY
                        lastPanX = ev.x
                        lastPanY = ev.y
                        clampAndApplyTransform(visualTx + dx, visualTy + dy)
                        return true
                    }
                } else if (isPotentialTap && hypot(ev.x - downX, ev.y - downY) > touchSlop) {
                    isPotentialTap = false
                    scheduleScrollTracking(TOUCH_SCROLL_TRACK_MS)
                }
            }
            MotionEvent.ACTION_UP -> {
                mainHandler.removeCallbacks(delayedLongPressCheck)
                if (hadMultiTouch || isZoomPanning || canceledSuperForZoom) {
                    isPotentialTap = false
                    isZoomPanning = false
                    hadMultiTouch = false
                    canceledSuperForZoom = false
                    scheduleIdleSnapshot()
                    return true
                }
                val wasTap = isPotentialTap && ev.pointerCount == 1
                isPotentialTap = false
                val superHandled = super.dispatchTouchEvent(ev)
                if (wasTap) {
                    mainHandler.postDelayed(delayedRefreshShort, TAP_REFRESH_SHORT_MS)
                } else {
                    scheduleScrollTracking(FLING_SCROLL_TRACK_MS)
                }
                return superHandled
            }
            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(delayedLongPressCheck)
                isPotentialTap = false
                isZoomPanning = false
                isPinching = false
                hadMultiTouch = false
                canceledSuperForZoom = false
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
        zoomAnimator?.cancel()
        cancelDelayedRefreshes()
        stopFocusPolling()
        stopScrollTracking()
        activeInputConnection = null
        super.onDetachedFromWindow()
    }

    override fun destroy() {
        if (isDestroyedView) return
        isDestroyedView = true
        zoomAnimator?.cancel()
        cancelDelayedRefreshes()
        stopFocusPolling()
        stopScrollTracking()
        activeInputConnection = null
        cachedSurfaceView = null
        onScrollDirectionChanged = null
        onPageAtTopChanged = null
        onScrollYChanged = null
        onScrollIdle = null
        onLongPressWindowReached = null
        mainHandler.removeCallbacks(delayedScrollIdle)
        mainHandler.removeCallbacks(delayedLongPressCheck)
        runCatching { super.destroy() }
    }

    fun safeEvaluateJavascript(script: String, callback: ((String?) -> Unit)? = null) {
        if (isDestroyedView) return
        runCatching {
            if (callback == null) {
                evaluateJavascript(script, null)
            } else {
                evaluateJavascript(script) { result ->
                    if (!isDestroyedView) {
                        callback(result)
                    }
                }
            }
        }
    }

    fun onPageFinished() {
        if (isDestroyedView) return
        lastScrollSeq = 0
        if (!isPageAtTop) {
            isPageAtTop = true
            onPageAtTopChanged?.invoke(true)
        }
        safeEvaluateJavascript(
            WebImeJsScripts.INSTALL_BRIDGE_JS + "\n" + WebScrollJsScripts.INSTALL_SCROLL_LISTENER_JS,
        )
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
        safeEvaluateJavascript(script) { result ->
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
        safeEvaluateJavascript(script) { result ->
            runOnMainThread {
                if (isNoActiveResult(result) && beforeLength > 0) {
                    repeat(beforeLength) { fallbackBackspace() }
                }
            }
        }
    }

    internal fun submitActiveFormAndHideKeyboard() {
        safeEvaluateJavascript(WebImeJsScripts.SUBMIT_FORM_CALL)
        hideSoftKeyboard()
        refreshDomInputState(showKeyboardIfEditable = false)
    }

    private fun fallbackBackspace() {
        if (isDestroyedView) return
        super.onKeyUp(
            KeyEvent.KEYCODE_DEL,
            KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL),
        )
    }

    private fun refreshDomInputState(showKeyboardIfEditable: Boolean) {
        if (isDestroyedView || !isAttachedToWindow) return
        safeEvaluateJavascript(WebImeJsScripts.ENSURE_AND_GET_STATE_CALL) { raw ->
            val parsed = WebInputState.parseFromJsResult(raw) ?: return@safeEvaluateJavascript
            runOnMainThread {
                applyDomInputState(parsed, showKeyboardIfEditable)
            }
        }
    }

    private fun applyDomInputState(newState: WebInputState, showKeyboardIfEditable: Boolean) {
        if (isDestroyedView || !isAttachedToWindow) return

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
        mainHandler.removeCallbacks(delayedLongPressCheck)
    }

    private fun scheduleIdleSnapshot() {
        if (isDestroyedView || !isAttachedToWindow) return
        mainHandler.removeCallbacks(delayedScrollIdle)
        mainHandler.postDelayed(delayedScrollIdle, SCROLL_IDLE_SNAPSHOT_DELAY_MS)
    }

    private fun scheduleScrollTracking(durationMs: Long) {
        if (isDestroyedView || !isAttachedToWindow) return
        if (onScrollDirectionChanged == null && onScrollIdle == null) return
        mainHandler.removeCallbacks(delayedScrollIdle)
        val newDeadline = SystemClock.uptimeMillis() + durationMs
        if (newDeadline > scrollStopAtMs) {
            scrollStopAtMs = newDeadline
        }
        if (!isScrollTrackingActive) {
            isScrollTrackingActive = true
            mainHandler.postDelayed(scrollPollRunnable, SCROLL_POLL_INTERVAL_MS)
        }
    }

    private fun stopScrollTracking() {
        mainHandler.removeCallbacks(delayedScrollIdle)
        if (!isScrollTrackingActive) return
        isScrollTrackingActive = false
        mainHandler.removeCallbacks(scrollPollRunnable)
    }

    private fun sendCancelToSuperOnce(source: MotionEvent) {
        if (canceledSuperForZoom) return
        canceledSuperForZoom = true
        val cancel = MotionEvent.obtain(source)
        cancel.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    private fun clampOffsets(rawTx: Float, rawTy: Float, scale: Float): Pair<Float, Float> {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return rawTx to rawTy
        if (scale <= 1f) {
            val centeredX = (w - w * scale) * 0.5f
            val centeredY = (h - h * scale) * 0.5f
            return centeredX to centeredY
        }
        val minTx = w * (1f - scale)
        val minTy = h * (1f - scale)
        return rawTx.coerceIn(minTx, 0f) to rawTy.coerceIn(minTy, 0f)
    }

    private fun clampAndApplyTransform(rawTx: Float, rawTy: Float) {
        val (cx, cy) = clampOffsets(rawTx, rawTy, visualScale)
        visualTx = cx
        visualTy = cy
        applyVisualTransform()
    }

    private fun animateVisualTransform(targetScale: Float, targetTx: Float, targetTy: Float) {
        zoomAnimator?.cancel()
        val startScale = visualScale
        val startTx = visualTx
        val startTy = visualTy
        zoomAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 190L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                visualScale = startScale + (targetScale - startScale) * t
                visualTx = startTx + (targetTx - startTx) * t
                visualTy = startTy + (targetTy - startTy) * t
                applyVisualTransform()
            }
            start()
        }
    }

    private fun applyVisualTransform() {
        val surfaceView = findPageSurfaceView() ?: return
        surfaceView.pivotX = 0f
        surfaceView.pivotY = 0f
        surfaceView.scaleX = visualScale
        surfaceView.scaleY = visualScale
        surfaceView.translationX = visualTx
        surfaceView.translationY = visualTy

        val w = width
        val h = height
        surfaceView.clipBounds = if (w > 0 && h > 0 && visualScale > 1.001f) {
            val left = ((-visualTx) / visualScale).roundToInt().coerceIn(0, w)
            val top = ((-visualTy) / visualScale).roundToInt().coerceIn(0, h)
            val right = ((w - visualTx) / visualScale).roundToInt().coerceIn(left, w)
            val bottom = ((h - visualTy) / visualScale).roundToInt().coerceIn(top, h)
            Rect(left, top, right, bottom)
        } else {
            null
        }
    }

    private fun findPageSurfaceView(): SurfaceView? {
        val cached = cachedSurfaceView
        if (cached != null && cached.isAttachedToWindow) return cached
        fun search(group: ViewGroup): SurfaceView? {
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child is SurfaceView) return child
                if (child is ViewGroup) {
                    val nested = search(child)
                    if (nested != null) return nested
                }
            }
            return null
        }
        return search(this).also { cachedSurfaceView = it }
    }

    private fun pollScrollDirection() {
        if (isDestroyedView || !isAttachedToWindow) return
        safeEvaluateJavascript(WebScrollJsScripts.READ_SCROLL_STATE_CALL) { raw ->
            val cleaned = raw?.trim()?.trim('"') ?: return@safeEvaluateJavascript
            val parts = cleaned.split(':')
            if (parts.size < 2) return@safeEvaluateJavascript
            val seq = parts[1].toIntOrNull() ?: return@safeEvaluateJavascript
            val atTop = parts.getOrNull(2) == "1"
            val scrollY = parts.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0) ?: lastScrollY
            if (scrollY != lastScrollY) {
                lastScrollY = scrollY
                runOnMainThread {
                    onScrollYChanged?.invoke(scrollY)
                }
            }
            if (atTop != isPageAtTop) {
                isPageAtTop = atTop
                runOnMainThread {
                    onPageAtTopChanged?.invoke(atTop)
                }
            }
            if (seq <= lastScrollSeq) return@safeEvaluateJavascript

            val direction = when (parts[0]) {
                "down" -> WebScrollDirection.DOWN
                "up" -> WebScrollDirection.UP
                else -> return@safeEvaluateJavascript
            }
            lastScrollSeq = seq
            runOnMainThread {
                onScrollDirectionChanged?.invoke(direction)
            }
        }
    }

    private inline fun runOnMainThread(crossinline block: () -> Unit) {
        if (isDestroyedView) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post {
                if (!isDestroyedView) {
                    block()
                }
            }
        }
    }

    private fun isNoActiveResult(rawResult: String?): Boolean {
        val trimmed = rawResult?.trim()?.trim('"')
        return trimmed == "no_active"
    }

    private companion object {
        const val TAP_REFRESH_SHORT_MS = 90L
        const val LONG_PRESS_CHECK_MS = 490L
        const val LONG_PRESS_MOVE_SLOP_PX = 14f
        const val FOCUS_POLL_INTERVAL_MS = 400L
        const val SCROLL_POLL_INTERVAL_MS = 220L
        const val SCROLL_IDLE_SNAPSHOT_DELAY_MS = 700L
        const val TOUCH_SCROLL_TRACK_MS = 380L
        const val FLING_SCROLL_TRACK_MS = 700L
        const val RECENT_EDIT_GRACE_MS = 300L
        const val MAX_CACHED_CURSOR_CHARS = 64
        const val MIN_PINCH_RUBBERBAND = 0.88f
        const val MAX_PINCH_SCALE = 4.0f
        const val SNAP_BACK_MIN_SCALE = 1.02f
        const val DOUBLE_TAP_RESET_THRESHOLD = 1.08f
        const val DOUBLE_TAP_TARGET_SCALE = 2.0f
    }
}

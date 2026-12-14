package com.asmo.browser.ui.theme

import android.app.Dialog
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.asmo.browser.engine.LucentGlassIntensity
import java.util.function.Consumer
import kotlin.math.roundToInt

object LucentWindowBlurDefaults {
    const val BLUR_SUBTLE_PX = 40
    const val BLUR_BALANCED_PX = 68
    const val BLUR_VIVID_PX = 96
    const val MODAL_BLUR_BEHIND_PX = 20

    fun resolveBlurRadiusPx(
        intensity: LucentGlassIntensity,
        crossWindowBlurEnabled: Boolean,
        batterySaverMode: Boolean,
    ): Int {
        if (!crossWindowBlurEnabled || batterySaverMode) return 0
        return when (intensity) {
            LucentGlassIntensity.SUBTLE -> BLUR_SUBTLE_PX
            LucentGlassIntensity.BALANCED -> BLUR_BALANCED_PX
            LucentGlassIntensity.VIVID -> BLUR_VIVID_PX
        }
    }

    fun resolveModalBlurBehindPx(
        crossWindowBlurEnabled: Boolean,
        batterySaverMode: Boolean,
    ): Int {
        return if (crossWindowBlurEnabled && !batterySaverMode) MODAL_BLUR_BEHIND_PX else 0
    }

    fun resolvedSurfaceAlpha(
        frostedBlurAlpha: Float,
        smokedFallbackAlpha: Float,
        hardwareBlurActive: Boolean,
    ): Float {
        return if (hardwareBlurActive) frostedBlurAlpha else smokedFallbackAlpha
    }
}

val LocalLucentHardwareBlurEnabled = staticCompositionLocalOf { false }
val LocalLucentWindowBlurRadiusPx = staticCompositionLocalOf { 0 }
val LocalLucentWindowHosted = staticCompositionLocalOf { false }

@Composable
fun rememberCrossWindowBlurEnabled(): Boolean {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false

    val windowManager = remember(context) {
        context.getSystemService(WindowManager::class.java)
    }
    var enabled by remember(windowManager) {
        mutableStateOf(
            runCatching { windowManager?.isCrossWindowBlurEnabled == true }.getOrDefault(false),
        )
    }

    DisposableEffect(windowManager, context) {
        if (windowManager == null) {
            onDispose {}
        } else {
            val listener = Consumer<Boolean> { next ->
                enabled = next
            }
            runCatching {
                windowManager.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
            }
            onDispose {
                runCatching {
                    windowManager.removeCrossWindowBlurEnabledListener(listener)
                }
            }
        }
    }
    return enabled
}

private fun applyRoundedBlurToWindow(
    window: Window,
    cornerRadiusPx: Float,
    blurRadiusPx: Int,
    blurBehindRadiusPx: Int,
    dimAmount: Float,
    modalDimAndCancel: Boolean,
    focusable: Boolean,
    adjustIme: Boolean,
    gravity: Int,
    xOffsetPx: Int,
    yOffsetPx: Int,
    widthPx: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
    heightPx: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
) {
    WindowCompat.setDecorFitsSystemWindows(window, true)
    window.decorView.setPadding(0, 0, 0, 0)
    window.setSoftInputMode(
        if (adjustIme) {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        },
    )

    val cornerPx = cornerRadiusPx.coerceAtLeast(0f)
    val existingBg = window.decorView.background as? GradientDrawable
    val bgDrawable = if (existingBg != null) {
        existingBg.cornerRadius = cornerPx
        existingBg
    } else {
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerPx
            setColor(android.graphics.Color.TRANSPARENT)
        }
    }
    window.setBackgroundDrawable(bgDrawable)
    window.decorView.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
    window.decorView.clipToOutline = cornerPx > 0.5f

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            window.setBackgroundBlurRadius(blurRadiusPx.coerceAtLeast(0))
        }
    }

    val lp = window.attributes
    lp.gravity = gravity
    lp.x = xOffsetPx
    lp.y = yOffsetPx
    lp.width = widthPx
    lp.height = heightPx

    if (focusable) {
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL.inv()
    } else {
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    }

    if (modalDimAndCancel) {
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
        lp.dimAmount = dimAmount.coerceIn(0f, 1f)
    } else {
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
        lp.dimAmount = 0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (blurBehindRadiusPx > 0 && modalDimAndCancel) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            lp.blurBehindRadius = blurBehindRadiusPx
        } else {
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            lp.blurBehindRadius = 0
        }
    }
    window.attributes = lp
}

@Stable
private class LucentWindowHolderState(
    palette: LucentPalette,
    isPrivateMode: Boolean,
    visualConfig: LucentVisualConfig,
    hardwareBlurEnabled: Boolean,
    blurRadiusPx: Int,
    content: @Composable () -> Unit,
) {
    var palette by mutableStateOf(palette)
    var isPrivateMode by mutableStateOf(isPrivateMode)
    var visualConfig by mutableStateOf(visualConfig)
    var hardwareBlurEnabled by mutableStateOf(hardwareBlurEnabled)
    var blurRadiusPx by mutableIntStateOf(blurRadiusPx)
    var content by mutableStateOf(content)
}

@Composable
fun LucentBlurredDialog(
    onDismissRequest: () -> Unit,
    cornerRadiusDp: Dp = 28.dp,
    gravity: Int = Gravity.CENTER,
    xOffsetDp: Dp = 0.dp,
    yOffsetDp: Dp = 0.dp,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    adjustIme: Boolean = false,
    useBlurBehind: Boolean = true,
    dimAmount: Float = 0.26f,
    content: @Composable () -> Unit,
) {
    val parentView = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val compositionContext = rememberCompositionContext()

    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurEnabled = LocalLucentHardwareBlurEnabled.current
    val blurRadiusPx = LocalLucentWindowBlurRadiusPx.current

    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestDismissOutside by rememberUpdatedState(dismissOnClickOutside)
    val latestDismissBack by rememberUpdatedState(dismissOnBackPress)

    val cornerPx = with(density) { cornerRadiusDp.toPx() }
    val xPx = with(density) { xOffsetDp.toPx().roundToInt() }
    val yPx = with(density) { yOffsetDp.toPx().roundToInt() }
    val blurBehindPx = if (useBlurBehind && hwBlurEnabled) LucentWindowBlurDefaults.MODAL_BLUR_BEHIND_PX else 0

    val holder = remember {
        LucentWindowHolderState(
            palette = palette,
            isPrivateMode = isPrivateMode,
            visualConfig = visualConfig,
            hardwareBlurEnabled = hwBlurEnabled,
            blurRadiusPx = blurRadiusPx,
            content = content,
        )
    }
    holder.palette = palette
    holder.isPrivateMode = isPrivateMode
    holder.visualConfig = visualConfig
    holder.hardwareBlurEnabled = hwBlurEnabled
    holder.blurRadiusPx = blurRadiusPx
    holder.content = content

    val dialog = remember(context, parentView) {
        val d = object : ComponentDialog(context, android.R.style.Theme_Translucent_NoTitleBar) {
            override fun cancel() {
                if (latestDismissOutside) {
                    latestOnDismiss()
                }
            }
        }
        d.window?.requestFeature(Window.FEATURE_NO_TITLE)
        val composeView = ComposeView(d.context).apply {
            setParentCompositionContext(compositionContext)
            setViewTreeLifecycleOwner(parentView.findViewTreeLifecycleOwner())
            setViewTreeViewModelStoreOwner(parentView.findViewTreeViewModelStoreOwner())
            setViewTreeSavedStateRegistryOwner(parentView.findViewTreeSavedStateRegistryOwner())
            setContent {
                CompositionLocalProvider(
                    LocalLucentPalette provides holder.palette,
                    LocalLucentPrivateMode provides holder.isPrivateMode,
                    LocalLucentVisualConfig provides holder.visualConfig,
                    LocalLucentHardwareBlurEnabled provides holder.hardwareBlurEnabled,
                    LocalLucentWindowBlurRadiusPx provides holder.blurRadiusPx,
                    LocalLucentWindowHosted provides true,
                    LocalLucentBackdropState provides null,
                ) {
                    holder.content()
                }
            }
        }
        val frame = FrameLayout(d.context).apply {
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        d.setContentView(frame)
        d.setCanceledOnTouchOutside(dismissOnClickOutside)
        d.setCancelable(dismissOnBackPress)
        d.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                if (latestDismissBack) {
                    latestOnDismiss()
                }
                true
            } else {
                false
            }
        }
        d
    }

    LaunchedEffect(
        dialog,
        cornerPx,
        blurRadiusPx,
        blurBehindPx,
        dimAmount,
        adjustIme,
        gravity,
        xPx,
        yPx,
        dismissOnClickOutside,
        dismissOnBackPress,
    ) {
        dialog.setCanceledOnTouchOutside(dismissOnClickOutside)
        dialog.setCancelable(dismissOnBackPress)
        dialog.window?.let { win ->
            applyRoundedBlurToWindow(
                window = win,
                cornerRadiusPx = cornerPx,
                blurRadiusPx = blurRadiusPx,
                blurBehindRadiusPx = blurBehindPx,
                dimAmount = dimAmount,
                modalDimAndCancel = true,
                focusable = true,
                adjustIme = adjustIme,
                gravity = gravity,
                xOffsetPx = xPx,
                yOffsetPx = yPx,
                widthPx = ViewGroup.LayoutParams.WRAP_CONTENT,
                heightPx = ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    DisposableEffect(dialog, lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            runCatching { dialog.show() }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { if (!dialog.isShowing) dialog.show() }
                Lifecycle.Event.ON_PAUSE -> runCatching { if (dialog.isShowing) dialog.hide() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { dialog.dismiss() }
        }
    }
}

@Composable
fun LucentBlurFloatingWindow(
    visible: Boolean,
    widthPx: Int,
    heightPx: Int,
    cornerRadiusPx: Float,
    gravity: Int = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
    xOffsetPx: Int = 0,
    yOffsetPx: Int = 0,
    decorFitsSystemWindows: Boolean = true,
    content: @Composable () -> Unit,
) {
    val parentView = LocalView.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val compositionContext = rememberCompositionContext()

    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurEnabled = LocalLucentHardwareBlurEnabled.current
    val blurRadiusPx = LocalLucentWindowBlurRadiusPx.current

    val holder = remember {
        LucentWindowHolderState(
            palette = palette,
            isPrivateMode = isPrivateMode,
            visualConfig = visualConfig,
            hardwareBlurEnabled = hwBlurEnabled,
            blurRadiusPx = blurRadiusPx,
            content = content,
        )
    }
    holder.palette = palette
    holder.isPrivateMode = isPrivateMode
    holder.visualConfig = visualConfig
    holder.hardwareBlurEnabled = hwBlurEnabled
    holder.blurRadiusPx = blurRadiusPx
    holder.content = content

    val safeW = if (widthPx == ViewGroup.LayoutParams.WRAP_CONTENT || widthPx == ViewGroup.LayoutParams.MATCH_PARENT) {
        widthPx
    } else {
        widthPx.coerceAtLeast(1)
    }
    val safeH = if (heightPx == ViewGroup.LayoutParams.WRAP_CONTENT || heightPx == ViewGroup.LayoutParams.MATCH_PARENT) {
        heightPx
    } else {
        heightPx.coerceAtLeast(1)
    }

    val dialog: Dialog = remember(context, parentView) {
        val d = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar)
        d.window?.requestFeature(Window.FEATURE_NO_TITLE)
        val composeView = ComposeView(d.context).apply {
            setParentCompositionContext(compositionContext)
            setViewTreeLifecycleOwner(parentView.findViewTreeLifecycleOwner())
            setViewTreeViewModelStoreOwner(parentView.findViewTreeViewModelStoreOwner())
            setViewTreeSavedStateRegistryOwner(parentView.findViewTreeSavedStateRegistryOwner())
            setContent {
                CompositionLocalProvider(
                    LocalLucentPalette provides holder.palette,
                    LocalLucentPrivateMode provides holder.isPrivateMode,
                    LocalLucentVisualConfig provides holder.visualConfig,
                    LocalLucentHardwareBlurEnabled provides holder.hardwareBlurEnabled,
                    LocalLucentWindowBlurRadiusPx provides holder.blurRadiusPx,
                    LocalLucentWindowHosted provides true,
                    LocalLucentBackdropState provides null,
                ) {
                    Box {
                        holder.content()
                    }
                }
            }
        }
        d.setContentView(composeView)
        d.setCancelable(false)
        d.setCanceledOnTouchOutside(false)
        d
    }

    var lastW by remember(dialog) { mutableIntStateOf(-1) }
    var lastH by remember(dialog) { mutableIntStateOf(-1) }
    var lastX by remember(dialog) { mutableIntStateOf(Int.MIN_VALUE) }
    var lastY by remember(dialog) { mutableIntStateOf(Int.MIN_VALUE) }
    var lastCorner by remember(dialog) { mutableIntStateOf(-1) }
    var lastBlur by remember(dialog) { mutableIntStateOf(-1) }

    val cornerInt = cornerRadiusPx.roundToInt().coerceAtLeast(0)
    LaunchedEffect(dialog, safeW, safeH, cornerInt, xOffsetPx, yOffsetPx, blurRadiusPx, gravity, decorFitsSystemWindows) {
        val win = dialog.window ?: return@LaunchedEffect
        val unchanged = lastW == safeW &&
            lastH == safeH &&
            lastX == xOffsetPx &&
            lastY == yOffsetPx &&
            lastCorner == cornerInt &&
            lastBlur == blurRadiusPx
        if (unchanged) return@LaunchedEffect
        val blurChanged = lastBlur != blurRadiusPx
        lastW = safeW
        lastH = safeH
        lastX = xOffsetPx
        lastY = yOffsetPx
        lastCorner = cornerInt
        lastBlur = blurRadiusPx

        WindowCompat.setDecorFitsSystemWindows(win, decorFitsSystemWindows)
        win.decorView.setPadding(0, 0, 0, 0)
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)

        val existingBg = win.decorView.background as? GradientDrawable
        if (existingBg != null) {
            if (existingBg.cornerRadius != cornerRadiusPx) {
                existingBg.cornerRadius = cornerRadiusPx
                win.decorView.invalidateOutline()
            }
        } else {
            val bgDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerRadiusPx
                setColor(android.graphics.Color.TRANSPARENT)
            }
            win.setBackgroundDrawable(bgDrawable)
            win.decorView.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }
        win.decorView.clipToOutline = cornerRadiusPx > 0.5f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurChanged) {
            runCatching { win.setBackgroundBlurRadius(blurRadiusPx.coerceAtLeast(0)) }
        }
        val lp = win.attributes
        lp.gravity = gravity
        lp.width = safeW
        lp.height = safeH
        lp.x = xOffsetPx
        lp.y = yOffsetPx
        lp.flags = lp.flags or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
        lp.dimAmount = 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            lp.blurBehindRadius = 0
        }
        win.attributes = lp
    }

    LaunchedEffect(dialog, visible, lifecycleOwner) {
        val isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        if (visible && isResumed) {
            if (!dialog.isShowing) runCatching { dialog.show() }
        } else {
            if (dialog.isShowing) runCatching { dialog.hide() }
        }
    }

    DisposableEffect(dialog, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (visible && !dialog.isShowing) runCatching { dialog.show() }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                -> {
                    if (dialog.isShowing) runCatching { dialog.hide() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { dialog.dismiss() }
        }
    }
}

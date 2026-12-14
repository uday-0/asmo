package com.asmo.browser.video

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentPressTarget
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun FloatingVideoAssistantPill(
    videoState: WebVideoState,
    bottomInsetDp: androidx.compose.ui.unit.Dp,
    onEnterFullscreen: () -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val haptics = rememberLucentHapticTrigger()
    val activeAccent = palette.activeAccent(isPrivateMode)

    var isExpanded by remember { mutableStateOf(false) }
    var isDimmed by remember { mutableStateOf(false) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(videoState.hasVideo) {
        if (!videoState.hasVideo) {
            isExpanded = false
            isDimmed = false
        }
    }

    LaunchedEffect(interactionNonce, isExpanded, videoState.hasVideo) {
        if (!videoState.hasVideo) return@LaunchedEffect
        isDimmed = false
        delay(if (isExpanded) 6500L else 3600L)
        if (!isExpanded) {
            isDimmed = true
        } else {
            isExpanded = false
            delay(2200L)
            isDimmed = true
        }
    }

    val pillAlpha by animateFloatAsState(
        targetValue = if (isDimmed && !isExpanded) 0.58f else 1f,
        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
        label = "videoAssistantPillAlpha",
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = bottomInsetDp)
            .graphicsLayer { alpha = pillAlpha },
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                (fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleIn(
                        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
                        initialScale = 0.84f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                    )) togetherWith
                    (fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                        scaleOut(
                            animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
                            targetScale = 0.86f,
                            transformOrigin = TransformOrigin(1f, 0.5f),
                        ))
            },
            label = "videoAssistantPillExpand",
        ) { expanded ->
            if (!expanded) {
                LucentCapsule(
                    elevated = true,
                    onClick = {
                        haptics(HapticFeedbackType.TextHandleMove)
                        interactionNonce++
                        isExpanded = true
                    },
                    modifier = Modifier.height(44.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = AsmoIcons.VideoPlay,
                            contentDescription = "Video Assistant",
                            tint = activeAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (videoState.isPlaying) "Video" else "Paused",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.primaryText,
                        )
                    }
                }
            } else {
                LucentCapsule(
                    elevated = true,
                    modifier = Modifier.height(50.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        LucentPressTarget(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                isExpanded = false
                                onEnterFullscreen()
                            },
                            modifier = Modifier.size(width = 40.dp, height = 40.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.AspectExpand,
                                contentDescription = "Gesture fullscreen player",
                                tint = activeAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        LucentPressTarget(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                interactionNonce++
                                onTogglePlay()
                            },
                            modifier = Modifier.size(width = 38.dp, height = 40.dp),
                        ) {
                            Icon(
                                imageVector = if (videoState.isPlaying) AsmoIcons.Pause else AsmoIcons.Play,
                                contentDescription = if (videoState.isPlaying) "Pause" else "Play",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        LucentPressTarget(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                interactionNonce++
                                onCycleSpeed()
                            },
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 2.dp),
                        ) {
                            Text(
                                text = VideoAssistantStateParser.formatSpeedLabel(videoState.playbackRate),
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = palette.primaryText,
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }

                        LucentPressTarget(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                interactionNonce++
                                onToggleMute()
                            },
                            modifier = Modifier.size(width = 36.dp, height = 40.dp),
                        ) {
                            Icon(
                                imageVector = if (videoState.muted) AsmoIcons.VolumeMuted else AsmoIcons.VolumeHigh,
                                contentDescription = if (videoState.muted) "Unmute" else "Mute",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        LucentPressTarget(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                isExpanded = false
                                onEnterPip()
                            },
                            modifier = Modifier.size(width = 38.dp, height = 40.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.PipWindow,
                                contentDescription = "Picture-in-Picture",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        LucentPressTarget(
                            onClick = { isExpanded = false },
                            modifier = Modifier.size(width = 32.dp, height = 40.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Close,
                                contentDescription = "Minimize Video Assistant",
                                tint = palette.secondaryText,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class FullscreenDragAxis {
    UNDECIDED,
    BRIGHTNESS,
    VOLUME,
    SCRUB,
}

@Composable
fun VideoFullscreenGestureOverlay(
    videoState: WebVideoState,
    onTogglePlay: () -> Unit,
    onSeekBy: (Float) -> Unit,
    onSeekTo: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleAspectFill: () -> Unit,
    onEnterPip: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val viewConfig = LocalViewConfiguration.current
    val haptics = rememberLucentHapticTrigger()
    val visualConfig = LocalLucentVisualConfig.current
    val palette = LocalLucentPalette.current

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var isHudVisible by remember { mutableStateOf(true) }
    var hudNonce by remember { mutableIntStateOf(0) }
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var seekBadgeNonce by remember { mutableIntStateOf(0) }
    var activeIndicatorType by remember { mutableStateOf<FullscreenDragAxis?>(null) }
    var brightnessFraction by remember { mutableFloatStateOf(0.6f) }
    var volumeFraction by remember { mutableFloatStateOf(0.5f) }
    var scrubPreviewSec by remember { mutableFloatStateOf(videoState.currentTimeSec) }
    var scrubDeltaSec by remember { mutableFloatStateOf(0f) }
    var isLandscapeLocked by remember { mutableStateOf(false) }

    val latestState by rememberUpdatedState(videoState)

    // Immersive system bars lifecycle + cleanup orientation/brightness on exit
    DisposableEffect(activity, view) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val initialBrightness = if (previousBrightness >= 0f) previousBrightness.coerceIn(0.05f, 1f) else 0.55f
        brightnessFraction = initialBrightness

        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
        volumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)

        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(hudNonce, isHudVisible, videoState.isPlaying) {
        if (isHudVisible && videoState.isPlaying) {
            delay(3200L)
            isHudVisible = false
        }
    }

    LaunchedEffect(seekBadgeNonce) {
        if (seekBadgeText != null) {
            delay(800L)
            seekBadgeText = null
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val touchSlop = viewConfig.touchSlop

        // Transparent gesture surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(widthPx) {
                    detectTapGestures(
                        onTap = {
                            isHudVisible = !isHudVisible
                            if (isHudVisible) hudNonce++
                        },
                        onDoubleTap = { pos ->
                            haptics(HapticFeedbackType.TextHandleMove)
                            if (pos.x < widthPx * 0.5f) {
                                onSeekBy(-10f)
                                seekBadgeText = "-10s"
                            } else {
                                onSeekBy(10f)
                                seekBadgeText = "+10s"
                            }
                            seekBadgeNonce++
                        },
                    )
                }
                .pointerInput(widthPx, heightPx, audioManager) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        val startY = down.position.y
                        var accDx = 0f
                        var accDy = 0f
                        var axis = FullscreenDragAxis.UNDECIDED

                        val startDuration = latestState.durationSec
                        val startCurrentTime = latestState.currentTimeSec
                        val startWindowBright = activity?.window?.attributes?.screenBrightness
                            ?.takeIf { it >= 0f } ?: brightnessFraction
                        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        var floatVolAccumulator = (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)?.toFloat()
                            ?: (volumeFraction * maxVol)) / maxVol.toFloat()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (axis == FullscreenDragAxis.SCRUB && startDuration > 0f) {
                                    onSeekTo(scrubPreviewSec)
                                }
                                activeIndicatorType = null
                                break
                            }
                            val delta = change.positionChange()
                            accDx += delta.x
                            accDy += delta.y

                            if (axis == FullscreenDragAxis.UNDECIDED) {
                                if (abs(accDx) > touchSlop || abs(accDy) > touchSlop) {
                                    axis = if (abs(accDx) > abs(accDy) * 1.15f) {
                                        if (startDuration > 0f) FullscreenDragAxis.SCRUB else FullscreenDragAxis.UNDECIDED
                                    } else if (startX < widthPx * 0.5f) {
                                        FullscreenDragAxis.BRIGHTNESS
                                    } else {
                                        FullscreenDragAxis.VOLUME
                                    }
                                    if (axis != FullscreenDragAxis.UNDECIDED) {
                                        activeIndicatorType = axis
                                    }
                                }
                            }

                            when (axis) {
                                FullscreenDragAxis.BRIGHTNESS -> {
                                    change.consume()
                                    val deltaFrac = -delta.y / (heightPx * 0.65f)
                                    val next = (brightnessFraction + deltaFrac).coerceIn(0.05f, 1f)
                                    brightnessFraction = next
                                    activity?.window?.let { w ->
                                        val lp = w.attributes
                                        lp.screenBrightness = next
                                        w.attributes = lp
                                    }
                                }

                                FullscreenDragAxis.VOLUME -> {
                                    change.consume()
                                    val deltaFrac = -delta.y / (heightPx * 0.65f)
                                    floatVolAccumulator = (floatVolAccumulator + deltaFrac).coerceIn(0f, 1f)
                                    volumeFraction = floatVolAccumulator
                                    val targetInt = (floatVolAccumulator * maxVol).roundToInt().coerceIn(0, maxVol)
                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetInt, 0)
                                }

                                FullscreenDragAxis.SCRUB -> {
                                    change.consume()
                                    val spanSec = startDuration.coerceIn(20f, 180f)
                                    val deltaSec = (accDx / widthPx) * spanSec
                                    scrubDeltaSec = deltaSec
                                    scrubPreviewSec = (startCurrentTime + deltaSec).coerceIn(0f, startDuration)
                                }

                                FullscreenDragAxis.UNDECIDED -> Unit
                            }
                        }
                    }
                },
        )

        // Interactive Drag Feedback Pill (Brightness / Volume / Scrub Preview)
        AnimatedVisibility(
            visible = activeIndicatorType != null || seekBadgeText != null,
            enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                scaleIn(LucentMotion.bubblySpring(visualConfig.motionStyle), initialScale = 0.90f),
            exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            LucentCapsule(
                elevated = true,
                modifier = Modifier.height(48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        activeIndicatorType == FullscreenDragAxis.BRIGHTNESS -> {
                            Icon(
                                imageVector = AsmoIcons.BrightnessSun,
                                contentDescription = null,
                                tint = Color(0xFFFFD60A),
                                modifier = Modifier.size(19.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(brightnessFraction)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD60A)),
                                )
                            }
                            Text(
                                text = "${(brightnessFraction * 100f).roundToInt()}%",
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.primaryText,
                                ),
                            )
                        }

                        activeIndicatorType == FullscreenDragAxis.VOLUME -> {
                            Icon(
                                imageVector = if (volumeFraction < 0.02f) AsmoIcons.VolumeMuted else AsmoIcons.VolumeHigh,
                                contentDescription = null,
                                tint = Color(0xFF5AA2FF),
                                modifier = Modifier.size(19.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(volumeFraction)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF5AA2FF)),
                                )
                            }
                            Text(
                                text = "${(volumeFraction * 100f).roundToInt()}%",
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.primaryText,
                                ),
                            )
                        }

                        activeIndicatorType == FullscreenDragAxis.SCRUB -> {
                            Text(
                                text = "${VideoAssistantStateParser.formatDuration(scrubPreviewSec)} / " +
                                    "${VideoAssistantStateParser.formatDuration(videoState.durationSec)}  " +
                                    "(${VideoAssistantStateParser.formatSeekDelta(scrubDeltaSec)})",
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                ),
                            )
                        }

                        seekBadgeText != null -> {
                            Text(
                                text = seekBadgeText ?: "",
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = palette.primaryText,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Top & Bottom Immersive Lucent HUD
        AnimatedVisibility(
            visible = isHudVisible,
            enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)),
            exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top scrim + Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xAA000000), Color.Transparent),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LucentCircleButton(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onExitFullscreen()
                        },
                        size = 42.dp,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.ChevronLeft,
                            contentDescription = "Exit fullscreen",
                            tint = palette.primaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    Text(
                        text = videoState.title.ifBlank { "Asmo Video Assistant" },
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    LucentCircleButton(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            hudNonce++
                            val nextLandscape = !isLandscapeLocked
                            isLandscapeLocked = nextLandscape
                            activity?.requestedOrientation = if (nextLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                        size = 42.dp,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.RotateScreen,
                            contentDescription = "Rotate screen",
                            tint = palette.primaryText,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    LucentCapsule(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            hudNonce++
                            onToggleAspectFill()
                        },
                        modifier = Modifier.height(42.dp),
                    ) {
                        Text(
                            text = if (videoState.aspectFill) "Fill" else "Fit",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.primaryText,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }

                    LucentCircleButton(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onEnterPip()
                        },
                        size = 42.dp,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.PipWindow,
                            contentDescription = "Picture-in-Picture",
                            tint = palette.primaryText,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // Bottom scrim + Playback Dock
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xBC000000)),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val safeDuration = videoState.durationSec.coerceAtLeast(1f)
                    Slider(
                        value = videoState.currentTimeSec.coerceIn(0f, safeDuration),
                        onValueChange = { target ->
                            hudNonce++
                            onSeekTo(target)
                        },
                        valueRange = 0f..safeDuration,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF0A84FF),
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LucentCircleButton(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                hudNonce++
                                onTogglePlay()
                            },
                            size = 44.dp,
                        ) {
                            Icon(
                                imageVector = if (videoState.isPlaying) AsmoIcons.Pause else AsmoIcons.Play,
                                contentDescription = if (videoState.isPlaying) "Pause" else "Play",
                                tint = palette.primaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Text(
                            text = "${VideoAssistantStateParser.formatDuration(videoState.currentTimeSec)} / " +
                                VideoAssistantStateParser.formatDuration(videoState.durationSec),
                            style = TextStyle(
                                fontFamily = GeistFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        LucentCapsule(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                hudNonce++
                                onCycleSpeed()
                            },
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text(
                                text = VideoAssistantStateParser.formatSpeedLabel(videoState.playbackRate),
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.primaryText,
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }

                        LucentCircleButton(
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                hudNonce++
                                onToggleMute()
                            },
                            size = 38.dp,
                        ) {
                            Icon(
                                imageVector = if (videoState.muted) AsmoIcons.VolumeMuted else AsmoIcons.VolumeHigh,
                                contentDescription = if (videoState.muted) "Unmute" else "Mute",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

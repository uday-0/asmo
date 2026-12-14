package com.asmo.browser.ui.theme

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
data class LucentOpticalStyle(
    val blurRadius: Dp = 24.dp,
    val cornerRadius: Dp = 28.dp,
    val isCapsule: Boolean = true,
    val refractionStrengthDp: Dp = 6.dp,
    val refractionBandDp: Dp = 14.dp,
)

@Composable
fun rememberLucentBackdropState(): LucentBackdropState = remember { LucentBackdropState() }

@Stable
class LucentBackdropState {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _sources = mutableListOf<LucentBackdropSource>()
    private val consumers = mutableSetOf<LucentOpticalEffectNode>()
    private var flushScheduled = false

    @Volatile
    internal var contentVersion: Long = 0L
        private set

    internal fun sourcesSnapshot(): List<LucentBackdropSource> = _sources.toList()

    internal fun addSource(source: LucentBackdropSource) {
        if (source !in _sources) {
            _sources += source
        }
        _sources.sortBy { it.zIndex }
        notifySourceUpdated()
    }

    internal fun removeSource(source: LucentBackdropSource) {
        if (_sources.remove(source)) {
            notifySourceUpdated()
        }
    }

    internal fun addConsumer(consumer: LucentOpticalEffectNode) {
        consumers += consumer
    }

    internal fun removeConsumer(consumer: LucentOpticalEffectNode) {
        consumers -= consumer
    }

    internal fun notifySourceUpdated() {
        contentVersion++
        if (!flushScheduled && consumers.isNotEmpty()) {
            flushScheduled = true
            mainHandler.post {
                flushScheduled = false
                val snapshot = consumers.toList()
                snapshot.forEach { consumer ->
                    if (consumer.isAttached && consumer.lastRenderedVersion != contentVersion) {
                        consumer.invalidateDraw()
                    }
                }
            }
        }
    }
}

internal class LucentBackdropSource(
    var zIndex: Float,
) {
    var layer: GraphicsLayer? = null
    var coordinates: LayoutCoordinates? = null
    var positionOnScreen: Offset = Offset.Zero
    var intSize: IntSize = IntSize.Zero

    @Volatile
    var isCurrentlyRecording: Boolean = false
}

fun Modifier.lucentBackdropSource(
    state: LucentBackdropState,
    zIndex: Float = 0f,
    drawToScreen: Boolean = true,
): Modifier = this then LucentBackdropSourceElement(
    state = state,
    zIndex = zIndex,
    drawToScreen = drawToScreen,
)

fun Modifier.lucentOpticalBackdrop(
    state: LucentBackdropState,
    style: LucentOpticalStyle,
): Modifier = this then LucentOpticalEffectElement(state = state, style = style)

private data class LucentBackdropSourceElement(
    val state: LucentBackdropState,
    val zIndex: Float,
    val drawToScreen: Boolean,
) : ModifierNodeElement<LucentBackdropSourceNode>() {
    override fun create() = LucentBackdropSourceNode(state, zIndex, drawToScreen)

    override fun update(node: LucentBackdropSourceNode) {
        node.updateConfig(state, zIndex, drawToScreen)
    }
}

private class LucentBackdropSourceNode(
    private var state: LucentBackdropState,
    zIndex: Float,
    private var drawToScreen: Boolean,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {

    private val source = LucentBackdropSource(zIndex)
    private var lastGraphicsContext: GraphicsContext? = null

    override fun onAttach() {
        state.addSource(source)
    }

    override fun onDetach() {
        source.isCurrentlyRecording = false
        state.removeSource(source)
        releaseLayer()
        source.coordinates = null
    }

    fun updateConfig(newState: LucentBackdropState, newZIndex: Float, newDrawToScreen: Boolean) {
        drawToScreen = newDrawToScreen
        if (state !== newState) {
            state.removeSource(source)
            state = newState
            source.zIndex = newZIndex
            state.addSource(source)
        } else if (source.zIndex != newZIndex) {
            source.zIndex = newZIndex
            state.addSource(source)
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        source.coordinates = coordinates
        if (coordinates.isAttached) {
            source.positionOnScreen = coordinates.positionOnScreen()
            source.intSize = coordinates.size
        }
    }

    override fun ContentDrawScope.draw() {
        val intWidth = size.width.roundToInt()
        val intHeight = size.height.roundToInt()
        if (intWidth <= 0 || intHeight <= 0 || source.isCurrentlyRecording) {
            if (drawToScreen) drawContent()
            return
        }

        val gc = requireGraphicsContext()
        lastGraphicsContext = gc
        val existing = source.layer?.takeUnless { it.isReleased }
        val layer = existing ?: gc.createGraphicsLayer().also { source.layer = it }

        val targetSize = IntSize(intWidth, intHeight)
        source.intSize = targetSize
        val coords = requireLayoutCoordinates()
        source.coordinates = coords
        if (coords.isAttached) {
            source.positionOnScreen = coords.positionOnScreen()
        }

        source.isCurrentlyRecording = true
        try {
            layer.record(size = targetSize) {
                this@draw.drawContent()
            }
        } finally {
            source.isCurrentlyRecording = false
        }

        if (drawToScreen) {
            drawLayer(layer)
        }
        state.notifySourceUpdated()
    }

    private fun releaseLayer() {
        val layer = source.layer
        source.layer = null
        if (layer != null && !layer.isReleased) {
            lastGraphicsContext?.releaseGraphicsLayer(layer)
        }
        lastGraphicsContext = null
    }
}

private data class LucentOpticalEffectElement(
    val state: LucentBackdropState,
    val style: LucentOpticalStyle,
) : ModifierNodeElement<LucentOpticalEffectNode>() {
    override fun create() = LucentOpticalEffectNode(state, style)

    override fun update(node: LucentOpticalEffectNode) {
        node.updateConfig(state, style)
    }
}

internal class LucentOpticalEffectNode(
    private var state: LucentBackdropState,
    private var style: LucentOpticalStyle,
) : Modifier.Node(), DrawModifierNode {

    var lastRenderedVersion: Long = -1L
        private set

    private var effectLayer: GraphicsLayer? = null
    private var lastGraphicsContext: GraphicsContext? = null
    private var cachedWidth: Float = -1f
    private var cachedHeight: Float = -1f
    private var cachedBlurPx: Float = -1f
    private var cachedRadiusPx: Float = -1f
    private var cachedRenderEffect: RenderEffect? = null
    private var runtimeShader: Any? = null

    override fun onAttach() {
        state.addConsumer(this)
    }

    override fun onDetach() {
        state.removeConsumer(this)
        val layer = effectLayer
        effectLayer = null
        if (layer != null && !layer.isReleased) {
            lastGraphicsContext?.releaseGraphicsLayer(layer)
        }
        lastGraphicsContext = null
        cachedRenderEffect = null
        runtimeShader = null
    }

    fun updateConfig(newState: LucentBackdropState, newStyle: LucentOpticalStyle) {
        if (state !== newState) {
            state.removeConsumer(this)
            state = newState
            state.addConsumer(this)
        }
        if (style != newStyle) {
            style = newStyle
            cachedRenderEffect = null
        }
        if (isAttached) {
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        lastRenderedVersion = state.contentVersion

        val activeSources = state.sourcesSnapshot()
        if (activeSources.isNotEmpty() && size.width >= 1f && size.height >= 1f) {
            val myCoords = requireLayoutCoordinates()
            if (myCoords.isAttached) {
                runCatching {
                    drawRefractedBackdrop(myCoords, activeSources)
                }
            }
        }

        drawContent()
    }

    private fun ContentDrawScope.drawRefractedBackdrop(
        myCoords: LayoutCoordinates,
        activeSources: List<LucentBackdropSource>,
    ) {
        val intSize = IntSize(
            width = size.width.roundToInt().coerceAtLeast(1),
            height = size.height.roundToInt().coerceAtLeast(1),
        )
        val gc = requireGraphicsContext()
        lastGraphicsContext = gc
        val existing = effectLayer?.takeUnless { it.isReleased }
        val layer = existing ?: gc.createGraphicsLayer().also { effectLayer = it }

        val density = requireDensity()
        val blurPx = with(density) { style.blurRadius.toPx() }.coerceAtLeast(1f)
        val cornerPx = if (style.isCapsule) {
            size.minDimension * 0.5f
        } else {
            with(density) { style.cornerRadius.toPx() }.coerceAtMost(size.minDimension * 0.5f)
        }
        val bandPx = with(density) { style.refractionBandDp.toPx() }.coerceAtLeast(2f)
        val strengthPx = with(density) { style.refractionStrengthDp.toPx() }.coerceAtLeast(0f)

        layer.renderEffect = getOrCreateEffect(
            width = size.width,
            height = size.height,
            blurPx = blurPx,
            cornerRadiusPx = cornerPx,
            refractionBandPx = bandPx,
            refractionStrengthPx = strengthPx,
        )

        var drewAnySource = false
        layer.record(size = intSize) {
            for (i in activeSources.indices) {
                val src = activeSources[i]
                // Never sample a RenderNode layer currently mid-recording (prevents RenderNode recursion crashes)
                if (src.isCurrentlyRecording) continue
                val srcLayer = src.layer ?: continue
                if (srcLayer.isReleased) continue
                if (src.intSize.width <= 0 || src.intSize.height <= 0) continue

                val srcScreenPos = src.coordinates
                    ?.takeIf { it.isAttached }
                    ?.positionOnScreen()
                    ?: src.positionOnScreen
                val localOffset = myCoords.screenToLocal(srcScreenPos)
                if (!localOffset.x.isFinite() || !localOffset.y.isFinite()) continue

                val srcRight = localOffset.x + src.intSize.width
                val srcBottom = localOffset.y + src.intSize.height
                if (srcRight <= 0f || srcBottom <= 0f || localOffset.x >= size.width || localOffset.y >= size.height) {
                    continue
                }
                translate(left = localOffset.x, top = localOffset.y) {
                    drawLayer(srcLayer)
                }
                drewAnySource = true
            }
        }

        if (drewAnySource) {
            drawLayer(layer)
        }
    }

    private fun getOrCreateEffect(
        width: Float,
        height: Float,
        blurPx: Float,
        cornerRadiusPx: Float,
        refractionBandPx: Float,
        refractionStrengthPx: Float,
    ): RenderEffect {
        val existing = cachedRenderEffect
        if (existing != null &&
            cachedWidth == width &&
            cachedHeight == height &&
            cachedBlurPx == blurPx &&
            cachedRadiusPx == cornerRadiusPx
        ) {
            return existing
        }

        val blurEffect = AndroidRenderEffect.createBlurEffect(
            blurPx,
            blurPx,
            Shader.TileMode.CLAMP,
        )

        val composed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && refractionStrengthPx > 0.1f) {
            buildApi33RefractionChain(
                blurEffect = blurEffect,
                width = width,
                height = height,
                cornerRadiusPx = cornerRadiusPx,
                refractionBandPx = refractionBandPx,
                refractionStrengthPx = refractionStrengthPx,
            ).asComposeRenderEffect()
        } else {
            blurEffect.asComposeRenderEffect()
        }

        cachedWidth = width
        cachedHeight = height
        cachedBlurPx = blurPx
        cachedRadiusPx = cornerRadiusPx
        cachedRenderEffect = composed
        return composed
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun buildApi33RefractionChain(
        blurEffect: AndroidRenderEffect,
        width: Float,
        height: Float,
        cornerRadiusPx: Float,
        refractionBandPx: Float,
        refractionStrengthPx: Float,
    ): AndroidRenderEffect {
        val shader = (runtimeShader as? RuntimeShader)
            ?: RuntimeShader(LUCENT_REFRACTION_AGSL).also { runtimeShader = it }
        shader.setFloatUniform("resolution", width, height)
        shader.setFloatUniform("cornerRadius", cornerRadiusPx)
        shader.setFloatUniform("refractionBand", refractionBandPx)
        shader.setFloatUniform("refractionStrength", refractionStrengthPx)

        val refractionEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        return AndroidRenderEffect.createChainEffect(refractionEffect, blurEffect)
    }

    private companion object {
        const val LUCENT_REFRACTION_AGSL = """
            uniform shader content;
            uniform float2 resolution;
            uniform float cornerRadius;
            uniform float refractionBand;
            uniform float refractionStrength;

            float sdRoundedBox(float2 p, float2 b, float r) {
                float2 q = abs(p) - b + float2(r);
                return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
            }

            half4 main(float2 fragCoord) {
                float2 halfSize = max(resolution * 0.5, float2(1.0));
                float2 p = fragCoord - halfSize;
                float clampedR = min(cornerRadius, min(halfSize.x, halfSize.y));
                float d = sdRoundedBox(p, halfSize, clampedR);
                float edgeT = clamp(-d / max(refractionBand, 1.0), 0.0, 1.0);
                float bend = (1.0 - edgeT) * (1.0 - edgeT);

                float2 innerLimit = max(halfSize - float2(clampedR), float2(0.0));
                float2 inner = clamp(p, -innerLimit, innerLimit);
                float2 n = p - inner;
                float nLen = max(length(n), 0.0001);
                float2 normal = n / nLen;

                float2 warped = clamp(
                    fragCoord - normal * (bend * refractionStrength),
                    float2(0.5),
                    max(resolution - float2(0.5), float2(0.5))
                );
                return content.eval(warped);
            }
        """
    }
}

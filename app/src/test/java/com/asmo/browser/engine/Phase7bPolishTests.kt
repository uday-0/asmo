package com.asmo.browser.engine

import com.asmo.browser.ui.theme.LucentVisualConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase7bPolishTests {

    @Test
    fun `skia renderer mode defaults to single threaded gpu and maps env vars cleanly`() {
        assertEquals(SkiaRendererMode.GPU_SINGLE_THREAD, BrowserPreferencesState().skiaRendererMode)
        assertEquals(SkiaRendererMode.GPU_SINGLE_THREAD, SkiaRendererMode.fromWireKey(null))
        assertEquals(SkiaRendererMode.GPU_SINGLE_THREAD, SkiaRendererMode.fromWireKey("unknown_mode"))
        assertEquals(SkiaRendererMode.CPU_WORKERS, SkiaRendererMode.fromWireKey("cpu_workers"))
        assertEquals(SkiaRendererMode.ENGINE_DEFAULT, SkiaRendererMode.fromWireKey("engine_default"))

        val gpuSpec = SkiaRuntimeConfig.envSpecFor(SkiaRendererMode.GPU_SINGLE_THREAD)
        assertEquals("0", gpuSpec.gpuPaintingThreads)
        assertNull(gpuSpec.enableCpuRendering)

        val cpuSpec = SkiaRuntimeConfig.envSpecFor(SkiaRendererMode.CPU_WORKERS)
        assertNull(cpuSpec.gpuPaintingThreads)
        assertEquals("1", cpuSpec.enableCpuRendering)

        val defaultSpec = SkiaRuntimeConfig.envSpecFor(SkiaRendererMode.ENGINE_DEFAULT)
        assertNull(defaultSpec.gpuPaintingThreads)
        assertNull(defaultSpec.enableCpuRendering)
    }

    @Test
    fun `high refresh rate policy respects battery saver and selects max refresh mode matching resolution`() {
        assertTrue(RefreshRatePolicy.effectiveHighRefreshEnabled(highRefreshPref = true, batterySaverMode = false))
        assertFalse(RefreshRatePolicy.effectiveHighRefreshEnabled(highRefreshPref = true, batterySaverMode = true))
        assertFalse(RefreshRatePolicy.effectiveHighRefreshEnabled(highRefreshPref = false, batterySaverMode = false))

        val modes = listOf(
            DisplayModeSpec(modeId = 1, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f),
            DisplayModeSpec(modeId = 2, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f),
            DisplayModeSpec(modeId = 3, physicalWidth = 1440, physicalHeight = 3200, refreshRate = 144f),
        )
        val best = RefreshRatePolicy.selectBestDisplayMode(modes, currentWidth = 1080, currentHeight = 2400)
        assertEquals(2, best?.modeId)
        assertEquals(120f, best?.refreshRate ?: 0f, 0.01f)

        assertEquals(120f, RefreshRatePolicy.targetSurfaceFrameRate(effectiveHighRefresh = true, peakRefreshRateHz = 120f), 0.01f)
        assertEquals(0f, RefreshRatePolicy.targetSurfaceFrameRate(effectiveHighRefresh = false, peakRefreshRateHz = 120f), 0.01f)
    }

    @Test
    fun `interact to shorten bar collapses on scroll down or non editable tap and refuses mid page scroll up`() {
        var mode = BottomBarState.EXPANDED_BAR

        // Home screen ignores webpage collapse events
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.ScrollDownPastDeadzone(isHomeScreen = true))
        assertEquals(BottomBarState.EXPANDED_BAR, mode)

        // Downward scroll on loaded page collapses bar
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.ScrollDownPastDeadzone(isHomeScreen = false))
        assertEquals(BottomBarState.COLLAPSED_PILL, mode)

        // Mid-page upward scroll MUST stay collapsed
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.ScrollUpMidPage(isHomeScreen = false))
        assertEquals(BottomBarState.COLLAPSED_PILL, mode)

        // Reaching top of page expands back to EXPANDED_BAR
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.ReachedTopOfPage(isHomeScreen = false))
        assertEquals(BottomBarState.EXPANDED_BAR, mode)

        // Tapping editable DOM input stays expanded
        mode = BottomBarCollapseStateMachine.reduce(
            mode,
            BottomBarEvent.WebContentTapped(isHomeScreen = false, isEditableInput = true),
        )
        assertEquals(BottomBarState.EXPANDED_BAR, mode)

        // Tapping non-editable page content shortens to pill
        mode = BottomBarCollapseStateMachine.reduce(
            mode,
            BottomBarEvent.WebContentTapped(isHomeScreen = false, isEditableInput = false),
        )
        assertEquals(BottomBarState.COLLAPSED_PILL, mode)

        // Two-tap rule: 1st tap expands pill (not straight into keyboard), 2nd tap opens URL editor
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.CollapsedPillTapped)
        assertEquals(BottomBarState.EXPANDED_BAR, mode)

        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.UrlZoneTapped)
        assertEquals(BottomBarState.EDITING_URL, mode)

        // Navigating home or opening a new tab always restores EXPANDED_BAR
        mode = BottomBarCollapseStateMachine.reduce(mode, BottomBarEvent.NavigatedHomeOrNewTab)
        assertEquals(BottomBarState.EXPANDED_BAR, mode)
    }

    @Test
    fun `default frame paced preferences and 12px scroll listener script are configured correctly`() {
        val prefs = BrowserPreferencesState()
        assertTrue(prefs.highRefreshRateEnabled)
        assertFalse(prefs.rawEngineMode)
        assertFalse(prefs.floatingBarLiveBlur)
        assertFalse(LucentVisualConfig().floatingBarLiveBlur)

        assertTrue(WebScrollJsScripts.INSTALL_SCROLL_LISTENER_JS.contains("DEADZONE_PX = 12"))
        assertTrue(WebScrollJsScripts.INSTALL_SCROLL_LISTENER_JS.contains("reachedTopSeq"))
    }
}

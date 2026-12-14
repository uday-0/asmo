package com.asmo.browser.engine

enum class BottomBarState {
    EXPANDED_BAR,
    COLLAPSED_PILL,
    EDITING_URL,
}

sealed interface BottomBarEvent {
    data class ScrollDownPastDeadzone(val isHomeScreen: Boolean) : BottomBarEvent
    data class ScrollUpMidPage(val isHomeScreen: Boolean) : BottomBarEvent
    data class ReachedTopOfPage(val isHomeScreen: Boolean) : BottomBarEvent
    data class WebContentTapped(val isHomeScreen: Boolean, val isEditableInput: Boolean) : BottomBarEvent
    data object CollapsedPillTapped : BottomBarEvent
    data object UrlZoneTapped : BottomBarEvent
    data object SubmitOrCancelEdit : BottomBarEvent
    data object NavigatedHomeOrNewTab : BottomBarEvent
}

object BottomBarCollapseStateMachine {
    fun reduce(current: BottomBarState, event: BottomBarEvent): BottomBarState {
        return when (event) {
            is BottomBarEvent.ScrollDownPastDeadzone -> {
                if (!event.isHomeScreen && current == BottomBarState.EXPANDED_BAR) {
                    BottomBarState.COLLAPSED_PILL
                } else {
                    current
                }
            }

            is BottomBarEvent.ScrollUpMidPage -> current

            is BottomBarEvent.ReachedTopOfPage -> {
                if (!event.isHomeScreen && current == BottomBarState.COLLAPSED_PILL) {
                    BottomBarState.EXPANDED_BAR
                } else {
                    current
                }
            }

            is BottomBarEvent.WebContentTapped -> {
                if (!event.isHomeScreen && !event.isEditableInput && current == BottomBarState.EXPANDED_BAR) {
                    BottomBarState.COLLAPSED_PILL
                } else {
                    current
                }
            }

            BottomBarEvent.CollapsedPillTapped -> {
                if (current == BottomBarState.COLLAPSED_PILL) {
                    BottomBarState.EXPANDED_BAR
                } else {
                    current
                }
            }

            BottomBarEvent.UrlZoneTapped -> {
                if (current == BottomBarState.EXPANDED_BAR) {
                    BottomBarState.EDITING_URL
                } else {
                    current
                }
            }

            BottomBarEvent.SubmitOrCancelEdit -> {
                if (current == BottomBarState.EDITING_URL) {
                    BottomBarState.EXPANDED_BAR
                } else {
                    current
                }
            }

            BottomBarEvent.NavigatedHomeOrNewTab -> BottomBarState.EXPANDED_BAR
        }
    }
}

data class DisplayModeSpec(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float,
)

object RefreshRatePolicy {
    fun effectiveHighRefreshEnabled(
        highRefreshPref: Boolean,
        batterySaverMode: Boolean,
    ): Boolean = highRefreshPref && !batterySaverMode

    fun selectBestDisplayMode(
        modes: List<DisplayModeSpec>,
        currentWidth: Int,
        currentHeight: Int,
    ): DisplayModeSpec? {
        if (modes.isEmpty()) return null
        val sameResolution = if (currentWidth > 0 && currentHeight > 0) {
            modes.filter { it.physicalWidth == currentWidth && it.physicalHeight == currentHeight }
        } else {
            modes
        }
        val candidates = sameResolution.ifEmpty { modes }
        return candidates.maxByOrNull { it.refreshRate }
    }

    fun targetSurfaceFrameRate(
        effectiveHighRefresh: Boolean,
        peakRefreshRateHz: Float,
    ): Float {
        return if (effectiveHighRefresh && peakRefreshRateHz > 0f) peakRefreshRateHz else 0f
    }
}

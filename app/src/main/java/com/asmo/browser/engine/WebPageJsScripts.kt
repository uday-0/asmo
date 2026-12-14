package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

object WebPageJsScripts {
    fun buildPageScaleCall(scalePercent: Int): String {
        val clamped = AppConfig.clampPageScalePercent(scalePercent)
        val zoomValue = if (clamped == AppConfig.DEFAULT_PAGE_SCALE_PERCENT) {
            "''"
        } else {
            "'${clamped / 100.0}'"
        }
        return """
            (function() {
              try {
                if (document.documentElement) {
                  document.documentElement.style.zoom = $zoomValue;
                }
                if (document.body) {
                  document.body.style.zoom = '';
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    fun buildSafeViewportStyleCall(extraBottomPaddingPx: Int): String {
        val safePx = extraBottomPaddingPx.coerceIn(0, 400)
        return """
            (function() {
              try {
                var root = document.documentElement;
                if (!root) return;
                root.style.setProperty('--asmo-safe-area-bottom', '${safePx}px');
              } catch (_e) {}
            })();
        """.trimIndent()
    }
}

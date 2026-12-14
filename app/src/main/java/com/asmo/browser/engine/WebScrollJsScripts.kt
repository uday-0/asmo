package com.asmo.browser.engine

object WebScrollJsScripts {
    val INSTALL_SCROLL_LISTENER_JS = """
        (function() {
          if (window.__asmoScrollBridgeInstalled) {
            return;
          }
          window.__asmoScrollBridgeInstalled = true;

          function getWindowScrollTop() {
            return Math.max(
              0,
              window.scrollY || window.pageYOffset ||
                (document.documentElement ? document.documentElement.scrollTop : 0) || 0
            );
          }

          var initialY = getWindowScrollTop();
          var state = {
            anchorY: initialY,
            y: Math.round(initialY),
            dir: 'none',
            seq: 0,
            atTop: initialY <= 1,
            rafPending: false,
            lastEventMs: 0
          };
          window.__asmoScrollState = state;

          var DEADZONE_PX = 24;

          function evaluateDirection() {
            state.rafPending = false;
            var currentY = getWindowScrollTop();
            state.y = Math.round(currentY);
            state.atTop = currentY <= 1;
            if (currentY <= 8) {
              state.anchorY = currentY;
              if (state.dir !== 'up') {
                state.dir = 'up';
                state.seq += 1;
              }
              return;
            }
            var delta = currentY - state.anchorY;
            if (delta >= DEADZONE_PX) {
              state.anchorY = currentY;
              if (state.dir !== 'down') {
                state.dir = 'down';
                state.seq += 1;
              }
            } else if (delta <= -DEADZONE_PX) {
              state.anchorY = currentY;
              if (state.dir !== 'up') {
                state.dir = 'up';
                state.seq += 1;
              }
            }
          }

          window.addEventListener('scroll', function() {
            var now = Date.now();
            if (now - state.lastEventMs < 120 && getWindowScrollTop() > 1) {
              return;
            }
            state.lastEventMs = now;
            if (state.rafPending) return;
            state.rafPending = true;
            if (typeof window.requestAnimationFrame === 'function') {
              window.requestAnimationFrame(evaluateDirection);
            } else {
              evaluateDirection();
            }
          }, { passive: true });
        })();
    """.trimIndent()

    // Compact IPC check (never embeds full listener script during scroll ticks)
    const val READ_SCROLL_STATE_CALL =
        "(function(){var s=window.__asmoScrollState;return s?(s.dir+':'+s.seq+':'+(s.atTop?1:0)+':'+(s.y||0)):'';})()"
}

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
            dir: initialY <= 8 ? 'top' : 'none',
            seq: 0,
            wasAboveTop: initialY > 8,
            atTop: initialY <= 2,
            reachedTopSeq: 0,
            rafPending: false,
            lastEventMs: 0
          };
          window.__asmoScrollState = state;

          var DEADZONE_PX = 12;

          function evaluateDirection() {
            state.rafPending = false;
            var currentY = getWindowScrollTop();
            state.y = Math.round(currentY);
            state.atTop = currentY <= 2;
            if (currentY > 8) {
              state.wasAboveTop = true;
            }
            if (currentY <= 8) {
              state.anchorY = currentY;
              if (state.wasAboveTop) {
                state.wasAboveTop = false;
                state.reachedTopSeq += 1;
              }
              if (state.dir !== 'top') {
                state.dir = 'top';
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
              }
            }
          }

          window.addEventListener('scroll', function() {
            var now = Date.now();
            if (now - state.lastEventMs < 120 && getWindowScrollTop() > 8) {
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

    // Compact transition-only IPC check: dir:downSeq:pullAtTop:reachedTopSeq:y
    const val READ_SCROLL_STATE_CALL =
        "(function(){var s=window.__asmoScrollState;return s?(s.dir+':'+s.seq+':'+(s.atTop?1:0)+':'+s.reachedTopSeq+':'+(s.y||0)):'';})()"

    // Allow a subsequent downward scroll to emit a collapse transition after manually expanding pill mid-page
    const val RESET_SCROLL_DOWN_SIGNAL_CALL =
        "if(window.__asmoScrollState&&window.__asmoScrollState.dir==='down'){window.__asmoScrollState.dir='none';}"
}

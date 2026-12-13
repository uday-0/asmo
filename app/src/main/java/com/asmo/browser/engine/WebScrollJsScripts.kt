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

          var state = {
            lastY: getWindowScrollTop(),
            lastReportY: getWindowScrollTop(),
            dir: 'none',
            seq: 0
          };
          window.__asmoScrollState = state;

          var DEADZONE_PX = 12;
          var REPEAT_DOWN_PX = 64;

          function updateDirection(currentY, prevY) {
            if (currentY <= 4) {
              if (state.dir !== 'up') {
                state.dir = 'up';
                state.lastReportY = currentY;
                state.seq += 1;
              }
              return currentY;
            }
            var delta = currentY - prevY;
            if (Math.abs(delta) < DEADZONE_PX) {
              return prevY;
            }
            var nextDir = delta > 0 ? 'down' : 'up';
            if (state.dir !== nextDir) {
              state.dir = nextDir;
              state.lastReportY = currentY;
              state.seq += 1;
            } else if (nextDir === 'down' && (currentY - state.lastReportY) >= REPEAT_DOWN_PX) {
              state.lastReportY = currentY;
              state.seq += 1;
            }
            return currentY;
          }

          window.addEventListener('scroll', function() {
            state.lastY = updateDirection(getWindowScrollTop(), state.lastY);
          }, { passive: true });
        })();
    """.trimIndent()

    val READ_SCROLL_STATE_CALL = """
        (function() {
          if (!window.__asmoScrollBridgeInstalled) {
            $INSTALL_SCROLL_LISTENER_JS
          }
          var s = window.__asmoScrollState;
          if (!s) return 'none:0';
          return s.dir + ':' + s.seq;
        })();
    """.trimIndent()
}

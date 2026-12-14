package com.asmo.browser.video

object VideoAssistantJsBridge {
    val INSTALL_AND_READ_VIDEO_STATE_JS = """
        (function() {
          try {
            if (!window.__asmoVideoBridge) {
              window.__asmoVideoBridge = {
                aspectFill: false,
                assistantFullscreen: false,
                findActiveVideo: function() {
                  var videos = document.querySelectorAll('video');
                  if (!videos || videos.length === 0) return null;
                  var best = null;
                  var bestScore = -1;
                  for (var i = 0; i < videos.length; i++) {
                    var v = videos[i];
                    if (!v) continue;
                    var rect = v.getBoundingClientRect ? v.getBoundingClientRect() : { width: 0, height: 0 };
                    var area = (rect.width || 0) * (rect.height || 0);
                    var playingBonus = (!v.paused && !v.ended && v.readyState > 1) ? 10000000 : 0;
                    var srcBonus = (v.currentSrc || v.src || v.readyState > 0) ? 100000 : 0;
                    var score = playingBonus + srcBonus + area;
                    if (score > bestScore) {
                      bestScore = score;
                      best = v;
                    }
                  }
                  return best;
                },
                applyAspectStyle: function(v, fill) {
                  if (!v) return;
                  v.style.objectFit = fill ? 'cover' : 'contain';
                },
                setFullscreenDom: function(enable) {
                  var br = window.__asmoVideoBridge;
                  br.assistantFullscreen = !!enable;
                  var v = br.findActiveVideo();
                  var styleId = 'asmo-video-fs-style';
                  var styleEl = document.getElementById(styleId);
                  if (!enable) {
                    if (styleEl) styleEl.remove();
                    if (v) {
                      v.classList.remove('asmo-va-fs-video');
                      v.style.objectFit = '';
                    }
                    try {
                      if (document.fullscreenElement && document.exitFullscreen) {
                        document.exitFullscreen().catch(function(){});
                      }
                    } catch (_e) {}
                    return;
                  }
                  if (!v) return;
                  if (!styleEl) {
                    styleEl = document.createElement('style');
                    styleEl.id = styleId;
                    styleEl.textContent =
                      '.asmo-va-fs-video { ' +
                      '  position: fixed !important; inset: 0 !important; ' +
                      '  top: 0 !important; left: 0 !important; right: 0 !important; bottom: 0 !important; ' +
                      '  width: 100vw !important; height: 100vh !important; ' +
                      '  max-width: 100vw !important; max-height: 100vh !important; ' +
                      '  background: #000000 !important; ' +
                      '  z-index: 2147483640 !important; ' +
                      '  transform: none !important; margin: 0 !important; ' +
                      '}';
                    (document.head || document.documentElement).appendChild(styleEl);
                  }
                  v.classList.add('asmo-va-fs-video');
                  br.applyAspectStyle(v, br.aspectFill);
                }
              };
            }

            var br = window.__asmoVideoBridge;
            var v = br.findActiveVideo();
            if (!v || (!v.currentSrc && !v.src && v.readyState < 1)) {
              if (br.assistantFullscreen) br.setFullscreenDom(false);
              return JSON.stringify({ hasVideo: false });
            }

            var rect = v.getBoundingClientRect ? v.getBoundingClientRect() : { width: 0, height: 0 };
            var hasRenderedBounds = rect.width >= 60 && rect.height >= 40;
            if (!hasRenderedBounds && v.paused && v.currentTime === 0) {
              return JSON.stringify({ hasVideo: false });
            }

            var isNativeFs = !!(document.fullscreenElement || document.webkitFullscreenElement);
            var rawTitle = document.title || '';
            var ytTitle = document.querySelector('h2.slim-video-information-title, .slim-video-information-title, #title h1');
            if (ytTitle && ytTitle.textContent) {
              rawTitle = ytTitle.textContent.trim();
            }

            return JSON.stringify({
              hasVideo: true,
              isPlaying: !v.paused && !v.ended,
              currentTime: isFinite(v.currentTime) ? v.currentTime : 0,
              duration: isFinite(v.duration) ? v.duration : 0,
              playbackRate: isFinite(v.playbackRate) ? v.playbackRate : 1,
              muted: !!v.muted || v.volume === 0,
              title: rawTitle,
              isFullscreen: br.assistantFullscreen || isNativeFs,
              aspectFill: !!br.aspectFill
            });
          } catch (_e) {
            return '';
          }
        })();
    """.trimIndent()

    fun buildTogglePlayCall(): String = """
        (function() {
          try {
            var v = window.__asmoVideoBridge && window.__asmoVideoBridge.findActiveVideo();
            if (!v) return;
            if (v.paused || v.ended) {
              var p = v.play();
              if (p && typeof p.catch === 'function') p.catch(function(){});
            } else {
              v.pause();
            }
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSeekByCall(deltaSeconds: Float): String = """
        (function() {
          try {
            var v = window.__asmoVideoBridge && window.__asmoVideoBridge.findActiveVideo();
            if (!v) return;
            var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : Number.MAX_SAFE_INTEGER;
            var next = Math.max(0, Math.min(dur, (v.currentTime || 0) + ($deltaSeconds)));
            v.currentTime = next;
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSeekToCall(targetSeconds: Float): String = """
        (function() {
          try {
            var v = window.__asmoVideoBridge && window.__asmoVideoBridge.findActiveVideo();
            if (!v) return;
            var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : Number.MAX_SAFE_INTEGER;
            v.currentTime = Math.max(0, Math.min(dur, $targetSeconds));
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSetPlaybackRateCall(rate: Float): String = """
        (function() {
          try {
            var v = window.__asmoVideoBridge && window.__asmoVideoBridge.findActiveVideo();
            if (!v) return;
            v.playbackRate = $rate;
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildToggleMuteCall(): String = """
        (function() {
          try {
            var v = window.__asmoVideoBridge && window.__asmoVideoBridge.findActiveVideo();
            if (!v) return;
            v.muted = !v.muted;
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSetAspectFillCall(fill: Boolean): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            if (!br) return;
            br.aspectFill = ${fill};
            var v = br.findActiveVideo();
            br.applyAspectStyle(v, ${fill});
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSetFullscreenCall(enable: Boolean): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            if (br) br.setFullscreenDom(${enable});
          } catch (_e) {}
        })();
    """.trimIndent()
}

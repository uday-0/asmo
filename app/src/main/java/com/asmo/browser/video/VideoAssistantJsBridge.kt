package com.asmo.browser.video

object VideoAssistantJsBridge {
    const val PAUSE_ALL_MEDIA_JS =
        "(function(){try{var m=document.querySelectorAll('video,audio');for(var i=0;i<m.length;i++){if(!m[i].paused&&!m[i].ended)m[i].pause();}}catch(_e){}})()"

    val INSTALL_VIDEO_EVENTS_JS = """
        (function() {
          try {
            if (!window.__asmoVideoBridge) {
              var br = {
                aspectFill: false,
                assistantFullscreen: false,
                hudExpanded: false,
                activeVideo: null,
                cachedSnapshot: { hasVideo: false },
                findActiveVideo: function() {
                  var cur = br.activeVideo;
                  if (cur && cur.isConnected && (!cur.paused && !cur.ended || cur.readyState > 0)) {
                    return cur;
                  }
                  var videos = document.getElementsByTagName('video');
                  if (!videos || videos.length === 0) return null;
                  var best = null;
                  var bestScore = -1;
                  for (var i = 0; i < videos.length && i < 8; i++) {
                    var v = videos[i];
                    if (!v) continue;
                    var playingBonus = (!v.paused && !v.ended && v.readyState > 1) ? 10000 : 0;
                    var srcBonus = (v.currentSrc || v.src || v.readyState > 0) ? 100 : 0;
                    var score = playingBonus + srcBonus;
                    if (score > bestScore) {
                      bestScore = score;
                      best = v;
                    }
                  }
                  br.activeVideo = best;
                  return best;
                },
                refreshSnapshot: function(targetVideo) {
                  var v = targetVideo || br.findActiveVideo();
                  if (!v || (!v.currentSrc && !v.src && v.readyState < 1)) {
                    if (br.assistantFullscreen) br.setFullscreenDom(false);
                    br.cachedSnapshot = { hasVideo: false };
                    return br.cachedSnapshot;
                  }
                  var isNativeFs = !!(document.fullscreenElement || document.webkitFullscreenElement);
                  var rawTitle = document.title || '';
                  br.cachedSnapshot = {
                    hasVideo: true,
                    isPlaying: !v.paused && !v.ended,
                    currentTime: isFinite(v.currentTime) ? v.currentTime : 0,
                    duration: isFinite(v.duration) ? v.duration : 0,
                    playbackRate: isFinite(v.playbackRate) ? v.playbackRate : 1,
                    muted: !!v.muted || v.volume === 0,
                    title: rawTitle,
                    isFullscreen: br.assistantFullscreen || isNativeFs,
                    aspectFill: !!br.aspectFill
                  };
                  return br.cachedSnapshot;
                },
                applyAspectStyle: function(v, fill) {
                  if (!v) return;
                  v.style.objectFit = fill ? 'cover' : 'contain';
                },
                setFullscreenDom: function(enable) {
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
              window.__asmoVideoBridge = br;

              var onMediaEvt = function(ev) {
                var target = ev && ev.target;
                if (!target || target.tagName !== 'VIDEO') return;
                if (ev.type === 'timeupdate' && !br.assistantFullscreen && !br.hudExpanded) {
                  return;
                }
                br.activeVideo = target;
                br.refreshSnapshot(target);
              };

              document.addEventListener('play', onMediaEvt, true);
              document.addEventListener('pause', onMediaEvt, true);
              document.addEventListener('ended', onMediaEvt, true);
              document.addEventListener('loadedmetadata', onMediaEvt, true);
              document.addEventListener('ratechange', onMediaEvt, true);
              document.addEventListener('volumechange', onMediaEvt, true);
              document.addEventListener('timeupdate', onMediaEvt, true);
            }
            window.__asmoVideoBridge.refreshSnapshot(null);
          } catch (_e) {}
        })();
    """.trimIndent()

    val READ_VIDEO_STATE_ONLY_JS = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            if (!br) return '';
            var snap = (br.assistantFullscreen || br.hudExpanded) ? br.refreshSnapshot(null) : br.cachedSnapshot;
            return JSON.stringify(snap || { hasVideo: false });
          } catch (_e) {
            return '';
          }
        })();
    """.trimIndent()

    fun buildSetHudExpandedCall(expanded: Boolean): String = """
        (function(){ try { if (window.__asmoVideoBridge) window.__asmoVideoBridge.hudExpanded = $expanded; } catch(_e){} })();
    """.trimIndent()

    val INSTALL_AND_READ_VIDEO_STATE_JS = """
        (function() {
          try {
            if (!window.__asmoVideoBridge) {
              $INSTALL_VIDEO_EVENTS_JS
            }
            var br = window.__asmoVideoBridge;
            if (!br) return '';
            var snap = (br.assistantFullscreen || br.hudExpanded) ? br.refreshSnapshot(null) : br.cachedSnapshot;
            return JSON.stringify(snap || { hasVideo: false });
          } catch (_e) {
            return '';
          }
        })();
    """.trimIndent()

    fun buildTogglePlayCall(): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            var v = br && br.findActiveVideo();
            if (!v) return;
            if (v.paused || v.ended) {
              var p = v.play();
              if (p && typeof p.catch === 'function') p.catch(function(){});
            } else {
              v.pause();
            }
            br.refreshSnapshot(v);
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSeekByCall(deltaSeconds: Float): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            var v = br && br.findActiveVideo();
            if (!v) return;
            var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : Number.MAX_SAFE_INTEGER;
            v.currentTime = Math.max(0, Math.min(dur, (v.currentTime || 0) + ($deltaSeconds)));
            br.refreshSnapshot(v);
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSeekToCall(targetSeconds: Float): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            var v = br && br.findActiveVideo();
            if (!v) return;
            var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : Number.MAX_SAFE_INTEGER;
            v.currentTime = Math.max(0, Math.min(dur, $targetSeconds));
            br.refreshSnapshot(v);
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSetPlaybackRateCall(rate: Float): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            var v = br && br.findActiveVideo();
            if (!v) return;
            v.playbackRate = $rate;
            br.refreshSnapshot(v);
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildToggleMuteCall(): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            var v = br && br.findActiveVideo();
            if (!v) return;
            v.muted = !v.muted;
            br.refreshSnapshot(v);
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
            br.refreshSnapshot(v);
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildSetFullscreenCall(enable: Boolean): String = """
        (function() {
          try {
            var br = window.__asmoVideoBridge;
            if (br) {
              br.setFullscreenDom(${enable});
              br.refreshSnapshot(null);
            }
          } catch (_e) {}
        })();
    """.trimIndent()
}

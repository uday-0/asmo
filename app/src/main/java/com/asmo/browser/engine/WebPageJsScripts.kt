package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

object WebPageJsScripts {
    fun buildPageScaleCall(
        scalePercent: Int,
        textSizePercent: Int = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
    ): String {
        val clampedScale = AppConfig.clampPageScalePercent(scalePercent)
        val clampedText = AppConfig.clampTextSizePercent(textSizePercent)
        val zoomValue = if (clampedScale == AppConfig.DEFAULT_PAGE_SCALE_PERCENT) {
            "''"
        } else {
            "'${clampedScale / 100.0}'"
        }
        val textAdjustValue = if (clampedText == AppConfig.DEFAULT_TEXT_SIZE_PERCENT) {
            "''"
        } else {
            "'${clampedText}%'"
        }
        return """
            (function() {
              try {
                var root = document.documentElement;
                if (root) {
                  root.style.zoom = $zoomValue;
                  root.style.webkitTextSizeAdjust = $textAdjustValue;
                  root.style.textSizeAdjust = $textAdjustValue;
                }
                if (document.body) {
                  document.body.style.zoom = '';
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    fun buildSmartFooterLiftCall(barLiftCssPx: Int, scrollPaddingCssPx: Int): String {
        val lift = barLiftCssPx.coerceIn(0, 260)
        val pad = scrollPaddingCssPx.coerceIn(0, 260)
        return """
            (function() {
              try {
                var root = document.documentElement;
                if (root) {
                  root.style.setProperty('--asmo-bottom-bar-height', '${lift}px');
                }
                window.__asmoFooterLiftPx = $lift;
                window.__asmoFooterScrollPadPx = $pad;

                function applyLiftPass() {
                  var liftPx = window.__asmoFooterLiftPx || 0;
                  var scrollPad = window.__asmoFooterScrollPadPx || 0;

                  if (document.body) {
                    if (document.body.dataset.asmoOrigPadBottom === undefined) {
                      document.body.dataset.asmoOrigPadBottom = document.body.style.paddingBottom || '';
                    }
                    var basePad = parseFloat(window.getComputedStyle(document.body).paddingBottom) || 0;
                    if (document.body.dataset.asmoAppliedPad === '1' || basePad < scrollPad) {
                      document.body.style.paddingBottom = scrollPad + 'px';
                      document.body.dataset.asmoAppliedPad = '1';
                    }
                  }

                  var vh = window.innerHeight || 0;
                  var vw = window.innerWidth || 0;
                  if (vh <= 0 || vw <= 0) return;

                  var candidates = document.querySelectorAll('ytm-pivot-bar-renderer, footer, nav, [role="navigation"], [style*="fixed"], [style*="sticky"], body > div, body > section');
                  var seen = [];
                  for (var i = 0; i < candidates.length && i < 160; i++) {
                    var el = candidates[i];
                    if (!el || el.nodeType !== 1) continue;
                    var cs = window.getComputedStyle(el);
                    if (!cs) continue;
                    var isPivot = el.tagName === 'YTM-PIVOT-BAR-RENDERER';
                    if (!isPivot && cs.position !== 'fixed' && cs.position !== 'sticky') continue;

                    var rect = el.getBoundingClientRect();
                    if (rect.width <= 0 || rect.height <= 0) continue;
                    if (rect.height > 96 || rect.width < vw * 0.60) continue;

                    var prevApplied = parseFloat(el.dataset.asmoCurrentLift || '0') || 0;
                    var unliftedBottom = rect.bottom + prevApplied;
                    if (vh - unliftedBottom > 26 && !isPivot) continue;

                    if (el.dataset.asmoOrigTransform === undefined) {
                      el.dataset.asmoOrigTransform = el.style.transform || '';
                      el.dataset.asmoOrigTransition = el.style.transition || '';
                    }
                    el.style.transition = (el.dataset.asmoOrigTransition ? el.dataset.asmoOrigTransition + ', ' : '') + 'transform 210ms cubic-bezier(0.22, 1, 0.36, 1)';
                    var baseTf = el.dataset.asmoOrigTransform && el.dataset.asmoOrigTransform !== 'none'
                      ? el.dataset.asmoOrigTransform + ' ' : '';
                    el.style.transform = baseTf + 'translateY(-' + liftPx + 'px)';
                    el.dataset.asmoCurrentLift = String(liftPx);
                    seen.push(el);
                  }
                }

                if (!window.__asmoFooterLiftInstalled) {
                  window.__asmoFooterLiftInstalled = true;
                  var scheduled = false;
                  var schedulePass = function() {
                    if (scheduled) return;
                    scheduled = true;
                    window.requestAnimationFrame(function() {
                      scheduled = false;
                      applyLiftPass();
                    });
                  };
                  window.addEventListener('resize', schedulePass, { passive: true });
                  if (typeof MutationObserver === 'function' && (document.body || document.documentElement)) {
                    var obs = new MutationObserver(schedulePass);
                    obs.observe(document.body || document.documentElement, { childList: true, subtree: true });
                  }
                }
                applyLiftPass();
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    val CLEAR_SMART_FOOTER_LIFT_CALL = """
        (function() {
          try {
            window.__asmoFooterLiftPx = 0;
            window.__asmoFooterScrollPadPx = 0;
            var root = document.documentElement;
            if (root) {
              root.style.removeProperty('--asmo-bottom-bar-height');
            }
            if (document.body && document.body.dataset.asmoOrigPadBottom !== undefined) {
              document.body.style.paddingBottom = document.body.dataset.asmoOrigPadBottom;
              delete document.body.dataset.asmoOrigPadBottom;
              delete document.body.dataset.asmoAppliedPad;
            }
            var lifted = document.querySelectorAll('[data-asmo-current-lift]');
            for (var i = 0; i < lifted.length; i++) {
              var el = lifted[i];
              el.style.transform = el.dataset.asmoOrigTransform || '';
              if (el.dataset.asmoOrigTransition !== undefined) {
                el.style.transition = el.dataset.asmoOrigTransition;
              }
              delete el.dataset.asmoCurrentLift;
              delete el.dataset.asmoOrigTransform;
              delete el.dataset.asmoOrigTransition;
            }
          } catch (_e) {}
        })();
    """.trimIndent()

    fun buildWebsiteDarkModeCall(
        enabled: Boolean,
        respectSiteDarkTheme: Boolean,
        brightnessPercent: Int,
    ): String {
        val clampedBrightness = AppConfig.clampDarkBrightnessPercent(brightnessPercent)
        val brightnessFloat = clampedBrightness / 100.0
        val enabledStr = enabled.toString()
        val respectStr = respectSiteDarkTheme.toString()

        return """
            (function() {
              try {
                var styleId = 'asmo-dark-mode-style';
                var existing = document.getElementById(styleId);
                if (!$enabledStr) {
                  if (existing) existing.remove();
                  return;
                }

                function parseLuminance(rgbStr) {
                  if (!rgbStr || rgbStr === 'transparent' || rgbStr === 'rgba(0, 0, 0, 0)') return null;
                  var m = rgbStr.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)/);
                  if (!m) return null;
                  if (m[4] !== undefined && parseFloat(m[4]) < 0.25) return null;
                  var r = Number(m[1]) / 255;
                  var g = Number(m[2]) / 255;
                  var b = Number(m[3]) / 255;
                  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
                }

                var alreadyDark = false;
                if ($respectStr) {
                  var rootBg = document.documentElement ? window.getComputedStyle(document.documentElement).backgroundColor : '';
                  var bodyBg = document.body ? window.getComputedStyle(document.body).backgroundColor : '';
                  var lum = parseLuminance(bodyBg);
                  if (lum === null) lum = parseLuminance(rootBg);
                  if (lum !== null && lum < 0.30) {
                    alreadyDark = true;
                  }
                  var metaScheme = document.querySelector('meta[name="color-scheme"]');
                  if (metaScheme && (metaScheme.content || '').toLowerCase().indexOf('dark') !== -1 && (lum === null || lum < 0.45)) {
                    alreadyDark = true;
                  }
                }

                if (!existing) {
                  existing = document.createElement('style');
                  existing.id = styleId;
                  (document.head || document.documentElement).appendChild(existing);
                }

                if (alreadyDark) {
                  existing.textContent = 'html { color-scheme: dark !important; filter: brightness($brightnessFloat) !important; }';
                } else {
                  existing.textContent =
                    'html { color-scheme: dark !important; background-color: #111318 !important; filter: invert(0.92) hue-rotate(180deg) brightness($brightnessFloat) !important; } ' +
                    'img, video, picture, canvas, svg, iframe, [style*="background-image"] { filter: invert(1) hue-rotate(180deg) !important; } ' +
                    'picture img, svg *, video *, [style*="background-image"] img { filter: none !important; }';
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    fun buildJavaScriptRuntimePolicyCall(enableJavaScript: Boolean): String {
        if (enableJavaScript) {
            return "(function(){ try { var m = document.getElementById('asmo-nojs-csp'); if (m) m.remove(); window.__asmoJsBlocked = false; } catch(_e){} })();"
        }
        return """
            (function() {
              try {
                window.__asmoJsBlocked = true;
                if (!document.getElementById('asmo-nojs-csp') && (document.head || document.documentElement)) {
                  var meta = document.createElement('meta');
                  meta.id = 'asmo-nojs-csp';
                  meta.httpEquiv = 'Content-Security-Policy';
                  meta.content = "script-src 'none'";
                  (document.head || document.documentElement).prepend(meta);
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    fun buildPrivacySignalsCall(
        gpcAndDntEnabled: Boolean,
        blockAutoRedirects: Boolean,
        askBeforeExternalApps: Boolean,
        strictAntiTracking: Boolean,
    ): String {
        val gpcJs = gpcAndDntEnabled.toString()
        val autoRedirectJs = blockAutoRedirects.toString()
        val externalAskJs = askBeforeExternalApps.toString()
        val strictJs = strictAntiTracking.toString()

        return """
            (function() {
              try {
                window.__asmoPrivacyCfg = {
                  gpc: $gpcJs,
                  blockRedirects: $autoRedirectJs,
                  askExternal: $externalAskJs,
                  strict: $strictJs
                };
                if ($gpcJs) {
                  try {
                    if (navigator.globalPrivacyControl !== true) {
                      Object.defineProperty(navigator, 'globalPrivacyControl', {
                        get: function() { return true; },
                        configurable: true
                      });
                    }
                  } catch (_e) {}
                  try {
                    if (navigator.doNotTrack !== '1') {
                      Object.defineProperty(navigator, 'doNotTrack', {
                        get: function() { return '1'; },
                        configurable: true
                      });
                    }
                  } catch (_e) {}
                }
                if (!window.__asmoPrivacyInstalled) {
                  window.__asmoPrivacyInstalled = true;
                  window.__asmoLastGestureTs = 0;
                  window.__asmoPopupBlockedCount = window.__asmoPopupBlockedCount || 0;
                  window.__asmoStrictTrackerBlockedCount = window.__asmoStrictTrackerBlockedCount || 0;
                  window.__asmoPendingExternalUri = '';
                  var markGesture = function() { window.__asmoLastGestureTs = Date.now(); };
                  document.addEventListener('pointerdown', markGesture, { capture: true, passive: true });
                  document.addEventListener('touchstart', markGesture, { capture: true, passive: true });
                  document.addEventListener('keydown', markGesture, { capture: true, passive: true });

                  var origOpen = window.open;
                  window.open = function(targetUrl) {
                    var cfg = window.__asmoPrivacyCfg || {};
                    if (cfg.blockRedirects) {
                      var elapsed = Date.now() - (window.__asmoLastGestureTs || 0);
                      if (elapsed > 2200) {
                        window.__asmoPopupBlockedCount += 1;
                        return null;
                      }
                    }
                    if (cfg.askExternal && typeof targetUrl === 'string' && /^(intent|market|tel|mailto|sms|whatsapp|tg):/i.test(targetUrl.trim())) {
                      window.__asmoPendingExternalUri = targetUrl.trim();
                      return null;
                    }
                    return origOpen ? origOpen.apply(this, arguments) : null;
                  };

                  document.addEventListener('click', function(ev) {
                    var cfg = window.__asmoPrivacyCfg || {};
                    if (!cfg.askExternal) return;
                    var t = ev.target;
                    while (t && t.tagName !== 'A') t = t.parentElement;
                    if (!t) return;
                    var href = t.getAttribute('href');
                    if (!href) return;
                    var trimmed = href.trim();
                    if (/^(intent|market|tel|mailto|sms|whatsapp|tg):/i.test(trimmed)) {
                      ev.preventDefault();
                      ev.stopImmediatePropagation();
                      window.__asmoPendingExternalUri = trimmed;
                    }
                  }, true);

                  if (typeof navigator.sendBeacon === 'function') {
                    var origBeacon = navigator.sendBeacon.bind(navigator);
                    navigator.sendBeacon = function(url, data) {
                      var cfg = window.__asmoPrivacyCfg || {};
                      if (cfg.strict && typeof url === 'string') {
                        var low = url.toLowerCase();
                        if (low.indexOf('analytics') !== -1 || low.indexOf('telemetry') !== -1 ||
                            low.indexOf('doubleclick') !== -1 || low.indexOf('pixel') !== -1 ||
                            low.indexOf('/beacon') !== -1 || low.indexOf('/collect') !== -1) {
                          window.__asmoStrictTrackerBlockedCount += 1;
                          return true;
                        }
                      }
                      return origBeacon(url, data);
                    };
                  }
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    val READ_PRIVACY_EVENTS_JS = """
        (function() {
          try {
            var pTotal = window.__asmoPopupBlockedCount || 0;
            var pLast = window.__asmoPopupBlockedLast || 0;
            var pDelta = Math.max(0, pTotal - pLast);
            window.__asmoPopupBlockedLast = pTotal;
            var tTotal = window.__asmoStrictTrackerBlockedCount || 0;
            var tLast = window.__asmoStrictTrackerLast || 0;
            var tDelta = Math.max(0, tTotal - tLast);
            window.__asmoStrictTrackerLast = tTotal;
            var ext = window.__asmoPendingExternalUri || '';
            window.__asmoPendingExternalUri = '';
            return JSON.stringify({ p: pDelta, t: tDelta, ext: ext });
          } catch (_e) {
            return '';
          }
        })();
    """.trimIndent()
}

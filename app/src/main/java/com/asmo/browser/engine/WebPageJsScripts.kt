package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig
import com.asmo.browser.config.PureJson
import kotlin.math.roundToInt

data class ForceDarkPalette(
    val pageBgHex: String,
    val cardBgHex: String,
    val inputBgHex: String,
    val primaryTextHex: String,
    val secondaryTextHex: String,
    val borderRgba: String,
    val linkHex: String,
)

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
                  root.style.setProperty('--asmo-bottom-offset', '${lift}px');
                }
                var styleId = 'asmo-footer-lift-style';
                if (!document.getElementById(styleId)) {
                  var st = document.createElement('style');
                  st.id = styleId;
                  st.textContent =
                    '.asmo-lifted-footer { ' +
                    '  transform: translateY(calc(-1 * var(--asmo-bottom-offset, 0px))) !important; ' +
                    '  transition: transform 210ms cubic-bezier(0.22, 1, 0.36, 1) !important; ' +
                    '}';
                  (document.head || document.documentElement).appendChild(st);
                }

                function scanBottomBars() {
                  if (document.body && !document.body.dataset.asmoAppliedPad) {
                    var basePad = parseFloat(window.getComputedStyle(document.body).paddingBottom) || 0;
                    if (basePad < $pad) {
                      document.body.dataset.asmoOrigPadBottom = document.body.style.paddingBottom || '';
                      document.body.style.paddingBottom = '${pad}px';
                      document.body.dataset.asmoAppliedPad = '1';
                    }
                  }
                  var vh = window.innerHeight || 0;
                  var vw = window.innerWidth || 0;
                  if (vh <= 0 || vw <= 0) return;

                  var candidates = document.querySelectorAll(
                    'ytm-pivot-bar-renderer, footer, nav, [role="navigation"], [style*="fixed"], [style*="sticky"]'
                  );
                  for (var i = 0; i < candidates.length && i < 80; i++) {
                    var el = candidates[i];
                    if (!el || el.nodeType !== 1 || el.classList.contains('asmo-lifted-footer')) continue;
                    var isPivot = el.tagName === 'YTM-PIVOT-BAR-RENDERER';
                    if (!isPivot) {
                      var cs = window.getComputedStyle(el);
                      if (!cs || (cs.position !== 'fixed' && cs.position !== 'sticky')) continue;
                    }
                    var rect = el.getBoundingClientRect();
                    if (rect.width <= 0 || rect.height <= 0) continue;
                    if (rect.height > 96 || rect.width < vw * 0.60) continue;
                    if (vh - rect.bottom > 28 && !isPivot) continue;
                    el.classList.add('asmo-lifted-footer');
                  }
                }

                if (!window.__asmoFooterResizeBound) {
                  window.__asmoFooterResizeBound = true;
                  var resizeTimer = 0;
                  window.addEventListener('resize', function() {
                    if (resizeTimer) clearTimeout(resizeTimer);
                    resizeTimer = setTimeout(scanBottomBars, 160);
                  }, { passive: true });
                }
                scanBottomBars();
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    fun buildUpdateFooterOffsetCall(barLiftCssPx: Int, scrollPaddingCssPx: Int): String {
        val lift = barLiftCssPx.coerceIn(0, 260)
        val pad = scrollPaddingCssPx.coerceIn(0, 260)
        return """
            (function() {
              try {
                var root = document.documentElement;
                if (root) {
                  root.style.setProperty('--asmo-bottom-bar-height', '${lift}px');
                  root.style.setProperty('--asmo-bottom-offset', '${lift}px');
                }
                if (document.body && document.body.dataset.asmoAppliedPad === '1') {
                  document.body.style.paddingBottom = '${pad}px';
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    val CLEAR_SMART_FOOTER_LIFT_CALL = """
        (function() {
          try {
            var root = document.documentElement;
            if (root) {
              root.style.removeProperty('--asmo-bottom-bar-height');
              root.style.removeProperty('--asmo-bottom-offset');
            }
            if (document.body && document.body.dataset.asmoOrigPadBottom !== undefined) {
              document.body.style.paddingBottom = document.body.dataset.asmoOrigPadBottom;
              delete document.body.dataset.asmoOrigPadBottom;
              delete document.body.dataset.asmoAppliedPad;
            }
            var lifted = document.getElementsByClassName('asmo-lifted-footer');
            while (lifted && lifted.length > 0) {
              lifted[0].classList.remove('asmo-lifted-footer');
            }
          } catch (_e) {}
        })();
    """.trimIndent()

    fun computeForceDarkPalette(intensityPercent: Int): ForceDarkPalette {
        val clamped = AppConfig.clampDarkIntensityPercent(intensityPercent)
        val t = clamped / 100f

        fun lerpRgb(r0: Int, g0: Int, b0: Int, r1: Int, g1: Int, b1: Int): String {
            val r = (r0 + (r1 - r0) * t).roundToInt().coerceIn(0, 255)
            val g = (g0 + (g1 - g0) * t).roundToInt().coerceIn(0, 255)
            val b = (b0 + (b1 - b0) * t).roundToInt().coerceIn(0, 255)
            return "#%02X%02X%02X".format(r, g, b)
        }

        val pageBg = if (t <= 0.7f) {
            val sub = t / 0.7f
            val r = (0x24 + (0x14 - 0x24) * sub).roundToInt()
            val g = (0x28 + (0x16 - 0x28) * sub).roundToInt()
            val b = (0x30 + (0x1B - 0x30) * sub).roundToInt()
            "#%02X%02X%02X".format(r, g, b)
        } else {
            val sub = (t - 0.7f) / 0.3f
            val r = (0x14 * (1f - sub)).roundToInt().coerceAtLeast(0)
            val g = (0x16 * (1f - sub)).roundToInt().coerceAtLeast(0)
            val b = (0x1B * (1f - sub)).roundToInt().coerceAtLeast(0)
            "#%02X%02X%02X".format(r, g, b)
        }

        val cardBg = lerpRgb(0x2F, 0x34, 0x3F, 0x0E, 0x10, 0x14)
        val inputBg = lerpRgb(0x26, 0x2A, 0x33, 0x16, 0x18, 0x1F)

        return ForceDarkPalette(
            pageBgHex = pageBg,
            cardBgHex = cardBg,
            inputBgHex = inputBg,
            primaryTextHex = "#ECEFF4",
            secondaryTextHex = "#AEB7C4",
            borderRgba = "rgba(255,255,255,0.14)",
            linkHex = "#8AB4F8",
        )
    }

    fun buildWebsiteDarkModeCall(
        forceDarkEnabled: Boolean,
        respectSiteDarkTheme: Boolean,
        intensityPercent: Int = AppConfig.DEFAULT_DARK_INTENSITY_PERCENT,
        brightnessPercent: Int = AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT,
    ): String {
        val clampedBrightness = AppConfig.clampDarkBrightnessPercent(brightnessPercent)
        val brightnessFloat = clampedBrightness / 100.0
        val forceStr = forceDarkEnabled.toString()
        val respectStr = respectSiteDarkTheme.toString()
        val darkPalette = computeForceDarkPalette(intensityPercent)

        val mediaDimCss = if (clampedBrightness < 100) {
            "img, picture, video, [style*='background-image'] { filter: brightness($brightnessFloat) !important; } " +
                "picture img, video img { filter: none !important; } "
        } else {
            ""
        }

        val semanticForceCss = PureJson.encode(
            "html, body { color-scheme: dark !important; background-color: ${darkPalette.pageBgHex} !important; color: ${darkPalette.primaryTextHex} !important; } " +
                "header, main, nav, section, article, aside, footer, form, table, th, td, dialog, blockquote, " +
                "[role='main'], [role='navigation'], [role='dialog'] { " +
                "background-color: ${darkPalette.cardBgHex} !important; color: ${darkPalette.primaryTextHex} !important; border-color: ${darkPalette.borderRgba} !important; } " +
                "p, h1, h2, h3, h4, h5, h6, li, dt, dd, label, caption { color: ${darkPalette.primaryTextHex} !important; } " +
                "a { color: ${darkPalette.linkHex} !important; } " +
                "input, textarea, select, button { background-color: ${darkPalette.inputBgHex} !important; color: ${darkPalette.primaryTextHex} !important; border-color: ${darkPalette.borderRgba} !important; } " +
                "img, picture, video, canvas, svg, [role='img'], [style*='background-image'] { background-color: transparent !important; } " +
                mediaDimCss,
        )

        if (!forceDarkEnabled) {
            return "(function(){ try { var st = document.getElementById('asmo-dark-mode-style'); if (st) st.remove(); } catch(_e){} })();"
        }

        return """
            (function() {
              try {
                var styleId = 'asmo-dark-mode-style';
                var existing = document.getElementById(styleId);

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

                if (alreadyDark) {
                  if (existing) existing.remove();
                  return;
                }

                if (!existing) {
                  existing = document.createElement('style');
                  existing.id = styleId;
                  (document.head || document.documentElement).appendChild(existing);
                }

                var css = $semanticForceCss;
                if (existing.textContent !== css) {
                  existing.textContent = css;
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

    fun buildFindInPageCall(query: String, activeIndex: Int): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return CLEAR_FIND_IN_PAGE_CALL
        }
        val quotedQuery = PureJson.encode(trimmed)
        return """
            (function() {
              try {
                var clearMarks = function() {
                  var old = document.querySelectorAll('mark[data-asmo-find="1"]');
                  for (var i = 0; i < old.length; i++) {
                    var mk = old[i];
                    var parent = mk.parentNode;
                    if (parent) {
                      parent.replaceChild(document.createTextNode(mk.textContent || ''), mk);
                      parent.normalize();
                    }
                  }
                };
                clearMarks();
                var q = $quotedQuery;
                if (!q || !document.body) return '0:0';
                var lowerQ = q.toLowerCase();
                var qLen = q.length;
                var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
                var nodes = [];
                var node;
                while ((node = walker.nextNode())) {
                  var p = node.parentElement;
                  if (!p) continue;
                  var tag = p.tagName;
                  if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'NOSCRIPT' || tag === 'TEXTAREA' || tag === 'INPUT' || tag === 'MARK') continue;
                  if ((node.nodeValue || '').toLowerCase().indexOf(lowerQ) !== -1) {
                    nodes.push(node);
                  }
                }
                var marks = [];
                for (var ni = 0; ni < nodes.length && marks.length < 600; ni++) {
                  var textNode = nodes[ni];
                  var val = textNode.nodeValue || '';
                  var lowVal = val.toLowerCase();
                  var cursor = 0;
                  var idx = lowVal.indexOf(lowerQ, cursor);
                  if (idx === -1) continue;
                  var frag = document.createDocumentFragment();
                  while (idx !== -1 && marks.length < 600) {
                    if (idx > cursor) {
                      frag.appendChild(document.createTextNode(val.slice(cursor, idx)));
                    }
                    var mark = document.createElement('mark');
                    mark.setAttribute('data-asmo-find', '1');
                    mark.style.backgroundColor = '#FEF08A';
                    mark.style.color = '#111111';
                    mark.style.borderRadius = '3px';
                    mark.style.padding = '0 1px';
                    mark.textContent = val.slice(idx, idx + qLen);
                    frag.appendChild(mark);
                    marks.push(mark);
                    cursor = idx + qLen;
                    idx = lowVal.indexOf(lowerQ, cursor);
                  }
                  if (cursor < val.length) {
                    frag.appendChild(document.createTextNode(val.slice(cursor)));
                  }
                  if (textNode.parentNode) {
                    textNode.parentNode.replaceChild(frag, textNode);
                  }
                }
                var total = marks.length;
                if (total === 0) return '0:0';
                var safeIdx = (($activeIndex % total) + total) % total;
                var activeMark = marks[safeIdx];
                if (activeMark) {
                  activeMark.style.backgroundColor = '#F59E0B';
                  activeMark.style.color = '#FFFFFF';
                  activeMark.scrollIntoView({ behavior: 'smooth', block: 'center' });
                }
                return safeIdx + ':' + total;
              } catch (_e) {
                return '0:0';
              }
            })();
        """.trimIndent()
    }

    val CLEAR_FIND_IN_PAGE_CALL = """
        (function() {
          try {
            var old = document.querySelectorAll('mark[data-asmo-find="1"]');
            for (var i = 0; i < old.length; i++) {
              var mk = old[i];
              var parent = mk.parentNode;
              if (parent) {
                parent.replaceChild(document.createTextNode(mk.textContent || ''), mk);
                parent.normalize();
              }
            }
          } catch (_e) {}
          return '0:0';
        })();
    """.trimIndent()

    val INSTALL_LONG_PRESS_LISTENER_JS = """
        (function() {
          if (window.__asmoLongPressInstalled) return;
          window.__asmoLongPressInstalled = true;
          window.__asmoPendingContextTarget = '';

          var timerId = 0;
          var startX = 0;
          var startY = 0;

          function clearPressTimer() {
            if (timerId) {
              clearTimeout(timerId);
              timerId = 0;
            }
          }

          document.addEventListener('touchstart', function(ev) {
            clearPressTimer();
            if (!ev.touches || ev.touches.length !== 1) return;
            var touch = ev.touches[0];
            startX = touch.clientX;
            startY = touch.clientY;
            var target = (ev.composedPath && ev.composedPath().length > 0) ? ev.composedPath()[0] : ev.target;
            timerId = setTimeout(function() {
              timerId = 0;
              try {
                var cur = target;
                var imgUrl = '';
                var linkUrl = '';
                var linkText = '';
                var steps = 0;
                while (cur && steps < 28) {
                  steps++;
                  if (cur.nodeType === 1) {
                    if (!imgUrl && cur.tagName === 'IMG') {
                      imgUrl = cur.currentSrc || cur.src || '';
                    }
                    if (!linkUrl && cur.tagName === 'A' && cur.href) {
                      linkUrl = cur.href;
                      linkText = (cur.innerText || cur.textContent || cur.title || '').trim();
                    }
                    if (linkUrl && imgUrl) break;
                  }
                  if (cur.assignedSlot) {
                    cur = cur.assignedSlot;
                  } else if (cur.parentElement) {
                    cur = cur.parentElement;
                  } else if (cur.parentNode && cur.parentNode.host) {
                    cur = cur.parentNode.host;
                  } else {
                    break;
                  }
                }
                if (linkUrl || imgUrl) {
                  window.__asmoPendingContextTarget = JSON.stringify({
                    linkUrl: linkUrl,
                    imageUrl: imgUrl,
                    linkText: linkText.slice(0, 120)
                  });
                }
              } catch (_e) {}
            }, 440);
          }, { capture: true, passive: true });

          document.addEventListener('touchmove', function(ev) {
            if (!timerId || !ev.touches || ev.touches.length === 0) {
              clearPressTimer();
              return;
            }
            var t = ev.touches[0];
            if (Math.abs(t.clientX - startX) > 10 || Math.abs(t.clientY - startY) > 10) {
              clearPressTimer();
            }
          }, { capture: true, passive: true });

          document.addEventListener('touchend', clearPressTimer, { capture: true, passive: true });
          document.addEventListener('touchcancel', clearPressTimer, { capture: true, passive: true });
          window.addEventListener('scroll', clearPressTimer, { passive: true });
        })();
    """.trimIndent()

    val READ_LONG_PRESS_CONTEXT_CALL = """
        (function() {
          var val = window.__asmoPendingContextTarget || '';
          window.__asmoPendingContextTarget = '';
          return val;
        })();
    """.trimIndent()

    fun parseLongPressPayload(rawResult: String?): PendingWebContextMenu? {
        if (rawResult.isNullOrBlank()) return null
        val trimmed = rawResult.trim()
        val unwrapped = if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            (PureJson.parse(trimmed) as? String) ?: return null
        } else {
            trimmed
        }
        if (!unwrapped.startsWith("{")) return null
        val map = PureJson.parse(unwrapped) as? Map<*, *> ?: return null
        val linkUrl = (map["linkUrl"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val imageUrl = (map["imageUrl"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val text = (map["linkText"] as? String)?.trim().orEmpty()
            .ifBlank { (map["text"] as? String)?.trim().orEmpty() }
        if (linkUrl == null && imageUrl == null) return null
        return PendingWebContextMenu(
            linkUrl = linkUrl,
            imageUrl = imageUrl,
            text = text,
        )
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
            var dl = window.__asmoPendingDownload || '';
            window.__asmoPendingDownload = '';
            return JSON.stringify({ p: pDelta, t: tDelta, ext: ext, dl: dl });
          } catch (_e) {
            return '';
          }
        })();
    """.trimIndent()

    val INSTALL_DOWNLOAD_LINK_LISTENER_JS = """
        (function() {
          if (window.__asmoDownloadLinkInstalled) return;
          window.__asmoDownloadLinkInstalled = true;
          var dlExtRe = /\.(pdf|zip|apk|mp3|mp4|png|jpe?g|webp|docx?|xlsx?|pptx?|csv|wav|flac|aac|m4a|ogg|mkv|webm|mov|tar\.gz|tgz|tar|gz|7z|rar|dmg|exe|iso|epub|torrent)$/i;
          document.addEventListener('click', function(ev) {
            try {
              if (!ev || ev.defaultPrevented) return;
              var t = ev.target;
              var link = t && t.closest ? t.closest('a[href]') : null;
              if (!link) return;
              var rawHref = link.href || link.getAttribute('href') || '';
              if (!/^https?:\/\//i.test(rawHref)) return;
              var hasDownloadAttr = link.hasAttribute('download');
              var cleanPath = rawHref.split('#')[0].split('?')[0];
              if (!hasDownloadAttr && !dlExtRe.test(cleanPath)) return;
              ev.preventDefault();
              ev.stopPropagation();
              var suggested = (link.getAttribute('download') || '').trim();
              var ck = '';
              try {
                if (new URL(rawHref).origin === window.location.origin) {
                  ck = document.cookie || '';
                }
              } catch (_e) {}
              window.__asmoPendingDownload = JSON.stringify({
                u: rawHref,
                fn: suggested,
                ref: window.location.href || '',
                ck: ck
              });
            } catch (_e) {}
          }, true);
        })();
    """.trimIndent()

    const val READ_PENDING_DOWNLOAD_CALL =
        "(function(){var d=window.__asmoPendingDownload||'';window.__asmoPendingDownload='';return d;})()"
}

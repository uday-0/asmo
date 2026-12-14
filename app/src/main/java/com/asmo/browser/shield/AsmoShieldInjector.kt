package com.asmo.browser.shield

import com.asmo.browser.config.PureJson

data class ShieldHostPolicy(
    val activeBlocking: Boolean,
    val blockedDomains: Set<String>,
    val exceptionDomains: Set<String>,
    val urlSubstrings: List<String>,
    val exceptionSubstrings: List<String>,
    val cssSelectors: List<String>,
    val scriptlets: List<ScriptletRule>,
)

object AsmoShieldInjector {

    fun buildHostPolicy(
        pageHost: String?,
        compiled: CompiledFilterSet,
        shieldEnabled: Boolean,
        isSitePaused: Boolean,
        blockPopups: Boolean,
        strictAntiTracking: Boolean = false,
    ): ShieldHostPolicy {
        val activeBlocking = shieldEnabled && !isSitePaused
        if (!activeBlocking) {
            return ShieldHostPolicy(
                activeBlocking = false,
                blockedDomains = emptySet(),
                exceptionDomains = emptySet(),
                urlSubstrings = emptyList(),
                exceptionSubstrings = emptyList(),
                cssSelectors = emptyList(),
                scriptlets = emptyList(),
            )
        }

        val normalizedHost = ShieldState.normalizeHost(pageHost)

        val matchedCssSelectors = buildList {
            compiled.genericCosmeticSelectors.forEach { sel ->
                // Avoid expensive :has(...), universal *, or attribute-contains *= selectors that choke large shadow trees
                if (sel !in compiled.cosmeticExceptions &&
                    !sel.contains('*') &&
                    !sel.contains("*=") &&
                    !sel.contains(":has(")
                ) {
                    add(sel)
                }
            }
            val excludedForDomain = mutableSetOf<String>()
            val addedForDomain = mutableListOf<String>()
            compiled.domainCosmeticRules.forEach { rule ->
                if (FilterRuleParser.domainMatches(normalizedHost, rule.includeDomains, rule.excludeDomains)) {
                    if (rule.isException) {
                        excludedForDomain += rule.selector
                    } else {
                        addedForDomain += rule.selector
                    }
                }
            }
            addedForDomain.forEach { sel ->
                if (sel !in excludedForDomain) {
                    add(sel)
                }
            }
        }

        val combinedBlockedDomains = if (strictAntiTracking) {
            compiled.blockedDomains + STRICT_TRACKER_DOMAINS
        } else {
            compiled.blockedDomains
        }

        val urlSubstrings = mutableListOf<String>()
        val exceptionUrlSubstrings = mutableListOf<String>()
        compiled.networkRules.forEach { rule ->
            if (!rule.isDomainAnchor || rule.pattern.contains('/')) {
                val anchorHost = if (rule.isDomainAnchor) {
                    rule.pattern.substringBefore('/').removePrefix("www.")
                } else {
                    null
                }
                val relevantAnchor = anchorHost == null ||
                    normalizedHost == null ||
                    normalizedHost == anchorHost ||
                    normalizedHost.endsWith(".$anchorHost")
                if (relevantAnchor &&
                    FilterRuleParser.domainMatches(normalizedHost, rule.includeDomains, rule.excludeDomains)
                ) {
                    if (rule.isException) {
                        exceptionUrlSubstrings += rule.pattern
                    } else {
                        urlSubstrings += rule.pattern
                    }
                }
            }
        }

        val activeScriptlets = linkedMapOf<String, ScriptletRule>()
        compiled.scriptletRules.forEach { rule ->
            if (FilterRuleParser.domainMatches(normalizedHost, rule.includeDomains, rule.excludeDomains)) {
                val key = "${rule.name}:${rule.args.joinToString(",")}"
                if (rule.isException) {
                    activeScriptlets.remove(key)
                } else if (rule.name != "no-window-open" || blockPopups) {
                    activeScriptlets[key] = rule
                }
            }
        }

        return ShieldHostPolicy(
            activeBlocking = true,
            blockedDomains = combinedBlockedDomains,
            exceptionDomains = compiled.exceptionDomains,
            urlSubstrings = urlSubstrings,
            exceptionSubstrings = exceptionUrlSubstrings,
            cssSelectors = matchedCssSelectors,
            scriptlets = activeScriptlets.values.toList(),
        )
    }

    fun buildShieldInjectionJs(
        pageHost: String?,
        compiled: CompiledFilterSet,
        shieldEnabled: Boolean,
        isSitePaused: Boolean,
        blockPopups: Boolean,
        strictAntiTracking: Boolean = false,
        lightweightMode: Boolean = false,
    ): String {
        val policy = buildHostPolicy(
            pageHost = pageHost,
            compiled = compiled,
            shieldEnabled = shieldEnabled,
            isSitePaused = isSitePaused,
            blockPopups = blockPopups,
            strictAntiTracking = strictAntiTracking,
        )
        if (!policy.activeBlocking) {
            return buildDisabledOrPopupOnlyJs(blockPopups = blockPopups)
        }

        val cssText = if (policy.cssSelectors.isNotEmpty()) {
            policy.cssSelectors.joinToString(",") +
                "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;pointer-events:none!important;}"
        } else {
            ""
        }

        if (lightweightMode) {
            return buildLightweightCssAndPopupJs(cssText = cssText, blockPopups = blockPopups)
        }

        val blockedMapJs = encodeStringSetObject(policy.blockedDomains)
        val exceptionMapJs = encodeStringSetObject(policy.exceptionDomains)
        val urlSubstringsJson = PureJson.encode(policy.urlSubstrings)
        val exceptionSubstringsJson = PureJson.encode(policy.exceptionSubstrings)

        val scriptletsJson = PureJson.encode(
            policy.scriptlets.map { s ->
                linkedMapOf<String, Any?>(
                    "name" to s.name,
                    "args" to s.args,
                )
            },
        )

        val prunePaths = mutableListOf<List<String>>()
        val pruneRootKeys = linkedSetOf<String>()
        policy.scriptlets.forEach { scr ->
            if (scr.name == "json-prune" && scr.args.isNotEmpty()) {
                scr.args[0].split(WHITESPACE_REGEX).forEach { token ->
                    val clean = token.trim()
                    if (clean.isNotEmpty()) {
                        val parts = clean.split('.').filter { it.isNotEmpty() }
                        if (parts.isNotEmpty()) {
                            prunePaths += parts
                            pruneRootKeys += parts[0]
                        }
                    }
                }
            }
        }
        val jsonPruneBlockJs = if (prunePaths.isNotEmpty() && pruneRootKeys.isNotEmpty()) {
            val prunePathsJson = PureJson.encode(prunePaths)
            val pruneRootKeysJson = PureJson.encode(pruneRootKeys.toList())
            """
            |if (!window.__asmoJsonPruneInstalled) {
            |  window.__asmoJsonPruneInstalled = true;
            |  var prunePaths = $prunePathsJson;
            |  var pruneRoots = $pruneRootKeysJson;
            |  function fastPruneObject(obj) {
            |    if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return;
            |    var hasCandidate = false;
            |    for (var rk = 0; rk < pruneRoots.length; rk++) {
            |      if (obj[pruneRoots[rk]] !== undefined) {
            |        hasCandidate = true;
            |        break;
            |      }
            |    }
            |    if (!hasCandidate) return;
            |    for (var p = 0; p < prunePaths.length; p++) {
            |      var path = prunePaths[p];
            |      var cur = obj;
            |      for (var k = 0; k < path.length - 1; k++) {
            |        cur = cur[path[k]];
            |        if (!cur || typeof cur !== 'object') { cur = null; break; }
            |      }
            |      if (cur) delete cur[path[path.length - 1]];
            |    }
            |  }
            |  var origJsonParse = JSON.parse;
            |  JSON.parse = function() {
            |    var parsed = origJsonParse.apply(this, arguments);
            |    try {
            |      fastPruneObject(parsed);
            |    } catch (_e) {}
            |    return parsed;
            |  };
            |  if (window.Response && Response.prototype && typeof Response.prototype.json === 'function') {
            |    var origRespJson = Response.prototype.json;
            |    Response.prototype.json = function() {
            |      return origRespJson.apply(this, arguments).then(function(parsed) {
            |        try {
            |          fastPruneObject(parsed);
            |        } catch (_e) {}
            |        return parsed;
            |      });
            |    };
            |  }
            |}
            """.trimMargin().prependIndent("                  ")
        } else {
            ""
        }

        val quotedCss = PureJson.encode(cssText)
        val allowPopupsJs = (!blockPopups).toString()

        return """
            (function() {
              try {
                var cssText = $quotedCss;
                var styleId = 'asmo-shield-css';
                var existingStyle = document.getElementById(styleId);
                if (cssText) {
                  if (!existingStyle) {
                    existingStyle = document.createElement('style');
                    existingStyle.id = styleId;
                    (document.head || document.documentElement).appendChild(existingStyle);
                  }
                  if (existingStyle.textContent !== cssText) {
                    existingStyle.textContent = cssText;
                  }
                } else if (existingStyle) {
                  existingStyle.remove();
                }

                if (typeof window.__asmoShieldBlockedCount !== 'number') {
                  window.__asmoShieldBlockedCount = 0;
                }
                if (typeof window.__asmoShieldLastReportedCount !== 'number') {
                  window.__asmoShieldLastReportedCount = 0;
                }

                window.__asmoShieldConfig = {
                  blockedSet: $blockedMapJs,
                  exceptionSet: $exceptionMapJs,
                  urlSubstrings: $urlSubstringsJson,
                  exceptionSubstrings: $exceptionSubstringsJson,
                  allowPopups: $allowPopupsJs
                };

                function extractHostFast(url) {
                  var len = url.length;
                  if (len < 4) return '';
                  var start = 0;
                  var schemeIdx = url.indexOf('://');
                  if (schemeIdx >= 0 && schemeIdx <= 12) {
                    start = schemeIdx + 3;
                  } else if (url.charCodeAt(0) === 47 && url.charCodeAt(1) === 47) {
                    start = 2;
                  } else {
                    return '';
                  }
                  if (start >= len) return '';
                  var slashIdx = url.indexOf('/', start);
                  var qIdx = url.indexOf('?', start);
                  var hIdx = url.indexOf('#', start);
                  var end = len;
                  if (slashIdx !== -1 && slashIdx < end) end = slashIdx;
                  if (qIdx !== -1 && qIdx < end) end = qIdx;
                  if (hIdx !== -1 && hIdx < end) end = hIdx;
                  var atIdx = url.lastIndexOf('@', end - 1);
                  if (atIdx >= start) start = atIdx + 1;
                  var colonIdx = url.indexOf(':', start);
                  if (colonIdx !== -1 && colonIdx < end) end = colonIdx;
                  if (end <= start) return '';
                  return url.slice(start, end).toLowerCase();
                }

                function hostInSet(host, set) {
                  if (!host || !set) return false;
                  if (set[host] === 1) return true;
                  var dot = host.indexOf('.');
                  var steps = 0;
                  while (dot !== -1 && steps < 4) {
                    host = host.slice(dot + 1);
                    if (!host) break;
                    if (set[host] === 1) return true;
                    dot = host.indexOf('.');
                    steps++;
                  }
                  return false;
                }

                function matchUrl(rawUrl) {
                  if (!rawUrl || typeof rawUrl !== 'string') return false;
                  var cfg = window.__asmoShieldConfig;
                  if (!cfg) return false;
                  var excSubs = cfg.exceptionSubstrings;
                  var lower = null;
                  if (excSubs && excSubs.length > 0) {
                    lower = rawUrl.toLowerCase();
                    for (var e = 0; e < excSubs.length; e++) {
                      if (lower.indexOf(excSubs[e]) !== -1) return false;
                    }
                  }
                  var subs = cfg.urlSubstrings;
                  var hasSubs = subs && subs.length > 0;
                  // Immediate bailout on relative same-origin URLs when no path substrings apply
                  if (rawUrl.charCodeAt(0) === 47 && rawUrl.charCodeAt(1) !== 47) {
                    if (!hasSubs) return false;
                  } else {
                    var host = extractHostFast(rawUrl);
                    var curHost = (window.location && window.location.hostname ? window.location.hostname : '').toLowerCase();
                    if (host && (!curHost || host !== curHost)) {
                      if (hostInSet(host, cfg.exceptionSet)) return false;
                      if (hostInSet(host, cfg.blockedSet)) return true;
                    }
                  }
                  if (hasSubs) {
                    if (lower === null) lower = rawUrl.toLowerCase();
                    for (var u = 0; u < subs.length; u++) {
                      if (lower.indexOf(subs[u]) !== -1) return true;
                    }
                  }
                  return false;
                }

                function recordBlock() {
                  window.__asmoShieldBlockedCount = (window.__asmoShieldBlockedCount || 0) + 1;
                }

                if (!window.__asmoShieldHooksInstalled) {
                  window.__asmoShieldHooksInstalled = true;

                  if (typeof window.fetch === 'function') {
                    var origFetch = window.fetch;
                    window.fetch = function(input, init) {
                      try {
                        var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
                        if (url && matchUrl(url)) {
                          recordBlock();
                          return Promise.resolve(new Response('', { status: 204, statusText: 'Blocked by Asmo Shield' }));
                        }
                      } catch (_e) {}
                      return origFetch.apply(this, arguments);
                    };
                  }

                  if (window.XMLHttpRequest && XMLHttpRequest.prototype) {
                    var origOpen = XMLHttpRequest.prototype.open;
                    var origSend = XMLHttpRequest.prototype.send;
                    XMLHttpRequest.prototype.open = function(method, url) {
                      this.__asmoBlocked = (typeof url === 'string' && url.length > 0) ? matchUrl(url) : false;
                      return origOpen.apply(this, arguments);
                    };
                    XMLHttpRequest.prototype.send = function() {
                      if (this.__asmoBlocked) {
                        recordBlock();
                        try {
                          Object.defineProperty(this, 'readyState', { value: 4, configurable: true });
                          Object.defineProperty(this, 'status', { value: 204, configurable: true });
                          Object.defineProperty(this, 'responseText', { value: '', configurable: true });
                        } catch (_e) {}
                        return;
                      }
                      return origSend.apply(this, arguments);
                    };
                  }

                  if (navigator && typeof navigator.sendBeacon === 'function') {
                    var origBeacon = navigator.sendBeacon.bind(navigator);
                    navigator.sendBeacon = function(url, data) {
                      if (typeof url === 'string' && url && matchUrl(url)) {
                        recordBlock();
                        return true;
                      }
                      return origBeacon(url, data);
                    };
                  }

                  var origOpenWin = window.open;
                  window.open = function(url, target, features) {
                    var cfg = window.__asmoShieldConfig;
                    if (cfg && !cfg.allowPopups) {
                      recordBlock();
                      return null;
                    }
                    if (typeof url === 'string' && url && matchUrl(url)) {
                      recordBlock();
                      return null;
                    }
                    return origOpenWin ? origOpenWin.apply(this, arguments) : null;
                  };
                }

                // uBO-compatible scriptlets (installed cleanly once per document lifecycle)
                var scriptlets = $scriptletsJson;
                if (!window.__asmoShieldScriptletsApplied && scriptlets.length > 0) {
                  window.__asmoShieldScriptletsApplied = true;

                  function parseLiteral(valStr) {
                    if (valStr === 'true') return true;
                    if (valStr === 'false') return false;
                    if (valStr === 'null') return null;
                    if (valStr === 'undefined') return undefined;
                    if (valStr === 'noopFunc') return function() {};
                    if (valStr === 'trueFunc') return function() { return true; };
                    if (valStr === 'falseFunc') return function() { return false; };
                    var num = Number(valStr);
                    if (!isNaN(num) && valStr !== '') return num;
                    return valStr;
                  }

                  for (var si = 0; si < scriptlets.length; si++) {
                    var scr = scriptlets[si];
                    if (scr.name === 'set-constant' && scr.args && scr.args.length >= 2) {
                      try {
                        var propName = scr.args[0];
                        var constVal = parseLiteral(scr.args[1]);
                        Object.defineProperty(window, propName, {
                          value: constVal,
                          writable: false,
                          configurable: true
                        });
                      } catch (_e) {}
                    } else if (scr.name === 'abort-on-property-read' && scr.args && scr.args.length >= 1) {
                      try {
                        var abortProp = scr.args[0];
                        Object.defineProperty(window, abortProp, {
                          get: function() { throw new ReferenceError('Blocked by Asmo Shield'); },
                          configurable: true
                        });
                      } catch (_e) {}
                    }
                  }

                  $jsonPruneBlockJs
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    private fun encodeStringSetObject(domains: Set<String>): String {
        val map = linkedMapOf<String, Int>()
        domains.forEach { d ->
            if (d.isNotBlank()) map[d] = 1
        }
        return PureJson.encode(map)
    }

    private fun buildLightweightCssAndPopupJs(cssText: String, blockPopups: Boolean): String {
        val quotedCss = PureJson.encode(cssText)
        val allowPopups = (!blockPopups).toString()
        return """
            (function() {
              try {
                var cssText = $quotedCss;
                var styleId = 'asmo-shield-css';
                var existingStyle = document.getElementById(styleId);
                if (cssText) {
                  if (!existingStyle) {
                    existingStyle = document.createElement('style');
                    existingStyle.id = styleId;
                    (document.head || document.documentElement).appendChild(existingStyle);
                  }
                  if (existingStyle.textContent !== cssText) {
                    existingStyle.textContent = cssText;
                  }
                } else if (existingStyle) {
                  existingStyle.remove();
                }
                if (window.__asmoShieldConfig) {
                  window.__asmoShieldConfig.blockedSet = Object.create(null);
                  window.__asmoShieldConfig.urlSubstrings = [];
                  window.__asmoShieldConfig.allowPopups = $allowPopups;
                } else if (!window.__asmoShieldPopupHookInstalled) {
                  window.__asmoShieldPopupHookInstalled = true;
                  var origOpen = window.open;
                  window.__asmoShieldConfig = {
                    blockedSet: Object.create(null),
                    exceptionSet: Object.create(null),
                    urlSubstrings: [],
                    exceptionSubstrings: [],
                    allowPopups: $allowPopups
                  };
                  window.open = function() {
                    if (window.__asmoShieldConfig && !window.__asmoShieldConfig.allowPopups) return null;
                    return origOpen ? origOpen.apply(this, arguments) : null;
                  };
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    private fun buildDisabledOrPopupOnlyJs(blockPopups: Boolean): String {
        val allowPopups = (!blockPopups).toString()
        return """
            (function() {
              try {
                var style = document.getElementById('asmo-shield-css');
                if (style) style.remove();
                if (window.__asmoShieldConfig) {
                  window.__asmoShieldConfig.blockedSet = Object.create(null);
                  window.__asmoShieldConfig.urlSubstrings = [];
                  window.__asmoShieldConfig.allowPopups = $allowPopups;
                } else if (!window.__asmoShieldPopupHookInstalled) {
                  window.__asmoShieldPopupHookInstalled = true;
                  var origOpen = window.open;
                  window.__asmoShieldConfig = {
                    blockedSet: {},
                    exceptionSet: {},
                    urlSubstrings: [],
                    exceptionSubstrings: [],
                    allowPopups: $allowPopups
                  };
                  window.open = function() {
                    if (window.__asmoShieldConfig && !window.__asmoShieldConfig.allowPopups) return null;
                    return origOpen ? origOpen.apply(this, arguments) : null;
                  };
                }
              } catch (_e) {}
            })();
        """.trimIndent()
    }

    val READ_BLOCKED_DELTA_JS = """
        (function() {
          var total = typeof window.__asmoShieldBlockedCount === 'number' ? window.__asmoShieldBlockedCount : 0;
          var last = typeof window.__asmoShieldLastReportedCount === 'number' ? window.__asmoShieldLastReportedCount : 0;
          var delta = Math.max(0, total - last);
          window.__asmoShieldLastReportedCount = total;
          return total + ':' + delta;
        })();
    """.trimIndent()

    private val WHITESPACE_REGEX = Regex("\\s+")

    private val STRICT_TRACKER_DOMAINS = setOf(
        "google-analytics.com",
        "googletagmanager.com",
        "connect.facebook.net",
        "analytics.tiktok.com",
        "segment.io",
        "cdn.segment.com",
        "mixpanel.com",
        "api.mixpanel.com",
        "amplitude.com",
        "bat.bing.com",
        "clarity.ms",
    )
}

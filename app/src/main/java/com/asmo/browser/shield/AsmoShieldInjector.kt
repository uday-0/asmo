package com.asmo.browser.shield

import org.json.JSONArray
import org.json.JSONObject

object AsmoShieldInjector {

    fun buildShieldInjectionJs(
        pageHost: String?,
        compiled: CompiledFilterSet,
        shieldEnabled: Boolean,
        isSitePaused: Boolean,
        blockPopups: Boolean,
        strictAntiTracking: Boolean = false,
    ): String {
        val activeBlocking = shieldEnabled && !isSitePaused
        if (!activeBlocking) {
            return buildDisabledOrPopupOnlyJs(blockPopups = blockPopups)
        }

        val normalizedHost = ShieldState.normalizeHost(pageHost)

        val matchedCssSelectors = buildList {
            compiled.genericCosmeticSelectors.forEach { sel ->
                if (sel !in compiled.cosmeticExceptions) {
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

        val blockedDomainsJson = JSONArray()
        val combinedBlockedDomains = if (strictAntiTracking) {
            compiled.blockedDomains + STRICT_TRACKER_DOMAINS
        } else {
            compiled.blockedDomains
        }
        combinedBlockedDomains.forEach { blockedDomainsJson.put(it) }

        val exceptionDomainsJson = JSONArray()
        compiled.exceptionDomains.forEach { exceptionDomainsJson.put(it) }

        val urlSubstringsJson = JSONArray()
        val exceptionUrlSubstringsJson = JSONArray()
        compiled.networkRules.forEach { rule ->
            if (!rule.isDomainAnchor || rule.pattern.contains('/')) {
                if (FilterRuleParser.domainMatches(normalizedHost, rule.includeDomains, rule.excludeDomains)) {
                    if (rule.isException) {
                        exceptionUrlSubstringsJson.put(rule.pattern)
                    } else {
                        urlSubstringsJson.put(rule.pattern)
                    }
                }
            }
        }

        val cssText = if (matchedCssSelectors.isNotEmpty()) {
            matchedCssSelectors.joinToString(",") +
                "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;pointer-events:none!important;}"
        } else {
            ""
        }

        val scriptletsJson = JSONArray()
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
        activeScriptlets.values.forEach { s ->
            scriptletsJson.put(
                JSONObject().apply {
                    put("name", s.name)
                    put("args", JSONArray(s.args))
                },
            )
        }

        val quotedCss = JSONObject.quote(cssText)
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

                var blockedDomains = $blockedDomainsJson;
                var exceptionDomains = $exceptionDomainsJson;
                var urlSubstrings = $urlSubstringsJson;
                var exceptionSubstrings = $exceptionUrlSubstringsJson;
                var scriptlets = $scriptletsJson;

                window.__asmoShieldConfig = {
                  blockedDomains: blockedDomains,
                  exceptionDomains: exceptionDomains,
                  urlSubstrings: urlSubstrings,
                  exceptionSubstrings: exceptionSubstrings,
                  allowPopups: $allowPopupsJs
                };

                function matchUrl(rawUrl) {
                  if (!rawUrl || typeof rawUrl !== 'string') return false;
                  var lower = rawUrl.toLowerCase();
                  var cfg = window.__asmoShieldConfig;
                  if (!cfg) return false;

                  for (var e = 0; e < cfg.exceptionSubstrings.length; e++) {
                    if (lower.indexOf(cfg.exceptionSubstrings[e]) !== -1) return false;
                  }
                  var host = '';
                  try {
                    host = new URL(rawUrl, location.href).hostname.toLowerCase();
                  } catch (_e) {}

                  if (host) {
                    for (var ed = 0; ed < cfg.exceptionDomains.length; ed++) {
                      var ex = cfg.exceptionDomains[ed];
                      if (host === ex || host.endsWith('.' + ex)) return false;
                    }
                    for (var bd = 0; bd < cfg.blockedDomains.length; bd++) {
                      var blk = cfg.blockedDomains[bd];
                      if (host === blk || host.endsWith('.' + blk)) return true;
                    }
                  }
                  for (var u = 0; u < cfg.urlSubstrings.length; u++) {
                    if (lower.indexOf(cfg.urlSubstrings[u]) !== -1) return true;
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
                        if (matchUrl(url)) {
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
                      this.__asmoBlocked = matchUrl(typeof url === 'string' ? url : '');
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
                      if (matchUrl(url)) {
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
                    if (matchUrl(url)) {
                      recordBlock();
                      return null;
                    }
                    return origOpenWin ? origOpenWin.apply(this, arguments) : null;
                  };

                  function inspectNode(node) {
                    if (!node || node.nodeType !== 1) return false;
                    var tag = node.tagName;
                    if (tag === 'SCRIPT' || tag === 'IFRAME') {
                      var src = node.src || (node.getAttribute && node.getAttribute('src')) || '';
                      if (matchUrl(src)) {
                        recordBlock();
                        if (tag === 'SCRIPT') node.type = 'javascript/blocked';
                        node.removeAttribute('src');
                        return true;
                      }
                    }
                    return false;
                  }

                  var origAppend = Element.prototype.appendChild;
                  Element.prototype.appendChild = function(child) {
                    if (inspectNode(child)) return child;
                    return origAppend.apply(this, arguments);
                  };
                  var origInsertBefore = Element.prototype.insertBefore;
                  Element.prototype.insertBefore = function(newNode, refNode) {
                    if (inspectNode(newNode)) return newNode;
                    return origInsertBefore.apply(this, arguments);
                  };

                  if (typeof MutationObserver === 'function' && document.documentElement) {
                    var obs = new MutationObserver(function(mutations) {
                      for (var i = 0; i < mutations.length; i++) {
                        var added = mutations[i].addedNodes;
                        for (var j = 0; j < added.length; j++) {
                          if (inspectNode(added[j]) && added[j].parentNode) {
                            added[j].parentNode.removeChild(added[j]);
                          }
                        }
                      }
                    });
                    obs.observe(document.documentElement, { childList: true, subtree: true });
                  }
                }

                // Execute uBO-compatible scriptlets (json-prune, set-constant, abort-on-property-read)
                if (!window.__asmoShieldScriptletsApplied) {
                  window.__asmoShieldScriptletsApplied = true;
                  var pruneProps = [];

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

                  function deleteDotPath(obj, dotPath) {
                    if (!obj || typeof obj !== 'object') return;
                    var parts = dotPath.split('.');
                    var cur = obj;
                    for (var i = 0; i < parts.length - 1; i++) {
                      cur = cur[parts[i]];
                      if (!cur || typeof cur !== 'object') return;
                    }
                    delete cur[parts[parts.length - 1]];
                  }

                  for (var si = 0; si < scriptlets.length; si++) {
                    var scr = scriptlets[si];
                    if (scr.name === 'json-prune' && scr.args && scr.args.length > 0) {
                      var tokens = scr.args[0].split(/\s+/);
                      for (var ti = 0; ti < tokens.length; ti++) {
                        if (tokens[ti]) pruneProps.push(tokens[ti]);
                      }
                    } else if (scr.name === 'set-constant' && scr.args && scr.args.length >= 2) {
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

                  if (pruneProps.length > 0 && !window.__asmoJsonPruneInstalled) {
                    window.__asmoJsonPruneInstalled = true;
                    var origJsonParse = JSON.parse;
                    JSON.parse = function() {
                      var parsed = origJsonParse.apply(this, arguments);
                      try {
                        for (var p = 0; p < pruneProps.length; p++) {
                          deleteDotPath(parsed, pruneProps[p]);
                        }
                      } catch (_e) {}
                      return parsed;
                    };
                    if (window.Response && Response.prototype && typeof Response.prototype.json === 'function') {
                      var origRespJson = Response.prototype.json;
                      Response.prototype.json = function() {
                        return origRespJson.apply(this, arguments).then(function(parsed) {
                          try {
                            for (var p = 0; p < pruneProps.length; p++) {
                              deleteDotPath(parsed, pruneProps[p]);
                            }
                          } catch (_e) {}
                          return parsed;
                        });
                      };
                    }
                  }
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
                  window.__asmoShieldConfig.blockedDomains = [];
                  window.__asmoShieldConfig.urlSubstrings = [];
                  window.__asmoShieldConfig.allowPopups = $allowPopups;
                } else if (!window.__asmoShieldPopupHookInstalled) {
                  window.__asmoShieldPopupHookInstalled = true;
                  var origOpen = window.open;
                  window.__asmoShieldConfig = { blockedDomains: [], exceptionDomains: [], urlSubstrings: [], exceptionSubstrings: [], allowPopups: $allowPopups };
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

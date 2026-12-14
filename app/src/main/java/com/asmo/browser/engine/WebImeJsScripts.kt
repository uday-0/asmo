package com.asmo.browser.engine

object WebImeJsScripts {
    val INSTALL_BRIDGE_JS = """
        (function() {
          if (window.__asmoImeBridgeInstalled) {
            return;
          }
          window.__asmoImeBridgeInstalled = true;

          var NON_TEXT_TYPES = {
            button: true,
            submit: true,
            reset: true,
            checkbox: true,
            radio: true,
            range: true,
            file: true,
            color: true,
            hidden: true,
            image: true
          };

          function resolveDeepActiveElement(startNode) {
            var el = startNode || document.activeElement;
            while (el && el.shadowRoot && el.shadowRoot.activeElement) {
              el = el.shadowRoot.activeElement;
            }
            return el;
          }

          function findEditableElement(candidate) {
            var el = resolveDeepActiveElement(candidate);
            if (!el || el.nodeType !== 1) return null;

            var tag = el.tagName;
            if (tag === 'INPUT') {
              if (el.disabled || el.readOnly) return null;
              var t = (el.type || 'text').toLowerCase();
              if (NON_TEXT_TYPES[t]) return null;
              return el;
            }
            if (tag === 'TEXTAREA') {
              if (el.disabled || el.readOnly) return null;
              return el;
            }
            if (el.isContentEditable) {
              return el;
            }
            if (typeof el.closest === 'function') {
              var editableAncestor = el.closest('[contenteditable="true"], [contenteditable=""]');
              if (editableAncestor && editableAncestor.isContentEditable) {
                return editableAncestor;
              }
            }
            return null;
          }

          function readBeforeCursor(el, isPassword) {
            if (isPassword || !el) return '';
            try {
              if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') {
                var val = typeof el.value === 'string' ? el.value : '';
                var end = typeof el.selectionStart === 'number' ? el.selectionStart : val.length;
                var start = Math.max(0, end - 64);
                return val.slice(start, end);
              }
              if (el.isContentEditable) {
                var sel = window.getSelection();
                if (sel && sel.rangeCount > 0) {
                  var range = sel.getRangeAt(0);
                  if (range.startContainer && range.startContainer.nodeType === 3) {
                    var txt = range.startContainer.nodeValue || '';
                    var offset = Math.min(range.startOffset, txt.length);
                    return txt.slice(Math.max(0, offset - 64), offset);
                  }
                }
              }
            } catch (_e) {}
            return '';
          }

          function classifyElement(el) {
            if (!el) {
              return {
                editable: false,
                isPassword: false,
                isSearch: false,
                inputCategory: 'none',
                isContentEditable: false,
                isMultiline: false,
                hasForm: false,
                beforeCursor: ''
              };
            }

            var tag = el.tagName;
            var typeAttr = (tag === 'INPUT' ? (el.type || 'text') : '').toLowerCase();
            var nameAttr = (el.getAttribute('name') || '').toLowerCase();
            var enterHint = (el.getAttribute('enterkeyhint') || '').toLowerCase();
            var inputMode = (el.getAttribute('inputmode') || '').toLowerCase();

            var isPassword = (typeAttr === 'password');
            var isSearch = !isPassword && (
              typeAttr === 'search' ||
              nameAttr === 'q' ||
              nameAttr === 'search_query' ||
              enterHint === 'search'
            );

            var category = 'text';
            if (isPassword) {
              category = 'password';
            } else if (typeAttr === 'email' || inputMode === 'email') {
              category = 'email';
            } else if (typeAttr === 'number' || inputMode === 'numeric' || inputMode === 'decimal') {
              category = 'number';
            } else if (typeAttr === 'tel' || inputMode === 'tel') {
              category = 'tel';
            } else if (typeAttr === 'url' || inputMode === 'url') {
              category = 'url';
            } else if (isSearch) {
              category = 'search';
            }

            var isContentEditable = (tag !== 'INPUT' && tag !== 'TEXTAREA' && !!el.isContentEditable);
            var isMultiline = (tag === 'TEXTAREA' || isContentEditable);
            var form = el.form || (typeof el.closest === 'function' ? el.closest('form') : null);

            return {
              editable: true,
              isPassword: isPassword,
              isSearch: isSearch,
              inputCategory: category,
              isContentEditable: isContentEditable,
              isMultiline: isMultiline,
              hasForm: !!form,
              beforeCursor: readBeforeCursor(el, isPassword)
            };
          }

          function updateCachedState(candidate) {
            var editable = findEditableElement(candidate);
            window.__asmoImeState = classifyElement(editable);
            return window.__asmoImeState;
          }

          window.__asmoGetInputState = function() {
            return updateCachedState(null);
          };

          function dispatchDomInputEvent(el, inputType, dataValue) {
            try {
              var init = { bubbles: true, cancelable: false, inputType: inputType };
              if (typeof dataValue === 'string') {
                init.data = dataValue;
              }
              el.dispatchEvent(new InputEvent('input', init));
            } catch (_e) {
              el.dispatchEvent(new Event('input', { bubbles: true }));
            }
          }

          function deleteRangeInSelection(sel, countBefore, countAfter) {
            if (!sel || sel.rangeCount === 0) return;
            var range = sel.getRangeAt(0);
            if (!range.collapsed) {
              range.deleteContents();
              sel.removeAllRanges();
              sel.addRange(range);
            }
            if (countBefore > 0) {
              var cur = sel.getRangeAt(0);
              if (cur.startContainer && cur.startContainer.nodeType === 3 && cur.startOffset >= countBefore) {
                cur.setStart(cur.startContainer, cur.startOffset - countBefore);
                cur.deleteContents();
                cur.collapse(true);
                sel.removeAllRanges();
                sel.addRange(cur);
              } else {
                for (var i = 0; i < countBefore; i++) {
                  sel.modify('extend', 'backward', 'character');
                }
                sel.deleteFromDocument();
              }
            }
            if (countAfter > 0) {
              var afterCur = sel.getRangeAt(0);
              if (afterCur.endContainer && afterCur.endContainer.nodeType === 3 &&
                  afterCur.endOffset + countAfter <= (afterCur.endContainer.nodeValue || '').length) {
                afterCur.setEnd(afterCur.endContainer, afterCur.endOffset + countAfter);
                afterCur.deleteContents();
                afterCur.collapse(true);
                sel.removeAllRanges();
                sel.addRange(afterCur);
              } else {
                for (var j = 0; j < countAfter; j++) {
                  sel.modify('extend', 'forward', 'character');
                }
                sel.deleteFromDocument();
              }
            }
          }

          window.__asmoReplaceComposing = function(prevLen, newText, isComposing) {
            var el = findEditableElement(null);
            if (!el) return 'no_active';

            var replaceLen = Math.max(0, prevLen | 0);
            var text = typeof newText === 'string' ? newText : '';
            var inputType = isComposing ? 'insertCompositionText' : 'insertText';

            if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') {
              var supportsSelection = false;
              try {
                supportsSelection = (typeof el.setRangeText === 'function' && typeof el.selectionStart === 'number');
              } catch (_e) {
                supportsSelection = false;
              }

              if (supportsSelection) {
                var selStart = el.selectionStart;
                var selEnd = typeof el.selectionEnd === 'number' ? el.selectionEnd : selStart;
                var replaceStart = Math.max(0, selStart - replaceLen);
                el.setRangeText(text, replaceStart, selEnd, 'end');
              } else {
                var curVal = typeof el.value === 'string' ? el.value : '';
                var keepLen = Math.max(0, curVal.length - replaceLen);
                el.value = curVal.slice(0, keepLen) + text;
              }
              dispatchDomInputEvent(el, inputType, text);
              return 'ok';
            }

            if (el.isContentEditable) {
              var sel = window.getSelection();
              if (!sel || sel.rangeCount === 0) {
                el.focus();
                sel = window.getSelection();
              }
              if (sel && sel.rangeCount > 0) {
                if (replaceLen > 0) {
                  deleteRangeInSelection(sel, replaceLen, 0);
                }
                var inserted = false;
                try {
                  inserted = document.execCommand('insertText', false, text);
                } catch (_e2) {
                  inserted = false;
                }
                if (!inserted && sel.rangeCount > 0) {
                  var r = sel.getRangeAt(0);
                  r.deleteContents();
                  var tn = document.createTextNode(text);
                  r.insertNode(tn);
                  r.setStartAfter(tn);
                  r.collapse(true);
                  sel.removeAllRanges();
                  sel.addRange(r);
                }
              }
              dispatchDomInputEvent(el, inputType, text);
              return 'ok';
            }

            return 'no_active';
          };

          window.__asmoDeleteSurrounding = function(beforeLen, afterLen) {
            var el = findEditableElement(null);
            if (!el) return 'no_active';

            var before = Math.max(0, beforeLen | 0);
            var after = Math.max(0, afterLen | 0);
            if (before === 0 && after === 0) return 'ok';

            if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') {
              var supportsSelection = false;
              try {
                supportsSelection = (typeof el.setRangeText === 'function' && typeof el.selectionStart === 'number');
              } catch (_e) {
                supportsSelection = false;
              }

              if (supportsSelection) {
                var selStart = el.selectionStart;
                var selEnd = typeof el.selectionEnd === 'number' ? el.selectionEnd : selStart;
                var valLen = typeof el.value === 'string' ? el.value.length : selEnd;
                if (selStart !== selEnd && before === 1 && after === 0) {
                  el.setRangeText('', selStart, selEnd, 'end');
                } else {
                  var delStart = Math.max(0, selStart - before);
                  var delEnd = Math.min(valLen, selEnd + after);
                  el.setRangeText('', delStart, delEnd, 'end');
                }
              } else {
                var curVal = typeof el.value === 'string' ? el.value : '';
                if (before > 0) {
                  el.value = curVal.slice(0, Math.max(0, curVal.length - before));
                }
              }
              dispatchDomInputEvent(el, 'deleteContentBackward', null);
              return 'ok';
            }

            if (el.isContentEditable) {
              var sel = window.getSelection();
              if (sel && sel.rangeCount > 0) {
                deleteRangeInSelection(sel, before, after);
              }
              dispatchDomInputEvent(el, 'deleteContentBackward', null);
              return 'ok';
            }

            return 'no_active';
          };

          function submitElementForm(el) {
            if (!el) return false;
            var form = el.form || (typeof el.closest === 'function' ? el.closest('form') : null);
            if (!form) return false;
            try {
              if (typeof form.requestSubmit === 'function') {
                form.requestSubmit();
                return true;
              }
            } catch (_e) {}
            form.submit();
            return true;
          }

          window.__asmoSubmitActiveForm = function() {
            var el = findEditableElement(null);
            return submitElementForm(el);
          };

          function isSearchInputForEnter(el) {
            if (!el || el.nodeType !== 1) return false;
            var form = el.form || (typeof el.closest === 'function' ? el.closest('form') : null);
            if (!form) return false;
            if (el.matches('textarea[name="q"], input[name="q"], input[type="search"], input[name="search_query"]')) {
              return true;
            }
            if (el.tagName === 'TEXTAREA') {
              var rowsAttr = el.getAttribute('rows');
              var enterHint = (el.getAttribute('enterkeyhint') || '').toLowerCase();
              var role = (el.getAttribute('role') || '').toLowerCase();
              if (rowsAttr === '1' || el.rows === 1 || enterHint === 'search' || role === 'searchbox') {
                return true;
              }
            }
            return false;
          }

          var lastSubmitTs = 0;
          function triggerSubmitOnce(el) {
            var now = Date.now();
            if (now - lastSubmitTs < 150) return;
            lastSubmitTs = now;
            submitElementForm(el);
          }

          document.addEventListener('focusin', function(event) {
            updateCachedState(event.target);
          }, true);

          document.addEventListener('focusout', function(event) {
            setTimeout(function() {
              updateCachedState(event.relatedTarget || null);
            }, 0);
          }, true);

          document.addEventListener('keydown', function(event) {
            if (event.key !== 'Enter' || event.shiftKey || event.isComposing) return;
            var raw = event.target;
            if (!raw || (raw.tagName !== 'INPUT' && raw.tagName !== 'TEXTAREA' && !raw.isContentEditable && !raw.shadowRoot)) return;
            var target = resolveDeepActiveElement(raw);
            if (!isSearchInputForEnter(target)) return;
            event.preventDefault();
            triggerSubmitOnce(target);
          }, true);

          document.addEventListener('beforeinput', function(event) {
            var raw = event.target;
            if (!raw || (raw.tagName !== 'INPUT' && raw.tagName !== 'TEXTAREA' && !raw.isContentEditable && !raw.shadowRoot)) return;
            if (event.inputType !== 'insertLineBreak' &&
                !(event.inputType === 'insertText' && (event.data === '\n' || event.data === '\r'))) {
              return;
            }
            var target = resolveDeepActiveElement(raw);
            if (!isSearchInputForEnter(target)) return;
            event.preventDefault();
            triggerSubmitOnce(target);
          }, true);

          document.addEventListener('input', function(event) {
            var raw = event.target;
            if (!raw || (raw.tagName !== 'INPUT' && raw.tagName !== 'TEXTAREA' && !raw.isContentEditable && !raw.shadowRoot)) return;
            var target = resolveDeepActiveElement(raw);
            if (!isSearchInputForEnter(target)) return;
            if (typeof target.value === 'string' &&
                (target.value.indexOf('\n') !== -1 || target.value.indexOf('\r') !== -1)) {
              target.value = target.value.replace(/[\r\n]+/g, '');
              triggerSubmitOnce(target);
            }
          }, true);

          updateCachedState(null);
        })();
    """.trimIndent()

    const val GET_STATE_CALL =
        "(function(){ return window.__asmoGetInputState ? window.__asmoGetInputState() : null; })()"

    val ENSURE_AND_GET_STATE_CALL =
        "(function(){ return window.__asmoGetInputState ? window.__asmoGetInputState() : null; })()"

    const val SUBMIT_FORM_CALL =
        "(function(){ return window.__asmoSubmitActiveForm ? window.__asmoSubmitActiveForm() : false; })()"

    fun buildReplaceComposingCall(prevLen: Int, text: String, isComposing: Boolean): String {
        val escaped = escapeJsString(text)
        return "(function(){ return window.__asmoReplaceComposing ? window.__asmoReplaceComposing($prevLen, $escaped, $isComposing) : 'no_active'; })()"
    }

    fun buildDeleteSurroundingCall(beforeLen: Int, afterLen: Int): String {
        return "(function(){ return window.__asmoDeleteSurrounding ? window.__asmoDeleteSurrounding($beforeLen, $afterLen) : 'no_active'; })()"
    }

    internal fun escapeJsString(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\u2028' -> append("\\u2028")
                '\u2029' -> append("\\u2029")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u")
                        append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }
}

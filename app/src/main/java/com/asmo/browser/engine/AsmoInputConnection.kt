package com.asmo.browser.engine

import android.view.KeyEvent
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo

internal class AsmoInputConnection(
    private val targetView: AsmoWebView,
) : BaseInputConnection(targetView, false) {

    private var composingLength: Int = 0

    fun resetComposing() {
        composingLength = 0
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
        val newText = text?.toString().orEmpty()
        val prevLen = composingLength
        composingLength = newText.length
        targetView.replaceDomText(prevLen = prevLen, newText = newText, isComposing = true)
        return true
    }

    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        val newText = text?.toString().orEmpty()
        val prevLen = composingLength
        composingLength = 0

        if ((newText == "\n" || newText == "\r\n") && targetView.shouldSubmitOnEnter()) {
            targetView.submitActiveFormAndHideKeyboard()
            return true
        }

        targetView.replaceDomText(prevLen = prevLen, newText = newText, isComposing = false)
        return true
    }

    override fun finishComposingText(): Boolean {
        composingLength = 0
        return true
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        val before = beforeLength.coerceAtLeast(0)
        val after = afterLength.coerceAtLeast(0)
        if (before == 0 && after == 0) return true

        if (composingLength > 0 && before > 0) {
            composingLength = (composingLength - before).coerceAtLeast(0)
        }
        targetView.deleteDomSurroundingText(beforeLength = before, afterLength = after)
        return true
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        return deleteSurroundingText(beforeLength, afterLength)
    }

    override fun getTextBeforeCursor(length: Int, flags: Int): CharSequence {
        return targetView.getCachedTextBeforeCursor(length)
    }

    override fun sendKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (composingLength > 0) {
                    composingLength = (composingLength - 1).coerceAtLeast(0)
                }
                targetView.deleteDomSurroundingText(beforeLength = 1, afterLength = 0)
            }
            return true
        }

        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            if (!targetView.isDomEditableActive()) {
                return super.sendKeyEvent(event)
            }
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (!event.isShiftPressed && targetView.shouldSubmitOnEnter()) {
                    composingLength = 0
                    targetView.submitActiveFormAndHideKeyboard()
                } else {
                    commitText("\n", 1)
                }
            }
            return true
        }

        return super.sendKeyEvent(event)
    }

    override fun performEditorAction(actionCode: Int): Boolean {
        return when (actionCode) {
            EditorInfo.IME_ACTION_SEARCH,
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_DONE,
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_UNSPECIFIED,
            -> {
                composingLength = 0
                targetView.submitActiveFormAndHideKeyboard()
                true
            }
            else -> super.performEditorAction(actionCode)
        }
    }
}

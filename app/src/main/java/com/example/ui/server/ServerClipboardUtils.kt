package com.example.ui.server

import android.content.ClipData
import android.content.Context
import androidx.compose.ui.platform.ClipboardManager as ComposeClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

object ServerClipboardUtils {

    fun sanitizeSingleLine(raw: String): String {
        return raw.replace("\r", "").replace("\n", "").replace("\t", "").trim()
    }

    fun sanitizeFieldChange(newValue: TextFieldValue): TextFieldValue {
        val cleanText = newValue.text.replace("\r", "").replace("\n", "")
        if (cleanText == newValue.text) return newValue
        return newValue.copy(
            text = cleanText,
            selection = TextRange(
                start = newValue.selection.start.coerceIn(0, cleanText.length),
                end = newValue.selection.end.coerceIn(0, cleanText.length),
            ),
            composition = null,
        )
    }

    fun insertAtSelection(current: TextFieldValue, rawPasted: String): TextFieldValue {
        val cleanInsert = sanitizeSingleLine(rawPasted)
        if (cleanInsert.isEmpty()) return current
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        val updatedText = buildString {
            append(current.text.substring(0, start))
            append(cleanInsert)
            append(current.text.substring(end))
        }
        val nextCursor = (start + cleanInsert.length).coerceIn(0, updatedText.length)
        return TextFieldValue(
            text = updatedText,
            selection = TextRange(nextCursor),
        )
    }

    fun readClipboardText(context: Context): String? {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            ?: return null
        val clip = runCatching { manager.primaryClip }.getOrNull() ?: return null
        for (index in 0 until clip.itemCount) {
            val item = clip.getItemAt(index) ?: continue
            val candidate = item.text?.toString()?.takeIf { it.isNotBlank() }
                ?: runCatching { item.coerceToText(context)?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: item.uri?.toString()
            val cleaned = candidate?.let(::sanitizeSingleLine).orEmpty()
            if (cleaned.isNotEmpty()) {
                return cleaned
            }
        }
        return null
    }

    fun writeClipboardText(context: Context, text: String): Boolean {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            ?: return false
        return runCatching {
            manager.setPrimaryClip(ClipData.newPlainText("Oner ERP Server URL", text))
            true
        }.getOrDefault(false)
    }
}

class RobustComposeClipboardManager(
    private val context: Context,
) : ComposeClipboardManager {

    override fun setText(annotatedString: AnnotatedString) {
        ServerClipboardUtils.writeClipboardText(context, annotatedString.text)
    }

    override fun getText(): AnnotatedString? {
        val text = ServerClipboardUtils.readClipboardText(context) ?: return null
        return AnnotatedString(text)
    }

    override fun hasText(): Boolean {
        return !ServerClipboardUtils.readClipboardText(context).isNullOrEmpty()
    }
}

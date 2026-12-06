package com.maskedsyntax.patterns.ui.journal

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Editable
import android.text.Layout
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.LeadingMarginSpan
import android.text.style.ReplacementSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.widget.EditText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.maskedsyntax.patterns.data.codec.RichDocument
import kotlinx.serialization.json.JsonPrimitive

/**
 * State the editor screen reads: the format buttons' states and the stored form of the text.
 * Owned by the screen, so it outlives the view across recomposition.
 */
class RichEditorState {
    internal val model = RichTextModel()
    internal var view: RichEditText? = null
    private var pendingLoad: RichDocument? = null

    var isBold by mutableStateOf(false); private set
    var isItalic by mutableStateOf(false); private set
    var isBullet by mutableStateOf(false); private set
    /** The text in the form saved to `journal.content`. */
    var stored by mutableStateOf(RichDocument.of(emptyList()).stored); private set
    /** Nothing but whitespace: Save says there is nothing to save. */
    var isBlank by mutableStateOf(true); private set

    fun load(document: RichDocument) {
        model.load(document)
        val view = view
        if (view == null) pendingLoad = document else view.showModel(caretAtEnd = true)
        refresh()
    }

    fun toggleBold() = format { s, e -> model.toggleBold(s, e) }
    fun toggleItalic() = format { s, e -> model.toggleItalic(s, e) }
    fun toggleBullet() = format { s, e -> model.toggleBullet(s, e) }

    private inline fun format(change: (Int, Int) -> Unit) {
        val view = view ?: return
        change(view.selectionStart.coerceAtLeast(0), view.selectionEnd.coerceAtLeast(0))
        view.renderSpans()
        refresh()
    }

    internal fun attach(view: RichEditText) {
        this.view = view
        pendingLoad?.let { pendingLoad = null; model.load(it) }
        view.showModel(caretAtEnd = true)
        refresh()
    }

    internal fun detach(view: RichEditText) {
        if (this.view === view) this.view = null
    }

    internal fun refresh() {
        val document = model.document()
        stored = document.stored
        isBlank = document.plainText.isEmpty()
        val view = view
        val start = view?.selectionStart?.coerceAtLeast(0) ?: model.length
        val end = view?.selectionEnd?.coerceAtLeast(0) ?: model.length
        isBold = model.isBold(start, end)
        isItalic = model.isItalic(start, end)
        isBullet = model.isBullet(start, end)
    }
}

/**
 * The journal's text field: an [EditText] whose spans are drawn from [RichEditorState]'s
 * model after every change, so what is shown is always what will be saved. Pasted text
 * arrives plain and takes the typing format, as typed text does.
 */
@SuppressLint("ViewConstructor")
class RichEditText(context: Context, private val state: RichEditorState) : EditText(context) {
    private var applying = false
    private var editStart = 0
    private var editEnd = 0

    private val density = resources.displayMetrics.density
    private val bulletIndent = (26 * density).toInt()
    private val bulletRadius = 2.6f * density

    init {
        gravity = Gravity.TOP or Gravity.START
        background = null
        setLineSpacing(0f, 1.45f)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
                if (applying) return
                editStart = start
                editEnd = start + count
            }

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable) {
                if (applying) return
                val inserted = s.length - (model.length - (editEnd - editStart))
                val replacement = s.subSequence(editStart, editStart + inserted)
                if (!model.replace(editStart, editEnd, replacement)) {
                    // Return on an empty bullet line ended the list instead of adding a line.
                    applying = true
                    s.delete(editStart, editStart + inserted)
                    applying = false
                }
                renderSpans()
                state.refresh()
            }
        })
    }

    private val model get() = state.model

    /** What TalkBack says the field is for (`journalEditorLabel` and its hint). */
    var accessibilityLabel: String? = null

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        val label = accessibilityLabel ?: return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            info.hintText = listOfNotNull(hint?.takeIf { text.isEmpty() }, label).joinToString(". ")
        }
    }

    /** Focus and open the keyboard when first shown (Flutter's `autoFocus`). */
    var autoFocus = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        state.attach(this)
        if (autoFocus) {
            autoFocus = false
            post {
                requestFocus()
                context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                    ?.showSoftInput(this, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    override fun onDetachedFromWindow() {
        state.detach(this)
        super.onDetachedFromWindow()
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        // Called from the base constructor, before this class is set up.
        @Suppress("SENSELESS_COMPARISON")
        if (state == null || applying) return
        model.selectionChanged(selStart, selEnd)
        state.refresh()
    }

    /** Paste without the source's styling: only formats the model knows are shown and saved. */
    override fun onTextContextMenuItem(id: Int): Boolean =
        super.onTextContextMenuItem(if (id == android.R.id.paste) android.R.id.pasteAsPlainText else id)

    internal fun showModel(caretAtEnd: Boolean) {
        applying = true
        setText(model.text)
        applying = false
        renderSpans()
        if (caretAtEnd) setSelection(model.length)
    }

    /** Replaces the editor's own spans with ones drawn from the model. */
    internal fun renderSpans() {
        val text = editableText ?: return
        applying = true
        for (span in text.getSpans(0, text.length, EditorSpan::class.java)) text.removeSpan(span)

        // Bold and italic, in runs.
        var runStart = 0
        var runStyle = Typeface.NORMAL
        for (i in 0..text.length) {
            val style = if (i < text.length && text[i] != '\n') styleOf(i) else Typeface.NORMAL
            if (i == text.length || style != runStyle || text[i] == '\n') {
                if (runStyle != Typeface.NORMAL && i > runStart) {
                    text.setSpan(InlineStyleSpan(runStyle), runStart, i, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                runStart = if (i < text.length && text[i] == '\n') i + 1 else i
                runStyle = style
            }
        }
        // Embeds (Flutter never adds them, but a restored backup may have them).
        for (i in 0 until text.length) {
            if (model.embedAt(i) != null) text.setSpan(EmbedSpan(), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        // Bullet lines, each span covering its line and newline. An empty last line gets an
        // empty span at the end, which still draws its bullet.
        for (line in model.lines()) {
            if (!model.isBulletLine(line)) continue
            val end = (line.last + 2).coerceAtMost(text.length)
            val flags = if (line.first == end) Spanned.SPAN_INCLUSIVE_INCLUSIVE else Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            text.setSpan(BulletSpan(), line.first, end, flags)
        }
        applying = false
    }

    private fun styleOf(index: Int): Int {
        val inline = model.inlineAt(index)
        val bold = inline?.get("bold") == JsonPrimitive(true)
        val italic = inline?.get("italic") == JsonPrimitive(true)
        return when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
    }

    /** Spans this editor owns and redraws; anything else (spelling, composing) is left alone. */
    private interface EditorSpan

    private class InlineStyleSpan(style: Int) : StyleSpan(style), EditorSpan

    private inner class BulletSpan : LeadingMarginSpan, EditorSpan {
        override fun getLeadingMargin(first: Boolean) = bulletIndent

        override fun drawLeadingMargin(
            canvas: Canvas, paint: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, first: Boolean, layout: Layout?,
        ) {
            if (!first) return
            val oldStyle = paint.style
            paint.style = Paint.Style.FILL
            val centerX = x + dir * bulletIndent * 0.45f
            val centerY = baseline - paint.textSize * 0.33f
            canvas.drawCircle(centerX, centerY, bulletRadius, paint)
            paint.style = oldStyle
        }
    }

    /** A small outlined box standing in for an embed the editor can't show. */
    private inner class EmbedSpan : ReplacementSpan(), EditorSpan {
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int =
            (paint.textSize * 0.9f).toInt()

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float,
            top: Int, y: Int, bottom: Int, paint: Paint,
        ) {
            val oldStyle = paint.style
            paint.style = Paint.Style.STROKE
            val size = paint.textSize * 0.6f
            canvas.drawRoundRect(x + size * 0.2f, y - size, x + size * 1.2f, y.toFloat(), 3 * density, 3 * density, paint)
            paint.style = oldStyle
        }
    }
}

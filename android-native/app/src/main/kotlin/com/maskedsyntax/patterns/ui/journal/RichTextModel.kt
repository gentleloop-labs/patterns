package com.maskedsyntax.patterns.ui.journal

import com.maskedsyntax.patterns.data.codec.DeltaOp
import com.maskedsyntax.patterns.data.codec.RichDocument
import com.maskedsyntax.patterns.data.codec.withAttribute
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The journal editor's text with Quill's attributes on every character. Plain Kotlin, so the
 * editing rules are unit-tested; [RichEditText] draws it with spans and feeds it the edits.
 * Port of the model inside `RichEditorController` (apple/.../Journal/RichTextEditor.swift).
 *
 * Every attribute is kept as JSON, so formats the editor has no buttons for (links, headers,
 * colours, embeds) are written back exactly as they were:
 * - a character's inline attributes (bold and italic among them); newlines have none,
 * - a newline's block attributes: those of the line it closes (`{"list":"bullet"}`),
 * - [trailingBlock]: the last line's, whose closing newline is not in the text (Quill hides it too),
 * - an embed's JSON, on its U+FFFC placeholder.
 */
class RichTextModel {
    private data class Cell(val inline: JsonObject? = null, val block: JsonObject? = null, val embed: JsonObject? = null)

    private val chars = StringBuilder()
    private val cells = ArrayList<Cell>()

    var trailingBlock: JsonObject? = null
        private set

    /** Attributes for the next typed text after a Bold/Italic tap with nothing selected. */
    private class Pending(val at: Int, val attributes: JsonObject?)
    private var pending: Pending? = null

    val text: String get() = chars.toString()
    val length: Int get() = chars.length

    fun load(document: RichDocument) {
        chars.setLength(0)
        cells.clear()
        pending = null
        document.lines.forEachIndexed { index, line ->
            for (segment in line.segments) {
                when (val content = segment.content) {
                    is DeltaOp.Insert.Text -> content.text.forEach { chars.append(it); cells.add(Cell(inline = segment.attributes)) }
                    is DeltaOp.Insert.Embed -> { chars.append(OBJECT); cells.add(Cell(inline = segment.attributes, embed = content.value)) }
                }
            }
            if (index < document.lines.lastIndex) {
                chars.append('\n'); cells.add(Cell(block = line.attributes))
            } else {
                trailingBlock = line.attributes
            }
        }
    }

    /** The text as a [RichDocument]: runs of equal attributes, one line per newline. */
    fun document(): RichDocument {
        val lines = mutableListOf<RichDocument.Line>()
        var segments = mutableListOf<RichDocument.Segment>()
        val run = StringBuilder()
        var runAttributes: JsonObject? = null
        fun flush() {
            if (run.isNotEmpty()) segments.add(RichDocument.Segment(run.toString(), runAttributes))
            run.setLength(0)
        }
        for (i in 0 until chars.length) {
            val c = chars[i]
            val cell = cells[i]
            when {
                c == '\n' -> {
                    flush(); lines.add(RichDocument.Line(segments, cell.block)); segments = mutableListOf()
                }
                cell.embed != null -> {
                    flush(); segments.add(RichDocument.Segment(DeltaOp.Insert.Embed(cell.embed), cell.inline))
                }
                else -> {
                    if (run.isNotEmpty() && runAttributes != cell.inline) flush()
                    runAttributes = cell.inline
                    run.append(c)
                }
            }
        }
        flush()
        lines.add(RichDocument.Line(segments, trailingBlock))
        return RichDocument.of(lines)
    }

    fun inlineAt(index: Int): JsonObject? = cells[index].inline
    fun embedAt(index: Int): JsonObject? = cells[index].embed

    // Editing ---------------------------------------------------------------------------

    /**
     * Applies a text change from the field: [start] until [end] became [replacement].
     * Characters the change kept (a keyboard re-sends whole words while composing) keep their
     * attributes; new characters take the typing attributes, and a new newline splits its line
     * with the line's block attributes on both halves, as Quill does.
     *
     * Returns false, changing nothing but the line format, for Return on an empty bullet
     * line: as in Quill that ends the list, and the caller removes the newline again.
     */
    fun replace(start: Int, end: Int, replacement: CharSequence): Boolean {
        require(start in 0..end && end <= chars.length) { "Bad range $start..$end of ${chars.length}" }
        if (start == end && replacement.length == 1 && replacement[0] == '\n') {
            val line = lineAt(start)
            if (line.isEmpty() && isBullet(blockOfLine(line))) {
                setBlockOfLine(line, blockOfLine(line).withAttribute("list", null))
                pending = null
                return false
            }
        }

        val old = chars.substring(start, end)
        val oldCells = cells.subList(start, end).toList()
        var prefix = 0
        while (prefix < old.length && prefix < replacement.length && old[prefix] == replacement[prefix]) prefix++
        var suffix = 0
        while (suffix < old.length - prefix && suffix < replacement.length - prefix &&
            old[old.length - 1 - suffix] == replacement[replacement.length - 1 - suffix]
        ) suffix++

        val freshStart = start + prefix
        val chosen = pending?.takeIf { it.at == freshStart }
        val typing = if (chosen != null) chosen.attributes else inheritedInline(freshStart, start + old.length - suffix)
        pending = null

        val newCells = ArrayList<Cell>(replacement.length)
        val freshNewlines = mutableListOf<Int>()
        for (i in replacement.indices) {
            newCells += when {
                i < prefix -> oldCells[i]
                i >= replacement.length - suffix -> oldCells[old.length - (replacement.length - i)]
                replacement[i] == '\n' -> { freshNewlines += start + i; Cell() }
                else -> Cell(inline = typing)
            }
        }
        chars.replace(start, end, replacement.toString())
        cells.subList(start, end).clear()
        cells.addAll(start, newCells)

        // A new line break copies the format of the line it split: the block of the next
        // newline, or the last line's. Right to left, so runs of new newlines all inherit.
        for (index in freshNewlines.asReversed()) {
            val next = chars.indexOf('\n', index + 1)
            cells[index] = cells[index].copy(block = if (next < 0) trailingBlock else cells[next].block)
        }
        return true
    }

    /** Forgets a pending Bold/Italic choice once the caret moves elsewhere. */
    fun selectionChanged(start: Int, end: Int) {
        if (pending?.at != start || start != end) pending = null
    }

    /** The inline attributes new text at [start] gets (replacing up to [end]). */
    fun typingAttributes(start: Int, end: Int = start): JsonObject? {
        val chosen = pending?.takeIf { it.at == start && start == end }
        return if (chosen != null) chosen.attributes else inheritedInline(start, end)
    }

    /**
     * Quill's rule: text joins the format of the character before it on the same line, or
     * at a line's start the character after it. Replacing a selection takes its first character's.
     */
    private fun inheritedInline(start: Int, end: Int): JsonObject? = when {
        end > start && chars[start] != '\n' -> cells[start].inline
        start > 0 && chars[start - 1] != '\n' -> cells[start - 1].inline
        start < chars.length && chars[start] != '\n' -> cells[start].inline
        else -> null
    }

    // Formatting (JournalFormatToolbar) ----------------------------------------------------

    fun isBold(start: Int, end: Int) = hasInline("bold", start, end)
    fun isItalic(start: Int, end: Int) = hasInline("italic", start, end)

    fun toggleBold(start: Int, end: Int) = toggleInline("bold", start, end)
    fun toggleItalic(start: Int, end: Int) = toggleInline("italic", start, end)

    /** With a selection, every selected character has the style; otherwise the typing attributes do. */
    private fun hasInline(key: String, start: Int, end: Int): Boolean {
        if (start == end) return typingAttributes(start)?.get(key) == TRUE
        var sawText = false
        for (i in start until end) {
            if (chars[i] == '\n') continue
            sawText = true
            if (cells[i].inline?.get(key) != TRUE) return false
        }
        return sawText
    }

    private fun toggleInline(key: String, start: Int, end: Int) {
        val value = if (hasInline(key, start, end)) null else TRUE
        if (start == end) {
            pending = Pending(start, typingAttributes(start).withAttribute(key, value))
            return
        }
        // Newlines carry only block attributes in Quill.
        for (i in start until end) {
            if (chars[i] != '\n') cells[i] = cells[i].copy(inline = cells[i].inline.withAttribute(key, value))
        }
    }

    /** Every line the selection touches is a bullet. */
    fun isBullet(start: Int, end: Int): Boolean = linesIn(start, end).all { isBullet(blockOfLine(it)) }

    /** Bullets on or off for every line the selection touches; other line formats stay. */
    fun toggleBullet(start: Int, end: Int) {
        val lines = linesIn(start, end)
        val value = if (lines.all { isBullet(blockOfLine(it)) }) null else JsonPrimitive("bullet")
        for (line in lines) setBlockOfLine(line, blockOfLine(line).withAttribute("list", value))
    }

    /** Each line as the range of its text, without its newline. */
    fun lines(): List<IntRange> {
        val result = mutableListOf<IntRange>()
        var lineStart = 0
        for (i in 0..chars.length) {
            if (i == chars.length || chars[i] == '\n') {
                result += lineStart until i
                lineStart = i + 1
            }
        }
        return result
    }

    fun isBulletLine(line: IntRange) = isBullet(blockOfLine(line))

    private fun lineAt(index: Int): IntRange {
        val lineStart = chars.lastIndexOf("\n", index - 1).let { if (index == 0 || it < 0) 0 else it + 1 }
        val lineEnd = chars.indexOf('\n', index).let { if (it < 0) chars.length else it }
        return lineStart until lineEnd
    }

    private fun linesIn(start: Int, end: Int): List<IntRange> = lines().filter { line ->
        // The caret's line, or every line overlapping the selection.
        if (start == end) start in line.first..line.last + 1 else line.first < end && line.last + 1 >= start
    }

    private fun blockOfLine(line: IntRange): JsonObject? {
        val newline = line.last + 1
        return if (newline < chars.length) cells[newline].block else trailingBlock
    }

    private fun setBlockOfLine(line: IntRange, block: JsonObject?) {
        val newline = line.last + 1
        if (newline < chars.length) cells[newline] = cells[newline].copy(block = block) else trailingBlock = block
    }

    private fun isBullet(block: JsonObject?) = block?.get("list") == JsonPrimitive("bullet")

    companion object {
        const val OBJECT = '￼'
        private val TRUE = JsonPrimitive(true)
    }
}

package com.maskedsyntax.patterns.data.codec

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One Quill Delta insert op, as stored in `journal.content` by the Flutter app
 * (`lib/widgets/rich_journal.dart`). Attributes stay as JSON, so styles the native editor
 * does not know (headers, colours, links) survive an edit. Port of `QuillDelta.swift`.
 */
data class DeltaOp(val insert: Insert, val attributes: JsonObject? = null) {
    sealed interface Insert {
        data class Text(val text: String) : Insert
        /** A non-text embed (image, divider). Plain text shows it as U+FFFC. */
        data class Embed(val value: JsonObject) : Insert
    }

    constructor(text: String, attributes: JsonObject? = null) : this(Insert.Text(text), attributes)

    fun attribute(name: String): JsonElement? = attributes?.get(name)

    internal fun toJson(): JsonObject = JsonObject(buildMap {
        put("insert", when (insert) {
            is Insert.Text -> JsonPrimitive(insert.text)
            is Insert.Embed -> insert.value
        })
        if (attributes != null) put("attributes", attributes)
    })
}

/** A styled run for read-only rendering (previews, PDF). Mirrors Flutter's `RichRun`. */
data class RichRun(val text: String, val bold: Boolean = false, val italic: Boolean = false)

/** A journal body: Quill Delta ops, or legacy plain text written before rich text existed. */
sealed interface JournalContent {
    data class Delta(val ops: List<DeltaOp>) : JournalContent
    data class Plain(val text: String) : JournalContent

    /** Ops guaranteed to end with a newline, as Quill requires. */
    val normalizedOps: List<DeltaOp>
        get() {
            val ops = when (this) {
                is Delta -> ops.toMutableList()
                is Plain -> if (text.isEmpty()) mutableListOf() else mutableListOf(DeltaOp(text))
            }
            val last = ops.lastOrNull()
            val lastText = (last?.insert as? DeltaOp.Insert.Text)?.text
            if (lastText != null) {
                if (lastText.endsWith("\n")) return ops
                // Quill merges the closing newline into an unstyled last op.
                if (last.attributes == null) {
                    ops[ops.size - 1] = last.copy(insert = DeltaOp.Insert.Text(lastText + "\n"))
                    return ops
                }
            }
            ops.add(DeltaOp("\n"))
            return ops
        }

    /** The string saved to `journal.content`. Plain text is upgraded to a Delta, as Flutter does. */
    val stored: String get() = DartJson.encode(JsonArray(normalizedOps.map { it.toJson() }))

    /** Trimmed plain text, for search, previews and empty checks. Mirrors `plainTextFromStored`. */
    val plainText: String
        get() = when (this) {
            is Plain -> DartJson.trim(text)
            is Delta -> DartJson.trim(ops.joinToString("") {
                when (val i = it.insert) {
                    is DeltaOp.Insert.Text -> i.text
                    is DeltaOp.Insert.Embed -> "￼"
                }
            })
        }

    /** Styled runs with bullet lines prefixed. Mirrors `richRunsFromStored`. */
    val richRuns: List<RichRun>
        get() {
            val ops = when (this) {
                is Plain -> return DartJson.trim(text).let { if (it.isEmpty()) emptyList() else listOf(RichRun(it)) }
                // Flutter builds runs from Document.toDelta(), which merges neighbouring ops; that
                // decides whether a newline is a lone "\n" (a bullet line) or part of a longer insert.
                is Delta -> compacted(ops)
            }
            val lines = mutableListOf<Pair<List<RichRun>, Boolean>>()
            var current = mutableListOf<RichRun>()
            fun endLine(bullet: Boolean) { lines.add(current to bullet); current = mutableListOf() }

            for (op in ops) {
                val insert = (op.insert as? DeltaOp.Insert.Text)?.text ?: continue
                if (insert == "\n") {
                    endLine(op.attribute("list") == JsonPrimitive("bullet")); continue
                }
                val bold = op.attribute("bold") == JsonPrimitive(true)
                val italic = op.attribute("italic") == JsonPrimitive(true)
                val parts = insert.split("\n")
                parts.forEachIndexed { i, part ->
                    if (part.isNotEmpty()) current.add(RichRun(part, bold, italic))
                    if (i < parts.size - 1) endLine(false)
                }
            }
            if (current.isNotEmpty()) endLine(false)
            // Drop empty trailing lines left by the document's final newline.
            while (lines.isNotEmpty() && lines.last().first.isEmpty() && !lines.last().second) lines.removeAt(lines.size - 1)

            return buildList {
                lines.forEachIndexed { index, (runs, bullet) ->
                    if (bullet) add(RichRun("•  "))
                    addAll(runs)
                    if (index < lines.size - 1) add(RichRun("\n"))
                }
            }
        }

    companion object {
        /**
         * Decodes stored content with Flutter's fallbacks: anything that is not a valid,
         * non-empty list of insert ops is plain text, as `documentFromStored` does.
         */
        fun fromStored(stored: String): JournalContent = decodeDelta(stored)?.let(::Delta) ?: Plain(stored)

        internal fun decodeDelta(content: String): List<DeltaOp>? {
            if (DartJson.trim(content).isEmpty()) return null
            val json = runCatching { DartJson.parse(content) }.getOrNull() as? JsonArray ?: return null
            if (json.isEmpty()) return null
            return json.map { item ->
                val obj = item as? JsonObject ?: return null
                // Only insert ops are valid in a stored document.
                if (!obj.keys.all { it == "insert" || it == "attributes" }) return null
                val insert = when (val v = obj["insert"]) {
                    is JsonPrimitive -> if (v.isString) DeltaOp.Insert.Text(v.content) else return null
                    is JsonObject -> DeltaOp.Insert.Embed(v)
                    else -> return null
                }
                val attributes = when (val a = obj["attributes"]) {
                    null, JsonNull -> null
                    is JsonObject -> a
                    else -> return null
                }
                DeltaOp(insert, attributes)
            }
        }

        /** Merges adjacent text inserts with equal attributes, as Quill's `Delta.push` does. */
        internal fun compacted(ops: List<DeltaOp>): List<DeltaOp> {
            val result = mutableListOf<DeltaOp>()
            for (raw in ops) {
                val op = if (raw.attributes?.isEmpty() == true) raw.copy(attributes = null) else raw
                val text = (op.insert as? DeltaOp.Insert.Text)?.text
                if (text != null && text.isEmpty()) continue
                val last = result.lastOrNull()
                val lastText = (last?.insert as? DeltaOp.Insert.Text)?.text
                if (lastText != null && text != null && last.attributes == op.attributes) {
                    result[result.size - 1] = last.copy(insert = DeltaOp.Insert.Text(lastText + text))
                } else {
                    result.add(op)
                }
            }
            return result
        }
    }
}

/**
 * A journal body as lines of styled segments: the shape an editor works with, converted
 * losslessly to and from Delta ops. The editor knows bold, italic and bullets; any other
 * attribute rides along on its segment or line and is written back unchanged.
 * Port of `RichDocument.swift`.
 */
data class RichDocument private constructor(val lines: List<Line>) {

    data class Segment(val content: DeltaOp.Insert, val attributes: JsonObject? = null) {
        constructor(text: String, attributes: JsonObject? = null) : this(DeltaOp.Insert.Text(text), attributes)
    }

    /** [attributes] belong to the line's closing newline (block styles such as `{"list":"bullet"}`). */
    data class Line(val segments: List<Segment> = emptyList(), val attributes: JsonObject? = null) {
        val isBullet: Boolean get() = attributes?.get("list") == JsonPrimitive("bullet")
    }

    /** The Delta ops in Quill's canonical (compacted) form. */
    val ops: List<DeltaOp>
        get() = JournalContent.compacted(buildList {
            for (line in lines) {
                for (s in line.segments) add(DeltaOp(s.content, s.attributes))
                add(DeltaOp("\n", line.attributes))
            }
        })

    val content: JournalContent get() = JournalContent.Delta(ops)
    val stored: String get() = content.stored
    val plainText: String get() = content.plainText

    companion object {
        /** A Quill document always has at least one line. */
        fun of(lines: List<Line>) = RichDocument(lines.ifEmpty { listOf(Line()) })

        fun from(content: JournalContent): RichDocument {
            val lines = mutableListOf<Line>()
            var current = mutableListOf<Segment>()
            for (op in JournalContent.compacted(content.normalizedOps)) {
                when (val insert = op.insert) {
                    is DeltaOp.Insert.Embed -> current.add(Segment(insert, op.attributes))
                    is DeltaOp.Insert.Text -> {
                        val parts = insert.text.split("\n")
                        parts.forEachIndexed { i, part ->
                            if (part.isNotEmpty()) current.add(Segment(part, op.attributes))
                            if (i < parts.size - 1) {
                                lines.add(Line(current, op.attributes)); current = mutableListOf()
                            }
                        }
                    }
                }
            }
            if (current.isNotEmpty()) lines.add(Line(current))
            return of(lines)
        }

        fun fromStored(stored: String) = from(JournalContent.fromStored(stored))
    }
}

/** [this] with [key] set to [value] (kept in place if present) or removed when null; null if left empty. */
fun JsonObject?.withAttribute(key: String, value: JsonElement?): JsonObject? {
    val map = LinkedHashMap(this ?: emptyMap())
    if (value == null) map.remove(key) else map[key] = value
    return if (map.isEmpty()) null else JsonObject(map)
}

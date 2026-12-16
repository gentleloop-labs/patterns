package com.maskedsyntax.patterns.ui.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.graphics.withTranslation
import com.maskedsyntax.patterns.data.analytics.ReportData
import com.maskedsyntax.patterns.data.analytics.ReportFilter
import com.maskedsyntax.patterns.data.analytics.local
import com.maskedsyntax.patterns.data.codec.DartDateTime
import com.maskedsyntax.patterns.data.codec.JournalContent
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.data.records.OcdType
import com.maskedsyntax.patterns.data.records.YbocsSeverity
import com.maskedsyntax.patterns.data.records.ocdType
import com.maskedsyntax.patterns.data.records.severityBand
import com.maskedsyntax.patterns.data.records.themeList
import com.maskedsyntax.patterns.ui.Dates
import com.maskedsyntax.patterns.ui.Numbers
import com.maskedsyntax.patterns.ui.insights.rangeText
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** `ExportReportOptions`' section switches. */
data class ReportSections(
    val analytics: Boolean = true,
    val journal: Boolean = true,
    val ocd: Boolean = true,
    val ybocs: Boolean = true,
) {
    val hasAny: Boolean get() = analytics || journal || ocd || ybocs
}

/**
 * `PdfReportService` (`lib/services/pdf_report_service.dart`): the same sections, order, sizes
 * and greys, on US Letter with 48-point margins. Drawn with Android's [PdfDocument] and
 * wrapped [StaticLayout]s, which page long entries line by line and fall back to the system
 * fonts for scripts such as Japanese. PDF units are points, so sizes carry over as they are.
 */
class ReportPdf(private val strings: StringTable, private val zone: ZoneId = ZoneId.systemDefault()) {
    private val locale = Locale.forLanguageTag(strings.locale)
    private val dates = Dates(locale)
    private val numbers = Numbers(locale)

    fun write(data: ReportData, sections: ReportSections, rangeLabel: String, filter: ReportFilter, out: OutputStream) {
        val doc = PdfDocument()
        try {
            Pages(doc).apply { layout(data, sections, rangeLabel, filter) }.finish()
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    private fun s(key: String, vararg args: Pair<String, Any>) = strings.string(key, *args)

    private fun Pages.layout(data: ReportData, sections: ReportSections, rangeLabel: String, filter: ReportFilter) {
        val (start, end) = filter.displayBounds()
        text("Patterns", 11f, GREY_600)
        space(6f)
        text(s("pdfPersonalReport"), 22f, bold = true)
        space(8f)
        text(rangeLabel, 11f, GREY_700)
        text("${dates.mediumDate(start)} – ${dates.mediumDate(end)}", 11f, GREY_700)
        text(s("pdfGenerated", "date" to dates.mediumDateTime(LocalDateTime.now())), 11f, GREY_700)
        space(24f)
        divider()
        space(20f)

        if (sections.analytics) {
            sectionTitle(s("exportAnalyticsSummary"))
            space(10f)
            stat(s("pdfJournalCount"), numbers.integer(data.journals.size))
            stat(s("pdfOcdCount"), numbers.integer(data.ocds.size))
            stat(s("pdfAverageDistress"), numbers.oneDecimal(data.averageDistress))
            stat(s("pdfObsessions"), numbers.integer(data.obsessions))
            stat(s("pdfCompulsions"), numbers.integer(data.compulsions))
            space(24f)
        }
        // The standardised measure before the raw entries, as a clinician would read it.
        if (sections.ybocs && data.ybocs.isNotEmpty()) ybocs(data)
        if (sections.journal) journal(data)
        if (sections.ocd) ocd(data)

        space(32f - 8f)
        divider()
        space(12f)
        text(s("pdfDisclaimer"), 9f, GREY_600)
    }

    private fun Pages.ybocs(data: ReportData) {
        val first = data.ybocs.first()
        val latest = data.ybocs.last()
        val latestTotal = (latest.totalScore ?: 0L).toInt()
        val severity = latest.severityBand ?: YbocsSeverity.forScore(latestTotal)
        val change = latestTotal - (first.totalScore ?: 0L).toInt()
        val changeLabel = if (data.ybocs.size < 2) s("pdfSingleSelfCheck") else s(
            "pdfChangeSince",
            "change" to "${if (change > 0) "+" else ""}$change",
            "date" to dayOf(first.datetime?.local(zone)),
        )
        val themes = latest.themeList.filter { it in YBOCS_CATEGORIES }.map { s("ybocsCategoryTitle", "category" to it) }

        sectionTitle(s("exportYbocsSelfChecks"))
        space(4f)
        text(s("pdfYbocsDescription"), 10f, GREY_700)
        space(10f)
        stat(s("pdfMostRecentTotal"), "$latestTotal/40 · ${severityLabel(severity)} (${severity.rangeText})")
        stat(s("pdfTakenOn"), dayOf(latest.datetime?.local(zone)))
        stat(s("pdfObsessionsSubtotal"), "${latest.obsessionScore ?: 0}/20")
        stat(s("pdfCompulsionsSubtotal"), "${latest.compulsionScore ?: 0}/20")
        stat(s("pdfChangeAcrossRange"), changeLabel)
        stat(s("pdfSelfChecksInRange"), "${data.ybocs.size}")
        if (themes.isNotEmpty()) stat(s("pdfThemesFlagged"), themes.joinToString(", "))
        space(12f)
        gridRow(listOf(s("pdfDate"), s("pdfTotal"), s("pdfObsessions"), s("pdfCompulsions"), s("pdfBand")), header = true)
        for (a in data.ybocs) {
            val band = a.severityBand ?: YbocsSeverity.forScore((a.totalScore ?: 0L).toInt())
            gridRow(
                listOf(
                    dayOf(a.datetime?.local(zone)),
                    "${a.totalScore ?: 0}/40",
                    "${a.obsessionScore ?: 0}/20",
                    "${a.compulsionScore ?: 0}/20",
                    severityLabel(band),
                ),
            )
        }
        space(24f)
    }

    private fun Pages.journal(data: ReportData) {
        sectionTitle(s("exportJournalEntries"))
        space(10f)
        if (data.journals.isEmpty()) text(s("pdfNoJournalEntries"), 11f, GREY_600)
        for (entry in data.journals) {
            val day = (DartDateTime.parse(entry.date.orEmpty()) as? DartDateTime.Value.Local)
                ?.let { dates.mediumDate(it.dateTime.toLocalDate()) } ?: entry.date.orEmpty()
            text(day, 12f, bold = true, keepWithNext = 30f)
            space(4f)
            text(richText(JournalContent.fromStored(entry.content.orEmpty())), 11f)
            space(16f)
        }
        space(8f)
    }

    private fun Pages.ocd(data: ReportData) {
        sectionTitle(s("exportOcdEvents"))
        space(10f)
        if (data.ocds.isEmpty()) text(s("pdfNoOcdEvents"), 11f, GREY_600)
        for (entry in data.ocds) {
            val obsession = (entry.ocdType ?: OcdType.Obsession) == OcdType.Obsession
            val time = entry.datetime?.local(zone)?.let(dates::mediumDateTime).orEmpty()
            val kind = s(if (obsession) "pdfObsession" else "pdfCompulsion")
            val distress = s("pdfDistressScore", "score" to (entry.distressLevel ?: 0L).toInt())
            text("$time · $kind · $distress", 11f, bold = true, keepWithNext = 40f)
            space(4f)
            text(s(if (obsession) "pdfThought" else "pdfUrge"), 10f, GREY_700)
            text(entry.content.orEmpty(), 11f)
            if (!entry.response.isNullOrEmpty()) {
                space(4f)
                text(s("pdfResponse", "text" to entry.response!!), 11f)
            }
            if (!entry.actionTaken.isNullOrEmpty()) {
                space(4f)
                text(s("pdfActionTaken", "text" to entry.actionTaken!!), 11f)
            }
            space(16f)
        }
    }

    private fun Pages.sectionTitle(title: String) = text(title, 14f, bold = true, keepWithNext = 60f)

    private fun dayOf(time: LocalDateTime?): String = time?.let { dates.mediumDate(it.toLocalDate()) }.orEmpty()

    private fun severityLabel(severity: YbocsSeverity) = s("severity${severity.name}")

    /** `_markdownText`: bold and italic kept, bullets as text. */
    private fun richText(content: JournalContent): CharSequence {
        val out = SpannableStringBuilder()
        for (run in content.richRuns) {
            val from = out.length
            out.append(run.text)
            val style = when {
                run.bold && run.italic -> Typeface.BOLD_ITALIC
                run.bold -> Typeface.BOLD
                run.italic -> Typeface.ITALIC
                else -> null
            }
            if (style != null) out.setSpan(StyleSpan(style), from, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return out
    }

    /** A cursor over US Letter pages: blocks are placed top to bottom and break onto new pages. */
    private class Pages(private val doc: PdfDocument) {
        private var number = 0
        private var page: PdfDocument.Page? = null
        private var y = BOTTOM // forces a first page
        private val canvas: Canvas get() = page!!.canvas

        private fun newPage() {
            page?.let(doc::finishPage)
            number++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create())
            y = MARGIN
        }

        private fun ensure(height: Float) {
            if (page == null || y + height > BOTTOM) newPage()
        }

        fun finish() {
            if (page == null) newPage()
            doc.finishPage(page!!)
            page = null
        }

        fun space(height: Float) {
            if (page == null) newPage()
            y = minOf(y + height, BOTTOM)
        }

        fun divider() {
            ensure(1f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, Paint().apply { color = GREY_300; strokeWidth = 0.5f })
            y += 1f
        }

        /** Wrapped text; it breaks between lines across pages. [keepWithNext] keeps headings with what follows. */
        fun text(value: CharSequence, size: Float, color: Int = Color.BLACK, bold: Boolean = false, keepWithNext: Float = 0f) {
            val layout = layout(value, size, color, bold, CONTENT_WIDTH)
            ensure(minOf(layout.height.toFloat() + keepWithNext, BOTTOM - MARGIN))
            var line = 0
            while (line < layout.lineCount) {
                val lineTop = layout.getLineTop(line)
                var last = line
                while (last + 1 < layout.lineCount && y + layout.getLineBottom(last + 1) - lineTop <= BOTTOM) last++
                val height = (layout.getLineBottom(last) - lineTop).toFloat()
                if (y + height > BOTTOM && y > MARGIN) {
                    newPage()
                    continue
                }
                canvas.withTranslation(MARGIN, y - lineTop) {
                    clipRect(0f, lineTop.toFloat(), CONTENT_WIDTH.toFloat(), layout.getLineBottom(last).toFloat())
                    layout.draw(this)
                }
                y += height
                line = last + 1
                if (line < layout.lineCount) newPage()
            }
        }

        /** `_statRow`: label and bold value side by side, kept together. */
        fun stat(label: String, value: String) {
            val labelWidth = (CONTENT_WIDTH * 0.4f).toInt()
            val left = layout(label, 11f, Color.BLACK, false, labelWidth - 8)
            val right = layout(value, 11f, Color.BLACK, true, CONTENT_WIDTH - labelWidth)
            val height = maxOf(left.height, right.height) + 6f
            ensure(height)
            draw(left, MARGIN, y)
            draw(right, MARGIN + labelWidth, y)
            y += height
        }

        /** One row of the Y-BOCS table: five equal cells with hairline borders. */
        fun gridRow(cells: List<String>, header: Boolean = false) {
            val cellWidth = CONTENT_WIDTH / cells.size.toFloat()
            val layouts = cells.map { layout(it, 10f, Color.BLACK, header, (cellWidth - 12f).toInt()) }
            val height = layouts.maxOf { it.height } + 8f
            ensure(height)
            if (header) canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + height, Paint().apply { color = GREY_100 })
            val border = Paint().apply { color = GREY_300; strokeWidth = 0.5f; style = Paint.Style.STROKE }
            layouts.forEachIndexed { i, cell ->
                val x = MARGIN + i * cellWidth
                canvas.drawRect(x, y, x + cellWidth, y + height, border)
                draw(cell, x + 6f, y + 4f)
            }
            y += height
        }

        private fun draw(layout: StaticLayout, x: Float, top: Float) {
            canvas.withTranslation(x, top) { layout.draw(this) }
        }

        private fun layout(value: CharSequence, size: Float, color: Int, bold: Boolean, width: Int): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                isSubpixelText = true
                this.color = color
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            return StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .setIncludePad(false)
                .build()
        }
    }

    private companion object {
        const val PAGE_WIDTH = 612
        const val PAGE_HEIGHT = 792
        const val MARGIN = 48f
        const val CONTENT_WIDTH = PAGE_WIDTH - 96
        const val BOTTOM = PAGE_HEIGHT - MARGIN
        val GREY_100 = Color.rgb(0xF5, 0xF5, 0xF5)
        val GREY_300 = Color.rgb(0xE0, 0xE0, 0xE0)
        val GREY_600 = Color.rgb(0x75, 0x75, 0x75)
        val GREY_700 = Color.rgb(0x61, 0x61, 0x61)

        /** The ids `localizedYbocsCategoryTitleFor` knows; anything else is left out. */
        val YBOCS_CATEGORIES = setOf(
            "aggressive", "contamination", "sexual", "hoarding_obs", "religious", "symmetry_obs", "somatic",
            "misc_obs", "washing", "checking", "repeating", "counting", "ordering", "misc_comp",
        )
    }
}


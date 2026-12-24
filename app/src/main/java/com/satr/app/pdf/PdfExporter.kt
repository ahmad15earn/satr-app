package com.satr.app.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.text.LineBreaker
import android.os.Build
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.text.style.UnderlineSpan
import android.view.View
import androidx.compose.ui.graphics.toArgb
import androidx.core.text.TextUtilsCompat
import com.satr.app.data.Fonts
import com.satr.app.model.Attrs
import com.satr.app.model.DEFAULT_SIZE
import com.satr.app.model.DocFile
import com.satr.app.model.PAGE_FOOTER
import com.satr.app.model.PAGE_MARGIN
import com.satr.app.model.ParaAlign
import com.satr.app.model.PaperSize
import com.satr.app.model.RichText
import com.satr.app.ui.theme.Grey600
import com.satr.app.ui.theme.Ink
import com.satr.app.ui.theme.Line
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.CancellationException
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Paginates and renders documents with the same text layout, margins and footer the
 * editor draws. One page unit equals one PDF point.
 */
object PdfExporter {
    private const val SPAN_FLAGS = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
    private const val SCRIPT_SCALE = 0.7f
    private const val SUPERSCRIPT_SHIFT = 0.5f
    private const val SUBSCRIPT_SHIFT = -0.5f
    private const val FOOTER_RULE_WIDTH = 20f
    private const val FOOTER_RULE_HEIGHT = 1f
    private const val FOOTER_RULE_GAP = 5f
    private const val FOOTER_BOTTOM = 14f
    private const val FOOTER_TEXT_SIZE = 9f
    private const val FOOTER_LETTER_SPACING = 0.5f
    private const val FOOTER_WEIGHT = 500
    private const val FIT_EPSILON = 0.5f
    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val INVALID_NAME_CHARS = Regex("[\\\\/:*?\"<>|\\r\\n]")
    private val ALIGN_LEFT: Layout.Alignment =
        Layout.Alignment.values().firstOrNull { it.name == "ALIGN_LEFT" } ?: Layout.Alignment.ALIGN_NORMAL
    private val ALIGN_RIGHT: Layout.Alignment =
        Layout.Alignment.values().firstOrNull { it.name == "ALIGN_RIGHT" } ?: Layout.Alignment.ALIGN_NORMAL
    private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Line.toArgb()
        style = Paint.Style.FILL
    }

    fun pdfFileName(title: String): String {
        val safe = title.trim()
            .replace(INVALID_NAME_CHARS, "_")
            .trim()
            .take(60)
            .ifBlank { "Satr" }
        return "$safe.pdf"
    }

    /**
     * Splits pages that no longer fit their paper so no text is clipped. Overflow
     * continues on the next page, the same way the editor moves it.
     */
    fun paginate(doc: DocFile, isCancelled: () -> Boolean = { false }): List<RichText> {
        val textWidth = textWidth(doc.paper)
        val available = availableHeight(doc.paper)
        val pending = ArrayDeque<RichText>()
        doc.pages.ifEmpty { listOf(RichText.plain("")) }.forEach { pending.addLast(it) }
        val result = ArrayList<RichText>()
        while (pending.isNotEmpty()) {
            if (isCancelled()) throw CancellationException("PDF layout cancelled")
            val page = pending.removeFirst()
            val layout = buildTextLayout(page, doc.align, textWidth)
            val cut = overflowCut(layout, page.text, available)
            if (cut <= 0) {
                result.add(page)
            } else {
                result.add(page.sub(0, cut))
                val tail = page.sub(cut)
                val next = if (pending.isNotEmpty()) tail + pending.removeFirst() else tail
                pending.addFirst(next)
            }
        }
        if (result.isEmpty()) result.add(RichText.plain(""))
        return result
    }

    fun write(
        doc: DocFile,
        out: OutputStream,
        onProgress: (Float) -> Unit = {},
        isCancelled: () -> Boolean = { false }
    ) {
        val pages = paginate(doc, isCancelled)
        writePages(
            doc = doc,
            pages = pages,
            indices = pages.indices.toList(),
            out = out,
            onProgress = { done, total -> onProgress(done.toFloat() / total) },
            isCancelled = isCancelled
        )
    }

    /**
     * Writes only [indices] in the given order, keeping each page's original footer
     * number. Used by both the exporter and the print adapter.
     */
    fun writePages(
        doc: DocFile,
        pages: List<RichText>,
        indices: List<Int>,
        out: OutputStream,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false }
    ) {
        val source = pages.ifEmpty { listOf(RichText.plain("")) }
        val order = indices.filter { it in source.indices }.ifEmpty { source.indices.toList() }
        val textWidth = textWidth(doc.paper)
        val pdf = PdfDocument()
        try {
            order.forEachIndexed { position, pageIndex ->
                if (isCancelled()) throw CancellationException("PDF export cancelled")
                val layout = buildTextLayout(source[pageIndex], doc.align, textWidth)
                val info = PdfDocument.PageInfo.Builder(
                    doc.paper.width,
                    doc.paper.height,
                    position + 1
                ).create()
                val pdfPage = pdf.startPage(info)
                try {
                    drawPage(pdfPage.canvas, doc.paper, layout, pageIndex + 1)
                } finally {
                    pdf.finishPage(pdfPage)
                }
                onProgress(position + 1, order.size)
            }
            if (isCancelled()) throw CancellationException("PDF export cancelled")
            pdf.writeTo(out)
            out.flush()
        } finally {
            pdf.close()
        }
    }

    private fun textWidth(paper: PaperSize): Int =
        (paper.width - 2 * PAGE_MARGIN).roundToInt().coerceAtLeast(1)

    private fun availableHeight(paper: PaperSize): Float =
        paper.height - 2 * PAGE_MARGIN - PAGE_FOOTER

    private fun overflowCut(layout: StaticLayout, text: String, available: Float): Int {
        if (text.isEmpty()) return -1
        val last = layout.lineCount - 1
        if (last < 0 || layout.getLineBottom(last) <= available + FIT_EPSILON) return -1
        var fit = -1
        for (line in 0..last) {
            if (layout.getLineBottom(line) <= available) fit = line else break
        }
        if (fit < 0) fit = 0
        if (fit >= last) return -1
        var end = layout.getLineEnd(fit)
        if (end < text.length && text[end] == '\n') end++
        return if (end in 1 until text.length) end else -1
    }

    private fun buildTextLayout(rt: RichText, align: ParaAlign, width: Int): StaticLayout {
        val text = rt.text
        val attrs = rt.attrs
        val spans = SpannableStringBuilder(text)
        var i = 0
        while (i < text.length) {
            val a = attrs[i]
            var j = i + 1
            while (j < text.length && attrs[j] == a) j++
            if (a != Attrs.PLAIN) addSpans(spans, a, i, j)
            i = j
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = DEFAULT_SIZE.toFloat()
            color = Ink.toArgb()
        }
        val alignment = when (align) {
            ParaAlign.LEFT -> ALIGN_LEFT
            ParaAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            ParaAlign.RIGHT -> ALIGN_RIGHT
        }
        val builder = StaticLayout.Builder.obtain(spans, 0, spans.length, paint, width)
            .setAlignment(alignment)
            .setTextDirection(defaultTextDirection())
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setUseLineSpacingFromFallbacks(true)
        }
        return builder.build()
    }

    private fun addSpans(sb: SpannableStringBuilder, a: Attrs, start: Int, end: Int) {
        if (a.bold || a.italic || a.font.isNotEmpty()) {
            val style = when {
                a.bold && a.italic -> Typeface.BOLD_ITALIC
                a.bold -> Typeface.BOLD
                a.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            sb.setSpan(FamilySpan(Typeface.create(Fonts.typeface(a.font), style)), start, end, SPAN_FLAGS)
        }
        if (a.script != 0) {
            val base = if (a.sizeSp > 0) a.sizeSp else DEFAULT_SIZE
            val shift = when (a.script) {
                1 -> SUPERSCRIPT_SHIFT
                2 -> SUBSCRIPT_SHIFT
                else -> 0f
            }
            if (shift != 0f) sb.setSpan(BaselineShiftSpan(shift), start, end, SPAN_FLAGS)
            sb.setSpan(AbsoluteSizeSpan((base * SCRIPT_SCALE).roundToInt()), start, end, SPAN_FLAGS)
        } else if (a.sizeSp > 0) {
            sb.setSpan(AbsoluteSizeSpan(a.sizeSp), start, end, SPAN_FLAGS)
        }
        if (a.underline) sb.setSpan(UnderlineSpan(), start, end, SPAN_FLAGS)
        if (a.strike) sb.setSpan(StrikethroughSpan(), start, end, SPAN_FLAGS)
        if (a.highlight != 0) sb.setSpan(BackgroundColorSpan(a.highlight), start, end, SPAN_FLAGS)
    }

    private fun defaultTextDirection(): TextDirectionHeuristic {
        val layoutDirection = TextUtilsCompat.getLayoutDirectionFromLocale(Locale.getDefault())
        return if (layoutDirection == View.LAYOUT_DIRECTION_RTL) {
            TextDirectionHeuristics.FIRSTSTRONG_RTL
        } else {
            TextDirectionHeuristics.FIRSTSTRONG_LTR
        }
    }

    private fun drawPage(canvas: Canvas, paper: PaperSize, layout: StaticLayout, number: Int) {
        val width = paper.width.toFloat()
        val height = paper.height.toFloat()
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.translate(PAGE_MARGIN, PAGE_MARGIN)
        layout.draw(canvas)
        canvas.restore()
        drawFooter(canvas, width, height, number)
    }

    private fun drawFooter(canvas: Canvas, width: Float, height: Float, number: Int) {
        val footer = buildFooterLayout(width.toInt(), number)
        val textHeight = footer.height.toFloat()
        val ruleTop = height - FOOTER_BOTTOM - textHeight - FOOTER_RULE_GAP - FOOTER_RULE_HEIGHT
        canvas.drawRect(
            (width - FOOTER_RULE_WIDTH) / 2f,
            ruleTop,
            (width + FOOTER_RULE_WIDTH) / 2f,
            ruleTop + FOOTER_RULE_HEIGHT,
            rulePaint
        )
        canvas.save()
        canvas.translate(0f, height - FOOTER_BOTTOM - textHeight)
        footer.draw(canvas)
        canvas.restore()
    }

    private fun buildFooterLayout(width: Int, number: Int): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = FOOTER_TEXT_SIZE
            typeface = footerTypeface()
            color = Grey600.toArgb()
            letterSpacing = FOOTER_LETTER_SPACING / FOOTER_TEXT_SIZE
        }
        val text = banglaNumber(number)
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setIncludePad(false)
            .setBreakStrategy(LineBreaker.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .setMaxLines(1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setUseLineSpacingFromFallbacks(true)
        }
        return builder.build()
    }

    private fun footerTypeface(): Typeface =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.DEFAULT, FOOTER_WEIGHT, false)
        } else {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    private fun banglaNumber(n: Int): String = buildString {
        for (ch in n.toString()) append(if (ch in '0'..'9') BN_DIGITS[ch - '0'] else ch)
    }

    private class FamilySpan(private val face: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(p: TextPaint) {
            p.typeface = face
        }

        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = face
        }
    }

    private class BaselineShiftSpan(private val multiplier: Float) : MetricAffectingSpan() {
        override fun updateMeasureState(p: TextPaint) {
            p.baselineShift += ceil(p.ascent() * multiplier.toDouble()).toInt()
        }

        override fun updateDrawState(p: TextPaint) {
            p.baselineShift += ceil(p.ascent() * multiplier.toDouble()).toInt()
        }
    }
}

package com.satr.app.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StrikethroughSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import com.satr.app.data.Fonts
import com.satr.app.model.*
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Draws each page with the same formatting the editor shows.
 * Page size is in points, the same units the editor uses for its A4 page.
 */
object PdfExporter {
    private const val FLAGS = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE

    fun write(doc: DocFile, out: OutputStream) {
        val pdf = PdfDocument()
        try {
            val w = doc.paper.width
            val h = doc.paper.height
            val margin = PAGE_MARGIN
            val textWidth = (w - 2 * margin).roundToInt()
            val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 10f
                color = Color.GRAY
                textAlign = Paint.Align.CENTER
            }
            doc.pages.ifEmpty { listOf(RichText.plain("")) }.forEachIndexed { index, rt ->
                val info = PdfDocument.PageInfo.Builder(w, h, index + 1).create()
                val page = pdf.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                val layout = buildLayout(rt, doc.align, textWidth)
                canvas.save()
                canvas.translate(margin, margin)
                layout.draw(canvas)
                canvas.restore()
                canvas.drawText(banglaNumber(index + 1), w / 2f, h - 22f, footer)
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
            out.flush()
        }
    }

    private fun buildLayout(rt: RichText, align: ParaAlign, width: Int): StaticLayout {
        val text = rt.text
        val sb = SpannableStringBuilder(text)
        var i = 0
        while (i < text.length) {
            val a = rt.attrs[i]
            var j = i + 1
            while (j < text.length && rt.attrs[j] == a) j++
            applyAttrs(sb, a, i, j)
            i = j
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = DEFAULT_SIZE.toFloat()
            color = Color.BLACK
        }
        val alignment = when (align) {
            ParaAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
            ParaAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            ParaAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        // An empty page is still a valid layout; width must stay positive.
        val safeWidth = width.coerceAtLeast(1)
        return StaticLayout.Builder.obtain(sb, 0, sb.length, paint, safeWidth)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setIncludePad(false)
            .build()
    }

    private fun applyAttrs(sb: SpannableStringBuilder, a: Attrs, s: Int, e: Int) {
        if (a == Attrs.PLAIN) return
        val style = when {
            a.bold && a.italic -> Typeface.BOLD_ITALIC
            a.bold -> Typeface.BOLD
            a.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        sb.setSpan(FontSpan(Typeface.create(Fonts.typeface(a.font), style)), s, e, FLAGS)
        if (a.script != 0) {
            val base = if (a.sizeSp > 0) a.sizeSp else DEFAULT_SIZE
            sb.setSpan(AbsoluteSizeSpan((base * 0.7f).roundToInt()), s, e, FLAGS)
            sb.setSpan(if (a.script == 1) SuperscriptSpan() else SubscriptSpan(), s, e, FLAGS)
        } else if (a.sizeSp > 0) {
            sb.setSpan(AbsoluteSizeSpan(a.sizeSp), s, e, FLAGS)
        }
        if (a.underline) sb.setSpan(UnderlineSpan(), s, e, FLAGS)
        if (a.strike) sb.setSpan(StrikethroughSpan(), s, e, FLAGS)
        if (a.highlight != 0) sb.setSpan(BackgroundColorSpan(a.highlight), s, e, FLAGS)
    }

    private class FontSpan(private val tf: Typeface) : MetricAffectingSpan() {
        override fun updateMeasureState(p: TextPaint) {
            p.typeface = tf
        }

        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = tf
        }
    }

    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    /** Page numbers use the same Bangla digits as the editor's footer. */
    private fun banglaNumber(n: Int): String = buildString {
        for (ch in n.toString()) append(if (ch in '0'..'9') BN_DIGITS[ch - '0'] else ch)
    }
}

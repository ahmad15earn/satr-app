package com.satr.app

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import java.io.File
import java.io.FileOutputStream

private class TypefaceSpan(private val tf: Typeface) : MetricAffectingSpan() {
    override fun updateMeasureState(p: TextPaint) { p.typeface = tf }
    override fun updateDrawState(p: TextPaint) { p.typeface = tf }
}

private fun spannable(pg: Page, typefaces: Map<String, Typeface>): SpannableStringBuilder {
    val sb = SpannableStringBuilder(pg.text)
    for (f in pg.fmts) {
        val s = f.s.coerceIn(0, sb.length)
        val e = f.e.coerceIn(0, sb.length)
        if (e <= s) continue
        val flags = android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        when (f.k) {
            K.BOLD -> sb.setSpan(StyleSpan(Typeface.BOLD), s, e, flags)
            K.ITALIC -> sb.setSpan(StyleSpan(Typeface.ITALIC), s, e, flags)
            K.UNDERLINE -> sb.setSpan(UnderlineSpan(), s, e, flags)
            K.HL -> runCatching { Color.parseColor(f.v) }.getOrNull()?.let { sb.setSpan(BackgroundColorSpan(it), s, e, flags) }
            K.SIZE -> f.v.toFloatOrNull()?.let { sb.setSpan(AbsoluteSizeSpan(it.toInt(), false), s, e, flags) }
            K.SUP -> sb.setSpan(SuperscriptSpan(), s, e, flags)
            K.SUB -> sb.setSpan(SubscriptSpan(), s, e, flags)
            K.FONT -> typefaces[f.v]?.let { sb.setSpan(TypefaceSpan(it), s, e, flags) }
            K.ALIGN -> {
                val a = when (f.v) {
                    "c" -> Layout.Alignment.ALIGN_CENTER
                    "r" -> Layout.Alignment.ALIGN_OPPOSITE
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                sb.setSpan(AlignmentSpan.Standard(a), s, e, flags)
            }
        }
    }
    return sb
}

/** Renders each page exactly as laid out on screen, into a vector PDF (text stays selectable). */
fun exportPdf(ctx: Context, doc: Doc, pages: List<Page>, paper: Paper, fontFiles: Map<String, File>): File {
    val typefaces = fontFiles.mapNotNull { (k, f) -> runCatching { Typeface.createFromFile(f) }.getOrNull()?.let { k to it } }.toMap()
    val textW = paper.w - 2 * PAD
    val textH = paper.h - 2 * PAD - FOOT
    val pdf = PdfDocument()
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 16f; color = Color.BLACK }
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = Color.GRAY; textAlign = Paint.Align.CENTER }

    pages.forEachIndexed { i, pg ->
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(paper.w, paper.h, i + 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        val sp = spannable(pg, typefaces)
        val layout = StaticLayout.Builder.obtain(sp, 0, sp.length, textPaint, textW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        c.save()
        c.translate(PAD.toFloat(), PAD.toFloat())
        c.clipRect(0f, 0f, textW.toFloat(), textH.toFloat())
        layout.draw(c)
        c.restore()
        c.drawText("পৃষ্ঠা ${bn(i + 1)}", paper.w / 2f, paper.h - PAD / 2f, numPaint)
        pdf.finishPage(page)
    }

    val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
    val base = doc.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().take(40).ifBlank { "Satr" }
    val file = File(dir, "$base.pdf")
    FileOutputStream(file).use { pdf.writeTo(it) }
    pdf.close()
    return file
}

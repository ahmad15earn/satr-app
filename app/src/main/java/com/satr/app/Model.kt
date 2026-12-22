package com.satr.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp

enum class K { BOLD, ITALIC, UNDERLINE, HL, SIZE, SUP, SUB, FONT, ALIGN }

/** A formatting run over [s, e) of the document text. Source of truth for styling. */
data class Fmt(val s: Int, val e: Int, val k: K, val v: String = "")

data class Doc(val title: String = "", val size: String = "A4", val text: String = "", val fmts: List<Fmt> = emptyList())
data class Page(val start: Int, val text: String, val fmts: List<Fmt>)
data class Paper(val name: String, val w: Int, val h: Int)

val PAPERS = listOf(Paper("A4", 595, 842), Paper("A5", 420, 595), Paper("Letter", 612, 792))
const val PAD = 48
const val FOOT = 40

fun bn(n: Int): String = n.toString().map { if (it in '0'..'9') "০১২৩৪৫৬৭৮৯"[it - '0'] else it }.joinToString("")

fun alignOf(v: String): TextAlign = when (v) {
    "c" -> TextAlign.Center
    "r" -> TextAlign.End
    "j" -> TextAlign.Justify
    else -> TextAlign.Start
}

fun parseHex(v: String): Color? = runCatching { Color(android.graphics.Color.parseColor(v)) }.getOrNull()

fun buildAnnotated(text: String, fmts: List<Fmt>, fonts: Map<String, FontFamily>): AnnotatedString =
    buildAnnotatedString {
        append(text)
        for (f in fmts) {
            val s = f.s.coerceIn(0, text.length)
            val e = f.e.coerceIn(0, text.length)
            if (e <= s) continue
            when (f.k) {
                K.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), s, e)
                K.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), s, e)
                K.UNDERLINE -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), s, e)
                K.HL -> parseHex(f.v)?.let { addStyle(SpanStyle(background = it), s, e) }
                K.SIZE -> f.v.toFloatOrNull()?.let { addStyle(SpanStyle(fontSize = it.sp), s, e) }
                K.SUP -> addStyle(SpanStyle(baselineShift = BaselineShift.Superscript), s, e)
                K.SUB -> addStyle(SpanStyle(baselineShift = BaselineShift.Subscript), s, e)
                K.FONT -> fonts[f.v]?.let { addStyle(SpanStyle(fontFamily = it), s, e) }
                K.ALIGN -> addStyle(ParagraphStyle(textAlign = alignOf(f.v)), s, e)
            }
        }
    }

/** Removes the given kinds from [s, e), splitting runs that stick out. */
fun clip(fmts: List<Fmt>, s: Int, e: Int, kinds: Set<K>): List<Fmt> {
    val out = mutableListOf<Fmt>()
    for (f in fmts) {
        if (f.k !in kinds || f.e <= s || f.s >= e) { out.add(f); continue }
        if (f.s < s) out.add(f.copy(e = s))
        if (f.e > e) out.add(f.copy(s = e))
    }
    return out
}

fun formatDoc(d: Doc, s: Int, e: Int, k: K, v: String = ""): Doc {
    if (e <= s) return d
    val covered = d.fmts.any { it.k == k && it.s <= s && it.e >= e }
    val fm: List<Fmt> = when (k) {
        K.BOLD, K.ITALIC, K.UNDERLINE -> if (covered) clip(d.fmts, s, e, setOf(k)) else d.fmts + Fmt(s, e, k)
        K.SUP, K.SUB -> {
            val other = if (k == K.SUP) K.SUB else K.SUP
            if (covered) clip(d.fmts, s, e, setOf(k)) else clip(d.fmts, s, e, setOf(other)) + Fmt(s, e, k)
        }
        K.ALIGN -> {
            val ps = d.text.lastIndexOf('\n', s - 1).let { if (it < 0) 0 else it + 1 }
            val pe = d.text.indexOf('\n', e).let { if (it < 0) d.text.length else it }
            clip(d.fmts, ps, pe, setOf(K.ALIGN)) + Fmt(ps, pe, K.ALIGN, v)
        }
        K.SIZE, K.FONT -> clip(d.fmts, s, e, setOf(k)) + Fmt(s, e, k, v)
        K.HL -> {
            val base = clip(d.fmts, s, e, setOf(K.HL))
            if (v.isEmpty()) base else base + Fmt(s, e, K.HL, v)
        }
    }
    return d.copy(fmts = fm)
}

/** Maps formatting through a text edit, so styles follow the characters they were on. */
fun applyEdit(old: String, new: String, fmts: List<Fmt>): List<Fmt> {
    var p = 0
    val m = minOf(old.length, new.length)
    while (p < m && old[p] == new[p]) p++
    var so = old.length
    var sn = new.length
    while (so > p && sn > p && old[so - 1] == new[sn - 1]) { so--; sn-- }
    val d = sn - so
    fun ms(x: Int) = when { x <= p -> x; x >= so -> x + d; else -> p }
    fun me(x: Int) = when { x <= p -> x; x >= so -> x + d; else -> sn }
    return fmts.mapNotNull { f ->
        val s = ms(f.s)
        val e = me(f.e)
        if (e > s) f.copy(s = s, e = e) else null
    }
}

/** Splits text into physical pages by measuring how many lines fit each page. */
fun paginate(
    text: String,
    fmts: List<Fmt>,
    measurer: TextMeasurer,
    style: TextStyle,
    fonts: Map<String, FontFamily>,
    width: Int,
    height: Int
): List<Page> {
    val out = mutableListOf<Page>()
    var start = 0
    do {
        val rest = text.substring(start)
        val restFmts = fmts.mapNotNull { f ->
            val s = (f.s - start).coerceAtLeast(0)
            val e = f.e - start
            if (e > s) f.copy(s = s, e = e) else null
        }
        val layout = measurer.measure(
            text = buildAnnotated(rest, restFmts, fonts),
            style = style,
            constraints = Constraints(maxWidth = width)
        )
        var cut = rest.length
        if (layout.size.height > height && layout.lineCount > 0) {
            if (layout.getLineBottom(0) > height) {
                cut = layout.getLineEnd(0)
            } else {
                var line = 0
                while (line + 1 < layout.lineCount && layout.getLineBottom(line + 1) <= height) line++
                cut = layout.getLineEnd(line)
            }
        }
        if (cut <= 0) cut = minOf(1, rest.length)
        if (start + cut < text.length && text[start + cut] == '\n') cut++
        val end = start + cut
        val pf = fmts.mapNotNull { f ->
            val s = maxOf(f.s, start) - start
            val e = minOf(f.e, end) - start
            if (e > s) f.copy(s = s, e = e) else null
        }
        out.add(Page(start, text.substring(start, end), pf))
        start = end
    } while (start < text.length)
    if (out.isEmpty()) out.add(Page(0, "", emptyList()))
    return out
}

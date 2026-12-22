package com.satr.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.satr.app.data.Fonts
import com.satr.app.model.Attrs
import com.satr.app.model.DEFAULT_SIZE
import com.satr.app.model.RichText

/** Converts our per-character formatting into what the text field shows. */
fun RichText.toAnnotated(): AnnotatedString {
    val src = text
    val list = attrs
    return buildAnnotatedString {
        var i = 0
        while (i < src.length) {
            val a = list[i]
            var j = i + 1
            while (j < src.length && list[j] == a) j++
            val chunk = src.substring(i, j)
            val style = a.toSpanStyle()
            if (style == null) append(chunk) else withStyle(style) { append(chunk) }
            i = j
        }
    }
}

fun Attrs.toSpanStyle(): SpanStyle? {
    if (this == Attrs.PLAIN) return null
    val base = if (sizeSp > 0) sizeSp.toFloat() else DEFAULT_SIZE.toFloat()
    val fontSize: TextUnit = when (script) {
        0 -> if (sizeSp > 0) sizeSp.sp else TextUnit.Unspecified
        else -> (base * 0.7f).sp
    }
    val decoration: TextDecoration? = when {
        underline && strike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
        underline -> TextDecoration.Underline
        strike -> TextDecoration.LineThrough
        else -> null
    }
    return SpanStyle(
        fontWeight = if (bold) FontWeight.Bold else null,
        fontStyle = if (italic) FontStyle.Italic else null,
        textDecoration = decoration,
        fontSize = fontSize,
        background = if (highlight != 0) Color(highlight) else Color.Unspecified,
        baselineShift = when (script) {
            1 -> BaselineShift.Superscript
            2 -> BaselineShift.Subscript
            else -> null
        },
        fontFamily = if (font.isEmpty()) null else Fonts.family(font)
    )
}

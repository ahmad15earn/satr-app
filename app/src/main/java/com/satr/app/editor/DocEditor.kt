package com.satr.app.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.satr.app.model.*
import java.util.UUID

/** One A4-style page: its text plus where the cursor sits. */
class PageState(initial: RichText) {
    var rt by mutableStateOf(initial)
    var sel by mutableStateOf(TextRange.Zero)
    val focus = FocusRequester()
}

data class FocusReq(val page: Int, val cursor: Int, val tick: Int)

/** Holds the document being edited. All formatting and page logic lives here. */
class DocEditor private constructor(
    val id: String,
    title: String,
    paper: PaperSize,
    align: ParaAlign,
    initialPages: List<RichText>
) {
    var title by mutableStateOf(title)
        private set
    var paper by mutableStateOf(paper)
        private set
    var align by mutableStateOf(align)
        private set
    val pages = mutableStateListOf<PageState>()

    /** Formatting used for newly typed text when nothing is selected. */
    var typing by mutableStateOf(Attrs.PLAIN)
    var activePage by mutableIntStateOf(0)
    var focusRequest by mutableStateOf<FocusReq?>(null)
    var revision by mutableIntStateOf(0)
    private var ticker = 0

    init {
        initialPages.ifEmpty { listOf(RichText.plain("")) }.forEach { pages.add(PageState(it)) }
    }

    companion object {
        fun newDoc() = DocEditor(UUID.randomUUID().toString(), "", PaperSize.A4, ParaAlign.LEFT, emptyList())
        fun from(doc: DocFile) = DocEditor(doc.id, doc.title, doc.paper, doc.align, doc.pages)
    }

    fun toDoc(): DocFile = DocFile(
        id = id,
        title = title.ifBlank { "নামহীন লেখা" },
        paper = paper,
        align = align,
        pages = pages.map { it.rt },
        updated = System.currentTimeMillis()
    )

    private fun touch() {
        revision++
    }

    fun wordCount(): Int = pages.sumOf { page ->
        page.rt.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun charCount(): Int = pages.sumOf { it.rt.text.length }

    fun updateTitle(value: String) {
        title = value
        touch()
    }

    fun updatePaper(p: PaperSize) {
        paper = p
        touch()
    }

    fun updateAlign(a: ParaAlign) {
        align = a
        touch()
    }

    fun requestFocus(index: Int, cursor: Int) {
        val p = pages.getOrNull(index) ?: return
        val c = cursor.coerceIn(0, p.rt.text.length)
        p.sel = TextRange(c)
        activePage = index
        ticker++
        focusRequest = FocusReq(index, c, ticker)
    }

    fun addPage() {
        pages.add(PageState(RichText.plain("")))
        touch()
        requestFocus(pages.lastIndex, 0)
    }

    /** Called for every keystroke, paste, or cursor move on a page. */
    fun onEdit(index: Int, value: TextFieldValue) {
        val p = pages.getOrNull(index) ?: return
        val old = p.rt
        if (value.text != old.text) {
            p.rt = applyTextChange(old, value.text, value.selection, typing)
            p.sel = value.selection
            touch()
            // Backspace emptied a page that is not the first one: remove it and go back.
            if (value.text.isEmpty() && index > 0) {
                pages.removeAt(index)
                touch()
                requestFocus(index - 1, pages[index - 1].rt.text.length)
            }
        } else {
            p.sel = value.selection
            if (old.text.isNotEmpty()) typing = attrsNear(old, value.selection)
        }
    }

    /** Moves text that no longer fits on a page to the start of the next page. */
    fun splitOverflow(index: Int, expectedText: String, cut: Int) {
        val p = pages.getOrNull(index) ?: return
        val text = p.rt.text
        if (text != expectedText || cut <= 0 || cut >= text.length) return
        val head = p.rt.sub(0, cut)
        val tail = p.rt.sub(cut)
        if (index + 1 >= pages.size) pages.add(PageState(RichText.plain("")))
        val next = pages[index + 1]
        next.rt = tail + next.rt
        val sel = p.sel
        p.rt = head
        touch()
        if (sel.start >= cut) {
            // Cursor moved to the next page: keep the old page's selection valid.
            p.sel = TextRange(head.text.length)
            requestFocus(index + 1, sel.start - cut)
        } else {
            p.sel = TextRange(sel.start.coerceAtMost(head.text.length), sel.end.coerceAtMost(head.text.length))
        }
    }

    // ---------- formatting ----------

    fun isOn(get: (Attrs) -> Boolean): Boolean {
        val p = pages.getOrNull(activePage) ?: return false
        val sel = p.sel
        if (sel.collapsed) return get(typing)
        if (sel.max > p.rt.text.length || sel.min >= sel.max) return false
        return (sel.min until sel.max).all { get(p.rt.attrs[it]) }
    }

    fun attrsAtCursor(): Attrs {
        val p = pages.getOrNull(activePage) ?: return Attrs.PLAIN
        val sel = p.sel
        if (sel.collapsed) return typing
        return p.rt.attrs.getOrElse(sel.min) { Attrs.PLAIN }
    }

    fun currentSize(): Int {
        val a = attrsAtCursor()
        return if (a.sizeSp > 0) a.sizeSp else DEFAULT_SIZE
    }

    fun currentFont(): String = attrsAtCursor().font

    private fun applyFormat(transform: (Attrs) -> Attrs) {
        val p = pages.getOrNull(activePage) ?: return
        val sel = p.sel
        if (sel.collapsed) {
            typing = transform(typing)
            return
        }
        val end = sel.max.coerceAtMost(p.rt.text.length)
        val list = p.rt.attrs.toMutableList()
        for (k in sel.min until end) list[k] = transform(list[k])
        p.rt = RichText(p.rt.text, list)
        touch()
    }

    private fun toggle(get: (Attrs) -> Boolean, set: (Attrs, Boolean) -> Attrs) {
        val on = !isOn(get)
        applyFormat { set(it, on) }
    }

    fun toggleBold() = toggle({ it.bold }) { a, on -> a.copy(bold = on) }
    fun toggleItalic() = toggle({ it.italic }) { a, on -> a.copy(italic = on) }
    fun toggleUnderline() = toggle({ it.underline }) { a, on -> a.copy(underline = on) }
    fun toggleStrike() = toggle({ it.strike }) { a, on -> a.copy(strike = on) }
    fun setScript(kind: Int) = toggle({ it.script == kind }) { a, on -> a.copy(script = if (on) kind else 0) }
    fun setHighlight(color: Int) = toggle({ it.highlight == color }) { a, on -> a.copy(highlight = if (on) color else 0) }
    fun setFont(id: String) = applyFormat { it.copy(font = id) }

    /** Drops every reference to a custom font that was just removed. */
    fun removeFont(id: String) {
        var changed = false
        pages.forEach { page ->
            if (page.rt.attrs.any { it.font == id }) {
                page.rt = RichText(page.rt.text, page.rt.attrs.map { if (it.font == id) it.copy(font = "") else it })
                changed = true
            }
        }
        if (typing.font == id) {
            typing = typing.copy(font = "")
            changed = true
        }
        if (changed) touch()
    }

    fun setSize(size: Int) = applyFormat { it.copy(sizeSp = size) }
    fun changeSize(delta: Int) = setSize((currentSize() + delta).coerceIn(SIZE_MIN, SIZE_MAX))
    fun clearFormat() = applyFormat { Attrs.PLAIN }
}

/** Builds the new per-character formatting after the text field changed. */
private fun applyTextChange(old: RichText, newText: String, selection: TextRange, typing: Attrs): RichText {
    val oldText = old.text
    val delta = newText.length - oldText.length
    // Pure insertion: the cursor sits at the end of the newly typed run, so the
    // inserted characters are [selection.max - delta, selection.max). This stays
    // correct even when the typed character equals its neighbours.
    if (delta > 0 && old.attrs.size == oldText.length &&
        selection.max >= delta && selection.max <= newText.length
    ) {
        val before = (selection.max - delta).coerceIn(0, oldText.length)
        val after = oldText.length - before
        val sameBefore = newText.regionMatches(0, oldText, 0, before)
        val sameAfter = newText.regionMatches(selection.max, oldText, before, after)
        if (sameBefore && sameAfter) {
            val attrs = ArrayList<Attrs>(newText.length)
            attrs.addAll(old.attrs.subList(0, before))
            repeat(delta) { attrs.add(typing) }
            attrs.addAll(old.attrs.subList(before, oldText.length))
            if (attrs.size == newText.length) return RichText(newText, attrs)
        }
    }
    // Deletion, same-length replacement (IME composing), or anything unexpected.
    return applyTextChangeFallback(old, newText, typing)
}

/** Common prefix/suffix diff used when the edit is not a plain insertion. */
private fun applyTextChangeFallback(old: RichText, newText: String, typing: Attrs): RichText {
    val oldText = old.text
    if (old.attrs.size != oldText.length) return RichText(newText, List(newText.length) { typing })
    val minLen = minOf(oldText.length, newText.length)
    var prefix = 0
    while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
    var suffix = 0
    while (suffix < minLen - prefix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) suffix++
    val inserted = newText.length - prefix - suffix
    val attrs = ArrayList<Attrs>(newText.length)
    attrs.addAll(old.attrs.subList(0, prefix))
    repeat(inserted) { attrs.add(typing) }
    attrs.addAll(old.attrs.subList(oldText.length - suffix, oldText.length))
    if (attrs.size != newText.length) return RichText(newText, List(newText.length) { typing })
    return RichText(newText, attrs)
}

private fun attrsNear(rt: RichText, sel: TextRange): Attrs {
    if (rt.attrs.isEmpty()) return Attrs.PLAIN
    val k = sel.start.coerceIn(0, rt.text.length)
    return if (k > 0) rt.attrs[k - 1] else rt.attrs[0]
}

package com.satr.app.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.defaultMinSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.data.DocStore
import com.satr.app.data.Fonts
import com.satr.app.editor.DocEditor
import com.satr.app.editor.toAnnotated
import com.satr.app.model.*
import com.satr.app.pdf.PdfExporter
import com.satr.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen(editor: DocEditor, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("satr", Context.MODE_PRIVATE) }
    var showFonts by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(!prefs.getBoolean("guide_seen", false)) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val font = Fonts.add(uri)
            if (font != null) {
                editor.setFont(font.id)
                Toast.makeText(context, "ফন্ট যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "এই ফাইলটি ফন্ট হিসেবে পড়া যাচ্ছে না", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pdfSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val doc = editor.toDoc()
            scope.launch(Dispatchers.IO) {
                val ok = try {
                    context.contentResolver.openOutputStream(uri)?.use { PdfExporter.write(doc, it) }
                    true
                } catch (e: Exception) {
                    false
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) "PDF সেভ হয়েছে" else "PDF সেভ করা যায়নি",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Auto-save shortly after each change.
    LaunchedEffect(editor) {
        snapshotFlow { editor.revision }
            .drop(1)
            .debounce(400)
            .collect { DocStore.save(editor.toDoc()) }
    }
    DisposableEffect(editor) {
        onDispose { if (editor.revision > 0) DocStore.save(editor.toDoc()) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Chip("←") { onClose() }
            BasicTextField(
                value = editor.title,
                onValueChange = { editor.setTitle(it) },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(Ink),
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (editor.title.isEmpty()) Text("শিরোনাম", color = Grey600, fontSize = 17.sp)
                        inner()
                    }
                }
            )
            Chip("?") { showGuide = true }
            Chip("PDF", active = true) { pdfSaver.launch(editor.title.ifBlank { "Satr" } + ".pdf") }
        }
        HorizontalDivider(color = Grey100)

        // Page canvas: pages are drawn at real A4 proportions, scaled to fit the screen.
        val fit = (screenWidthDp - 32f) / editor.paper.width
        val scale = fit * zoom
        Box(Modifier.weight(1f).fillMaxWidth().background(Grey100)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                for (i in editor.pages.indices) {
                    PageSheet(editor, i, scale)
                }
            }
        }

        FormatBar(editor, zoom, { zoom = it }, { showFonts = true })
    }

    if (showFonts) {
        FontDialog(
            selected = editor.currentFont(),
            onSelect = { editor.setFont(it) },
            onAdd = { fontPicker.launch(arrayOf("*/*")) },
            onRemove = { Fonts.remove(it) },
            onDismiss = { showFonts = false }
        )
    }
    if (showGuide) {
        GuideDialog {
            showGuide = false
            prefs.edit().putBoolean("guide_seen", true).apply()
        }
    }
}

@Composable
private fun PageSheet(editor: DocEditor, index: Int, pageScale: Float) {
    val page = editor.pages[index]
    val paper = editor.paper
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val annotated = remember(page.rt) { page.rt.toAnnotated() }

    val req = editor.focusRequest
    LaunchedEffect(req) {
        if (req != null && req.page == index) page.focus.requestFocus()
    }

    // Height available for text on one page, in pixels.
    val availPx = (paper.height - 2 * PAGE_MARGIN - PAGE_FOOTER) * density
    val alignStyle = when (editor.align) {
        ParaAlign.LEFT -> TextAlign.Left
        ParaAlign.CENTER -> TextAlign.Center
        ParaAlign.RIGHT -> TextAlign.Right
    }

    Box(
        Modifier
            .size((paper.width * pageScale).dp, (paper.height * pageScale).dp)
            .shadow(4.dp)
            .background(Color.White)
    ) {
        Box(
            Modifier
                .requiredSize(paper.width.dp, paper.height.dp)
                .clipToBounds()
                .graphicsLayer {
                    scaleX = pageScale
                    scaleY = pageScale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            CompositionLocalProvider(LocalDensity provides Density(density, 1f)) {
                BasicTextField(
                    value = TextFieldValue(annotated, page.sel),
                    onValueChange = { editor.onEdit(index, it) },
                    textStyle = TextStyle(color = Color.Black, fontSize = 16.sp, textAlign = alignStyle),
                    cursorBrush = SolidColor(Color.Black),
                    onTextLayout = { layout ->
                        val text = layout.layoutInput.text.text
                        if (layout.size.height.toFloat() > availPx) {
                            val cut = overflowOffset(layout, text, availPx)
                            if (cut > 0) scope.launch { editor.splitOverflow(index, text, cut) }
                        }
                    },
                    modifier = Modifier
                        .padding(start = PAGE_MARGIN.dp, top = PAGE_MARGIN.dp, end = PAGE_MARGIN.dp)
                        .fillMaxWidth()
                        .heightIn(min = (paper.height - 2 * PAGE_MARGIN - PAGE_FOOTER).dp)
                        .focusRequester(page.focus)
                        .onFocusChanged { if (it.isFocused) editor.activePage = index }
                )
            }
            Text(
                text = (index + 1).toString(),
                fontSize = 10.sp,
                color = Grey600,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
            )
        }
    }
}

/** Returns the offset where the text should be cut so the first part fits on this page. */
private fun overflowOffset(layout: TextLayoutResult, text: String, availPx: Float): Int {
    var fit = -1
    for (line in 0 until layout.lineCount) {
        if (layout.getLineBottom(line) <= availPx) fit = line else break
    }
    if (fit < 0 || fit >= layout.lineCount - 1) return -1
    var end = layout.getLineEnd(fit)
    if (end < text.length && text[end] == '\n') end++
    return if (end in 1 until text.length) end else -1
}

@Composable
private fun FormatBar(editor: DocEditor, zoom: Float, onZoom: (Float) -> Unit, onFonts: () -> Unit) {
    var sizeMenu by remember { mutableStateOf(false) }
    var paperMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().background(Paper)) {
        HorizontalDivider(color = Grey100)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Chip("${editor.paper.label} ▾") { paperMenu = true }
                DropdownMenu(expanded = paperMenu, onDismissRequest = { paperMenu = false }) {
                    PaperSize.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.label) },
                            onClick = {
                                editor.setPaper(p)
                                paperMenu = false
                            }
                        )
                    }
                }
            }
            Chip("−") { onZoom((zoom - 0.25f).coerceAtLeast(1f)) }
            Chip("${(zoom * 100).toInt()}%") { onZoom(1f) }
            Chip("+") { onZoom((zoom + 0.25f).coerceAtMost(2.5f)) }
            GroupGap()

            Chip("B", active = editor.isOn { it.bold }, bold = true) { editor.toggleBold() }
            Chip("I", active = editor.isOn { it.italic }, italic = true) { editor.toggleItalic() }
            Chip("U", active = editor.isOn { it.underline }, underline = true) { editor.toggleUnderline() }
            Chip("S", active = editor.isOn { it.strike }, strike = true) { editor.toggleStrike() }
            GroupGap()

            Chip("x²", active = editor.isOn { it.script == 1 }) { editor.setScript(1) }
            Chip("x₂", active = editor.isOn { it.script == 2 }) { editor.setScript(2) }
            GroupGap()

            Box {
                Chip("${editor.currentSize()}") { sizeMenu = true }
                DropdownMenu(expanded = sizeMenu, onDismissRequest = { sizeMenu = false }) {
                    SIZE_CHOICES.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("$s") },
                            onClick = {
                                editor.setSize(s)
                                sizeMenu = false
                            }
                        )
                    }
                }
            }
            Chip("A+") { editor.changeSize(2) }
            Chip("A−") { editor.changeSize(-2) }
            GroupGap()

            HIGHLIGHT_CHOICES.forEach { c ->
                Swatch(c, active = editor.isOn { it.highlight == c }) { editor.setHighlight(c) }
            }
            Chip("মুছুন") { editor.clearFormat() }
            GroupGap()

            ParaAlign.entries.forEach { a ->
                Chip(a.label, active = editor.align == a) { editor.setAlign(a) }
            }
            GroupGap()

            Chip("Aa ফন্ট", onClick = onFonts)
            Chip("+ পেজ") { editor.addPage() }
        }
    }
}

@Composable
private fun Chip(
    label: String,
    active: Boolean = false,
    bold: Boolean = false,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .padding(end = 6.dp)
            .height(40.dp)
            .defaultMinSize(minWidth = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Ink else Grey50)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Paper else Ink,
            fontSize = 15.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = when {
                underline -> TextDecoration.Underline
                strike -> TextDecoration.LineThrough
                else -> null
            }
        )
    }
}

@Composable
private fun Swatch(color: Int, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(end = 6.dp)
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(if (active) 2.dp else 1.dp, if (active) Ink else Grey300, CircleShape)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun GroupGap() {
    Box(
        Modifier
            .padding(end = 8.dp)
            .width(1.dp)
            .height(24.dp)
            .background(Grey300)
    )
}

package com.satr.app.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.satr.app.data.DocStore
import com.satr.app.data.Fonts
import com.satr.app.editor.DocEditor
import com.satr.app.editor.toAnnotated
import com.satr.app.model.*
import com.satr.app.pdf.PdfExporter
import com.satr.app.ui.components.pressScale
import com.satr.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun EditorScreen(editor: DocEditor, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("satr", Context.MODE_PRIVATE) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var showFonts by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(!prefs.getBoolean("guide_seen", false)) }
    var zoom by rememberSaveable(editor.id) { mutableFloatStateOf(1f) }
    var saving by remember { mutableStateOf(false) }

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
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        DocStore.save(doc)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PdfExporter.write(doc, out)
                            true
                        } ?: false
                    } catch (e: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) "PDF সেভ হয়েছে" else "PDF সেভ করা যায়নি",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Debounced auto-save. collectLatest restarts the quiet-period timer on every keystroke.
    LaunchedEffect(editor) {
        snapshotFlow { editor.revision }
            .drop(1)
            .collectLatest {
                saving = true
                delay(450)
                withContext(Dispatchers.IO) { DocStore.save(editor.toDoc()) }
                saving = false
            }
    }

    DisposableEffect(editor, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && editor.revision > 0) {
                DocStore.save(editor.toDoc())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (editor.revision > 0) DocStore.save(editor.toDoc())
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        EditorTopBar(
            editor = editor,
            saving = saving,
            onBack = onClose,
            onGuide = { showGuide = true },
            onPdf = {
                val safe = editor.title.ifBlank { "Satr" }
                    .replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_")
                    .trim()
                    .take(60)
                    .ifBlank { "Satr" }
                pdfSaver.launch("$safe.pdf")
            }
        )
        HorizontalDivider(color = Line)

        EditorCanvas(
            editor = editor,
            zoom = zoom,
            onZoom = { zoom = it },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        FormatBar(
            editor = editor,
            onFonts = { showFonts = true },
            onAddPage = { editor.addPage() }
        )
    }

    if (showFonts) {
        FontSheet(
            selected = editor.currentFont(),
            onSelect = {
                editor.setFont(it)
                showFonts = false
            },
            onAdd = { fontPicker.launch(arrayOf("*/*")) },
            onRemove = { id ->
                Fonts.remove(id)
                editor.removeFont(id)
            },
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
private fun EditorTopBar(
    editor: DocEditor,
    saving: Boolean,
    onBack: () -> Unit,
    onGuide: () -> Unit,
    onPdf: () -> Unit
) {
    val words = editor.wordCount()
    val backInteraction = remember { MutableInteractionSource() }

    Row(
        Modifier.fillMaxWidth().background(Paper).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .pressScale(backInteraction)
                .clip(CircleShape)
                .background(Surface)
                .border(1.dp, Line, CircleShape)
                .clickable(interactionSource = backInteraction, indication = null, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = Ink, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f)) {
            BasicTextField(
                value = editor.title,
                onValueChange = { editor.updateTitle(it) },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (editor.title.isEmpty()) {
                            Text("শিরোনাম", color = Grey600, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                        inner()
                    }
                }
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val dot by animateColorAsState(
                    targetValue = if (saving) Accent else Success,
                    animationSpec = tween(220),
                    label = "save-dot"
                )
                Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(5.dp))
                AnimatedContent(
                    targetState = saving,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "save-state"
                ) { isSaving ->
                    Text(
                        if (isSaving) "সংরক্ষণ হচ্ছে…" else "সংরক্ষিত",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSaving) AccentDeep else Success
                    )
                }
                Text("  ·  ${words.toBnDigits()} শব্দ", fontSize = 11.sp, color = Grey600)
            }
        }
        Spacer(Modifier.width(6.dp))

        val guideInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(36.dp)
                .pressScale(guideInteraction)
                .clip(CircleShape)
                .background(Grey50)
                .clickable(interactionSource = guideInteraction, indication = null, onClick = onGuide),
            contentAlignment = Alignment.Center
        ) {
            Text("?", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Grey600)
        }
        Spacer(Modifier.width(6.dp))

        val pdfInteraction = remember { MutableInteractionSource() }
        Surface(
            onClick = onPdf,
            modifier = Modifier.height(42.dp).pressScale(pdfInteraction, pressedScale = 0.96f),
            shape = RoundedCornerShape(14.dp),
            color = Ink,
            contentColor = Paper,
            shadowElevation = 4.dp,
            interactionSource = pdfInteraction
        ) {
            Row(
                Modifier.fillMaxHeight().padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PDF", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
            }
        }
    }
}

@Composable
private fun EditorCanvas(
    editor: DocEditor,
    zoom: Float,
    onZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.background(Canvas)) {
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        val baseFit = ((viewportWidth - 32.dp).value / editor.paper.width).coerceIn(0.22f, 1.1f)
        val scale = baseFit * zoom
        val pageWidth = (editor.paper.width * scale).dp
        val pageHeight = (editor.paper.height * scale).dp
        val contentWidth = maxOf(viewportWidth, pageWidth + 32.dp)
        val verticalScroll = rememberScrollState()
        val horizontalScroll = rememberScrollState()
        val gap = 26.dp

        LaunchedEffect(editor.focusRequest?.tick) {
            val targetPage = editor.focusRequest?.page ?: return@LaunchedEffect
            delay(90)
            val target = with(density) {
                ((pageHeight + gap).toPx() * targetPage).toInt()
            }.coerceIn(0, verticalScroll.maxValue)
            verticalScroll.animateScrollTo(target, animationSpec = tween(360, easing = FastOutSlowInEasing))
        }

        Box(Modifier.fillMaxSize().horizontalScroll(horizontalScroll)) {
            Column(
                Modifier
                    .width(contentWidth)
                    .fillMaxHeight()
                    .verticalScroll(verticalScroll)
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 78.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                editor.pages.forEachIndexed { index, page ->
                    key(page) {
                        PageSheet(editor, index, scale)
                    }
                }
            }
        }

        ZoomControl(
            zoom = zoom,
            onZoom = onZoom,
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
        )
    }
}

@Composable
private fun ZoomControl(zoom: Float, onZoom: (Float) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Surface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, Line),
        shadowElevation = 6.dp
    ) {
        Row(
            Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoomButton("−", enabled = zoom > 1.001f) { onZoom((zoom - 0.25f).coerceAtLeast(1f)) }
            val percentInteraction = remember { MutableInteractionSource() }
            Text(
                "${(zoom * 100).roundToInt()}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                modifier = Modifier
                    .pressScale(percentInteraction, 0.94f)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(interactionSource = percentInteraction, indication = null) { onZoom(1f) }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )
            ZoomButton("+", enabled = zoom < 2.499f) { onZoom((zoom + 0.25f).coerceAtMost(2.5f)) }
        }
    }
}

@Composable
private fun ZoomButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(34.dp)
            .pressScale(interaction, 0.92f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) Grey50 else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Ink else Grey300
        )
    }
}

@Composable
private fun PageSheet(editor: DocEditor, index: Int, pageScale: Float) {
    val page = editor.pages.getOrNull(index) ?: return
    val paper = editor.paper
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val annotated = remember(page.rt) { page.rt.toAnnotated() }
    var focused by remember { mutableStateOf(false) }

    val req = editor.focusRequest
    LaunchedEffect(req) {
        if (req != null && req.page == index) {
            runCatching { page.focus.requestFocus() }
        }
    }

    val availPx = (paper.height - 2 * PAGE_MARGIN - PAGE_FOOTER) * density
    val alignStyle = when (editor.align) {
        ParaAlign.LEFT -> TextAlign.Left
        ParaAlign.CENTER -> TextAlign.Center
        ParaAlign.RIGHT -> TextAlign.Right
    }
    val shadowElevation by animateDpAsState(
        targetValue = if (focused) 14.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
        label = "page-shadow"
    )
    val pageBorder by animateColorAsState(
        targetValue = if (focused) Accent.copy(alpha = 0.38f) else LineSoft,
        animationSpec = tween(220),
        label = "page-border"
    )
    val shape = RoundedCornerShape(3.dp)

    Box(
        Modifier
            .size((paper.width * pageScale).dp, (paper.height * pageScale).dp)
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = Ink.copy(alpha = 0.16f),
                spotColor = Ink.copy(alpha = 0.20f)
            )
            .clip(shape)
            .background(Color.White)
            .border(1.dp, pageBorder, shape)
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
                    textStyle = TextStyle(color = Ink, fontSize = 16.sp, textAlign = alignStyle),
                    cursorBrush = SolidColor(Accent),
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
                        .onFocusChanged {
                            focused = it.isFocused
                            if (it.isFocused) editor.activePage = index
                        }
                )
            }
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.width(20.dp).height(1.dp).background(Line))
                Spacer(Modifier.height(5.dp))
                Text(
                    (index + 1).toBnDigits(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey600,
                    letterSpacing = 0.5.sp
                )
            }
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
private fun FormatBar(
    editor: DocEditor,
    onFonts: () -> Unit,
    onAddPage: () -> Unit
) {
    var sizeMenu by remember { mutableStateOf(false) }
    var paperMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().background(Paper)) {
        HorizontalDivider(color = Line)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolGroup {
                ToolChip("Aa", onClick = onFonts)
                Box {
                    ToolChip("${editor.paper.label} ▾", onClick = { paperMenu = true })
                    DropdownMenu(
                        expanded = paperMenu,
                        onDismissRequest = { paperMenu = false },
                        containerColor = Surface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        PaperSize.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.label}  ·  ${p.width} × ${p.height}") },
                                trailingIcon = {
                                    if (editor.paper == p) Icon(Icons.Default.Check, null, tint = Accent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    editor.updatePaper(p)
                                    paperMenu = false
                                }
                            )
                        }
                    }
                }
            }

            ToolGroup {
                ToolChip("B", active = editor.isOn { it.bold }, bold = true) { editor.toggleBold() }
                ToolChip("I", active = editor.isOn { it.italic }, italic = true) { editor.toggleItalic() }
                ToolChip("U", active = editor.isOn { it.underline }, underline = true) { editor.toggleUnderline() }
                ToolChip("S", active = editor.isOn { it.strike }, strike = true) { editor.toggleStrike() }
            }

            ToolGroup {
                Box {
                    ToolChip("${editor.currentSize()}", onClick = { sizeMenu = true })
                    DropdownMenu(
                        expanded = sizeMenu,
                        onDismissRequest = { sizeMenu = false },
                        containerColor = Surface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        SIZE_CHOICES.forEach { size ->
                            DropdownMenuItem(
                                text = { Text("$size") },
                                trailingIcon = {
                                    if (editor.currentSize() == size) Icon(Icons.Default.Check, null, tint = Accent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    editor.setSize(size)
                                    sizeMenu = false
                                }
                            )
                        }
                    }
                }
                ToolChip("x²", active = editor.isOn { it.script == 1 }) { editor.setScript(1) }
                ToolChip("x₂", active = editor.isOn { it.script == 2 }) { editor.setScript(2) }
            }

            ToolGroup {
                HIGHLIGHT_CHOICES.forEach { color ->
                    Swatch(color, active = editor.isOn { it.highlight == color }) { editor.setHighlight(color) }
                }
            }

            ToolGroup {
                ParaAlign.entries.forEach { align ->
                    ToolChip(align.label, active = editor.align == align) { editor.updateAlign(align) }
                }
            }

            ToolGroup {
                ToolChip("মুছুন") { editor.clearFormat() }
            }

            ToolGroup {
                ToolChip("+ পেজ", onClick = onAddPage)
            }
        }
    }
}

@Composable
private fun ToolGroup(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Grey50,
        border = BorderStroke(1.dp, LineSoft)
    ) {
        Row(
            Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun ToolChip(
    label: String,
    active: Boolean = false,
    bold: Boolean = false,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (active) Ink else Color.Transparent,
        animationSpec = tween(180),
        label = "chip-bg"
    )
    val foreground by animateColorAsState(
        targetValue = if (active) Paper else Ink,
        animationSpec = tween(180),
        label = "chip-fg"
    )
    Box(
        Modifier
            .pressScale(interaction, 0.93f)
            .height(38.dp)
            .defaultMinSize(minWidth = 38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(background)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = foreground,
            fontSize = 14.sp,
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
    val interaction = remember { MutableInteractionSource() }
    val ring by animateColorAsState(
        targetValue = if (active) Ink else Grey300.copy(alpha = 0.55f),
        animationSpec = tween(180),
        label = "swatch-ring"
    )
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .pressScale(interaction, 0.9f)
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(if (active) 2.dp else 1.dp, ring, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    )
}

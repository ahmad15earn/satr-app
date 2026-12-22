package com.satr.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SatrTheme { SatrScreen() } }
    }
}

@Composable
fun SatrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color.Black, onPrimary = Color.White,
            background = Color.White, onBackground = Color.Black,
            surface = Color.White, onSurface = Color.Black,
            surfaceVariant = Color(0xFFF3F3F3), onSurfaceVariant = Color(0xFF6B6B6B),
            outline = Color(0xFFE3E3E3), secondaryContainer = Color(0xFFEDEDED)
        ),
        content = content
    )
}

private val GREY_TEXT = Color(0xFF8C8C8C)
private val SHEET_BG = Color(0xFFEBEBEB)

@Composable
fun SatrScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var doc by remember { mutableStateOf(Store.load(ctx)) }
    var sel by remember { mutableStateOf(TextRange(0)) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var fontFiles by remember { mutableStateOf(Store.fontFiles(ctx)) }
    var showHelp by remember { mutableStateOf(!Store.seen(ctx)) }
    var exporting by remember { mutableStateOf(false) }
    var sizeMenu by remember { mutableStateOf(false) }
    var fontMenu by remember { mutableStateOf(false) }
    var hlMenu by remember { mutableStateOf(false) }

    val paper = PAPERS.first { it.name == doc.size }
    val families = remember(fontFiles) { fontFiles.mapValues { FontFamily(Font(it.value)) } }
    val padPx = with(density) { PAD.dp.toPx() }
    val footPx = with(density) { FOOT.dp.toPx() }
    val textW = (with(density) { paper.w.dp.toPx() } - 2 * padPx).toInt()
    val textH = (with(density) { paper.h.dp.toPx() } - 2 * padPx - footPx).toInt()

    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = 16.sp, color = Color.Black)
    val pages = remember(doc.text, doc.fmts, families, textW, textH) {
        paginate(doc.text, doc.fmts, measurer, style, families, textW, textH)
    }

    LaunchedEffect(doc) {
        delay(400)
        withContext(Dispatchers.IO) { Store.save(ctx, doc) }
    }

    val activeIdx = pages.indexOfLast { sel.min >= it.start }.coerceAtLeast(0)
    val requesters = remember(pages.size) { List(pages.size) { FocusRequester() } }
    var prevIdx by remember { mutableIntStateOf(-1) }
    LaunchedEffect(activeIdx) {
        if (prevIdx != -1 && prevIdx != activeIdx) runCatching { requesters[activeIdx].requestFocus() }
        prevIdx = activeIdx
    }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    fun edit(i: Int, v: TextFieldValue) {
        val pg = pages.getOrNull(i) ?: return
        val old = doc.text
        val full = old.substring(0, pg.start) + v.text + old.substring(pg.start + pg.text.length)
        if (full != old) doc = doc.copy(text = full, fmts = applyEdit(old, full, doc.fmts))
        sel = TextRange(pg.start + v.selection.min, pg.start + v.selection.max)
    }

    fun act(block: () -> Unit) = if (sel.collapsed) toast("আগে লেখা select করুন") else block()

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val name = withContext(Dispatchers.IO) { Store.importFont(ctx, uri) }
            if (name == null) toast("এটি বৈধ ফন্ট নয়, অথবা ফাইল ৮ MB-এর বেশি")
            else {
                fontFiles = Store.fontFiles(ctx)
                toast("ফন্ট যোগ হয়েছে: $name")
            }
        }
    }

    fun export() {
        exporting = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { exportPdf(ctx, doc, pages, paper, fontFiles) }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                ctx.startActivity(Intent.createChooser(send, "PDF শেয়ার করুন"))
            } catch (e: Exception) {
                toast("PDF বানানো যায়নি। আবার চেষ্টা করুন।")
            } finally {
                exporting = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().background(Color.White)
    ) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text("سطر", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Satr", fontSize = 12.sp, color = GREY_TEXT)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.5f) }) {
                Icon(Icons.Filled.Remove, contentDescription = "ছোট করুন")
            }
            IconButton(onClick = { zoom = (zoom * 1.2f).coerceAtMost(2f) }) {
                Icon(Icons.Filled.Add, contentDescription = "বড় করুন")
            }
            IconButton(onClick = { showHelp = true }) {
                Icon(Icons.Filled.Info, contentDescription = "সাহায্য")
            }
            Button(
                onClick = { export() },
                enabled = !exporting,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF", fontWeight = FontWeight.SemiBold)
            }
        }

        // Title and paper size
        TextField(
            value = doc.title,
            onValueChange = { if (it.length <= 60) doc = doc.copy(title = it) },
            placeholder = { Text("লেখার নাম", color = GREY_TEXT) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PAPERS.forEach { p ->
                FilterChip(
                    selected = doc.size == p.name,
                    onClick = { doc = doc.copy(size = p.name) },
                    label = { Text(p.name) },
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            val words = doc.text.split(Regex("\\s+")).count { it.isNotBlank() }
            Text("${bn(pages.size)} পৃষ্ঠা · ${bn(words)} শব্দ", fontSize = 12.sp, color = GREY_TEXT)
        }
        HorizontalDivider(color = Color(0xFFE6E6E6))

        // Pages
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(SHEET_BG)) {
            val scale = ((maxWidth.value - 24f) / paper.w) * zoom
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                pages.forEachIndexed { i, pg ->
                    PageSheet(
                        index = i,
                        pg = pg,
                        paper = paper,
                        scale = scale,
                        families = families,
                        style = style,
                        selection = if (i == activeIdx) TextRange(sel.min - pg.start, sel.max - pg.start) else TextRange(0),
                        requester = requesters.getOrNull(i) ?: FocusRequester(),
                        onChange = { edit(i, it) }
                    )
                }
                Spacer(Modifier.height(90.dp))
            }
        }

        // Formatting bar
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp).navigationBarsPadding(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, Color(0xFFE6E6E6))
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Fb("B") { act { doc = formatDoc(doc, sel.min, sel.max, K.BOLD) } }
                Fb("I") { act { doc = formatDoc(doc, sel.min, sel.max, K.ITALIC) } }
                Fb("U") { act { doc = formatDoc(doc, sel.min, sel.max, K.UNDERLINE) } }
                Divider()
                Box {
                    Fb("আকার") { sizeMenu = true }
                    DropdownMenu(expanded = sizeMenu, onDismissRequest = { sizeMenu = false }) {
                        listOf("12", "14", "16", "18", "20", "24", "28", "36").forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = {
                                sizeMenu = false
                                act { doc = formatDoc(doc, sel.min, sel.max, K.SIZE, s) }
                            })
                        }
                    }
                }
                Box {
                    Fb("ফন্ট") { fontMenu = true }
                    DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                        DropdownMenuItem(text = { Text("সাধারণ") }, onClick = {
                            fontMenu = false
                            act { doc = formatDoc(doc, sel.min, sel.max, K.FONT, "") }
                        })
                        families.keys.forEach { name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                fontMenu = false
                                act { doc = formatDoc(doc, sel.min, sel.max, K.FONT, name) }
                            })
                        }
                        DropdownMenuItem(text = { Text("+ নিজের ফন্ট যোগ করুন") }, onClick = {
                            fontMenu = false
                            fontPicker.launch(arrayOf("*/*"))
                        })
                    }
                }
                Box {
                    Fb("হাইলাইট") { hlMenu = true }
                    DropdownMenu(expanded = hlMenu, onDismissRequest = { hlMenu = false }) {
                        listOf("হলুদ" to "#FFF176", "ধূসর" to "#D9D9D9", "বাদ দিন" to "").forEach { (label, hex) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                hlMenu = false
                                act { doc = formatDoc(doc, sel.min, sel.max, K.HL, hex) }
                            })
                        }
                    }
                }
                Divider()
                Ib(Icons.Filled.FormatAlignLeft, "বাম") { act { doc = formatDoc(doc, sel.min, sel.max, K.ALIGN, "l") } }
                Ib(Icons.Filled.FormatAlignCenter, "মাঝখানে") { act { doc = formatDoc(doc, sel.min, sel.max, K.ALIGN, "c") } }
                Ib(Icons.Filled.FormatAlignRight, "ডান") { act { doc = formatDoc(doc, sel.min, sel.max, K.ALIGN, "r") } }
                Ib(Icons.Filled.FormatAlignJustify, "দুই পাশ সমান") { act { doc = formatDoc(doc, sel.min, sel.max, K.ALIGN, "j") } }
                Divider()
                Fb("x²") { act { doc = formatDoc(doc, sel.min, sel.max, K.SUP) } }
                Fb("x₂") { act { doc = formatDoc(doc, sel.min, sel.max, K.SUB) } }
                Divider()
                Ib(Icons.Filled.Clear, "ফরম্যাট মুছুন") {
                    act { doc = doc.copy(fmts = clip(doc.fmts, sel.min, sel.max, K.values().toSet())) }
                }
            }
        }
    }

    if (showHelp) {
        HelpOverlay(onDone = {
            showHelp = false
            Store.markSeen(ctx)
        })
    }
}

@Composable
private fun PageSheet(
    index: Int,
    pg: Page,
    paper: Paper,
    scale: Float,
    families: Map<String, FontFamily>,
    style: TextStyle,
    selection: TextRange,
    requester: FocusRequester,
    onChange: (TextFieldValue) -> Unit
) {
    val annotated = remember(pg, families) { buildAnnotated(pg.text, pg.fmts, families) }
    val len = pg.text.length
    val value = TextFieldValue(
        annotated,
        selection = TextRange(selection.start.coerceIn(0, len), selection.end.coerceIn(0, len))
    )
    Box(Modifier.size((paper.w * scale).dp, (paper.h * scale).dp)) {
        Box(
            Modifier
                .requiredSize(paper.w.dp, paper.h.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .shadow(3.dp)
                .background(Color.White)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = style,
                cursorBrush = SolidColor(Color.Black),
                modifier = Modifier
                    .padding(start = PAD.dp, end = PAD.dp, top = PAD.dp)
                    .fillMaxWidth()
                    .height((paper.h - 2 * PAD - FOOT).dp)
                    .focusRequester(requester),
                decorationBox = { inner ->
                    Box {
                        if (index == 0 && pg.text.isEmpty()) {
                            Text("এখানে লিখুন · Write here · اكتب هنا", color = Color(0xFFB5B5B5), fontSize = 16.sp)
                        }
                        inner()
                    }
                }
            )
            Text(
                "পৃষ্ঠা ${bn(index + 1)}",
                color = GREY_TEXT,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = (FOOT / 2).dp)
            )
        }
    }
}

@Composable
private fun Fb(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 44.dp, height = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color.Black else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.White else Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun Ib(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.Black, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 24.dp).background(Color(0xFFE6E6E6)))
}

@Composable
private fun HelpOverlay(onDone: () -> Unit) {
    val items = listOf(
        "স্বাগতম" to "বাংলা, ইংরেজি এবং আরবি লিখুন। আলাদা মোড বদলাতে হবে না।",
        "লেখা সাজান" to "লেখার অংশ select করুন। নিচের বারে bold, highlight, ফন্ট, আকার ও alignment বেছে নিন।",
        "পেজ নিজে থেকে তৈরি হয়" to "এক পেজ ভরে গেলে পরের পেজ নিজে শুরু হয়। পেজের ফাঁক ও পৃষ্ঠা নম্বর যেমন দেখছেন তেমনই থাকে।",
        "PDF নিন" to "PDF বাটনে চাপলে লেখা ঠিক যেমন দেখা যাচ্ছে তেমন PDF হবে। তারপর শেয়ার করে যেখানে খুশি সেভ বা পাঠাতে পারবেন।"
    )
    var step by remember { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize().background(Color.White).padding(28.dp).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("${step + 1}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        Text(items[step].first, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(items[step].second, fontSize = 16.sp, color = Color(0xFF5A5A5A), textAlign = TextAlign.Center, lineHeight = 24.sp)
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.indices.forEach { i ->
                Box(
                    Modifier.size(if (i == step) 20.dp else 6.dp, 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i == step) Color.Black else Color(0xFFE7E7E7))
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { if (step < items.lastIndex) step++ else onDone() },
            modifier = Modifier.fillMaxWidth(0.7f).height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White)
        ) {
            Text(if (step < items.lastIndex) "পরবর্তী" else "শুরু করুন")
        }
        if (step < items.lastIndex) {
            TextButton(onClick = onDone) { Text("বাদ দিন", color = GREY_TEXT) }
        }
    }
}

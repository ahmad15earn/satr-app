package com.satr.app.ui

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.satr.app.editor.toAnnotated
import com.satr.app.model.DocFile
import com.satr.app.model.PAGE_FOOTER
import com.satr.app.model.PAGE_MARGIN
import com.satr.app.model.PaperSize
import com.satr.app.model.ParaAlign
import com.satr.app.model.RichText
import com.satr.app.pdf.PdfExporter
import com.satr.app.pdf.SatrPrintAdapter
import com.satr.app.ui.components.pressScale
import com.satr.app.ui.theme.Canvas
import com.satr.app.ui.theme.Grey300
import com.satr.app.ui.theme.Grey600
import com.satr.app.ui.theme.Ink
import com.satr.app.ui.theme.Line
import com.satr.app.ui.theme.LineSoft
import com.satr.app.ui.theme.Paper
import com.satr.app.ui.theme.Surface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private sealed interface PreviewUi {
    data object Loading : PreviewUi
    data object Failed : PreviewUi
    data class Ready(val pages: List<RichText>) : PreviewUi
}

@Composable
fun PrintPreviewScreen(doc: DocFile, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val handler = remember { Handler(Looper.getMainLooper()) }
    var state by remember(doc) { mutableStateOf<PreviewUi>(PreviewUi.Loading) }
    var reload by remember(doc) { mutableIntStateOf(0) }
    var exporting by remember(doc) { mutableStateOf(false) }
    var progress by remember(doc) { mutableFloatStateOf(0f) }

    LaunchedEffect(doc, reload) {
        state = PreviewUi.Loading
        state = try {
            val pages = withContext(Dispatchers.Default) { PdfExporter.paginate(doc) }
            PreviewUi.Ready(pages)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PreviewUi.Failed
        }
    }

    val pages = (state as? PreviewUi.Ready)?.pages.orEmpty()
    val ready = state is PreviewUi.Ready && !exporting

    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && pages.isNotEmpty()) {
            scope.launch {
                exporting = true
                progress = 0f
                var lastPercent = -1
                val ok = try {
                    exportPdf(context, doc, pages, uri) { fraction ->
                        val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            handler.post { progress = fraction.coerceIn(0f, 1f) }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } finally {
                    exporting = false
                }
                Toast.makeText(
                    context,
                    if (ok) "PDF সেভ হয়েছে" else "PDF সেভ করা যায়নি",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun startPrint() {
        if (!ready || pages.isEmpty()) return
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (manager == null) {
            Toast.makeText(context, "প্রিন্ট করা যাচ্ছে না", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            manager.print("Satr: ${doc.title}", SatrPrintAdapter(doc, pages), printAttributes(doc.paper))
        } catch (e: Exception) {
            Toast.makeText(context, "প্রিন্ট করা যাচ্ছে না", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        PreviewTopBar(
            subtitle = when (val current = state) {
                is PreviewUi.Ready -> "${doc.paper.label} · ${current.pages.size.toBnDigits()} পেজ"
                else -> doc.paper.label
            },
            onBack = onBack
        )
        HorizontalDivider(color = Line)
        Box(Modifier.weight(1f).fillMaxWidth().background(Canvas)) {
            when (val current = state) {
                PreviewUi.Loading -> Text(
                    "প্রিভিউ তৈরি হচ্ছে…",
                    fontSize = 14.sp,
                    color = Grey600,
                    modifier = Modifier.align(Alignment.Center)
                )
                PreviewUi.Failed -> PreviewError(
                    onRetry = { reload++ },
                    modifier = Modifier.align(Alignment.Center)
                )
                is PreviewUi.Ready -> PageList(doc = doc, pages = current.pages)
            }
        }
        HorizontalDivider(color = Line)
        PreviewActions(
            ready = ready,
            exporting = exporting,
            progress = progress,
            onSave = { saver.launch(PdfExporter.pdfFileName(doc.title)) },
            onPrint = { startPrint() }
        )
    }
}

@Composable
private fun PreviewTopBar(subtitle: String, onBack: () -> Unit) {
    val backInteraction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().background(Paper).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .pressScale(backInteraction)
                .clip(RoundedCornerShape(12.dp))
                .background(Surface)
                .border(1.dp, Line, RoundedCornerShape(12.dp))
                .clickable(interactionSource = backInteraction, indication = null, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "ফিরে যান",
                tint = Ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("প্রিন্ট প্রিভিউ", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = Grey600)
        }
    }
}

@Composable
private fun PageList(doc: DocFile, pages: List<RichText>) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val baseFit = ((maxWidth - 32.dp).value / doc.paper.width).coerceIn(0.22f, 1.1f)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(pages, key = { index, _ -> index }) { index, page ->
                PreviewPage(
                    page = page,
                    number = index + 1,
                    paper = doc.paper,
                    align = doc.align,
                    pageScale = baseFit
                )
            }
        }
    }
}

@Composable
private fun PreviewPage(
    page: RichText,
    number: Int,
    paper: PaperSize,
    align: ParaAlign,
    pageScale: Float
) {
    val baseDensity = LocalDensity.current.density
    val annotated = remember(page) { page.toAnnotated() }
    val shape = RoundedCornerShape(2.dp)
    val alignStyle = when (align) {
        ParaAlign.LEFT -> TextAlign.Left
        ParaAlign.CENTER -> TextAlign.Center
        ParaAlign.RIGHT -> TextAlign.Right
    }

    Box(
        Modifier
            .size((paper.width * pageScale).dp, (paper.height * pageScale).dp)
            .shadow(
                elevation = 3.dp,
                shape = shape,
                clip = false,
                ambientColor = Ink.copy(alpha = 0.08f),
                spotColor = Ink.copy(alpha = 0.14f)
            )
            .background(Color.White, shape)
            .border(1.dp, Line, shape)
    ) {
        CompositionLocalProvider(LocalDensity provides Density(baseDensity * pageScale, 1f)) {
            Text(
                text = annotated,
                style = TextStyle(color = Ink, fontSize = 16.sp, textAlign = alignStyle),
                modifier = Modifier
                    .padding(start = PAGE_MARGIN.dp, end = PAGE_MARGIN.dp, top = PAGE_MARGIN.dp)
                    .fillMaxWidth()
            )
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.width(20.dp).height(1.dp).background(Line))
                Spacer(Modifier.height(5.dp))
                Text(
                    number.toBnDigits(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey600,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun PreviewError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Column(modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("প্রিভিউ তৈরি করা যায়নি", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .pressScale(interaction, 0.96f)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, Ink, RoundedCornerShape(8.dp))
                .clickable(interactionSource = interaction, indication = null, onClick = onRetry)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text("আবার চেষ্টা করুন", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

@Composable
private fun PreviewActions(
    ready: Boolean,
    exporting: Boolean,
    progress: Float,
    onSave: () -> Unit,
    onPrint: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Paper)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (exporting) {
            val percent = (progress * 100f).roundToInt().coerceIn(0, 100)
            Text(
                "PDF তৈরি হচ্ছে… ${percent.toBnDigits()}%",
                fontSize = 12.sp,
                color = Grey600,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ActionButton(
                label = "PDF সেভ করুন",
                primary = true,
                enabled = ready,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                label = "প্রিন্ট",
                primary = false,
                enabled = ready,
                onClick = onPrint,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp).pressScale(interaction, pressedScale = 0.97f),
        shape = RoundedCornerShape(12.dp),
        color = if (primary) {
            if (enabled) Ink else Grey300
        } else {
            Paper
        },
        contentColor = if (primary) Paper else if (enabled) Ink else Grey300,
        border = if (primary) null else BorderStroke(1.dp, if (enabled) Line else LineSoft),
        shadowElevation = 0.dp,
        interactionSource = interaction
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (primary) Paper else if (enabled) Ink else Grey300
            )
        }
    }
}

private fun printAttributes(paper: PaperSize): PrintAttributes {
    val mediaSize = when (paper) {
        PaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
        PaperSize.A5 -> PrintAttributes.MediaSize.ISO_A5
        PaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
    }
    return PrintAttributes.Builder()
        .setMediaSize(mediaSize)
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
        .build()
}

private suspend fun exportPdf(
    context: Context,
    doc: DocFile,
    pages: List<RichText>,
    uri: Uri,
    onProgress: (Float) -> Unit
): Boolean = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val temp = File(context.cacheDir, "satr-export-${System.currentTimeMillis()}.pdf")
    val job = coroutineContext[Job]
    var written = false
    try {
        FileOutputStream(temp).use { fileOut ->
            PdfExporter.writePages(
                doc = doc,
                pages = pages,
                indices = pages.indices.toList(),
                out = fileOut,
                onProgress = { done, total ->
                    onProgress(if (total > 0) done.toFloat() / total else 1f)
                },
                isCancelled = { job?.isActive == false }
            )
        }
        resolver.openOutputStream(uri)?.use { target ->
            temp.inputStream().use { source -> source.copyTo(target) }
            target.flush()
        } ?: return@withContext false
        written = true
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    } finally {
        temp.delete()
        if (!written) runCatching { DocumentsContract.deleteDocument(resolver, uri) }
    }
}

package com.satr.app.pdf

import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.satr.app.model.DocFile
import com.satr.app.model.RichText
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Feeds the fixed-size, already paginated document to the system print service. */
class SatrPrintAdapter(
    private val doc: DocFile,
    pages: List<RichText>
) : PrintDocumentAdapter() {
    private val pages: List<RichText> = pages.ifEmpty { listOf(RichText.plain("")) }
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "satr-print").apply { isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())
    private val closed = AtomicBoolean(false)

    private var layoutAttributes: PrintAttributes? = null
    private var layoutInfo: PrintDocumentInfo? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (callback == null) return
        if (closed.get()) {
            callback.onLayoutFailed("প্রিন্ট বাতিল হয়েছে")
            return
        }
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(PdfExporter.pdfFileName(doc.title))
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pages.size)
            .build()
        val changed = layoutInfo == null || layoutAttributes != newAttributes
        layoutAttributes = newAttributes
        layoutInfo = info
        callback.onLayoutFinished(info, changed)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        if (callback == null) {
            runCatching { destination.close() }
            return
        }
        if (closed.get() || cancellationSignal?.isCanceled == true) {
            runCatching { destination.close() }
            main.post { if (!closed.get()) callback.onWriteCancelled() }
            return
        }
        val indices = pageIndices(pageRanges, pages.size)
        val cancelled = AtomicBoolean(false)
        cancellationSignal?.setOnCancelListener { cancelled.set(true) }
        try {
            worker.execute {
                val result = runCatching {
                    ParcelFileDescriptor.AutoCloseOutputStream(destination).use { out ->
                        PdfExporter.writePages(
                            doc = doc,
                            pages = pages,
                            indices = indices,
                            out = out,
                            isCancelled = { cancelled.get() || closed.get() }
                        )
                    }
                }
                main.post {
                    if (closed.get()) return@post
                    result.fold(
                        onSuccess = {
                            callback.onWriteFinished(
                                if (pageRanges.isEmpty()) arrayOf(PageRange.ALL_PAGES) else pageRanges
                            )
                        },
                        onFailure = { error ->
                            if (error is java.util.concurrent.CancellationException ||
                                cancelled.get() ||
                                cancellationSignal?.isCanceled == true
                            ) {
                                callback.onWriteCancelled()
                            } else {
                                callback.onWriteFailed(error.message ?: "PDF লেখা যায়নি")
                            }
                        }
                    )
                }
            }
        } catch (e: Exception) {
            runCatching { destination.close() }
            main.post { if (!closed.get()) callback.onWriteFailed(e.message ?: "PDF লেখা যায়নি") }
        }
    }

    override fun onFinish() {
        if (closed.compareAndSet(false, true)) {
            layoutAttributes = null
            layoutInfo = null
            worker.shutdownNow()
        }
    }

    private fun pageIndices(ranges: Array<out PageRange>, count: Int): List<Int> {
        if (count <= 0) return emptyList()
        if (ranges.isEmpty() || ranges.any { it == PageRange.ALL_PAGES }) return (0 until count).toList()
        val result = ArrayList<Int>()
        val seen = BooleanArray(count)
        ranges.forEach { range ->
            val start = range.start.coerceIn(0, count - 1)
            val end = range.end.coerceIn(start, count - 1)
            for (index in start..end) {
                if (!seen[index]) {
                    seen[index] = true
                    result.add(index)
                }
            }
        }
        return result.ifEmpty { (0 until count).toList() }
    }
}

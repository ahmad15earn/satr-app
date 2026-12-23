package com.satr.app.data

import android.content.Context
import com.satr.app.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves every document as one JSON file in app storage. */
object DocStore {
    /** Guards every disk access: saves arrive from the main thread and Dispatchers.IO. */
    private val lock = Any()

    @Volatile
    private var dir: File? = null

    fun init(context: Context) {
        synchronized(lock) {
            dir = File(context.filesDir, "docs").apply { mkdirs() }
        }
    }

    private fun folder(): File = dir ?: throw IllegalStateException("DocStore not initialised")

    fun save(doc: DocFile): Boolean = synchronized(lock) {
        runCatching {
            val pages = JSONArray()
            doc.pages.ifEmpty { listOf(RichText.plain("")) }.forEach { pages.put(encodePage(it)) }
            val json = JSONObject()
                .put("version", 2)
                .put("id", doc.id)
                .put("title", doc.title)
                .put("paper", doc.paper.name)
                .put("align", doc.align.name)
                .put("updated", doc.updated)
                .put("pages", pages)
                .toString()
            val root = folder()
            val target = File(root, "${doc.id}.json")
            // Unique temp name so concurrent writers can never share one file.
            val temp = File(root, "${doc.id}.${System.nanoTime()}.tmp")
            try {
                temp.writeText(json)
                if (!temp.renameTo(target)) {
                    // Rename can fail on some file systems: write straight to the target.
                    target.writeText(json)
                }
            } finally {
                if (temp.exists()) temp.delete()
            }
        }.isSuccess
    }

    fun load(id: String): DocFile? = synchronized(lock) {
        runCatching {
            decode(JSONObject(File(folder(), "$id.json").readText()))
        }.getOrNull()
    }

    fun list(): List<DocFile> = synchronized(lock) {
        folder().listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.mapNotNull { file -> runCatching { decode(JSONObject(file.readText())) }.getOrNull() }
            ?.sortedByDescending { it.updated }
            ?: emptyList()
    }

    fun delete(id: String): Boolean = synchronized(lock) {
        val root = folder()
        val target = File(root, "$id.json")
        // Clear any leftover temp files for this document, whatever their suffix.
        root.listFiles()
            ?.filter { it.isFile && it.name.startsWith("$id.") && it.extension == "tmp" }
            ?.forEach { it.delete() }
        target.delete() || !target.exists()
    }

    private fun encodePage(rt: RichText): JSONObject {
        val runs = JSONArray()
        val text = rt.text
        var i = 0
        while (i < text.length) {
            val attrs = rt.attrs[i]
            var j = i + 1
            while (j < text.length && rt.attrs[j] == attrs) j++
            runs.put(
                JSONObject()
                    .put("n", j - i)
                    .put("b", attrs.bold)
                    .put("i", attrs.italic)
                    .put("u", attrs.underline)
                    .put("s", attrs.strike)
                    .put("z", attrs.sizeSp)
                    .put("h", attrs.highlight)
                    .put("p", attrs.script)
                    .put("f", attrs.font)
            )
            i = j
        }
        return JSONObject().put("text", text).put("runs", runs)
    }

    private fun decodePage(o: JSONObject): RichText {
        val text = o.optString("text", "")
        val runs = o.optJSONArray("runs") ?: JSONArray()
        val attrs = ArrayList<Attrs>(text.length)
        for (k in 0 until runs.length()) {
            val run = runs.optJSONObject(k) ?: continue
            val attr = Attrs(
                bold = run.optBoolean("b", false),
                italic = run.optBoolean("i", false),
                underline = run.optBoolean("u", false),
                strike = run.optBoolean("s", false),
                sizeSp = run.optInt("z", 0).coerceIn(0, SIZE_MAX),
                highlight = run.optInt("h", 0),
                script = run.optInt("p", 0).coerceIn(0, 2),
                font = run.optString("f", "")
            )
            repeat(run.optInt("n", 0).coerceAtLeast(0)) {
                if (attrs.size < text.length) attrs.add(attr)
            }
            if (attrs.size >= text.length) break
        }
        while (attrs.size < text.length) attrs.add(Attrs.PLAIN)
        return RichText(text, attrs)
    }

    private fun decode(o: JSONObject): DocFile {
        val arr = o.optJSONArray("pages") ?: JSONArray()
        val pages = (0 until arr.length()).mapNotNull { index ->
            arr.optJSONObject(index)?.let { decodePage(it) }
        }.ifEmpty { listOf(RichText.plain("")) }
        return DocFile(
            id = o.getString("id"),
            title = o.optString("title", "নামহীন লেখা").ifBlank { "নামহীন লেখা" },
            paper = runCatching { PaperSize.valueOf(o.optString("paper", "A4")) }.getOrDefault(PaperSize.A4),
            align = runCatching { ParaAlign.valueOf(o.optString("align", "LEFT")) }.getOrDefault(ParaAlign.LEFT),
            pages = pages,
            updated = o.optLong("updated", System.currentTimeMillis())
        )
    }
}

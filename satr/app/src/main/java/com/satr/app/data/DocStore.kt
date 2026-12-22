package com.satr.app.data

import android.content.Context
import com.satr.app.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves every document as one JSON file in app storage. */
object DocStore {
    private var dir: File? = null

    fun init(context: Context) {
        dir = File(context.filesDir, "docs").apply { mkdirs() }
    }

    private fun folder(): File = dir ?: throw IllegalStateException("DocStore not initialised")

    fun save(doc: DocFile) {
        val pages = JSONArray()
        doc.pages.forEach { pages.put(encodePage(it)) }
        val o = JSONObject()
            .put("id", doc.id)
            .put("title", doc.title)
            .put("paper", doc.paper.name)
            .put("align", doc.align.name)
            .put("updated", doc.updated)
            .put("pages", pages)
        File(folder(), "${doc.id}.json").writeText(o.toString())
    }

    fun load(id: String): DocFile? = try {
        decode(JSONObject(File(folder(), "$id.json").readText()))
    } catch (e: Exception) {
        null
    }

    fun list(): List<DocFile> = folder().listFiles()
        ?.filter { it.extension == "json" }
        ?.mapNotNull { f -> try { decode(JSONObject(f.readText())) } catch (e: Exception) { null } }
        ?.sortedByDescending { it.updated }
        ?: emptyList()

    fun delete(id: String) {
        File(folder(), "$id.json").delete()
    }

    private fun encodePage(rt: RichText): JSONObject {
        val runs = JSONArray()
        val t = rt.text
        var i = 0
        while (i < t.length) {
            val a = rt.attrs[i]
            var j = i + 1
            while (j < t.length && rt.attrs[j] == a) j++
            runs.put(
                JSONObject()
                    .put("n", j - i)
                    .put("b", a.bold).put("i", a.italic).put("u", a.underline).put("s", a.strike)
                    .put("z", a.sizeSp).put("h", a.highlight).put("p", a.script).put("f", a.font)
            )
            i = j
        }
        return JSONObject().put("text", t).put("runs", runs)
    }

    private fun decodePage(o: JSONObject): RichText {
        val text = o.getString("text")
        val runs = o.getJSONArray("runs")
        val attrs = ArrayList<Attrs>(text.length)
        for (k in 0 until runs.length()) {
            val r = runs.getJSONObject(k)
            val a = Attrs(
                bold = r.getBoolean("b"),
                italic = r.getBoolean("i"),
                underline = r.getBoolean("u"),
                strike = r.getBoolean("s"),
                sizeSp = r.getInt("z"),
                highlight = r.getInt("h"),
                script = r.getInt("p"),
                font = r.getString("f")
            )
            repeat(r.getInt("n")) { attrs.add(a) }
        }
        while (attrs.size < text.length) attrs.add(Attrs.PLAIN)
        while (attrs.size > text.length) attrs.removeAt(attrs.lastIndex)
        return RichText(text, attrs)
    }

    private fun decode(o: JSONObject): DocFile {
        val arr = o.getJSONArray("pages")
        val pages = (0 until arr.length()).map { decodePage(arr.getJSONObject(it)) }
        return DocFile(
            id = o.getString("id"),
            title = o.getString("title"),
            paper = PaperSize.valueOf(o.getString("paper")),
            align = ParaAlign.valueOf(o.getString("align")),
            pages = pages,
            updated = o.getLong("updated")
        )
    }
}

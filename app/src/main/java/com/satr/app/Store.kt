package com.satr.app

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

object Store {
    private const val PREFS = "satr"
    private const val MAX_FONT = 8 * 1024 * 1024

    fun seen(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("seen", false)
    fun markSeen(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("seen", true).apply()

    private fun docFile(ctx: Context) = File(ctx.filesDir, "doc.json")

    fun load(ctx: Context): Doc = try {
        parse(JSONObject(docFile(ctx).readText()))
    } catch (e: Exception) {
        Doc()
    }

    fun save(ctx: Context, doc: Doc) {
        val tmp = File(ctx.filesDir, "doc.json.tmp")
        tmp.writeText(toJson(doc).toString())
        tmp.renameTo(docFile(ctx))
    }

    private fun toJson(d: Doc): JSONObject {
        val arr = JSONArray()
        d.fmts.forEach { f ->
            arr.put(JSONObject().put("s", f.s).put("e", f.e).put("k", f.k.name).put("v", f.v))
        }
        return JSONObject().put("title", d.title).put("size", d.size).put("text", d.text).put("fmts", arr)
    }

    private fun parse(o: JSONObject): Doc {
        val text = o.optString("text")
        val arr = o.optJSONArray("fmts") ?: JSONArray()
        val fmts = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val j = arr.getJSONObject(i)
                Fmt(j.getInt("s"), j.getInt("e"), K.valueOf(j.getString("k")), j.optString("v"))
            }.getOrNull()
        }.map { f ->
            f.copy(s = f.s.coerceIn(0, text.length), e = f.e.coerceIn(0, text.length))
        }.filter { it.e > it.s }
        val size = o.optString("size", "A4").let { s -> if (PAPERS.any { it.name == s }) s else "A4" }
        return Doc(o.optString("title").take(60), size, text, fmts)
    }

    fun fontFiles(ctx: Context): Map<String, File> =
        File(ctx.filesDir, "fonts").listFiles { f -> f.extension == "font" }
            ?.associate { it.nameWithoutExtension to it } ?: emptyMap()

    /** Copies a user font into app storage. Returns its name, or null if it is not a valid font. */
    fun importFont(ctx: Context, uri: Uri): String? {
        val name = (uri.lastPathSegment ?: "font")
            .substringAfterLast('/').substringAfterLast(':').substringBeforeLast('.')
            .replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().take(40).ifBlank { "Custom" }
        val out = ByteArrayOutputStream()
        val input = ctx.contentResolver.openInputStream(uri) ?: return null
        input.use { inp ->
            val buf = ByteArray(8192)
            while (true) {
                val n = inp.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > MAX_FONT) return null
            }
        }
        val dir = File(ctx.filesDir, "fonts").apply { mkdirs() }
        val tmp = File(dir, "$name.tmp")
        tmp.writeBytes(out.toByteArray())
        return try {
            Typeface.createFromFile(tmp)
            tmp.renameTo(File(dir, "$name.font"))
            name
        } catch (e: Exception) {
            tmp.delete()
            null
        }
    }
}

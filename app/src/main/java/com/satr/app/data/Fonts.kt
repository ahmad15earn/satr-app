package com.satr.app.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.random.Random

data class CustomFont(val id: String, val name: String, val path: String)

/** Built-in fonts plus user-uploaded TTF/OTF files. */
object Fonts {
    private const val PREFS = "satr_fonts"
    private const val KEY = "list"

    private lateinit var app: Context
    val custom = mutableStateListOf<CustomFont>()
    private val families = HashMap<String, FontFamily>()
    private val typefaces = HashMap<String, Typeface>()

    fun init(context: Context) {
        app = context.applicationContext
        if (custom.isNotEmpty()) return
        val raw = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        for (k in 0 until arr.length()) {
            val o = arr.optJSONObject(k) ?: continue
            val font = runCatching {
                CustomFont(
                    id = o.getString("id"),
                    name = o.optString("name", "কাস্টম ফন্ট"),
                    path = o.getString("path")
                )
            }.getOrNull() ?: continue
            if (load(font)) custom.add(font)
        }
        save()
    }

    fun family(id: String): FontFamily = when (id) {
        "" -> FontFamily.Default
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        else -> families[id] ?: FontFamily.Default
    }

    fun typeface(id: String): Typeface = when (id) {
        "" -> Typeface.DEFAULT
        "serif" -> Typeface.SERIF
        "mono" -> Typeface.MONOSPACE
        else -> typefaces.getOrPut(id) {
            val path = custom.firstOrNull { it.id == id }?.path
            path?.let { p -> runCatching { Typeface.createFromFile(p) }.getOrNull() } ?: Typeface.DEFAULT
        }
    }

    /** Copies a picked font file into app storage. Returns null if it is not a usable font. */
    fun add(uri: Uri): CustomFont? {
        if (!::app.isInitialized) return null
        val rawName = displayName(uri) ?: "কাস্টম ফন্ট"
        val name = rawName.substringBeforeLast('.').ifBlank { "কাস্টম ফন্ট" }.take(48)
        val ext = rawName.substringAfterLast('.', "ttf").lowercase()
            .filter { it.isLetterOrDigit() }.ifEmpty { "ttf" }
        val dir = File(app.filesDir, "fonts").apply { mkdirs() }
        var id = "font_${System.currentTimeMillis()}"
        while (custom.any { it.id == id } || File(dir, "$id.$ext").exists()) {
            id = "font_${System.currentTimeMillis()}_${Random.nextInt(1000)}"
        }
        val dest = File(dir, "$id.$ext")
        return try {
            val input = app.contentResolver.openInputStream(uri) ?: return null
            input.use { src -> dest.outputStream().use { dst -> src.copyTo(dst) } }
            val font = CustomFont(id, name, dest.absolutePath)
            if (!load(font)) {
                dest.delete()
                return null
            }
            custom.add(font)
            save()
            font
        } catch (e: Exception) {
            dest.delete()
            null
        }
    }

    fun remove(id: String) {
        custom.firstOrNull { it.id == id }?.let { font ->
            runCatching { File(font.path).delete() }
        }
        custom.removeAll { it.id == id }
        families.remove(id)
        typefaces.remove(id)
        save()
    }

    private fun load(f: CustomFont): Boolean {
        val file = File(f.path)
        if (!file.isFile) return false
        return try {
            families[f.id] = FontFamily(Font(file))
            val tf = Typeface.createFromFile(file)
            if (tf == null) return false
            typefaces[f.id] = tf
            true
        } catch (e: Exception) {
            families.remove(f.id)
            typefaces.remove(f.id)
            false
        }
    }

    private fun displayName(uri: Uri): String? =
        runCatching {
            app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull()

    private fun save() {
        if (!::app.isInitialized) return
        val arr = JSONArray()
        custom.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("path", it.path))
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString()).apply()
    }
}

package com.satr.app.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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
        val raw = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
        for (k in 0 until arr.length()) {
            val o = arr.getJSONObject(k)
            val f = CustomFont(o.getString("id"), o.getString("name"), o.getString("path"))
            if (load(f)) custom.add(f)
        }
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
        else -> typefaces[id] ?: run {
            val path = custom.firstOrNull { it.id == id }?.path
            val tf = path?.let { p ->
                try { Typeface.createFromFile(p) } catch (e: Exception) { null }
            } ?: Typeface.DEFAULT
            typefaces[id] = tf
            tf
        }
    }

    /** Copies a picked font file into app storage. Returns null if it is not a usable font. */
    fun add(uri: Uri): CustomFont? {
        val name = displayName(uri) ?: "কাস্টম ফন্ট"
        val ext = name.substringAfterLast('.', "ttf").lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "ttf" }
        val id = "font_${System.currentTimeMillis()}"
        val dir = File(app.filesDir, "fonts").apply { mkdirs() }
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
        custom.firstOrNull { it.id == id }?.let { File(it.path).delete() }
        custom.removeAll { it.id == id }
        families.remove(id)
        typefaces.remove(id)
        save()
    }

    private fun load(f: CustomFont): Boolean {
        val file = File(f.path)
        if (!file.exists()) return false
        return try {
            families[f.id] = FontFamily(Font(file))
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun displayName(uri: Uri): String? =
        app.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
        }

    private fun save() {
        val arr = JSONArray()
        custom.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("path", it.path)) }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}

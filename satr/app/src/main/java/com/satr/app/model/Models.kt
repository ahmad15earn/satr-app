package com.satr.app.model

const val DEFAULT_SIZE = 16
const val PAGE_MARGIN = 56f
const val PAGE_FOOTER = 36f
const val SIZE_MIN = 8
const val SIZE_MAX = 72

val SIZE_CHOICES = listOf(10, 12, 14, 16, 18, 20, 24, 28, 32, 40, 48)
val HIGHLIGHT_CHOICES: List<Int> = listOf(
    0xFFFFF176.toInt(), // yellow
    0xFFA5D6A7.toInt(), // green
    0xFFF8BBD0.toInt(), // pink
    0xFFB3E5FC.toInt()  // blue
)

/** Formatting for one character. Defaults mean "plain". */
data class Attrs(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val sizeSp: Int = 0,        // 0 = default size
    val highlight: Int = 0,     // 0 = none, otherwise ARGB colour
    val script: Int = 0,        // 0 normal, 1 superscript, 2 subscript
    val font: String = ""       // "" default, "serif", "mono", or a custom font id
) {
    companion object {
        val PLAIN = Attrs()
    }
}

/** Text with a formatting value for every UTF-16 character. */
data class RichText(val text: String, val attrs: List<Attrs>) {
    init {
        require(text.length == attrs.size) { "attrs must match text length" }
    }

    fun sub(from: Int, to: Int = text.length): RichText =
        RichText(text.substring(from, to), attrs.subList(from, to).toList())

    operator fun plus(other: RichText): RichText =
        RichText(text + other.text, attrs + other.attrs)

    companion object {
        fun plain(text: String) = RichText(text, List(text.length) { Attrs.PLAIN })
    }
}

enum class PaperSize(val label: String, val width: Int, val height: Int) {
    A4("A4", 595, 842),
    A5("A5", 420, 595),
    LETTER("Letter", 612, 792)
}

enum class ParaAlign(val label: String) {
    LEFT("বাম"),
    CENTER("মাঝে"),
    RIGHT("ডানে")
}

data class DocFile(
    val id: String,
    val title: String,
    val paper: PaperSize,
    val align: ParaAlign,
    val pages: List<RichText>,
    val updated: Long
)

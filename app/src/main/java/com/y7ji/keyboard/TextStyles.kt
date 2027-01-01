package com.y7ji.keyboard

object TextStyles {
    data class Style(val title: String, val transform: (String) -> String)

    val styles = listOf(
        Style("عريض", ::bold),
        Style("مائل", ::italic),
        Style("مزدوج", ::doubleStruck),
        Style("ثابت", ::monospace),
        Style("كامل", ::fullWidth),
        Style("دائري", ::circled),
        Style("تسطير", ::underline),
        Style("شطب", ::strikethrough),
        Style("❀ ❀") { "❀ $it ❀" },
        Style("♡ ♡") { "♡ $it ♡" },
        Style("• •") { "• $it •" },
        Style("『 』") { "『$it』" },
        Style("꧁ ꧂") { "꧁ $it ꧂" },
        Style("༺ ༻") { "༺ $it ༻" },
        Style("𓆩 𓆪") { "𓆩 $it 𓆪" },
        Style("【 】") { "【$it】" },
        Style("〘 〙") { "〘$it〙" },
    )

    private fun mapLatin(
        text: String,
        upperBase: Int,
        lowerBase: Int,
        digitBase: Int? = null,
        exceptions: Map<Int, Int> = emptyMap(),
    ): String =
        buildString {
            var offset = 0
            while (offset < text.length) {
                val code = Character.codePointAt(text, offset)
                val mapped = exceptions[code] ?: when (code) {
                    in 65..90 -> upperBase + code - 65
                    in 97..122 -> lowerBase + code - 97
                    in 48..57 -> digitBase?.let { it + code - 48 } ?: code
                    else -> code
                }
                appendCodePoint(mapped)
                offset += Character.charCount(code)
            }
        }

    fun bold(text: String): String = mapLatin(text, 0x1D400, 0x1D41A, 0x1D7CE)

    fun italic(text: String): String =
        mapLatin(text, 0x1D434, 0x1D44E, exceptions = mapOf('h'.code to 0x210E))

    fun doubleStruck(text: String): String = mapLatin(
        text,
        0x1D538,
        0x1D552,
        0x1D7D8,
        mapOf(
            'C'.code to 0x2102,
            'H'.code to 0x210D,
            'N'.code to 0x2115,
            'P'.code to 0x2119,
            'Q'.code to 0x211A,
            'R'.code to 0x211D,
            'Z'.code to 0x2124,
        ),
    )

    fun monospace(text: String): String = mapLatin(text, 0x1D670, 0x1D68A, 0x1D7F6)

    fun circled(text: String): String = buildString {
        var offset = 0
        while (offset < text.length) {
            val code = Character.codePointAt(text, offset)
            val mapped = when (code) {
                in 65..90 -> 0x24B6 + code - 65
                in 97..122 -> 0x24D0 + code - 97
                in 49..57 -> 0x2460 + code - 49
                48 -> 0x24EA
                else -> code
            }
            appendCodePoint(mapped)
            offset += Character.charCount(code)
        }
    }

    fun underline(text: String): String = addCombiningMark(text, '\u0332')

    fun strikethrough(text: String): String = addCombiningMark(text, '\u0336')

    private fun addCombiningMark(text: String, mark: Char): String = buildString {
        var offset = 0
        while (offset < text.length) {
            val code = Character.codePointAt(text, offset)
            appendCodePoint(code)
            if (!Character.isWhitespace(code)) append(mark)
            offset += Character.charCount(code)
        }
    }

    fun fullWidth(text: String): String = buildString {
        var offset = 0
        while (offset < text.length) {
            val code = Character.codePointAt(text, offset)
            when (code) {
                32 -> append('\u3000')
                in 33..126 -> appendCodePoint(code + 0xFEE0)
                else -> appendCodePoint(code)
            }
            offset += Character.charCount(code)
        }
    }
}

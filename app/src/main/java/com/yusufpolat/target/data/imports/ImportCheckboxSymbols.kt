package com.yusufpolat.target.data.imports

/**
 * E-tablo dışa aktarımlarında geçen onay kutusu ve bitişik [ ] varyantlarını
 * [PlanTaskCellSplitter] ile uyumlu forma çevirir.
 */
internal object ImportCheckboxSymbols {

    private val gluedCheckbox = Regex("""(?<=\S)\[\s*\](?=\S)""")

    fun normalizeCheckboxes(text: String): String {
        var out = text
            .replace("☐", "[ ]")
            .replace("☑", "[x]")
            .replace("☒", "[x]")
            .replace("□", "[ ]")
            .replace("▢", "[ ]")
            .replace("■", "[x]")
            .replace("●", "[ ]")
            .replace("○", "[ ]")

        out = out.replace(Regex("""\(\s*\)"""), "[ ]")
        out = out.replace(Regex("""\u25A1|\u25A0|\u2610|\u2611|\u2612""")) { match ->
            when (match.value) {
                "\u2611", "\u2612", "\u25A0" -> "[x]"
                else -> "[ ]"
            }
        }

        out = gluedCheckbox.replace(out, " [ ] ")
        out = out.replace(Regex("""(?<!\[)\[\s*\](?!\])"""), "[ ]")
        out = out.replace(Regex("""\[\s*\](?=\d)"""), "[ ] ")
        out = out.replace(Regex("""(\S)\[\s*\]"""), "$1 [ ]")

        return out
    }
}

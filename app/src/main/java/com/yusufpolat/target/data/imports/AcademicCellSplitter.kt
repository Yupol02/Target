package com.yusufpolat.target.data.imports

/**
 * PDF birleşik akademik metnini sütunlara böler.
 * Android Regex: değişken uzunluklu lookbehind desteklenmez — manuel tarama kullanılır.
 */
internal object AcademicCellSplitter {

    fun split(academic: String): List<String> {
        if (academic.isBlank()) return emptyList()

        val byGap = academic.split(Regex("""\s{2,}"""))
            .map { it.trim() }
            .filter { it.length >= 2 }
        if (byGap.size >= 2) return byGap.take(3)

        val byTitle = splitBeforeCapitalLetters(academic)
        if (byTitle.size >= 2) return byTitle.take(3)

        val byWordBoundary = splitAfterLowercaseWord(academic)
        if (byWordBoundary.size >= 2) return byWordBoundary.take(3)

        return listOf(academic.trim()).filter { it.length >= 2 }
    }

    /** "Lin. Regresyon Ödevi Sınıflandırmaya Giriş" → başlık harfine göre böl. */
    private fun splitBeforeCapitalLetters(text: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            if (index > 0 && isTitleStart(text, index)) {
                val chunk = current.toString().trim()
                if (chunk.length >= 3 && !chunk.startsWith("[")) parts += chunk
                current.clear()
            }
            current.append(ch)
            index++
        }
        val tail = current.toString().trim()
        if (tail.length >= 3 && !tail.startsWith("[")) parts += tail
        return parts
    }

    private fun isTitleStart(text: String, index: Int): Boolean {
        if (!text[index - 1].isWhitespace()) return false
        if (!isTurkishUppercase(text[index])) return false
        // "Lin. Regresyon" — kısaltmadan sonra bölme
        var probe = index - 2
        while (probe >= 0 && text[probe].isWhitespace()) probe--
        if (probe >= 0 && text[probe] == '.') return false
        return true
    }

    /** Küçük harfli kelime bitişinden sonra boşluk + büyük harf. */
    private fun splitAfterLowercaseWord(text: String): List<String> {
        val parts = mutableListOf<String>()
        var start = 0
        var index = 1
        while (index < text.length) {
            if (text[index] == ' ' && index + 1 < text.length && isTurkishUppercase(text[index + 1])) {
                val lowerRun = countTrailingLowercaseLetters(text, index - 1)
                if (lowerRun >= 2) {
                    val chunk = text.substring(start, index).trim()
                    if (chunk.length >= 3) parts += chunk
                    start = index + 1
                    index = start
                    continue
                }
            }
            index++
        }
        val tail = text.substring(start).trim()
        if (tail.length >= 3) parts += tail
        return parts
    }

    private fun countTrailingLowercaseLetters(text: String, fromIndex: Int): Int {
        var count = 0
        var index = fromIndex
        while (index >= 0) {
            val ch = text[index]
            if (ch.isWhitespace()) break
            if (isTurkishLowercase(ch)) {
                count++
            } else {
                break
            }
            index--
        }
        return count
    }

    private fun isTurkishUppercase(ch: Char): Boolean =
        ch.isUpperCase() || ch in setOf('Ç', 'Ğ', 'İ', 'Ö', 'Ş', 'Ü')

    private fun isTurkishLowercase(ch: Char): Boolean =
        ch.isLowerCase() || ch in setOf('ç', 'ğ', 'ı', 'ö', 'ş', 'ü')
}

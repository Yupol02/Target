package com.yusufpolat.target.data.imports

/**
 * E-tablo / PDF hücresindeki birden fazla görevi ayırır.
 * Örn: "[ ] 05:30 Kalkış[ ] Yüz Yıkama" → iki ayrı görev.
 */
internal object PlanTaskCellSplitter {

    private val checkboxMarker = Regex("""\[\s*[xX ]?\s*\]""")

    fun split(cellText: String): List<String> {
        val trimmed = cellText.trim()
        if (trimmed.isEmpty()) return emptyList()

        if ('|' in trimmed && checkboxMarker.containsMatchIn(trimmed)) {
            return trimmed
                .split('|')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .flatMap { split(it) }
                .distinct()
        }

        val fromNewlines = trimmed
            .split(Regex("""\r?\n+"""))
            .map { it.trim() }
            .filter { it.length >= 2 }

        if (fromNewlines.size > 1) {
            return fromNewlines.flatMap { split(it) }.distinct()
        }

        if (checkboxMarker.containsMatchIn(trimmed)) {
            return checkboxMarker
                .split(trimmed)
                .map { it.trim() }
                .filter { it.length >= 2 }
        }

        val single = trimmed
            .removePrefix("[ ]")
            .removePrefix("[x]")
            .removePrefix("[X]")
            .trim()

        return if (single.length >= 2) listOf(single) else emptyList()
    }
}

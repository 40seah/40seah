package app.fortyseah.engine.place

/**
 * Turns a place name or a typed query into the form the city list is searched by. The list's build script and
 * the app both use this one function, so a name and a query match whenever they normalize the same.
 */
object SearchKey {
    /**
     * Drops accents, Hebrew points, apostrophes, quotes, geresh and gershayim, and doubled letters; other punctuation
     * runs become one space: "Coeur d'Alene" → "coeur dalene", "Ma‘ale Adummim" → "male adumim", "ת״א" → "תא".
     */
    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        var pendingSpace = false
        for (c in text.lowercase()) {
            when {
                c.category == CharCategory.NON_SPACING_MARK || c in DROPPED -> {}

                // Transliterations double letters at will: "Illit" and "Ilit", "Adummim" and "Adumim".
                c.isLetter() && !pendingSpace && out.lastOrNull() == c -> {}

                c.isLetterOrDigit() -> {
                    if (pendingSpace && out.isNotEmpty()) out.append(' ')
                    pendingSpace = false
                    out.append(c)
                }

                else -> {
                    pendingSpace = true
                }
            }
        }
        return out.toString()
    }

    private const val DROPPED = "'’‘`\"“”׳״"
}

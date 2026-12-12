package app.fortyseah.engine.place

/**
 * Turns a place name or a typed query into the form the city list is searched by. The list's build script and
 * the app both use this one function, so a name and a query match whenever they normalize the same.
 */
object SearchKey {
    /**
     * Lowercase; drop accents written as separate marks (Hebrew vowel points included) and apostrophes, quotes
     * and Hebrew geresh and gershayim; turn every other run of punctuation or space into one space.
     * "Coeur d'Alene" gives "coeur dalene", "Wilkes-Barre" gives "wilkes barre", "ת״א" gives "תא".
     */
    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        var pendingSpace = false
        for (c in text.lowercase()) {
            when {
                c.category == CharCategory.NON_SPACING_MARK || c in DROPPED -> {}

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

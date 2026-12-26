package app.fortyseah.ui.model

import app.fortyseah.engine.place.SearchKey

/**
 * What [query] finds among [all], best first: a [name] that starts with it, then one with every word typed somewhere in
 * it, then one whose other [words] make up for what the name lacks. Null when there is nothing to look for.
 */
fun <T> find(
    query: String,
    all: List<T>,
    name: (T) -> String,
    words: (T) -> String,
): List<T>? {
    val typed = SearchKey.normalize(query).ifEmpty { return null }
    val parts = typed.split(' ')

    fun rank(item: T): Int? {
        val own = SearchKey.normalize(name(item))
        // Not shown, so one is found only from its start: "pin" is not to find "opinion".
        val others = " " + SearchKey.normalize(words(item))
        return when {
            own.startsWith(typed) -> 0
            parts.all { it in own } -> 1
            parts.all { it in own || " $it" in others } -> 2
            else -> null
        }
    }
    return all.mapNotNull { item -> rank(item)?.let { it to item } }.sortedBy { it.first }.map { it.second }
}

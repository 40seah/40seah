package app.fortyseah.shell

import androidx.compose.runtime.mutableStateListOf

/** What is open in an app, in the order it opened: its root always, the page on screen last (ADR 0065). */
class BackStack<P : Any>(
    root: P,
) {
    private val opened = mutableStateListOf(root)

    val pages: List<P> get() = opened

    /** Opens [page] on top; one already open, such as a rule from its own source, is gone back to instead. */
    fun push(page: P) {
        val open = opened.indexOf(page)
        if (open >= 0) opened.removeRange(open + 1, opened.size) else opened += page
    }

    /** Closes [page] wherever it is, and nothing over it. The root stays. */
    fun close(page: P) {
        val open = opened.indexOf(page)
        if (open > 0) opened.removeAt(open)
    }

    /** Closes [page] if it is on top: what ends once its page is left, or while it slides away, closes no other. */
    fun closeOnTop(page: P) {
        if (opened.lastIndex > 0 && opened.last() == page) opened.removeAt(opened.lastIndex)
    }

    /** Leaves only the root, and [over] it if given. */
    fun backToRoot(over: P?) {
        opened.removeRange(1, opened.size)
        if (over != null) opened += over
    }
}

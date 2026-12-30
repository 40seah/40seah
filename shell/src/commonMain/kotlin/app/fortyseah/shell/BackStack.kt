package app.fortyseah.shell

import androidx.compose.runtime.mutableStateListOf

/** What is open in an app, in the order it opened: its root always, the page on screen last (ADR 0065). */
class BackStack<P : Any>(
    root: P,
) {
    private val opened = mutableStateListOf(root)

    val pages: List<P> get() = opened

    /** The page of type [T] on top of the others of it, such as the tab under whatever is open over it. */
    inline fun <reified T : P> last(): T = pages.filterIsInstance<T>().last()

    /** Opens [page] on top; one already open is gone back to instead. */
    fun push(page: P) {
        val open = opened.indexOf(page)
        if (open >= 0) opened.removeRange(open + 1, opened.size) else opened += page
    }

    /** Leaves only [page], the new root: nothing that was open is gone back to. */
    fun startOver(page: P) {
        opened += page
        opened.removeRange(0, opened.lastIndex)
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

    /** Leaves only the root with [page] on it, or the root alone when [page] is the root. */
    fun backToRoot(page: P) {
        opened.removeRange(1, opened.size)
        push(page)
    }
}

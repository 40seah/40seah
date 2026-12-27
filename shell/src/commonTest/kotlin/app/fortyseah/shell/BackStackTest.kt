package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertEquals

/** What is open, as pages open and close. */
class BackStackTest {
    private val stack = BackStack("root").apply { listOf("a", "b", "c").forEach(::push) }

    @Test
    fun aPageAlreadyOpenIsGoneBackToAndNotOpenedTwice() {
        stack.push("a")
        assertEquals(listOf("root", "a"), stack.pages)
    }

    @Test
    fun closingAPageLeavesWhatIsOverIt() {
        stack.close("b")
        assertEquals(listOf("root", "a", "c"), stack.pages)
    }

    @Test
    fun onlyThePageOnTopClosesOnTop() {
        stack.closeOnTop("b")
        assertEquals(listOf("root", "a", "b", "c"), stack.pages)
        stack.closeOnTop("c")
        assertEquals(listOf("root", "a", "b"), stack.pages)
    }

    @Test
    fun theRootNeverCloses() {
        stack.backToRoot("root")
        stack.close("root")
        stack.closeOnTop("root")
        assertEquals(listOf("root"), stack.pages)
    }

    @Test
    fun backToTheRootLeavesItAloneOrWithOnePageOverIt() {
        stack.backToRoot("d")
        assertEquals(listOf("root", "d"), stack.pages)
        stack.backToRoot("root")
        assertEquals(listOf("root"), stack.pages, "the root is not opened over itself")
    }
}

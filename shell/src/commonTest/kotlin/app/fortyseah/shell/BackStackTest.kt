package app.fortyseah.shell

import kotlin.test.Test
import kotlin.test.assertContentEquals

/** What is open, as pages open and close. By their content: on the iPhone a Compose list equals only itself. */
class BackStackTest {
    private val stack = BackStack("root").apply { listOf("a", "b", "c").forEach(::push) }

    @Test
    fun aPageAlreadyOpenIsGoneBackToAndNotOpenedTwice() {
        stack.push("a")
        assertContentEquals(listOf("root", "a"), stack.pages)
    }

    @Test
    fun closingAPageLeavesWhatIsOverIt() {
        stack.close("b")
        assertContentEquals(listOf("root", "a", "c"), stack.pages)
    }

    @Test
    fun onlyThePageOnTopClosesOnTop() {
        stack.closeOnTop("b")
        assertContentEquals(listOf("root", "a", "b", "c"), stack.pages)
        stack.closeOnTop("c")
        assertContentEquals(listOf("root", "a", "b"), stack.pages)
    }

    @Test
    fun theRootNeverCloses() {
        stack.backToRoot("root")
        stack.close("root")
        stack.closeOnTop("root")
        assertContentEquals(listOf("root"), stack.pages)
    }

    @Test
    fun backToTheRootLeavesItAloneOrWithOnePageOverIt() {
        stack.backToRoot("d")
        assertContentEquals(listOf("root", "d"), stack.pages)
        stack.backToRoot("root")
        assertContentEquals(listOf("root"), stack.pages, "the root is not opened over itself")
    }

    @Test
    fun startingOverLeavesOnePageEvenWhenItWasOpen() {
        stack.startOver("b")
        assertContentEquals(listOf("b"), stack.pages)
    }
}

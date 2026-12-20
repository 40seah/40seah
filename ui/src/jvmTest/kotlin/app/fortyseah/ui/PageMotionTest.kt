package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pages slide as Navigation 3 has them, tabs switch at once, and nothing moves when the phone asks for less. */
class PageMotionTest {
    private val pages =
        listOf(Page.Home(Tab.Today), Page.Setting(Card(CardKind.MINHAG)), Page.Entry) +
            listOf(Page.ShailahList, Page.BedikahWeek)

    @Test
    fun onlyTabsSwitchAtOnceUnlessThePhoneAsksForLessMotion() {
        assertEquals(
            listOf(AT_ONCE) + List(pages.size - 1) { emptyMap() },
            pages.map { motionOf(it, lessMotion = false) },
        )
        assertEquals(List(pages.size) { AT_ONCE }, pages.map { motionOf(it, lessMotion = true) })
    }
}

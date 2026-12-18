package app.fortyseah.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pages slide as Navigation 3 has them, tabs switch at once, and nothing moves when the phone asks for less. */
class PageMotionTest {
    private val pages =
        listOf(Page.Home(Tab.Today), Page.Setting(Card(CardKind.MINHAG)), Page.Entry, Page.Answer) +
            listOf(Page.ShailahList, Page.BedikahWeek)

    @Test
    fun onlyTabsSwitchAtOnceUnlessThePhoneAsksForLessMotion() {
        assertEquals(listOf(AT_ONCE) + List(5) { emptyMap() }, pages.map { motionOf(it, lessMotion = false) })
        assertEquals(List(6) { AT_ONCE }, pages.map { motionOf(it, lessMotion = true) })
    }
}

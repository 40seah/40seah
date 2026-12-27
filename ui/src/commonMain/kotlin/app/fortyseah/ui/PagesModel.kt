package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.engine.facts.Today
import app.fortyseah.engine.rules.Entry
import kotlinx.datetime.LocalDate

/** The app's back stack: which tab and pages are open, and what opens and closes them (ADR 0065). */
class PagesModel(
    /** Closes the entry screen, whose page is here exactly while it holds a draft. */
    private val cancelEntry: () -> Unit,
) {
    /** What is open, in the order it opened: Today at the root, the page on screen last (ADR 0065). */
    private val opened = mutableStateListOf<Page>(Page.Home(Tab.Today))
    val stack: List<Page> get() = opened

    /** The tab under whatever is open over it. */
    val tab: Tab get() = opened.filterIsInstance<Page.Home>().last().tab

    /** The day whose card is open on the Calendar tab, if any. */
    var calendarDay: LocalDate? by mutableStateOf(null)

    /** The calendar was opened from a line on the Today screen, so Back goes back to Today. */
    private var fromToday: Boolean by mutableStateOf(false)

    /** The user picked [tab] in the app's frame. */
    fun selectTab(tab: Tab) {
        DebugLog.note("tab $tab")
        show(tab)
        fromToday = false
    }

    /** Opens [date]'s card on the Calendar tab, from the Today screen; Back, or closing the card, returns to Today. */
    fun showDay(date: LocalDate) {
        show(Tab.Calendar)
        calendarDay = date
        fromToday = true
    }

    /** [tab] over Today, the root, with nothing over it: a draft still open, as its page slides in, is cancelled. */
    private fun show(tab: Tab) {
        cancelEntry()
        opened.removeRange(1, opened.size)
        if (tab != Tab.Today) opened += Page.Home(tab)
    }

    /** Opens [page] on top; one already open, such as a rule from its own source, is gone back to instead. */
    internal fun push(page: Page) {
        val open = opened.indexOf(page)
        if (open >= 0) opened.removeRange(open + 1, opened.size) else opened += page
    }

    /** Back: closes the page on top as its own Back or Close button does; another tab goes to Today. */
    fun back() {
        when (val top = opened.last()) {
            Page.Entry -> cancelEntry()
            Page.ShailahList -> closeShailahList()
            Page.BedikahWeek -> closeBedikahWeek()
            is Page.Setting -> closeCard(top.card)
            is Page.Home -> if (top.tab != Tab.Today) selectTab(Tab.Today)
        }
    }

    /** The day card was closed: back to Today if it was opened from there, otherwise the calendar stays. */
    fun closeDay() {
        calendarDay = null
        if (fromToday) selectTab(Tab.Today)
    }

    /** Opens [card] on top, or goes back to it when it is already open ([push]). */
    fun open(card: Card) {
        DebugLog.note("card ${card.kind} ${card.key.orEmpty()}")
        push(Page.Setting(card))
    }

    /** Closes [card] if it is on top: what ends once its page is left, or while it slides away, closes no other. */
    fun closeCard(card: Card) {
        if (opened.last() == Page.Setting(card)) opened.removeAt(opened.lastIndex)
    }

    fun openBedikahWeek() = push(Page.BedikahWeek)

    fun closeBedikahWeek() = close(Page.BedikahWeek)

    /** Opens the open-shailos list, from Today's line, however many are open. */
    fun openShailahList() = push(Page.ShailahList)

    fun closeShailahList() = close(Page.ShailahList)

    /** Closes [page] wherever it is, and nothing over it. */
    internal fun close(page: Page) {
        opened -= page
    }
}

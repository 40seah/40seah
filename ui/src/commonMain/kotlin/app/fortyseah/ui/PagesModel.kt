package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.shell.BackStack
import kotlinx.datetime.LocalDate

/** The app's back stack: which tab and pages are open, and what opens and closes them (ADR 0065). */
@OptIn(ModelWorkings::class)
class PagesModel internal constructor(
    /** Closes the entry screen, whose page is here exactly while it holds a draft. */
    private val cancelEntry: () -> Unit,
) {
    /** What is open, in the order it opened: Today at the root, the page on screen last (ADR 0065). */
    @ModelWorkings
    internal val opened = BackStack<Page>(Page.Home(Tab.Today))
    val stack: List<Page> get() = opened.pages

    /** The tab under whatever is open over it. */
    val tab: Tab get() = stack.filterIsInstance<Page.Home>().last().tab

    /**
     * Whether nothing is open over [of]. A window of its own, such as a sheet, is over the whole app, so the tab draws
     * it only then.
     */
    fun nothingOver(of: Tab): Boolean = stack.last() == Page.Home(of)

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
        opened.backToRoot(Page.Home(tab))
    }

    /** Back: closes the page on top as its own Back or Close button does; another tab goes to Today. */
    fun back() {
        when (val top = stack.last()) {
            Page.Entry -> cancelEntry()
            Page.ShailahList, Page.BedikahWeek -> opened.close(top)
            is Page.Setting -> closeCard(top.card)
            is Page.Home -> if (top.tab != Tab.Today) selectTab(Tab.Today)
        }
    }

    /** The day card was closed: back to Today if it was opened from there, otherwise the calendar stays. */
    fun closeDay() {
        calendarDay = null
        if (fromToday) selectTab(Tab.Today)
    }

    /** Opens [card] on top, or goes back to one already open, such as a rule from its own source ([BackStack.push]). */
    fun open(card: Card) {
        DebugLog.note("card $card")
        opened.push(Page.Setting(card))
    }

    /** Closes [card] if it is on top, and no other ([BackStack.closeOnTop]). */
    fun closeCard(card: Card) {
        opened.closeOnTop(Page.Setting(card))
    }

    fun openBedikahWeek() = opened.push(Page.BedikahWeek)

    fun closeBedikahWeek() = opened.close(Page.BedikahWeek)

    /** Opens the open-shailos list, from Today's line, however many are open. */
    fun openShailahList() = opened.push(Page.ShailahList)

    fun closeShailahList() = opened.close(Page.ShailahList)
}

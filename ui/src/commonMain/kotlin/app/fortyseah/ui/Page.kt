package app.fortyseah.ui

/** A page on the app's back stack ([AppModel.pages]), Today at its root (ADR 0065). */
sealed interface Page {
    /** One of the four tabs, drawn in the app's frame. */
    data class Home(
        val tab: Tab,
    ) : Page

    /** A setting card, over the tab it was opened from. */
    data class Setting(
        val card: Card,
    ) : Page

    /** The entry screen, while [AppModel.entry] holds a draft. */
    data object Entry : Page

    /** The shailah card, while [AppModel.answer] holds a draft. */
    data object Answer : Page

    /** The open-shailos list. */
    data object ShailahList : Page

    /** The week sheet of bedikos. */
    data object BedikahWeek : Page
}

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

    /** The shailahs still waiting for an answer, each opening its card. */
    data object ShailahList : Page

    /** The seven days so far, each with its bedikos, opened from Today. */
    data object BedikahWeek : Page
}

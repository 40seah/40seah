package app.fortyseah.engine.facts

import kotlinx.datetime.LocalDate

/** What the app has to ask about when a new entry happened, made at the snapshot's moment. */
sealed interface WhenWasIt {
    /** Nothing: the day, and the time where there is one, are known. */
    data object Known : WhenWasIt

    /** One of these days, or for a mikvah nights, oldest first. [today] is the day in progress, once it is one of them. */
    data class Days(
        val dates: List<LocalDate>,
        val today: LocalDate? = null,
    ) : WhenWasIt

    /** Now, or earlier in the days gone by. */
    data object NowOrEarlier : WhenWasIt

    /** On [date], at a time only she knows. */
    data class TimeOf(
        val date: LocalDate,
    ) : WhenWasIt
}

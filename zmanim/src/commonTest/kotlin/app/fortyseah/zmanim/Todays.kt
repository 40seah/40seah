package app.fortyseah.zmanim

import kotlin.test.assertIs

/** By the Gra's times, with nothing on Today changed and no card seen. */
internal val startingChoices =
    TodayChoices(
        ZmanimPreset.GRA.chosen,
        ChanukahLighting.NIGHTFALL,
        StartingToday.MAY_LEAD,
        StartingToday.TILES,
        seen = emptySet(),
    )

/** What the card that leads is about. */
internal val Today.leads: Matter get() = cards[leader].matter

/** What the card of an [M] tells. */
internal inline fun <reified M : Matter> Today.card(): M = assertIs<M>(cards.first { it.matter is M }.matter)

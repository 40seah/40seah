package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.Today
import kotlinx.datetime.LocalDate

/** Where he left Today's banner: on which [card], of which [day], and which one led then, each by its `coming`. */
internal data class BannerPlace(
    val card: String,
    val day: LocalDate,
    val leader: String,
)

/** His place once he is on the card at [page]. */
internal fun Today.placeAt(page: Int) = BannerPlace(cards[page].coming, day.date, cards[leader].coming)

/**
 * Which of the cards the banner is on: the one he [left] it on. It is the one that leads when he has no place yet, on a
 * new day, once his card is over, and when another has taken the lead.
 */
internal fun Today.pageFrom(left: BannerPlace?): Int {
    val his = cards.indexOfFirst { it.coming == left?.card }
    if (left == null || his < 0 || left.day != day.date) return leader
    val leads = cards[leader]
    // The next zman leads only where nothing else does, so it takes him from no card but the one that led.
    val stays = leads.coming == left.leader || (leads.matter is NextZman && left.card != left.leader)
    return if (stays) his else leader
}

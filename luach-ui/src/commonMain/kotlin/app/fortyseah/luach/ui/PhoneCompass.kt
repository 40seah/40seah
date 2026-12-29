package app.fortyseah.luach.ui

import app.fortyseah.places.Place
import kotlinx.coroutines.flow.Flow

/** Which way one looks who holds the phone, flat or up in front of him: [degrees] from true north, clockwise. */
data class Heading(
    val degrees: Float,
    /** The phone says its compass is disturbed or not yet set. */
    val isRough: Boolean,
)

/** The phone's own compass. */
interface PhoneCompass {
    /** Which way the phone points as it turns, at [place]. It is read only while the flow is collected. */
    fun headings(place: Place): Flow<Heading>
}

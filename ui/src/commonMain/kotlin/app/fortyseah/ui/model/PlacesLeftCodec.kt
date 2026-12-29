package app.fortyseah.ui.model

import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.store.StoredPlace
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.PairSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.time.Instant

/** The stored row of [PhoneValue.PLACES_LEFT]: when she left each place, in epoch milliseconds, and the place. */
internal object PlacesLeftCodec {
    private val row = ListSerializer(PairSerializer(Long.serializer(), StoredPlace.serializer()))

    fun encode(left: List<PlaceLeft>): JsonElement =
        Json.encodeToJsonElement(row, left.map { it.at.toEpochMilliseconds() to StoredPlace(it.place) })

    fun decode(json: JsonElement): List<PlaceLeft> =
        Json.decodeFromJsonElement(row, json).map { (at, place) ->
            PlaceLeft(place.toPlace(), Instant.fromEpochMilliseconds(at))
        }
}

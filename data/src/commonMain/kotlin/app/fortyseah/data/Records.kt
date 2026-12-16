package app.fortyseah.data

import app.fortyseah.engine.place.Place
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The sync format; field names are column names. Changing a field's meaning or removing a required one raises
 * [LocalStore.SYNC_FORMAT_VERSION]; an optional field does not.
 */
@Serializable
data class EntryRecord(
    val id: String,
    val type: String,
    @SerialName("effective_epoch") val effectiveEpoch: Long,
    val lat: Double,
    val lng: Double,
    @SerialName("place_label") val placeLabel: String? = null,
    @SerialName("tz_id") val tzId: String,
    @SerialName("created_epoch") val createdEpoch: Long,
    @SerialName("updated_epoch") val updatedEpoch: Long,
    val hlc: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("author_role") val authorRole: String,
    val payload: JsonObject = JsonObject(emptyMap()),
    val deleted: Boolean = false,
) {
    val place: Place get() = Place(lat, lng, tzId, placeLabel)

    fun withPlace(place: Place): EntryRecord =
        copy(lat = place.latitude, lng = place.longitude, placeLabel = place.label, tzId = place.tzId)
}

/** A shared setting as it travels in a change record. Per-phone settings are never written as records. */
@Serializable
data class SettingRecord(
    val key: String,
    val value: JsonElement,
    val scope: String,
    val hlc: String,
    @SerialName("device_id") val deviceId: String,
    val deleted: Boolean = false,
)

/** One line of the change log: which row changed, when, on which phone, and the row's contents afterward. */
data class ChangeRecord(
    val table: String,
    val rowId: String,
    val hlc: Hlc,
    val deviceId: String,
    val contents: String,
) {
    val version: Version get() = Version(hlc, deviceId)

    companion object {
        const val ENTRIES = "entries"
        const val SETTINGS = "settings"
    }
}

internal val recordJson =
    Json {
        // A newer app may add optional fields; an older one keeps working.
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

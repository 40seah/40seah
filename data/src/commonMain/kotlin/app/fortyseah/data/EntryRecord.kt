package app.fortyseah.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** An entry as it travels in a change record, in the format `Store.SYNC_FORMAT_VERSION` counts; as its columns are. */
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
)

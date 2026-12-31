package app.fortyseah.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * A shared setting as it travels in a change record, in the format [Store.SYNC_FORMAT_VERSION] counts; field names are
 * column names. Per-phone settings are never written as records.
 */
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

@StoreParts
val recordJson =
    Json {
        // So that a row never fails to open. A field it does not know is lost when the row is saved again, so a new one
        // raises SYNC_FORMAT_VERSION.
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

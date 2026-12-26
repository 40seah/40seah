package app.fortyseah.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * A shared setting as it travels in a change record; field names are column names. Per-phone settings are never
 * written as records. Changing a field's meaning or removing a required one raises [Store.SYNC_FORMAT_VERSION].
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
        // A newer app may add optional fields; an older one keeps working.
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

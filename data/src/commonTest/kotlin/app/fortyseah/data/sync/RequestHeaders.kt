package app.fortyseah.data.sync

import kotlin.test.assertEquals

/**
 * The [headers] of a request about the box [name] say nothing of the phone, its app or its user. They are by their names
 * in small letters, and [own] are the ones that only this platform or this request adds.
 */
internal fun assertHeadersSayNothing(
    headers: Map<String, String>,
    name: String,
    vararg own: String,
) {
    val fixed =
        mapOf(
            "user-agent" to "LdhUFrWBcyD5ziwHyNGf",
            "accept-language" to "en",
            "accept-encoding" to "identity",
            "sync-box-key" to name,
        )
    assertEquals(fixed, headers.filterKeys { it in fixed })
    val others = setOf("host", "connection", "accept", "if-none-match") + own
    assertEquals(emptySet(), headers.keys - fixed.keys - others)
}

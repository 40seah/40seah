package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Two phones, and a phone after an update, compare [Engine.RULES_NUMBER] to tell that answers may differ, so it must
 * go up with every answer that changes: engine/AGENTS.md says when.
 */
class RulesNumberTest {
    /** Each preset and golden fixture, with a digest of the answers it holds. */
    private val digests =
        PresetId.entries.associate { id ->
            val preset = Presets.of(id)
            val rules = SettingsCodec.encode(preset).map { (key, value) -> "$key=$value" }
            "preset/${id.key}" to sha256((rules.sorted() + "${preset.time}").joinToString("\n"))
        } +
            goldenFixtures().associate { file ->
                val fixture = Json.parseToJsonElement(file.readText()).jsonObject
                "fixture/${file.nameWithoutExtension}" to sha256(JsonObject(fixture - "notes").toString())
            }

    /** The number each last changed at and its digest then, by name. */
    private val written =
        checkNotNull(javaClass.getResource("/rules-number.txt"))
            .readText()
            .trimEnd()
            .lines()
            .map { it.split(' ') }
            .associate { (name, number, digest) -> name to (number.toInt() to digest) }

    @Test
    fun theNumberGoesUpWhenAnAnswerChanges() {
        val highest = written.values.maxOf { (number) -> number }
        val raised = maxOf(Engine.RULES_NUMBER, highest + 1)
        val raise = "Raise Engine.RULES_NUMBER to $raised, unless this change already raised it, and write:"
        val wrong =
            digests.mapNotNull { (name, digest) ->
                when (written[name]?.second) {
                    digest -> null
                    null -> "$name is new. Write:\n$name ${Engine.RULES_NUMBER} $digest"
                    else -> "$name changed. $raise\n$name $raised $digest"
                }
            } + (written.keys - digests.keys).map { "$it is gone. Delete its line." }
        assertTrue(wrong.isEmpty(), "engine/src/jvmTest/resources/rules-number.txt\n" + wrong.joinToString("\n"))
        assertEquals(Engine.RULES_NUMBER, highest, "Engine.RULES_NUMBER is the highest number in rules-number.txt")
    }

    private fun sha256(text: String) =
        MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray()).toHexString()
}

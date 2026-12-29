package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import app.fortyseah.places.Place
import app.fortyseah.testing.at
import app.fortyseah.testing.kinds
import app.fortyseah.testing.mikvahNightDate
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** The golden fixtures' files, by name. */
internal fun goldenFixtures(): List<File> {
    val dir = File(checkNotNull(Engine::class.java.getResource("/fixtures")) { "No fixtures directory" }.toURI())
    return dir.listFiles { f -> f.extension == "json" }!!.sortedBy { it.name }
}

/**
 * Runs every history in `resources/fixtures`: entries in, expected cycles, onahs and flags out. The format is in
 * `resources/fixtures/README.md`. Patterns a rav signed off on go here, with dates and place changed.
 */
class GoldenFixtureTest {
    @Test
    fun everyFixturePasses() {
        val files = goldenFixtures()
        assertTrue(files.isNotEmpty())
        val failures =
            files.mapNotNull { file ->
                runCatching { check(file) }.exceptionOrNull()?.let { "${file.name}: ${it.message}" }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n\n"))
    }

    private fun check(file: File) {
        val json = Json.parseToJsonElement(file.readText()).jsonObject
        val p = json.getValue("place").jsonObject
        val place = Place(p.num("lat"), p.num("lng"), p.str("tz"), label = p["label"]?.jsonPrimitive?.content)
        val settings =
            json["settings"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }?.let { SettingsCodec.decode(it) }
                ?: Presets.of(PresetId.CHASSIDISH)
        val entries =
            json.getValue("entries").jsonArray.mapIndexed { i, e ->
                val o = e.jsonObject
                Entry(
                    id = o["id"]?.jsonPrimitive?.content ?: "${i + 1}",
                    type = EntryType.valueOf(o.str("type").uppercase()),
                    at = place.at(o.str("at")),
                    place = place,
                    outcome = ShailahOutcome.valueOf((o["outcome"]?.jsonPrimitive?.content ?: "pending").uppercase()),
                    countsForVestos = o["countsForVestos"]?.jsonPrimitive?.boolean ?: true,
                    countsForKavua = o["countsForKavua"]?.jsonPrimitive?.boolean ?: true,
                    aboutBedikah = o["aboutBedikah"]?.jsonPrimitive?.boolean ?: false,
                    aboutSpotting = o["aboutSpotting"]?.jsonPrimitive?.boolean ?: false,
                )
            }
        val decisions =
            json["kavuaDecisions"]
                ?.jsonArray
                ?.map { d ->
                    val o = d.jsonObject
                    KavuaDecision(
                        o.str("key"),
                        KavuaChoice.valueOf(o.str("choice").uppercase()),
                        o["cancelsOnahBeinonis"]?.jsonPrimitive?.boolean,
                    )
                }.orEmpty()
        val range = json.getValue("range").jsonArray.map { LocalDate.parse(it.jsonPrimitive.content) }
        val t = Engine.computeTimeline(entries, settings.copy(kavuaDecisions = decisions), place, range[0], range[1])
        val expect = json.getValue("expect").jsonObject

        expect["cycles"]?.jsonArray?.let { cycles ->
            assertEquals(cycles.size, t.cycles.size, "number of cycles")
            for ((i, c) in cycles.withIndex()) {
                val o = c.jsonObject
                val actual = t.cycles[i]
                o["earliestHefsek"]?.let {
                    assertEquals(
                        it.jsonPrimitive.content,
                        actual.earliestHefsekDate.toString(),
                        "cycle ${i + 1} earliest hefsek",
                    )
                }
                o["day1"]?.let {
                    assertEquals(
                        it.jsonPrimitive.content,
                        actual.sevenDays.firstOrNull()?.toString(),
                        "cycle ${i + 1} day 1",
                    )
                }
                o["day7"]?.let {
                    assertEquals(
                        it.jsonPrimitive.content,
                        actual.sevenDays.lastOrNull()?.toString(),
                        "cycle ${i + 1} day 7",
                    )
                }
                o["restart"]?.let { assertEquals(it.jsonPrimitive.boolean, actual.isRestart, "cycle ${i + 1} restart") }
            }
        }
        expect["onahs"]?.jsonObject?.let { onahs ->
            val actual = t.onahs.associate { it.slot.toString() to it.kinds().sorted() }
            for ((slot, reasons) in onahs) {
                assertEquals(reasons.jsonArray.map { it.jsonPrimitive.content }.sorted(), actual[slot], "onah $slot")
            }
            if (expect["onahsComplete"]?.jsonPrimitive?.boolean == true) {
                assertEquals(onahs.keys, actual.keys, "the onahs in range")
            }
        }
        expect["checks"]?.jsonObject?.let { checks ->
            assertEquals(
                checks.mapValues { (_, reasons) -> reasons.list() },
                t.checks.associate { it.slot.toString() to it.kinds() },
                "the onahs that ask only for a bedikah",
            )
        }
        expect["flags"]?.let { flags ->
            assertEquals(flags.list().map { it.uppercase().replace('-', '_') }, t.flags.map { it.kind.name }, "flags")
        }
        expect["questions"]?.let { assertEquals(it.list(), t.ravQuestions().map { q -> q.name }, "questions") }
        expect["pendingShailahs"]?.let { assertEquals(it.list(), t.pendingShailahIds, "pending shailahs") }
        expect["separatedBy"]?.jsonObject?.forEach { (time, by) ->
            val at = place.at(time)
            assertEquals(by.jsonPrimitive.contentOrNull?.uppercase(), t.separatedBy(at)?.name, "separated at $time")
        }
        expect["kavuaSuggestions"]?.let {
            assertEquals(
                it.list(),
                t.kavuaSuggestions.map { k ->
                    k.key
                },
                "suggestions",
            )
        }
        expect["kavuahs"]?.let { assertEquals(it.list(), t.kavuahs.map { k -> k.pattern.key }, "kavuahs") }
        expect["mikvahNight"]?.let {
            assertEquals(it.jsonPrimitive.content, t.mikvahNightDate()?.toString(), "mikvah night")
        }
    }

    private fun JsonObject.num(key: String) = getValue(key).jsonPrimitive.double

    private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content

    private fun kotlinx.serialization.json.JsonElement.list() = (this as JsonArray).map { it.jsonPrimitive.content }
}

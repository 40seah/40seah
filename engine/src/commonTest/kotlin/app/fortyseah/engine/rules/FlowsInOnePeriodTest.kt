package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The vestos of a period with more than one flow: the bleeding stopped at a hefsek, or weeks passed (ADR 0129). */
class FlowsInOnePeriodTest {
    /** The days of January 2027 on which a vest was set, by whether the preset sets one for blood on a bedikah. */
    private fun vestDays(
        bedikahSets: List<Int>,
        otherwise: List<Int>,
        made: History.() -> Unit,
    ) {
        for (id in PresetId.bases) {
            val t = History().apply(made).timeline("2027-01-01", "2027-02-28", Presets.of(id))
            val expected =
                if (Presets
                        .of(id)
                        .vestos.bedikahBlood.setsVestos
                ) {
                    bedikahSets
                } else {
                    otherwise
                }
            assertEquals(expected.map { LocalDate(2027, 1, it) }, t.vestStarts.map { it.slot.dayDate }, "$id")
        }
    }

    /** A sighting on Sunday, January 3, and a hefsek on Thursday that a bedikah that evening cancels. */
    private fun History.cancelledHefsek() {
        sighting("2027-01-03T10:00")
        hefsek("2027-01-07T15:00")
        bloodOnBedikah("2027-01-07T21:00")
    }

    @Test
    fun bloodAfterAHefsekIsAnotherFlow() {
        vestDays(listOf(3, 8), listOf(3)) { cancelledHefsek().also { bloodOnBedikah("2027-01-08T10:00") } }
        // A sighting is of the bedikah's flow once that set its vest, and sets its own where it did not.
        vestDays(listOf(3, 8), listOf(3, 10)) { cancelledHefsek().also { sighting("2027-01-10T10:00") } }
        // Also one that evening, before the bedikah.
        vestDays(listOf(3, 8), listOf(3, 8)) {
            sighting("2027-01-03T10:00")
            hefsek("2027-01-07T15:00")
            sighting("2027-01-07T20:00")
            bloodOnBedikah("2027-01-07T21:00")
        }
    }

    @Test
    fun aSightingEarlierOnTheHefseksDayIsOfTheFlowBeforeIt() =
        vestDays(listOf(3, 10, 11), listOf(3, 10, 13)) {
            sighting("2027-01-03T10:00")
            hefsek("2027-01-07T15:00")
            sighting("2027-01-10T10:00")
            hefsek("2027-01-10T15:00")
            bloodOnBedikah("2027-01-10T21:00")
            sighting("2027-01-13T10:00")
        }

    @Test
    fun bloodWeeksLaterIsAnotherFlow() {
        vestDays(listOf(3, 23), listOf(3)) {
            sighting("2027-01-03T10:00")
            bloodOnBedikah("2027-01-23T10:00")
            bloodOnBedikah("2027-01-24T10:00")
        }
        vestDays(listOf(3, 23), listOf(3, 25)) {
            sighting("2027-01-03T10:00")
            bloodOnBedikah("2027-01-23T10:00")
            sighting("2027-01-25T10:00")
        }
    }

    @Test
    fun afterABirthOnlyAnotherFlowSetsAVest() {
        fun after(more: History.() -> Unit): History.() -> Unit =
            { add(EntryType.BIRTH, "2027-01-03T10:00").also { more() } }
        vestDays(emptyList(), emptyList(), after { bloodOnBedikah("2027-01-12T10:00") })
        vestDays(listOf(23), emptyList(), after { bloodOnBedikah("2027-01-23T10:00") })
        vestDays(
            listOf(20),
            emptyList(),
            after { hefsek("2027-01-19T15:00").also { bloodOnBedikah("2027-01-19T21:00") } },
        )
    }

    @Test
    fun aSightingWithinTwoWeeksOfACancelledHefsekIsOfTheSamePeriod() {
        for ((day, periods) in listOf(21 to 1, 22 to 2)) {
            val t =
                History()
                    .apply {
                        cancelledHefsek()
                        sighting("2027-01-${day}T10:00")
                    }.timeline("2027-01-01", "2027-02-28")
            assertEquals(periods, t.cycles.size, "January $day")
        }
    }
}

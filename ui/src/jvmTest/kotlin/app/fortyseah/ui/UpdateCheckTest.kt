package app.fortyseah.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.data.RecordsFile
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.parts.wholePage
import app.fortyseah.design.theme.Space
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.doubleTapOn
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.model.KeptDays
import app.fortyseah.ui.model.KeptDaysCodec
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.changed_fix
import app.fortyseah.ui.res.changed_leave
import app.fortyseah.ui.res.changed_list_title
import app.fortyseah.ui.res.offer_reminders_title
import app.fortyseah.ui.res.old_shailah_title
import app.fortyseah.ui.res.old_shailah_waiting
import app.fortyseah.ui.today.ChangedEntriesCard
import app.fortyseah.ui.today.ChangedEntryList
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** What an update shows of her entries that now count for another day (ADR 0124); synthetic. */
class UpdateCheckTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-27T17:00:00Z"))
    private val store = freshStore(clock).also { it.add(sampleCycle()) }
    private val sighting = idOf(EntryType.SIGHTING)
    private val hefsek = idOf(EntryType.HEFSEK)

    private fun idOf(type: EntryType) =
        store.entries
            .active()
            .single { it.type == type }
            .id

    private fun started() = startedLater(store, clock)

    private val kept get() = store.settings[PhoneValue.ENTRY_DAYS]?.let(KeptDaysCodec::decode)

    /** The app after an update from a version by which the entries [counted] so, the others as they do now. */
    private fun updated(
        vararg counted: Pair<String, EntryDay?>,
        rulesNumber: Int = Engine.RULES_NUMBER - 1,
    ): AppModel {
        started().leaveApp()
        val before = assertNotNull(kept).let { it.copy(rulesNumber = rulesNumber, days = it.days + counted) }
        store.settings.put(PhoneValue.ENTRY_DAYS, KeptDaysCodec.encode(before))
        return started()
    }

    private fun day(
        date: Int,
        onah: Onah? = null,
    ) = EntryDay(LocalDate(2026, 12, date), onah)

    private val AppModel.shown get() = updateCheck.waiting(now()).map { Triple(it.entry.id, it.was, it.now) }

    private val hefsekChanged = Triple(hefsek, day(2), day(3))

    @Test
    fun theFirstVersionWithItShowsNothingAndKeepsTheDaysAsSheLeaves() {
        val model = started()
        assertEquals(emptyList(), model.shown)
        assertNull(kept)
        model.leaveApp()
        assertEquals(day(3), assertNotNull(kept).days[hefsek])
    }

    @Test
    fun anUpdateThatChangesNoDayShowsNothing() = assertEquals(emptyList(), updated().shown)

    @Test
    fun anEntryThatChangedItsDayShowsTheOldAndTheNew() {
        val nov29 = LocalDate(2026, 11, 29)
        val model = updated(hefsek to day(2), sighting to EntryDay(nov29, Onah.NIGHT))
        val sightingChanged = Triple(sighting, EntryDay(nov29, Onah.NIGHT), EntryDay(nov29, Onah.DAY))
        assertEquals(listOf(sightingChanged, hefsekChanged), model.shown)
    }

    @Test
    fun anEntryThatDidNotCountIsShown() =
        assertEquals(listOf(Triple(hefsek, null, day(3))), updated(hefsek to null).shown)

    @Test
    fun anEntryThatNoLongerCountsIsShown() {
        store.entries.edit(sighting, at = Instant.parse("2026-12-02T15:00:00Z"))
        assertEquals(listOf(Triple(hefsek, day(3), null)), updated(hefsek to day(3)).shown)
    }

    @Test
    fun aDifferenceInTheSameVersionShowsNothing() {
        val model = updated(hefsek to day(2), rulesNumber = Engine.RULES_NUMBER)
        assertEquals(emptyList(), model.shown)
        model.leaveApp()
        assertEquals(emptyList(), model.shown)
    }

    @Test
    fun leavingOneAsItIsKeepsTheOthersWaiting() {
        updated(hefsek to day(2), sighting to null).updateCheck.sawTo(sighting)
        val again = started()
        assertEquals(listOf(hefsekChanged), again.shown)
        again.leaveApp()
        assertEquals(listOf(hefsekChanged), started().shown)
        again.updateCheck.sawTo(hefsek)
        assertEquals(emptyList(), started().shown)
    }

    @Test
    fun anEntryShePutsRightOrDeletesWaitsNoLonger() {
        val model = updated(hefsek to day(2), sighting to null)
        model.entry.openEntry(hefsek)
        model.entry.pickDate(LocalDate(2026, 12, 4))
        model.entry.submit()
        assertEquals(listOf(sighting), model.shown.map { it.first })
        model.entry.openEntry(sighting)
        model.entry.deleteEditing()
        assertEquals(emptyList(), model.shown)
    }

    @Test
    fun anEntryOpenedAndClosedUnsavedStillWaits() {
        val model = updated(hefsek to day(2))
        model.entry.openEntry(hefsek)
        model.entry.cancel()
        assertEquals(listOf(hefsekChanged), model.shown)
    }

    @Test
    fun anEntrySavedAsItIsWaitsNoLonger() {
        val model = updated(hefsek to day(2))
        model.entry.openEntry(hefsek)
        model.entry.submit()
        assertEquals(emptyList(), model.shown)
    }

    @Test
    fun aMikvahThatIsNowBeforeNightfallCountsOnceSheSavesIt() {
        val mikvah = idOf(EntryType.MIKVAH)
        val night = day(10, Onah.NIGHT)
        // 5:30 PM, eleven minutes before nightfall.
        store.entries.edit(mikvah, at = Instant.parse("2026-12-10T22:30:00Z"))
        val model = updated(mikvah to night)
        assertEquals(listOf(Triple(mikvah, night, null)), model.shown)
        model.entry.openEntry(mikvah)
        model.entry.submit()
        assertEquals(emptyList(), model.shown)
        model.leaveApp()
        assertEquals(night, assertNotNull(kept).days[mikvah])
    }

    @Test
    fun aSecondUpdateKeepsTheDayFromBeforeTheFirst() {
        updated(hefsek to day(2))
        assertEquals(listOf(hefsekChanged), updated(hefsek to day(4)).shown)
    }

    @Test
    fun anEntryThatCountsAgainAsItDidWaitsNoLonger() {
        updated(hefsek to day(2))
        val row = assertNotNull(kept)
        val before = row.copy(changed = row.changed.mapValues { day(3) })
        store.settings.put(PhoneValue.ENTRY_DAYS, KeptDaysCodec.encode(before))
        assertEquals(emptyList(), started().shown)
    }

    @Test
    fun anEntryFromBeforeHerLastThreePeriodsWaitsNoLonger() {
        val model = updated(hefsek to day(2))
        clock.advance(90.days)
        listOf("2026-12-28", "2027-01-26", "2027-02-24").forEach {
            store.entries.add(EntryType.SIGHTING, Instant.parse("${it}T15:00:00Z"), brooklyn)
        }
        assertEquals(emptyList(), model.shown)
    }

    @Test
    fun withNoPlaceNothingIsComparedUntilThereIsOne() {
        val row = KeptDaysCodec.encode(KeptDays(Engine.RULES_NUMBER - 1, mapOf(hefsek to day(2)), emptyMap()))
        val nowhere = freshStore(clock)
        nowhere.settings.put(PhoneValue.ENTRY_DAYS, row)
        AppModel(nowhere, NoPlatform, clock).leaveApp()
        assertEquals(row, nowhere.settings[PhoneValue.ENTRY_DAYS])
    }

    @Test
    fun aRowThatCannotBeReadIsAsNone() {
        store.settings.put(PhoneValue.ENTRY_DAYS, JsonPrimitive("x"))
        val model = started()
        assertEquals(emptyList(), model.shown)
        model.leaveApp()
        assertEquals(Engine.RULES_NUMBER, assertNotNull(kept).rulesNumber)
    }

    @Test
    fun theDaysNeverLeaveThePhone() {
        started().leaveApp()
        assertFalse(PhoneValue.ENTRY_DAYS.key in RecordsFile.write(store))
    }

    private fun title(count: Int) = "$count of your entries changed"

    private val check get() = string(Res.string.changed_list_title)
    private val fix get() = string(Res.string.changed_fix)
    private val leave get() = string(Res.string.changed_leave)

    @Test
    fun theCardOpensTheListWhichStaysUntilTheLastIsSeenTo() {
        val model = updated(hefsek to day(2), sighting to null)
        drawingApp(model) {
            render()
            assertTrue(title(2) in texts() && check !in texts(), "${texts()}")
            tap("Check them")
            assertTrue(texts().containsAll(listOf(check, "Didn’t count before\nNow Sun, Nov 29 daytime")), "${texts()}")
            assertTrue("Was Wed, Dec 2\nNow Thu, Dec 3" in texts(), "${texts()}")
            model.updateCheck.sawTo(sighting)
            render()
            assertTrue(check in texts() && title(1) in texts(), "${texts()}")
            tap(fix)
            assertEquals(hefsek, assertNotNull(model.entry.draft?.editing).id)
            assertFalse(check in texts(), "the entry's page is not under the list")
            holdBack(progress = 0.5f)
            assertTrue(
                title(1) in texts() && check !in texts(),
                "Today shows behind the page, not the list: ${texts()}",
            )
            pressBack()
            render()
            assertTrue(check in texts() && fix in texts(), "${texts()}")
            tap(leave)
            assertFalse(check in texts() || title(1) in texts(), "${texts()}")
        }
    }

    @Test
    fun aDoubleTapOnLeaveItLeavesOnlyThatEntry() {
        val model = updated(hefsek to day(2), sighting to null, idOf(EntryType.MIKVAH) to null)
        var changed by mutableStateOf(model.updateCheck.waiting(model.now()))
        val list =
            @Composable {
                Column { ChangedEntryList(changed, {}) { id -> changed = changed.filter { it.entry.id != id } } }
            }
        whileComposed(content = list) { scene ->
            val time = scene.settle(0)
            scene.settle(scene.doubleTapOn(scene.nodeShowing(leave), time))
        }
        assertEquals(2, changed.size)
    }

    @Test
    fun anOldShailahComesBeforeTheCardAndAnOfferAfterIt() {
        store.entries.add(EntryType.SHAILAH, Instant.parse("2026-12-06T15:00:00Z"), brooklyn)
        updated(hefsek to day(2))
        store.settings.putTime(PhoneValue.OLD_SHAILAHS, clock.now())
        val phone = ReminderPhone()
        val model = startedLater(store, clock, phone)
        model.setup.sawWhatsNew()
        model.returnToApp()
        phone.notificationsAllowed = false
        val cards = listOf(string(Res.string.old_shailah_title), title(1), string(Res.string.offer_reminders_title))
        drawingApp(model) {
            render()
            assertEquals(cards.take(1), cards.filter { it in texts() })
            tap(string(Res.string.old_shailah_waiting))
            assertEquals(cards.slice(1..1), cards.filter { it in texts() })
            model.updateCheck.sawTo(hefsek)
            render()
            assertEquals(cards.takeLast(1), cards.filter { it in texts() })
        }
    }

    @Test
    fun theCardAndTheListAreDrawnInEveryLanguageAndWindow() {
        val model = updated(hefsek to null, sighting to EntryDay(LocalDate(2026, 11, 28), Onah.NIGHT))
        val state = assertNotNull(model.calendar.today())
        val changed = model.updateCheck.waiting(model.now())
        val gone = changed.last().copy(was = day(2), now = null)
        val card = @Composable { TodayShot(state, card = { ChangedEntriesCard(changed, showsList = true, {}, {}) }) }
        val list =
            @Composable {
                Column(Modifier.wholePage().scrollingPage(), Arrangement.spacedBy(Space.Medium)) {
                    ChangedEntryList(changed + gone, {}, {})
                }
            }
        inEveryLanguage { tag, rtl ->
            lightAndDark("today-changed-entries-$tag", rtl, content = card)
            lightAndDark("changed-entries-list-$tag", rtl, content = list)
        }
        wholeInEveryWindow("changed-entries", mapOf("card" to card, "list" to list))
    }
}

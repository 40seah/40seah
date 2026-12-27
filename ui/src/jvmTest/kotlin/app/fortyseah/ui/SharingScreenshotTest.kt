package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.fortyseah.data.sync.Failure
import app.fortyseah.data.sync.STANDARD_RELAY
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.data.sync.SharingStatus
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.file_working
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.sharing_different
import app.fortyseah.ui.res.sharing_every
import app.fortyseah.ui.res.sharing_explain
import app.fortyseah.ui.res.sharing_how_often
import app.fortyseah.ui.res.sharing_not_synced
import app.fortyseah.ui.res.sharing_now
import app.fortyseah.ui.res.sharing_offline
import app.fortyseah.ui.res.sharing_remove_now
import app.fortyseah.ui.res.sharing_server
import app.fortyseah.ui.res.sharing_share
import app.fortyseah.ui.res.sharing_show
import app.fortyseah.ui.res.sharing_stop
import app.fortyseah.ui.res.sharing_stop_failed
import app.fortyseah.ui.res.sharing_stop_hers
import app.fortyseah.ui.res.sharing_stop_his
import app.fortyseah.ui.res.sharing_stop_sharing
import app.fortyseah.ui.res.sharing_title
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.StatusCard
import app.fortyseah.ui.today.SyncIcon
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZoneContext
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The Sharing page and Today's sync icon, on each phone of a synthetic couple. */
@OptIn(ExperimentalComposeUiApi::class)
class SharingScreenshotTest : ScreenshotTests() {
    private val couple = Couple()
    private val relay = couple.relay
    private val herModel = appOn(couple.herPhone, couple.clock)
    private val hisModel = appOn(couple.hisPhone, couple.clock)
    private val both = listOf(herModel, hisModel)

    private fun pair() = runBlocking { couple.pair(hisModel.shares) }

    /** Paired over a server of their own. */
    private fun pairOnOwnServer() {
        runBlocking { both.forEach { assertTrue(it.shares.useServer(OWN_SERVER)) } }
        pair()
    }

    /** The Sharing page of [model], opened as from Settings. */
    private fun <T> onPage(
        model: AppModel,
        act: AppScene.() -> T,
    ): T = drawnStill(model.apply { openSharing() }, act = act)

    private val icon by lazy { string(Res.string.sharing_title) }
    private val iconWithDot by lazy {
        string(DesignRes.string.two_parts, icon, string(Res.string.sharing_not_synced))
    }

    private fun assertIcon(
        shown: String?,
        model: AppModel,
    ) = assertEquals(listOfNotNull(shown), drawnStill(model) { syncIcons() })

    /** What a screen reader calls the sync icon, where there is one. */
    private fun AppScene.syncIcons() = icons().filter { icon in it }

    @Test
    fun theIconShowsOnlyWhileSharing() {
        both.forEach { assertIcon(null, it) }
        pair()
        both.forEach { assertIcon(icon, it) }
        relay.down = true
        herModel.sync.stopSharing()
        assertIcon(iconWithDot, herModel)
        relay.down = false
        herModel.sync.syncNow()
        assertIcon(null, herModel)
    }

    @Test
    fun theIconOpensTheSharingPage() {
        pair()
        both.forEach { model ->
            drawnStill(model) { tapIcon(icon) }
            assertEquals(Page.Setting(Card(CardKind.SHARING)), model.pages.stack.last())
        }
    }

    @Test
    fun theDotComesWithAProblemAndGoesAfterASync() {
        pair()
        couple.sheAdds()
        both.forEach { model ->
            drawnStill(model) {
                assertEquals(listOf(icon), syncIcons())
                relay.down = true
                model.sync.syncNow()
                render()
                assertEquals(listOf(iconWithDot), syncIcons())
                relay.down = false
                model.sync.syncNow()
                render()
                assertEquals(listOf(icon), syncIcons())
            }
        }
    }

    @Test
    fun theDotIsDrawnInItsColor() =
        listOf(true, false).forEach { dot ->
            lightAndDark("sync-icon-${if (dot) "dot" else "plain"}", width = 48, height = 48, read = { p, pixels ->
                val red =
                    (0 until pixels.width * pixels.height).count {
                        pixels.getColor(it % pixels.width, it / pixels.width) and 0xFFFFFF == p.problem
                    }
                assertEquals(dot, red > 0, "$red pixels of the dot")
            }) { SyncIcon(dot) {} }
        }

    private val at = couple.clock.now()

    private fun time() = composed { keep -> keep(dateTimeText(at, TimeZoneContext.System.currentTimeZone())) }

    /** Every line with what it says in English, and under it. */
    private fun lines(): List<Pair<SharingStatus, List<String>>> {
        val updated = "Last updated ${time()}"
        val checked = "Last checked ${time()}"
        val tried = "Last tried ${time()}"
        val check = "Check the connection."
        val busy = "The sync server is busy. It will try again by itself."
        val failed = { line: SharingLine, says: String, more: String? ->
            listOf(Failure.NO_ANSWER to check, Failure.REFUSED to busy, Failure.PHONE to null).map { (why, reason) ->
                SharingStatus(line, dot = true, at.takeIf { more != null }, why, tried = at, went = false) to
                    listOf(says, listOfNotNull(reason, more, tried).joinToString("\n"))
            }
        }
        val plain = { line: SharingLine, says: String -> SharingStatus(line, dot = true) to listOf(says) }
        val timed = { line: SharingLine, sentAt: Instant?, says: List<String> ->
            SharingStatus(line, dot = false, sentAt, tried = at) to says
        }
        val both = "Update the app on both phones"
        return listOf(
            plain(
                SharingLine.NOT_RECEIVED,
                "The other phone did not get your calendar. Show a new code there, then share again.",
            ),
            plain(SharingLine.STOPPED_THERE, "The other phone stopped showing your calendar."),
            plain(SharingLine.ENDING, "Sharing will end when this phone is online."),
            plain(SharingLine.UPDATE_BOTH, both),
            timed(SharingLine.UPDATE_BOTH, at, listOf(both, "$updated\n$checked")),
            plain(SharingLine.UPDATE_THIS, "Update the app on this phone"),
            plain(SharingLine.SET_UP_AGAIN, "Sharing has to be set up again. Stop sharing, then share again."),
            plain(SharingLine.TOO_BIG, "This calendar is too big to share."),
            plain(SharingLine.SENDING, "Sending your latest changes"),
            timed(SharingLine.SENT, null, listOf("Sent, waiting for the other phone", checked)),
            timed(SharingLine.MATCHED, null, listOf("Both phones match", checked)),
            plain(SharingLine.REMOVING, "This calendar will be removed when this phone is online."),
            plain(SharingLine.SHOW_AGAIN, "Sharing has to be set up again. Stop, then show a new code."),
            timed(
                SharingLine.MAY_BE_OLD,
                at,
                listOf("This calendar may be old.", "$updated\n$checked\nOpen the app on her phone to update it."),
            ),
            timed(SharingLine.NO_CHANGES, null, listOf("No new changes", checked)),
            timed(SharingLine.UPDATED, null, listOf("Her calendar was updated", checked)),
        ) + failed(SharingLine.WAITING, "Changes are waiting to be sent.", null) +
            failed(SharingLine.NOT_CHECKED, "Could not check that both phones match.", null) +
            failed(SharingLine.CHECK_FAILED, "Could not check for changes.", updated)
    }

    @Test
    fun everyLineHasItsText() {
        val lines = lines()
        assertEquals(SharingLine.entries.toSet() - SharingLine.OFF, lines.map { it.first.line }.toSet())
        lines.forEach { (status, says) -> assertEquals(says, textsDrawn { StatusCard(status) }, "${status.line}") }
        val all = @Composable { Column(Modifier.scrollingPage()) { lines.forEach { StatusCard(it.first) } } }
        inEveryLanguage { suffix, rtl ->
            drawnWhole("sharing-lines-tiny-$suffix", TestWindow.TINY, rtl, LARGEST_FONT, content = all)
            lightAndDark("sharing-lines-$suffix", rtl, height = 2 * TestWindow.PHONE.height, content = all)
        }
    }

    /** Each page in each of its states, drawn whole at a large font size; at the largest, only the address breaks. */
    @Test
    fun thePagesFitInEveryLanguage() {
        val page = { model: AppModel, kind: CardKind -> @Composable { SettingCard(Card(kind), model, NoPlatform) } }
        val draw = { name: String, content: @Composable () -> Unit ->
            inEveryLanguage { suffix, rtl ->
                drawnWhole("sharing-$name-large-$suffix", TestWindow.PHONE, rtl, fontScale = 1.5f, content = content)
                lightAndDark("sharing-$name-$suffix", rtl, content = content)
            }
        }
        draw("off", page(herModel, CardKind.SHARING))
        draw("server", page(herModel, CardKind.SYNC_SERVER))
        runBlocking { couple.shareTooLate(couple.anotherPhone()) }
        draw("not-received", page(herModel, CardKind.SHARING))
        herModel.sync.sawNotReceived()
        pairOnOwnServer()
        draw("hers", page(herModel, CardKind.SHARING))
        draw("his", page(hisModel, CardKind.SHARING))
        draw("every", page(hisModel, CardKind.SYNC_EVERY))
        relay.down = true
        both.forEach { it.sync.stopSharing() }
        draw("ending", page(herModel, CardKind.SHARING))
        draw("removing", page(hisModel, CardKind.SHARING))
    }

    private fun assertShows(
        shown: List<StringResource>,
        texts: List<String>,
    ) = assertEquals(shown.map { string(it) }, BUTTONS.map { string(it) }.filter { it in texts })

    @Test
    fun eachPhoneHasItsOwnButtons() {
        onPage(herModel) {
            assertTrue(string(Res.string.sharing_explain) in texts())
            assertShows(listOf(Res.string.sharing_share, Res.string.sharing_show, Res.string.sharing_server), texts())
        }
        pair()
        onPage(herModel) {
            assertShows(
                listOf(
                    Res.string.sharing_now,
                    Res.string.sharing_server,
                    Res.string.sharing_different,
                    Res.string.sharing_stop_sharing,
                ),
                texts(),
            )
        }
        onPage(hisModel) {
            assertShows(listOf(Res.string.sharing_now, Res.string.sharing_server, Res.string.sharing_stop), texts())
        }
    }

    @Test
    fun syncNowIsOffWhileItsSyncRuns() {
        pair()
        val held = relay.holdRequests()
        relay.calls.clear()
        onPage(hisModel) {
            assertEquals(listOf(Call.GET), relay.calls, "opening the page checks once")
            assertTrue(isOff(string(DesignRes.string.file_working)), "it says that it is on its way")
            held.complete(Unit)
            render()
            assertFalse(isOff(string(Res.string.sharing_now)))
        }
    }

    @Test
    fun oneAddressIsTriedAtATimeAndOnePageCloses() =
        onPage(herModel) {
            tap(string(Res.string.sharing_server))
            type(OWN_SERVER)
            render()
            val held = relay.holdRequests()
            tap(string(Res.string.entry_save))
            assertTrue(isOff(string(Res.string.entry_save)))
            repeat(2) { tap(STANDARD_RELAY) }
            held.complete(Unit)
            render()
            assertEquals(OWN_SERVER, herModel.shares.server)
            assertEquals(Page.Setting(Card(CardKind.SHARING)), herModel.pages.stack.last())
            tap(string(Res.string.sharing_server))
            doubleTap(STANDARD_RELAY)
            assertEquals("", herModel.shares.server)
            assertEquals(Page.Setting(Card(CardKind.SHARING)), herModel.pages.stack.last())
        }

    @Test
    fun anAddressSavedAsItsPageSlidesAwayClosesNoOther() =
        onPage(herModel) {
            tap(string(Res.string.sharing_server))
            type(OWN_SERVER)
            render()
            val held = relay.holdRequests()
            tap(string(Res.string.entry_save))
            pressBack()
            held.complete(Unit)
            render()
            assertEquals(OWN_SERVER, herModel.shares.server)
            assertEquals(Page.Setting(Card(CardKind.SHARING)), herModel.pages.stack.last())
        }

    @Test
    fun stoppingIsAskedFirst() {
        pair()
        val stops =
            listOf(
                Triple(herModel, Res.string.sharing_stop_sharing, Res.string.sharing_stop_hers),
                Triple(hisModel, Res.string.sharing_stop, Res.string.sharing_stop_his),
            )
        relay.down = true
        stops.forEach { (model, stop, says) ->
            onPage(model) {
                tap(string(stop))
                assertTrue(string(says) in texts())
                tap(string(DesignRes.string.cancel))
                assertFalse(string(says) in texts())
                tap(string(stop))
                // The question's own button is on the layer on top.
                tap(string(stop))
                assertFalse(string(stop) in texts(), "${texts()}")
            }
        }
        assertEquals(SharingLine.ENDING to SharingLine.REMOVING, herModel.line to hisModel.line)
        onPage(herModel) {
            assertShows(
                listOf(
                    Res.string.sharing_now,
                    Res.string.sharing_share,
                    Res.string.sharing_show,
                    Res.string.sharing_server,
                ),
                texts(),
            )
        }
        onPage(hisModel) {
            assertShows(
                listOf(Res.string.sharing_now, Res.string.sharing_server, Res.string.sharing_remove_now),
                texts(),
            )
            tap(string(Res.string.sharing_remove_now))
        }
        assertEquals(SetupStep.WELCOME, hisModel.setup.current)
    }

    private val checksOften by lazy { string(Res.string.sharing_how_often, "4 hours") }

    @Test
    fun aCalendarOnItsWayOutIsNoLongerChecked() {
        pairOnOwnServer()
        relay.down = true
        hisModel.sync.stopSharing()
        onPage(hisModel) {
            assertShows(
                listOf(Res.string.sharing_now, Res.string.sharing_server, Res.string.sharing_remove_now),
                texts(),
            )
            assertFalse(checksOften in texts() || string(Res.string.sharing_every) in texts(), "${texts()}")
        }
    }

    @Test
    fun afterHeStoppedHerPageSaysSoUntilSheStopsToo() {
        pair()
        hisModel.sync.stopSharing()
        onPage(herModel) {
            assertEquals(SharingLine.STOPPED_THERE, herModel.line)
            assertShows(
                listOf(Res.string.sharing_share, Res.string.sharing_server, Res.string.sharing_stop_sharing),
                texts(),
            )
            assertFalse(checksOften in texts())
            // With no question: what it says is done already.
            tap(string(Res.string.sharing_stop_sharing))
            assertTrue(string(Res.string.sharing_explain) in texts())
        }
        assertFalse(herModel.shares.on)
    }

    @Test
    fun thatTheOtherPhoneGotNothingIsSaidUntilSheReadIt() {
        pair()
        runBlocking { couple.shareTooLate(couple.anotherPhone()) }
        drawnStill(herModel) { assertEquals(listOf(iconWithDot), syncIcons()) }
        onPage(herModel) {
            assertEquals(SharingLine.NOT_RECEIVED, herModel.line)
            assertFalse(string(Res.string.sharing_now) in texts())
            tap(string(DesignRes.string.ok))
            assertTrue("Both phones match" in texts(), "the first phone still shows it: ${texts()}")
        }
        herModel.pages.selectTab(Tab.Today)
        drawnStill(herModel) { assertEquals(listOf(icon), syncIcons()) }
    }

    @Test
    fun aStopThePhoneCannotSaveIsSaid() {
        pair()
        // So that the first to stop does not end it for the other.
        relay.down = true
        val phones =
            listOf(
                Triple(herModel, couple.herPhone, Res.string.sharing_stop_sharing),
                Triple(hisModel, couple.hisPhone, Res.string.sharing_stop),
            )
        phones.forEach { (model, phone, stop) ->
            onPage(model) {
                phone.room = 0
                repeat(2) { tap(string(stop)) }
                assertTrue(string(Res.string.sharing_stop_failed) in texts(), "${texts()}")
                assertTrue(model.shares.goesOn)
                phone.room = null
                repeat(2) { tap(string(stop)) }
                assertFalse(string(Res.string.sharing_stop_failed) in texts())
            }
            assertFalse(model.shares.goesOn)
        }
    }

    @Test
    fun theServerCannotChangeWhileSharing() {
        val open = { model: AppModel ->
            onPage(model) { tap(string(Res.string.sharing_server)).let { texts() } }
            model.pages.stack.last()
        }
        val page = Page.Setting(Card(CardKind.SHARING))
        assertEquals(Page.Setting(Card(CardKind.SYNC_SERVER)), open(herModel))
        pair()
        both.forEach { model ->
            assertEquals(page, open(model))
            assertTrue(STANDARD_RELAY in onPage(model) { texts() })
        }
    }

    @Test
    fun anAddressThatDoesNotAnswerIsNotSaved() =
        onPage(herModel) {
            tap(string(Res.string.sharing_server))
            type(OWN_SERVER)
            render()
            relay.down = true
            tap(string(Res.string.entry_save))
            assertTrue(string(Res.string.sharing_offline) in texts())
            assertEquals("", herModel.shares.server)
            relay.down = false
            tap(string(Res.string.entry_save))
            assertEquals(OWN_SERVER, herModel.shares.server)
            assertTrue(OWN_SERVER in texts() && string(Res.string.sharing_explain) in texts(), "back on the page")
            tap(string(Res.string.sharing_server))
            tap(STANDARD_RELAY)
            assertEquals("", herModel.shares.server)
        }

    @Test
    fun howOftenIsOfferedOnlyOnOnesOwnRelay() {
        val row = string(Res.string.sharing_every)
        pair()
        both.forEach { assertFalse(row in onPage(it) { texts() }) }
        SharingScreenshotTest().run {
            pairOnOwnServer()
            assertFalse(row in onPage(herModel) { texts() })
            onPage(hisModel) {
                assertTrue("4 hours" in texts())
                tap(row)
                assertTrue(texts().containsAll(listOf("15 minutes", "1 hour", "4 hours", "12 hours")), "${texts()}")
                doubleTap("15 minutes")
                assertTrue(row in texts() && "15 minutes" in texts(), "${texts()}")
            }
            assertEquals(15.minutes, hisModel.shares.every)
        }
    }

    @Test
    fun herPageSaysHowOftenHisPhoneChecks() {
        val says = { every: String -> string(Res.string.sharing_how_often, every) }
        pairOnOwnServer()
        both.forEach { model -> assertTrue(says("4 hours") in onPage(model) { texts() }) }
        hisModel.shares.every = 15.minutes
        hisModel.sync.syncNow()
        both.reversed().forEach { model -> assertTrue(says("15 minutes") in onPage(model) { texts() }) }
    }

    @Test
    fun settingsHasSharingOnlyWhereThePhoneCanShare() {
        val cannot = sampleModel(couple.clock.now())
        listOf(herModel to true, cannot to false).forEach { (model, can) ->
            assertEquals(
                can,
                string(Res.string.sharing_title) in
                    drawnStill(model.apply { pages.selectTab(Tab.Settings) }) { texts() },
            )
        }
    }

    @Test
    fun theWindowAfterARefusedTapIsWholeInEveryWindow() {
        val dialog = @Composable { RefusedDialog {} }
        wholeInEveryWindow("refused", mapOf("tap" to dialog))
        inEveryLanguage { suffix, rtl ->
            // Drawn once the window has faded in.
            lightAndDark("refused-$suffix", rtl, frames = SETTLING_FRAMES, content = dialog)
        }
    }

    @Test
    fun todayHasRoomForTheIconBesideTheBell() {
        pair()
        // On both, so that each has its dot.
        couple.sheAdds()
        relay.down = true
        both.forEach { it.sync.syncNow() }
        inEveryLanguage { suffix, rtl ->
            both.zip(listOf("hers", "his")).forEach { (model, whose) ->
                val name = "today-synced-$whose"
                drawnWhole("$name-large-$suffix", TestWindow.TINY, rtl, LARGEST_FONT) { App(model) }
                listOf(false, true).forEach { dark ->
                    val theme = if (dark) "dark" else "light"
                    themed("$name-$suffix-$theme", rtl, dark, frames = SETTLING_FRAMES) { App(model, dark) }
                }
            }
        }
    }

    private companion object {
        const val OWN_SERVER = "https://sync.example"

        /** What can be tapped on the page, in its order. */
        val BUTTONS =
            listOf(
                Res.string.sharing_now,
                Res.string.sharing_share,
                Res.string.sharing_show,
                Res.string.sharing_server,
                Res.string.sharing_remove_now,
                Res.string.sharing_different,
                Res.string.sharing_stop_sharing,
                Res.string.sharing_stop,
            )
    }
}

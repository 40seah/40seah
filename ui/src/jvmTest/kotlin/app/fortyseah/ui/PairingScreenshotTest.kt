package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import app.fortyseah.data.sync.ShareResult
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.file_working
import app.fortyseah.design.res.setup_continue
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.scrollPageBy
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.inANewerFormat
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.how_to_sharing_1_detail
import app.fortyseah.ui.res.sharing_agree
import app.fortyseah.ui.res.sharing_agreement
import app.fortyseah.ui.res.sharing_code
import app.fortyseah.ui.res.sharing_code_hint
import app.fortyseah.ui.res.sharing_code_offline
import app.fortyseah.ui.res.sharing_different
import app.fortyseah.ui.res.sharing_ended
import app.fortyseah.ui.res.sharing_ends_other
import app.fortyseah.ui.res.sharing_new_code
import app.fortyseah.ui.res.sharing_replace
import app.fortyseah.ui.res.sharing_save_copy
import app.fortyseah.ui.res.sharing_scan_hint
import app.fortyseah.ui.res.sharing_share
import app.fortyseah.ui.res.sharing_show
import app.fortyseah.ui.res.sharing_show_code
import app.fortyseah.ui.res.sharing_stop_sharing
import app.fortyseah.ui.res.sharing_unreachable
import app.fortyseah.ui.res.welcome_other_phone
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.CodeScanner
import app.fortyseah.ui.settings.LOOK_EVERY
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.setup.FirstRun
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes

/** Pairing two synthetic phones on screen, from Settings and on the first run. Time moves only by [pass]. */
@OptIn(ExperimentalCoroutinesApi::class)
class PairingScreenshotTest : ScreenshotTests() {
    /** A phone whose camera sees the codes that [sees] gives, at once; with none it stays open. Null refuses it. */
    private class CameraPhone(
        override val canScan: Boolean = true,
        canPickFiles: Boolean = true,
    ) : ReminderPhone(notificationsAllowed = false, canChooseLanguage = true, canPickFiles = canPickFiles) {
        var opened = 0
        var sees: () -> List<String>? = { emptyList() }
        var seesNow: (String) -> Unit = {}
        var failsNow: () -> Unit = {}
        var askedForReminders = 0

        @Composable
        override fun CodeCamera(
            onRead: (String) -> Unit,
            onFailed: (refused: Boolean) -> Unit,
            modifier: Modifier,
        ) {
            Box(modifier.semantics { contentDescription = CAMERA })
            LaunchedEffect(Unit) {
                opened++
                seesNow = onRead
                failsNow = { onFailed(false) }
                sees()?.forEach(onRead) ?: onFailed(true)
            }
        }

        override fun requestNotifications() {
            askedForReminders++
        }
    }

    private val waits = UnconfinedTestDispatcher()
    private val couple = Couple()
    private val relay = couple.relay
    private val camera = CameraPhone()
    private val hisPlatform = CameraPhone()
    private val herModel by lazy {
        appOn(couple.herPhone, couple.clock, camera, waits) {
            planned++
            null
        }
    }
    private val hisModel by lazy { appOn(couple.hisPhone, couple.clock, hisPlatform, waits) }

    /** How often her reminders were planned after what sharing did. */
    private var planned = 0

    private fun <T> onPage(
        model: AppModel,
        kind: CardKind = CardKind.SHARING,
        act: AppScene.() -> T,
    ): T = drawnStill(model.apply { openSharing(kind) }, waits, act)

    /** Time passes on both phones, long enough at a step for one look at the server. */
    private fun AppScene.pass(time: Duration) =
        repeat((time / LOOK_EVERY).toInt()) {
            couple.clock.advance(LOOK_EVERY)
            waits.advance(LOOK_EVERY)
            render()
        }

    /** The code drawn in [pixels], square by square: black on white, whole, with its margin, and not mirrored. */
    private fun codeIn(pixels: Bitmap): String {
        // Nothing else on a page is quite black.
        val black = { x: Int, y: Int -> pixels.getColor(x, y) == Color.BLACK }
        val (rows, columns) = (0 until pixels.height).toList() to (0 until pixels.width).toList()
        val drawn = rows.filter { y -> columns.any { x -> black(x, y) } }
        val (top, bottom) = drawn.first() to drawn.last()
        val left = columns.first { black(it, top) }
        // The top row starts with a finder, seven squares wide.
        val square = columns.drop(left).takeWhile { black(it, top) }.size / FINDER
        val size = (bottom - top + 1) / square
        val margin = 4 * square
        val right = left + size * square - 1
        listOf(left - margin to top - margin, right + margin to bottom + margin).forEach { (x, y) ->
            assertEquals(Color.WHITE, pixels.getColor(x, y), "the margin")
        }
        val bits = BitMatrix(size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (black(left + x * square + square / 2, top + y * square + square / 2)) bits.set(x, y)
            }
        }
        val read = Decoder().decode(bits)
        assertNull(read.other, "mirrored")
        assertEquals("M", read.ecLevel)
        return read.text
    }

    private fun AppScene.code() = pixels(::codeIn)

    private fun AppScene.showsCode() = string(Res.string.sharing_code) in icons()

    private fun AppScene.tapOn(vararg texts: StringResource) = texts.forEach { tap(string(it)) }

    /** She shares with the phone whose [code] this is, wherever her app is. */
    private fun sheScans(code: String) = runBlocking { herModel.sync.share(code) }

    @Test
    fun theCodeOnScreenReadsBack() =
        inEveryLanguage { language, rtl ->
            lightAndDark("pairing-code-$language", rtl, frames = SETTLING_FRAMES, read = { _, pixels ->
                assertEquals(ShareResult.SHARED, sheScans(codeIn(pixels)))
            }) { SettingCard(CardKind.SHARE_CODE, hisModel, hisPlatform) }
        }

    @Test
    fun theScreenStaysOnWhileTheCodeShows() {
        val stays =
            nodesDrawn(content = {
                SettingCard(CardKind.SHARE_CODE, hisModel, hisPlatform)
            }, frames = SETTLING_FRAMES) { node ->
                val named = string(Res.string.sharing_code) in descriptionsOf(node)
                node.layoutInfo.getModifierInfo().filter { named && it.modifier == Modifier.keepScreenOn() }
            }
        assertEquals(1, stays.size)
    }

    @Test
    fun nothingIsSentBeforeSheAgrees() =
        onPage(herModel) {
            tapOn(Res.string.sharing_share)
            assertTrue(string(Res.string.sharing_agreement) in texts())
            tapOn(DesignRes.string.cancel)
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
            tapOn(Res.string.sharing_share)
            assertEquals(emptyList(), relay.calls)
            assertEquals(0, camera.opened)
            tapOn(Res.string.sharing_agree)
            assertEquals(1, camera.opened)
            assertTrue(string(Res.string.sharing_scan_hint) in texts())
            assertTrue(string(Res.string.how_to_sharing_1_detail) in texts(), "a new phone has no Settings yet")
            assertEquals(emptyList(), relay.calls)
        }

    @Test
    fun oneScanSharesHerCalendar() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        onPage(herModel) {
            tapOn(Res.string.sharing_share, Res.string.sharing_agree)
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
            assertTrue("Sent, waiting for the other phone" in texts(), "${texts()}")
        }
    }

    @Test
    fun cancelIsOffOnceHerAnswerIsOnItsWay() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        val held = relay.holdRequests(Call.PUT_PAIRING)
        onPage(herModel, CardKind.SHARE_AGREE) {
            val (cancel, working) = string(DesignRes.string.cancel) to string(DesignRes.string.file_working)
            assertFalse(isOff(cancel) || working in texts())
            tapOn(Res.string.sharing_agree)
            assertTrue(isOff(cancel) && working in texts(), "${texts()}")
            pressBack()
            render()
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last(), "Back still leaves")
            held.complete(Unit)
        }
    }

    @Test
    fun aShareThatEndsAsItsPageSlidesAwayClosesNoOther() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        val held = relay.holdRequests(Call.PUT)
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            pressBack()
            held.complete(Unit)
            render()
            assertTrue(herModel.shares.on)
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
        }
    }

    @Test
    fun aShareTheAppLockCutOffIsForTheSharingPageToSay() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        val held = relay.holdRequests(Call.PUT_PAIRING)
        herModel.setFlag(Flag.APP_LOCK, true)
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            lockAndUnlock()
            held.complete(Unit)
            render()
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
            assertTrue(string(Res.string.sharing_stop_sharing) in texts(), "${texts()}")
        }
    }

    /** She leaves the app for long enough that its lock is up as she comes back, and unlocks it. */
    private fun AppScene.lockAndUnlock() {
        herModel.leaveApp()
        couple.clock.advance(1.minutes)
        herModel.returnToApp()
        render()
        assertTrue(herModel.locked)
        herModel.unlock()
        render()
    }

    /** What the agreement says once [cause] made a scan of his code go wrong, on phones of their own. */
    private fun refusal(cause: PairingScreenshotTest.(code: String) -> List<String>?): List<String> =
        PairingScreenshotTest().run {
            val seen = cause(runBlocking { couple.hisSharing.newCode() }.text)
            camera.sees = { seen }
            onPage(herModel, CardKind.SHARE_AGREE) {
                val before = texts()
                tapOn(Res.string.sharing_agree)
                assertEquals(Page.Setting(CardKind.SHARE_AGREE), herModel.pages.stack.last())
                assertFalse(couple.herSharing.on)
                assertFalse(isOff(string(Res.string.sharing_agree)), "she can try again")
                texts() - before.toSet()
            }
        }

    @Test
    fun eachWayPairingFailsHasItsText() {
        val fails =
            mapOf<ShareResult, Pair<String, PairingScreenshotTest.(String) -> List<String>?>>(
                ShareResult.NOT_A_CODE to ("This isn’t a sharing code." to { _ -> listOf("https://example.org") }),
                // The code's first letters hold its format.
                ShareResult.UPDATE_BOTH to
                    ("Update the app on both phones first." to { code -> listOf("Ag" + code.drop(2)) }),
                ShareResult.OTHER_SERVER to
                    (
                        "The other phone uses a different sync server. Set the same one on both phones first." to
                            { code ->
                                runBlocking { herModel.shares.useServer("https://sync.example") }
                                listOf(code)
                            }
                    ),
                ShareResult.SOMEONE_ANSWERED to
                    (
                        "Someone else answered this code. On the other phone, show a new code." to
                            { code ->
                                runBlocking { couple.anotherPhone().sharing.share(code) }
                                listOf(code)
                            }
                    ),
                ShareResult.NO_CONNECTION to
                    (
                        "Can’t reach the sync server. Check the connection and try again." to
                            { code -> listOf(code).also { relay.down = true } }
                    ),
                ShareResult.SERVER_BUSY to
                    (
                        "The sync server is busy. Try again later." to
                            { code -> listOf(code).also { relay.refuses = true } }
                    ),
                ShareResult.TOO_BIG to
                    (
                        "This calendar is too big to share." to
                            { code -> listOf(code).also { couple.sheAddsTooMuch() } }
                    ),
                ShareResult.PHONE_FAILED to
                    (
                        "This phone could not set up sharing. Restart it and try again." to
                            { code -> listOf(code).also { couple.herPhone.lock.busy = true } }
                    ),
            )
        val saysNothing = setOf(ShareResult.SHARED, ShareResult.WAITING, ShareResult.STOPPED)
        assertEquals(ShareResult.entries.toSet() - saysNothing, fails.keys)
        fails.forEach { (result, fail) -> assertEquals(listOf(fail.first), refusal(fail.second), "$result") }
        assertEquals(
            listOf("Allow the camera in the phone’s settings to scan the code."),
            refusal { null },
        )
        val without = appOn(couple.herPhone, couple.clock, CameraPhone(canScan = false), waits)
        onPage(without, CardKind.SHARE_AGREE) {
            assertTrue("Sharing needs a camera on this phone." in texts())
            assertFalse(string(Res.string.sharing_agree) in texts())
        }
    }

    @Test
    fun aLostAnswerIsForTheSharingPageToSay() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        relay.after = { relay.down = it == Call.PUT }
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
            assertTrue(
                texts().flatMap { it.lines() }.containsAll(
                    listOf(
                        "Changes are waiting to be sent.",
                        "Check the connection.",
                        string(Res.string.sharing_stop_sharing),
                    ),
                ),
                "${texts()}",
            )
        }
    }

    @Test
    fun leavingTheAgreementStopsTheSharing() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        camera.sees = { listOf(code) }
        val held = relay.holdRequests(Call.PUT)
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            assertTrue(isOff(string(Res.string.sharing_agree)))
            pressBack()
            render()
            held.complete(Unit)
            render()
            assertFalse(herModel.shares.on)
        }
    }

    @Test
    fun closingTheCameraChangesNothing() =
        onPage(herModel) {
            for (close in listOf({ tapOn(DesignRes.string.cancel) }, { pressBack() })) {
                tapOn(Res.string.sharing_share, Res.string.sharing_agree)
                close()
                render()
                assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
                assertFalse(CAMERA in icons())
            }
            assertEquals(emptyList(), relay.calls)
        }

    @Test
    fun aCodeSeenAsItsPageSlidesAwaySharesNothing() {
        val code = onPage(hisModel, CardKind.SHARE_CODE) { code() }
        val asked = relay.calls.size
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            pressBack()
            camera.seesNow(code)
            render()
            assertEquals(asked, relay.calls.size)
        }
    }

    /** Whether the window shows all of this, but for two pixels, as a scroll into view stops a little short. */
    private val SemanticsNode.whole get() = boundsInRoot.height >= size.height - 2

    /** On a small phone the agreement's button is a scroll away, and the page stays scrolled as it changes. */
    @Test
    fun theCameraAndWhatCameOfItComeIntoView() =
        TestWindow.TINY.run {
            val code = runBlocking { couple.hisSharing.newCode() }.text
            herModel.openSharing(CardKind.SHARE_AGREE)
            // With text at its largest, a failure takes more lines than "working" in its place did.
            val large = Density(1f, LARGEST_FONT)
            whileComposed(width, height, large, content = {
                SettingCard(CardKind.SHARE_AGREE, herModel, camera)
            }) {
                var time = it.settle(0)

                fun agree() {
                    it.scrollPageBy(height * 10f)
                    time = it.tapText(string(Res.string.sharing_agree), it.settle(time))
                }
                camera.sees = { null }
                agree()
                assertTrue(it.nodeShowing("Allow the camera in the phone’s settings to scan the code.").whole)
                camera.sees = { emptyList() }
                agree()
                assertTrue(it.nodeNamed(CAMERA).whole)
                val hint = it.nodeShowing(string(Res.string.sharing_scan_hint))
                assertTrue(SemanticsProperties.LiveRegion in hint.config, "a screen reader says it")
                val held = relay.holdRequests(Call.PUT)
                camera.seesNow(code)
                time = it.settle(time)
                assertTrue(it.nodeShowing(string(DesignRes.string.file_working)).whole)
                relay.down = true
                held.complete(Unit)
                time = it.settle(time)
                assertTrue(it.nodeShowing(string(Res.string.sharing_unreachable)).whole)
            }
        }

    @Test
    fun aCameraThatFailsCanBeTriedAgain() =
        onPage(herModel, CardKind.SHARE_AGREE) {
            repeat(2) {
                tapOn(Res.string.sharing_agree)
                assertTrue(CAMERA in icons())
                camera.failsNow()
                render()
                assertFalse(CAMERA in icons())
                assertTrue("The camera did not open. Try again." in texts(), "${texts()}")
            }
            assertEquals(2, camera.opened)
            assertEquals(emptyList(), relay.calls)
        }

    @Test
    fun theFirstCodeEndsTheScan() {
        assertEquals(listOf("This isn’t a sharing code."), refusal { code -> listOf("https://example.org", code) })
    }

    @Test
    fun aCameraTheAppLockClosedCanBeOpenedAgain() {
        herModel.setFlag(Flag.APP_LOCK, true)
        onPage(herModel, CardKind.SHARE_AGREE) {
            tapOn(Res.string.sharing_agree)
            lockAndUnlock()
            assertFalse(CAMERA in icons())
            assertFalse(isOff(string(Res.string.sharing_agree)) || string(DesignRes.string.file_working) in texts())
            tapOn(Res.string.sharing_agree)
            assertEquals(2, camera.opened)
            assertEquals(emptyList(), relay.calls)
        }
    }

    @Test
    fun sheSeesTheMatchWhileStillTogether() {
        val code = runBlocking { hisModel.shares.newCode() }
        sheScans(code.text)
        onPage(herModel) {
            pass(6.seconds)
            relay.down = true
            pass(3.seconds)
            assertEquals(SharingLine.NOT_CHECKED, herModel.line)
            relay.down = false
            runBlocking { hisModel.shares.lookForCalendar(code) }
            pass(3.seconds)
            assertTrue("Both phones match" in texts(), "${texts()}")
            relay.calls.clear()
            pass(1.minutes)
            assertEquals(emptyList(), relay.calls)
        }
    }

    @Test
    fun herAnswerGoesByItselfOnceTheConnectionIsBack() {
        val code = runBlocking { couple.shareUnsent() }
        relay.down = true
        onPage(herModel) {
            assertEquals(SharingLine.WAITING, herModel.line)
            relay.down = false
            pass(3.seconds)
            assertEquals(ShowResult.SHOWN, runBlocking { hisModel.shares.lookForCalendar(code) })
        }
    }

    @Test
    fun aChangeThatCannotBeSentIsNotTriedAgainAndAgain() {
        runBlocking { couple.pair() }
        couple.sheAdds()
        relay.down = true
        onPage(herModel) {
            assertEquals(SharingLine.WAITING, herModel.line)
            relay.calls.clear()
            pass(1.minutes)
            assertEquals(emptyList(), relay.calls)
        }
    }

    @Test
    fun sheStopsLookingAfterTwoMinutes() {
        sheScans(runBlocking { couple.hisSharing.newCode() }.text)
        onPage(herModel) {
            relay.calls.clear()
            planned = 0
            pass(2.minutes)
            assertEquals(0, planned, "nothing changed")
            assertEquals(40, relay.calls.count { it == Call.GET })
            assertEquals(SharingLine.SENT, herModel.line)
            relay.calls.clear()
            pass(1.minutes)
            assertEquals(emptyList(), relay.calls)
        }
    }

    @Test
    fun herLookGoesOnThoughWhatItFindsChangesThePage() {
        val code = runBlocking { couple.hisSharing.newCode() }
        sheScans(code.text)
        onPage(herModel) {
            assertEquals(ShowResult.SHOWN, runBlocking { couple.hisSharing.lookForCalendar(code) })
            val held = relay.holdRequests(Call.HAS)
            pass(LOOK_EVERY)
            assertEquals(SharingLine.MATCHED, herModel.line, "his receipt is read, and the look is not over")
            held.complete(Unit)
            render()
            assertEquals(couple.clock.now(), herModel.shares.status().tried)
        }
    }

    @Test
    fun aDifferentPhoneIsAskedAboutFirst() {
        runBlocking { couple.pair() }
        onPage(herModel) {
            tapOn(Res.string.sharing_different)
            assertTrue("This ends sharing with the other phone." in texts())
            tapOn(DesignRes.string.cancel)
            assertEquals(Page.Setting(CardKind.SHARING), herModel.pages.stack.last())
            // The question's own button is on the layer on top.
            tapOn(Res.string.sharing_different, Res.string.sharing_different)
            assertFalse(string(Res.string.sharing_ends_other) in texts())
            assertEquals(Page.Setting(CardKind.SHARE_AGREE), herModel.pages.stack.last())
        }
        assertEquals(SharingLine.MATCHED, herModel.line, "until its code is scanned")
    }

    @Test
    fun theCodeGoesAfterFiveMinutes() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            val first = code()
            pass(5.minutes - 3.seconds)
            assertTrue(showsCode())
            assertFalse(string(Res.string.sharing_new_code) in texts())
            pass(3.seconds)
            assertFalse(showsCode())
            assertFalse(string(Res.string.sharing_code_hint) in texts())
            relay.calls.clear()
            pass(1.minutes)
            assertEquals(emptyList(), relay.calls)
            tapOn(Res.string.sharing_new_code)
            assertNotEquals(first, code())
            assertFalse(string(Res.string.sharing_new_code) in texts())
        }

    @Test
    fun theCodeGoesByTheClockThoughThePhoneSlept() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            couple.clock.advance(5.minutes)
            assertTrue(showsCode())
            waits.advance(LOOK_EVERY)
            render()
            assertFalse(showsCode())
            assertTrue(string(Res.string.sharing_new_code) in texts())
        }

    @Test
    fun theCodeGoesInTimeThoughALookHangs() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            val _ = relay.holdRequests(Call.PAIRING)
            pass(5.minutes - 3.seconds)
            assertTrue(showsCode())
            pass(3.seconds)
            assertFalse(showsCode())
            assertTrue(string(Res.string.sharing_new_code) in texts())
        }

    @Test
    fun leavingTheCodePageForgetsItsKey() =
        onPage(hisModel) {
            tapOn(Res.string.sharing_show)
            val first = code()
            sheScans(first)
            // He leaves while his phone reads her answer.
            val held = relay.holdRequests(Call.PAIRING)
            pass(3.seconds)
            pressBack()
            render()
            relay.before = {}
            held.complete(Unit)
            pass(9.seconds)
            assertFalse(hisModel.viewing)
            tapOn(Res.string.sharing_show)
            assertNotEquals(first, code())
            pass(9.seconds)
            assertFalse(hisModel.viewing)
        }

    @Test
    fun aPhoneWithEntriesAsksBeforeReplacingThem() {
        val own = couple.heHasHisOwn()
        onPage(hisModel) {
            tapOn(Res.string.sharing_show)
            assertTrue("This phone’s own calendar will be replaced by the one from the other phone." in texts())
            tapOn(DesignRes.string.cancel)
            assertEquals(Page.Setting(CardKind.SHARING), hisModel.pages.stack.last())
            tapOn(Res.string.sharing_show, Res.string.sharing_save_copy)
            assertEquals(Page.Setting(CardKind.EXPORT), hisModel.pages.stack.last())
            pressBack()
            render()
            assertFalse(showsCode())
            assertEquals(emptyList(), relay.calls)
            tapOn(Res.string.sharing_show_code)
            sheScans(code())
            assertEquals(listOf(own), couple.hisEntries(), "until hers comes")
            pass(3.seconds)
            assertEquals(couple.hers.changeLog.current(), couple.his.changeLog.current())
            assertEquals<List<Page>>(listOf(Page.Home(Tab.Today)), hisModel.pages.stack.toList())
        }
    }

    @Test
    fun aPhoneThatCannotSaveAFileIsNotToldTo() {
        couple.heHasHisOwn()
        val model = appOn(couple.hisPhone, couple.clock, CameraPhone(canPickFiles = false), waits)
        onPage(model, CardKind.SHARE_CODE) {
            assertTrue(string(Res.string.sharing_replace) in texts())
            assertFalse(string(Res.string.sharing_save_copy) in texts())
        }
    }

    @Test
    fun aFailedPairingKeepsHisOwnCalendar() {
        val spoils =
            mapOf<String, (ByteArray) -> ByteArray>(
                "Someone else answered this code. Show a new code." to { it.copyOf().apply { this[size - 1]++ } },
                "Update the app on this phone, then show a new code." to { it.inANewerFormat() },
            )
        val own = couple.heHasHisOwn()
        onPage(hisModel, CardKind.SHARE_CODE) {
            tapOn(Res.string.sharing_show_code)
            spoils.forEach { (says, spoil) ->
                sheScans(code())
                relay.files.entries
                    .last()
                    .run { setValue(spoil(value)) }
                pass(3.seconds)
                assertTrue(says in texts(), "${texts()}")
                assertFalse(showsCode())
                assertEquals(listOf(own), couple.hisEntries())
                tapOn(Res.string.sharing_new_code)
                assertFalse(says in texts())
            }
        }
        assertFalse(hisModel.viewing)
    }

    @Test
    fun aPhoneThatFailsForAMomentGoesOnWithItsCode() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            sheScans(code())
            couple.hisPhone.lock.busy = true
            pass(3.seconds)
            assertTrue("This phone could not set up sharing. Restart it and try again." in texts(), "${texts()}")
            assertTrue(showsCode())
            couple.hisPhone.lock.busy = false
            pass(3.seconds)
            assertTrue(hisModel.viewing)
        }

    @Test
    fun theCodeStaysAsItIsWhileItsPageSlidesAway() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            sheScans(code())
            waits.advance(3.seconds)
            render(frames = 3)
            assertTrue(hisModel.viewing && showsCode())
            assertFalse(string(Res.string.sharing_new_code) in texts())
        }

    @Test
    fun herPhoneIsAnsweredThoughTheCodePageCloses() =
        onPage(hisModel, CardKind.SHARE_CODE) {
            sheScans(code())
            val held = relay.holdRequests(Call.PUT)
            pass(3.seconds)
            assertEquals<List<Page>>(listOf(Page.Home(Tab.Today)), hisModel.pages.stack.toList())
            held.complete(Unit)
            runBlocking { herModel.sync.sync() }
            assertEquals(SharingLine.MATCHED, herModel.line)
        }

    @Test
    fun withNoServerThereIsNoCode() =
        onPage(hisModel) {
            relay.down = true
            tapOn(Res.string.sharing_show)
            assertTrue("Connect to the internet to show the code." in texts(), "${texts()}")
            relay.down = false
            relay.refuses = true
            tapOn(Res.string.sharing_new_code)
            assertTrue("The sync server is busy. Try again later." in texts(), "${texts()}")
            assertFalse(string(Res.string.sharing_code_offline) in texts() || showsCode())
            assertFalse(string(Res.string.sharing_code_hint) in texts())
            relay.refuses = false
            tapOn(Res.string.sharing_new_code)
            assertTrue(showsCode())
        }

    /** What the phone was told, as a calendar came or a sync ended: whether anything still waited to be sent. */
    private val told = mutableListOf<Boolean>()

    /** His app, new on his phone. */
    private val newApp by lazy {
        var app: AppModel? = null
        appOn(couple.hisPhone, couple.clock, hisPlatform, waits, setUp = false) {
            told += checkNotNull(app).shares.plan().soon
            null
        }.also { app = it }
    }

    /** From Welcome to the code, past his language and his city. */
    private fun AppScene.toTheCode() {
        render()
        tapOn(Res.string.welcome_other_phone)
        assertEquals(
            SetupStep.LANGUAGE to Progress(1, 3),
            newApp.setup.current!! to newApp.setup.progress(newApp.setup.current!!),
        )
        tapOn(DesignRes.string.setup_continue)
        newApp.locations.chooseDefaultPlace(brooklyn)
        render()
        assertEquals(
            SetupStep.WHERE to Progress(2, 3),
            newApp.setup.current!! to newApp.setup.progress(newApp.setup.current!!),
        )
        tapOn(DesignRes.string.setup_continue)
        assertEquals(
            SetupStep.CODE to Progress(3, 3),
            newApp.setup.current!! to newApp.setup.progress(newApp.setup.current!!),
        )
    }

    @Test
    fun theFirstRunCanGetACalendar() {
        drawingApp(newApp, waits = waits) {
            toTheCode()
            val code = code()
            planned = 0
            sheScans(code)
            assertEquals(1, planned)
            pass(3.seconds)
        }
        assertNull(newApp.setup.current)
        assertEquals<List<Page>>(listOf(Page.Home(Tab.Today)), newApp.pages.stack.toList())
        assertEquals(herModel.calendar.today()?.view, newApp.calendar.today()?.view)
        assertEquals(0, hisPlatform.askedForReminders)
        assertNull(newApp.offer())
        assertFalse(newApp.flag(Flag.PAST_PERIODS_OFFER))
        assertEquals(false, told.last(), "planned ahead once her phone was answered: $told")
    }

    @Test
    fun backFromTheCodeStartsACalendarOfHisOwn() {
        hisPlatform.memoryDriver = tourDriver
        drawingApp(newApp, waits = waits) {
            toTheCode()
            assertEquals(listOf(SetupStep.WELCOME, SetupStep.CODE), newApp.setup.stack)
            val code = code()
            assertFalse(pressBack())
            render()
            assertEquals(SetupStep.WELCOME, newApp.setup.current)
            sheScans(code)
            pass(9.seconds)
            tapOn(Res.string.welcome_start, DesignRes.string.setup_continue)
            assertEquals(
                SetupStep.MINHAG to Progress(2, 4),
                newApp.setup.current!! to newApp.setup.progress(newApp.setup.current!!),
            )
            tapOn(DesignRes.string.setup_continue, DesignRes.string.setup_continue)
            assertEquals(SetupStep.REMINDERS, newApp.setup.current)
        }
        newApp.nextStep()
        assertEquals(listOf(SetupStep.FINISH), newApp.setup.stack)
        newApp.setup.endSetup(SetupStep.FINISH)
        assertNull(newApp.setup.current)
        assertFalse(newApp.viewing)
        assertTrue(newApp.flag(Flag.PAST_PERIODS_OFFER))
    }

    @Test
    fun welcomeSaysOnceThatSharingWasStopped() {
        val ended = string(Res.string.sharing_ended)
        runBlocking {
            couple.pair(hisModel.shares)
            couple.herSharing.stop()
        }
        hisModel.sync.syncNow()
        drawingApp(hisModel, waits = waits) {
            render()
            assertEquals(SetupStep.WELCOME, hisModel.setup.current)
            assertTrue(ended in texts(), "${texts()}")
            tapOn(Res.string.welcome_start)
            pressBack()
            render()
            assertEquals(SetupStep.WELCOME, hisModel.setup.current)
            assertFalse(ended in texts())
        }
    }

    @Test
    fun aPhoneThatCannotShareIsOfferedNoCalendar() {
        val cannot = AppModel(couple.hisPhone.store, hisPlatform, couple.clock, phone = null)
        val texts = textsDrawn { FirstRun(SetupStep.WELCOME, cannot, hisPlatform, couple.clock.now()) }
        assertTrue(string(Res.string.welcome_start) in texts)
        assertFalse(string(Res.string.welcome_other_phone) in texts)
    }

    /** Every page of pairing: whole in every window, and in both themes. */
    @Test
    fun thePagesOfPairingAreWhole() {
        couple.heHasHisOwn()
        val fresh = appOn(couple.anotherPhone(), couple.clock, hisPlatform, setUp = false)
        val without = CameraPhone(canScan = false)
        val card = { kind: CardKind, model: AppModel, on: Platform ->
            @Composable { SettingCard(kind, model, on) }
        }
        val pages: Map<String, @Composable () -> Unit> =
            mapOf(
                "agree" to card(CardKind.SHARE_AGREE, herModel, camera),
                "scan" to
                    { CardPage(stringResource(CardKind.SHARE_AGREE.title), {}) { CodeScanner(camera, {}, {}, {}) } },
                "no-camera" to card(CardKind.SHARE_AGREE, herModel, without),
                "replace" to card(CardKind.SHARE_CODE, hisModel, hisPlatform),
                "card-code" to card(CardKind.SHARE_CODE, setUpModel(), hisPlatform),
                "welcome" to { FirstRun(SetupStep.WELCOME, fresh, hisPlatform, couple.clock.now()) },
                "step-code" to { FirstRun(SetupStep.CODE, fresh, hisPlatform, couple.clock.now()) },
            )
        wholeInEveryWindow("pairing", pages) { name, _, _, scene ->
            val scan = "-scan-" in name
            if (scan || "code" in name) {
                val _ = scene.settle(0)
                val square = scene.nodeNamed(if (scan) CAMERA else string(Res.string.sharing_code))
                assertTrue(square.whole, "$name: the whole of it is in the window")
                val hint =
                    scene.nodeShowing(string(if (scan) Res.string.sharing_scan_hint else Res.string.sharing_code_hint))
                assertTrue(square.positionInRoot.y < hint.positionInRoot.y, name)
            }
        }
        // A share that waits for the server.
        val code = runBlocking { couple.hisSharing.newCode() }.text
        camera.sees = { listOf(code) }
        herModel.openSharing(CardKind.SHARE_AGREE)
        val _ = relay.holdRequests(Call.PUT)
        inEveryLanguage { language, rtl ->
            pages.forEach { (name, page) ->
                lightAndDark("pairing-$name-$language", rtl, frames = SETTLING_FRAMES, content = page)
            }
            val agree = pages.getValue("agree")
            val button = middleOf(rtl, agree) { string(Res.string.sharing_agree) in textsOf(it) }
            lightAndDark("pairing-busy-$language", rtl, tap = button, frames = SETTLING_FRAMES, content = agree)
        }
        relay.down = true
        inEveryLanguage { language, rtl ->
            lightAndDark("pairing-offline-$language", rtl, frames = SETTLING_FRAMES, content = pages["step-code"]!!)
        }
    }

    /** A phone set up with no entry of its own. */
    private fun setUpModel() = appOn(couple.anotherPhone(), couple.clock, hisPlatform, waits)

    private companion object {
        const val FINDER = 7
        const val CAMERA = "camera"
    }
}

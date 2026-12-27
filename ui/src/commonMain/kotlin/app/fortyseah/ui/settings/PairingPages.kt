package app.fortyseah.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import app.fortyseah.data.sync.RelayUnreachable
import app.fortyseah.data.sync.ShareResult
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.data.sync.ShownCode
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.QrCode
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.codeSquare
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.file_working
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Page
import app.fortyseah.ui.PhoneScanner
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.how_to_sharing_1_detail
import app.fortyseah.ui.res.sharing_agree
import app.fortyseah.ui.res.sharing_agreement
import app.fortyseah.ui.res.sharing_answered_hers
import app.fortyseah.ui.res.sharing_answered_his
import app.fortyseah.ui.res.sharing_busy_later
import app.fortyseah.ui.res.sharing_camera_failed
import app.fortyseah.ui.res.sharing_camera_refused
import app.fortyseah.ui.res.sharing_code
import app.fortyseah.ui.res.sharing_code_hint
import app.fortyseah.ui.res.sharing_code_offline
import app.fortyseah.ui.res.sharing_new_code
import app.fortyseah.ui.res.sharing_no_camera
import app.fortyseah.ui.res.sharing_not_a_code
import app.fortyseah.ui.res.sharing_other_server
import app.fortyseah.ui.res.sharing_phone_failed
import app.fortyseah.ui.res.sharing_replace
import app.fortyseah.ui.res.sharing_save_copy
import app.fortyseah.ui.res.sharing_scan_hint
import app.fortyseah.ui.res.sharing_show_code
import app.fortyseah.ui.res.sharing_status_too_big
import app.fortyseah.ui.res.sharing_unreachable
import app.fortyseah.ui.res.sharing_update_both_first
import app.fortyseah.ui.res.sharing_update_new_code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes

/** How often each phone looks for what the other one sent, while the two are together. */
internal val LOOK_EVERY = 3.seconds

/** What the other phone will see. Once she agrees, the camera scans its code and this phone's calendar is shared. */
@Composable
internal fun ShareAgreement(
    model: AppModel,
    platform: PhoneScanner,
    onDone: () -> Unit,
) {
    if (!platform.canScan) return Note(stringResource(Res.string.sharing_no_camera))
    val scope = rememberCoroutineScope()
    // Not saved: a page drawn again, as after the app lock, is ready for another try.
    var scanning by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<StringResource?>(null) }

    suspend fun share(code: String) {
        // Stopped with this page, as by the app lock: the Sharing page says whether it was sent or sharing is off.
        var says: StringResource? = null
        try {
            says = model.sync.share(code).failure
        } finally {
            busy = false
            failed = says
            if (says == null) onDone()
        }
    }
    if (scanning) {
        return CodeScanner(platform, onRead = { code ->
            // The first code ends it, though the camera may see more, or one as its closed page slides away.
            if (scanning && model.pages.stack.last() == Page.Setting(Card(CardKind.SHARE_AGREE))) {
                scanning = false
                busy = true
                scope.launch { share(code) }
            }
        }, onFailed = { refused ->
            scanning = false
            failed = if (refused) Res.string.sharing_camera_refused else Res.string.sharing_camera_failed
        }, onClose = onDone)
    }
    Agreement(Res.string.sharing_agreement, Res.string.sharing_agree, !busy, onAgree = {
        scanning = true
    }, onCancel = onDone)
    Says(if (busy) DesignRes.string.file_working else failed)
}

/** What the camera sees, until it reads the code on the other phone, and how to show that code. */
@Composable
internal fun CodeScanner(
    platform: PhoneScanner,
    onRead: (String) -> Unit,
    onFailed: (refused: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    WithHint(Res.string.sharing_scan_hint) {
        platform.CodeCamera(
            onRead,
            onFailed,
            it.background(color(LocalPalette.current.surfaceMuted)).codeSquare(),
        )
    }
    Note(stringResource(Res.string.how_to_sharing_1_detail))
    QuietButton(stringResource(DesignRes.string.cancel), onClose, Modifier.fillMaxWidth())
}

/** This phone's code, once he agrees that the calendar already here, if there is one, gives way to hers. */
@Composable
internal fun ShareCodePage(
    model: AppModel,
    onCancel: () -> Unit,
) {
    var agreed by rememberSaveable { mutableStateOf(!model.hasEntries) }
    if (agreed) return CodeToScan(model)
    Agreement(
        Res.string.sharing_replace,
        Res.string.sharing_show_code,
        onAgree = { agreed = true },
        onCancel = onCancel,
    ) {
        if (model.offers(CardKind.EXPORT)) {
            Section(null) {
                ListRow(stringResource(Res.string.sharing_save_copy), onClick = {
                    model.pages.open(Card(CardKind.EXPORT))
                })
            }
        }
    }
}

/** What has to be agreed to first: its [text], [more] about it, and the two answers, off unless [enabled]. */
@Composable
private fun Agreement(
    text: StringResource,
    agree: StringResource,
    enabled: Boolean = true,
    onAgree: () -> Unit,
    onCancel: () -> Unit,
    more: @Composable () -> Unit = {},
) {
    Note(stringResource(text))
    more()
    MainButton(stringResource(agree), onAgree, enabled, afterFields = true)
    QuietButton(stringResource(DesignRes.string.cancel), onCancel, Modifier.fillMaxWidth(), enabled = enabled)
}

/** What went wrong or is going on, if anything. */
@Composable
private fun Says(text: StringResource?) {
    if (text != null) key(text) { Note(stringResource(text), Modifier.sayChanges().inView()) }
}

/** Scrolls the page to this as it appears, as large text above may leave it no room. */
@Composable
private fun Modifier.inView(): Modifier {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        // A frame on, as until then it has no place.
        withFrameNanos { }
        place.bringIntoView()
    }
    return bringIntoViewRequester(place)
}

/** What one phone holds up to the other, drawn by [square] and seen whole, over the [hint] that says how. */
@Composable
private fun WithHint(
    hint: StringResource,
    square: @Composable (Modifier) -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(vertical = Space.Large), Alignment.Center) { square(Modifier.inView()) }
    Note(stringResource(hint), Modifier.sayChanges())
}

/**
 * A code for her phone to scan, until it is too old, and a look for her calendar every few seconds: as it comes, the
 * model closes this page. Leaving the page forgets the code's key.
 */
@Composable
internal fun CodeToScan(model: AppModel) {
    val sharing = model.sharing ?: return
    var attempt by remember { mutableIntStateOf(0) }
    var over by remember(attempt) { mutableStateOf(false) }
    var code by remember(attempt) { mutableStateOf<ShownCode?>(null) }
    var failed by remember(attempt) { mutableStateOf<StringResource?>(null) }
    LaunchedEffect(attempt) {
        var result = ShowResult.NOTHING_YET
        try {
            val shown = sharing.newCode().also { code = it }
            // Ends a look that hangs. The clock is asked too, as this stands still while the phone sleeps.
            launch { delay(shown.until - model.now()).also { this@LaunchedEffect.cancel() } }
            do {
                delay(LOOK_EVERY)
                result = model.sync.lookForCalendar(shown)
                failed = result.failure
                // A phone that failed for a moment can still use its code.
                val waits = result == ShowResult.NOTHING_YET || result == ShowResult.PHONE_FAILED
            } while (waits && model.now() < shown.until)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed =
                when ((e as? RelayUnreachable)?.refused) {
                    true -> Res.string.sharing_busy_later
                    false -> Res.string.sharing_code_offline
                    null -> Res.string.sharing_phone_failed
                }
        } finally {
            code?.forget()
            // As her calendar comes, the page slides away as it is.
            over = result != ShowResult.SHOWN
        }
    }
    code?.takeUnless { over }?.let { shown ->
        WithHint(Res.string.sharing_code_hint) {
            QrCode(shown.text, stringResource(Res.string.sharing_code), it.keepScreenOn())
        }
    }
    Says(failed)
    when {
        over -> MainButton(stringResource(Res.string.sharing_new_code), { attempt++ }, afterFields = true)
        code == null -> Note(stringResource(DesignRes.string.file_working))
    }
}

/** What the page says of it; null when there is nothing to say, or the Sharing page says it. */
private val ShareResult.failure: StringResource?
    get() =
        when (this) {
            ShareResult.SHARED, ShareResult.WAITING, ShareResult.STOPPED -> null
            ShareResult.NOT_A_CODE -> Res.string.sharing_not_a_code
            ShareResult.UPDATE_BOTH -> Res.string.sharing_update_both_first
            ShareResult.OTHER_SERVER -> Res.string.sharing_other_server
            ShareResult.SOMEONE_ANSWERED -> Res.string.sharing_answered_hers
            ShareResult.NO_CONNECTION -> Res.string.sharing_unreachable
            ShareResult.SERVER_BUSY -> Res.string.sharing_busy_later
            ShareResult.TOO_BIG -> Res.string.sharing_status_too_big
            ShareResult.PHONE_FAILED -> Res.string.sharing_phone_failed
        }

private val ShowResult.failure: StringResource?
    get() =
        when (this) {
            ShowResult.NOTHING_YET, ShowResult.SHOWN -> null
            ShowResult.SOMEONE_ANSWERED -> Res.string.sharing_answered_his
            ShowResult.UPDATE_THIS -> Res.string.sharing_update_new_code
            ShowResult.PHONE_FAILED -> Res.string.sharing_phone_failed
        }

package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.file_working
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.Scan
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.QrCode
import app.fortyseah.ui.parts.QuietButton
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.sayChanges
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.sharing_agree
import app.fortyseah.ui.res.sharing_agreement
import app.fortyseah.ui.res.sharing_answered_hers
import app.fortyseah.ui.res.sharing_answered_his
import app.fortyseah.ui.res.sharing_busy_later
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
import app.fortyseah.ui.theme.Space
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
    platform: Platform,
    onDone: () -> Unit,
) {
    if (!platform.canScan) return Note(stringResource(Res.string.sharing_no_camera))
    val scope = rememberCoroutineScope()
    val hint = stringResource(Res.string.sharing_scan_hint)
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<StringResource?>(null) }

    fun done(says: StringResource?) {
        busy = false
        failed = says
        if (says == null) onDone()
    }

    suspend fun share(code: String) {
        // Stopped with this page, as by the app lock, it may have been sent: the Sharing page says so.
        var says: StringResource? = null
        try {
            says = model.share(code).failure
        } finally {
            done(says)
        }
    }
    Agreement(Res.string.sharing_agreement, Res.string.sharing_agree, !busy, onAgree = {
        busy = true
        failed = null
        platform.scan(hint) { scan ->
            when (scan) {
                is Scan.Read -> scope.launch { share(scan.text) }
                Scan.Refused -> done(Res.string.sharing_camera_refused)
                Scan.Closed -> done(null)
            }
        }
    }, onCancel = onDone)
    if (busy) Note(stringResource(DesignRes.string.file_working), Modifier.sayChanges())
    Failure(failed)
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
                    model.open(Card(CardKind.EXPORT))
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

/** What went wrong, if anything did. */
@Composable
private fun Failure(says: StringResource?) {
    if (says != null) Note(stringResource(says), Modifier.sayChanges())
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
                result = model.lookForCalendar(shown)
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
    code?.takeUnless { over }?.let {
        val inView = remember { BringIntoViewRequester() }
        LaunchedEffect(it) {
            // Large text above may leave it no room. A frame on, as until then it has no place.
            withFrameNanos { }
            inView.bringIntoView()
        }
        Box(Modifier.fillMaxWidth().padding(vertical = Space.Large), Alignment.Center) {
            QrCode(
                it.text,
                stringResource(Res.string.sharing_code),
                Modifier.bringIntoViewRequester(inView).keepScreenOn(),
            )
        }
        Note(stringResource(Res.string.sharing_code_hint))
    }
    Failure(failed)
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

package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.data.sync.Failure
import app.fortyseah.data.sync.STANDARD_RELAY
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.data.sync.SharingStatus
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.ChoiceSection
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.LineField
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.res.file_working
import app.fortyseah.design.res.ok
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.lead_1h
import app.fortyseah.ui.res.sharing_check_connection
import app.fortyseah.ui.res.sharing_different
import app.fortyseah.ui.res.sharing_ends_other
import app.fortyseah.ui.res.sharing_every_hours
import app.fortyseah.ui.res.sharing_explain
import app.fortyseah.ui.res.sharing_how_often
import app.fortyseah.ui.res.sharing_last_checked
import app.fortyseah.ui.res.sharing_last_tried
import app.fortyseah.ui.res.sharing_last_updated
import app.fortyseah.ui.res.sharing_now
import app.fortyseah.ui.res.sharing_offline
import app.fortyseah.ui.res.sharing_open_hers
import app.fortyseah.ui.res.sharing_remove_now
import app.fortyseah.ui.res.sharing_server_busy
import app.fortyseah.ui.res.sharing_server_own
import app.fortyseah.ui.res.sharing_server_standard
import app.fortyseah.ui.res.sharing_stop
import app.fortyseah.ui.res.sharing_stop_failed
import app.fortyseah.ui.res.sharing_stop_hers
import app.fortyseah.ui.res.sharing_stop_his
import app.fortyseah.ui.res.sharing_stop_sharing
import app.fortyseah.zmanim.ui.text.minutesText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZoneContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The Sharing page, one for both phones: how sharing stands, which it checks as it opens, and what can be done. */
@Composable
fun SharingPage(model: AppModel) {
    val sharing = model.sharing ?: return
    LaunchedEffect(Unit) { model.syncNow() }
    // Read again whenever a sync or a stop is done.
    val status = remember(model.revision) { sharing.status() }
    if (status.line == SharingLine.OFF) {
        Note(stringResource(Res.string.sharing_explain))
    } else {
        StatusCard(status)
        if (status.line == SharingLine.NOT_RECEIVED) {
            MainButton(stringResource(DesignRes.string.ok), model::sawNotReceived, afterFields = true)
        } else if (model.syncs) {
            val now = stringResource(if (model.syncing) DesignRes.string.file_working else Res.string.sharing_now)
            MainButton(now, model::syncNow, !model.syncing, afterFields = true)
        }
    }
    // Every few seconds for two minutes, while the two may still be together: her answer to his code, then his receipt.
    if (sharing.answering || status.line == SharingLine.SENT || status.line == SharingLine.NOT_CHECKED) {
        LaunchedEffect(Unit) {
            repeat((2.minutes / LOOK_EVERY).toInt()) {
                delay(LOOK_EVERY)
                model.sync()
            }
        }
    }
    val server = sharing.server
    // Until either of them stops, his phone checks for changes.
    val checked = sharing.goesOn
    val open = { kind: CardKind -> { model.open(Card(kind)) } }
    Section(null) {
        if (!checked && !model.viewing) CardRow(CardKind.SHARE_AGREE, onClick = open(CardKind.SHARE_AGREE))
        if (!sharing.on) CardRow(CardKind.SHARE_CODE, onClick = open(CardKind.SHARE_CODE))
        if (checked && model.viewing && server.isNotEmpty()) {
            CardRow(CardKind.SYNC_EVERY, everyText(sharing.every), onClick = open(CardKind.SYNC_EVERY))
        }
        CardRow(
            CardKind.SYNC_SERVER,
            detail = server.ifEmpty { STANDARD_RELAY },
            onClick = open(CardKind.SYNC_SERVER).takeUnless { sharing.on },
        )
    }
    if (!sharing.on) return
    var stopFailed by remember { mutableStateOf(false) }
    val stop = { stopFailed = !model.stopSharing() }
    when {
        checked -> {
            Note(stringResource(Res.string.sharing_how_often, everyText(sharing.every)))
            if (model.viewing) {
                AskedRow(Res.string.sharing_stop, Res.string.sharing_stop_his, stop)
            } else {
                AskedRow(Res.string.sharing_different, Res.string.sharing_ends_other, open(CardKind.SHARE_AGREE))
                AskedRow(Res.string.sharing_stop_sharing, Res.string.sharing_stop_hers, stop)
            }
        }

        model.viewing -> {
            ActionRow(stringResource(Res.string.sharing_remove_now), model::removeNow)
        }

        // He stopped, so there is nothing to ask her.
        else -> {
            ActionRow(stringResource(Res.string.sharing_stop_sharing), stop)
        }
    }
    if (stopFailed) Note(stringResource(Res.string.sharing_stop_failed), Modifier.sayChanges())
}

/** A row that does what its [title] says, once she or he has read in [says] what comes of it. */
@Composable
private fun AskedRow(
    title: StringResource,
    says: StringResource,
    onConfirm: () -> Unit,
) {
    val name = stringResource(title)
    val ask = askFirst<Unit>(name, name, { listOf(stringResource(says)) }) { onConfirm() }
    ActionRow(name) { ask(Unit) }
}

/** The one line of [status], and under it why a try failed, how old the calendar here is and when the last try was. */
@Composable
internal fun StatusCard(status: SharingStatus) {
    @Composable
    fun Instant?.after(label: StringResource) =
        this?.let { stringResource(label, dateTimeText(it, TimeZoneContext.System.currentTimeZone())) }
    val under =
        listOfNotNull(
            when (status.why) {
                Failure.NO_ANSWER -> stringResource(Res.string.sharing_check_connection)
                Failure.REFUSED -> stringResource(Res.string.sharing_server_busy)
                Failure.PHONE, null -> null
            },
            status.at.after(Res.string.sharing_last_updated),
            status.tried.after(if (status.went) Res.string.sharing_last_checked else Res.string.sharing_last_tried),
            if (status.line == SharingLine.MAY_BE_OLD) stringResource(Res.string.sharing_open_hers) else null,
        )
    Section(null, Modifier.sayChanges()) {
        ListRow(
            stringResource(textNamed("sharing_status_${status.line.name.lowercase()}")),
            detail = under.joinToString("\n").ifEmpty { null },
        )
    }
}

/** The sync server: the standard one, or one's own, saved only once it has answered; then [onDone]. */
@Composable
fun SyncServerChoices(
    model: AppModel,
    onDone: () -> Unit,
) {
    val sharing = model.sharing ?: return
    val scope = rememberCoroutineScope()
    var own by rememberSaveable { mutableStateOf(sharing.server) }
    var trying by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun use(address: String) {
        if (trying) return
        trying = true
        failed = false
        scope.launch {
            if (sharing.useServer(address)) onDone() else failed = true
            trying = false
        }
    }

    ChoiceSection {
        ChoiceRow(
            stringResource(Res.string.sharing_server_standard),
            sharing.server.isEmpty(),
            { use("") },
            note = STANDARD_RELAY,
        )
    }
    LineField(own, stringResource(Res.string.sharing_server_own)) { own = it }
    MainButton(
        stringResource(Res.string.entry_save),
        { use(own.trim()) },
        enabled = own.isNotBlank() && !trying,
        afterFields = true,
    )
    if (failed) Note(stringResource(Res.string.sharing_offline))
}

/** How often this phone checks for a new calendar in the background, over a server of one's own. */
@Composable
fun SyncEveryChoices(
    model: AppModel,
    onDone: () -> Unit,
) {
    val sharing = model.sharing ?: return
    Choices(listOf(15.minutes, 1.hours, 4.hours, 12.hours), sharing.every, { everyText(it) }) {
        sharing.every = it
        onDone()
    }
}

/** "15 minutes", "1 hour" or "4 hours". */
@Composable
private fun everyText(every: Duration): String =
    when {
        every < 1.hours -> minutesText(every.inWholeMinutes.toInt())
        every == 1.hours -> stringResource(Res.string.lead_1h)
        else -> stringResource(Res.string.sharing_every_hours, every.inWholeHours.toString())
    }

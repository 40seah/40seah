package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.two_parts
import app.fortyseah.ui.parts.IconAction
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.sharing_not_synced
import app.fortyseah.ui.res.sharing_title
import app.fortyseah.ui.theme.LineIcon
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** The icon on Today while the phone shares, which opens the Sharing page; the [dot] is this phone's problem. */
@Composable
fun SyncIcon(
    dot: Boolean,
    onOpen: () -> Unit,
) {
    val title = stringResource(Res.string.sharing_title)
    val notSynced = stringResource(DesignRes.string.two_parts, title, stringResource(Res.string.sharing_not_synced))
    IconAction(LineIcon.SYNC, if (dot) notSynced else title, onOpen, dot = dot)
}

package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.theme.Sizes
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.PhoneIcon
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.icon_closes
import app.fortyseah.ui.res.icon_confirm
import app.fortyseah.ui.res.icon_explain
import app.fortyseah.ui.res.icon_store
import app.fortyseah.ui.res.icon_title
import org.jetbrains.compose.resources.stringResource

/** The App icon card, and setup's question: the icons to pick from. Where the app closes for it, it asks first. */
@Composable
fun AppIconChoices(
    model: AppModel,
    phone: PhoneIcon,
) {
    val current = model.rememberHomeIcon(phone) ?: return
    val askToClose =
        askFirst<HomeIcon>(
            { stringResource(Res.string.icon_title) },
            stringResource(Res.string.icon_confirm),
            { listOf(stringResource(Res.string.icon_closes)) },
            onConfirm = phone::changeIcon,
        )
    Note(stringResource(Res.string.icon_explain))
    Choices(
        HomeIcon.entries,
        current,
        { stringResource(it.title) },
        note = { if (it == HomeIcon.LETTERS) stringResource(Res.string.icon_store) else null },
        picture = { AppMark(it, Sizes.IconTile) },
        onPick = {
            when {
                it == current -> Unit
                phone.closesForIcon -> askToClose(it)
                else -> phone.changeIcon(it)
            }
        },
    )
}

/** The icon the app has on this phone; null where it cannot be changed. */
@Composable
internal fun AppModel.rememberHomeIcon(phone: PhoneIcon): HomeIcon? = remember(revision) { phone.homeIcon }

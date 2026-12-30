package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.askFirst
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.PhoneIcon
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.parts.AppIcon
import app.fortyseah.ui.rememberFromPhone
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.icon_closes
import app.fortyseah.ui.res.icon_confirm
import app.fortyseah.ui.res.icon_store
import app.fortyseah.ui.res.icon_title
import org.jetbrains.compose.resources.stringResource

/** The App icon card, and setup's question: the icons to pick from. Where the app closes for it, it asks first. */
@Composable
fun AppIconChoices(
    model: AppModel,
    phone: PhoneIcon,
) {
    val current = model.rememberFromPhone { phone.homeIcon } ?: return
    val askToClose =
        askFirst<HomeIcon>(
            { stringResource(Res.string.icon_title) },
            stringResource(Res.string.icon_confirm),
            { listOf(stringResource(Res.string.icon_closes)) },
            onConfirm = phone::changeIcon,
        )
    Choices(
        HomeIcon.entries,
        current,
        { stringResource(it.title) },
        note = { if (it == HomeIcon.LETTERS) stringResource(Res.string.icon_store) else null },
        picture = { AppIcon(it) },
        onPick = {
            when {
                it == current -> Unit
                phone.closesForIcon -> askToClose(it)
                else -> phone.changeIcon(it)
            }
        },
    )
}

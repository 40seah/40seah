package app.fortyseah.ui.parts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.TitledNote
import app.fortyseah.design.parts.sunken
import app.fortyseah.engine.rules.Presets
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.testing_notice_body
import app.fortyseah.ui.res.testing_notice_title
import org.jetbrains.compose.resources.stringResource

/** Says the minhag presets are not yet reviewed by a rav, on a sunken card; draws nothing once they are. */
@Composable
fun TestingNotice(
    modifier: Modifier = Modifier,
    reviewed: Boolean = Presets.REVIEWED_BY_RAV,
) {
    if (reviewed) return
    TitledNote(
        stringResource(Res.string.testing_notice_title),
        stringResource(Res.string.testing_notice_body),
        modifier.fillMaxWidth().sunken(),
    )
}

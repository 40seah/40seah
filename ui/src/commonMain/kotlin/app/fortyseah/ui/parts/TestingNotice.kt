package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import app.fortyseah.engine.rules.Presets
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.testing_notice_body
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/** Says the minhag presets are not yet reviewed by a rav, in a quiet card; draws nothing once they are. */
@Composable
fun TestingNotice(
    modifier: Modifier = Modifier,
    reviewed: Boolean = Presets.REVIEWED_BY_RAV,
) {
    if (reviewed) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Corner.Card))
            .background(color(LocalPalette.current.surfaceMuted))
            .padding(vertical = Space.Small),
    ) {
        Text(
            stringResource(Res.string.testing_notice_title),
            style = MaterialTheme.typography.titleSmall,
            color = color(LocalPalette.current.text),
            modifier = Modifier.padding(horizontal = Space.Large, vertical = Space.Small),
        )
        Note(stringResource(Res.string.testing_notice_body))
    }
}

package app.fortyseah.zmanim.ui.place

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.LinkLine
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuestionPage
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.places.Place
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.change_location
import app.fortyseah.zmanim.ui.res.moved_plain
import app.fortyseah.zmanim.ui.res.moved_title
import app.fortyseah.zmanim.ui.res.where_title
import org.jetbrains.compose.resources.stringResource

/** The first run's question of the place, asked by its [choices]: the only way on is to pick one. */
@Composable
fun PlaceQuestion(
    progress: Progress?,
    onBack: (() -> Unit)?,
    choices: @Composable ColumnScope.() -> Unit,
) = QuestionPage(
    stringResource(Res.string.where_title),
    line = null,
    picture = { PictureIcon(SoftOutline.FOUR, LineIcon.PIN) },
    progress,
    onBack,
    onNext = {},
    enabled = false,
    content = choices,
)

/** [PlaceQuestion] once [place] is known, answered with its [times]; [onChange] asks for another. */
@Composable
fun PlaceAnswer(
    place: Place,
    progress: Progress?,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
    onChange: () -> Unit,
    times: @Composable () -> Unit,
) {
    // A place no city is near has no name to greet, and is called what its times call it.
    val city = place.label
    QuestionPage(
        city?.let { stringResource(Res.string.moved_title, it) } ?: placeName(place),
        city?.let { stringResource(Res.string.moved_plain, it) },
        picture = { PictureIcon(SoftOutline.FOUR, LineIcon.SUNSET) },
        progress,
        onBack,
        onNext,
    ) {
        times()
        LinkLine(stringResource(Res.string.change_location), rememberPastDoubleTap()(onChange))
    }
}

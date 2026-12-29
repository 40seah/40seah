package app.fortyseah.ui.today

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.ui.text.statusText
import app.fortyseah.zmanim.ui.place.Travel

/** What 40seah adds to the travel window: her seven days end sooner at the place she [moved] to, so she asks a rav. */
@Composable
internal fun TravelCaution(moved: Travel.Moved) =
    Text(plainTerms(statusText(StatusLine.Cautioned(Caution.SEVEN_DAYS_END_SOONER_HERE), moved.place)))

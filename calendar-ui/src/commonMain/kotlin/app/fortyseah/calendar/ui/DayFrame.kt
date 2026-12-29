package app.fortyseah.calendar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.fortyseah.calendar.ui.res.Res
import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.calendar.ui.res.day_previous
import app.fortyseah.design.parts.DetailText
import app.fortyseah.design.parts.namedActions
import app.fortyseah.design.parts.pagePadding
import app.fortyseah.design.text.dayTitleText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.design.theme.swipeToMove
import app.fortyseah.zmanim.CalendarDay
import org.jetbrains.compose.resources.stringResource

/**
 * What a tapped day opens to, in the sheet it is shown in: its dates and holiday, with an app's own [status] line under
 * them and [button] beside them, then its [content]. A swipe sideways goes to another day.
 */
@Composable
fun DayFrame(
    day: CalendarDay,
    onMove: (Int) -> Unit,
    status: String?,
    button: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rtl = layoutIsRtl()
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .swipeToMove(day.date, rtl, onMove)
            .namedActions(
                stringResource(Res.string.day_previous) to { onMove(-1) },
                stringResource(Res.string.day_next) to { onMove(1) },
            ).pagePadding(),
        verticalArrangement = Arrangement.spacedBy(Space.Large),
    ) {
        Row(Modifier.padding(horizontal = Space.Tight), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Tight)) {
                Text(
                    dayTitleText(day.date, day.hebrewDate),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
                holidayText(day)?.let { DetailText(it) }
                status?.let { DetailText(it) }
            }
            button()
        }
        content()
    }
}

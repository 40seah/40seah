package app.fortyseah.design.parts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.design.model.Progress

/**
 * Pages gone through in order by a button or a swipe, such as a tour's: a [StepPage]'s top and foot stay while the
 * pages move between them. Each [page] scrolls itself where it must.
 */
@Composable
fun StepPager(
    pager: PagerState,
    onBack: (() -> Unit)?,
    onSkip: (() -> Unit)?,
    bottom: @Composable () -> Unit,
    page: @Composable (Int) -> Unit,
) = Column(Modifier.wholePage()) {
    StepHeader(onBack, Progress(pager.currentPage + 1, pager.pageCount), onSkip)
    HorizontalPager(pager, Modifier.weight(1f), verticalAlignment = Alignment.Top) { page(it) }
    PageFoot(bottom)
}

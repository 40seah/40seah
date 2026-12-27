package app.fortyseah.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import app.fortyseah.design.parts.drawOutlinedTint
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals

/** The line of a pale tint is on the sides where its stretch ends, and on no side that runs on. */
class OutlinedTintTest {
    @Test
    fun aTintHasItsLineOnlyWhereItsStretchEnds() {
        for ((left, right) in listOf(ROUND to OPEN, OPEN to ROUND, ROUND to ROUND, OPEN to OPEN)) {
            val drawn = drawn(left, right)
            val ends = listOf(left, right).map { if (it == OPEN) FILL else LINE }
            assertEquals(ends, listOf(drawn[FIRST][MIDDLE], drawn[LAST][MIDDLE]), "left $left, right $right")
            assertEquals(listOf(LINE, FILL, LINE), listOf(FIRST, MIDDLE, LAST).map { drawn[MIDDLE][it] })
        }
    }

    /** Two days of one stretch meet with no mark between them, so every column of an open band is alike. */
    @Test
    fun aStretchThatRunsOnShowsNoSeam() {
        val columns = drawn(OPEN, OPEN).subList(FIRST, LAST + 1)
        assertEquals(1, columns.distinct().size)
    }

    /** The colors of a band drawn on a page, column by column. */
    private fun drawn(
        left: CornerRadius,
        right: CornerRadius,
    ): List<List<Color>> =
        whileComposed(SIZE, SIZE, Density(2f), content = {
            Canvas(Modifier.fillMaxSize()) {
                drawOutlinedTint(Rect(INSET, INSET, SIZE - INSET, SIZE - INSET), left, right, FILL, LINE)
            }
        }) { scene ->
            scene.render().usePixels { image -> List(SIZE) { x -> List(SIZE) { y -> Color(image.getColor(x, y)) } } }
        }

    private companion object {
        const val SIZE = 60
        const val INSET = 10f

        /** The first, middle and last pixel of the band. */
        const val FIRST = 10
        const val MIDDLE = 30
        const val LAST = 49
        val OPEN = CornerRadius.Zero
        val ROUND = CornerRadius(12f)
        val FILL = Color.Yellow
        val LINE = Color.Red
    }
}

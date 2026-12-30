package app.fortyseah.zmanim.android

import app.fortyseah.shell.toFront
import app.fortyseah.zmanim.android.widget.HomeWidgets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** What the tour asks of the phone; without it the app would have no tour, or none of the widgets, and say nothing. */
class TourPhoneTest : ZmanimPhoneTest() {
    @Test
    fun thePhoneGivesADatabaseInMemoryAndAPictureOfEachWidget() {
        val activity = instrumentation.startActivitySync(context.toFront(MainActivity::class.java))
        try {
            val phone = onMain { app.model.phone }
            assertNotNull(phone.memoryDriver).invoke().close()
            assertEquals(HomeWidgets.WIDGETS.size, phone.widgetPictures.size)
        } finally {
            onMain { activity.finish() }
        }
    }
}

package app.fortyseah.zmanim.android

import android.app.Instrumentation
import android.content.ComponentCallbacks
import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.places.Place
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver
import app.fortyseah.testing.PhoneTest
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.at
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assume.assumeTrue
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.time.Duration.Companion.seconds

/** A test of the zmanim app on an Android phone. The phone is in English. */
abstract class ZmanimPhoneTest : PhoneTest() {
    protected val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val app = context.applicationContext as ZmanimApplication

    /** Changes what he set, and waits until the app, which nothing here tells to, has planned ahead again. */
    protected fun change(what: suspend ZmanimApplication.() -> Unit) {
        val before = app.planning
        onMain { app.what() }
        assertNotSame(before, app.planning)
        // One gives way to the next, which the phone may ask for meanwhile.
        runBlocking {
            withTimeout(LIMIT) {
                do {
                    val planning = assertNotNull(app.planning)
                    planning.join()
                } while (planning.isCancelled)
            }
        }
    }

    /** The screens' model of an app that was just installed, at the time [now] in Brooklyn. */
    protected fun model(
        now: String,
        place: Place? = brooklyn,
    ): LuachModel {
        val clock = TestClock(brooklyn.at(now))
        return LuachModel(Store(openDriver(context, name = null), clock), clock).apply { place?.let(::pickPlace) }
    }

    /** Runs [test] with the app in each of its languages, on a phone that can choose one (Android 13). */
    protected fun inEveryLanguage(test: (language: String, isRtl: Boolean) -> Unit) {
        val phone = AndroidLanguage(context)
        assumeTrue(phone.canChooseLanguage)
        val before = phone.language
        try {
            for (language in APP_LANGUAGES) {
                phone.choose(language)
                test(language, language != ENGLISH)
            }
        } finally {
            phone.choose(before)
        }
    }

    /** Chooses the app's language, null for the phone's own, and waits until the phone has told the app. */
    private fun AndroidLanguage.choose(tag: String?) {
        if (tag == language) return
        val told = CompletableDeferred<Unit>()
        val listener =
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) {
                    // It may still be told of a change before this one.
                    if (tag == null || appLanguageOf(newConfig.locales[0].language) == tag) told.complete(Unit)
                }

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = Unit
            }
        context.registerComponentCallbacks(listener)
        chooseLanguage(tag)
        val wasTold = runBlocking { withTimeoutOrNull(LIMIT) { told.await() } }
        context.unregisterComponentCallbacks(listener)
        assertNotNull(wasTold, "the phone did not tell the app of its language, $tag, in $LIMIT")
    }

    protected companion object {
        /** How long the phone may take to answer. */
        val LIMIT = 30.seconds
    }
}

package app.fortyseah.ui

import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A turn, a fold, a resize or a keyboard keeps every app's activity, so nothing open or typed is lost (ADR 0059). */
class ConfigChangesTest {
    /** Each app module's manifest: 40seah's now, the zmanim app's once it is added. */
    private val manifests =
        SourceScan.root
            .listFiles()
            .orEmpty()
            .map { File(it, "src/main/AndroidManifest.xml") }
            .filter { it.isFile }

    private fun launcherConfigChanges(manifest: File): List<Set<String>> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val activities = factory.newDocumentBuilder().parse(manifest).getElementsByTagName("activity")
        return activities
            .elements()
            .filter { LAUNCHER in it.categories() }
            .map { it.getAttributeNS(ANDROID, "configChanges").split('|').toSet() }
    }

    private fun Element.categories(): List<String> =
        getElementsByTagName("category").elements().map { it.getAttributeNS(ANDROID, "name") }

    /** The JDK's NodeList is not Iterable. */
    private fun NodeList.elements(): List<Element> = (0 until length).map { item(it) as Element }

    @Test
    fun everyAppsLauncherActivityKeepsItselfThroughSizeAndKeyboardChanges() {
        val launchers = manifests.flatMap { manifest -> launcherConfigChanges(manifest).map { manifest to it } }
        assertTrue(launchers.isNotEmpty(), "no app's launcher activity found")
        launchers.forEach { (manifest, handled) -> assertEquals(HANDLED, handled, SourceScan.path(manifest)) }
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
        const val LAUNCHER = "android.intent.category.LAUNCHER"
        val HANDLED =
            setOf("orientation", "screenSize", "smallestScreenSize", "screenLayout", "keyboard", "keyboardHidden")
    }
}

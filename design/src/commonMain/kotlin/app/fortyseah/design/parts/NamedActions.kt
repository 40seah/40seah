package app.fortyseah.design.parts

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics

/** What a swipe does, offered by name to a screen reader, which cannot swipe. */
fun Modifier.namedActions(vararg actions: Pair<String, () -> Unit>) =
    semantics {
        customActions =
            actions.map { (name, act) ->
                CustomAccessibilityAction(name) {
                    act()
                    true
                }
            }
    }

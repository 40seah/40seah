package app.fortyseah.ui

import app.fortyseah.ui.parts.ExplainPage
import app.fortyseah.ui.parts.Explanation
import app.fortyseah.ui.parts.Glossary

/** A synthetic glossary of one term, dusk, whose page marks itself and night, a term it does not know. */
val duskGlossary =
    Glossary { key ->
        ExplainPage(key) { Explanation("Dusk", "After sunset, before [night](night). [Dusk](dusk) is short.") }
            .takeIf { key == "dusk" }
    }

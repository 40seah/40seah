package app.fortyseah.zmanim

/**
 * A building block of the calculators' own answers. Only the engine and this module opt in, so no screen can work out
 * a day, an onah or a count beside them (AGENTS.md, one source of truth; `SingleSourceTest`).
 */
@RequiresOptIn("Ask the app's calculator for its answer instead of working it out here.", RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
annotation class EngineOnly

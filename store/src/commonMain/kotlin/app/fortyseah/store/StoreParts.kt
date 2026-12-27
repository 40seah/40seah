package app.fortyseah.store

/**
 * A raw part of the store: its tables, its clock and the change records it writes. Only this module, `:data` and
 * the test-only `:testkit` opt in, so everything else saves through [Store], [StoredSettings] and the entries, which log each change.
 */
@RequiresOptIn("Save through the settings or the entries, which log the change.", RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
annotation class StoreParts

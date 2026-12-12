package app.fortyseah.engine

/**
 * Whether the long loops run in full. True on the JVM, where a year of hours takes a fraction of a second. False on
 * the iPhone simulator, whose unoptimized test build runs the same loops a few hundred times slower (75 seconds for
 * one test) on the most expensive CI machine; there the loops cover what can differ on iOS: every daylight saving
 * change, and a few generated histories instead of twenty.
 */
expect val thorough: Boolean

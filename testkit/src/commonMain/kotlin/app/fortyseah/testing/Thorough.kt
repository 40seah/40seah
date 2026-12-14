package app.fortyseah.testing

/**
 * False on the iPhone simulator, whose unoptimized test build runs the loops hundreds of times slower; there they
 * cover only what can differ on iOS.
 */
expect val thorough: Boolean

package app.fortyseah.ui

/** A phone running [appVersion], as the store or a CI test build names it, and supplying nothing else. */
class VersionedPhone(
    override var appVersion: String,
) : Platform

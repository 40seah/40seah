package app.fortyseah.data.sync

/**
 * Seals the root key with a key that never leaves the phone's key store, so a copied database opens nothing. Every call
 * throws [KeyLockBusy] when the key store cannot answer now, and may take a moment: never call it on the main thread.
 */
interface KeyLock {
    /** [root] sealed, with a new key of the phone's when it has none. */
    fun lock(root: ByteArray): ByteArray

    /** The root, or null when it is gone for good: the phone's key is, or never sealed [locked]. */
    fun unlock(locked: ByteArray): ByteArray?

    /** Deletes the phone's key, if there is one: nothing it sealed opens again. */
    fun forget()
}

/**
 * The key store cannot answer now, such as after a restart until the phone is unlocked once. Ask again later. [code] is
 * its own number for the failure, where it gives one.
 */
class KeyLockBusy(
    cause: Throwable? = null,
    val code: Int? = null,
) : Exception(cause)

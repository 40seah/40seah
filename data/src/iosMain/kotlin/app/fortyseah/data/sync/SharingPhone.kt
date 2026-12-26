package app.fortyseah.data.sync

import app.fortyseah.data.phoneCrypto

actual fun sharingPhone(): SharingPhone? = phoneCrypto()?.let { SharingPhone(it, AppleKeyLock(it)) }

package com.teragram.core.telegram

/**
 * The key TDLib encrypts its database with (the database holds the account's auth key).
 * Each platform keeps it in its own secure storage: Keychain, DPAPI, Android Keystore
 * (SECURITY.md TG-P0-01).
 */
class DatabaseKey(
    /** 32 random bytes. */
    val bytes: ByteArray,
    /** True when this key was just generated, so any older database can't be opened with it. */
    val createdNow: Boolean,
) {
    init {
        require(bytes.size == SIZE) { "Database key must be $SIZE bytes" }
    }

    companion object {
        const val SIZE = 32
    }
}

/** Supplies this install's [DatabaseKey], creating and storing it on first use. */
fun interface DatabaseKeyStore {
    fun databaseKey(): DatabaseKey
}

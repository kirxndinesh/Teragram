package com.teragram.desktop.security

import com.sun.jna.platform.win32.Crypt32Util
import com.teragram.core.telegram.DatabaseKey
import com.teragram.core.telegram.DatabaseKeyStore
import com.teragram.core.telegram.writeOwnerOnly
import java.io.File
import java.security.SecureRandom

/**
 * Keeps the TDLib database key in the OS's secure storage (SECURITY.md TG-P0-01):
 * - macOS: a generic-password item in the login Keychain.
 * - Windows: a DPAPI-protected file (bound to the Windows user account).
 * - Elsewhere: an owner-only file. Weaker; Linux isn't a v1.0 platform (D-010).
 */
class DesktopKeyStore(private val dataDir: File) : DatabaseKeyStore {
    private val os = System.getProperty("os.name").lowercase()

    override fun databaseKey(): DatabaseKey = when {
        os.contains("mac") -> fromKeychain()
        os.contains("win") -> fromDpapiFile()
        else -> fromPlainFile()
    }

    private fun newKey() = ByteArray(DatabaseKey.SIZE).also { SecureRandom().nextBytes(it) }

    private fun fromKeychain(): DatabaseKey {
        MacKeychain.read(SERVICE, ACCOUNT)?.takeIf { it.size == DatabaseKey.SIZE }?.let { return DatabaseKey(it, createdNow = false) }
        val key = newKey()
        MacKeychain.write(SERVICE, ACCOUNT, key)
        return DatabaseKey(key, createdNow = true)
    }

    private fun fromDpapiFile(): DatabaseKey {
        val file = File(dataDir, "db.key.dpapi")
        if (file.exists()) {
            runCatching { Crypt32Util.cryptUnprotectData(file.readBytes()) }.getOrNull()
                ?.takeIf { it.size == DatabaseKey.SIZE }?.let { return DatabaseKey(it, createdNow = false) }
        }
        val key = newKey()
        file.writeOwnerOnly(Crypt32Util.cryptProtectData(key))
        return DatabaseKey(key, createdNow = true)
    }

    private fun fromPlainFile(): DatabaseKey {
        val file = File(dataDir, "db.key")
        if (file.exists()) file.readBytes().takeIf { it.size == DatabaseKey.SIZE }?.let { return DatabaseKey(it, createdNow = false) }
        val key = newKey()
        file.writeOwnerOnly(key)
        return DatabaseKey(key, createdNow = true)
    }

    companion object {
        const val SERVICE = "com.teragram.drive"
        const val ACCOUNT = "tdlib-database-key"
    }
}

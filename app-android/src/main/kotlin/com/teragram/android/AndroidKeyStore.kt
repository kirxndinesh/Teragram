package com.teragram.android

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.teragram.core.telegram.DatabaseKey
import com.teragram.core.telegram.DatabaseKeyStore
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the TDLib database key wrapped by a non-exportable AES key in the Android Keystore
 * (SECURITY.md TG-P0-01). The wrapped blob lives in the app's private files dir.
 */
class AndroidKeyStore(filesDir: File) : DatabaseKeyStore {
    private val file = File(filesDir, "db.key.wrapped")

    override fun databaseKey(): DatabaseKey {
        if (file.exists()) {
            runCatching { unwrap(file.readBytes()) }.getOrNull()
                ?.takeIf { it.size == DatabaseKey.SIZE }
                ?.let { return DatabaseKey(it, createdNow = false) }
        }
        val key = ByteArray(DatabaseKey.SIZE).also { SecureRandom().nextBytes(it) }
        file.writeBytes(wrap(key))
        return DatabaseKey(key, createdNow = true)
    }

    private fun wrappingKey(): SecretKey {
        val ks = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    /** iv (12 bytes) ‖ ciphertext+tag. */
    private fun wrap(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, wrappingKey()) }
        return c.iv + c.doFinal(plain)
    }

    private fun unwrap(blob: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORMATION)
        c.init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(128, blob, 0, IV_SIZE))
        return c.doFinal(blob, IV_SIZE, blob.size - IV_SIZE)
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "teragram-db-key-wrap"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}

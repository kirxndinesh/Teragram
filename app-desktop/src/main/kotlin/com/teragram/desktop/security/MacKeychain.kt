package com.teragram.desktop.security

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference

/**
 * Minimal access to the macOS login Keychain through the Security framework (generic passwords).
 * The secret never passes through a command line or a temporary file.
 */
internal object MacKeychain {
    private interface CoreFoundation : Library {
        fun CFDictionaryCreate(
            allocator: Pointer?, keys: Array<Pointer>, values: Array<Pointer>, numValues: Long,
            keyCallBacks: Pointer, valueCallBacks: Pointer,
        ): Pointer?
        fun CFDataCreate(allocator: Pointer?, bytes: ByteArray, length: Long): Pointer?
        fun CFDataGetLength(data: Pointer): Long
        fun CFDataGetBytePtr(data: Pointer): Pointer
        fun CFStringCreateWithCString(allocator: Pointer?, cStr: String, encoding: Int): Pointer?
        fun CFRelease(cf: Pointer)
    }

    private interface Security : Library {
        fun SecItemAdd(attributes: Pointer, result: PointerByReference?): Int
        fun SecItemCopyMatching(query: Pointer, result: PointerByReference): Int
        fun SecItemDelete(query: Pointer): Int
    }

    private const val UTF8 = 0x08000100
    private const val ERR_SUCCESS = 0
    private const val ERR_NOT_FOUND = -25300

    private val cfLib by lazy { NativeLibrary.getInstance("CoreFoundation") }
    private val secLib by lazy { NativeLibrary.getInstance("Security") }
    private val cf by lazy { Native.load("CoreFoundation", CoreFoundation::class.java) }
    private val sec by lazy { Native.load("Security", Security::class.java) }

    private fun secConst(name: String): Pointer = secLib.getGlobalVariableAddress(name).getPointer(0)
    private fun cfConst(name: String): Pointer = cfLib.getGlobalVariableAddress(name).getPointer(0)

    private inline fun <T> withQuery(service: String, account: String, extra: Map<Pointer, Pointer>, block: (Pointer) -> T): T {
        val svc = cf.CFStringCreateWithCString(null, service, UTF8) ?: error("CFString failed")
        val acct = cf.CFStringCreateWithCString(null, account, UTF8) ?: error("CFString failed")
        val entries = linkedMapOf(
            secConst("kSecClass") to secConst("kSecClassGenericPassword"),
            secConst("kSecAttrService") to svc,
            secConst("kSecAttrAccount") to acct,
        ).apply { putAll(extra) }
        val dict = cf.CFDictionaryCreate(
            null, entries.keys.toTypedArray(), entries.values.toTypedArray(), entries.size.toLong(),
            cfLib.getGlobalVariableAddress("kCFTypeDictionaryKeyCallBacks"),
            cfLib.getGlobalVariableAddress("kCFTypeDictionaryValueCallBacks"),
        ) ?: error("CFDictionary failed")
        try {
            return block(dict)
        } finally {
            cf.CFRelease(dict)
            cf.CFRelease(svc)
            cf.CFRelease(acct)
        }
    }

    /** The stored bytes, or null if there is no such item. */
    fun read(service: String, account: String): ByteArray? {
        val extra = mapOf(
            secConst("kSecReturnData") to cfConst("kCFBooleanTrue"),
            secConst("kSecMatchLimit") to secConst("kSecMatchLimitOne"),
        )
        return withQuery(service, account, extra) { query ->
            val out = PointerByReference()
            when (val status = sec.SecItemCopyMatching(query, out)) {
                ERR_SUCCESS -> {
                    val data = out.value ?: return@withQuery null
                    try {
                        data.let { cf.CFDataGetBytePtr(it).getByteArray(0, cf.CFDataGetLength(it).toInt()) }
                    } finally {
                        cf.CFRelease(data)
                    }
                }
                ERR_NOT_FOUND -> null
                else -> error("Keychain read failed ($status)")
            }
        }
    }

    /** Stores [secret], replacing any existing item. */
    fun write(service: String, account: String, secret: ByteArray) {
        delete(service, account)
        val data = cf.CFDataCreate(null, secret, secret.size.toLong()) ?: error("CFData failed")
        try {
            withQuery(service, account, mapOf(secConst("kSecValueData") to data)) { attrs ->
                val status = sec.SecItemAdd(attrs, null)
                check(status == ERR_SUCCESS) { "Keychain write failed ($status)" }
            }
        } finally {
            cf.CFRelease(data)
        }
    }

    fun delete(service: String, account: String) {
        withQuery(service, account, emptyMap()) { query ->
            val status = sec.SecItemDelete(query)
            check(status == ERR_SUCCESS || status == ERR_NOT_FOUND) { "Keychain delete failed ($status)" }
        }
    }
}

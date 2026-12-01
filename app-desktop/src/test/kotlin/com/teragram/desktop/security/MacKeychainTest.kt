package com.teragram.desktop.security

import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

/** Runs only on macOS. Uses its own Keychain item and removes it afterwards. */
class MacKeychainTest {
    private val isMac = System.getProperty("os.name").lowercase().contains("mac")
    private val service = "com.teragram.drive.test"
    private val account = "keychain-test-${ProcessHandle.current().pid()}"

    @AfterTest
    fun cleanUp() {
        if (isMac) MacKeychain.delete(service, account)
    }

    @Test
    fun writeReadReplaceDelete() {
        if (!isMac) return
        assertNull(MacKeychain.read(service, account))
        val first = Random.nextBytes(32)
        MacKeychain.write(service, account, first)
        assertContentEquals(first, MacKeychain.read(service, account))
        val second = Random.nextBytes(32)
        MacKeychain.write(service, account, second)
        assertContentEquals(second, MacKeychain.read(service, account))
        MacKeychain.delete(service, account)
        assertNull(MacKeychain.read(service, account))
    }
}

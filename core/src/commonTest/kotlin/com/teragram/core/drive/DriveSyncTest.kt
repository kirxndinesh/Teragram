package com.teragram.core.drive

import com.teragram.core.drive.DriveState.Companion.ROOT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** An Index channel on a fake server: one ordered message list, shared by several devices. */
private class FakeServer {
    val messages = mutableListOf<IndexMessage>()
    private var nextId = 1L
    val broadcast = MutableSharedFlow<IndexMessage>(extraBufferCapacity = 256)

    fun post(text: String): IndexMessage = IndexMessage(nextId++, text).also { messages += it }
}

private class Device(val server: FakeServer) : IndexChannel {
    var online = true
    /** While set, this device doesn't see live messages (it catches up via history). */
    var deaf = false

    override suspend fun send(text: String): Long? {
        if (!online) return null
        val m = server.post(text)
        server.broadcast.emit(m)
        return m.id
    }

    override suspend fun history(afterId: Long): List<IndexMessage> =
        if (!online) emptyList() else server.messages.filter { it.id > afterId }

    override fun incoming(): Flow<IndexMessage> = server.broadcast.filter { online && !deaf }
}

class DriveSyncTest {
    private fun file(id: String, parent: String = ROOT) =
        Op.CreateFile(id, parent, "$id.mp4", 10, "video/mp4", parts = listOf(PartRef(1, 1, 1, 10)))

    @Test
    fun twoDevicesConverge() = runTest {
        val server = FakeServer()
        val a = DriveSync(Device(server), backgroundScope).apply { start() }
        val b = DriveSync(Device(server), backgroundScope).apply { start() }
        a.submit(Op.CreateFolder("f", ROOT, "Films"))
        b.submit(file("x", "f"))
        a.submit(Op.Rename("x", "renamed.mp4"))
        runCurrent()
        assertEquals(a.state.value, b.state.value)
        assertEquals("Films/renamed.mp4", b.state.value.path("x"))
        assertEquals(0, a.pending.value)
    }

    @Test
    fun lateArrivalStillGivesServerOrder() = runTest {
        // Device B misses live messages and catches up later: it must land on the same Drive.
        val server = FakeServer()
        val bChannel = Device(server).apply { deaf = true }
        val a = DriveSync(Device(server), backgroundScope).apply { start() }
        val b = DriveSync(bChannel, backgroundScope).apply { start() }
        a.submit(file("x"))
        b.submit(Op.Rename("x", "from-b"))  // id 2: B hears its own confirmation
        a.submit(Op.Rename("x", "from-a"))  // id 3
        runCurrent()
        assertEquals("from-a", a.state.value["x"]!!.name)
        // B only knows op 2 so far ("from-b" on a file it hasn't seen created). Now it catches up.
        bChannel.deaf = false
        b.start()
        runCurrent()
        assertEquals(a.state.value, b.state.value)
        assertEquals("from-a", b.state.value["x"]!!.name)
    }

    @Test
    fun offlineChangesShowAtOnceAndSendLater() = runTest {
        val server = FakeServer()
        val channel = Device(server)
        val a = DriveSync(channel, backgroundScope).apply { start() }
        channel.online = false
        assertFalse(a.submit(Op.CreateFolder("f", ROOT, "Offline folder")))
        assertEquals("Offline folder", a.state.value["f"]!!.name) // optimistic
        assertEquals(1, a.pending.value)
        assertTrue(server.messages.isEmpty())
        channel.online = true
        assertEquals(0, a.flush())
        assertEquals(1, server.messages.size)
        assertEquals(0, a.pending.value)
    }

    @Test
    fun junkInTheIndexChannelIsIgnored() = runTest {
        val server = FakeServer()
        server.post("someone typed a message here")
        server.post("#tgo1 {broken")
        server.post(Wire.encodeOp(Op.CreateFolder("f", ROOT, "F")))
        val a = DriveSync(Device(server), backgroundScope).apply { start() }
        assertEquals("F", a.state.value["f"]!!.name)
    }

    @Test
    fun resumesFromASnapshot() = runTest {
        val server = FakeServer()
        val a = DriveSync(Device(server), backgroundScope).apply { start() }
        a.submit(Op.CreateFolder("f", ROOT, "F"))
        a.submit(file("x", "f"))
        val snap = Wire.decodeSnapshot(Wire.encodeSnapshot(a.state.value))!!
        a.submit(Op.Trash("x", 1))
        // A new device starts from the snapshot and only reads ops after it.
        val b = DriveSync(Device(server), backgroundScope, snapshot = snap).apply { start() }
        assertTrue(b.state.value.isTrashed("x"))
        assertEquals(1, b.opsSinceSnapshot)
        assertEquals(a.state.value, b.state.value)
    }

    @Test
    fun purgeOnOneDeviceRemovesEverywhere() = runTest {
        val server = FakeServer()
        val a = DriveSync(Device(server), backgroundScope).apply { start() }
        val b = DriveSync(Device(server), backgroundScope).apply { start() }
        a.submit(file("x"))
        runCurrent()
        b.submit(Op.Purge("x"))
        runCurrent()
        assertNull(a.state.value["x"])
    }
}

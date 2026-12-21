package com.teragram.desktop

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.File

/**
 * Mounts a WebDAV address with macOS's NetFS framework (D-050). The user name and password go to
 * the framework in memory: never on a command line (which `ps` shows), in the address (which
 * `mount` shows to every account) or in the Keychain. No dialogs are shown.
 */
internal object NetFs {
    private interface CoreFoundation : Library {
        fun CFStringCreateWithCString(allocator: Pointer?, cStr: String, encoding: Int): Pointer?
        fun CFURLCreateWithString(allocator: Pointer?, string: Pointer, baseURL: Pointer?): Pointer?
        fun CFURLCreateFromFileSystemRepresentation(allocator: Pointer?, buffer: ByteArray, length: Long, isDirectory: Boolean): Pointer?
        fun CFDictionaryCreateMutable(allocator: Pointer?, capacity: Long, keyCallBacks: Pointer, valueCallBacks: Pointer): Pointer?
        fun CFDictionarySetValue(dict: Pointer, key: Pointer, value: Pointer)
        fun CFNumberCreate(allocator: Pointer?, type: Long, value: IntByReference): Pointer?
        fun CFRelease(cf: Pointer)
    }

    private interface NetFS : Library {
        fun NetFSMountURLSync(
            url: Pointer, mountPath: Pointer?, user: Pointer?, password: Pointer?,
            openOptions: Pointer?, mountOptions: Pointer?, mountPoints: PointerByReference?,
        ): Int
    }

    private const val UTF8 = 0x08000100
    private const val CF_NUMBER_INT = 9L
    /** MNT_DONTBROWSE: no server entry in Finder's sidebar, not indexed by Spotlight. */
    private const val MNT_DONTBROWSE = 0x00100000

    private val cfLib by lazy { NativeLibrary.getInstance("CoreFoundation") }
    private val cf by lazy { Native.load("CoreFoundation", CoreFoundation::class.java) }
    private val netfs by lazy { Native.load("NetFS", NetFS::class.java) }

    /**
     * Mounts [url] signed in as [user]/[password]. With [at], exactly on that folder and kept out of
     * the sidebar; without, where Finder puts network drives (/Volumes, listed under Locations).
     * Returns NetFS's status: 0 when mounted.
     */
    fun mount(url: String, user: String, password: String, at: File?): Int {
        val made = ArrayList<Pointer>()
        fun str(s: String) = (cf.CFStringCreateWithCString(null, s, UTF8) ?: error("CFString failed")).also { made += it }
        fun dict() = (cf.CFDictionaryCreateMutable(
            null, 0,
            cfLib.getGlobalVariableAddress("kCFTypeDictionaryKeyCallBacks"),
            cfLib.getGlobalVariableAddress("kCFTypeDictionaryValueCallBacks"),
        ) ?: error("CFDictionary failed")).also { made += it }
        try {
            val cfUrl = (cf.CFURLCreateWithString(null, str(url), null) ?: error("CFURL failed")).also { made += it }
            val path = at?.let { f ->
                val bytes = f.path.toByteArray(Charsets.UTF_8)
                (cf.CFURLCreateFromFileSystemRepresentation(null, bytes, bytes.size.toLong(), true) ?: error("CFURL failed")).also { made += it }
            }
            // NetFS.h: kUIOptionKey / kUIOptionNoUI, kNetFSMountAtMountDirKey, kNetFSMountFlagsKey.
            val open = dict().also { cf.CFDictionarySetValue(it, str("UIOption"), str("NoUI")) }
            val mountOptions = dict()
            if (path != null) {
                cf.CFDictionarySetValue(mountOptions, str("MountAtMountDir"), cfLib.getGlobalVariableAddress("kCFBooleanTrue").getPointer(0))
                val flags = (cf.CFNumberCreate(null, CF_NUMBER_INT, IntByReference(MNT_DONTBROWSE)) ?: error("CFNumber failed")).also { made += it }
                cf.CFDictionarySetValue(mountOptions, str("MountFlags"), flags)
            }
            val points = PointerByReference()
            val status = netfs.NetFSMountURLSync(cfUrl, path, str(user), str(password), open, mountOptions, points)
            points.value?.let { cf.CFRelease(it) }
            return status
        } finally {
            made.asReversed().forEach { cf.CFRelease(it) }
        }
    }
}

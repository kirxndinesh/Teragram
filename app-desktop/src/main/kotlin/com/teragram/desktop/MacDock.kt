package com.teragram.desktop

import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.util.Collections

/**
 * Shows or hides Teragram's Dock icon while it runs (D-067), so it can live in the menu bar alone.
 * AppKit's activation policy: "regular" has a Dock icon and a menu bar, "accessory" has neither
 * but keeps its windows and its menu bar icon. AppKit must be called on its own main thread, which
 * is not Swing's, so each call is queued there with Grand Central Dispatch.
 */
internal object MacDock {
    /** Set before AWT starts, so a hidden icon never flashes in the Dock at launch. */
    fun hideAtLaunch() = System.setProperty("apple.awt.UIElement", "true")

    /** Shows ([shown]) or hides the Dock icon; with it shown, the menu bar comes back too. */
    fun setShown(shown: Boolean) = onAppKit {
        send(app(), "setActivationPolicy:", if (shown) POLICY_REGULAR else POLICY_ACCESSORY)
        // A change of policy leaves the app inactive; bring its window back in front.
        send(app(), "activateIgnoringOtherApps:", 1L)
    }

    /** Brings Teragram in front of other apps, for a window opened from the menu bar icon. */
    fun activate() = onAppKit { send(app(), "activateIgnoringOtherApps:", 1L) }

    private const val POLICY_REGULAR = 0L
    private const val POLICY_ACCESSORY = 1L

    private interface Dispatch : Library {
        fun dispatch_async_f(queue: Pointer, context: Pointer?, work: Work)
    }

    private fun interface Work : Callback {
        fun invoke(context: Pointer?)
    }

    private val objc by lazy { NativeLibrary.getInstance("objc") }
    private val system by lazy { NativeLibrary.getInstance("System") }
    private val dispatch by lazy { Native.load("System", Dispatch::class.java) }
    /** `dispatch_get_main_queue()` is a macro for the address of this symbol. */
    private val mainQueue by lazy { system.getGlobalVariableAddress("_dispatch_main_q") }
    /** Native code holds only a pointer to each callback; this keeps it alive until it has run. */
    private val pending = Collections.synchronizedSet(HashSet<Work>())

    private fun onAppKit(block: () -> Unit) {
        runCatching {
            lateinit var work: Work
            work = Work {
                try { block() } catch (e: Throwable) { com.teragram.core.log.AppLog.error("dock", "AppKit call failed", e) } finally { pending.remove(work) }
            }
            pending += work
            dispatch.dispatch_async_f(mainQueue, null, work)
        }.onFailure { com.teragram.core.log.AppLog.error("dock", "couldn't reach AppKit", it) }
    }

    private fun app(): Pointer {
        val cls = objc.getFunction("objc_getClass").invokePointer(arrayOf("NSApplication"))
        return objc.getFunction("objc_msgSend").invokePointer(arrayOf(cls, selector("sharedApplication")))
    }

    private fun send(target: Pointer, name: String, arg: Long) {
        // Fixed (not variadic) arguments: arm64 passes objc_msgSend's arguments in registers.
        objc.getFunction("objc_msgSend").invokeLong(arrayOf(target, selector(name), arg))
    }

    private fun selector(name: String): Pointer = objc.getFunction("sel_registerName").invokePointer(arrayOf(name))
}

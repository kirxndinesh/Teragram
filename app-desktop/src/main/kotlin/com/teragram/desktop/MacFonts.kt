package com.teragram.desktop

import com.sun.jna.Callback
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

/**
 * Keeps one broken font from stopping the whole app on a Mac (D-070).
 *
 * Java lists the Mac's fonts through NSFontManager and reads the first letter of each family's name.
 * An installed font whose name is blank makes that throw, Java ends up with no fonts at all, and the
 * window fails to open (seen on macOS 27.4 with Java 21 and 27). So blank families are left out of the
 * list this process gets. The font file itself is not touched.
 */
internal object MacFonts {
    private fun interface FamiliesMethod : Callback {
        fun invoke(self: Pointer, selector: Pointer): Pointer?
    }

    /** AppKit keeps only a pointer to the replacement, so it must live as long as the app. */
    private var replacement: FamiliesMethod? = null

    private val objc by lazy { NativeLibrary.getInstance("objc") }

    /** Call before anything touches AWT or Swing: Java reads the font list once. */
    @Synchronized
    fun skipNamelessFonts() {
        if (replacement != null) return
        runCatching {
            NativeLibrary.getInstance("AppKit")
            val families = selector("availableFontFamilies")
            val method = call("class_getInstanceMethod", cls("NSFontManager"), families) ?: return
            val original = com.sun.jna.Function.getFunction(call("method_getImplementation", method))
            val named = message(message(cls("NSPredicate"), "predicateWithFormat:", string("length > 0")), "retain")
            val filtered = FamiliesMethod { self, sel ->
                val all = original.invokePointer(arrayOf(self, sel))
                if (all == null) null else message(all, "filteredArrayUsingPredicate:", named)
            }
            replacement = filtered
            objc.getFunction("method_setImplementation").invokePointer(arrayOf(method, filtered))
        }.onFailure { com.teragram.core.log.AppLog.error("fonts", "couldn't filter the font list", it) }
    }

    /** How many font families this process sees, and how many have a blank name. For the test. */
    internal fun familyCounts(): Pair<Long, Long> {
        val all = message(message(cls("NSFontManager"), "sharedFontManager"), "availableFontFamilies")
        val blank = message(cls("NSPredicate"), "predicateWithFormat:", string("length == 0"))
        fun count(array: Pointer?) = objc.getFunction("objc_msgSend").invokeLong(arrayOf(array, selector("count")))
        return count(all) to count(message(all, "filteredArrayUsingPredicate:", blank))
    }

    private fun call(name: String, vararg args: Any?): Pointer? = objc.getFunction(name).invokePointer(args)
    private fun message(target: Pointer?, name: String, vararg args: Any?): Pointer? =
        call("objc_msgSend", target, selector(name), *args)
    private fun cls(name: String): Pointer? = call("objc_getClass", name)
    private fun selector(name: String): Pointer? = call("sel_registerName", name)
    private fun string(text: String): Pointer? = message(cls("NSString"), "stringWithUTF8String:", text)
}

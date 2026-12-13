package org.futo.inputmethod.latin

// Orbit Keyboard: remembers corrections you keep undoing. Added by the Orbit Keyboard fork.
// Undo the correction of the same word twice (backspace right after it) and that word is never
// auto-corrected again. The list can be cleared under Settings > Keyboard & Typing.

import android.content.Context
import org.futo.inputmethod.latin.uix.OrbitPrivate
import org.futo.inputmethod.latin.uix.PreferenceUtils
import java.util.Locale

object OrbitCorrections {
    private const val KEY_KEPT = "orbit_kept_words"
    private const val KEY_ONCE = "orbit_reverted_once"
    private const val MAX_ONCE = 300

    @Volatile private var kept: Set<String>? = null

    private fun norm(word: String) = word.trim().lowercase(Locale.ROOT)

    private fun load(context: Context): Set<String> {
        kept?.let { return it }
        val loaded = try {
            HashSet(PreferenceUtils.getDefaultSharedPreferences(context).getStringSet(KEY_KEPT, emptySet()) ?: emptySet())
        } catch(e: Exception) {
            return emptySet()
        }
        kept = loaded
        return loaded
    }

    /** True when this typed word should be left exactly as typed. */
    @JvmStatic
    fun isKept(context: Context, typedWord: String?): Boolean {
        if(typedWord.isNullOrEmpty()) return false
        return load(context).contains(norm(typedWord))
    }

    /** Called when backspace undoes a correction and brings this typed word back. */
    @JvmStatic
    fun onReverted(context: Context, typedWord: String?) {
        if(typedWord.isNullOrEmpty() || OrbitPrivate.isOn()) return
        val word = norm(typedWord)
        if(word.isEmpty() || word.length > 48) return
        try {
            val prefs = PreferenceUtils.getDefaultSharedPreferences(context)
            val keptNow = HashSet(load(context))
            if(keptNow.contains(word)) return
            val once = HashSet(prefs.getStringSet(KEY_ONCE, emptySet()) ?: emptySet())
            if(once.remove(word)) {
                keptNow.add(word)
                kept = keptNow
            } else {
                if(once.size >= MAX_ONCE) once.clear()
                once.add(word)
            }
            prefs.edit().putStringSet(KEY_KEPT, keptNow).putStringSet(KEY_ONCE, once).apply()
        } catch(e: Exception) {
            // Not being able to save this is never worth interrupting typing for
        }
    }

    @JvmStatic
    fun keptCount(context: Context): Int = load(context).size

    @JvmStatic
    fun clear(context: Context) {
        kept = emptySet()
        try {
            PreferenceUtils.getDefaultSharedPreferences(context).edit().remove(KEY_KEPT).remove(KEY_ONCE).apply()
        } catch(e: Exception) { }
    }
}

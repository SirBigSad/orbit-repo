package org.futo.inputmethod.v2keyboard

// Orbit Keyboard: thumb arc mode. Added by the Orbit Keyboard fork.
// Takes the keys of a normal keyboard and places them on rings around the Enter key, which sits near
// the bottom-right corner under the right thumb, like the wheel in the Orbit launcher.
// The top letter row becomes the outer ring. Shift, backspace and the bottom row share the inner ring.

import android.content.Context
import android.graphics.Rect
import org.futo.inputmethod.keyboard.Key
import org.futo.inputmethod.latin.common.Constants
import org.futo.inputmethod.latin.uix.PreferenceUtils
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object OrbitArc {
    const val PREF_KEY = "orbit_thumb_arc"

    @Volatile private var cached: Boolean? = null

    @JvmStatic
    fun isOn(context: Context): Boolean {
        cached?.let { return it }
        val value = try {
            PreferenceUtils.getDefaultSharedPreferences(context).getBoolean(PREF_KEY, false)
        } catch(e: Exception) {
            return false
        }
        cached = value
        return value
    }

    /** Flips thumb arc mode and returns the new value. */
    fun toggle(context: Context): Boolean {
        val next = !isOn(context)
        cached = next
        try {
            PreferenceUtils.getDefaultSharedPreferences(context).edit().putBoolean(PREF_KEY, next).apply()
        } catch(e: Exception) { }
        return next
    }

    private fun isCharacter(key: Key) = key.code > 0 || key.code == Constants.CODE_OUTPUT_TEXT

    private class Slot(val key: Key, val weight: Float)

    /**
     * Returns the same keys at their places on the rings. [width] and [height] are the size of the key
     * area in pixels. If the layout does not look like a normal keyboard (no Enter key, fewer than three
     * rows), the keys are returned unchanged.
     */
    fun arrange(keys: List<Key>, width: Int, height: Int, density: Float): List<Key> {
        val real = keys.filter { !it.isSpacer }
        val enter = real.firstOrNull { it.code == Constants.CODE_ENTER } ?: return keys
        val rows = real.groupBy { it.row }.toSortedMap()
        if(rows.size < 3 || rows.size > 6) return keys

        val bottomIndex = enter.row
        val upper = rows.filterKeys { it != bottomIndex }.values.map { row -> row.sortedBy { it.x } }
        val bottom = (rows[bottomIndex] ?: return keys).sortedBy { it.x }.filter { it !== enter }
        if(upper.isEmpty()) return keys

        // Shift, backspace and other non-letter keys leave the letter rings for the inner ring
        val innerLeft = mutableListOf<Key>()
        val innerRight = mutableListOf<Key>()
        val rings = upper.map { row ->
            val middle = row.size / 2
            row.forEachIndexed { i, key ->
                if(!isCharacter(key)) { if(i < middle) innerLeft.add(key) else innerRight.add(key) }
            }
            row.filter { isCharacter(it) }.map { Slot(it, 1.0f) }
        }.filter { it.isNotEmpty() }.toMutableList()
        val inner = (innerLeft + bottom + innerRight).map {
            Slot(it, if(it.code == Constants.CODE_SPACE) 1.7f else 1.0f)
        }
        if(inner.isNotEmpty()) rings.add(inner)
        if(rings.size < 2) return keys

        val d = density
        val inset = 50.0f * d                 // how far the Enter key's center is from the right and bottom edges
        val hubRadius = 28.0f * d
        val cx = width - inset
        val cy = height - inset
        val half = 17.0f * d                  // half of the largest key
        val outerRadius = min(cx, cy) - half - 2.0f * d
        val innerRadius = hubRadius + half + 5.0f * d
        if(outerRadius - innerRadius < 20.0f * d * (rings.size - 1)) return keys
        val step = min(44.0f * d, (outerRadius - innerRadius) / (rings.size - 1))

        val out = ArrayList<Key>(real.size)

        rings.forEachIndexed { ringIndex, slots ->
            val radius = outerRadius - ringIndex * step
            // The ring may run a little past "straight left" and "straight up", as far as the edges allow
            val extra = asin(((inset - half - 2.0f * d) / radius).coerceIn(0.0f, 0.7f).toDouble())
            val start = PI - extra
            val end = 1.5 * PI + extra
            val totalWeight = slots.sumOf { it.weight.toDouble() }
            val unit = (end - start) / totalWeight
            val pitch = (radius * unit).toFloat()
            val size = min(min(pitch - 3.0f * d, step - 4.0f * d), 2.0f * half).coerceAtLeast(18.0f * d)

            var used = 0.0
            slots.forEach { slot ->
                val angle = start + (used + slot.weight / 2.0) * unit
                used += slot.weight
                val keyWidth = (size * (if(slot.weight > 1.0f) 1.45f else 1.0f)).roundToInt()
                val keyHeight = size.roundToInt()
                val centerX = cx + radius * cos(angle).toFloat()
                val centerY = cy + radius * sin(angle).toFloat()
                out.add(place(slot.key, centerX, centerY, keyWidth, keyHeight, (pitch - size) / 2.0f + 3.0f * d, width, height))
            }
        }

        val hubSize = (hubRadius * 2.0f).roundToInt()
        out.add(place(enter, cx, cy, hubSize, hubSize, 6.0f * d, width, height))
        return out
    }

    private fun place(key: Key, centerX: Float, centerY: Float, w: Int, h: Int, slack: Float, maxX: Int, maxY: Int): Key {
        val x = (centerX - w / 2.0f).roundToInt().coerceIn(0, (maxX - w).coerceAtLeast(0))
        val y = (centerY - h / 2.0f).roundToInt().coerceIn(0, (maxY - h).coerceAtLeast(0))
        val s = slack.roundToInt().coerceAtLeast(0)
        return key.copy(
            x = x,
            y = y,
            width = w,
            height = h,
            horizontalGap = 0,
            verticalGap = 0,
            // Touches between keys go to the nearest key, so the touch areas overlap a little on purpose
            hitBox = Rect(x - s, y - s, x + w + s, y + h + s)
        )
    }
}

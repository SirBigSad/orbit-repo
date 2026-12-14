package org.futo.inputmethod.v2keyboard

// Orbit Keyboard: thumb arc mode. Added by the Orbit Keyboard fork.
// Takes the keys of a normal keyboard and places them on rings around the Enter key, which sits near
// the bottom-right corner under the right thumb, like the wheel in the Orbit launcher.
//
// The rings are ovals that keep an even gap between them and stay out of the left quarter of the screen,
// where a right thumb cannot reach. The top letter row is the outer ring, with backspace at its top end.
// Shift starts the bottom letter ring, next to "z". The bottom row (?123, comma, space, period) is the
// inner ring, with the space bar as a long curved pill.
//
// For swipe typing, every touch point is mapped back to where it would be on the straight keyboard
// (see unwarp), so the swipe engine sees an ordinary QWERTY swipe.

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import org.futo.inputmethod.keyboard.Key
import org.futo.inputmethod.latin.common.Constants
import org.futo.inputmethod.latin.uix.PreferenceUtils
import org.futo.inputmethod.latin.uix.actions.OrbitArcAction
import org.futo.inputmethod.latin.uix.actions.OrbitArcSideAction
import org.futo.inputmethod.latin.uix.actions.keyCode
import org.futo.inputmethod.keyboard.KeyConsts
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object OrbitArc {
    const val PREF_KEY = "orbit_thumb_arc"
    private const val PREF_LEFT = "orbit_thumb_arc_left"

    @Volatile private var cached: Boolean? = null
    @Volatile private var cachedLeft: Boolean? = null

    /** True when the rings are set up for the left thumb. */
    fun isLeft(context: Context): Boolean {
        cachedLeft?.let { return it }
        val value = try {
            PreferenceUtils.getDefaultSharedPreferences(context).getBoolean(PREF_LEFT, false)
        } catch(e: Exception) {
            return false
        }
        cachedLeft = value
        return value
    }

    /** Moves the rings to the other thumb. */
    fun toggleSide(context: Context) {
        val next = !isLeft(context)
        cachedLeft = next
        try {
            PreferenceUtils.getDefaultSharedPreferences(context).edit().putBoolean(PREF_LEFT, next).apply()
        } catch(e: Exception) { }
    }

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
        if(!next) { swipeMap = null; guide = null }
        try {
            PreferenceUtils.getDefaultSharedPreferences(context).edit().putBoolean(PREF_KEY, next).apply()
        } catch(e: Exception) { }
        return next
    }

    // ---- the oval's arc length, shared by every ring ------------------------------------------

    private const val TABLE_SIZE = 720
    private const val T_START = PI - 1.25
    private const val T_END = 1.5 * PI + 1.25

    /** Arc length along an oval that is [stretch] times wider than tall, for a height radius of 1. */
    private class ArcTable(val stretch: Float) {
        val lengths = DoubleArray(TABLE_SIZE + 1)
        init {
            val dt = (T_END - T_START) / TABLE_SIZE
            var prevX = stretch * cos(T_START)
            var prevY = sin(T_START)
            for(i in 1..TABLE_SIZE) {
                val t = T_START + i * dt
                val x = stretch * cos(t)
                val y = sin(t)
                lengths[i] = lengths[i - 1] + sqrt((x - prevX) * (x - prevX) + (y - prevY) * (y - prevY))
                prevX = x
                prevY = y
            }
        }

        fun lengthAt(t: Double): Double {
            val pos = ((t - T_START) / (T_END - T_START) * TABLE_SIZE).coerceIn(0.0, TABLE_SIZE.toDouble())
            val i = pos.toInt().coerceAtMost(TABLE_SIZE - 1)
            return lengths[i] + (lengths[i + 1] - lengths[i]) * (pos - i)
        }

        fun angleAt(length: Double): Double {
            var lo = 0
            var hi = TABLE_SIZE
            while(hi - lo > 1) {
                val mid = (lo + hi) / 2
                if(lengths[mid] <= length) lo = mid else hi = mid
            }
            val span = lengths[hi] - lengths[lo]
            val frac = if(span > 0.0) ((length - lengths[lo]) / span).coerceIn(0.0, 1.0) else 0.0
            return T_START + (lo + frac) * (T_END - T_START) / TABLE_SIZE
        }
    }

    // ---- what the last arranged keyboard looked like ------------------------------------------

    private class Slot(val key: Key, val weight: Float, val flatLeft: Float, val flatRight: Float)
    private class SlotMap(val from: Float, val to: Float, val flatLeft: Float, val flatRight: Float)
    /** One ring: an oval [a] wide and [b] tall (as radii), and which part of the straight row each stretch of it stands for. */
    private class RingMap(val a: Float, val b: Float, val table: ArcTable, val lengthStart: Double, val lengthEnd: Double, val flatY: Float, val slots: List<SlotMap>)
    private class SwipeMap(val cx: Float, val cy: Float, val rings: List<RingMap>, val flatRowHeight: Float, val mirrorWidth: Float?)
    private class Guide(val cx: Float, val cy: Float, val ovals: List<Pair<Float, Float>>, val dash: Float, val strokeWidth: Float, val mirrorWidth: Float?)

    @Volatile private var swipeMap: SwipeMap? = null
    @Volatile private var guide: Guide? = null

    /** How far the space bar is turned, in degrees, and how thick it is in pixels. Read when it is drawn. */
    @Volatile @JvmStatic var spaceAngle: Float = -45.0f
        private set
    @Volatile @JvmStatic var spaceThickness: Float = 0.0f
        private set

    private fun isCharacter(key: Key) = key.code > 0 || key.code == Constants.CODE_OUTPUT_TEXT

    private fun flatSlot(key: Key, weight: Float) =
        Slot(key, weight, key.hitBox.left.toFloat(), key.hitBox.right.toFloat())

    /**
     * Returns the same keys at their places on the rings. [width] and [height] are the size of the key
     * area in pixels. [numberRow] is the row index of the number row, or -1. If the layout does not look
     * like a normal keyboard (no Enter key, too few rows), the keys are returned unchanged.
     */
    fun arrange(keys: List<Key>, width: Int, height: Int, density: Float, numberRow: Int, isAlphabet: Boolean, left: Boolean): List<Key> {
        if(isAlphabet) swipeMap = null
        guide = null

        val real = keys.filter { !it.isSpacer }
        val enter = real.firstOrNull { it.code == Constants.CODE_ENTER } ?: return keys
        val byRow = real.groupBy { it.row }.toSortedMap()
        val bottomIndex = enter.row

        var upperRows = byRow.filterKeys { it != bottomIndex }
        // There is no room for five rings. With the number row on, the letter pages drop it (digits are on
        // the ?123 page), and the other pages drop the filler row that sits under it.
        if(upperRows.size >= 4 && numberRow >= 0) {
            val drop = if(isAlphabet) numberRow else numberRow + 1
            upperRows = upperRows.filterKeys { it != drop }
        }
        if(upperRows.size < 2 || upperRows.size > 4) return keys

        val upper = upperRows.values.map { row -> row.sortedBy { it.x } }
        val bottom = (byRow[bottomIndex] ?: return keys).sortedBy { it.x }.filter { it !== enter }

        // Letters stay on their ring. Backspace and other keys from the right side go to the top end of
        // the outer ring; shift and other keys from the left side start the last letter ring, beside "z".
        val leftExtras = mutableListOf<Key>()
        val rightExtras = mutableListOf<Key>()
        val letterRings = upper.map { row ->
            val middle = row.size / 2
            row.forEachIndexed { i, key ->
                if(!isCharacter(key)) { if(i < middle) leftExtras.add(key) else rightExtras.add(key) }
            }
            row.filter { isCharacter(it) }
        }.filter { it.isNotEmpty() }
        if(letterRings.size < 2) return keys

        val rings = letterRings.mapIndexed { i, row ->
            val slots = row.map { flatSlot(it, 1.0f) }.toMutableList()
            if(i == 0) {
                val edge = slots.last().flatRight
                rightExtras.forEach { slots.add(Slot(it, 1.0f, edge, edge)) }
            }
            if(i == letterRings.size - 1) {
                val edge = slots.first().flatLeft
                leftExtras.reversed().forEach { slots.add(0, Slot(it, 1.0f, edge, edge)) }
            }
            slots as List<Slot>
        }.toMutableList()
        if(bottom.isNotEmpty()) {
            rings.add(bottom.map {
                flatSlot(it, when {
                    it.code == Constants.CODE_SPACE -> 2.8f
                    isCharacter(it) -> 0.85f
                    else -> 1.0f
                })
            })
        }

        val d = density
        val inset = 46.0f * d                 // how far the Enter key's center is from the right and bottom edges
        val hubRadius = 27.0f * d
        val half = 20.0f * d                  // half of the largest key
        val cx = width - inset
        val cy = height - inset
        val count = rings.size

        // Height of each oval: evenly spaced from just under the top edge down to just outside the Enter key
        val outerB = cy - half - 2.0f * d
        val innerB = hubRadius + 22.0f * d
        if(outerB - innerB < 24.0f * d * (count - 1)) return keys
        val stepB = min(48.0f * d, (outerB - innerB) / (count - 1))

        // Width of each oval: the outer one stops short of the left quarter of the screen, which a right
        // thumb cannot reach, and the others follow at an even gap
        val outerA = (cx - width * 0.22f - half).coerceAtLeast(outerB * 0.8f)
        val lastB = outerB - (count - 1) * stepB
        val stepA = min(42.0f * d, (outerA - lastB * 1.25f) / (count - 1))
        if(stepA < 22.0f * d) return keys

        val out = ArrayList<Key>(real.size)
        val ringMaps = ArrayList<RingMap>()

        rings.forEachIndexed { ringIndex, ringSlots ->
            // For the left thumb the whole picture is mirrored afterwards, so the order along each ring is
            // reversed here to keep the letters reading left to right
            val slots = if(left) ringSlots.reversed() else ringSlots
            val b = outerB - ringIndex * stepB
            val a = outerA - ringIndex * stepA
            val stretch = a / b
            val table = ArcTable(stretch)
            // A ring may run a little past "straight left" and "straight up", as far as the edges allow
            val slack = inset - half - 2.0f * d
            val start = PI - asin((slack / b).coerceIn(0.0f, 0.75f).toDouble())
            val end = 1.5 * PI + asin((slack / a).coerceIn(0.0f, 0.75f).toDouble())
            val lengthStart = table.lengthAt(start)
            val lengthEnd = table.lengthAt(end)
            val totalWeight = slots.sumOf { it.weight.toDouble() }
            val pitch = (b * (lengthEnd - lengthStart) / totalWeight).toFloat()
            // Keys sit edge to edge along the ring, and never wider than the gap to the next ring
            val size = min(min(pitch - 1.5f * d, min(stepB, stepA) - 3.0f * d), 2.0f * half).coerceAtLeast(18.0f * d)

            val slotMaps = ArrayList<SlotMap>()
            var used = 0.0
            slots.forEach { slot ->
                val from = used / totalWeight
                used += slot.weight
                val to = used / totalWeight
                slotMaps.add(SlotMap(from.toFloat(), to.toFloat(), slot.flatLeft, slot.flatRight))

                val angle = table.angleAt(lengthStart + (from + to) / 2.0 * (lengthEnd - lengthStart))
                val centerX = cx + a * cos(angle).toFloat()
                val centerY = cy + b * sin(angle).toFloat()

                if(slot.key.code == Constants.CODE_SPACE) {
                    // The space bar is a long pill turned to follow the ring. Its key is a square big enough to hold it.
                    val length = (pitch * slot.weight - 3.0f * d).roundToInt()
                    val tangentX = -a * sin(angle).toFloat()
                    val tangentY = b * cos(angle).toFloat()
                    spaceAngle = Math.toDegrees(atan2(tangentY, tangentX).toDouble()).toFloat()
                    spaceThickness = size
                    out.add(place(slot.key, centerX, centerY, length, length, 2.0f * d, width, height))
                } else {
                    val keySize = size.roundToInt()
                    out.add(place(slot.key, centerX, centerY, keySize, keySize, (pitch - size) / 2.0f + 4.0f * d, width, height))
                }
            }

            val flatY = slots.map { it.key }.filter { isCharacter(it) || it.code == Constants.CODE_SPACE }
                .ifEmpty { slots.map { it.key } }
                .map { it.y + it.height / 2.0f + it.verticalGap / 2.0f }.average().toFloat()
            ringMaps.add(RingMap(a, b, table, lengthStart, lengthEnd, flatY, slotMaps))
        }

        val hubSize = (hubRadius * 2.0f).roundToInt()
        out.add(place(enter, cx, cy, hubSize, hubSize, 6.0f * d, width, height))

        // Two small buttons in the far corner: switch thumbs, and back to the full keyboard
        val template = real.firstOrNull { it.code == Constants.CODE_SHIFT } ?: real.firstOrNull { !isCharacter(it) && it !== enter }
        if(template != null) {
            val cornerSize = (36.0f * d).roundToInt()
            val cornerY = height - 26.0f * d
            listOf(
                Triple(OrbitArcSideAction.keyCode, "action_orbit_arc_side", 28.0f * d),
                Triple(OrbitArcAction.keyCode, "action_orbit_arc", 72.0f * d)
            ).forEachIndexed { i, (code, icon, centerX) ->
                out.add(place(
                    template.copy(
                        code = code,
                        label = "",
                        iconId = icon,
                        hintLabel = null,
                        hintIconId = null,
                        moreKeys = listOf(),
                        moreKeysColumnAndFlags = 0,
                        visualStyle = KeyVisualStyle.Functional,
                        actionFlags = KeyConsts.ACTION_FLAGS_NO_KEY_PREVIEW,
                        outputText = null,
                        altCode = Constants.CODE_UNSPECIFIED,
                        flickKeys = null,
                        labelOverride = null,
                        iconOverride = null,
                        row = 90,
                        column = i,
                        swipeCodeOverride = null
                    ),
                    centerX, cornerY, cornerSize, cornerSize, 3.0f * d, width, height
                ))
            }
        }

        val placed = if(left) {
            spaceAngle = -spaceAngle
            out.map {
                val x = width - it.x - it.width
                it.copy(x = x, hitBox = Rect(width - it.hitBox.right, it.hitBox.top, width - it.hitBox.left, it.hitBox.bottom))
            }
        } else {
            out
        }
        val mirrorWidth = if(left) width.toFloat() else null

        if(isAlphabet) {
            val rowHeight = if(ringMaps.size >= 2) (ringMaps[1].flatY - ringMaps[0].flatY) else stepB
            swipeMap = SwipeMap(cx, cy, ringMaps, rowHeight, mirrorWidth)
        }
        guide = Guide(
            cx, cy,
            (0 until count - 1).map { (outerA - (it + 0.5f) * stepA) to (outerB - (it + 0.5f) * stepB) },
            3.0f * d, 1.5f * d, mirrorWidth
        )
        return placed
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

    // ---- swipe typing: from a point on the rings to the same point on the straight keyboard -----

    /** The straight-keyboard row height, or null when thumb arc is not showing a letter page. */
    @JvmStatic
    fun flatRowHeight(): Float? = swipeMap?.flatRowHeight

    /**
     * Maps a touch point on the arc keyboard to where it would be on the straight keyboard.
     * Returns null when thumb arc is not showing a letter page.
     */
    @JvmStatic
    fun unwarp(x: Float, y: Float): Pair<Float, Float>? {
        val map = swipeMap ?: return null
        val rings = map.rings
        if(rings.size < 2) return null

        val dx = (map.mirrorWidth?.let { it - x } ?: x) - map.cx
        val dy = y - map.cy

        // Which two rings the point is between: outside means its "oval value" is above 1
        fun ovalValue(a: Float, b: Float) = (dx / a) * (dx / a) + (dy / b) * (dy / b)
        var i = 0
        while(i < rings.size - 2 && ovalValue(rings[i + 1].a, rings[i + 1].b) < 1.0f) i++
        val outer = rings[i]
        val inner = rings[i + 1]

        // How far from the outer ring toward the inner one: 0 on the outer ring, 1 on the inner ring.
        // Found by sliding an oval between the two until it passes through the point.
        var lo = -0.6f
        var hi = 1.6f
        for(n in 0 until 22) {
            val mid = (lo + hi) / 2.0f
            val a = outer.a + (inner.a - outer.a) * mid
            val b = outer.b + (inner.b - outer.b) * mid
            if(a <= 1.0f || b <= 1.0f || ovalValue(a, b) > 1.0f) hi = mid else lo = mid
        }
        val between = (lo + hi) / 2.0f
        val ovalA = (outer.a + (inner.a - outer.a) * between).coerceAtLeast(1.0f)
        val ovalB = (outer.b + (inner.b - outer.b) * between).coerceAtLeast(1.0f)

        var t = atan2((dy / ovalB).toDouble(), (dx / ovalA).toDouble())
        if(t < 0.0) t += 2.0 * PI
        // Points to the right of or below the Enter key are treated as the nearest end of the rings
        if(t < T_START) t = if(t < PI / 4.0) T_END else T_START
        if(t > T_END) t = T_END

        val flatOuter = flatXOn(outer, t)
        val flatInner = flatXOn(inner, t)
        val flatX = flatOuter + (flatInner - flatOuter) * between.coerceIn(0.0f, 1.0f)
        val flatY = outer.flatY + (inner.flatY - outer.flatY) * between
        return flatX to flatY
    }

    private fun flatXOn(ring: RingMap, t: Double): Float {
        val length = ring.table.lengthAt(t)
        val span = ring.lengthEnd - ring.lengthStart
        val f = (if(span > 0.0) (length - ring.lengthStart) / span else 0.0).coerceIn(0.0, 1.0).toFloat()
        val slot = ring.slots.firstOrNull { f <= it.to } ?: ring.slots.last()
        val within = if(slot.to > slot.from) ((f - slot.from) / (slot.to - slot.from)).coerceIn(0.0f, 1.0f) else 0.0f
        return slot.flatLeft + (slot.flatRight - slot.flatLeft) * within
    }

    // ---- the dotted ring lines between the rows of keys -------------------------------------

    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val guideRect = RectF()

    /** Draws the dotted lines between the rings. Does nothing when thumb arc is off. */
    @JvmStatic
    fun drawGuides(canvas: Canvas, offsetX: Float, offsetY: Float, color: Int) {
        val g = guide ?: return
        guidePaint.color = color
        guidePaint.strokeWidth = g.strokeWidth
        guidePaint.pathEffect = DashPathEffect(floatArrayOf(g.dash * 0.4f, g.dash * 2.4f), 0.0f)
        val centerX = g.mirrorWidth?.let { it - g.cx } ?: g.cx
        g.ovals.forEach { (a, b) ->
            guideRect.set(
                offsetX + centerX - a, offsetY + g.cy - b,
                offsetX + centerX + a, offsetY + g.cy + b
            )
            canvas.drawArc(guideRect, if(g.mirrorWidth != null) 260.0f else 170.0f, 110.0f, false, guidePaint)
        }
    }
}

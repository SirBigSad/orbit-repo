package org.futo.inputmethod.latin.uix

// Orbit Keyboard: drawing helpers for the Orbit look. Added by the Orbit Keyboard fork.

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.PathParser
import java.util.Calendar

/** Space Grotesk at medium weight, the launcher's display font, for the letters on the keys. */
object OrbitFont {
    private var loaded = false
    private var typeface: Typeface? = null

    fun keys(context: Context): Typeface? {
        if(loaded) return typeface
        loaded = true
        typeface = try {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Typeface.Builder(context.assets, "fonts/SpaceGrotesk.ttf")
                    .setFontVariationSettings("'wght' 500")
                    .build()
            } else {
                Typeface.createFromAsset(context.assets, "fonts/SpaceGrotesk.ttf")
            }
        } catch(e: Exception) {
            null // the font was not bundled: the phone's own font is used
        }
        return typeface
    }
}

/** A circle centered in its bounds, with an optional ring or soft glow. Used for the hold menu's choices. */
class OrbitCircleDrawable(
    private val fillColor: Int,
    private val ringColor: Int?,
    private val glowColor: Int?,
    private val insetPx: Float,
    private val ringWidthPx: Float
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val outer = minOf(b.width(), b.height()) / 2.0f
        val r = (outer - insetPx).coerceAtLeast(1.0f)

        if(glowColor != null) {
            paint.style = Paint.Style.FILL
            paint.color = glowColor
            paint.alpha = paint.alpha * alphaValue / 255
            canvas.drawCircle(cx, cy, outer, paint)
        }

        paint.style = Paint.Style.FILL
        paint.color = fillColor
        paint.alpha = paint.alpha * alphaValue / 255
        canvas.drawCircle(cx, cy, r, paint)

        if(ringColor != null) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = ringWidthPx
            paint.color = ringColor
            paint.alpha = paint.alpha * alphaValue / 255
            canvas.drawCircle(cx, cy, r - ringWidthPx / 2.0f, paint)
        }
    }

    override fun setAlpha(alpha: Int) { alphaValue = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** A pill with a soft, wider glow behind it. Used for the Enter key. */
class OrbitGlowPillDrawable(
    private val fillColor: Int,
    private val glowColor: Int,
    private val insetPx: Float
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = android.graphics.RectF()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val b = bounds
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        paint.color = glowColor
        paint.alpha = paint.alpha * alphaValue / 255
        canvas.drawRoundRect(rect, rect.height() / 2.0f, rect.height() / 2.0f, paint)
        rect.inset(insetPx, insetPx)
        paint.color = fillColor
        paint.alpha = paint.alpha * alphaValue / 255
        canvas.drawRoundRect(rect, rect.height() / 2.0f, rect.height() / 2.0f, paint)
    }

    override fun setAlpha(alpha: Int) { alphaValue = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * The space bar in thumb arc mode: a long pill turned to follow its ring. The key itself is a square;
 * the pill is drawn across it at the angle OrbitArc worked out when it placed the key.
 */
class OrbitTurnedPillDrawable(
    private val fillColor: Int,
    private val ringColor: Int,
    private val ringWidthPx: Float,
    private val markColor: Int
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = android.graphics.RectF()
    private val markPath = Path()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val length = minOf(b.width(), b.height()).toFloat()
        val thickness = org.futo.inputmethod.v2keyboard.OrbitArc.spaceThickness
            .let { if(it <= 0.0f) length / 2.5f else it }.coerceAtMost(length)
        rect.set(cx - length / 2.0f, cy - thickness / 2.0f, cx + length / 2.0f, cy + thickness / 2.0f)

        canvas.save()
        canvas.rotate(org.futo.inputmethod.v2keyboard.OrbitArc.spaceAngle, cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = fillColor
        paint.alpha = paint.alpha * alphaValue / 255
        canvas.drawRoundRect(rect, thickness / 2.0f, thickness / 2.0f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = ringWidthPx
        paint.color = ringColor
        paint.alpha = paint.alpha * alphaValue / 255
        rect.inset(ringWidthPx / 2.0f, ringWidthPx / 2.0f)
        canvas.drawRoundRect(rect, thickness / 2.0f, thickness / 2.0f, paint)
        // The space mark: a shallow tray shape in the middle of the pill
        val markHalf = length * 0.16f
        val markDrop = thickness * 0.14f
        paint.strokeWidth = ringWidthPx * 2.0f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.color = markColor
        paint.alpha = paint.alpha * alphaValue / 255
        markPath.rewind()
        markPath.moveTo(cx - markHalf, cy - markDrop)
        markPath.lineTo(cx - markHalf, cy + markDrop)
        markPath.lineTo(cx + markHalf, cy + markDrop)
        markPath.lineTo(cx + markHalf, cy - markDrop)
        canvas.drawPath(markPath, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { alphaValue = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** The launcher's little picture for each month (snowflake, heart, clover...), drawn on the space bar. */
object OrbitMotif {
    // For each month: a filled shape and a stroked shape, on a 24 x 24 grid. Empty means none.
    private val SHAPES = arrayOf(
        "" to "M12 2v20 M3.3 7l17.4 10 M3.3 17l17.4-10 M9 3.5l3 2.5 3-2.5 M9 20.5l3-2.5 3 2.5",
        "M12 21s-7.5-4.6-9.6-9.3A5.4 5.4 0 0 1 12 6.3a5.4 5.4 0 0 1 9.6 5.4C19.5 16.4 12 21 12 21z" to "",
        "M7.8 7.2a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0-8.4 0 M3.2 13.4a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0-8.4 0 M12.4 13.4a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0-8.4 0" to "M12 13q1 5 4 9",
        "M12 2.5c3.8 5.2 6.5 8.6 6.5 11.8a6.5 6.5 0 0 1-13 0c0-3.2 2.7-6.6 6.5-11.8z" to "",
        "M8.4 6.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0-7.2 0 M13.6 10.3a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0-7.2 0 M11.6 16.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0-7.2 0 M5.2 16.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0-7.2 0 M3.2 10.3a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0-7.2 0" to "",
        "M7.4 12a4.6 4.6 0 1 0 9.2 0a4.6 4.6 0 1 0-9.2 0" to "M12 1.5v3 M12 19.5v3 M1.5 12h3 M19.5 12h3 M4.6 4.6l2.1 2.1 M17.3 17.3l2.1 2.1 M4.6 19.4l2.1-2.1 M17.3 6.7l2.1-2.1",
        "M12 2.5l2.8 6 6.5.7-4.9 4.4 1.4 6.4L12 16.8 6.2 20l1.4-6.4-4.9-4.4 6.5-.7z" to "",
        "" to "M1 9c2.5-2.5 5-2.5 7.5 0s5 2.5 7.5 0 5-2.5 7.5 0 M1 15.5c2.5-2.5 5-2.5 7.5 0s5 2.5 7.5 0 5-2.5 7.5 0",
        "M4.5 19.5C4.5 10 10.5 3.5 20.5 3.5c0 10-6.5 16-16 16z" to "",
        "M15.5 3a9 9 0 1 0 6 15.4A7.3 7.3 0 0 1 15.5 3z" to "",
        "M12 2l2 4.5 3-1.5-.5 4 4.5-.5-2.5 3.5 3 2-4.5 1 .5 3.5-4-2.2V22h-1.5v-5.7l-4 2.2.5-3.5-4.5-1 3-2-2.5-3.5 4.5.5-.5-4 3 1.5z" to "",
        "M5 14a7 7 0 1 0 14 0a7 7 0 1 0-14 0 M10 6.5h4v2h-4z" to "M12 3v3.5"
    )

    private val cache = HashMap<Int, Pair<Path?, Path?>>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun parse(data: String): Path? =
        if(data.isEmpty()) null else try { PathParser.createPathFromPathData(data) } catch(e: Exception) { null }

    /** Draws this month's picture in a square of [size] pixels whose top-left corner is ([left], [top]). */
    @JvmStatic
    fun draw(canvas: Canvas, left: Float, top: Float, size: Float, color: Int, alpha: Int) {
        if(size <= 0.0f) return
        val month = Calendar.getInstance().get(Calendar.MONTH).coerceIn(0, 11)
        val shapes = cache.getOrPut(month) { parse(SHAPES[month].first) to parse(SHAPES[month].second) }

        canvas.save()
        canvas.translate(left, top)
        canvas.scale(size / 24.0f, size / 24.0f)
        paint.color = color
        paint.alpha = alpha
        shapes.first?.let {
            paint.style = Paint.Style.FILL
            canvas.drawPath(it, paint)
        }
        shapes.second?.let {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.8f
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawPath(it, paint)
        }
        canvas.restore()
    }
}

/** The dotted line that joins the choices of a fanned-out hold menu. */
object OrbitHoldArc {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()

    @JvmStatic
    fun draw(canvas: Canvas, keys: Collection<org.futo.inputmethod.keyboard.Key>, offsetX: Float, offsetY: Float, density: Float) {
        if(keys.size < 3) return
        val sorted = keys.sortedBy { it.x }
        val ys = sorted.map { it.y }
        // Only a single fanned-out row gets the line: a plain grid of choices does not
        if(ys.max() - ys.min() < 2 || ys.max() - ys.min() > sorted.first().height) return

        path.rewind()
        sorted.forEachIndexed { i, key ->
            val x = offsetX + key.x + key.width / 2.0f
            val y = offsetY + key.y + key.height / 2.0f
            if(i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        paint.color = 0x55FFFFFF
        paint.strokeWidth = 1.5f * density
        paint.pathEffect = android.graphics.ComposePathEffect(
            android.graphics.DashPathEffect(floatArrayOf(1.2f * density, 6.0f * density), 0.0f),
            android.graphics.CornerPathEffect(24.0f * density)
        )
        canvas.drawPath(path, paint)
    }
}

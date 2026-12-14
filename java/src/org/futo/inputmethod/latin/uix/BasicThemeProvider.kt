package org.futo.inputmethod.latin.uix

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.util.Log
import android.util.TypedValue
import androidx.annotation.ColorInt
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withClip
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import org.futo.inputmethod.keyboard.Key
import org.futo.inputmethod.keyboard.Keyboard
import org.futo.inputmethod.keyboard.internal.KeyDrawParams
import org.futo.inputmethod.keyboard.internal.KeyboardIconsSet
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.actions.AllActions
import org.futo.inputmethod.latin.uix.actions.AllActionsMap
import org.futo.inputmethod.latin.uix.theme.AdvancedThemeMatcher
import org.futo.inputmethod.latin.uix.theme.KeyBackground
import org.futo.inputmethod.v2keyboard.Direction
import org.futo.inputmethod.v2keyboard.KeyVisualStyle

val KeyBordersSetting = SettingsKey(booleanPreferencesKey("keyBorders"), true)
val HiddenKeysSetting = SettingsKey(booleanPreferencesKey("hiddenKeys1"), false)
val KeyHintsSetting   = SettingsKey(booleanPreferencesKey("keyHints"), true) // Orbit Keyboard: symbol hints on by default

fun<T> Preferences.get(key: SettingsKey<T>): T {
    return this[key.key] ?: key.default
}

class FlickClipDrawable(
    private val background: Drawable,
    private val inner: Drawable,
    private val quarter: Direction?
) : Drawable() {
    private val clipPath = Path()

    override fun onBoundsChange(b: Rect) {
        super.onBoundsChange(b)
        inner.bounds = b
        background.bounds = b

        (inner as? GradientDrawable)?.setSize(b.width(), b.height())
        (background as? GradientDrawable)?.setSize(b.width(), b.height())

        val L = b.left.toFloat()
        val T = b.top.toFloat()
        val R = b.right.toFloat()
        val B = b.bottom.toFloat()

        val CX = b.exactCenterX()
        val CY = b.exactCenterY()

        clipPath.reset()

        if(quarter != null) {
            clipPath.moveTo(CX, CY)
            when (quarter) {
                Direction.NorthWest -> {
                    clipPath.lineTo(CX, T)
                    clipPath.lineTo(L, T)
                    clipPath.lineTo(L, CY)
                }

                Direction.NorthEast -> {
                    clipPath.lineTo(CX, T)
                    clipPath.lineTo(R, T)
                    clipPath.lineTo(R, CY)
                }

                Direction.SouthEast -> {
                    clipPath.lineTo(CX, B)
                    clipPath.lineTo(R, B)
                    clipPath.lineTo(R, CY)
                }

                Direction.SouthWest -> {
                    clipPath.lineTo(CX, B)
                    clipPath.lineTo(L, B)
                    clipPath.lineTo(L, CY)
                }

                Direction.North -> {
                    clipPath.lineTo(L, T)
                    clipPath.lineTo(R, T)
                }

                Direction.West -> {
                    clipPath.lineTo(L, B)
                    clipPath.lineTo(L, T)
                }

                Direction.East -> {
                    clipPath.lineTo(R, B)
                    clipPath.lineTo(R, T)
                }

                Direction.South -> {
                    clipPath.lineTo(L, B)
                    clipPath.lineTo(R, B)
                }
            }
            clipPath.close()
        } else {
            val radius = minOf(bounds.width(), bounds.height()) / 2.0f
            clipPath.addCircle(CX, CY, radius / 1.4f, Path.Direction.CW)
        }
    }

    override fun draw(canvas: Canvas) {
        background.draw(canvas)
        canvas.withClip(clipPath) {
            inner.draw(canvas)
        }
    }

    override fun setAlpha(alpha: Int) {
        inner.alpha = alpha
        background.alpha = alpha
    }

    override fun setColorFilter(cf: ColorFilter?) {
        inner.colorFilter = cf
        background.colorFilter = cf
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}


class BasicThemeProvider(val context: Context, val colorScheme: KeyboardColorScheme) :
    DynamicThemeProvider {
    override val layers: List<Int> get() = kdcMatcher.layers
    override val keyBorders: Boolean

    override val keyboardColor: Int
    override val actionBarColor: Color
    override val keyColor: Int

    override val keyboardBackground: Drawable
    override val keyBackground: Drawable

    val keyFeedback: KeyBackground

    override val moreKeysTextColor: Int
    override val moreKeysKeyboardBackground: Drawable

    override val displayDpi: Int

    override val hintColor: Int?

    override var typefaceOverride: Typeface? = null
    override val themeTypeface: Typeface?

    val kdcMatcher = AdvancedThemeMatcher(context, this, colorScheme)
    override fun selectKeyDrawingConfiguration(
        keyboard: Keyboard?,
        params: KeyDrawParams,
        key: Key,
        layer: Int,
    ) = kdcMatcher.matchKeyDrawingConfiguration(keyboard, params, key, layer)

    override fun getPreviewBackground(
        keyboard: Keyboard?,
        key: Key
    ): KeyBackground = kdcMatcher.matchKeyPopup(keyboard, key)?.let {
        if(it.foregroundColor == null) it.copy(foregroundColor = keyFeedback.foregroundColor) else it
    } ?: keyFeedback

    private val colors: HashMap<Int, Int> = HashMap()
    override fun getColor(i: Int): Int? {
        return colors[i]
    }


    private val drawables: HashMap<Int, Drawable> = HashMap()
    override fun getDrawable(i: Int): Drawable? {
        return drawables[i]
    }

    val icons: HashMap<String, Drawable?> = hashMapOf()
    override fun getIcon(iconName: String): Drawable? {
        if(iconName == KeyboardIconsSet.ICON_UNDEFINED) return null

        if(!icons.containsKey(iconName)) {
            Log.e("BasicThemeProvider", "Unknown icon $iconName")
        }

        return icons[iconName]
    }

    val keyStyles: Map<KeyVisualStyle, VisualStyleDescriptor>
    override fun getKeyStyleDescriptor(visualStyle: KeyVisualStyle): VisualStyleDescriptor {
        return keyStyles[visualStyle]!!
    }

    private fun dp(dp: Dp): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.value,
            context.resources.displayMetrics
        );
    }

    private fun coloredRectangle(@ColorInt color: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
        }
    }

    private fun coloredRoundedRectangle(@ColorInt color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(color)
        }
    }

    private fun coloredOval(@ColorInt color: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            cornerRadius = Float.MAX_VALUE
            setColor(color)
        }
    }

    private fun StateListDrawable.addStateWithHighlightLayerOnPressed(@ColorInt highlight: Int, stateSet: IntArray, drawable: Drawable, cornerRadius: Dp = 8.dp) {
        addState(intArrayOf(android.R.attr.state_pressed) + stateSet, LayerDrawable(
            arrayOf(
                drawable,
                coloredRoundedRectangle(highlight, dp(cornerRadius))
            )
        )
        )
        addState(stateSet, drawable)
    }

    /**
     * Orbit Keyboard: a keycap. The face is a little lighter at the top than at the bottom, has a fine
     * outline, and sits on a thin dark lip, which reads as a soft shadow under the key.
     */
    private fun orbitKeycap(base: Color, outline: Color, radius: Float): Drawable {
        val lip = dp(1.5.dp).toInt().coerceAtLeast(1)
        val shadow = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.Black.copy(alpha = 0.38f).toArgb())
        }
        val face = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.White.copy(alpha = 0.075f).compositeOver(base).toArgb(), base.toArgb())
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(dp(1.dp).toInt().coerceAtLeast(1), outline.toArgb())
        }
        return android.graphics.drawable.LayerDrawable(arrayOf<Drawable>(shadow, face)).apply {
            setLayerInset(0, 0, lip, 0, 0)
            setLayerInset(1, 0, 0, 0, lip)
        }
    }

    private fun makeVisualStyle(background: Int, foreground: Int, highlight: Int, foregroundPressed: Int, roundedness: Dp): VisualStyleDescriptor {
        // Orbit Keyboard: keys with a background are drawn as soft keycaps (see orbitKeycap)
        if(Color(background).alpha > 0.0f) {
            val lit = colorScheme.primary.copy(alpha = 0.18f).compositeOver(Color(background))
            val cap = orbitKeycap(Color(background), colorScheme.outlineVariant.copy(alpha = 0.7f).compositeOver(Color(background)), dp(roundedness))
            val capPressed = orbitKeycap(lit, colorScheme.primary.copy(alpha = 0.55f).compositeOver(lit), dp(roundedness))
            val fgLit = Color(foregroundPressed).compositeOver(Color(foreground)).toArgb()
            val flickFill = Color(foreground).let { it.copy(alpha = it.alpha * 0.92f) }.toArgb()
            return VisualStyleDescriptor(
                backgroundDrawable = cap,
                foregroundColor    = foreground,

                backgroundDrawablePressed = capPressed,
                foregroundColorPressed = fgLit,

                backgroundDrawableFlicking = buildMap {
                    Direction.entries.forEach {
                        put(it, FlickClipDrawable(capPressed, coloredRoundedRectangle(flickFill, dp(roundedness)), it))
                    }
                    put(null, capPressed)
                }
            )
        }

        val bg = coloredRoundedRectangle(background, dp(roundedness))
        // Orbit Keyboard: a pressed key (and each key a swipe passes over) lights up in the accent color
        val orbitLit = Color(background).alpha > 0.0f
        val bgPressed = coloredRoundedRectangle(
            if(orbitLit) colorScheme.primary.copy(alpha = 0.16f).compositeOver(Color(background)).toArgb()
            else Color(highlight).compositeOver(Color(background)).toArgb(),
            dp(roundedness)
        )
        // Orbit Keyboard: keys with a background get a thin outline, like the launcher's chips
        if(Color(background).alpha > 0.0f) {
            val outlineWidth = dp(1.dp).toInt().coerceAtLeast(1)
            val outlineColor = colorScheme.outlineVariant.toArgb()
            bg.setStroke(outlineWidth, outlineColor)
            bgPressed.setStroke(outlineWidth, colorScheme.primary.toArgb())
        }
        val fgPressed = Color(foregroundPressed).compositeOver(Color(foreground)).toArgb()

        val flickBg = Color(foreground).let {
            it.copy(alpha = it.alpha * 0.92f)
        }.toArgb()
        return VisualStyleDescriptor(
            backgroundDrawable = bg,
            foregroundColor    = foreground,

            backgroundDrawablePressed = bgPressed,
            foregroundColorPressed = fgPressed,

            backgroundDrawableFlicking = buildMap {
                Direction.entries.forEach {
                    put(it, FlickClipDrawable(bgPressed, coloredRoundedRectangle(flickBg, dp(roundedness)), it))
                }
                put(null, bgPressed)
            }
        )
    }

    val expertMode: Boolean
    val showKeyHints: Boolean

    private fun addIcon(iconName: String, drawableIntResId: Int, tint: Int) {
        addIcon(iconName, AppCompatResources.getDrawable(
            context,
            drawableIntResId
        ), tint)
    }

    private fun addIcon(iconName: String, drawable: Drawable?, tint: Int) {
        icons[iconName] = drawable?.apply {
            //setTint(tint) // breaks some stuff, its set anyway before drawing in KeyboardView now ?
        }
    }

    init {
        val advanced = colorScheme.extended.advancedThemeOptions
        displayDpi = context.resources.displayMetrics.densityDpi

        // Orbit Keyboard: Space Grotesk on the keys unless the theme brings its own font
        themeTypeface = advanced.font ?: OrbitFont.keys(context)

        expertMode = context.getSettingBlocking(HiddenKeysSetting)
        keyBorders = advanced.keyBorders ?: context.getSettingBlocking(KeyBordersSetting)
        showKeyHints = context.getSettingBlocking(KeyHintsSetting)

        hintColor = colorScheme.hintColor?.toArgb() ?: colorScheme.onSurfaceVariant.toArgb()

        val primary = colorScheme.primary.toArgb()
        val secondary = colorScheme.secondary.toArgb()
        val highlight = colorScheme.keyboardContainerPressed.toArgb()
        val highlightForeground = colorScheme.onKeyboardContainerPressed.toArgb()

        val background = colorScheme.surface.toArgb()
        val surface = colorScheme.background.toArgb()
        val outline = colorScheme.outline.toArgb()

        val primaryContainer = colorScheme.primaryContainer.toArgb()
        val onPrimaryContainer = colorScheme.onPrimaryContainer.toArgb()

        val onPrimary = colorScheme.onPrimary.toArgb()
        val onPrimaryThird = colorScheme.onPrimary.copy(alpha = 0.33f).toArgb()
        val onSecondary = colorScheme.onSecondary.toArgb()
        val onBackground = colorScheme.onBackground.toArgb()
        val onBackgroundHalf = colorScheme.onBackground.copy(alpha = 0.5f).toArgb()
        val onBackgroundThird = colorScheme.onBackground.copy(alpha = 0.33f).toArgb()

        val transparent = Color.Transparent.toArgb()
        keyboardColor = colorScheme.keyboardSurface.toArgb()
        actionBarColor = if(keyBorders) {
            colorScheme.keyboardSurface
        } else {
            colorScheme.keyboardSurfaceDim
        }

        val keyColor = if(keyBorders) {
            colorScheme.keyboardContainer.toArgb()
        } else {
            transparent
        }

        this.keyColor = keyColor

        val functionalKeyColor = if(keyBorders) {
            colorScheme.keyboardContainerVariant.toArgb()
        } else {
            transparent
        }

        val onKeyColor = if(keyBorders) {
            colorScheme.onKeyboardContainer.toArgb()
        } else {
            onBackground
        }

        val onKeyColorHalf = Color(onKeyColor).copy(alpha = 0.5f).toArgb()
        val onKeyColorThird = Color(onKeyColor).copy(alpha = 0.33f).toArgb()

        val enterKeyBackground = if(expertMode) { functionalKeyColor } else { primary }
        val enterKeyForeground = if(expertMode) { onBackgroundThird } else { onPrimary }

        colors[R.styleable.Keyboard_Key_keyTextColor] = onKeyColor
        colors[R.styleable.Keyboard_Key_keyTextInactivatedColor] = onKeyColorHalf
        colors[R.styleable.Keyboard_Key_keyPressedTextColor] = onPrimary
        colors[R.styleable.Keyboard_Key_keyTextShadowColor] = 0
        colors[R.styleable.Keyboard_Key_actionKeyTextColor] = enterKeyForeground
        colors[R.styleable.Keyboard_Key_functionalTextColor] = onKeyColor
        colors[R.styleable.Keyboard_Key_keyHintLetterColor] = onKeyColorHalf
        colors[R.styleable.Keyboard_Key_keyHintLabelColor] = onKeyColorHalf
        colors[R.styleable.Keyboard_Key_keyShiftedLetterHintInactivatedColor] = onKeyColorHalf
        colors[R.styleable.Keyboard_Key_keyShiftedLetterHintActivatedColor] = onKeyColorHalf
        colors[R.styleable.MainKeyboardView_languageOnSpacebarTextColor] = onKeyColorHalf
        colors[R.styleable.MainKeyboardView_gestureTrailColor] = primary
        colors[R.styleable.MainKeyboardView_slidingKeyInputPreviewColor] = primary

        addIcon(KeyboardIconsSet.NAME_SHIFT_KEY, R.drawable.shift, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_SHIFT_KEY_SHIFTED, R.drawable.shiftshifted, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_DELETE_KEY, R.drawable.delete, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_SETTINGS_KEY, R.drawable.settings, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_SPACE_KEY, null, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_SPACE_KEY_FOR_NUMBER_LAYOUT, R.drawable.space, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_ENTER_KEY, R.drawable.sym_keyboard_return_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_GO_KEY, R.drawable.sym_keyboard_go_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_SEARCH_KEY, R.drawable.sym_keyboard_search_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_SEND_KEY, R.drawable.sym_keyboard_send_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_NEXT_KEY, R.drawable.sym_keyboard_next_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_DONE_KEY, R.drawable.sym_keyboard_done_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_PREVIOUS_KEY, R.drawable.sym_keyboard_previous_lxx_light, enterKeyForeground)
        addIcon(KeyboardIconsSet.NAME_TAB_KEY, R.drawable.sym_keyboard_tab_holo_dark, onKeyColor) // TODO: Correct tint
        addIcon(KeyboardIconsSet.NAME_ZWNJ_KEY, R.drawable.sym_keyboard_zwnj_lxx_dark, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_ZWJ_KEY, R.drawable.sym_keyboard_zwj_lxx_dark, onPrimary)
        addIcon(KeyboardIconsSet.NAME_NUMPAD, R.drawable.numpad, onKeyColor)
        addIcon(KeyboardIconsSet.NAME_JAPANESE_KEY, R.drawable.japanesekey, onKeyColor)

        addIcon(KeyboardIconsSet.NAME_EMOJI_ACTION_KEY, R.drawable.smile, onPrimary)
        addIcon(KeyboardIconsSet.NAME_EMOJI_NORMAL_KEY, R.drawable.smile, onKeyColor)

        // Add by name (action_emoji)
        AllActionsMap.forEach { (i, it) ->
            addIcon("action_${i}", it.icon, onKeyColor)
        }

        // Add by id (action_0)
        AllActions.forEachIndexed { i, it ->
            addIcon("action_${i}", it.icon, onKeyColor)
        }

        if(!showKeyHints) {
            colors[R.styleable.Keyboard_Key_keyHintLetterColor] = transparent
            colors[R.styleable.Keyboard_Key_keyHintLabelColor] = transparent
        }

        if(expertMode) {
            colors[R.styleable.Keyboard_Key_keyTextColor] = transparent
            colors[R.styleable.Keyboard_Key_keyTextInactivatedColor] = transparent
            colors[R.styleable.Keyboard_Key_keyHintLetterColor] = transparent
            colors[R.styleable.Keyboard_Key_keyHintLabelColor] = transparent


            // Note: We don't fully hide some things, but fade them away as they may be important landmarks
            colors[R.styleable.Keyboard_Key_functionalTextColor] = onKeyColorThird
        }

        keyboardBackground = coloredRectangle(0x00000000)

        val roundness = advanced.keyRoundness
        // Orbit Keyboard: round keys in thumb arc mode
        val orbitArcOn = org.futo.inputmethod.v2keyboard.OrbitArc.isOn(context)
        val keyCornerRadius = if(orbitArcOn) 48.dp else 11.dp * roundness

        val spaceCornerRadius = if(keyBorders) {
            keyCornerRadius
        } else {
            48.dp * roundness
        }

        val actionKeyRadius = 128.dp * roundness

        keyStyles = mapOf(
            KeyVisualStyle.Action to if(expertMode) {
                VisualStyleDescriptor(
                    backgroundDrawable = coloredRoundedRectangle(colorScheme.outline.copy(alpha = 0.1f).toArgb(), dp(actionKeyRadius)),
                    foregroundColor    = colorScheme.onSurface.copy(alpha = 0.6f).toArgb(),

                    backgroundDrawablePressed = coloredRoundedRectangle(colorScheme.outline.copy(alpha = 0.6f).toArgb(), dp(actionKeyRadius)),
                    foregroundColorPressed    = colorScheme.onSurface.toArgb()
                )
            } else {
                VisualStyleDescriptor(
                    // Orbit Keyboard: the Enter key has a soft glow ring, like the launcher's main button
                    backgroundDrawable = OrbitGlowPillDrawable(colorScheme.primary.toArgb(), colorScheme.primary.copy(alpha = 0.18f).toArgb(), dp(4.dp)),
                    foregroundColor    = colorScheme.onPrimary.toArgb(),

                    backgroundDrawablePressed = OrbitGlowPillDrawable(colorScheme.secondaryContainer.toArgb(), colorScheme.primary.copy(alpha = 0.3f).toArgb(), dp(4.dp)),
                    foregroundColorPressed    = colorScheme.onSecondaryContainer.toArgb()
                )
            },

            KeyVisualStyle.Normal to if(keyBorders) {
                makeVisualStyle(
                    keyColor,
                    if(expertMode) transparent else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius,
                )
            } else {
                makeVisualStyle(
                    transparent,
                    if(expertMode) transparent else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius
                )
            },

            KeyVisualStyle.MoreKey to VisualStyleDescriptor(
                // was previously coloredRoundedRectangle(colorScheme.keyboardPress.toArgb(), dp(keyCornerRadius)),
                // but it doesn't seem necessary anymore, because MoreKeysKeyboardView draws the same background
                // Orbit Keyboard: each choice is its own pill, with no box behind the menu
                backgroundDrawable = OrbitCircleDrawable(
                    fillColor = colorScheme.keyboardContainerVariant.toArgb(),
                    ringColor = colorScheme.outlineVariant.toArgb(),
                    glowColor = null,
                    insetPx = dp(3.dp),
                    ringWidthPx = dp(1.dp)
                ),
                foregroundColor = colorScheme.onKeyboardContainer.toArgb(),

                backgroundDrawablePressed = OrbitCircleDrawable(
                    fillColor = primary,
                    ringColor = null,
                    glowColor = colorScheme.primary.copy(alpha = 0.22f).toArgb(),
                    insetPx = dp(3.dp),
                    ringWidthPx = 0.0f
                ),
                foregroundColorPressed = onPrimary
            ),

            KeyVisualStyle.Functional to if(keyBorders) {
                makeVisualStyle(
                    functionalKeyColor,
                    if(expertMode) Color(onKeyColor).copy(alpha = 0.2f).toArgb() else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius
                )
            } else {
                makeVisualStyle(
                    transparent,
                    if(expertMode) Color(onKeyColor).copy(alpha = 0.2f).toArgb() else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius
                )
            },

            KeyVisualStyle.StickyOff to if(keyBorders) {
                makeVisualStyle(
                    keyColor,
                    if(expertMode) Color(onKeyColor).copy(alpha = 0.2f).toArgb() else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius
                )
            } else {
                makeVisualStyle(
                    transparent,
                    if(expertMode) Color(onKeyColor).copy(alpha = 0.2f).toArgb() else onKeyColor,
                    highlight, highlightForeground,
                    keyCornerRadius
                )
            },

            KeyVisualStyle.NoBackground to makeVisualStyle(transparent, onBackground, highlight, highlightForeground, keyCornerRadius),

            KeyVisualStyle.StickyOn to makeVisualStyle(
                colorScheme.secondary.toArgb(),
                colorScheme.onSecondary.toArgb(),
                highlight, highlightForeground,
                keyCornerRadius
            ),

            KeyVisualStyle.Spacebar to when {
                // Orbit Keyboard: in thumb arc mode the space bar is a pill turned to follow its ring
                orbitArcOn -> VisualStyleDescriptor(
                    backgroundDrawable = OrbitTurnedPillDrawable(colorScheme.keyboardContainerVariant.toArgb(), colorScheme.outline.toArgb(), dp(1.dp), colorScheme.onSurfaceVariant.toArgb()),
                    foregroundColor = onKeyColor,
                    backgroundDrawablePressed = OrbitTurnedPillDrawable(
                        colorScheme.primaryContainer.toArgb(), colorScheme.primary.toArgb(), dp(1.dp), colorScheme.onPrimaryContainer.toArgb()
                    ),
                    foregroundColorPressed = onKeyColor
                )
                keyBorders -> makeVisualStyle(keyColor, onKeyColor, highlight, highlightForeground, spaceCornerRadius)
                expertMode -> makeVisualStyle(
                    colorScheme.outline.copy(alpha = 0.1f).toArgb(),
                    onKeyColor,
                    highlight, highlightForeground,
                    spaceCornerRadius
                )
                else -> makeVisualStyle(
                    highlight,
                    onKeyColor,
                    background, onBackground,
                    spaceCornerRadius
                )
            }
        )

        keyBackground = keyStyles[KeyVisualStyle.Normal]!!.backgroundDrawable!!

        keyFeedback = KeyBackground(
            foregroundColor = colorScheme.onKeyboardContainer.toArgb(),
            outlineColor = null,
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                // Orbit Keyboard: the pop-up above a pressed key is a neutral chip with an accent outline
                intArrayOf(colorScheme.surfaceContainerHighest.toArgb(), colorScheme.surfaceContainerHighest.toArgb()),
            ).apply {
                cornerRadius = dp(keyCornerRadius)
                setStroke(dp(1.dp).toInt().coerceAtLeast(1), colorScheme.primary.toArgb())
            }
        )

        colors[R.styleable.Keyboard_Key_keyPreviewTextColor] = colorScheme.onKeyboardContainer.toArgb()

        moreKeysTextColor = colorScheme.onKeyboardContainer.toArgb()
        moreKeysKeyboardBackground = kdcMatcher.matchMoreKeysKeyboardBackground("") ?: coloredRectangle(0x00000000) // Orbit Keyboard: no box behind the hold menu

        assert(icons.keys == KeyboardIconsSet.validIcons) {
            "Icons differ. Missing: ${KeyboardIconsSet.validIcons - icons.keys}, extraneous: ${icons.keys - KeyboardIconsSet.validIcons}"
        }
    }
}
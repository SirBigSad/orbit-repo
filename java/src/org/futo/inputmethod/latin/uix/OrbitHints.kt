package org.futo.inputmethod.latin.uix

// Orbit Keyboard: short banners in the suggestion bar. Added by the Orbit Keyboard fork.
// They say what a slide gesture is doing, or that the keyboard is not learning in a password box.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.theme.Typography

object OrbitHints {
    const val NONE = 0
    const val CURSOR = 1
    const val DELETE = 2
    const val HOLD = 3

    /** Which slide gesture is in progress, if any. */
    val gesture = mutableStateOf(NONE)

    /** True while typing in a password box. */
    val secure = mutableStateOf(false)

    @JvmStatic
    fun show(which: Int) { if(gesture.value != which) gesture.value = which }

    @JvmStatic
    fun clear() { if(gesture.value != NONE) gesture.value = NONE }
}

/** The banner, if one should be showing: an icon and a line of text. */
@Composable
fun orbitBanner(hasInlineSuggestions: Boolean): Pair<Int, Int>? = when {
    OrbitHints.gesture.value == OrbitHints.CURSOR -> R.drawable.orbit_arrows to R.string.orbit_hint_cursor
    OrbitHints.gesture.value == OrbitHints.DELETE -> R.drawable.orbit_trash to R.string.orbit_hint_delete
    OrbitHints.gesture.value == OrbitHints.HOLD -> R.drawable.orbit_slide to R.string.orbit_hint_hold
    // A password manager's suggestions matter more than this note
    OrbitHints.secure.value && !hasInlineSuggestions -> R.drawable.orbit_lock to R.string.orbit_hint_secure
    else -> null
}

@Composable
fun RowScope.OrbitBanner(banner: Pair<Int, Int>) {
    val scheme = LocalKeyboardScheme.current
    Surface(
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .weight(1.0f)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .fillMaxHeight()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(painterResource(banner.first), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(stringResource(banner.second), style = Typography.Body.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

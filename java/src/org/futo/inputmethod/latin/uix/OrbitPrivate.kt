package org.futo.inputmethod.latin.uix

// Orbit Keyboard: private mode. Added by the Orbit Keyboard fork.
// While it is on, the keyboard does not learn words and does not save copied text to clipboard history.

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.theme.Typography

object OrbitPrivate {
    private const val KEY = "orbit_private_mode"

    /** Read by the suggestion bar, so the "Private" chip appears and disappears on its own. */
    val state = mutableStateOf(false)
    private var loaded = false

    @JvmStatic
    fun isOn(): Boolean = state.value

    fun load(context: Context) {
        if(loaded) return
        try {
            state.value = PreferenceUtils.getDefaultSharedPreferences(context).getBoolean(KEY, false)
            loaded = true
        } catch(e: Exception) { }
    }

    /** Flips private mode and returns the new value. */
    fun toggle(context: Context): Boolean {
        val next = !state.value
        state.value = next
        loaded = true
        try {
            PreferenceUtils.getDefaultSharedPreferences(context).edit().putBoolean(KEY, next).apply()
        } catch(e: Exception) { }
        return next
    }
}

/** Shown at the start of the suggestion bar while private mode is on. Tapping it turns private mode off. */
@Composable
fun OrbitPrivateChip(onClick: () -> Unit) {
    val scheme = LocalKeyboardScheme.current
    Surface(
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(painterResource(R.drawable.orbit_private), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.orbit_private_chip), style = Typography.Body.Medium, maxLines = 1)
        }
    }
}

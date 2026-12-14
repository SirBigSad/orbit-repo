package org.futo.inputmethod.latin.uix.actions

// Orbit Keyboard: toolbar buttons added by the Orbit Keyboard fork.

import android.widget.Toast
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.Action
import org.futo.inputmethod.latin.uix.OrbitPrivate

val OrbitPrivateAction = Action(
    icon = R.drawable.orbit_private,
    name = R.string.orbit_action_private,
    simplePressImpl = { manager, _ ->
        val context = manager.getContext()
        val on = OrbitPrivate.toggle(context)
        Toast.makeText(
            context,
            if(on) R.string.orbit_private_on else R.string.orbit_private_off,
            Toast.LENGTH_SHORT
        ).show()
    },
    windowImpl = null,
)

val OrbitArcAction = Action(
    icon = R.drawable.orbit_glyph,
    name = R.string.orbit_action_arc,
    simplePressImpl = { manager, _ ->
        val context = manager.getContext()
        val on = org.futo.inputmethod.v2keyboard.OrbitArc.toggle(context)
        (context as? org.futo.inputmethod.latin.LatinIME)?.orbitRebuildKeyboard()
        Toast.makeText(
            context,
            if(on) R.string.orbit_arc_on else R.string.orbit_arc_off,
            Toast.LENGTH_SHORT
        ).show()
    },
    windowImpl = null,
)

val OrbitArcSideAction = Action(
    icon = R.drawable.orbit_swap,
    name = R.string.orbit_action_arc_side,
    simplePressImpl = { manager, _ ->
        val context = manager.getContext()
        org.futo.inputmethod.v2keyboard.OrbitArc.toggleSide(context)
        (context as? org.futo.inputmethod.latin.LatinIME)?.orbitRebuildKeyboard()
    },
    windowImpl = null,
)

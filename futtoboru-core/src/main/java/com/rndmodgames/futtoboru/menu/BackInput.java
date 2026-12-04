package com.rndmodgames.futtoboru.menu;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;

/**
 * PT1-07: which input means Back on the in-game screens. The mouse's back (thumb) button does what Esc and the
 * top bar's Back do, never while a dialog is open. No UI code, so it is tested headless.
 */
public final class BackInput {

    private BackInput() {
    }

    /** @return true when a press of mouse {@code button} should go Back */
    public static boolean mouseGoesBack(int button, boolean dialogOpen) {
        return button == Buttons.BACK && !dialogOpen;
    }

    /** UX-01: true when a press of mouse {@code button} (the thumb's forward button) should go Forward */
    public static boolean mouseGoesForward(int button, boolean dialogOpen) {
        return button == Buttons.FORWARD && !dialogOpen;
    }

    /** UX-01: Alt+Left is Back, as the mouse's back button (never under a dialog or while typing) */
    public static boolean keyGoesBack(int keycode, boolean alt, boolean dialogOpen, boolean typing) {
        return keycode == Keys.LEFT && alt && !dialogOpen && !typing;
    }

    /** UX-01: Alt+Right is Forward (never under a dialog or while typing) */
    public static boolean keyGoesForward(int keycode, boolean alt, boolean dialogOpen, boolean typing) {
        return keycode == Keys.RIGHT && alt && !dialogOpen && !typing;
    }
}

package com.rndmodgames.futtoboru.menu;

import com.badlogic.gdx.Input.Buttons;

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
}

package com.rndmodgames.futtoboru.audio;

/**
 * SND-02: whether the game window has focus, set by the desktop launcher's window listener and read by a
 * {@link Mixer} built with {@code WindowFocus::isFocused} (mute when unfocused). Focused until told otherwise, so
 * headless runs and tests never mute by accident.
 */
public final class WindowFocus {

    private static volatile boolean focused = true;

    private WindowFocus() {
    }

    public static boolean isFocused() {
        return focused;
    }

    public static void setFocused(boolean value) {
        focused = value;
    }
}

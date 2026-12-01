package com.rndmodgames.futtoboru.ui.shell;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/screens/ScreenFade.java (U-20a)
/**
 * U-20a: the one transition between screens. The new screen is shown at once (the screen left never runs another
 * frame) and a full-screen veil in the theme background colour fades from opaque to clear over the {@link Motion}
 * duration. While it fades, presses (clicks, keys) go nowhere, so nothing is double-clicked on the new screen;
 * releases and mouse moves still reach it. With reduced motion, or in a theme without motion, there is no veil.
 *
 * <p>One state, never a stack: a change during a fade starts it again. Nothing is made per frame. Presentation only:
 * it never touches the delta the screen gets, only what is drawn over it and the input processor.
 */
public final class ScreenFade {

    /** the longest step of the fade in one frame, so a long first frame (building a screen) still shows it */
    public static final float MAX_STEP = 1f / 30f;

    private final Blocker blocker = new Blocker();

    private float duration;
    private float elapsed;
    private boolean active;

    /**
     * @param themeFast the fast duration of the theme (0: a theme without motion)
     * @param reduced   reduced motion is on
     * @return the seconds of the fade of a screen change; 0 for an instant one
     */
    public static float seconds(float themeFast, boolean reduced) {
        return Motion.duration(themeFast, Motion.SCREEN_MAX, reduced);
    }

    /** a screen change: the veil starts opaque again over {@code seconds}, or goes at once for 0 */
    public void start(float seconds) {
        elapsed = 0f;
        duration = Math.max(0f, seconds);
        active = duration > 0f;
    }

    /** the veil goes at once */
    public void cancel() {
        active = false;
    }

    /** one frame of the fade */
    public void advance(float delta) {
        if (!active) {
            return;
        }
        elapsed += Math.max(0f, Math.min(delta, MAX_STEP));
        if (elapsed >= duration) {
            active = false;
        }
    }

    public boolean active() {
        return active;
    }

    public float duration() {
        return duration;
    }

    /** how opaque the veil is now, 1 to 0 (0 with no fade) */
    public float alpha() {
        return active ? 1f - Motion.eased(elapsed, duration) : 0f;
    }

    /**
     * The input processor to set now: the blocker during a fade (keeping the screen's own under it, the latest one it
     * set), the screen's own back once the fade is over; {@code current} itself when nothing changes.
     */
    public InputProcessor input(InputProcessor current) {
        if (active) {
            if (current != blocker) {
                blocker.under = current;
            }
            return blocker;
        }
        if (current == blocker) {
            InputProcessor under = blocker.under;
            blocker.under = null;
            return under;
        }
        return current;
    }

    /** whether {@code processor} is the blocker a fade put in place */
    public static boolean isBlocker(InputProcessor processor) {
        return processor instanceof Blocker;
    }

    /** the screen's own processor under the blocker, or {@code processor} itself */
    public static InputProcessor unwrap(InputProcessor processor) {
        return processor instanceof Blocker ? ((Blocker) processor).under : processor;
    }

    /** eats the presses (keys, clicks, drags, wheel, typed text); lets releases and mouse moves through */
    static final class Blocker extends InputAdapter {

        InputProcessor under;

        @Override
        public boolean keyDown(int keycode) {
            return true;
        }

        @Override
        public boolean keyTyped(char character) {
            return true;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            return true;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            return true;
        }

        @Override
        public boolean keyUp(int keycode) {
            return under == null || under.keyUp(keycode);
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            return under == null || under.touchUp(screenX, screenY, pointer, button);
        }

        @Override
        public boolean mouseMoved(int screenX, int screenY) {
            return under == null || under.mouseMoved(screenX, screenY);
        }
    }
}

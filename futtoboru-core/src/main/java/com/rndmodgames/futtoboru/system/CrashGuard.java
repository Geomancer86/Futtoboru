package com.rndmodgames.futtoboru.system;

import java.util.function.Consumer;

/**
 * L-01 (from DarkBlade): a frame that crashes the first time is handed over (to show the error screen) instead of
 * closing the game; a second crash, the error screen's own or what the broken screen left, closes it as before.
 * OutOfMemoryError and the other errors of the machine are never handed over: there is nothing left to show with.
 */
public final class CrashGuard {

    private boolean crashed;

    /** Runs the frame; its first crash goes to onCrash, any later one is thrown. */
    public void run(Runnable frame, Consumer<Throwable> onCrash) {
        try {
            frame.run();
        } catch (RuntimeException | StackOverflowError | NoClassDefFoundError crash) {
            if (crashed) {
                throw crash;
            }
            crashed = true;
            onCrash.accept(crash);
        }
    }

    public boolean crashed() {
        return crashed;
    }
}

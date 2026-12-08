package com.rndmodgames.futtoboru.screens;

import java.util.concurrent.atomic.AtomicBoolean;

/** FIX-START-REENTRY: lets one career start run at a time; a failed start releases it so the button works again */
final class StartGuard {

    private final AtomicBoolean running = new AtomicBoolean();

    /** @return true when the caller may start (and must {@link #finish()} on failure) */
    boolean tryBegin() {
        return running.compareAndSet(false, true);
    }

    void finish() {
        running.set(false);
    }

    boolean running() {
        return running.get();
    }
}

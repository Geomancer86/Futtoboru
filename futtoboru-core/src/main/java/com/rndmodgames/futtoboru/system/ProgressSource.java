package com.rndmodgames.futtoboru.system;

/**
 * FIX-SAVE-HANG-a: what a progress bar reads, each frame: how far the work is (0 to 1) and the language key of the
 * step now running (null when done). {@link LoadProgress} (steps on the render thread) and
 * {@link com.rndmodgames.futtoboru.system.save.SaveJob} (a save on its worker) both give it, so one
 * {@link com.rndmodgames.futtoboru.ui.LoadingPanel} draws either.
 */
public interface ProgressSource {

    /** 0 to 1 */
    float fraction();

    /** the language key of the step running now; null when finished */
    String currentKey();

    /** LOAD-H1: how far the step now running is ("People: 12,400 of 31,000"); null when it counts nothing */
    default LoadProgress.Count progressCount() {
        return null;
    }
}

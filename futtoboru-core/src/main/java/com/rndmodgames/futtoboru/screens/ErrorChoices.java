package com.rndmodgames.futtoboru.screens;

import java.io.File;
import java.time.LocalDateTime;

/**
 * POL-12a: what the error screen offers beside Quit. "Back to the menu" is always there; "Load the last autosave" is
 * enabled only when an autosave exists and the error did not happen while loading that same autosave (no loop).
 * Pure state: the screen builds the buttons and the line from it.
 */
public final class ErrorChoices {

    /** why the autosave button is off, or NONE when it is on */
    public enum Autosave { AVAILABLE, MISSING, FAILED_ITS_OWN_LOAD }

    private final Autosave autosave;
    private final LocalDateTime date;

    private ErrorChoices(Autosave autosave, LocalDateTime date) {
        this.autosave = autosave;
        this.date = date;
    }

    /**
     * @param autosaveExists the autosave file is there and can be read
     * @param date the game date of that autosave (null: unknown)
     * @param failedWhileLoading the crash came while that autosave was being loaded
     */
    public static ErrorChoices of(boolean autosaveExists, LocalDateTime date, boolean failedWhileLoading) {
        if (!autosaveExists) {
            return new ErrorChoices(Autosave.MISSING, null);
        }
        return new ErrorChoices(failedWhileLoading ? Autosave.FAILED_ITS_OWN_LOAD : Autosave.AVAILABLE, date);
    }

    public Autosave autosave() {
        return autosave;
    }

    public boolean autosaveEnabled() {
        return autosave == Autosave.AVAILABLE;
    }

    public LocalDateTime date() {
        return date;
    }

    /** the file last loaded by the player's Load path and not yet survived by a few frames (null: none) */
    private static volatile File loading;
    private static volatile int framesLeft;
    private static final int SURVIVE_FRAMES = 120;

    /** a load of {@code file} starts: a crash in the next frames is "during that load" */
    public static void loadStarted(File file) {
        loading = file;
        framesLeft = SURVIVE_FRAMES;
    }

    /** one frame was drawn without a crash */
    public static void frameSurvived() {
        if (loading != null && --framesLeft <= 0) {
            loading = null;
        }
    }

    /** @return true when {@code file} is the one whose load was under way at the crash */
    public static boolean crashedLoading(File file) {
        File l = loading;
        return l != null && file != null && l.getAbsoluteFile().equals(file.getAbsoluteFile());
    }

    /** forget the load (the error screen took over) */
    public static void reset() {
        loading = null;
    }
}

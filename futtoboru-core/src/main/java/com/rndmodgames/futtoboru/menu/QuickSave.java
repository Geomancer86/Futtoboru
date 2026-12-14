package com.rndmodgames.futtoboru.menu;

import java.time.LocalDateTime;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.dialogs.SaveGameDialog;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.ui.SaveProgressOverlay;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-13: the quick save key (F5). It writes the game to the slot it was last saved under (or the default name of the
 * Save dialog) through the same {@link SaveLoadSystem#startSave} as the menu's Save, and says so in one toast line.
 */
public final class QuickSave {

    /** the key of the quick save */
    public static final int KEY = com.badlogic.gdx.Input.Keys.F5;

    private QuickSave() {
    }

    /** @return the bundle key of why a save is refused now, or null when it may go ahead */
    public static String refusalKey(SaveGame game, boolean matchOn, boolean dialogOpen, boolean saving, boolean busy) {
        if (game == null) {
            return "quicksave_why_nogame";
        }
        if (matchOn) {
            return "quicksave_why_match";
        }
        if (saving) {
            return "quicksave_why_saving";
        }
        if (dialogOpen) {
            return "quicksave_why_dialog";
        }
        if (busy) {
            return "quicksave_why_busy";
        }
        return null;
    }

    /** "Cannot save now: a window is open, close it first." */
    public static String refusalLine(String whyKey) {
        return LanguageModLoader.format("quicksave_refused", LanguageModLoader.getValue(whyKey));
    }

    /** "Saved: Liverpool, Sat 21 Aug 1965, 14:02" */
    public static String doneLine(SaveGame game, LocalDateTime now) {
        String club = game.getCurrentClub() != null ? game.getCurrentClub().getName() : "";
        String date = game.getGameDate() != null ? GameFormat.weekdayDate(game.getGameDate().toLocalDate()) : "";
        return LanguageModLoader.format("quicksave_done", club, date, GameFormat.time(now));
    }

    /**
     * Starts the save behind the progress overlay (as the Save dialog does); {@code toast} gets the confirmation line
     * when it is written, or the failure line.
     */
    public static void run(GameSession session, Stage stage, Consumer<String> toast) {
        SaveGame game = session.getGame();
        String name = game.getSaveName() != null && !game.getSaveName().isBlank() ? game.getSaveName()
                : SaveGameDialog.defaultNameFor(game);
        SaveJob job;
        try {
            job = SaveLoadSystem.startSave(game, name);
        } catch (RuntimeException e) {
            toast.accept(LanguageModLoader.getValue("quicksave_failed"));
            return;
        }
        SaveProgressOverlay.show(stage, job, done -> {
            if (done.error() != null) {
                toast.accept(LanguageModLoader.getValue("quicksave_failed"));
                return;
            }
            session.progress().markSaved(game);
            toast.accept(doneLine(game, LocalDateTime.now()));
        });
    }

    /** true while a save is being written */
    public static boolean saving() {
        return SaveJob.worldFrozen();
    }
}

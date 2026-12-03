package com.rndmodgames.futtoboru.system.save;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * What loading a save file gave: the game (when it could be loaded), why not otherwise, and the references that
 * didn't resolve (data removed since the save was made). Loading never throws.
 */
public class LoadResult {

    public enum Status {
        /** Loaded (maybe with {@link #getProblems() problems}: references that didn't resolve were left out). */
        OK,
        /** Made with an older version of Futtoboru (a v0.4 save, or a version no migration step reaches). */
        OLDER_VERSION,
        /** Made with a newer version of Futtoboru. */
        NEWER_VERSION,
        /** Not a Futtoboru save, or damaged. */
        UNREADABLE,
        /** MOD-01b: made with a data pack that is not installed now ({@link #getMissingPacks()}). */
        MISSING_PACK
    }

    private final Status status;
    private final SaveGame game;
    private final String message;
    private final List<String> problems;
    /** MOD-01b: the data packs the save lists that are not installed (empty unless {@link Status#MISSING_PACK}) */
    private List<String> missingPacks = Collections.emptyList();

    LoadResult(Status status, SaveGame game, String message, List<String> problems) {
        this.status = status;
        this.game = game;
        this.message = message;
        this.problems = problems == null ? new ArrayList<>() : problems;
    }

    static LoadResult failed(Status status, String message) {
        return new LoadResult(status, null, message, null);
    }

    /** MOD-01b: the save needs data packs that are not installed */
    static LoadResult missingPacks(List<String> packs, String message) {
        LoadResult r = new LoadResult(Status.MISSING_PACK, null, message, null);
        r.missingPacks = Collections.unmodifiableList(new ArrayList<>(packs));
        return r;
    }

    /** MOD-01b: the data packs the save was made with that are not installed (empty unless MISSING_PACK) */
    public List<String> getMissingPacks() {
        return missingPacks;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isLoaded() {
        return status == Status.OK && game != null;
    }

    /** @return the loaded game, or null when it couldn't be loaded */
    public SaveGame getGame() {
        return game;
    }

    /** @return a sentence for the player when the save couldn't be loaded (null when it was) */
    public String getMessage() {
        return message;
    }

    /** @return the references that didn't resolve on load (empty when everything resolved) */
    public List<String> getProblems() {
        return Collections.unmodifiableList(problems);
    }

    @Override
    public String toString() {
        return status + (message != null ? ": " + message : "") + (problems.isEmpty() ? "" : " " + problems);
    }
}

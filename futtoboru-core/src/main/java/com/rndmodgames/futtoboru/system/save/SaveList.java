package com.rndmodgames.futtoboru.system.save;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * U-20c: the logic of the load window's save list, apart from the widgets: the order (newest first), the badges of
 * a row, the selection moved by the keys and kept after a delete, the season of a save.
 */
public final class SaveList {

    /** a mark on a row of the list */
    public enum Badge {
        /** the rotating autosave slot */
        AUTO,
        /** not a Futtoboru save, or a damaged one */
        DAMAGED,
        /** made with an older version (no save format): cannot be loaded */
        OLDER,
        /** made with a newer version: cannot be loaded */
        NEWER,
        /** POLISH-01: the world seed was typed at New Career */
        CHOSEN_SEED;

        /** @return true for a badge that says why the save cannot be loaded (drawn as a warning) */
        public boolean problem() {
            return this == DAMAGED || this == OLDER || this == NEWER;
        }
    }

    private SaveList() {
    }

    /** @return the saves newest first (saved-on time, unknown last), the file name breaking ties */
    public static List<SaveSummary> newestFirst(Collection<SaveSummary> saves) {
        List<SaveSummary> out = new ArrayList<>(saves);
        out.sort(Comparator.comparing(SaveSummary::getSavedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(s -> s.getFile().getName()));
        return out;
    }

    /** @return the badges of a row: AUTO for the autosave, then why it cannot be loaded, if it cannot */
    public static List<Badge> badges(SaveSummary save) {
        List<Badge> badges = new ArrayList<>();
        if (save.isAutosave()) {
            badges.add(Badge.AUTO);
        }
        if (save.getStatus() != null) {
            switch (save.getStatus()) {
            case OK:
                break;
            case OLDER_VERSION:
                badges.add(Badge.OLDER);
                break;
            case NEWER_VERSION:
                badges.add(Badge.NEWER);
                break;
            default:
                badges.add(Badge.DAMAGED);
                break;
            }
        }
        if (save.isLoadable() && save.isSeedTyped()) {
            badges.add(Badge.CHOSEN_SEED); // POLISH-01
        }
        return badges;
    }

    /** @return the row the selection goes to from {@code index} by {@code step}, kept inside the list; -1 if empty */
    public static int move(int index, int step, int size) {
        if (size <= 0) {
            return -1;
        }
        return Math.max(0, Math.min(size - 1, index + step));
    }

    /** @return the row of {@code file} in {@code saves}, else the first row (-1 for an empty list) */
    public static int indexOf(List<SaveSummary> saves, File file) {
        if (saves.isEmpty()) {
            return -1;
        }
        for (int i = 0; file != null && i < saves.size(); i++) {
            if (file.equals(saves.get(i).getFile())) {
                return i;
            }
        }
        return 0;
    }

    /** @return the row selected after the row {@code deleted} went away from a list now {@code size} long */
    public static int afterDelete(int deleted, int size) {
        if (size <= 0) {
            return -1;
        }
        return Math.max(0, Math.min(deleted, size - 1));
    }

    /** @return "1888-89" for a game date in that season (May to April, {@link ContractCalendar}); null without a date */
    public static String season(LocalDateTime gameDate) {
        return gameDate == null ? null : ContractCalendar.seasonName(ContractCalendar.seasonOf(gameDate.toLocalDate()));
    }
}

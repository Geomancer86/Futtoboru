package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARGD-07 (D87, RES-ARG-PASE): a closed signing window. A market row's {@code closedDuring} names competitions (data
 * ids) during whose editions its clubs may make no signing: no offer sent or answered, no approach or bid, no loan.
 * The span is the edition's own, first day to last ({@link CompetitionEdition#getStartDate()} /
 * {@link CompetitionEdition#getEndDate()}, set from the competition's calendar when its fixtures are made), so no date
 * is written here or in the data; before an edition exists nothing is closed. Sourced: the AFA chronicle of 1968
 * (p. 3) says no signing could be made during the Nacional; the same block on every Nacional of the row and on every
 * club of the body is a placeholder (D30). Every club alike (D31): the buyer's market and the seller's are both read.
 */
public final class TransferWindow {

    private TransferWindow() {
    }

    /** @return the edition closing {@code club}'s window on {@code day}, or null when it is open */
    public static CompetitionEdition closedBy(SaveGame game, Club club, LocalDate day) {
        if (game == null || club == null || day == null) {
            return null;
        }
        List<String> ids = TransferMarkets.forClub(club, day).closedDuring();
        if (ids == null || ids.isEmpty() || game.getAllLeagues() == null) {
            return null;
        }
        for (Competition c : game.getAllLeagues()) {
            if (c == null || c.getDataId() == null || !ids.contains(c.getDataId()) || c.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : c.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getEndDate() != null
                        && !day.isBefore(e.getStartDate().toLocalDate()) && !day.isAfter(e.getEndDate().toLocalDate())) {
                    return e;
                }
            }
        }
        return null;
    }

    /** @return true when {@code club} may sign no one on {@code day} */
    public static boolean closed(SaveGame game, Club club, LocalDate day) {
        return closedBy(game, club, day) != null;
    }

    /** @return true when a move between the two clubs is barred on {@code day} (either side's window closed) */
    public static boolean closed(SaveGame game, Club buyer, Club seller, LocalDate day) {
        return closed(game, buyer, day) || (seller != null && seller != buyer && closed(game, seller, day));
    }

    /** @return the first day after the edition closing {@code club}'s window, or null when it is open */
    public static LocalDate reopens(SaveGame game, Club club, LocalDate day) {
        CompetitionEdition e = closedBy(game, club, day);
        return e == null ? null : e.getEndDate().toLocalDate().plusDays(1);
    }
}

package com.rndmodgames.futtoboru.engine.tactics;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * TAC-01: a club's tactic library ({@link Club#getTactics()}) and the one in force ({@link Club#getActiveTacticId()}).
 * The player's club and the AI clubs keep the same library (D31). Putting a tactic in force puts a copy on the club's
 * standing team sheet ({@link TeamSheet#applyTactic}), which every match freezes at kick-off.
 */
public final class TacticLibrary {

    private TacticLibrary() {
    }

    /**
     * Gives a club with an empty library its first tactic: the plain tactic of its standing sheet (shape and style),
     * or of the sheet's own tactic when it has one, id {@link Tactic#DEFAULT_ID}, in force. A club with a library is
     * left alone.
     *
     * @return the tactic in force
     */
    public static Tactic ensure(Club club, LocalDateTime today) {
        List<Tactic> library = club.getTactics();
        if (library.isEmpty()) {
            TeamSheet sheet = club.getTeamSheet();
            Tactic first;
            if (sheet != null && sheet.hasTactic()) {
                first = sheet.getTactic().copy();
                first.setId(Tactic.DEFAULT_ID);
            } else {
                TeamShape shape = sheet != null ? sheet.getShape() : TeamShape.TWO_THREE_FIVE;
                ClubStyle style = sheet != null ? sheet.getStyle() : ClubStyle.COMBINATION;
                first = Tactic.fromLegacy(Tactic.DEFAULT_ID, shape, style, today);
            }
            library.add(first);
            club.setActiveTacticId(first.getId());
        }
        Tactic active = active(club);
        if (active == null) {
            active = library.get(0);
            club.setActiveTacticId(active.getId());
        }
        return active;
    }

    /** @return the library tactic in force, or null when none is chosen (or the id is not in the library) */
    public static Tactic active(Club club) {
        return find(club, club.getActiveTacticId());
    }

    /** @return the library tactic with this id, or null */
    public static Tactic find(Club club, String id) {
        if (id == null) {
            return null;
        }
        for (Tactic t : club.getTactics()) {
            if (id.equals(t.getId())) {
                return t;
            }
        }
        return null;
    }

    /** Adds a copy of {@code tactic} to the library under a new id ({@link #nextId}); @return the copy kept */
    public static Tactic add(Club club, Tactic tactic) {
        Tactic kept = tactic.copy();
        kept.setId(nextId(club));
        club.getTactics().add(kept);
        return kept;
    }

    /**
     * Puts the library tactic {@code id} in force: the active id, and a copy on the standing sheet (when the club has
     * one). @return false when the library has no such tactic
     */
    public static boolean setActive(Club club, String id) {
        Tactic t = find(club, id);
        if (t == null) {
            return false;
        }
        club.setActiveTacticId(id);
        if (club.getTeamSheet() != null) {
            club.getTeamSheet().applyTactic(t);
        }
        return true;
    }

    /** Removes a tactic (not the last one); the one in force passes to the first left. @return false if refused */
    public static boolean remove(Club club, String id) {
        Tactic t = find(club, id);
        if (t == null || club.getTactics().size() <= 1) {
            return false;
        }
        club.getTactics().remove(t);
        if (id.equals(club.getActiveTacticId())) {
            setActive(club, club.getTactics().get(0).getId());
        }
        return true;
    }

    /** The next free id "t1", "t2"... of the club's library. */
    public static String nextId(Club club) {
        int n = 1;
        while (find(club, "t" + n) != null) {
            n++;
        }
        return "t" + n;
    }
}

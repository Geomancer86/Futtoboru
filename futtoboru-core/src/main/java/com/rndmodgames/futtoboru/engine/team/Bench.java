package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-01 (D73, docs/design/ERA_RULES_1946_1966.md 6.1): the bench of a match sheet. Its size is the era parameter
 * {@code rules.substitutesNamed} read for the match's date, country and competition ({@link EraRules#at(LocalDate,
 * String, String)}, so an Italian rule never reaches an English match); {@link TeamSheets#kickOff} names it and it is
 * frozen with the eleven. Every era with 0 named substitutes (all play before 1965) gets an empty bench and draws no
 * random number, so no result moves. The pick is a plain placeholder until SUB-02 (the player's slot, the AI's §6.4
 * pick): men already named on the sheet first, then fit reserves in squad order, a keeper first when only the keeper
 * may be replaced.
 */
public final class Bench {

    private Bench() {
    }

    /** The era read of {@code match}: its date (else the game's) and competition. */
    static EraProfile.Resolved rules(Match match, SaveGame game) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        return EraRules.at(when != null ? when.toLocalDate() : null, null, EraRules.competitionOf(game, match));
    }

    /** Men named on the bench for {@code match}: {@code rules.substitutesNamed} of its era read (0 before 1965). */
    public static int size(Match match, SaveGame game) {
        return PostwarRules.substitutesNamed(rules(match, game));
    }

    /**
     * Names {@code frozen}'s bench for {@code match} at kick-off: {@link #size} men, none of the eleven, all fit; an
     * empty bench when the era names none.
     */
    static void freeze(TeamSheet frozen, Match match, Club club, SaveGame game) {
        EraProfile.Resolved r = rules(match, game);
        name(frozen, club, PostwarRules.substitutesNamed(r), PostwarRules.substituteReason(r));
    }

    /**
     * Names {@code size} men on {@code sheet}'s bench: those the sheet already names who are fit and not in the
     * eleven, then fit reserves of {@code club} in squad order (a keeper first under {@code GOALKEEPER_INJURY}).
     * {@code size} 0 clears the bench.
     */
    public static void name(TeamSheet sheet, Club club, int size, SubstituteReason reason) {
        if (sheet == null) {
            return;
        }
        if (size <= 0 || club == null) {
            sheet.setBench(null);
            return;
        }
        List<Player> fit = TeamSheets.available(club);
        List<Long> fitIds = new ArrayList<>();
        for (Player p : fit) {
            fitIds.add(p.getId());
        }
        List<Long> named = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            if (named.size() < size && fitIds.contains(id) && !sheet.isSelected(id)) {
                named.add(id);
            }
        }
        List<Player> reserves = new ArrayList<>();
        for (Player p : fit) {
            if (p.getId() != null && !sheet.isSelected(p.getId()) && !named.contains(p.getId())) {
                reserves.add(p);
            }
        }
        if (reason == SubstituteReason.GOALKEEPER_INJURY) {
            boolean hasKeeper = false;
            for (Long id : named) {
                hasKeeper |= isKeeper(fit, id);
            }
            for (int i = 0; i < reserves.size() && !hasKeeper; i++) {
                if (reserves.get(i).getPosition() == Position.GOALKEEPER) {
                    reserves.add(0, reserves.remove(i));
                    hasKeeper = true;
                }
            }
        }
        for (Player p : reserves) {
            if (named.size() >= size) {
                break;
            }
            named.add(p.getId());
        }
        sheet.setBench(named);
    }

    private static boolean isKeeper(List<Player> squad, Long id) {
        for (Player p : squad) {
            if (id.equals(p.getId())) {
                return p.getPosition() == Position.GOALKEEPER;
            }
        }
        return false;
    }
}

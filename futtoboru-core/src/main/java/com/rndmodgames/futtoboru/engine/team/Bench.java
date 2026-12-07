package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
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
 * random number, so no result moves.
 *
 * <p>SUB-02 (6.4): who may be named ({@link #eligible}: fit, not in the eleven, a keeper only when only the keeper may
 * be replaced) and the AI's pick ({@link #pick}): under {@code GOALKEEPER_INJURY} the reserve keeper; under
 * {@code INJURY}/{@code ANY} the fit outfield reserve with the widest positions (a utility man), else the best
 * outfield reserve. An AI club names its bench by that rule at kick-off; the player's club keeps the men the secretary
 * named on the Squad or Match Preview screen and the same rule fills any empty slot (the default). No random draw.
 */
public final class Bench {

    /**
     * SUB-02: a man counts as able in an outfield line when his skill there is within this many attribute points of
     * his best outfield line. {@code placeholder} (D30): no source rates 1965 utility men.
     */
    static final double VERSATILE_GAP = 1.0;

    private Bench() {
    }

    /** The era read of {@code match}: its date (else the game's) and competition. */
    public static EraProfile.Resolved rules(Match match, SaveGame game) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        return EraRules.matchAt(when != null ? when.toLocalDate() : null, EraRules.competitionOf(game, match),
                EraRules.homeCountryOf(game, match)); // POL-01: a friendly reads the home club's era default
    }

    /** Men named on the bench for {@code match}: {@code rules.substitutesNamed} of its era read (0 before 1965). */
    public static int size(Match match, SaveGame game) {
        return PostwarRules.substitutesNamed(rules(match, game));
    }

    /**
     * CONT-12: the why line when {@code match}'s competition's own rules allow no substitute ("No substitutes in the
     * European Champion Clubs' Cup: its rules allow none."), for the team sheet, the preview and the watch screen; null
     * for a domestic match or a friendly (their rules come from the country and season alone).
     */
    public static String competitionWhy(Match match, SaveGame game) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        return when == null ? null
                : com.rndmodgames.futtoboru.engine.era.CompetitionRules.substituteWhy(
                        EraRules.competitionOf(game, match), when.toLocalDate());
    }

    /** SUB-02: who may be replaced in {@code match} ({@code rules.substituteReason}; NONE before 1965). */
    public static SubstituteReason reason(Match match, SaveGame game) {
        return PostwarRules.substituteReason(rules(match, game));
    }

    /**
     * Names {@code frozen}'s bench for {@code match} at kick-off: {@link #size} men, none of the eleven, all fit; an
     * empty bench when the era names none. SUB-02: the player's club keeps the men he named ({@link #name}); an AI
     * club names its bench afresh by the 6.4 rule ({@link #pick}, D31).
     */
    static void freeze(TeamSheet frozen, Match match, Club club, SaveGame game) {
        EraProfile.Resolved r = rules(match, game);
        int size = PostwarRules.substitutesNamed(r);
        SubstituteReason reason = PostwarRules.substituteReason(r);
        if (frozen != null && !TeamSheets.isManaged(club, game)) {
            frozen.setBench(size > 0 ? pick(frozen, club, size, reason) : null);
            return;
        }
        name(frozen, club, size, reason);
    }

    /**
     * SUB-02: the men {@code club} may name on {@code sheet}'s bench, in squad order: fit, not in the eleven; under
     * {@code GOALKEEPER_INJURY} keepers only (the substitute must take the keeper's place).
     */
    public static List<Player> eligible(TeamSheet sheet, Club club, SubstituteReason reason) {
        List<Player> out = new ArrayList<>();
        if (sheet == null || club == null) {
            return out;
        }
        for (Player p : TeamSheets.available(club)) {
            if (p.getId() == null || sheet.isSelected(p.getId())) {
                continue;
            }
            if (reason == SubstituteReason.GOALKEEPER_INJURY && p.getPosition() != Position.GOALKEEPER) {
                continue;
            }
            out.add(p);
        }
        return out;
    }

    /**
     * SUB-02 (6.4): the AI's bench of {@code size} men for {@code sheet}, ignoring who is named now. Under
     * {@code GOALKEEPER_INJURY} the reserve keepers; else the outfield reserves, widest positions first
     * ({@link #versatility}), then the best in his best outfield line, then squad order; reserve keepers last.
     */
    public static List<Long> pick(TeamSheet sheet, Club club, int size, SubstituteReason reason) {
        List<Long> out = new ArrayList<>();
        if (size <= 0) {
            return out;
        }
        List<Player> order = new ArrayList<>(eligible(sheet, club, reason));
        if (reason != SubstituteReason.GOALKEEPER_INJURY) {
            order.sort(Comparator.comparing((Player p) -> p.getPosition() == Position.GOALKEEPER)
                    .thenComparing(Comparator.comparingInt(Bench::versatility).reversed())
                    .thenComparing(Comparator.comparingDouble(Bench::bestOutfield).reversed()));
        }
        for (Player p : order) {
            if (out.size() >= size) {
                break;
            }
            out.add(p.getId());
        }
        return out;
    }

    /**
     * Names {@code size} men on {@code sheet}'s bench: those the sheet already names who may still be named
     * ({@link #eligible}), then the AI's choice ({@link #pick}) for the empty slots. {@code size} 0 clears the bench.
     */
    public static void name(TeamSheet sheet, Club club, int size, SubstituteReason reason) {
        if (sheet == null) {
            return;
        }
        if (size <= 0 || club == null) {
            sheet.setBench(null);
            return;
        }
        List<Long> allowed = ids(eligible(sheet, club, reason));
        List<Long> named = new ArrayList<>();
        for (Long id : sheet.getBench()) {
            if (named.size() < size && allowed.contains(id)) {
                named.add(id);
            }
        }
        for (Long id : pick(sheet, club, allowed.size(), reason)) {
            if (named.size() >= size) {
                break;
            }
            if (!named.contains(id)) {
                named.add(id);
            }
        }
        sheet.setBench(named);
    }

    /**
     * SUB-02: the secretary's choice for bench slot {@code index}: {@code playerId} takes it (a man named in another
     * slot swaps with the one here); a man who may not be named is refused. The bench is then completed to
     * {@code size} by {@link #name}.
     */
    public static void choose(TeamSheet sheet, Club club, int index, Long playerId, int size,
            SubstituteReason reason) {
        if (sheet == null || index < 0 || index >= size) {
            return;
        }
        name(sheet, club, size, reason);
        if (playerId == null || !ids(eligible(sheet, club, reason)).contains(playerId)) {
            return;
        }
        List<Long> bench = sheet.getBench();
        int other = bench.indexOf(playerId);
        if (index >= bench.size()) {
            if (other >= 0) {
                return;
            }
            bench.add(playerId);
        } else if (other >= 0) {
            bench.set(other, bench.get(index));
            bench.set(index, playerId);
        } else {
            bench.set(index, playerId);
        }
        sheet.setBench(bench);
    }

    /**
     * SUB-02: in how many outfield lines (back, half, forward) a man plays within {@link #VERSATILE_GAP} of his best
     * one (1..3); 0 for nobody.
     */
    public static int versatility(Player p) {
        if (p == null) {
            return 0;
        }
        double best = bestOutfield(p);
        int n = 0;
        for (Position.Line line : OUTFIELD) {
            if (TeamRatings.line(p, line) >= best - VERSATILE_GAP) {
                n++;
            }
        }
        return n;
    }

    private static final Position.Line[] OUTFIELD = { Position.Line.BACK, Position.Line.HALF, Position.Line.FORWARD };

    private static double bestOutfield(Player p) {
        double best = 0;
        for (Position.Line line : OUTFIELD) {
            best = Math.max(best, TeamRatings.line(p, line));
        }
        return best;
    }

    private static List<Long> ids(List<Player> men) {
        List<Long> out = new ArrayList<>();
        for (Player p : men) {
            out.add(p.getId());
        }
        return out;
    }
}

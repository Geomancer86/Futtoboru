package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;

/**
 * GP-04 (FUT-07 card 20): the trainer's bench advice. One logic for the secretary's preview line and for every AI
 * club's pick ({@link Bench#pick}, D31): under {@code GOALKEEPER_INJURY} the reserve keepers; else the outfield
 * reserves ranked by (1) how many outfield lines he plays in ({@link Bench#versatility}), (2) his skill in the line
 * likeliest to need cover ({@link #needLine}: the line of the eleven with the lowest mean condition), (3) his best
 * outfield line, (4) his own condition (fitness), (5) his spirits (form); reserve keepers last. No random draw.
 * All numbers are placeholders (D30).
 */
public final class BenchAdvice {

    /** the condition read for a man whose condition training has not yet counted (placeholder, D30) */
    static final double NEUTRAL_CONDITION = 75;
    /** fit enough to be named for his fitness alone */
    static final double FIT_FROM = 85;
    /** in form enough to be named for his spirits alone */
    static final double FORM_FROM = 65;

    /** why the trainer names the man (the bundle key is {@code bench_advice_<name>}) */
    public enum Why {
        KEEPER, COVER, UTILITY, FITNESS, FORM, BEST;

        public String key() {
            return "bench_advice_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** the man he would name, why, and the line he is named to cover (null unless COVER) */
    public record Advice(Long playerId, Why why, Position.Line line) {
    }

    private static final Position.Line[] OUTFIELD = { Position.Line.BACK, Position.Line.HALF, Position.Line.FORWARD };

    private BenchAdvice() {
    }

    /** the men who may be named, best first (the order {@link Bench#pick} takes from) */
    public static List<Player> rank(TeamSheet sheet, Club club, SubstituteReason reason) {
        List<Player> order = new ArrayList<>(Bench.eligible(sheet, club, reason));
        if (reason == SubstituteReason.GOALKEEPER_INJURY) {
            return order;
        }
        Position.Line need = needLine(sheet, club);
        order.sort(Comparator.comparing((Player p) -> p.getPosition() == Position.GOALKEEPER)
                .thenComparing(Comparator.comparingInt(Bench::versatility).reversed())
                .thenComparing(Comparator.comparingDouble((Player p) -> need == null ? 0 : TeamRatings.line(p, need))
                        .reversed())
                .thenComparing(Comparator.comparingDouble(BenchAdvice::bestOutfield).reversed())
                .thenComparing(Comparator.comparingDouble(BenchAdvice::condition).reversed())
                .thenComparing(Comparator.comparingDouble(BenchAdvice::spirits).reversed()));
        return order;
    }

    /** the trainer's choice and his reason, null when nobody may be named */
    public static Advice advise(TeamSheet sheet, Club club, SubstituteReason reason) {
        List<Player> order = rank(sheet, club, reason);
        if (order.isEmpty()) {
            return null;
        }
        Player p = order.get(0);
        if (reason == SubstituteReason.GOALKEEPER_INJURY || p.getPosition() == Position.GOALKEEPER) {
            return new Advice(p.getId(), Why.KEEPER, Position.Line.GOAL);
        }
        Position.Line need = needLine(sheet, club);
        if (need != null && TeamRatings.line(p, need) >= bestOutfield(p) - Bench.VERSATILE_GAP) {
            return new Advice(p.getId(), Why.COVER, need);
        }
        if (Bench.versatility(p) >= 2) {
            return new Advice(p.getId(), Why.UTILITY, null);
        }
        if (condition(p) >= FIT_FROM) {
            return new Advice(p.getId(), Why.FITNESS, null);
        }
        if (spirits(p) >= FORM_FROM) {
            return new Advice(p.getId(), Why.FORM, null);
        }
        return new Advice(p.getId(), Why.BEST, null);
    }

    /**
     * The outfield line of the eleven likeliest to need a replacement: the one whose men are the most tired (lowest
     * mean condition); null when no line is clearly the most tired.
     */
    public static Position.Line needLine(TeamSheet sheet, Club club) {
        if (sheet == null || club == null) {
            return null;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        double[] sum = new double[OUTFIELD.length];
        int[] n = new int[OUTFIELD.length];
        for (int slot = 0; slot < com.rndmodgames.futtoboru.data.TeamShape.SLOTS; slot++) {
            Player p = squad.get(sheet.getPlayerId(slot));
            if (p == null || p.getPosition() == null) {
                continue;
            }
            for (int i = 0; i < OUTFIELD.length; i++) {
                if (p.getPosition().getLine() == OUTFIELD[i]) {
                    sum[i] += condition(p);
                    n[i]++;
                }
            }
        }
        int low = -1;
        boolean tie = false;
        for (int i = 0; i < OUTFIELD.length; i++) {
            if (n[i] == 0) {
                continue;
            }
            double mean = sum[i] / n[i];
            if (low < 0 || mean < sum[low] / n[low] - 1e-9) {
                low = i;
                tie = false;
            } else if (Math.abs(mean - sum[low] / n[low]) <= 1e-9) {
                tie = true;
            }
        }
        return low < 0 || tie ? null : OUTFIELD[low];
    }

    static double condition(Player p) {
        return p.getCondition() != null ? p.getCondition() : NEUTRAL_CONDITION;
    }

    static double spirits(Player p) {
        return p.getSpirits() != null ? p.getSpirits() : 50;
    }

    private static double bestOutfield(Player p) {
        double best = 0;
        for (Position.Line line : OUTFIELD) {
            best = Math.max(best, TeamRatings.line(p, line));
        }
        return best;
    }
}

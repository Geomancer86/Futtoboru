package com.rndmodgames.futtoboru.engine.simulation;

import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * TAC66-12 (INST-PAR): the instant result reads the sheet's named dead-ball men as the ECS engine does. Each named
 * corner, free-kick and long-throw man moves the side's attack by how his rating for that kick stands against the
 * eleven's outfield mean; a man named who is not in the eleven leaves it to the best of them by that rating (the ECS
 * fallback). A sheet naming nobody gives exactly 1 (bit for bit as before). No draw.
 */
final class SetPieceSkill {

    /** placeholder (D30): attack share per rating point (1..20 scale) a named taker stands above the mean. */
    static final double WEIGHT = 0.0025;
    /** placeholder (D30): the most the takers move the attack either way. */
    static final double CAP = 0.02;
    private static final double UNRATED = 10.5;

    private SetPieceSkill() {
    }

    /** The side's attack factor from its named takers; exactly 1 when none is named. */
    static double factor(TeamSheet sheet, Map<Long, Player> squad) {
        SetPieceTakers named = sheet != null ? sheet.getSetPieceTakers() : null;
        if (named == null || squad == null) {
            return 1.0;
        }
        double sum = 0;
        boolean any = false;
        Long[] ids = {named.getCornerTakerId(), named.getFreeKickTakerId(), named.getLongThrowTakerId()};
        java.util.List<Function<Player, Float>> ratings = java.util.List.of(Player::getCornerKicks,
                Player::getFreeKicks, Player::getThrowIns);
        for (int k = 0; k < ids.length; k++) {
            if (ids[k] == null) {
                continue;
            }
            Function<Player, Float> r = ratings.get(k);
            double mean = 0;
            int men = 0;
            double best = -1;
            Player taker = null;
            for (int s = 1; s < TeamShape.SLOTS; s++) { // slot 0 keeps goal
                Long id = sheet.getPlayerId(s);
                Player p = id != null ? squad.get(id) : null;
                if (p == null) {
                    continue;
                }
                double v = rating(p, r);
                mean += v;
                men++;
                if (id.equals(ids[k])) {
                    taker = p;
                }
                if (v > best) {
                    best = v;
                }
            }
            if (men == 0) {
                continue;
            }
            double v = taker != null ? rating(taker, r) : best;
            sum += v - mean / men;
            any = true;
        }
        if (!any) {
            return 1.0;
        }
        return 1.0 + Math.max(-CAP, Math.min(CAP, WEIGHT * sum));
    }

    private static double rating(Player p, Function<Player, Float> r) {
        Float v = r.apply(p);
        return v == null || v.isNaN() ? UNRATED : v;
    }
}

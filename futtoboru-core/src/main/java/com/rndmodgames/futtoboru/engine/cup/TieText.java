package com.rndmodgames.futtoboru.engine.cup;

import java.util.function.Function;

import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-11: the words of a {@link TieState}, the one line the match preview, the result and the cup page show. A plain
 * single-leg tie settled on the score has no line (unchanged).
 */
public final class TieText {

    private TieText() {
    }

    /**
     * The line of the tie's state, or null when there is nothing to add.
     *
     * @param name a club's name from its id
     */
    public static String line(TieState s, Function<Long, String> name) {
        if (s == null) {
            return null;
        }
        String a = name.apply(s.sideA());
        String b = name.apply(s.sideB());
        switch (s.phase()) {
        case NOT_STARTED:
            return s.twoLegged() ? withAway(s, LanguageModLoader.getValue("pol11_first_to_play")) : null;
        case FIRST_LEG_PLAYED: {
            TieState.Leg leg = s.legsPlayed().get(0);
            return withAway(s, LanguageModLoader.format("pol11_first_leg", name.apply(leg.homeId()), leg.homeGoals(),
                    leg.awayGoals(), name.apply(leg.awayId()), s.aggregateA(), s.aggregateB()));
        }
        case OPEN:
            return s.twoLegged() ? LanguageModLoader.format("pol11_open", s.aggregateA(), s.aggregateB()) : null;
        default:
            break;
        }
        String winner = s.winnerId() != null ? name.apply(s.winnerId()) : null;
        String how = s.how();
        if (how == null) {
            return null;
        }
        if (!s.twoLegged()) {
            switch (how) {
            case "EXTRA_TIME":
                return LanguageModLoader.format("pol11_single_extra", winner);
            case "COIN_TOSS":
                return LanguageModLoader.format("pol11_single_coin", winner);
            case "LOTS":
                return LanguageModLoader.format("pol11_single_lots", winner);
            case "PENALTIES":
                if (s.shootoutWinner() != null) { // ER66-09: "won 4-3 on penalties"
                    return LanguageModLoader.format("er66_09_single_penalties", winner, s.shootoutWinner(),
                            s.shootoutLoser());
                }
                return LanguageModLoader.format("pol11_single_penalties", winner);
            case "UPPER_STAYS":
                return LanguageModLoader.format("pol11_single_upper", winner);
            case "SHARED":
                return LanguageModLoader.format("pol11_single_shared", a, b);
            default:
                return null; // the score, or a replay won on the score: unchanged
            }
        }
        int x = s.aggregateA();
        int y = s.aggregateB();
        switch (how) {
        case "AGGREGATE":
            return LanguageModLoader.format("pol11_agg_won", a, x, y, b, winner);
        case "AWAY_GOALS":
            return LanguageModLoader.format("pol11_agg_away", x, y, winner, s.awayGoalsA(), s.awayGoalsB());
        case "EXTRA_TIME":
            return LanguageModLoader.format("pol11_agg_extra", x, y, winner);
        case "REPLAY":
            return LanguageModLoader.format("pol11_agg_playoff", x, y, winner);
        case "COIN_TOSS":
            return LanguageModLoader.format("pol11_agg_coin", x, y, winner);
        case "LOTS":
            return LanguageModLoader.format("pol11_agg_lots", x, y, winner);
        case "PENALTIES":
            if (s.shootoutWinner() != null) { // ER66-09
                return LanguageModLoader.format("er66_09_agg_penalties", x, y, winner, s.shootoutWinner(),
                        s.shootoutLoser());
            }
            return LanguageModLoader.format("pol11_agg_penalties", x, y, winner);
        case "UPPER_STAYS":
            return LanguageModLoader.format("pol11_agg_upper", x, y, winner);
        default:
            return LanguageModLoader.format("pol11_agg_shared", x, y);
        }
    }

    /** The line of the tie {@code match} belongs to on the save (null: not a cup tie, or nothing to add). */
    public static String lineOf(com.rndmodgames.futtoboru.system.SaveGame save, com.rndmodgames.futtoboru.data.Match match,
            java.util.List<com.rndmodgames.futtoboru.data.Match> editionMatches,
            com.rndmodgames.futtoboru.engine.random.RandomSource random) {
        if (match != null && match.getWalkoverClubId() != null) { // FIX-LINDEBT3: a tie scratched, not played
            Long other = match.getWalkoverClubId().equals(match.getHomeClubId()) ? match.getAwayClubId()
                    : match.getHomeClubId();
            return LanguageModLoader.format("lindebt3_walkover_line", names(save).apply(match.getWalkoverClubId()),
                    names(save).apply(other));
        }
        return line(TieState.of(save, match, editionMatches, random), names(save));
    }

    /** A club's name from its id on the save. */
    public static Function<Long, String> names(com.rndmodgames.futtoboru.system.SaveGame save) {
        return id -> {
            com.rndmodgames.futtoboru.data.Club c = id != null && save != null ? save.getClubById(id) : null;
            return c != null ? c.getName() : LanguageModLoader.getValue("unknown");
        };
    }

    private static String withAway(TieState s, String line) {
        return s.awayGoalsApply() ? line + " " + LanguageModLoader.getValue("pol11_away_note") : line;
    }
}

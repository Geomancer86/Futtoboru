package com.rndmodgames.futtoboru.engine.cup;

import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-27: the words of the full-time panel. The result line says "after extra time" where the score came after extra
 * time; a settled two-legged tie reads "X won 4-3 on aggregate", or "Level on aggregate (2-2); X won on away goals"
 * with the rule that settled it. The rule is the one {@link TieState} resolved from the competition's dated tie rules:
 * nothing here knows a year. Anything else (a single leg, a tie still open) keeps the POL-11 line.
 */
public final class FullTimeWords {

    private FullTimeWords() {
    }

    /** "X won", "X won after extra time" or "Draw" for a match's score. */
    public static String resultLine(String home, String away, Integer homeGoals, Integer awayGoals, boolean extraTime) {
        if (homeGoals == null || awayGoals == null) {
            return LanguageModLoader.getValue("match_no_result");
        }
        if (homeGoals.equals(awayGoals)) {
            return LanguageModLoader.getValue("match_draw");
        }
        String winner = homeGoals > awayGoals ? home : away;
        return extraTime ? LanguageModLoader.format("pol27_won_aet", winner)
                : LanguageModLoader.format("match_won", winner);
    }

    /** The small "a.e.t." tag beside a score, or null when the match did not go to extra time. */
    public static String scoreTag(boolean extraTime) {
        return extraTime ? LanguageModLoader.getValue("pol27_aet") : null;
    }

    /**
     * The tie line of a settled two-legged tie in the aggregate words; the POL-11 line otherwise (null: nothing to add).
     */
    public static String tieLine(TieState s, Function<Long, String> name) {
        if (s == null || !s.twoLegged() || s.phase() != TieState.Phase.DECIDED || s.winnerId() == null
                || s.how() == null) {
            return TieText.line(s, name);
        }
        boolean aWon = s.winnerId().equals(s.sideA());
        int own = aWon ? s.aggregateA() : s.aggregateB();
        int other = aWon ? s.aggregateB() : s.aggregateA();
        String winner = name.apply(s.winnerId());
        String how = s.how();
        if ("AGGREGATE".equals(how)) {
            return LanguageModLoader.format("pol27_agg_won", winner, own, other);
        }
        String rule;
        switch (how) {
        case "AWAY_GOALS":
            rule = LanguageModLoader.format("pol27_rule_away_goals", aWon ? s.awayGoalsA() : s.awayGoalsB(),
                    aWon ? s.awayGoalsB() : s.awayGoalsA());
            break;
        case "PENALTIES":
            rule = s.shootoutWinner() != null
                    ? LanguageModLoader.format("pol27_rule_penalties_score", s.shootoutWinner(), s.shootoutLoser())
                    : LanguageModLoader.getValue("pol27_rule_penalties");
            break;
        case "EXTRA_TIME":
            rule = LanguageModLoader.getValue("pol27_rule_extra_time");
            break;
        case "REPLAY":
            rule = LanguageModLoader.getValue("pol27_rule_replay");
            break;
        case "COIN_TOSS":
            rule = LanguageModLoader.getValue("pol27_rule_coin_toss");
            break;
        case "LOTS":
            rule = LanguageModLoader.getValue("pol27_rule_lots");
            break;
        default:
            return TieText.line(s, name); // a shared honour, the upper side keeps its place: POL-11's words
        }
        return LanguageModLoader.format("pol27_agg_level", s.aggregateA(), s.aggregateB(), winner, rule);
    }

    /** The tie line of the tie {@code match} belongs to on the save (null: not a cup tie, or nothing to add). */
    public static String lineOf(SaveGame save, Match match, RandomSource random) {
        if (match != null && match.getWalkoverClubId() != null) {
            return TieText.lineOf(save, match, null, random);
        }
        return tieLine(TieState.of(save, match, null, random), TieText.names(save));
    }
}

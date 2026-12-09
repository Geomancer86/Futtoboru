package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892g: a test-match series read for the screens and the weekly paper (headless; nothing is decided here). The
 * save's own ties, matches and results only (D17).
 */
public final class TestMatchReport {

    /** One match of a tie: the day, and the score line once played (null before). */
    public record Game(LocalDate day, String when, String score, boolean replay) {
        public boolean played() {
            return score != null;
        }
    }

    /** One tie with its names, ground, matches and, once decided, what it means for the divisions. */
    public record Tie(TestMatchTie tie, String first, String second, String ground, List<Game> games, String meaning) {
    }

    /** The series: the divisions' names, the ties, and whether the clubs have already changed divisions. */
    public record Series(TestMatchSeries series, String season, League firstDivision, League secondDivision,
            List<Tie> ties, boolean applied) {
    }

    private TestMatchReport() {
    }

    /** @return the latest series the First Division's editions hold, or null when none was ever arranged */
    public static Series latest(SaveGame game) {
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        League second = SecondDivision.of(game);
        if (fl == null || second == null || fl.getEditions() == null) {
            return null;
        }
        CompetitionEdition best = null;
        for (CompetitionEdition e : fl.getEditions()) {
            if (e != null && e.getTestMatches() != null && !e.getTestMatches().getTies().isEmpty()
                    && !e.getTestMatches().isAutomatic() // RULE-DIV: automatic promotion played no matches
                    && (best == null || e.getTestMatches().getYear() != null && best.getTestMatches().getYear() != null
                            && e.getTestMatches().getYear() > best.getTestMatches().getYear())) {
                best = e;
            }
        }
        return best == null ? null : of(game, fl, second, best.getTestMatches());
    }

    /** @return the series read for the screens */
    public static Series of(SaveGame game, League fl, League second, TestMatchSeries series) {
        List<Tie> ties = new ArrayList<>();
        for (TestMatchTie t : series.getTies()) {
            List<Game> games = new ArrayList<>();
            int n = 0;
            for (Long id : t.getMatchIds()) {
                Match m = TestMatches.find(game, t, id);
                if (m != null && m.getMatchDateTime() != null) {
                    String score = null;
                    if (Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                        score = LanguageModLoader.format("test_matches_score", name(game, m.getHomeClubId()),
                                m.getHomeGoals(), m.getAwayGoals(), name(game, m.getAwayClubId()));
                    }
                    games.add(new Game(m.getMatchDateTime().toLocalDate(),
                            GameFormat.weekdayDate(m.getMatchDateTime().toLocalDate()), score, n > 0));
                }
                n++;
            }
            String meaning = t.isDecided() ? TestMatches.meaning(game, fl, second, t) : null;
            ties.add(new Tie(t, name(game, t.getFirstClubId()), name(game, t.getSecondClubId()),
                    TestMatches.groundName(game, t), games, meaning));
        }
        return new Series(series, Season.label(series.getYear() != null ? series.getYear() : 0), fl, second, ties,
                series.isApplied());
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null && c.getName() != null ? c.getName() : String.valueOf(id);
    }
}

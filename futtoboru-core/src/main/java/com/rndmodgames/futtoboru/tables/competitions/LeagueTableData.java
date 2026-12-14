package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * F-14: the rows of the League table, headless (no libGDX) so they are unit tested: the standings in the order of the
 * league's tie-break rules, the goal average (GF / GA, the 1888-89 tie-breaker), the last five results of each club,
 * and how far each club moved since the last matchday.
 */
public final class LeagueTableData {

    private LeagueTableData() {
    }

    /**
     * One line of the table. {@code movement} is places gained since the previous matchday (positive = up, negative =
     * down, 0 = same or no earlier matchday). {@code goalAverage} is NaN while no goal was conceded.
     */
    public record Row(int position, Club club, int played, int won, int drawn, int lost, int goalsFor,
            int goalsAgainst, int goalDifference, int points, double goalAverage, List<Character> form,
            int movement, boolean own) {
    }

    /** Goal average GF / GA; NaN when no goal was conceded (no number to show). */
    public static double goalAverage(int goalsFor, int goalsAgainst) {
        return goalsAgainst == 0 ? Double.NaN : (double) goalsFor / goalsAgainst;
    }

    /** RS-01: one regional section's table: its printed name and rows (positions within the section). */
    public record Section(String name, List<Row> rows) {
    }

    /**
     * RS-01: the tables of a division in sections on {@code now}, one per section in data order; empty when the
     * division is one table.
     */
    public static List<Section> sections(League league, Club own, java.time.LocalDateTime now) {
        List<Section> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.CupSection s
                : com.rndmodgames.futtoboru.engine.season.LeagueSections.sections(league, now)) {
            League part = com.rndmodgames.futtoboru.engine.season.LeagueSections.part(league,
                    com.rndmodgames.futtoboru.engine.season.LeagueSections.clubsOf(league, s));
            String name = com.rndmodgames.futtoboru.engine.season.LeagueSections.nameOf(s);
            out.add(new Section(name, rows(part, own)));
        }
        return out;
    }

    /** The table of {@code league}; {@code own} (may be null) is the player's club, flagged in its row. */
    public static List<Row> rows(League league, Club own) {
        return rows(league, own, null);
    }

    /** as {@link #rows(League, Club)}, head-to-head reading the games carrying {@code competitionId} (REV65-16) */
    public static List<Row> rows(League league, Club own, Long competitionId) {
        List<Row> out = new ArrayList<>();
        if (league == null || league.getLeagueClubs() == null) {
            return out;
        }
        LeagueStandingsManager manager = new LeagueStandingsManager(competitionId);
        List<Club> sorted = manager.calculateStandings(league);
        Map<Long, Integer> before = positionsBeforeLastMatchday(league, manager);
        int pos = 1;
        for (Club c : sorted) {
            int gf = c.getGoalsScored();
            int ga = c.getGoalsConceded();
            Integer prev = c.getId() == null ? null : before.get(c.getId());
            int movement = prev == null ? 0 : prev - pos;
            out.add(new Row(pos, c, nz(c.getMatchesPlayed()), nz(c.getMatchesWon()), nz(c.getMatchesDrawn()),
                    nz(c.getMatchesLost()), gf, ga, gf - ga, nz(c.getPoints()), goalAverage(gf, ga),
                    MatchPreviewData.recentForm(c), movement, own != null && c == own));
            pos++;
        }
        return out;
    }

    /**
     * FIX-NAC67-G (NAC67-18/19/21): the rows of a stage's table ({@link com.rndmodgames.futtoboru.engine.season.StageTables}),
     * from its own standings rows, not the clubs' division rows; a club no longer in the game is left out.
     */
    public static List<Row> rows(com.rndmodgames.futtoboru.system.SaveGame game,
            List<com.rndmodgames.futtoboru.data.LeagueStandingRow> standings, Club own) {
        List<Row> out = new ArrayList<>();
        List<com.rndmodgames.futtoboru.data.LeagueStandingRow> sorted = new ArrayList<>(standings);
        sorted.sort(java.util.Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
        for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : sorted) {
            Club c = game != null && r.getClubId() != null ? game.getClubById(r.getClubId()) : null;
            if (c == null) {
                continue;
            }
            int gf = nz(r.getGoalsFor());
            int ga = nz(r.getGoalsAgainst());
            out.add(new Row(out.size() + 1, c, nz(r.getPlayed()), nz(r.getWon()), nz(r.getDrawn()), nz(r.getLost()), gf,
                    ga, gf - ga, nz(r.getPoints()), goalAverage(gf, ga), MatchPreviewData.recentForm(c), 0,
                    own != null && own.getId() != null && own.getId().equals(c.getId())));
        }
        return out;
    }

    /** the stage table the league shows on the game's day, as rows, or null when it shows its own table */
    public static List<Row> stageRows(com.rndmodgames.futtoboru.system.SaveGame game, League league, Club own) {
        com.rndmodgames.futtoboru.engine.season.StageTables.View v = com.rndmodgames.futtoboru.engine.season.StageTables.of(
                game, league, game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
        return v == null ? null : rows(game, v.rows(), own);
    }

    /**
     * Club id to position had the latest matchday (the latest date with a league result) not been played; empty when
     * there is no earlier matchday to compare with.
     */
    static Map<Long, Integer> positionsBeforeLastMatchday(League league, LeagueStandingsManager manager) {
        Map<Long, Integer> out = new HashMap<>();
        LocalDate last = null;
        Set<Long> seen = new HashSet<>();
        List<Match> played = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (isLeagueResult(m) && (m.getId() == null || seen.add(m.getId()))) {
                    played.add(m);
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    if (last == null || d.isAfter(last)) {
                        last = d;
                    }
                }
            }
        }
        if (last == null) {
            return out;
        }
        boolean earlier = false;
        for (Match m : played) {
            earlier |= m.getMatchDateTime().toLocalDate().isBefore(last);
        }
        if (!earlier) {
            return out;
        }
        // rebuild each club's record from the matches before the last matchday, in throw-away copies
        CompetitionRules rules = com.rndmodgames.futtoboru.engine.era.SandboxScope.rules(league); // LD-13
        Map<Long, Club> snap = new HashMap<>();
        List<Club> copies = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getId() == null) {
                continue;
            }
            Club s = new Club();
            s.setId(c.getId());
            s.setName(c.getName());
            s.setMatchesPlayed(0);
            s.setMatchesWon(0);
            s.setMatchesDrawn(0);
            s.setMatchesLost(0);
            s.setGoalsScored(0);
            s.setGoalsConceded(0);
            s.setPoints(0);
            snap.put(c.getId(), s);
            copies.add(s);
        }
        for (Match m : played) {
            if (!m.getMatchDateTime().toLocalDate().isBefore(last)) {
                continue;
            }
            Club h = snap.get(m.getHomeClubId());
            Club a = snap.get(m.getAwayClubId());
            if (h == null || a == null) {
                continue;
            }
            int hg = m.getHomeGoals();
            int ag = m.getAwayGoals();
            apply(h, hg, ag, rules);
            apply(a, ag, hg, rules);
        }
        League past = new League();
        past.setRules(rules);
        past.setLeagueClubs(copies);
        int pos = 1;
        for (Club c : manager.calculateStandings(past)) {
            out.put(c.getId(), pos++);
        }
        return out;
    }

    private static void apply(Club c, int mine, int theirs, CompetitionRules rules) {
        c.setMatchesPlayed(c.getMatchesPlayed() + 1);
        c.setGoalsScored(c.getGoalsScored() + mine);
        c.setGoalsConceded(c.getGoalsConceded() + theirs);
        if (mine > theirs) {
            c.setMatchesWon(c.getMatchesWon() + 1);
            c.setPoints(c.getPoints() + rules.getPointsForWin());
        } else if (mine == theirs) {
            c.setMatchesDrawn(c.getMatchesDrawn() + 1);
            c.setPoints(c.getPoints() + rules.getPointsForDraw());
        } else {
            c.setMatchesLost(c.getMatchesLost() + 1);
            c.setPoints(c.getPoints() + rules.getPointsForLoss());
        }
    }

    private static boolean isLeagueResult(Match m) {
        return m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                && m.getHomeGoals() != null && m.getAwayGoals() != null && m.getMatchDateTime() != null;
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }
}

package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.LawsPage;
import com.rndmodgames.futtoboru.engine.report.MatchStats;

/**
 * GP-08b: per-club statistics of a division, headless, summed from the stored league matches (the score, and the
 * stored {@link MatchStats} where a match has one). A figure no match of the club recorded is {@link #UNKNOWN} (shown
 * "-"), never an invented number; a match that did not record a stat adds nothing to it. Possession is the mean of the
 * matches that recorded it. Cautions are not stored on any match, so that column exists only where the era's laws have
 * cards (data flag {@code rules.cardsInLaws}) and then reads "-".
 */
public final class LeagueTeamStats {

    public static final int UNKNOWN = -1;

    /** the columns, in the order shown; {@code stat} is the match-stat row that feeds it (null: from the score) */
    public enum Col {
        PLAYED("stats_t_played", null), GOALS_FOR("stats_t_gf", null), GOALS_AGAINST("stats_t_ga", null),
        CLEAN_SHEETS("stats_t_cs", null), SHOTS("stats_t_shots", MatchStats.Row.SHOTS),
        ON_TARGET("stats_t_on_target", MatchStats.Row.ON_TARGET), PASSES("stats_t_passes", MatchStats.Row.PASSES),
        SAVES("stats_t_saves", MatchStats.Row.SAVES), CORNERS("stats_t_corners", MatchStats.Row.CORNERS),
        POSSESSION("stats_t_possession", MatchStats.Row.POSSESSION), FOULS("stats_t_fouls", MatchStats.Row.FOULS),
        FREE_KICKS("stats_t_free_kicks", MatchStats.Row.FREE_KICKS), TACKLES("stats_t_tackles", MatchStats.Row.TACKLES),
        OFFSIDES("stats_t_offsides", MatchStats.Row.OFFSIDES), CAUTIONS("stats_t_cautions", null);

        private final String labelKey;
        private final MatchStats.Row stat;

        Col(String labelKey, MatchStats.Row stat) {
            this.labelKey = labelKey;
            this.stat = stat;
        }

        public String labelKey() {
            return labelKey;
        }
    }

    /** one club's line: a value per {@link Col} ({@link #UNKNOWN} when no match recorded it), and its top scorer */
    public record Row(Club club, int[] values, String topScorer, int topScorerGoals) {
        public int value(Col c) {
            return values[c.ordinal()];
        }

        /** the cell text: the number, "-" when unknown */
        public String text(Col c) {
            int v = value(c);
            return v == UNKNOWN ? "-" : String.valueOf(v);
        }
    }

    private LeagueTeamStats() {
    }

    /** the columns shown on {@code date} for {@code league}: cautions only where the era's laws have cards */
    public static List<Col> columns(League league, LocalDate date) {
        List<Col> out = new ArrayList<>(List.of(Col.values()));
        boolean cards = league != null && EraRules.on(date, league.getCountryDataId(), LawsPage.CARDS_FLAG);
        if (!cards) {
            out.remove(Col.CAUTIONS);
        }
        return out;
    }

    /** one line per club of the division, in the division's order */
    public static List<Row> of(League league, LocalDate today) {
        List<Row> out = new ArrayList<>();
        if (league == null || league.getLeagueClubs() == null) {
            return out;
        }
        List<Match> matches = LeagueStatsData.matches(league, today);
        Map<Long, Player> players = new HashMap<>();
        for (Club c : league.getLeagueClubs()) {
            if (c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    if (p != null && p.getId() != null) {
                        players.putIfAbsent(p.getId(), p);
                    }
                }
            }
        }
        for (Club c : league.getLeagueClubs()) {
            int[] sum = new int[Col.values().length];
            int[] seen = new int[Col.values().length];
            Map<Long, Integer> scored = new HashMap<>();
            for (Match m : matches) {
                boolean home = c.getId().equals(m.getHomeClubId());
                if (!home && !c.getId().equals(m.getAwayClubId())) {
                    continue;
                }
                int mine = home ? m.getHomeGoals() : m.getAwayGoals();
                int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
                add(sum, seen, Col.PLAYED, 1);
                add(sum, seen, Col.GOALS_FOR, mine);
                add(sum, seen, Col.GOALS_AGAINST, theirs);
                add(sum, seen, Col.CLEAN_SHEETS, theirs == 0 ? 1 : 0);
                List<Long> ids = home ? m.getHomeScorerIds() : m.getAwayScorerIds();
                if (ids != null) {
                    for (Long id : ids) {
                        if (id != null) {
                            scored.merge(id, 1, Integer::sum);
                        }
                    }
                }
                MatchStats s = m.getStats() == null ? null : MatchStats.decode(m.getStats());
                if (s == null) {
                    continue;
                }
                for (Col col : Col.values()) {
                    if (col.stat != null) {
                        int v = s.value(col.stat, home);
                        if (v != MatchStats.UNKNOWN) {
                            add(sum, seen, col, v);
                        }
                    }
                }
            }
            int[] values = new int[sum.length];
            for (Col col : Col.values()) {
                int i = col.ordinal();
                values[i] = seen[i] == 0 ? UNKNOWN
                        : col == Col.POSSESSION ? Math.round((float) sum[i] / seen[i]) : sum[i];
            }
            String top = null;
            int topGoals = 0;
            for (Map.Entry<Long, Integer> e : scored.entrySet()) {
                String name = nameOf(players.get(e.getKey()));
                if (e.getValue() > topGoals || (e.getValue() == topGoals && top != null && name.compareTo(top) < 0)) {
                    top = name;
                    topGoals = e.getValue();
                }
            }
            out.add(new Row(c, values, top, topGoals));
        }
        return out;
    }

    private static void add(int[] sum, int[] seen, Col col, int v) {
        sum[col.ordinal()] += v;
        seen[col.ordinal()]++;
    }

    /** the rows sorted by {@code col}, highest first ({@code null}: the division's order); unknown ("-") last */
    public static List<Row> sorted(List<Row> rows, Col col) {
        List<Row> out = new ArrayList<>(rows);
        if (col != null) {
            out.sort(Comparator.comparingInt((Row r) -> r.value(col)).reversed());
        }
        return out;
    }

    private static String nameOf(Player p) {
        if (p == null || p.getPerson() == null) {
            return "?";
        }
        String first = p.getPerson().getName();
        String last = p.getPerson().getLastname();
        return ((first == null ? "" : first.trim()) + " " + (last == null ? "" : last.trim())).trim();
    }
}

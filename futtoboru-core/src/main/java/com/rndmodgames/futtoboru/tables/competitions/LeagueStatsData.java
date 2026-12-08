package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * GP-08a: the Statistics view of a division, headless: top scorers, the last six results of each club, crowds and
 * fouls, all counted from the stored league matches of the season (no new stored data). Cautions and sendings-off are
 * not stored, so there are no such columns; fouls show only where a stored match counted them.
 */
public final class LeagueStatsData {

    /** the length of the form strip */
    public static final int FORM_LENGTH = 6;
    /** the scorers listed */
    public static final int TOP_SCORERS = 10;

    private LeagueStatsData() {
    }

    public record Scorer(String name, Club club, int goals) {
    }

    /** a club's crowd at home: average, highest, lowest, over {@code games} home matches with a gate */
    public record Crowd(Club club, int games, int average, int highest, int lowest) {
    }

    public record Form(Club club, List<Character> results) {
    }

    /** fouls the club's matches counted (for and against are not split: the club's own fouls), over {@code games} */
    public record Fouls(Club club, int games, int fouls) {
    }

    public record Stats(List<Scorer> scorers, List<Form> form, List<Crowd> crowds, List<Fouls> fouls) {
        /** true when any stored match counted fouls, so the discipline section is worth showing */
        public boolean hasDiscipline() {
            return !fouls.isEmpty();
        }
    }

    /** the stored league matches of {@code league} in the season of {@code today} (null = every season held) */
    public static List<Match> matches(League league, LocalDate today) {
        List<Match> out = new ArrayList<>();
        if (league == null || league.getLeagueClubs() == null) {
            return out;
        }
        String season = MatchPreviewData.seasonOf(today);
        Set<Long> ids = new HashSet<>();
        for (Club c : league.getLeagueClubs()) {
            ids.add(c.getId());
        }
        Set<Long> seen = new HashSet<>();
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getId() != null && Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getHomeGoals() != null && m.getAwayGoals() != null
                        && ids.contains(m.getHomeClubId()) && ids.contains(m.getAwayClubId())
                        && (season == null || m.getMatchDateTime() == null
                                || season.equals(MatchPreviewData.seasonOf(m.getMatchDateTime().toLocalDate())))
                        && seen.add(m.getId())) {
                    out.add(m);
                }
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime, Comparator.nullsFirst(Comparator.naturalOrder())));
        return out;
    }

    public static Stats of(League league, LocalDate today) {
        List<Match> matches = matches(league, today);
        List<Club> clubs = league == null || league.getLeagueClubs() == null ? List.of() : league.getLeagueClubs();
        Map<Long, Club> byId = new HashMap<>();
        Map<Long, Player> players = new HashMap<>();
        for (Club c : clubs) {
            byId.put(c.getId(), c);
            if (c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    if (p != null && p.getId() != null) {
                        players.putIfAbsent(p.getId(), p);
                    }
                }
            }
        }
        // scorers
        Map<Long, int[]> goals = new HashMap<>();
        Map<Long, Club> scorerClub = new HashMap<>();
        for (Match m : matches) {
            tally(goals, scorerClub, m.getHomeScorerIds(), byId.get(m.getHomeClubId()));
            tally(goals, scorerClub, m.getAwayScorerIds(), byId.get(m.getAwayClubId()));
        }
        List<Scorer> scorers = new ArrayList<>();
        for (Map.Entry<Long, int[]> e : goals.entrySet()) {
            Player p = players.get(e.getKey());
            scorers.add(new Scorer(nameOf(p), scorerClub.get(e.getKey()), e.getValue()[0]));
        }
        scorers.sort(Comparator.comparingInt(Scorer::goals).reversed().thenComparing(Scorer::name));
        if (scorers.size() > TOP_SCORERS) {
            scorers = new ArrayList<>(scorers.subList(0, TOP_SCORERS));
        }
        // form, crowds, fouls: one line per club of the division
        List<Form> form = new ArrayList<>();
        List<Crowd> crowds = new ArrayList<>();
        List<Fouls> fouls = new ArrayList<>();
        for (Club c : clubs) {
            List<Character> strip = new ArrayList<>();
            int games = 0;
            long sum = 0;
            int hi = 0;
            int lo = Integer.MAX_VALUE;
            int foulGames = 0;
            int foulSum = 0;
            for (Match m : matches) {
                boolean home = c.getId().equals(m.getHomeClubId());
                if (!home && !c.getId().equals(m.getAwayClubId())) {
                    continue;
                }
                int mine = home ? m.getHomeGoals() : m.getAwayGoals();
                int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
                strip.add(mine > theirs ? 'W' : mine == theirs ? 'D' : 'L');
                if (home && m.getAttendance() != null && m.getAttendance() > 0) {
                    games++;
                    sum += m.getAttendance();
                    hi = Math.max(hi, m.getAttendance());
                    lo = Math.min(lo, m.getAttendance());
                }
                MatchStats s = m.getStats() == null ? null : MatchStats.decode(m.getStats());
                int f = s == null ? MatchStats.UNKNOWN : s.value(MatchStats.Row.FOULS, home);
                if (f != MatchStats.UNKNOWN) {
                    foulGames++;
                    foulSum += f;
                }
            }
            form.add(new Form(c, new ArrayList<>(strip.subList(Math.max(0, strip.size() - FORM_LENGTH), strip.size()))));
            if (games > 0) {
                crowds.add(new Crowd(c, games, (int) (sum / games), hi, lo));
            }
            if (foulGames > 0) {
                fouls.add(new Fouls(c, foulGames, foulSum));
            }
        }
        crowds.sort(Comparator.comparingInt(Crowd::average).reversed());
        fouls.sort(Comparator.comparingInt(Fouls::fouls).reversed());
        return new Stats(scorers, form, crowds, fouls);
    }

    private static void tally(Map<Long, int[]> goals, Map<Long, Club> clubs, List<Long> ids, Club club) {
        if (ids == null) {
            return;
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            goals.computeIfAbsent(id, k -> new int[1])[0]++;
            clubs.putIfAbsent(id, club);
        }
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

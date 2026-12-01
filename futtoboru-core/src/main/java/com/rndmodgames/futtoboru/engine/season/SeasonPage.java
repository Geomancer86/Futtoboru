package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Pick;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.SeasonFacts;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.TableRow;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AN-01: the season page, a page to keep: the final table, the club's place, its best gate, its top scorer and the
 * eleven men picked most often. {@link #facts} works the facts out once, at the annual meeting ({@code
 * AnnualMeeting.hold}, for every club, D31), and they are stored in the club's {@link AnnualMeetingRecord}; the page
 * only reads them back, so a later visit shows what was true then. Pure: no widgets, nothing stored here.
 */
public final class SeasonPage {

    /** How many men the page names: the eleven picked most often. */
    public static final int ELEVEN = 11;

    public final String clubName;
    public final int seasonYear;
    public final List<TableRow> table;
    /** The club's place in the table (from the record), or null when it was not in it. */
    public final Integer place;
    public final Integer leagueSize;
    public final Integer bestGate;
    public final LocalDateTime bestGateDate;
    public final String bestGateAgainst;
    public final String topScorer;
    public final int topScorerGoals;
    public final List<Pick> eleven;

    private SeasonPage(Club club, AnnualMeetingRecord r, SeasonFacts f) {
        this.clubName = club != null ? club.getName() : "";
        this.seasonYear = r.getSeasonYear() != null ? r.getSeasonYear() : 0;
        this.table = List.copyOf(f.getTable());
        this.place = r.getPlace();
        this.leagueSize = r.getLeagueSize();
        this.bestGate = f.getBestGate();
        this.bestGateDate = f.getBestGateDate();
        this.bestGateAgainst = f.getBestGateAgainst();
        this.topScorer = f.getTopScorer();
        this.topScorerGoals = f.getTopScorerGoals();
        this.eleven = List.copyOf(f.getEleven());
    }

    /** @return the club's page for a season, or null when it held no meeting then (or an old save stored no facts) */
    public static SeasonPage of(SaveGame game, Club club, int seasonYear) {
        AnnualMeetingRecord r = club != null ? AnnualMeeting.find(game, club.getId(), seasonYear) : null;
        return r == null || r.getSeasonFacts() == null ? null : new SeasonPage(club, r, r.getSeasonFacts());
    }

    /** @return the seasons the club has a page for, newest first */
    public static List<Integer> years(SaveGame game, Club club) {
        List<Integer> out = new ArrayList<>();
        if (game != null && club != null && club.getId() != null) {
            for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
                if (r != null && club.getId().equals(r.getClubId()) && r.getSeasonYear() != null
                        && r.getSeasonFacts() != null) {
                    out.add(r.getSeasonYear());
                }
            }
        }
        out.sort((a, b) -> b - a);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the facts

    /**
     * The season's facts for one club, from {@code from} to {@code to}: the final table (club names as they are now),
     * the best home gate, the top scorer and the eleven most picked, the last two over the League and cup matches the
     * club played (friendlies do not count). Ties are broken by name, so the same game gives the same page.
     *
     * @param standings the final table, or null
     * @param game used only to name the clubs of the table and the gate's opponent (may be null)
     */
    public static SeasonFacts facts(Club club, List<LeagueStandingRow> standings, LocalDateTime from, LocalDateTime to,
            SaveGame game) {
        SeasonFacts f = new SeasonFacts();
        if (standings != null) {
            int i = 0;
            for (LeagueStandingRow row : standings) {
                i++;
                Club c = game != null ? game.getClubById(row.getClubId()) : null;
                f.getTable().add(new TableRow(i, row.getClubId(), c != null ? c.getName() : "", orZero(row.getPlayed()),
                        orZero(row.getWon()), orZero(row.getDrawn()), orZero(row.getLost()), orZero(row.getGoalsFor()),
                        orZero(row.getGoalsAgainst()), orZero(row.getPoints())));
            }
        }
        if (club == null || club.getId() == null) {
            return f;
        }
        bestGate(club, from, to, f, game);
        Map<Long, Integer> goals = new LinkedHashMap<>();
        Map<Long, Integer> picked = new HashMap<>();
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchType() == null || m.getMatchType() == Match.FRIENDLY_MATCH
                    || !within(m.getMatchDateTime(), from, to)) {
                continue;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            if (!home && !club.getId().equals(m.getAwayClubId())) {
                continue;
            }
            for (Long id : home ? m.getHomeScorerIds() : m.getAwayScorerIds()) {
                goals.merge(id, 1, Integer::sum);
            }
            TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
            if (sheet != null) {
                for (Long id : sheet.selectedIds()) {
                    picked.merge(id, 1, Integer::sum);
                }
            }
        }
        topScorer(club, goals, f);
        eleven(club, picked, f);
        return f;
    }

    private static void bestGate(Club club, LocalDateTime from, LocalDateTime to, SeasonFacts f, SaveGame game) {
        MatchIncome best = null;
        for (MatchIncome income : club.getMatchIncomes()) {
            if (income != null && income.getAttendance() != null && club.getId().equals(income.getClubId())
                    && within(income.getMatchDate(), from, to)
                    && (best == null || income.getAttendance() > best.getAttendance())) {
                best = income;
            }
        }
        if (best == null) {
            return;
        }
        String against = null;
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getId() != null && m.getId().equals(best.getMatchId())) {
                Long other = club.getId().equals(m.getHomeClubId()) ? m.getAwayClubId() : m.getHomeClubId();
                Club c = game != null ? game.getClubById(other) : null;
                against = c != null ? c.getName() : null;
            }
        }
        f.setBestGate(best.getAttendance(), best.getMatchDate(), against);
    }

    private static void topScorer(Club club, Map<Long, Integer> goals, SeasonFacts f) {
        String bestName = null;
        int bestGoals = 0;
        for (Map.Entry<Long, Integer> e : goals.entrySet()) {
            String name = personName(club, e.getKey());
            if (name == null) {
                continue; // he has left the club
            }
            if (e.getValue() > bestGoals || (e.getValue() == bestGoals && name.compareTo(bestName) < 0)) {
                bestName = name;
                bestGoals = e.getValue();
            }
        }
        if (bestName != null) {
            f.setTopScorer(bestName, bestGoals);
        }
    }

    private static void eleven(Club club, Map<Long, Integer> picked, SeasonFacts f) {
        List<Pick> all = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            Integer games = p != null && p.getId() != null ? picked.get(p.getId()) : null;
            if (games != null && p.getPerson() != null) {
                all.add(new Pick(p.getPerson().getName() + " " + p.getPerson().getLastname(), games));
            }
        }
        all.sort((a, b) -> a.getGames() != b.getGames() ? b.getGames() - a.getGames() : a.getName().compareTo(b.getName()));
        f.getEleven().addAll(all.subList(0, Math.min(ELEVEN, all.size())));
    }

    private static String personName(Club club, Long personId) {
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && personId != null && personId.equals(p.getPerson().getId())) {
                return p.getPerson().getName() + " " + p.getPerson().getLastname();
            }
        }
        return null;
    }

    private static int orZero(Integer n) {
        return n != null ? n : 0;
    }

    private static boolean within(LocalDateTime date, LocalDateTime from, LocalDateTime to) {
        return date != null && (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }
}

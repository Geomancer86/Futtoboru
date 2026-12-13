package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.RegionalLeagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * C2-13: the outcomes a {@link Qualification} rule reads, from this save's world: its cups' editions and runs, its
 * leagues' final tables. The target cup's last edition and run are the caller's (the edition the entry is made from);
 * every other source is its last edition finished by the qualification day (no day: the last finished).
 */
public final class QualificationWorld implements Qualification.Outcomes {

    private final SaveGame game;
    private final String target;
    private final CompetitionEdition last;
    private final Collection<Match> lastMatches;
    private final League targetLeague;

    /**
     * @param target the target competition's data id (null: none; a {@code null} source is the target)
     * @param last the target's last edition (null: none)
     * @param lastMatches its run (null: looked up in the save)
     * @param targetLeague the league that tops up the target's exemptions (a table edge with no scope)
     */
    public QualificationWorld(SaveGame game, String target, CompetitionEdition last, Collection<Match> lastMatches,
            League targetLeague) {
        this.game = game;
        this.target = target;
        this.last = last;
        this.lastMatches = lastMatches;
        this.targetLeague = targetLeague;
    }

    private boolean isTarget(String competition) {
        return competition == null || competition.equals(target);
    }

    @Override
    public Long holder(String competition, LocalDate by) {
        CompetitionEdition e = isTarget(competition) ? last : finishedCup(competition, by);
        if (e != null) {
            return e.getChampionsId();
        }
        List<Long> table = table(competition, by);
        return table.isEmpty() ? null : table.get(0);
    }

    @Override
    public List<Long> finalists(String competition, LocalDate by) {
        CompetitionEdition e = isTarget(competition) ? last : finishedCup(competition, by);
        List<Long> out = new ArrayList<>();
        if (e != null && e.getChampionsId() != null) {
            out.add(e.getChampionsId());
            if (e.getRunnersUpId() != null) {
                out.add(e.getRunnersUpId());
            }
        }
        return out;
    }

    @Override
    public List<Long> table(String competition, LocalDate by) {
        return lastTable(isTarget(competition) ? targetLeague : Leagues.byDataId(game, competition), by);
    }

    @Override
    public List<Long> table(String pyramid, int level, LocalDate by) {
        if (level <= 1) {
            return lastTable(Leagues.topOf(game, pyramid), by);
        }
        for (League l : Leagues.all(game)) {
            if (pyramid.equals(Leagues.pyramidOf(game, l)) && Leagues.levelOf(game, l) == level) {
                return lastTable(l, by);
            }
        }
        return List.of();
    }

    /**
     * ARG67-04: the final table of the league's season starting in {@code seasonYear} (its edition of that year on the
     * league's own calendar); for a regional division the save does not hold as a league (names only), its seeded
     * table ({@link RegionalLeagues#namesOnlyTable}) with the clubs the save holds. Empty when neither is known.
     */
    @Override
    public List<Long> seasonTable(String competition, String pyramid, int level, int seasonYear) {
        League league = null;
        String division = competition;
        if (pyramid != null) {
            league = level <= 1 ? Leagues.topOf(game, pyramid) : null;
            for (League l : Leagues.all(game)) {
                if (league == null && pyramid.equals(Leagues.pyramidOf(game, l)) && Leagues.levelOf(game, l) == level) {
                    league = l;
                }
            }
            if (league == null) {
                division = divisionAt(pyramid, level, seasonYear);
            }
        } else {
            league = isTarget(competition) ? targetLeague : Leagues.byDataId(game, competition);
        }
        List<Long> out = new ArrayList<>();
        if (league != null) {
            for (CompetitionEdition e : league.getEditions() != null ? league.getEditions() : List.<CompetitionEdition>of()) {
                if (e != null && e.getStartDate() != null && !e.getFinalStandings().isEmpty()
                        && SeasonCalendar.startYearOf(e.getStartDate().toLocalDate(), league.calendarKey()) == seasonYear) {
                    List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
                    rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
                    for (LeagueStandingRow r : rows) {
                        if (r.getClubId() != null) {
                            out.add(r.getClubId());
                        }
                    }
                    return out;
                }
            }
            return out;
        }
        for (RegionalLeagues.Row r : RegionalLeagues.namesOnlyTable(game, division, seasonYear)) {
            Long id = club(r.club());
            if (id != null) {
                out.add(id);
            }
        }
        return out;
    }

    /** ARG67-23: the mini-tournament's winner of the season, as this save played it */
    @Override
    public Long seasonWinner(String competition, int seasonYear) {
        return com.rndmodgames.futtoboru.engine.season.LeagueMiniTournaments.winner(game, competition, seasonYear);
    }

    /** ARG67-23: true while this save will still play the season's mini-tournament */
    @Override
    public boolean seasonPending(String competition, int seasonYear) {
        return com.rndmodgames.futtoboru.engine.season.LeagueMiniTournaments.pending(game, competition, seasonYear);
    }

    /** ARG67-04: the regional division at a level of a pyramid in a season (data order), or null */
    private static String divisionAt(String pyramid, int level, int seasonYear) {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.loadedOrNull();
        if (db == null) {
            return null;
        }
        for (RegionalLeagues.Division d : RegionalLeagues.divisions(db.getGameData(), seasonYear)) {
            if (pyramid.equals(d.pyramid()) && d.level() == level) {
                return d.competition();
            }
        }
        return null;
    }

    @Override
    public List<Long> reached(String competition, String stage, LocalDate by) {
        CompetitionEdition e = isTarget(competition) ? last : finishedCup(competition, by);
        Collection<Match> matches = isTarget(competition) && lastMatches != null ? lastMatches : matchesOf(e);
        return reached(e, matches, stage);
    }

    /**
     * The clubs of an edition's run that reached {@code stage}, furthest first, by id on an equal run; the holders
     * went furthest (F13's exemption rule, {@link CupEntry}).
     */
    static List<Long> reached(CompetitionEdition e, Collection<Match> matches, String stage) {
        Map<Long, Integer> furthest = new HashMap<>();
        int finalRound = 0;
        if (matches != null) {
            for (Match m : matches) {
                if (m != null && m.getRound() != null) {
                    finalRound = Math.max(finalRound, m.getRound());
                }
            }
            for (Match m : matches) {
                if (m == null || m.getRound() == null) {
                    continue;
                }
                for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    if (id != null) {
                        furthest.merge(id, m.getRound(), Math::max);
                    }
                }
            }
        }
        if (e != null && e.getChampionsId() != null) {
            furthest.merge(e.getChampionsId(), finalRound + 1, Math::max);
        }
        int reached = Math.max(1, finalRound - roundsFromFinal(stage));
        List<Long> out = new ArrayList<>();
        furthest.entrySet().stream()
                .filter(x -> x.getValue() >= reached)
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(x -> out.add(x.getKey()));
        return out;
    }

    /** Rounds before the final of a stage token: {@code F} 0, {@code SF} 1, {@code QF} 2, {@code Ln} (n clubs left). */
    static int roundsFromFinal(String stage) {
        String s = stage == null ? "F" : stage.trim().toUpperCase(java.util.Locale.ROOT);
        switch (s) {
        case "F":
            return 0;
        case "SF":
            return 1;
        case "QF":
            return 2;
        default:
            break;
        }
        int clubs = 2;
        if (s.startsWith("L")) {
            try {
                clubs = Integer.parseInt(s.substring(1));
            } catch (NumberFormatException ignored) {
                clubs = 2;
            }
        }
        return Integer.numberOfTrailingZeros(Integer.highestOneBit(Math.max(2, clubs))) - 1;
    }

    @Override
    public Set<Long> entrants(String competition) {
        Competition c = cup(competition);
        if (c == null || c.getEditions() == null || c.getEditions().isEmpty()) {
            return Set.of();
        }
        CompetitionEdition e = c.getEditions().get(c.getEditions().size() - 1);
        return e != null ? new HashSet<>(e.getParticipantClubsIds()) : Set.of();
    }

    @Override
    public Long club(String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId != null && dataId.equals(c.getDataId())) {
                return c.getId();
            }
        }
        return null;
    }

    @Override
    public String town(Long club) {
        Club c = club != null ? game.getClubById(club) : null;
        return c != null && c.getPlace() != null ? c.getPlace().getDataId() : null;
    }

    // ------------------------------------------------------------------------------------------------ lookups

    private Competition cup(String dataId) {
        if (dataId == null || game.getAllCups() == null) {
            return null;
        }
        for (Competition c : game.getAllCups()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    /** A cup's last edition with a winner, finished by {@code by} (null: any). */
    private CompetitionEdition finishedCup(String dataId, LocalDate by) {
        Competition c = cup(dataId);
        if (c == null || c.getEditions() == null) {
            return null;
        }
        for (int i = c.getEditions().size() - 1; i >= 0; i--) {
            CompetitionEdition e = c.getEditions().get(i);
            if (e != null && e.getChampionsId() != null && finishedBy(e, by)) {
                return e;
            }
        }
        return null;
    }

    private static boolean finishedBy(CompetitionEdition e, LocalDate by) {
        return by == null || e.getEndDate() == null || !e.getEndDate().toLocalDate().isAfter(by);
    }

    /** A league's last final table finished by {@code by}, top first (empty before a season completes). */
    static List<Long> lastTable(League league, LocalDate by) {
        List<Long> out = new ArrayList<>();
        if (league == null || league.getEditions() == null) {
            return out;
        }
        for (int i = league.getEditions().size() - 1; i >= 0; i--) {
            CompetitionEdition e = league.getEditions().get(i);
            if (e != null && !e.getFinalStandings().isEmpty() && finishedBy(e, by)) {
                List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
                rows.sort(Comparator.comparing(r -> r.getPosition() == null ? Integer.MAX_VALUE : r.getPosition()));
                for (LeagueStandingRow r : rows) {
                    if (r.getClubId() != null) {
                        out.add(r.getClubId());
                    }
                }
                return out;
            }
        }
        return out;
    }

    private List<Match> matchesOf(CompetitionEdition e) {
        List<Match> out = new ArrayList<>();
        if (e == null || e.getId() == null) {
            return out;
        }
        for (Club c : game.getAllClubs()) {
            if (c == null) {
                continue;
            }
            for (List<Match> list : List.of(c.getPlayedMatches(), c.getScheduledMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && e.getId().equals(m.getCompetitionEditionId()) && !out.contains(m)) {
                        out.add(m);
                    }
                }
            }
        }
        return out;
    }
}

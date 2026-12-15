package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-NAC67-G (D85, D31): the table a league's page and its Competitions row show when the league is playing a stage
 * that is not its own division's table. Nothing here names a country, a competition or a year: the data does.
 * <ul>
 * <li>NAC67-18: a split year's second tournament (the Nacional) has its own clubs (the 12 of the Metropolitano and
 * the 4 of the interior), not the division's 22: the page shows its clubs and its table from its own matches.</li>
 * <li>NAC67-19: once it is decided its final table and champion stay on the page until the league's next edition
 * opens (the next year's first tournament), not 22 rows at zero.</li>
 * <li>NAC67-21: a stage played between two levels (the Reclasificatorio) is a league of no clubs of its own; its page
 * and row show the clubs of its latest edition and that edition's table.</li>
 * </ul>
 */
public final class StageTables {

    private StageTables() {
    }

    /**
     * A stage's table: its name, clubs, rows (best first; the final table once decided) and champion (null while it is
     * played).
     */
    public record View(String name, List<Long> clubs, List<LeagueStandingRow> rows, Long champion) {

        /** true once the stage is decided */
        public boolean finished() {
            return champion != null;
        }
    }

    /** @return the stage table the league shows on {@code today}, or null when it shows its own division's table */
    public static View of(SaveGame game, League league, LocalDate today) {
        if (game == null || league == null || today == null) {
            return null;
        }
        View second = second(game, league, today);
        if (second != null) {
            return second;
        }
        View first = decidedFirst(game, league, today);
        return first != null ? first : stage(game, league);
    }

    /**
     * ARG68-11 (D31): a split year's first tournament once it is decided and until the second opens: its final table
     * and champion (the division's own rows are back at zero by then, never a table of played 0).
     */
    static View decidedFirst(SaveGame game, League league, LocalDate today) {
        String dataId = league.getDataId();
        if (dataId == null) {
            return null;
        }
        int year = today.getYear();
        ForeignLeagues.Split split = ForeignLeagues.split(dataId, year);
        CompetitionEdition metro = split == null ? null : SplitYear.metropolitanoOf(game, dataId, year);
        if (metro == null || metro.getChampionsId() == null || metro.getFinalStandings().isEmpty()) {
            return null;
        }
        CompetitionEdition nac = SplitYear.nacionalOf(game, dataId, year);
        if (nac != null && nac.getStartDate() != null && !today.isBefore(nac.getStartDate().toLocalDate())
                && !nac.getParticipantClubsIds().isEmpty()) {
            return null; // the second tournament is under way
        }
        List<Long> clubs = new ArrayList<>();
        for (LeagueStandingRow r : metro.getFinalStandings()) {
            clubs.add(r.getClubId());
        }
        String name = nameOf(game, split.first());
        return new View(name != null ? name : metro.getName(), clubs, new ArrayList<>(metro.getFinalStandings()),
                metro.getChampionsId());
    }

    /** NAC67-18/19: the split year's second tournament from its opening to the next edition's first day */
    static View second(SaveGame game, League league, LocalDate today) {
        String dataId = league.getDataId();
        if (dataId == null) {
            return null;
        }
        for (int year = today.getYear(); year >= today.getYear() - 1; year--) {
            ForeignLeagues.Split split = ForeignLeagues.split(dataId, year);
            if (split == null) {
                continue;
            }
            CompetitionEdition nac = SplitYear.nacionalOf(game, dataId, year);
            if (nac == null || nac.getStartDate() == null || today.isBefore(nac.getStartDate().toLocalDate())
                    || nac.getParticipantClubsIds().isEmpty()) {
                continue;
            }
            CompetitionEdition next = SplitYear.metropolitanoOf(game, dataId, year + 1);
            if (next != null && next.getStartDate() != null && !today.isBefore(next.getStartDate().toLocalDate())) {
                return null; // the next season is under way: the division's own table
            }
            if (year < today.getYear() && nac.getChampionsId() == null) {
                return null;
            }
            String name = nameOf(game, split.second());
            return new View(name != null ? name : nac.getName(), new ArrayList<>(nac.getParticipantClubsIds()),
                    rowsOf(game, nac), nac.getChampionsId());
        }
        return null;
    }

    /** NAC67-21: a league of no clubs whose competition record holds a stage the game formed: the latest one */
    static View stage(SaveGame game, League league) {
        if (league.getLeagueClubs() != null && !league.getLeagueClubs().isEmpty()) {
            return null;
        }
        Competition record = Leagues.competitionOf(game, league);
        if (record == null || record.getEditions() == null) {
            return null;
        }
        CompetitionEdition latest = null;
        for (CompetitionEdition e : record.getEditions()) {
            if (e != null && !e.getParticipantClubsIds().isEmpty() && !e.getSections().isEmpty()) {
                latest = e; // a stage the game formed (its table), never a data edition of record
            }
        }
        if (latest == null) {
            return null;
        }
        List<LeagueStandingRow> rows = !latest.getFinalStandings().isEmpty() ? latest.getFinalStandings()
                : latest.getSections().size() == 1 ? latest.getSections().get(0).getRows()
                : !latest.getSections().isEmpty() ? SplitYear.merged(latest.getSections()) : List.of();
        return new View(latest.getName() != null ? latest.getName() : league.getName(),
                new ArrayList<>(latest.getParticipantClubsIds()), new ArrayList<>(rows), latest.getChampionsId());
    }

    /** the tournament's final table, else its zones merged, else its table from its own played matches */
    private static List<LeagueStandingRow> rowsOf(SaveGame game, CompetitionEdition nac) {
        if (!nac.getFinalStandings().isEmpty()) {
            return new ArrayList<>(nac.getFinalStandings());
        }
        if (!nac.getSections().isEmpty()) {
            return SplitYear.merged(nac.getSections());
        }
        Map<Long, Match> played = new LinkedHashMap<>();
        for (Long id : nac.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            for (Match m : c != null && c.getPlayedMatches() != null ? c.getPlayedMatches() : List.<Match>of()) {
                if (m != null && m.getId() != null && nac.getId() != null && nac.getId().equals(m.getCompetitionEditionId())
                        && m.getBracketPath() != null && m.getBracketPath().startsWith(SplitYear.NAC)
                        && Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeGoals() != null
                        && m.getAwayGoals() != null) {
                    played.putIfAbsent(m.getId(), m);
                }
            }
        }
        List<CupGroups.Result> results = new ArrayList<>();
        for (Match m : played.values()) {
            results.add(new CupGroups.Result(m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(), m.getAwayGoals()));
        }
        return CupGroups.table(nac.getParticipantClubsIds(), results, SplitYear.POINTS, SplitYear.ORDER, id -> {
            Club c = game.getClubById(id);
            return c != null ? c.getName() : String.valueOf(id);
        });
    }

    private static String nameOf(SaveGame game, String dataId) {
        for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
            if (c != null && dataId != null && dataId.equals(c.getDataId()) && c.getName() != null) {
                return c.getName();
            }
        }
        return null;
    }
}

package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG65-07 (START_1965): the year-end moves of a pyramid whose sourced links promote without relegating (Argentina
 * 1965: Colon and Quilmes up from B, Almirante Brown from C, General Mitre from D; the Primera grows from 18 to 20).
 * Every level's final table of the season that ended goes through {@link PyramidRollover}; the leagues of the game
 * then take their new members as each rolls over (the result does not depend on the order of the levels). A pyramid
 * with an exchange link (England, Scotland) is never governed here: it keeps its votes (Argentina's are, from 1967:
 * {@link #EXCHANGES_HERE}). The player's club moves as the AI's do (ER66-06c, D31). Membership only: the fixtures are generated from it as always (D17, real 1966 results are never read).
 */
public final class PyramidRollCall {

    private PyramidRollCall() {
    }

    /**
     * ER66-06c: the pyramids whose relegation links are moved here too (no votes: Argentina's Primera sends its bottom
     * clubs down from 1967, the printed counts, 1969 one down and nobody up).
     */
    static final Set<String> EXCHANGES_HERE = Set.of("argentina-afa");

    /** @return the pyramid's links that move clubs in the season starting in {@code year}; null when it is not governed here */
    static List<PyramidSeason.Link> governing(String pyramidId, int year) {
        if (pyramidId == null) {
            return null;
        }
        List<PyramidSeason.Link> out = new ArrayList<>();
        for (PyramidSeason.Link l : Pyramids.links(pyramidId)) {
            if (l.upper() == null || l.lower() == null || !l.holdsIn(year) || l.closed()
                    || (l.up("auto") == null && l.down("auto") == null)) {
                continue;
            }
            if (l.down("auto") != null && !EXCHANGES_HERE.contains(pyramidId)) {
                return null; // an exchange: the game's own votes
            }
            out.add(l);
        }
        return out.isEmpty() ? null : out;
    }

    private static List<League> levels(SaveGame save, String pyramidId) {
        List<League> out = new ArrayList<>();
        for (League l : Leagues.all(save)) {
            if (pyramidId.equals(Leagues.pyramidOf(save, l)) && !l.isLapsed()) {
                out.add(l);
            }
        }
        return out;
    }

    /** the edition of the season that started in {@code year}, or null */
    private static CompetitionEdition edition(League league, int year) {
        String label = SeasonCalendar.forSeason(year, league.getCountryDataId()).label();
        CompetitionEdition found = null;
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e.getName() != null && e.getName().contains(label)) {
                    found = e;
                }
            }
        }
        return found;
    }

    /**
     * @return false while a level of the pyramid has not finished the season that ended (its table is not final): the
     *         league waits for it so the moves are made from every final table
     */
    public static boolean ready(SaveGame save, League league, int startYear) {
        if (save == null) {
            return true;
        }
        String pyramid = Leagues.pyramidOf(save, league);
        if (governing(pyramid, startYear - 1) == null) {
            return true;
        }
        for (League l : levels(save, pyramid)) {
            CompetitionEdition e = edition(l, startYear - 1);
            if (e != null && e.getFinalStandings().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** the club ids of the edition, its final table's order first */
    private static List<Long> table(CompetitionEdition e) {
        Set<Long> out = new LinkedHashSet<>();
        List<LeagueStandingRow> rows = new ArrayList<>(e.getFinalStandings());
        rows.sort(Comparator.comparing(r -> r.getPosition() != null ? r.getPosition() : Integer.MAX_VALUE));
        for (LeagueStandingRow r : rows) {
            out.add(r.getClubId());
        }
        out.addAll(e.getParticipantClubsIds());
        return new ArrayList<>(out);
    }

    /** @return the members of each level of the league's pyramid in the season starting in {@code startYear}, by level; empty when not governed */
    public static Map<Integer, List<Long>> members(SaveGame save, League league, int startYear) {
        String pyramid = Leagues.pyramidOf(save, league);
        List<PyramidSeason.Link> links = governing(pyramid, startYear - 1);
        if (links == null) {
            return new LinkedHashMap<>();
        }
        Map<Integer, List<Long>> tables = new LinkedHashMap<>();
        for (League l : levels(save, pyramid)) {
            CompetitionEdition e = edition(l, startYear - 1);
            if (e != null && !e.getFinalStandings().isEmpty()) {
                tables.put(Leagues.levelOf(save, l), table(e));
            }
        }
        return PyramidRollover.next(links, startYear - 1, tables);
    }

    /**
     * ARG65-07b (FIX-LEAGUE-ENTRY for a pyramid): the clubs the season's sourced edition of this league lists that the
     * game's world holds and no league of it lists: new affiliates (Primera D 1966: Defensores Unidos, Pilar), in the
     * world from the start in no league. The links move clubs between levels; they never bring a club from outside.
     *
     * @return the clubs, in the edition's order; empty when the season has no edition of the league
     */
    static List<Club> newAffiliates(SaveGame save, League league, int startYear) {
        List<Club> out = new ArrayList<>();
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null || league.getDataId() == null || league.getCountryDataId() == null) {
            return out;
        }
        DataRecord season = data.get(GameData.SEASON, SeasonCalendar.forSeason(startYear, league.getCountryDataId()).label());
        if (season == null) {
            return out;
        }
        for (DataRecord e : season.children()) {
            if (!league.getDataId().equals(e.ref("competition"))) {
                continue;
            }
            for (String id : new LinkedHashSet<>(e.refs("participants"))) {
                Club record = db.getClubByDataId(id);
                Club club = record != null ? save.getClubById(record.getId()) : null;
                if (club != null && Leagues.all(save).stream().noneMatch(l -> Leagues.lists(l, club))) {
                    out.add(club);
                }
            }
            break;
        }
        return out;
    }

    /**
     * Sets the league's members to the pyramid's moves after the season that ended. Clubs that leave stay in the
     * world, those that arrive join (they were built with their league). ER66-06c (D31): the player's club moves as
     * the AI's do (it stayed put while the links only promoted; from 1967 the Primera relegates).
     *
     * @return the clubs that joined
     */
    public static List<Club> apply(SaveGame save, League league, int startYear) {
        List<Club> joined = new ArrayList<>();
        if (save == null) {
            return joined;
        }
        List<Long> target = members(save, league, startYear).get(Leagues.levelOf(save, league));
        if (target == null) {
            return joined;
        }
        target = new ArrayList<>(target);
        for (Club club : newAffiliates(save, league, startYear)) { // ARG65-07b: the season's edition lists them (Primera D 1966)
            if (!target.contains(club.getId())) {
                target.add(club.getId());
            }
        }
        for (Club club : new ArrayList<>(league.getLeagueClubs() != null ? league.getLeagueClubs() : List.<Club>of())) {
            if (club != null && !target.contains(club.getId())) {
                Leagues.leave(league, club);
                Log.info(Log.ENGINE_AUTHORITY, "PyramidRollCall", club.getName() + " leaves the " + league.getName());
            }
        }
        for (Long id : target) {
            Club club = save.getClubById(id);
            if (club == null || Leagues.lists(league, club)) {
                continue;
            }
            Leagues.join(save, league, club);
            joined.add(club);
            Log.info(Log.ENGINE_AUTHORITY, "PyramidRollCall", club.getName() + " joins the " + league.getName());
        }
        return joined;
    }
}

package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PROMO-91 (D31, AI clubs follow sourced history): a league founded during the game that only AI clubs play, on its
 * own country's calendar (the Scottish and Irish Leagues), has no election of its own in the game; its members for a
 * new season are the season's data edition when a season pack has one (Scotland 1891-92: Clyde and Leith Athletic
 * elected, Cowlairs out; Ireland 1891-92: Lancashire Fusiliers, Milltown, Ligoniel and Belfast YMCA in, Clarence and
 * Milford gone). Membership only: the matches are the game's own (D17). A league the player's club plays in keeps the
 * game's own rules; a season without an edition keeps the clubs it has.
 */
public final class LeagueRollCall {

    private LeagueRollCall() {
    }

    /**
     * @return the data ids of the season's edition of the league's competition, in data order; empty when there is
     *         none (or the league is not one the roll call governs)
     */
    public static List<String> members(DatabaseLoader db, League league, int startYear) {
        List<String> out = new ArrayList<>();
        if (db == null || league == null || league.getDataId() == null || league.getCountryDataId() == null
                || !founded(db, league.getDataId())) {
            return out;
        }
        GameData data = db.getGameData();
        String label = SeasonCalendar.forSeason(startYear, league.getCountryDataId()).label();
        DataRecord season = data != null ? data.get(GameData.SEASON, label) : null;
        if (season == null) {
            return out;
        }
        for (DataRecord e : season.children()) {
            if (league.getDataId().equals(e.ref("competition"))) {
                Set<String> ids = new LinkedHashSet<>(e.refs("participants"));
                out.addAll(ids);
                break;
            }
        }
        return out;
    }

    private static boolean founded(DatabaseLoader db, String competitionDataId) {
        for (FoundedLeague f : db.getFoundedLeagues()) {
            if (competitionDataId.equals(f.competitionDataId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * FIX-LINDEBT: true when the roll call leaves the league alone: the player's club plays in it or is one of the
     * season's members ({@code ids}, {@link #members}). {@link #apply} and the game invariants share this rule.
     */
    public static boolean playersLeague(SaveGame save, League league, List<String> ids) {
        Club own = save != null ? save.getCurrentClub() : null;
        if (own == null) {
            return false;
        }
        // FIX-LEAGUE-ENTRY: a club the edition keeps where it is does not stop the roll call (a career manager of a
        // Southern League club: the newcomers still join); a club it would move in or out is left to the game's votes
        return Leagues.lists(league, own) != ids.contains(own.getDataId());
    }

    /**
     * FIX-SOUTHERN-ROLL (D31): the game's own club for a member id, or null when it is not in the world yet. A club the
     * database does not know by the game's id (New Brompton, in Division Two since 1894) is found by its data id: a
     * fresh copy (same id, no fixtures) was listed in Division One while its matches scored the game's club, so the
     * copy never reached 18 games, the 1895-96 season never completed and the 1896-97 edition never came.
     */
    static Club inGame(SaveGame save, DatabaseLoader db, String id) {
        Club club = db.getClubByDataId(id);
        Club inGame = club != null ? save.getClubById(club.getId()) : null;
        return inGame != null ? inGame : ClubArrivals.inGame(save, id);
    }

    /**
     * FIX-SOUTHERN-ROLL (D31): true while the roll call would take a club out of another league whose season is still
     * being played (Division One finishing before Division Two took Sheppey United and Wolverton out of Division Two's
     * 1895-96 table): the next season is made once that season is over. Up to that season's end date only, so a season
     * that never completes cannot hold the league back for ever.
     */
    public static boolean waitsForAnotherSeason(SaveGame save, DatabaseLoader db, League league, int startYear,
            LocalDateTime now) {
        List<String> ids = members(db, league, startYear);
        if (save == null || now == null || ids.isEmpty() || playersLeague(save, league, ids)) {
            return false;
        }
        for (String id : ids) {
            Club club = inGame(save, db, id);
            League other = club != null ? Leagues.of(save, club) : null;
            if (other != null && other != league && playing(other, now)
                    && !electedAway(save, league, club, startYear)) {
                return true;
            }
        }
        return false;
    }

    /**
     * FIX-SECTION-VOTE (D31): true when the club plays in another league than {@code league} because that league's
     * annual vote after its season before {@code startYear} elected it (the game's vote outranks the season pack's
     * list, D17).
     */
    static boolean electedAway(SaveGame save, League league, Club club, int startYear) {
        League in = Leagues.of(save, club);
        if (in == null || in == league || in.getEditions() == null) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.CompetitionEdition e : in.getEditions()) {
            com.rndmodgames.futtoboru.data.ReElection vote = e != null ? e.getReElection() : null;
            if (vote == null || !vote.isHeld() || e.getStartDate() == null
                    || e.getStartDate().getYear() != startYear - 1) {
                continue;
            }
            if (vote.getElectedIds().contains(club.getId()) || vote.getSecondElectedIds().contains(club.getId())) {
                return true;
            }
        }
        return false;
    }

    /** a season of the league has started, has no final table yet and is not past its end date */
    private static boolean playing(League league, LocalDateTime now) {
        if (league.isLapsed() || league.getEditions() == null) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getFinalStandings().isEmpty() && e.getStartDate() != null
                    && !e.getStartDate().isAfter(now) && e.getEndDate() != null && !now.isAfter(e.getEndDate())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sets the league's members to the season's edition before its next season is made: clubs not in it leave (they
     * stay in the world, in no league), clubs in it join (a club not in the world yet is made from its record and
     * signs men as a founder does). Skipped when the player's club is in the league or would be moved by it.
     *
     * @return the clubs that joined
     */
    public static List<Club> apply(SaveGame save, DatabaseLoader db, League league, int startYear, LocalDateTime now,
            RandomSource random) {
        List<Club> joined = new ArrayList<>();
        List<String> ids = members(db, league, startYear);
        if (save == null || ids.isEmpty()) {
            return joined;
        }
        if (playersLeague(save, league, ids)) {
            return joined; // the player's league follows the game's own votes
        }
        List<Club> target = new ArrayList<>();
        for (String id : ids) {
            Club inGame = inGame(save, db, id);
            Club club = inGame != null ? inGame : db.getClubByDataId(id);
            if (club == null) {
                club = db.foundingClubFromRecord(id, startYear, save.getIdAllocator());
            }
            if (club == null) {
                Log.error(Log.ENGINE_AUTHORITY, "LeagueRollCall", league.getDataId() + ": `" + id
                        + "` has no club record, left out");
                continue;
            }
            if (inGame != null && electedAway(save, league, inGame, startYear)) {
                // FIX-SECTION-VOTE (D31): the game's own vote elected it to another league this summer (D17): it
                // stays there, and the edition is drawn without it (no club is invented in its place)
                Log.info(Log.ENGINE_AUTHORITY, "LeagueRollCall", inGame.getName() + " was elected away: not in the "
                        + league.getName() + " " + startYear);
                continue;
            }
            target.add(club);
        }
        if (target.size() < 2) {
            return joined;
        }
        for (Club club : new ArrayList<>(league.getLeagueClubs() != null ? league.getLeagueClubs() : List.of())) {
            if (club != null && target.stream().noneMatch(t -> t.getId().equals(club.getId()))) {
                Leagues.leave(league, club);
                Log.info(Log.ENGINE_AUTHORITY, "LeagueRollCall", club.getName() + " leaves the " + league.getName());
            }
        }
        ClubIdentities identities = null;
        for (Club club : target) {
            if (Leagues.lists(league, club)) {
                continue;
            }
            if (save.addClub(club)) {
                identities = identities != null ? identities : ClubIdentities.loadDefault();
                CommitteeManager.ensure(save, club, random);
                AiTactics.ensure(club, now, identities);
            }
            Leagues.join(save, league, club);
            joined.add(club);
            Log.info(Log.ENGINE_AUTHORITY, "LeagueRollCall", club.getName() + " joins the " + league.getName());
        }
        if (!joined.isEmpty()) {
            com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(save, db.getGameData());
            if (random != null) {
                for (Club club : joined) {
                    if (club.getPlayers().size() < 11) {
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.fillFoundingClub(save, club,
                                startYear, now.toLocalDate(), random);
                    }
                }
            }
        }
        return joined;
    }
}

package com.rndmodgames.futtoboru.engine.season;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ALL-01a: the game's leagues by their stable data id, and the one-league rule. The world may hold more than one
 * league (the Football Alliance from 1889); every check that means "in the Football League" asks here by id
 * ({@link #FOOTBALL_LEAGUE}), never "in any league", and a club joins a league only through {@link #join}, which
 * takes it out of any other league first: a club is in at most one league at a time.
 * <p>
 * A league without a data id (a save made before ALL-01a, a test world) is matched to its competition by name; when no
 * league of the game declares the Football League, the main authority's first league is it (old saves, D15 rules).
 */
public final class Leagues {

    /** The data id of the Football League's competition record. */
    public static final String FOOTBALL_LEAGUE = "football-league";

    private Leagues() {
    }

    /**
     * C2-04: every league of every governing body of the game ({@link SaveGame#getBodies}, the main authority's first),
     * in body order then each body's own order; never null, nulls dropped, a league listed by two bodies once.
     */
    public static List<League> all(SaveGame game) {
        List<League> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (Authority body : game.getBodies()) {
            if (body == null || body.getLeagues() == null) {
                continue;
            }
            for (League l : body.getLeagues()) {
                if (l != null && !containsSame(out, l)) {
                    out.add(l);
                }
            }
        }
        return out;
    }

    /** C2-04: the governing body of the game whose leagues list this league, or null. */
    public static Authority bodyOf(SaveGame game, League league) {
        if (game == null || league == null) {
            return null;
        }
        for (Authority body : game.getBodies()) {
            if (body != null && body.getLeagues() != null && containsSame(body.getLeagues(), league)) {
                return body;
            }
        }
        return null;
    }

    private static boolean containsSame(List<League> list, League league) {
        for (League l : list) {
            if (l == league) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the league's data id: its own, else (a league made before ALL-01a) the data id of the competition of the
     *         same name in the game, then in the database; null when none matches
     */
    public static String dataIdOf(SaveGame game, League league) {
        String declared = declaredIdOf(game, league);
        if (declared != null || league == null || league.getName() == null) {
            return declared;
        }
        String name = league.getName();
        List<Competition> data = DatabaseLoader.getInstance().getCompetitions();
        if (data != null) {
            for (Competition c : data) {
                if (c != null && c.getDataId() != null && name.equals(c.getName())) {
                    return c.getDataId();
                }
            }
        }
        return null;
    }

    /**
     * @return the data id the game itself gives the league: its own, else (a league made before ALL-01a) the game's
     *         competition of the same name; null when neither does (never reads the database)
     */
    public static String declaredIdOf(SaveGame game, League league) {
        if (league == null) {
            return null;
        }
        if (league.getDataId() != null) {
            return league.getDataId();
        }
        String name = league.getName();
        if (name != null && game != null && game.getAllLeagues() != null) {
            for (Competition c : game.getAllLeagues()) {
                if (c != null && c.getDataId() != null && name.equals(c.getName())) {
                    return c.getDataId();
                }
            }
        }
        return null;
    }

    /** @return the league the game declares with this data id ({@link #declaredIdOf}), or null */
    public static League byDataId(SaveGame game, String dataId) {
        if (dataId == null) {
            return null;
        }
        for (League l : all(game)) {
            if (dataId.equals(declaredIdOf(game, l))) {
                return l;
            }
        }
        return null;
    }

    /**
     * @return the Football League: the league with its id, else the first league when that one declares no other id
     *         (an old save or a test world); null before it is founded
     */
    public static League footballLeague(SaveGame game) {
        League byId = byDataId(game, FOOTBALL_LEAGUE);
        if (byId != null) {
            return byId;
        }
        List<League> leagues = all(game);
        return !leagues.isEmpty() && declaredIdOf(game, leagues.get(0)) == null ? leagues.get(0) : null;
    }

    /** @return true when the league is the Football League ({@link #footballLeague}) */
    public static boolean isFootballLeague(SaveGame game, League league) {
        return league != null && league == footballLeague(game);
    }

    /** @return true when the league lists the club (by id) */
    public static boolean lists(League league, Club club) {
        if (league == null || league.getLeagueClubs() == null || club == null || club.getId() == null) {
            return false;
        }
        for (Club member : league.getLeagueClubs()) {
            if (member != null && club.getId().equals(member.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the league the club plays in: its {@code currentLeague} when that lists it (not set for the start
     *         season's clubs), else the main authority's league that lists it; null for a club in no league
     */
    public static League of(SaveGame game, Club club) {
        if (club == null || club.getId() == null) {
            return null;
        }
        League current = club.getCurrentLeague();
        if (current != null && lists(current, club)) {
            return current;
        }
        for (League l : all(game)) {
            if (lists(l, club)) {
                return l;
            }
        }
        return null;
    }

    /** @return true when the club is a member of the Football League (by id, not "any league") */
    public static boolean inFootballLeague(SaveGame game, Club club) {
        return lists(footballLeague(game), club);
    }

    /**
     * CARRY-92: true when the league is a division of the Football League: the League itself (its First Division), the
     * Second Division formed at the 1892 meeting ({@link SecondDivision#DATA_ID}), or a later division whose record
     * the data gives the League's authority ({@link #dataLevel}: the Third Division sections). The Alliance and the
     * other authorities' leagues are not.
     */
    public static boolean isFootballLeagueDivision(SaveGame game, League league) {
        if (league == null) {
            return false;
        }
        if (isFootballLeague(game, league)) {
            return true;
        }
        String id = declaredIdOf(game, league);
        return SecondDivision.DATA_ID.equals(id) || dataLevel(id) != null;
    }

    /** CARRY-92: true when the club plays in a division of the Football League ({@link #isFootballLeagueDivision}). */
    public static boolean inFootballLeagueDivision(SaveGame game, Club club) {
        return isFootballLeagueDivision(game, of(game, club));
    }

    /**
     * ALL-01e: the league below the Football League the club plays in (the Alliance), or null for a League club or a
     * club in no league.
     */
    public static League otherLeagueOf(SaveGame game, Club club) {
        League l = of(game, club);
        return l != null && !isFootballLeague(game, l) ? l : null;
    }

    /**
     * LG-1892d: the league's level: 1 for the Football League (its First Division), else its own level (the Second
     * Division 2, the Alliance 2 until the Second Division forms, then 3), 2 when it declares none.
     */
    public static int levelOf(SaveGame game, League league) {
        if (league == null || isFootballLeague(game, league)) {
            return 1;
        }
        if (league.getLevel() != null) {
            return league.getLevel();
        }
        Integer data = dataLevel(dataIdOf(game, league)); // FIX-DIV3: a save made before levels came from data
        return data != null ? data : 2;
    }

    /**
     * FIX-DIV3: the level a Football League competition's record declares ({@code level}, authority
     * {@code football-league}: the Third Division sections 3), or null. Other authorities' leagues (the Scottish
     * League's level 1 is the top of its own pyramid) give null, so who may apply to which league stays as it was.
     */
    public static Integer dataLevel(String dataId) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || dataId == null || FOOTBALL_LEAGUE.equals(dataId)
                || !FOOTBALL_LEAGUE.equals(db.getCompetitionAuthority(dataId)) || db.getGameData() == null) {
            return null;
        }
        return db.getGameData().competitionLevel(dataId);
    }

    /**
     * LG-1892d: may a club playing in {@code from} (null: in no league) apply to {@code to}? Only from a league
     * below it (an Alliance club to the Second Division or the League), or from none.
     */
    public static boolean mayApplyFrom(SaveGame game, League from, League to) {
        return from == null || (from != to && levelOf(game, from) > levelOf(game, to));
    }

    /** @return true when the Football League has its clubs (it is formed) */
    public static boolean footballLeagueFormed(SaveGame game) {
        League fl = footballLeague(game);
        return fl != null && fl.getLeagueClubs() != null && !fl.getLeagueClubs().isEmpty();
    }

    // ------------------------------------------------------------------------------------------ the one-league rule

    /**
     * The one-league rule: the club leaves every other league of the game (its current league pointer with it), then
     * is listed in {@code league} once and plays in it.
     */
    public static void join(SaveGame game, League league, Club club) {
        if (league == null || club == null || club.getId() == null) {
            return;
        }
        League before = club.getCurrentLeague();
        boolean up = before != null && before != league && levelOf(game, league) < levelOf(game, before);
        leaveOthers(game, league, club);
        if (up) {
            com.rndmodgames.futtoboru.engine.career.Honours.promoted(game, club); // CAREER-10: its secretary's honour
        }
        if (league.getLeagueClubs() == null) {
            league.setLeagueClubs(new ArrayList<>());
        }
        if (!lists(league, club)) {
            league.getLeagueClubs().add(club);
            // FIX-SOAK-LINFIELD (D31): a club's record (P, W, D, L, goals, points) is its row in its league's table;
            // a club that moves to another league starts a fresh row there. Linfield, taken from the Alliance by the
            // Irish League's founding on 14 March 1890, brought its 15 Alliance games into a 14-game league.
            resetTableRow(club);
        }
        club.setCurrentLeague(league);
    }

    /** FIX-SOAK-LINFIELD: the club's league-table record back to zero (a new row in a new league). */
    static void resetTableRow(Club club) {
        club.setMatchesPlayed(0);
        club.setMatchesWon(0);
        club.setMatchesDrawn(0);
        club.setMatchesLost(0);
        club.setGoalsScored(0);
        club.setGoalsConceded(0);
        club.setPoints(0);
    }

    /**
     * The part of {@link #join} a league being founded uses before it is in the game (its clubs are listed by the
     * founding): the club leaves every league of the game other than {@code league}.
     */
    public static void leaveOthers(SaveGame game, League league, Club club) {
        if (club == null || club.getId() == null) {
            return;
        }
        for (League other : all(game)) {
            if (other != league) {
                leave(other, club);
            }
        }
    }

    /** The club leaves the league (and stops playing in it). @return true when it was listed */
    public static boolean leave(League league, Club club) {
        if (league == null || club == null || club.getId() == null || league.getLeagueClubs() == null) {
            return false;
        }
        Long id = club.getId();
        boolean removed = league.getLeagueClubs().removeIf(c -> c != null && id.equals(c.getId()));
        if (club.getCurrentLeague() == league) {
            club.setCurrentLeague(null);
        }
        return removed;
    }

    /** @return the clubs listed by more than one league of the game (empty when the one-league rule holds) */
    public static List<Club> inTwoLeagues(SaveGame game) {
        List<Club> out = new ArrayList<>();
        List<Long> seen = new ArrayList<>();
        for (League l : all(game)) {
            if (l.getLeagueClubs() == null) {
                continue;
            }
            List<Long> here = new ArrayList<>();
            for (Club c : l.getLeagueClubs()) {
                if (c == null || c.getId() == null || here.contains(c.getId())) {
                    continue;
                }
                here.add(c.getId());
                if (seen.contains(c.getId())) {
                    out.add(c);
                } else {
                    seen.add(c.getId());
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------ competitions

    /** @return the game's competition record of the league (by data id, else by name), or null */
    public static Competition competitionOf(SaveGame game, League league) {
        if (game == null || league == null || game.getAllLeagues() == null) {
            return null;
        }
        String dataId = league.getDataId();
        for (Competition c : game.getAllLeagues()) {
            if (c != null && dataId != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        for (Competition c : game.getAllLeagues()) {
            if (c != null && league.getName() != null && league.getName().equals(c.getName())) {
                return c;
            }
        }
        return null;
    }

    /** @return the id league matches of this league carry ({@code Match.competitionId}), or null without a record */
    public static Long competitionIdOf(SaveGame game, League league) {
        Competition c = competitionOf(game, league);
        return c != null ? c.getId() : null;
    }

    /**
     * @return the league whose matches carry this competition id; null for none. A league match saved before
     *         ALL-01a has no competition id: it is the Football League's ({@link #footballLeague}).
     */
    public static League ofMatchCompetition(SaveGame game, Long competitionId) {
        if (competitionId == null) {
            return footballLeague(game);
        }
        for (League l : all(game)) {
            if (competitionId.equals(competitionIdOf(game, l)) || competitionId.equals(l.getId())) {
                return l;
            }
        }
        return null;
    }

    /**
     * Whose letters a league's season sends to the player: the league the player's club plays in; a club in no
     * league follows the Football League (as before a second league existed).
     */
    public static boolean isPlayersLeague(SaveGame game, League league) {
        if (league == null) {
            return false;
        }
        Club own = game != null ? game.getCurrentClub() : null;
        League ownLeague = of(game, own);
        return ownLeague != null ? ownLeague == league : isFootballLeague(game, league);
    }

    // ------------------------------------------------------------------------------------------ prizes

    /**
     * ALL-01c: the champions' honour besides money ({@code honour}: "flag" for the Alliance's blue silk flag), from
     * the competition record, else the league's rule file; null when none.
     */
    public static String honourOf(GameData data, String dataId) {
        if (dataId == null) {
            return null;
        }
        DataRecord record = data != null ? data.get(GameData.COMPETITION, dataId) : null;
        if (record != null) {
            return record.str("honour");
        }
        return RuleFile.text(RuleFile.of(dataId), "honour");
    }

    /** A league's season prizes: the champion's and the runner-up's money. */
    public record Prizes(BigDecimal champion, BigDecimal runnerUp) {
    }

    /**
     * The league's prizes from its competition record ({@code championPrize}, {@code runnerUpPrize}, optional), else
     * the given fallbacks (the Football League's historical estimate).
     */
    public static Prizes prizesOf(GameData data, String dataId, BigDecimal champion, BigDecimal runnerUp) {
        DataRecord record = data != null && dataId != null ? data.get(GameData.COMPETITION, dataId) : null;
        BigDecimal c = record != null && record.has("championPrize") ? record.decimal("championPrize") : null;
        BigDecimal r = record != null && record.has("runnerUpPrize") ? record.decimal("runnerUpPrize") : null;
        if (record == null && dataId != null) { // ALL-01c: a league founded in play reads its rule file
            com.badlogic.gdx.utils.JsonValue file = RuleFile.of(dataId);
            c = RuleFile.decimal(file, "championPrize");
            r = RuleFile.decimal(file, "runnerUpPrize");
        }
        return new Prizes(c != null ? c : champion, r != null ? r : runnerUp);
    }
}

package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.engine.country.CountryContext;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ALL-01a: the game's leagues by their stable data id, and the one-league rule. The world may hold more than one
 * league (the Football Alliance from 1889) and more than one pyramid (C2-05a, D73: {@code pyramids.json}); a question
 * that means "in the Football League" asks by pyramid ({@link #inPyramid}, {@link #topOf}, {@link #levelOf}), never
 * "in any league", and a club joins a league only through {@link #join}, which takes it out of any other league first:
 * a club is in at most one league at a time.
 * <p>
 * A league without a data id (a save made before ALL-01a, a test world) is matched to its competition by name; when no
 * league of the game declares the Football League, the main authority's first league is its top ({@link #topOf}, old
 * saves, D15 rules).
 */
public final class Leagues {

    /**
     * DC-06w2 (D80): the legacy pyramid's first top division (the Football League's competition data id; a data id
     * only: era scope, lookups by id), read from the data ({@link #legacyPyramid}).
     */
    public static String legacyTop() {
        return Pyramids.topOfCountryWithoutLoading(CountryContext.LEGACY_COUNTRY);
    }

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

    /**
     * FIX-ARGREV-07 (D31): the name the league's table goes by on the game's day: in a split year the tournament it is
     * playing ({@link SplitYear#playingName}: the Metropolitano, then the Nacional), else the league's own name.
     */
    public static String shownName(SaveGame game, League league) {
        if (league == null) {
            return null;
        }
        String playing = SplitYear.playingName(game, league,
                game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
        return playing != null ? playing : league.getName();
    }

    /** FIX-ARGREV-07: the page title of a league: "Metropolitano (Argentine Primera Division)" in a split year */
    public static String shownTitle(SaveGame game, League league) {
        String shown = shownName(game, league);
        if (shown == null || league.getName() == null || shown.equals(league.getName())) {
            return shown;
        }
        return com.rndmodgames.localization.LanguageModLoader.format("split_league_title", shown, league.getName());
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

    // ------------------------------------------------------------------------------------------ calendars (C2-15)

    /**
     * C2-15 (D73, COMPETITIONS_V2 section 3; DC-03a): the country (data id) whose season and engagement calendars a
     * league runs on: its own calendar country (Scotland, Argentina; {@link League#getCountryDataId()}), else the
     * league's country ({@link CountryContext#of(League)}: England's for an English league, Testland's for a test
     * world). A country with no calendar of its own follows the data's default calendar
     * ({@code CalendarRules.forSeason}), so the answer is never the career's: England and Argentina keep their own
     * seasons in one career. The legacy country for no league.
     */
    public static String calendarCountry(League league) {
        if (league == null) {
            return CountryContext.LEGACY_COUNTRY;
        }
        return league.calendarKey() != null ? league.calendarKey() : CountryContext.of(league); // ARG67-04: a body's own
    }

    // ------------------------------------------------------------------------------------------ pyramids (C2-05a)

    /**
     * C2-05a (D73), DC-06w2 (D80): the one resolver of the legacy pyramid, the pyramid ({@code pyramids.json}) of
     * {@link CountryContext#LEGACY_COUNTRY} (England's Football League): the pyramid a league with no data id belongs
     * to (a save made before ALL-01a, a test world held one league: England's). Never builds the database.
     */
    public static String legacyPyramid() {
        return Pyramids.ofCountryWithoutLoading(CountryContext.LEGACY_COUNTRY);
    }

    /**
     * C2-05a: the top division of a pyramid in the game: the league that declares one of its level-1 divisions, else
     * (the legacy pyramid only) the first league when that one declares no id (an old save or a test world); null
     * before it is founded.
     */
    public static League topOf(SaveGame game, String pyramidId) {
        for (String top : Pyramids.tops(pyramidId)) {
            League l = byDataId(game, top);
            if (l != null) {
                return l;
            }
        }
        if (pyramidId == null || !pyramidId.equals(legacyPyramid())) {
            return null;
        }
        List<League> leagues = all(game);
        return !leagues.isEmpty() && declaredIdOf(game, leagues.get(0)) == null ? leagues.get(0) : null;
    }

    /** C2-05a: true when the league is the top division of the pyramid ({@link #topOf}) */
    public static boolean isTopOf(SaveGame game, League league, String pyramidId) {
        return league != null && league == topOf(game, pyramidId);
    }

    /** C2-05a: true when the pyramid's top division has its clubs (it is formed) */
    public static boolean formed(SaveGame game, String pyramidId) {
        League top = topOf(game, pyramidId);
        return top != null && top.getLeagueClubs() != null && !top.getLeagueClubs().isEmpty();
    }

    /**
     * C2-05a: the id of the pyramid the league is a division of: its own {@link League#getPyramidId}, else the
     * pyramid that lists its data id, else (a league with no data id that is the legacy pyramid's top) that one; null
     * for a league outside every pyramid (the Alliance, the Scottish League).
     */
    public static String pyramidOf(SaveGame game, League league) {
        if (league == null) {
            return null;
        }
        if (league.getPyramidId() != null) {
            return league.getPyramidId();
        }
        String id = declaredIdOf(game, league);
        if (id != null) {
            return Pyramids.ofDivision(id);
        }
        return league == topOf(game, legacyPyramid()) ? legacyPyramid() : null;
    }

    /** C2-05a: the pyramid's id for a league created with this data id (stored as {@link League#getPyramidId}) */
    public static String pyramidOfDivision(String dataId) {
        return Pyramids.ofDivision(dataId);
    }

    /** C2-05a: the level a division's data id has in its pyramid (1 = top), or null outside every pyramid */
    public static Integer pyramidLevel(String dataId) {
        return Pyramids.levelOf(Pyramids.ofDivision(dataId), dataId);
    }

    /** C2-05a: every league of the game with no stored pyramid gets the one its data id says (an older save). */
    public static void fillPyramids(SaveGame game) {
        for (League l : all(game)) {
            if (l.getPyramidId() == null) {
                l.setPyramidId(pyramidOf(game, l));
            }
        }
    }

    /** C2-05a: true when the club plays in a division of the pyramid (any level) */
    public static boolean inPyramid(SaveGame game, Club club, String pyramidId) {
        return pyramidId != null && pyramidId.equals(pyramidOf(game, of(game, club)));
    }

    /**
     * C2-05a (F3): the league's level in its own pyramid (the top 1, England's Second Division 2, the Third Division
     * sections 3); a league outside every pyramid keeps its own level (the Alliance 2 until the Second Division forms,
     * then 3; the Scottish League 1), else the level its data id has in a pyramid (an old save), else 2.
     */
    public static int levelOf(SaveGame game, League league) {
        if (league == null) {
            return 1;
        }
        String pyramid = pyramidOf(game, league);
        if (pyramid != null) {
            if (league == topOf(game, pyramid)) {
                return 1;
            }
            Integer level = Pyramids.levelOf(pyramid, declaredIdOf(game, league));
            if (level != null) {
                return level;
            }
        }
        if (league.getLevel() != null) {
            return league.getLevel();
        }
        Integer data = pyramidLevel(dataIdOf(game, league)); // FIX-DIV3: a save made before levels came from data
        return data != null ? data : 2;
    }

    /**
     * ARG67-04b: the level to compare clubs of different pyramids by: the plain {@link #levelOf} for a national league,
     * and for a regional league its level plus the national levels it ranks below ({@link Pyramids#levelsAbove}), so a
     * regional champion sits below the national bottom division. Per-pyramid uses (fixtures, moves) keep levelOf.
     */
    public static int effectiveLevelOf(SaveGame game, League league) {
        int level = levelOf(game, league);
        return league == null ? level : level + Pyramids.levelsAbove(pyramidOf(game, league));
    }

    /**
     * C2-05a (F4): may a club playing in {@code from} (null: in no league) apply to {@code to}? Only from a lower
     * level of the same pyramid, or from a league its pyramid names as a feeder (the Alliance), or from none; never
     * across pyramids (an Argentine club does not outrank an English one). Two leagues outside every pyramid (a test
     * world) compare their own levels.
     */
    public static boolean mayApplyFrom(SaveGame game, League from, League to) {
        if (from == null) {
            return true;
        }
        if (from == to) {
            return false;
        }
        String target = pyramidOf(game, to);
        String own = pyramidOf(game, from);
        boolean comparable = target == null ? own == null
                : target.equals(own) || (own == null && Pyramids.isFeeder(target, declaredIdOf(game, from)));
        return comparable && levelOf(game, from) > levelOf(game, to);
    }

    // ------------------------------------------------------------------------------------------ membership (C2-05b)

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

    /**
     * ALL-01e: the league the club plays in when it is not its pyramid's top division of {@code pyramidId} (the
     * Alliance, the Second Division), or null for a club of that top division or a club in no league.
     */
    public static League otherLeagueOf(SaveGame game, Club club, String pyramidId) {
        League l = of(game, club);
        return l != null && !isTopOf(game, l, pyramidId) ? l : null;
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
                leave(game, other, club);
            }
        }
    }

    /** The club leaves the league (and stops playing in it). @return true when it was listed */
    public static boolean leave(League league, Club club) {
        return leave(null, league, club);
    }

    /**
     * The one leave path (FIX-SECTION-VOTE, FIX-L1892, D31): the club comes off the league's list and, when it was
     * listed or still sits in one of the league's unfinished seasons (the old league drew up its next season before
     * the club was elected away), {@link #expunge}s it. {@code game} (may be null) lets the expunge reach opponents
     * that are no longer the league's members.
     */
    public static boolean leave(SaveGame game, League league, Club club) {
        if (league == null || club == null || club.getId() == null || league.getLeagueClubs() == null) {
            return false;
        }
        Long id = club.getId();
        boolean removed = league.getLeagueClubs().removeIf(c -> c != null && id.equals(c.getId()));
        if (club.getCurrentLeague() == league) {
            club.setCurrentLeague(null);
        }
        if (removed || seatedInUnfinished(league, id)) {
            expunge(game, league, club);
        }
        return removed;
    }

    static int expunge(League league, Club club) {
        return expunge(null, league, club);
    }

    /**
     * FIX-SECTION-VOTE (D31): a club that leaves a league takes its unplayed fixtures in it along (they are expunged
     * from both sides' lists: a league match against one of the league's clubs, or any fixture of one of the league's
     * unfinished seasons, FIX-L1892) and leaves the league's unfinished seasons (participants and sections), so the
     * tables and the season's completion count the same clubs and no orphan fixture is left to play. A season the
     * club has already played in keeps it seated (its record stands, FIX-L1892). AI and player clubs alike.
     */
    static int expunge(SaveGame game, League league, Club club) {
        int gone = 0;
        Long id = club.getId();
        java.util.Set<Long> unfinished = new java.util.HashSet<>();
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getId() != null && e.getFinalStandings().isEmpty()) {
                    unfinished.add(e.getId());
                }
            }
        }
        if (club.getScheduledMatches() != null) {
            for (Match m : new ArrayList<>(club.getScheduledMatches())) {
                if (m == null || Boolean.TRUE.equals(m.getIsPlayed())) {
                    continue;
                }
                Long otherId = id.equals(m.getHomeClubId()) ? m.getAwayClubId()
                        : id.equals(m.getAwayClubId()) ? m.getHomeClubId() : null;
                Club other = memberById(league, otherId);
                boolean ofLeague = other != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH;
                boolean ofSeason = m.getCompetitionEditionId() != null && unfinished.contains(m.getCompetitionEditionId());
                if (!ofLeague && !ofSeason) {
                    continue; // not a fixture of this league (the club's other league, or a stale entry)
                }
                if (other == null && game != null && otherId != null) {
                    other = game.getClubById(otherId);
                }
                club.getScheduledMatches().remove(m);
                if (other != null && other.getScheduledMatches() != null) {
                    other.getScheduledMatches().remove(m);
                }
                gone++;
            }
        }
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e == null || !e.getFinalStandings().isEmpty() || playedIn(club, e)) {
                    continue;
                }
                if (e.getParticipantClubsIds() != null && e.getParticipantClubsIds().remove(id)) {
                    e.setParticipantClubs(e.getParticipantClubsIds().size());
                }
                for (com.rndmodgames.futtoboru.data.CupSection s : e.getSections()) {
                    if (s != null && s.getClubIds() != null) {
                        s.getClubIds().remove(id);
                    }
                }
            }
        }
        return gone;
    }

    /** FIX-L1892: the club still sits in one of the league's unfinished seasons */
    private static boolean seatedInUnfinished(League league, Long id) {
        if (league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getFinalStandings().isEmpty() && e.getParticipantClubsIds() != null
                        && e.getParticipantClubsIds().contains(id)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** FIX-L1892: the club has played a match of this season (its record there stands) */
    private static boolean playedIn(Club club, CompetitionEdition e) {
        if (e.getId() == null) {
            return false;
        }
        for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
            if (list != null) {
                for (Match m : list) {
                    if (m != null && e.getId().equals(m.getCompetitionEditionId()) && Boolean.TRUE.equals(m.getIsPlayed())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static Club memberById(League league, Long id) {
        if (id == null || league.getLeagueClubs() == null) {
            return null;
        }
        for (Club c : league.getLeagueClubs()) {
            if (c != null && id.equals(c.getId())) {
                return c;
            }
        }
        return null;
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
     *         ALL-01a has no competition id: it is the Football League's ({@link #topOf} of {@link #legacyPyramid}).
     */
    public static League ofMatchCompetition(SaveGame game, Long competitionId) {
        if (competitionId == null) {
            return topOf(game, legacyPyramid());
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
        return ownLeague != null ? ownLeague == league : isTopOf(game, league, legacyPyramid());
    }

    /**
     * ARG67R-10: whether a league's season is news for the player: his own league, any league when his club plays in
     * none, and a league of the same governing body as his own (the Second Division's table for a First Division club).
     * A club of another body's league (Talleres of the Liga Cordobesa, the AFA's Primera) gets no letter of it.
     */
    public static boolean isNewsFor(SaveGame game, League league) {
        if (isPlayersLeague(game, league)) {
            return true;
        }
        Club own = game != null ? game.getCurrentClub() : null;
        League ownLeague = of(game, own);
        if (ownLeague == null) {
            return true;
        }
        GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData();
        DataRecord mine = data == null ? null : data.get(GameData.COMPETITION, dataIdOf(game, ownLeague));
        DataRecord theirs = data == null ? null : data.get(GameData.COMPETITION, dataIdOf(game, league));
        String ownBody = mine == null ? null : mine.str("authority", null);
        String theirBody = theirs == null ? null : theirs.str("authority", null);
        return ownBody == null || theirBody == null || ownBody.equals(theirBody); // no body recorded: keep the letter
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

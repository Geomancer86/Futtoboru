package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892d (and the Alliance part of LG-1892e): the Football League's Second Division, formed by the game's own vote
 * (D-1 A', docs/design/LEAGUE_1892.md §3-4). When the League's annual meeting has held its second ballot
 * ({@link ReElectionManager}, the era's {@code league.secondDivisionClubs} &gt; 0), the Second Division becomes a second
 * league of the main authority (data id {@link #dataId}, level 2, its rule file {@code rules/football-league-second.json}
 * until LG-1892a brings the record into core). Its members are ballot two's winners, then, for any chair still
 * empty, the failed First Division members that no ballot took (never out without a vote: design §5). Every member
 * joins through {@link Leagues#join} (the one-league rule: it leaves the Alliance). Fewer than {@code minimumClubs} (8,
 * placeholder): no Second Division this year, a letter, and the next meeting tries again. Its 1892-93 season, table and
 * fixtures are made at once, on its own edition's dates. Its bottom clubs seek re-election at its own meeting
 * ({@code league.secondDivisionReElection}, else the rule file's 4, placeholder). The test matches between the
 * divisions are LG-1892f (hook: until then the Second's bottom clubs seek re-election
 * at its own meeting and the First's as before).
 * <p>
 * The Alliance after the meeting: fewer than {@code allianceMinimumClubs} (6, placeholder) left, it lapses with a
 * letter ("absorbed by the League's Second Division"), its leftovers play friendlies and the cup and may apply next
 * spring; else it goes on as the third level and holds its own meeting (ALL-01c). The same path for every club, the
 * player's and the AI's (D31): the player's club elected to the Second plays there and gets the letters.
 * <p>
 * C2-09 (D73): an adapter over {@link PyramidSeason}'s vote kinds read from {@code pyramids.json}: the level record's
 * {@code formedBy: vote} (its minimum), the level-2 exit's {@code election} (ballot two's winners, then
 * {@code fillFrom: reElection}) and the pyramid's {@code lapses} entry for the Alliance; the rule file's values are the
 * fallback.
 */
public final class SecondDivision {

    /** The Second Division's data id (design §4); DC-06w2 (D80): the legacy pyramid's first level-2 division. */
    public static String dataId() {
        return Pyramids.firstAt(Leagues.legacyPyramid(), 2);
    }

    /** The era parameter of the Second Division's re-election places (D30: default the rule file's 4). */
    public static final String REELECTION = "league.secondDivisionReElection";

    public static final String MSG_FORMED = "SECOND_DIVISION_FORMED";
    public static final String MSG_WAITS = "SECOND_DIVISION_WAITS";
    public static final String MSG_ALLIANCE_LAPSED = "ALLIANCE_ABSORBED";

    /** Fallbacks when the rule file says nothing (D30: placeholders). */
    static final int MIN_CLUBS = 8;
    static final int ALLIANCE_MIN_CLUBS = 6;
    static final String NAME = "Football League Second Division";

    private SecondDivision() {
    }

    /** @return the Second Division of the game, or null before it is formed */
    public static League of(SaveGame game) {
        return Leagues.byDataId(game, dataId());
    }

    /** @return the era's {@code league.secondDivisionReElection} on a day, or null when it says nothing */
    public static Integer reElectionPlaces(LocalDate day) {
        if (day == null) {
            return null;
        }
        EraProfile.Resolved era = EraRules.at(day, Leagues.legacyTop());
        return era.has(REELECTION) ? Math.max(0, era.getInt(REELECTION)) : null;
    }

    static int minimumClubs() {
        // C2-09: the level record's `formedBy: vote` minimum wins; else the rule file's; else 8
        return PyramidSeason.minimumClubs(Pyramids.formation(dataId()),
                RuleFile.integer(RuleFile.of(dataId()), "minimumClubs"), MIN_CLUBS);
    }

    static int allianceMinimumClubs() {
        return allianceMinimumClubs(Integer.MAX_VALUE);
    }

    /** C2-09: the pyramid's `lapses` entry for the Alliance in this season wins; else the rule file's; else 6. */
    static int allianceMinimumClubs(int year) {
        return PyramidSeason.lapseMinimum(Pyramids.lapse(FoundingRule.ALLIANCE, year),
                RuleFile.integer(RuleFile.of(dataId()), "allianceMinimumClubs"), ALLIANCE_MIN_CLUBS);
    }

    /** C2-09: the {@code election} that fills the Second Division's chairs in the season starting in year, or null. */
    static PyramidSeason.Mechanism election(int year) {
        String pyramid = Leagues.pyramidOfDivision(dataId());
        Integer level = Pyramids.levelOf(pyramid, dataId());
        PyramidSeason.Link link = level != null ? PyramidSeason.exitLink(pyramid, level, year, "election") : null;
        return link != null ? link.exit("election") : null;
    }

    private static String name() {
        JsonValue file = RuleFile.of(dataId());
        String n = RuleFile.text(file, "name");
        return n != null ? n : NAME;
    }

    private static int level() {
        return level(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(),
                RuleFile.integer(RuleFile.of(dataId()), "level"));
    }

    /** GD-PACK2: the competition record's own {@code level} wins; else the rule file's; else 2. */
    public static int level(com.rndmodgames.futtoboru.system.data.GameData data, Integer fromRule) {
        Integer d = data == null ? null : data.competitionLevel(dataId());
        if (d != null) {
            return d;
        }
        return fromRule != null ? fromRule : 2;
    }

    /**
     * The members the meeting gives the Second Division: ballot two's winners, then failed First Division members no
     * ballot took (table order, worst last), up to the chairs; only clubs of the game that are not in the League now.
     */
    static List<Long> members(SaveGame game, League fl, CompetitionEdition season) {
        ReElection vote = season != null ? season.getReElection() : null;
        if (vote == null || !vote.hasSecondBallot()) {
            return new ArrayList<>();
        }
        int chairs = vote.getSecondPlaces() != null ? vote.getSecondPlaces() : 0;
        List<Long> failed = new ArrayList<>();
        for (LeagueStandingRow row : season.getFinalStandings()) { // table order when the table is kept
            if (row != null && vote.getRetiringIds().contains(row.getClubId())) {
                failed.add(row.getClubId());
            }
        }
        for (Long id : vote.getRetiringIds()) {
            if (!failed.contains(id)) {
                failed.add(id);
            }
        }
        failed.removeIf(id -> vote.getElectedIds().contains(id)); // ballot one kept them in the First
        int year = season.getStartDate() != null ? season.getStartDate().getYear() + 1 : Integer.MAX_VALUE;
        // C2-09: the pyramid's `election` (ballot two's winners, then fillFrom reElection), the generic step
        return PyramidSeason.electionMembers(election(year), vote.getSecondElectedIds(), failed, chairs, id -> {
            Club c = game.getClubById(id);
            return c != null && !Leagues.lists(fl, c);
        });
    }

    /**
     * The hook {@link ReElectionManager} calls once the meeting has held both ballots and moved ballot one's clubs.
     *
     * @return the Second Division, or null when it waits a year (too few clubs) or no second ballot was held
     */
    public static League form(Futtoboru app, League fl, CompetitionEdition season, LocalDateTime now) {
        SaveGame game = app != null ? app.getCurrentGame() : null;
        if (game == null || fl == null || season == null || now == null || game.getMainAuthority() == null) {
            return null;
        }
        League existing = of(game);
        if (existing != null) {
            return existing;
        }
        MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
        List<Long> members = members(game, fl, season);
        int year = now.getYear();
        if (!PyramidSeason.forms(members.size(), minimumClubs())) { // C2-09: formedBy vote
            Log.info(Log.ENGINE_AUTHORITY, "SecondDivision", "Only " + members.size() + " clubs: no Second Division in "
                    + Season.label(year));
            if (messages != null) {
                messages.deliverMessage(message(MSG_WAITS, MessagePriority.NORMAL,
                        LanguageModLoader.format("second_division_waits_title", year),
                        LanguageModLoader.format("second_division_waits_text", members.size(), minimumClubs())));
            }
            return null;
        }
        League second = create(app, game, fl, members, year);
        Club own = game.getCurrentClub();
        League alliance = Leagues.byDataId(game, FoundingRule.ALLIANCE);
        boolean lapsed = alliance != null && !alliance.isLapsed() ? afterTheMeeting(game, alliance, second, year) : false;
        if (messages != null) {
            formedLetter(game, messages, second, members, own);
            if (lapsed) {
                lapsedLetter(game, messages, alliance, own);
            }
        }
        return second;
    }

    /** The league, its competition record, its first season and fixtures; the members join it. */
    static League create(Futtoboru app, SaveGame game, League fl, List<Long> members, int year) {
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setName(name());
        league.setDataId(dataId());
        league.setPyramidId(Leagues.pyramidOfDivision(dataId())); // C2-05a
        league.setLevel(level());
        // C2-06: its own dated `table` block, else the League's rules
        league.setRules(com.rndmodgames.futtoboru.engine.era.TableRules.leagueRules(
                com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.leagueMonthsStart(year), dataId(),
                fl.getRules() != null ? fl.getRules() : CompetitionRules.createHistoricalRules()));
        league.setLeagueClubs(new ArrayList<>());
        league.setCountry(fl.getCountry());
        if (Leagues.competitionOf(game, league) == null) {
            Competition record = new Competition();
            record.setId(game.getIdAllocator().nextId());
            record.setName(league.getName());
            record.setDataId(dataId());
            record.setCompetitionType(Competition.COMPETITION_LEAGUE);
            record.setCountryId(league.getCountry() != null ? league.getCountry().getId() : null); // DC-02
            game.getAllLeagues().add(record);
        }
        CompetitionEdition first = new CompetitionEdition();
        first.setId(game.getIdAllocator().nextId());
        first.setName(league.getName() + " " + Season.label(year));
        first.setStartDate(AuthorityManager.nextSeasonStart(year));
        first.setEndDate(SeasonCalendar.forSeason(year).leagueEnd());
        league.getEditions().add(first);
        game.getMainAuthority().getLeagues().add(league);
        for (Long id : members) {
            Club c = game.getClubById(id);
            if (c != null) {
                Leagues.join(game, league, c); // the one-league rule: it leaves the Alliance
                first.getParticipantClubsIds().add(id);
                if (app != null && game.getGameDate() != null) { // FIX-FULLSEASON (D31): formed after the rollover
                    com.rndmodgames.futtoboru.engine.contracts.ContractManager.topUpJoiningClub(game, c,
                            game.getGameDate().toLocalDate(), app.random().fork("second-division:join:" + year));
                }
            }
        }
        first.setParticipantClubs(first.getParticipantClubsIds().size());
        new LeagueFixtureGenerator(app).generateLeagueFixtures(league, first.getStartDate(), first.getEndDate());
        Log.info(Log.ENGINE_AUTHORITY, "SecondDivision", league.getName() + " formed with " + members.size()
                + " clubs; " + first.getName() + " opens " + first.getStartDate().toLocalDate());
        return league;
    }

    /**
     * LG-1892e: the Alliance after the meeting. Fewer than {@link #allianceMinimumClubs} left: it lapses (its clubs
     * leave it, its pending meeting is not held). Else it is the third level and meets as every year.
     *
     * @return true when it lapsed
     */
    static boolean afterTheMeeting(SaveGame game, League alliance, League second, int year) {
        int left = alliance.getLeagueClubs() != null ? alliance.getLeagueClubs().size() : 0;
        if (!PyramidSeason.lapses(left, allianceMinimumClubs(year))) { // C2-09: the pyramid's `lapses`
            alliance.setLevel(Leagues.levelOf(game, second) + 1);
            Log.info(Log.ENGINE_AUTHORITY, "SecondDivision", alliance.getName() + " goes on with " + left
                    + " clubs at level " + alliance.getLevel());
            return false;
        }
        lapse(game, alliance, year);
        return true;
    }

    /** The league lapses: every club leaves it (friendlies and the cup), no meeting, no more seasons. */
    public static void lapse(SaveGame game, League league, int year) {
        if (league.getLeagueClubs() != null) {
            for (Club c : new ArrayList<>(league.getLeagueClubs())) {
                Leagues.leave(league, c);
            }
            league.getLeagueClubs().clear();
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getReElection() != null && !e.getReElection().isHeld()) {
                e.getReElection().setHeld(true); // no meeting: nothing left to vote on
            }
        }
        league.setLapsedYear(year);
        Log.info(Log.ENGINE_AUTHORITY, "SecondDivision", league.getName() + " lapses in " + year);
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static void formedLetter(SaveGame game, MessageManager messages, League second, List<Long> members,
            Club own) {
        CompetitionEdition first = second.getEditions().get(0);
        StringBuilder text = new StringBuilder(LanguageModLoader.format("second_division_formed_text",
                second.getName(), members.size(), names(game, members), day(first.getStartDate())));
        boolean ownIn = own != null && members.contains(own.getId());
        if (ownIn) {
            text.append("\n\n").append(LanguageModLoader.format("second_division_formed_own", own.getName(),
                    second.getName(), first.getName()));
        }
        messages.deliverMessage(message(MSG_FORMED, ownIn ? MessagePriority.URGENT : MessagePriority.NORMAL,
                LanguageModLoader.format("second_division_formed_title", second.getName(),
                        first.getStartDate().getYear()), text.toString()));
    }

    private static void lapsedLetter(SaveGame game, MessageManager messages, League alliance, Club own) {
        boolean ownWasIn = own != null && own.getCurrentLeague() == null && Leagues.of(game, own) == null
                && wasMember(alliance, own);
        StringBuilder text = new StringBuilder(LanguageModLoader.format("second_division_alliance_absorbed_text",
                alliance.getName(), allianceMinimumClubs(alliance.getLapsedYear() != null ? alliance.getLapsedYear()
                        : Integer.MAX_VALUE)));
        if (ownWasIn) {
            text.append("\n\n").append(LanguageModLoader.format("second_division_alliance_absorbed_own", own.getName()));
        }
        messages.deliverMessage(message(MSG_ALLIANCE_LAPSED, ownWasIn ? MessagePriority.URGENT : MessagePriority.NORMAL,
                LanguageModLoader.format("second_division_alliance_absorbed_title", alliance.getName(),
                        alliance.getLapsedYear()), text.toString()));
    }

    /** @return true when the club played in the league's latest season */
    private static boolean wasMember(League league, Club club) {
        if (league.getEditions() == null || league.getEditions().isEmpty()) {
            return false;
        }
        CompetitionEdition last = league.getEditions().get(league.getEditions().size() - 1);
        return last != null && last.getParticipantClubsIds().contains(club.getId());
    }

    private static String names(SaveGame game, List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            Club c = game.getClubById(id);
            out.add(c != null ? c.getName() : String.valueOf(id));
        }
        return String.join(", ", out);
    }

    private static String day(LocalDateTime date) {
        return MessageManager.formatDay(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    private static Message message(String type, MessagePriority priority, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}

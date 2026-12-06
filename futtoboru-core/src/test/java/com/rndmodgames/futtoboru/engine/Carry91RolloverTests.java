package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.cup.CupEntry;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.EraSchedule;
import com.rndmodgames.futtoboru.engine.era.LeagueLevy;
import com.rndmodgames.futtoboru.engine.era.PenaltyVote;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * CARRY-91 (Season 4, gate G4): at the 1 May 1891 rollover a running career reads the season-1891-92 follow-on pack,
 * whether it started in 1888-89 or 1889-90 (1890-91 is a follow-on season, not a New Game start: a career is in
 * 1890-91 by carrying on): the season the rollover turns to is 1891, with 1891-92's calendar (League from 5 September
 * 1891), the League of 14 (the era's {@code league.topDivisionClubs}, filled by the game's own vote), wage bands,
 * economy and FA Cup format (32 proper, 22 exempt); the 1891 laws (penalty kick, referee on the field with linesmen,
 * goal nets) hold from 1891-92, unless a Living History vote put the kick off (VOTE-91); the League's September 1891
 * levy (RULE-91) charges every member of the carried career's League once.
 */
@Tag("slow") // 7-9 s, over the 2 s rule (PM at merge)
class Carry91RolloverTests extends BaseTest {

    static final LocalDate LAST_DAY = LocalDate.of(1891, 4, 30);
    static final LocalDate ROLLOVER = LocalDate.of(1891, 5, 1);
    static final LocalDate LEVY_DAY = LocalDate.of(1891, 9, 19);
    static final LocalDate AUTUMN = LocalDate.of(1891, 10, 1);

    @AfterEach
    void forgetGame() {
        EraRules.useGame(null);
    }

    @AfterAll
    static void restore() {
        EraRules.useGame(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static DatabaseLoader built(String startSeason) {
        DatabaseLoader.chooseStartSeason(startSeason);
        DatabaseLoader.resetDatabaseLoaderInstance();
        return DatabaseLoader.getInstance();
    }

    @Test
    void anEighteenEightyEightCareerTurnsToThePacksRules() {
        rulesTurnAtTheRollover(built(null), "1888-89");
    }

    @Test
    void aCareerCarriedFromEighteenEightyNineTurnsToThePacksRules() {
        rulesTurnAtTheRollover(built("1889-90"), "1889-90");
    }

    private static void rulesTurnAtTheRollover(DatabaseLoader db, String start) {
        assertEquals(start, db.getStartSeason(), "the database's start season");
        GameData data = db.getGameData();
        assertNotNull(data.get(GameData.SEASON, "1891-92"), start + ": the follow-on pack is loaded");
        // SCOT-PLAY-1 made 1890-91 a start season (the Scottish start); this career still carries into it
        assertNotEquals("1890-91", db.getStartSeason(), "1890-91 is reached by carrying on, not a New Game start");
        int before = ContractCalendar.seasonOf(LAST_DAY);
        int after = ContractCalendar.seasonOf(ROLLOVER);
        assertEquals(1890, before, "30 April 1891 is 1890-91");
        assertEquals(1891, after, "1 May 1891 is 1891-92");

        LocalDate opening = SeasonCalendar.forSeason(after).leagueOpening();
        assertEquals(LocalDate.of(1890, 9, 6), SeasonCalendar.forSeason(before).leagueOpening(),
                start + ": 1890-91 opened on 6 September");
        assertEquals(LocalDate.of(1891, 9, 5), opening, start + ": the pack's 1891-92 opening, 5 September 1891");

        assertEquals(12, EraRules.at(SeasonCalendar.forSeason(before).leagueOpening(), Leagues.FOOTBALL_LEAGUE)
                .getInt(ReElectionManager.TOP_DIVISION_CLUBS), start + ": a League of 12 in 1890-91");
        assertEquals(14, EraRules.at(opening, Leagues.FOOTBALL_LEAGUE).getInt(ReElectionManager.TOP_DIVISION_CLUBS),
                start + ": a League of 14 in 1891-92");

        assertEquals(100, ContractBand.shillings(leagueBand(db, after).getSeasonWageMax()),
                start + ": the pack's 1891-92 League top wage, shillings");
        assertEquals(6, ClubEconomy.forStanding(db.getEconomies(after), "league").getLeagueAdmissionPence(),
                start + ": the pack's 1891-92 League admission");

        CupFormat cup = data.cupFormat("fa-cup", "1891-92");
        assertNotNull(cup, start + ": the 1891-92 FA Cup format");
        assertEquals(32, cup.properClubs(), start + ": 32 clubs in the first round proper");
        assertEquals(22, cup.exemptCount(), start + ": 22 exempt");

        // the 1891 laws: not in 1890-91 (Historical), all in force for 1891-92
        assertFalse(EraRules.at(LAST_DAY).getBoolean("rules.penaltyKick"), start + ": no penalty kick in 1890-91");
        assertFalse(EraRules.refereeOnField(LAST_DAY), start + ": umpires and referee in 1890-91");
        assertFalse(EraRules.goalNets(LAST_DAY), start + ": no League nets in 1890-91");
        assertTrue(EraRules.at(opening).getBoolean("rules.penaltyKick"), start + ": the penalty kick from 1891-92");
        assertTrue(EraRules.refereeOnField(opening), start + ": referee on the field, umpires linesmen");
        assertTrue(EraRules.goalNets(opening), start + ": goal nets from 1891-92");
        assertEquals(1260, EraRules.leagueLevyDuePence(LEVY_DAY), start + ": the five-guinea levy on 19 September");
    }

    private static ContractBand leagueBand(DatabaseLoader db, int season) {
        return db.getContractBands(season).stream().filter(b -> ContractBand.LEAGUE.equals(b.getStanding()))
                .findFirst().orElseThrow();
    }

    private static SaveGame career(String club) {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = club;
        return PlayerBot.newGame(1888L, s).game();
    }

    /** New Game's 1889-90 start (START-89) as Preston: the world built for 1889-90, the career carried from there. */
    private static SaveGame career1889() {
        Futtoboru app = new Futtoboru(1889L);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1889-90".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1889-90 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals("1889-90", db.getStartSeason(), "the world is built for 1889-90");
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        SaveGame g = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("preston-north-end")).seed(1889L));
        // the League's script forms it a few days in: walk the career until it is there
        for (int day = 0; day < 120 && Leagues.topOf(g, Leagues.ENGLAND_FL) == null; day++) {
            for (com.rndmodgames.futtoboru.data.Message m : g.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            app.getGameEngine().continueGame();
        }
        return g;
    }

    /** RULE-91 in a carried career: every club of the career's own League pays five guineas once, on the day. */
    @Test
    void theSeptemberLevyChargesTheCarriedLeague() {
        SaveGame g = career1889();
        League fl = Leagues.topOf(g, Leagues.ENGLAND_FL);
        assertNotNull(fl, "the Football League formed by " + g.getGameDate());
        Club mine = g.getCurrentClub();
        assertTrue(fl.getLeagueClubs().stream().anyMatch(c -> c.getId().equals(mine.getId())), "Preston is a member");
        BigDecimal balance = mine.getClubBalance();
        g.setGameDate(LEVY_DAY.atTime(6, 0));
        assertEquals(0, LeagueLevy.daily(g, LEVY_DAY.minusDays(1)), "nothing the day before");
        assertEquals(fl.getLeagueClubs().size(), LeagueLevy.daily(g, LEVY_DAY), "every member levied");
        assertEquals(0, LeagueLevy.daily(g, LEVY_DAY.plusDays(1)), "once");
        assertEquals(0, balance.subtract(new BigDecimal("5.25")).compareTo(mine.getClubBalance()),
                "five guineas off the player's balance: " + balance + " -> " + mine.getClubBalance());
        long booked = mine.getExpensesHistory().stream().filter(e -> Shortlists.ONE_OFF.equals(e.getPeriodType())
                && e.getAdministrativeExpenses() != null
                && new BigDecimal("5.25").compareTo(e.getAdministrativeExpenses()) == 0).count();
        assertEquals(1, booked, "the levy is in the books once");
        for (Club c : fl.getLeagueClubs()) {
            Club own = g.getClubById(c.getId());
            assertTrue(own.getExpensesHistory().stream().map(ClubExpenses::getPeriodType)
                    .anyMatch(Shortlists.ONE_OFF::equals), own.getName() + " paid (D31)");
        }
    }

    /** VOTE-91: a Living History career whose June vote failed plays 1891-92 without the kick, but with the rest. */
    @Test
    void aFailedLivingVoteKeepsTheKickOutOfTheCarriedSeason() {
        built(null);
        SaveGame g = career("preston-north-end");
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        EraSchedule.schedule(g, PenaltyVote.EVENT, LocalDate.of(1892, 9, 1));
        EraRules.useGame(g);
        LocalDate opening = SeasonCalendar.forSeason(1891).leagueOpening();
        assertFalse(EraRules.at(opening).getBoolean("rules.penaltyKick"), "no kick in 1891-92 after a failed vote");
        assertFalse(EraRules.at(AUTUMN).getBoolean("rules.penaltyKick"), "nor in October");
        assertTrue(EraRules.penaltyKickDebated(AUTUMN), "the papers still cry for it");
        assertTrue(EraRules.at(LocalDate.of(1892, 10, 1)).getBoolean("rules.penaltyKick"), "law a year later");

        EraRules.useGame(null);
        assertTrue(EraRules.at(AUTUMN).getBoolean("rules.penaltyKick"), "a Historical career has it in 1891-92");
    }

    @Test
    void theRolloverOpensThe1891CupByThePacksFormat() {
        built("1889-90");
        EngineTestWorld world = new EngineTestWorld(application, 40);
        world.game.setGameDate(LocalDateTime.of(1890, 5, 1, 12, 0));
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        cup.competition.setDataId("fa-cup");
        cup.edition.setName("1890-91 Test Cup");
        cup.edition.setChampionsId(world.club(0).getId());
        LocalDate opens = SeasonCalendar.forSeason(1891).withCup("fa-cup").cupOpens();
        assertEquals(LocalDate.of(1891, 10, 3), opens, "the pack's first Saturday of October 1891");
        world.game.setGameDate(opens.atTime(4, 0));
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(2, cup.competition.getEditions().size(), "the 1891-92 cup opened at the rollover");
        CompetitionEdition next = cup.competition.getEditions().get(1);
        assertTrue(next.getName().contains("1891-92"), next.getName());
        CupFormat format = DatabaseLoader.getInstance().getGameData().cupFormat("fa-cup", "1891-92");
        CompetitionEdition last = cup.competition.getEditions().get(0);
        CupEntry.Entry pack = CupEntry.next(world.game, last, cup.matches,
                SeasonCalendar.forSeason(1891).withCup("fa-cup").earlyRoundsAfterFirstDraw(), format);
        assertEquals(pack.entrants(), next.getParticipantClubsIds(), "entered by the pack's format");
        assertEquals(pack.exempt(), next.getExemptClubsIds());
        assertEquals(pack.qualifyingRounds(), next.getQualifyingRounds());
        assertTrue(next.getQualifyingRounds() <= 4, "at most four qualifying rounds: " + next.getQualifyingRounds());
    }
}

package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * SCOT-PLAY-2 slices 1 and 4: the men's expenses of a strictly amateur Scottish club (a weekly line in the books at
 * the club's policy, the men's spirits, the pull of England) and the SFA's amateur rule in an English 1888 career, in
 * which the Scots enter on 30 April 1890 (DatabaseLoader.entersLater). English clubs pay nothing here.
 */
@Tag("slow") // D111: 29 s, over the 2 s of a per-merge test
class AmateurExpensesTests extends BaseTest {

    static final LocalDate OCT_1890 = LocalDate.of(1890, 10, 6);

    private SaveGame game;
    private Club english;
    private Club scot;
    private Club aiScot;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        english = game.getCurrentClub();
        scot = scottish("Test Thistle", 14);
        aiScot = scottish("Test Rovers", 14);
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(scot);
        clubs.add(aiScot);
        game.setAllClubs(clubs);
        game.setGameDate(OCT_1890.atTime(4, 0));
    }

    private Club scottish(String name, int men) {
        Club c = new Club(name);
        c.setId(game.getIdAllocator().nextId());
        c.setCountry(DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        c.setClubBalance(new BigDecimal("50"));
        for (int i = 0; i < men; i++) {
            Person person = new Person();
            person.setId(game.getIdAllocator().nextId());
            person.setName("Jock");
            person.setLastname(name + i);
            person.setCountry(c.getCountry());
            Player p = new Player();
            p.setId(game.getIdAllocator().nextId());
            p.setPerson(person);
            p.setPosition(i == 0 ? Position.GOALKEEPER : Position.HALF_BACK);
            c.getPlayers().add(p);
            PlayerContract pc = new PlayerContract(p.getId(), c.getId(), 12);
            pc.setSeason(1890);
            pc.setWeeklyWage(BigDecimal.ZERO);
            pc.setIsActive(true);
            c.addPlayerContract(pc);
        }
        return c;
    }

    /** the player runs the club (as a Scottish career would) */
    private void play(Club club) {
        game.getOwner().setCurrentClubId(club.getId());
    }

    @Test
    void theScotsEnterAnEnglishCareerUnderTheSfasAmateurRule() {
        assertTrue(Amateurism.strictCountry("scotland", LocalDate.of(1890, 4, 30)),
                "the Scots of an 1888 start come in amateur (they enter on 30 April 1890)");
        assertTrue(Amateurism.strict(game, scot, OCT_1890), "a Scottish club pays no wages in 1890");
        assertFalse(Amateurism.strictCountry("scotland", LocalDate.of(1893, 6, 1)), "until May 1893");
        assertFalse(Amateurism.strict(game, english, OCT_1890), "England is not touched");
        assertFalse(Amateurism.strictCountry("england", OCT_1890));
    }

    @Test
    void theLinePaysTheElevenAtThePolicyInThePlayingSeasonOnly() {
        play(scot);
        assertTrue(AmateurExpenses.applies(game, scot, OCT_1890));
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, scot), "strict until the secretary chooses");
        assertEquals(AmateurExpenses.MEN_PAID, AmateurExpenses.menPaid(scot), "the eleven who turn out");
        // 11 men x 1s = 11s = £0.55; 11 x 5s = 55s = £2.75 (placeholders)
        assertEquals(0, new BigDecimal("0.55").compareTo(AmateurExpenses.weekly(game, scot, OCT_1890)));
        AmateurExpenses.choose(game, scot, AmateurExpenses.GENEROUS);
        assertEquals(AmateurExpenses.GENEROUS, AmateurExpenses.policyOf(game, scot));
        assertEquals(0, new BigDecimal("2.75").compareTo(AmateurExpenses.weekly(game, scot, OCT_1890)));
        assertEquals(0, AmateurExpenses.weekly(game, scot, LocalDate.of(1891, 6, 15)).signum(), "no football, no pay");
        assertEquals(0, AmateurExpenses.weekly(game, scot, LocalDate.of(1893, 10, 2)).signum(),
                "professionals allowed: wages, not expenses");
        assertEquals(0, AmateurExpenses.weekly(game, english, OCT_1890).signum(), "an English club pays none here");
        assertFalse(AmateurExpenses.applies(game, english, OCT_1890));
    }

    @Test
    void theWeekIsBookedAsItsOwnLine() {
        play(scot);
        AmateurExpenses.choose(game, scot, AmateurExpenses.GENEROUS);
        ExpenseCalculator calc = new ExpenseCalculator(application);
        ClubExpenses week = calc.calculateWeeklyExpenses(scot, OCT_1890.atTime(4, 0));
        assertEquals(0, new BigDecimal("2.75").compareTo(week.getMenExpenses()), "the men's expenses line");
        BigDecimal withoutLine = week.getTotalExpenses().subtract(week.getMenExpenses());
        week.setMenExpenses(BigDecimal.ZERO);
        assertEquals(0, withoutLine.compareTo(week.calculateTotal()), "the line is part of the week's total");
        ClubExpenses englishWeek = calc.calculateWeeklyExpenses(english, OCT_1890.atTime(4, 0));
        assertEquals(0, englishWeek.getMenExpenses().signum(), "England's books are as they were");
    }

    @Test
    void aiScotsPayGenerouslyWhileTheyHaveTheMeans() {
        play(scot);
        aiScot.setClubBalance(new BigDecimal("500"));
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, aiScot), "outside any league: true travel");
        com.rndmodgames.futtoboru.data.League league = new com.rndmodgames.futtoboru.data.League();
        league.setId(game.getIdAllocator().nextId());
        league.setLeagueClubs(new ArrayList<>(List.of(aiScot)));
        aiScot.setCurrentLeague(league);
        assertTrue(Amateurism.strict(game, aiScot, OCT_1890), "a league club is still under the SFA");
        assertEquals(AmateurExpenses.GENEROUS, AmateurExpenses.policyOf(game, aiScot), "a league club in funds (D31)");
        aiScot.setClubBalance(new BigDecimal("20"));
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, aiScot), "a poor club keeps to travel");
        AmateurExpenses.choose(game, aiScot, AmateurExpenses.GENEROUS); // a stored choice is the human's only
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, aiScot), "the AI decides by its means");
    }

    @Test
    void theMenFeelThePolicyAndSoDoesEngland() {
        play(scot);
        Player p = scot.getPlayers().get(3);
        double before = Spirits.of(p);
        AmateurExpenses.afterBooking(game, scot, AmateurExpenses.weekly(game, scot, OCT_1890));
        assertTrue(Spirits.of(p) < before, "true travel only: the men grumble");
        assertTrue(AmateurExpenses.fearShift(game, scot, OCT_1890) < 0, "and England tempts them more");
        AmateurExpenses.choose(game, scot, AmateurExpenses.GENEROUS);
        double strict = Spirits.of(p);
        AmateurExpenses.afterBooking(game, scot, AmateurExpenses.weekly(game, scot, OCT_1890));
        assertTrue(Spirits.of(p) > strict, "lost time paid: the men are content");
        assertTrue(AmateurExpenses.fearShift(game, scot, OCT_1890) > 0, "and refuse England more often");
        assertEquals(0.0, AmateurExpenses.fearShift(game, english, OCT_1890), "nothing for an English club");
        double englishSpirits = Spirits.of(english.getPlayers().get(0));
        AmateurExpenses.afterBooking(game, english, BigDecimal.ZERO);
        assertEquals(englishSpirits, Spirits.of(english.getPlayers().get(0)), "no line, no effect");
    }

    @Test
    void theChoiceIsSavedAndAnOldSaveLoads() throws IOException {
        AmateurExpenses.choose(game, scot, AmateurExpenses.GENEROUS);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "SCOT-PLAY-2", OCT_1890.atTime(4, 0)));
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(AmateurExpenses.GENEROUS, back.getGame().getExpensesPolicies().get(String.valueOf(scot.getId())));
        String old;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("saves/v1_1888-89_new_game.json")) {
            assertNotNull(in);
            old = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult loaded = SaveCodec.decode(old);
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertTrue(loaded.getGame().getExpensesPolicies().isEmpty(), "an old save: every club strict");
        NewGameFixture.bind(application, game);
    }

    @Test
    void anUnknownPolicyReadsStrict() {
        play(scot);
        game.getExpensesPolicies().put(String.valueOf(scot.getId()), "lavish");
        assertEquals(AmateurExpenses.STRICT, AmateurExpenses.policyOf(game, scot));
        assertEquals(LocalDateTime.of(1890, 10, 6, 4, 0), game.getGameDate());
    }
}

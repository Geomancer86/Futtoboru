package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AiClubEvent;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.AiClubEvents;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.finances.Budget;

/**
 * PAR-LINE: a wage trim at an AI club writes one paper line and one finances-view line, with an estimated (never the
 * exact) figure; a club writes at most one a month; the player's own club never.
 */
class ParLineTests extends BaseTest {

    private static final Position[] TWO_THREE_FIVE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;
    private Club ai;
    private final LocalDateTime tenOctober = LocalDateTime.of(1888, 10, 10, 4, 0);

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        ai = world.club(1);
        for (Club club : new Club[] { mine, ai }) {
            for (int i = 0; i < (club == ai ? 8 : 3); i++) { // men over the eleven (the League band keeps 16)
                Person person = new Person();
                person.setId(world.game.getIdAllocator().nextId());
                Player extra = new Player();
                extra.setPerson(person);
                club.getPlayers().add(extra);
            }
            for (int i = 0; i < club.getPlayers().size(); i++) {
                Player p = club.getPlayers().get(i);
                p.setId(p.getPerson().getId());
                p.getPerson().setName("Man");
                p.getPerson().setLastname(club.getName() + " " + i);
                p.getPerson().setCurrentClubId(club.getId());
                p.setPosition(i < TWO_THREE_FIVE.length ? TWO_THREE_FIVE[i] : Position.CENTRE_FORWARD);
                PlayerContract c = new PlayerContract();
                c.setId(world.game.getIdAllocator().nextId());
                c.setPlayerId(p.getId());
                c.setClubId(club.getId());
                c.setContractType(ContractType.PROFESSIONAL);
                c.setSeason(1888);
                c.setStartDate(LocalDateTime.of(1888, 5, 1, 4, 0));
                c.setEndDate(ContractCalendar.seasonEnd(1889));
                c.setWeeklyWage(ContractBand.ofShillings(30));
                c.setSummerWage(ContractBand.ofShillings(0));
                club.addPlayerContract(c);
            }
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        mine.setClubBalance(BigDecimal.valueOf(1000));
        world.game.setGameDate(tenOctober);
    }


    @Test
    void aTrimIsSaidOnceWithAnEstimate() {
        for (Club club : new Club[] { mine, ai }) {
            for (PlayerContract c : club.getPlayerContracts()) {
                c.setWeeklyWage(ContractBand.ofShillings(200));
            }
        }
        LocalDate day = LocalDate.of(1888, 10, 1);
        world.game.setGameDate(day.atTime(4, 0));
        ai.setClubBalance(BigDecimal.valueOf(-50));
        mine.setClubBalance(BigDecimal.valueOf(-50));
        BigDecimal before = ContractTerms.wageBill(ai, false);
        assertTrue(AiWageTrim.trim(world.game, ai, ContractCalendar.seasonOf(day), day));
        assertFalse(AiWageTrim.trim(world.game, mine, ContractCalendar.seasonOf(day), day), "never the player's own");
        assertEquals(1, world.game.getAiClubEvents().size());
        AiClubEvent e = world.game.getAiClubEvents().get(0);
        assertEquals(0, e.getAmount().compareTo(before.subtract(ContractTerms.wageBill(ai, false))));

        List<AiClubEvent> paper = AiClubEvents.week(world.game, day, day.plusDays(7));
        assertEquals(1, paper.size());
        String line = AiClubEvents.line(world.game, paper.get(0), LanguageModLoader::getValue);
        assertNotNull(line);
        assertTrue(line.contains(ai.getName()) && line.contains("cut their wage bill"), line);
        assertTrue(line.contains("about") && line.contains("in debt"), "an estimate and a why: " + line);
        assertFalse(line.contains(BookMoney.text(ai, e.getAmount())), "never the exact figure: " + line);
        assertEquals(1, AiClubEvents.of(world.game, ai.getId(), day.minusDays(1), null).size(), "the finances view's line");
        assertTrue(AiClubEvents.of(world.game, mine.getId(), null, null).isEmpty());
    }

    @Test
    void aClubWritesAtMostOneLineAMonth() {
        LocalDate day = LocalDate.of(1888, 10, 1);
        assertTrue(AiClubEvents.noteTrim(world.game, ai, day, 3, BigDecimal.TEN));
        assertFalse(AiClubEvents.noteAsk(world.game, ai, day.plusDays(29), "cut-wages", "yes"), "inside the month");
        assertTrue(AiClubEvents.noteAsk(world.game, ai, day.plusDays(31), "cut-wages", "yes"));
        assertFalse(AiClubEvents.noteTrim(world.game, mine, day, 1, BigDecimal.ONE), "never the player's club");
    }
}

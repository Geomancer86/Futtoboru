package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.AiWageTrim;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.era.BlocVote;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.messages.WeekAsks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;

/**
 * PAR-RESCUE: the player's debt letter and the AI's monthly relief go through one path: the same club gets the same
 * money, trust and morale; a man in low spirits refuses; no letter when the club is within its means.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class DebtRescueTests extends BaseTest {

    private EngineTestWorld world;
    private Club mine;
    private Club ai;
    private final LocalDate monday = LocalDate.of(1888, 10, 1);

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        ai = world.club(1);
        for (Club club : new Club[] { mine, ai }) {
            for (int i = 0; i < 8; i++) {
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
                p.setPosition(i == 0 ? Position.GOALKEEPER : Position.CENTRE_FORWARD);
                PlayerContract c = new PlayerContract();
                c.setId(world.game.getIdAllocator().nextId());
                c.setPlayerId(p.getId());
                c.setClubId(club.getId());
                c.setContractType(ContractType.PROFESSIONAL);
                c.setSeason(1888);
                c.setStartDate(LocalDateTime.of(1888, 5, 1, 4, 0));
                c.setEndDate(ContractCalendar.seasonEnd(1889));
                c.setWeeklyWage(ContractBand.ofShillings(200));
                c.setSummerWage(ContractBand.ofShillings(0));
                club.addPlayerContract(c);
            }
            ClubMembership members = new ClubMembership();
            members.setSocios(500);
            club.setMembership(members);
            club.setClubBalance(BigDecimal.valueOf(-50));
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(monday.atTime(4, 0));
    }

    private static List<BigDecimal> wages(Club club) {
        List<BigDecimal> out = new ArrayList<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            out.add(c.getWeeklyWage());
        }
        return out;
    }

    private static List<Double> spirits(Club club) {
        List<Double> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            out.add(Spirits.of(p));
        }
        return out;
    }

    private double trust(Club club) {
        return BlocVote.trust(world.game, ClubBoardElection.bodyId(club), "socios_veterans");
    }

    @Test
    void thePlayersChoiceAndTheAisPickGiveTheSameNumbers() {
        int season = ContractCalendar.seasonOf(monday);
        BigDecimal debtBefore = BudgetManager.debt(mine);
        assertEquals(0, debtBefore.compareTo(BudgetManager.debt(ai)));
        // the player's club: both tools by choice
        DebtRescue.Outcome appeal = DebtRescue.choose(world.game, mine, DebtRescue.Choice.APPEAL, season, monday);
        DebtRescue.Outcome trim = DebtRescue.choose(world.game, mine, DebtRescue.Choice.TRIM, season, monday);
        // the AI club: the same two, picked by the first Monday's pass
        assertEquals(1, AiDebtRelief.daily(world.game, monday));
        assertEquals(1, AiWageTrim.daily(world.game, season, monday));

        assertTrue(appeal.money().signum() > 0);
        assertEquals(0, appeal.money().compareTo(debtBefore.multiply(BigDecimal.valueOf(DebtRescue.APPEAL_SHARE))
                .setScale(2, java.math.RoundingMode.HALF_UP)));
        assertEquals(0, mine.getClubBalance().compareTo(ai.getClubBalance()), "same money");
        assertEquals(trust(mine), trust(ai), 1e-9, "same trust");
        assertEquals(0.5 + DebtRescue.TRUST_COST, trust(mine), 1e-9);
        assertEquals(wages(mine), wages(ai), "same wages");
        assertEquals(spirits(mine), spirits(ai), "same morale");
        assertTrue(trim.took() > 0 && trim.saving().signum() > 0);
    }

    @Test
    void aManInLowSpiritsRefusesAndLosesMore() {
        Player cross = mine.getPlayers().get(3);
        Player calm = mine.getPlayers().get(4);
        cross.setSpirits(20.0);
        double crossBefore = Spirits.of(cross);
        double calmBefore = Spirits.of(calm);
        BigDecimal crossWage = mine.getContractForPlayer(cross.getId()).getWeeklyWage();
        DebtRescue.Outcome o = DebtRescue.choose(world.game, mine, DebtRescue.Choice.TRIM,
                ContractCalendar.seasonOf(monday), monday);
        assertTrue(o.refused() >= 1, "he said no");
        assertEquals(0, crossWage.compareTo(mine.getContractForPlayer(cross.getId()).getWeeklyWage()), "his wage stands");
        assertEquals(crossBefore + AiWageTrim.REFUSE_SPIRITS, Spirits.of(cross), 1e-9);
        assertTrue(mine.getContractForPlayer(calm.getId()).getWeeklyWage().compareTo(ContractBand.ofShillings(200)) < 0);
        assertEquals(calmBefore + AiWageTrim.CUT_SPIRITS, Spirits.of(calm), 1e-9);
        assertTrue(AiWageTrim.REFUSE_SPIRITS < AiWageTrim.CUT_SPIRITS, "refusing costs more");
    }

    @Test
    void theLetterComesOnceAMonthOnlyWhenOverMeansAndIsAnAsk() {
        var messages = world.engine.getMessageManager();
        mine.setClubBalance(BigDecimal.valueOf(1000));
        DebtRescue.daily(world.game, monday, messages);
        assertEquals(0, count(), "no letter when not in debt");

        mine.setClubBalance(BigDecimal.valueOf(-50));
        DebtRescue.daily(world.game, monday, messages);
        assertEquals(1, count(), "the letter");
        Message letter = letter();
        assertNotNull(letter);
        assertFalse(WeekAsks.isAlsoKind(letter.getMessageType()), "it asks, under the WK-02 cap");
        assertFalse(DebtRescue.answered(world.game, letter));
        DebtRescue.daily(world.game, monday.plusDays(1), messages);
        assertEquals(1, count(), "one open letter at a time");

        assertTrue(DebtRescue.answer(world.game, letter, DebtRescue.Choice.NONE, monday.plusDays(2)));
        assertTrue(DebtRescue.answered(world.game, letter));
        assertFalse(DebtRescue.answer(world.game, letter, DebtRescue.Choice.APPEAL, monday.plusDays(2)));
        DebtRescue.daily(world.game, monday.plusDays(10), messages);
        assertEquals(1, count(), "not again inside the month");
        DebtRescue.daily(world.game, monday.plusDays(40), messages);
        assertEquals(2, count(), "and again after it");
    }

    @Test
    void doNothingChangesNothingAndNoOfferWithinMeans() {
        List<BigDecimal> wages = wages(mine);
        BigDecimal balance = mine.getClubBalance();
        DebtRescue.Outcome none = DebtRescue.choose(world.game, mine, DebtRescue.Choice.NONE, 1888, monday);
        assertEquals(0, none.money().signum());
        assertEquals(wages, wages(mine));
        assertEquals(0, balance.compareTo(mine.getClubBalance()));
        for (PlayerContract c : mine.getPlayerContracts()) {
            c.setWeeklyWage(ContractBand.ofShillings(1));
        }
        assertNull(DebtRescue.offer(world.game, mine, 1888, monday), "within its means: no offer");
        assertTrue(ContractTerms.wageBill(mine, false).signum() > 0);
    }

    private long count() {
        return world.game.getAllMessages().stream().filter(m -> DebtRescue.MSG_LETTER.equals(m.getMessageType())).count();
    }

    private Message letter() {
        return world.game.getAllMessages().stream().filter(m -> DebtRescue.MSG_LETTER.equals(m.getMessageType()))
                .reduce((a, b) -> b).orElse(null);
    }
}

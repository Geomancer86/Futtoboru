package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms.Odds;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms.Standing;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02f (docs/design/RETAINED_LIST.md 5): a man's answer follows how he was treated. Each term of
 * {@link ContractTerms#odds} moves the chance its way; a refusal names its largest cause in a sentence; another club's
 * approach is named; a second refusal at the band's ceiling says he will not stay; and the terms panel's word reads the
 * chance the real answer draws on.
 */
class RetainedAnswerTreatmentTests extends BaseTest {

    private static final LocalDateTime APRIL = LocalDateTime.of(1889, 4, 20, 12, 0);

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        mine.getStadium().setCapacity(40000); // ARG68-09: these tests read terms inside the band, not a small club's means
        FollowAdviceTests.squad(world, mine, 12);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(1888);
        world.game.setGameDate(APRIL);
    }

    private static BigDecimal s(int shillings) {
        return ContractBand.ofShillings(shillings);
    }

    /** A professional on 35s a week and 12s in summer */
    private static PlayerContract pro() {
        PlayerContract c = new PlayerContract(1L, 2L, ContractType.PROFESSIONAL);
        c.setWeeklyWage(s(35));
        c.setSummerWage(s(12));
        return c;
    }

    private static double chance(int wage, int summer, Standing st) {
        return ContractTerms.acceptChance(pro(), s(wage), s(summer), s(35), 25, st);
    }

    private static Odds odds(int wage, int summer, Standing st) {
        return ContractTerms.odds(pro(), s(wage), s(summer), s(35), 25, st);
    }

    // ----------------------------------------------------------------------------------------- the terms

    @Test
    void eachFactorMovesTheChanceItsWay() {
        // 3s under his ask: room above and below for every term
        double base = chance(32, 12, Standing.NEUTRAL);
        assertTrue(base > 0.5 && base < 0.9, "a middling chance to move: " + base);

        assertTrue(chance(32, 12, new Standing(10, 0, 0, 0, null)) < base, "low spirits: less willing");
        assertTrue(chance(32, 12, new Standing(0, 0, 0, 0, null)) < chance(32, 12, new Standing(20, 0, 0, 0, null)),
                "the lower his spirits the less willing");
        assertTrue(chance(32, 12, new Standing(95, 0, 0, 0, null)) > base, "good spirits: a little more willing");
        assertEquals(base, chance(32, 12, new Standing(50, 0, 0, 0, null)), 1e-9, "middling spirits move nothing");

        assertTrue(chance(32, 12, new Standing(50, 1, 20, 0, null)) < base, "seldom picked: he wants his place");
        assertTrue(chance(32, 12, new Standing(50, 0, 20, 0, null)) < chance(32, 12, new Standing(50, 3, 20, 0, null)),
                "never picked is worse than seldom");
        assertTrue(chance(32, 12, new Standing(50, 18, 20, 0, null)) > base, "a regular is settled");

        assertTrue(chance(32, 12, new Standing(50, 0, 0, 4, null)) > base, "a crowd favourite: the town is his home");
        assertTrue(chance(32, 12, new Standing(50, 0, 0, 5, null)) > chance(32, 12, new Standing(50, 0, 0, 3, null)));
        assertEquals(base, chance(32, 12, new Standing(50, 0, 0, 1, null)), 1e-9, "an ordinary man: no crowd term");

        assertTrue(chance(32, 6, Standing.NEUTRAL) < base, "his summer pay halved");
        assertTrue(chance(32, 0, Standing.NEUTRAL) < chance(32, 6, Standing.NEUTRAL), "no summer pay at all");
        assertTrue(chance(32, 6, Standing.NEUTRAL) < ContractTerms.acceptChance(pro(), s(32), s(12), s(35), 25,
                Standing.NEUTRAL) - 0.05, "the cut weighs more than its shillings over the year");

        assertTrue(chance(32, 12, new Standing(50, 0, 0, 0, "Everton")) < base, "another club is after him");
    }

    @Test
    void theRefusalNamesItsLargestCause() {
        assertEquals(ContractTerms.REFUSED_ELSEWHERE, odds(35, 12, Standing.NEUTRAL).cause(),
                "fair terms and nothing against him: terms elsewhere");
        assertNull(odds(35, 12, Standing.NEUTRAL).courtedBy(), "nobody named");
        assertEquals(ContractTerms.REFUSED_WAGE, odds(28, 12, Standing.NEUTRAL).cause(), "7s under his ask");
        assertEquals(ContractTerms.REFUSED_SPIRITS, odds(35, 12, new Standing(10, 0, 0, 0, null)).cause());
        assertEquals(ContractTerms.REFUSED_PLACE, odds(35, 12, new Standing(50, 0, 20, 0, null)).cause());
        assertEquals(ContractTerms.REFUSED_SUMMER, odds(35, 0, Standing.NEUTRAL).cause(),
                "his wage met, his summer pay taken away");
        Odds courted = odds(35, 12, new Standing(50, 0, 0, 0, "Everton"));
        assertEquals(ContractTerms.REFUSED_ELSEWHERE, courted.cause());
        assertEquals("Everton", courted.courtedBy());
        assertEquals(ContractTerms.REFUSED_WAGE, odds(25, 12, new Standing(30, 0, 0, 0, null)).cause(),
                "10s short outweighs a little gloom");
        assertEquals(ContractTerms.REFUSED_SPIRITS, odds(34, 12, new Standing(0, 0, 0, 0, null)).cause(),
                "1s short is nothing beside a man who is miserable");
    }

    // ---------------------------------------------------------------------------------- the sentences

    @Test
    void everyReasonIsASentenceWithNoRawKey() {
        String name = "Jack Holmes";
        List<String> lines = new ArrayList<>();
        for (String reason : List.of(ContractTerms.REFUSED_SPIRITS, ContractTerms.REFUSED_PLACE,
                ContractTerms.REFUSED_SUMMER, ContractTerms.REFUSED_WILL_NOT_STAY, ContractTerms.REFUSED_ELSEWHERE)) {
            PlayerContract c = pro();
            c.setAnswer(PlayerContract.Answer.DECLINED);
            c.setRefusalReason(reason);
            lines.add(ContractManager.replyLine(name, c));
        }
        PlayerContract named = pro();
        named.setAnswer(PlayerContract.Answer.DECLINED);
        named.setRefusalReason(ContractTerms.REFUSED_ELSEWHERE);
        named.setRefusalClub("Everton");
        String withClub = ContractManager.replyLine(name, named);
        assertTrue(withClub.contains("Everton"), "the club is named: " + withClub);
        lines.add(withClub);
        String generic = LanguageModLoader.format("retained_answer_declined", name);
        for (String line : lines) {
            assertTrue(line.startsWith(name), line);
            assertFalse(line.contains("{"), "an unfilled argument: " + line);
            assertFalse(line.contains("retained_"), "a raw key: " + line);
            assertNotEquals(generic, line, "a reason, not the bare refusal");
        }
        assertEquals(lines.size(), new HashSet<>(lines).size(), "each reason reads differently: " + lines);
        named.clearRetainedList();
        assertNull(named.getRefusalClub(), "cleared with the list");
    }

    @Test
    void aSecondRefusalAtTheBandsCeilingSaysHeWillNotStay() {
        ContractBand band = contracts.bandOf(mine, 1889);
        PlayerContract c = pro();
        c.setOfferedWage(band.getSeasonWageMax());
        c.setOfferedSummerWage(s(12));
        Odds odds = ContractTerms.odds(c, c.getOfferedWage(), c.getOfferedSummerWage(), s(35), 25,
                new Standing(10, 0, 0, 0, null));
        c.setOffers(1);
        assertEquals(ContractTerms.REFUSED_SPIRITS, ContractManager.refusalCause(c, odds, band), "the first time");
        c.setOffers(2);
        assertEquals(ContractTerms.REFUSED_WILL_NOT_STAY, ContractManager.refusalCause(c, odds, band),
                "twice, at the ceiling");
        c.setOfferedWage(ContractBand.ofShillings(ContractBand.shillings(band.getSeasonWageMax()) - 1));
        assertEquals(ContractTerms.REFUSED_SPIRITS, ContractManager.refusalCause(c, odds, band),
                "under the ceiling there is still room to press");
    }

    // ------------------------------------------------------------------------ the word and the answer

    @Test
    void thePanelWordReadsTheChanceTheRealAnswerDraws() {
        Player man = mine.getPlayers().get(0);
        PlayerContract c = mine.getContractForPlayer(man.getId());
        assertTrue(contracts.offerAsking(mine, c));
        LocalDate answerDay = APRIL.toLocalDate().plusDays(1);
        BigDecimal asking = ContractTerms.askingWage(man, contracts.bandOf(mine, 1889), answerDay);
        double content = RetainedTerms.chance(world.game, mine, man, c, asking, answerDay);
        man.setSpirits(5.0);
        double unhappy = RetainedTerms.chance(world.game, mine, man, c, asking, answerDay);
        assertTrue(unhappy < content, unhappy + " < " + content);
        assertNotEquals(RetainedTerms.likelyKey(content), RetainedTerms.likelyKey(unhappy),
                "the word moves with his spirits");
        assertEquals(unhappy, ContractTerms.odds(world.game, mine, man, c, asking, answerDay).chance(), 1e-12,
                "one function");

        assertEquals(1, contracts.sendTerms(mine));
        LocalDateTime next = answerDay.atTime(4, 0);
        world.game.setGameDate(next);
        contracts.afterDay(next);
        assertNotNull(c.getAnswer(), "he answered");
        boolean accepts = Futtoboru.randomOf(application).fork("contracts:answer:1888:" + c.getPlayerId())
                .nextDouble() < unhappy;
        assertEquals(accepts, c.getAnswer() == PlayerContract.Answer.ACCEPTED,
                "the answer drew on the panel's chance " + unhappy);
        if (!accepts) {
            assertEquals(ContractTerms.REFUSED_SPIRITS, c.getRefusalReason(), "offered his ask, he was unhappy");
        }
    }

    @Test
    void anOpenApproachNamesTheClubInTheRefusal() {
        Player man = mine.getPlayers().get(1);
        Club rival = world.club(2);
        Approach a = new Approach(rival.getId(), mine.getId(), man.getId(), 600, APRIL, APRIL.plusDays(7));
        world.game.getApproaches().add(a);
        Standing st = ContractTerms.standingOf(world.game, mine, man, APRIL.toLocalDate());
        assertEquals(rival.getName(), st.courtedBy());
        a.setStatus(Approach.STAYED);
        assertNull(ContractTerms.standingOf(world.game, mine, man, APRIL.toLocalDate()).courtedBy(),
                "a settled approach names nobody");
    }
}

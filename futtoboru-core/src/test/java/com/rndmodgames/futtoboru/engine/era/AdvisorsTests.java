package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/** ASM-15 (D89): a president hires advisors by portfolio and alignment, pays them from the body's budget; the AI hires too. */
class AdvisorsTests {

    private static final LocalDate DAY = LocalDate.of(1969, 2, 1);
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1}],\"majority\":0.5}],\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"*\","
            + "\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"}"
            + "]}]}"), null);
    private static final Body BODY = DATA.body("assoc");

    private static SaveGame president() {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setName("Juan");
        owner.setLastname("Secretario");
        g.setOwner(owner);
        g.assignId(owner);
        PoliticsState.of(g).presidencies().put("assoc/president", "1969-01-01");
        return g;
    }

    private static Advisors.Candidate pick(String portfolio, String law, String ethic, int i) {
        return Advisors.candidates(DATA, BODY, portfolio, law, ethic, DAY, RandomSource.seeded(5)).get(i);
    }

    @Test
    void thePresidentHiresAManOfTheChosenAlignmentAndHisWageComesFromTheBudget() {
        SaveGame g = president();
        assertEquals(Advisors.OFFERED, Advisors.candidates(DATA, BODY, "treasurer", "chaotic", "neutral", DAY,
                RandomSource.seeded(5)).size());
        Advisors.Candidate c = pick("treasurer", "chaotic", "neutral", 0);
        assertEquals(pick("treasurer", "chaotic", "neutral", 0), c, "the same day, the same offer");
        int before = Advisors.room(g, Advisors.PLAYER, "assoc");
        assertNull(Advisors.hire(g, DATA, BODY, Advisors.PLAYER, "treasurer", c, DAY));
        Advisors.Advisor a = Advisors.held(g, Advisors.PLAYER, "assoc").get("treasurer");
        assertEquals("chaotic", a.law());
        assertEquals("neutral", a.ethic());
        assertEquals(before - c.wage(), Advisors.room(g, Advisors.PLAYER, "assoc"));
        assertTrue(g.getAllPersons().stream().anyMatch(p -> p.getId().equals(a.personId())), "he is a Person of the save");
        assertEquals("filled", Advisors.hire(g, DATA, BODY, Advisors.PLAYER, "treasurer", c, DAY));
        // a month's wage paid on the first of the month
        Advisors.daily(g, DATA, BODY, true, DAY, RandomSource.seeded(5));
        assertEquals(c.wage() / 12, Advisors.paid(g, Advisors.PLAYER, "assoc"));
        assertTrue(Advisors.dismiss(g, Advisors.PLAYER, "assoc", "treasurer"));
        assertEquals(before, Advisors.room(g, Advisors.PLAYER, "assoc"));
    }

    @Test
    void aLawfulGoodManCostsMoreThanAChaoticSelfishOneAndOnlyTheChairHires() {
        assertTrue(Advisors.wage("treasurer", "lawful", "good", 14) > Advisors.wage("treasurer", "chaotic", "selfish", 14));
        Advisors.Candidate c = pick("legal", "lawful", "good", 0);
        assertEquals("chair", Advisors.hire(new SaveGame(), DATA, BODY, Advisors.PLAYER, "legal", c, DAY));
        SaveGame g = president();
        int hired = 0;
        String stop = null;
        for (String p : Advisors.portfolios()) {
            stop = Advisors.hire(g, DATA, BODY, Advisors.PLAYER, p, pick(p, "lawful", "good", 0), DAY);
            hired += stop == null ? 1 : 0;
        }
        assertTrue(Advisors.committed(g, Advisors.PLAYER, "assoc") <= Advisors.budget(), "never past the allowance");
        if (hired < Advisors.portfolios().size()) {
            assertEquals("budget", stop);
        }
    }

    @Test
    void anAiPresidentFillsHisPortfoliosOnceAndPaysThem() {
        SaveGame g = new SaveGame();
        int first = Advisors.daily(g, DATA, BODY, false, DAY, RandomSource.seeded(9));
        assertTrue(first > 0);
        assertEquals(first, Advisors.held(g, Advisors.AI, "assoc").size());
        assertTrue(Advisors.committed(g, Advisors.AI, "assoc") <= Advisors.budget());
        assertEquals(0, Advisors.daily(g, DATA, BODY, false, DAY.plusDays(1), RandomSource.seeded(9)), "nobody hired twice");
        assertTrue(Advisors.paid(g, Advisors.AI, "assoc") > 0, "paid on the first of the month");
        assertTrue(Advisors.held(g, Advisors.PLAYER, "assoc").isEmpty());
        assertFalse(PoliticsState.read(g).advisors().isEmpty());
    }
}

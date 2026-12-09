package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Advert;
import com.rndmodgames.futtoboru.data.recruitment.Agent;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** BUG-06: one affordability answer for the player's and the AI's adverts and agents (fast tier, hand-built clubs). */
class SpendChecksTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1888, 5, 1, 0, 0);

    private static SaveGame world(long seed) {
        SaveGame g = new SaveGame();
        for (String id : new String[] { "preston-north-end", "bolton-wanderers" }) {
            Club c = new Club();
            c.setId(g.getIdAllocator().nextId());
            c.setDataId(id);
            c.setName(id);
            c.setClubBalance(new BigDecimal("300"));
            g.getAllClubs().add(c);
        }
        Person owner = new Person();
        owner.setName("Will");
        owner.setLastname("Sudell");
        g.assignId(owner);
        owner.setCurrentClubId(g.getAllClubs().get(0).getId());
        g.setOwner(owner);
        g.setGameDate(MAY);
        Recruitment.afterDay(g, MAY, RandomSource.seeded(seed));
        return g;
    }

    private static void setMoney(Club c, String balance, String facility) {
        c.setClubBalance(new BigDecimal(balance));
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal(facility));
        c.setBudget(b);
    }

    @Test
    void anAdvertOverTheFacilityIsRefusedAndNothingIsBooked() {
        RandomSource root = RandomSource.seeded(3L);
        SaveGame g = world(3L);
        Club mine = g.getCurrentClub();
        setMoney(mine, "-9.9", "10"); // an advert (42d, about 0.175) would pass 10 of debt
        assertFalse(CandidateSources.canAfford(mine, 42));
        BigDecimal before = mine.getClubBalance();
        assertNull(CandidateSources.placeAdvert(g, mine, "scottish-referee", Advert.ANY, MAY, root));
        assertEquals(0, before.compareTo(mine.getClubBalance()), "nothing booked");
        assertTrue(g.getAdverts().isEmpty());
    }

    @Test
    void theFacilityLetsAClubGoIntoOverdraft() {
        Club c = world(3L).getCurrentClub();
        setMoney(c, "0", "10");
        assertTrue(CandidateSources.canAfford(c, 42), "within the bank's facility");
        assertTrue(CandidateSources.balanceAfter(c, 42).signum() < 0);
    }

    @Test
    void anAgentIsNotPaidWhenTheFeeIsOverTheMeans() {
        RandomSource root = RandomSource.seeded(5L);
        SaveGame g = world(5L);
        Club mine = g.getCurrentClub();
        Agent agent = DatabaseLoader.getInstance().getRecruitmentData().getAgents().get("agent-glasgow-mcintyre");
        List<ShortlistEntry> men = CandidateSources.agentWrites(g, mine, agent, MAY, root.fork("agent"));
        Message letter = g.getAllMessages().stream()
                .filter(m -> CandidateSources.MSG_AGENT.equals(m.getMessageType())).findFirst().orElseThrow();
        setMoney(mine, "0", "0");
        assertEquals(0, CandidateSources.payAgent(g, mine, letter.getId(), MAY, root));
        for (ShortlistEntry e : men) {
            assertEquals(ShortlistEntry.UNPAID, e.getStatus());
        }
        assertEquals(0, BigDecimal.ZERO.compareTo(mine.getClubBalance()));
        setMoney(mine, "300", "0");
        assertTrue(CandidateSources.payAgent(g, mine, letter.getId(), MAY, root) > 0);
    }

    @Test
    void anAiClubGetsTheSameAnswerAsThePlayer() {
        RandomSource root = RandomSource.seeded(7L);
        SaveGame g = world(7L);
        Club ai = g.getAllClubs().get(1);
        Club mine = g.getCurrentClub();
        setMoney(ai, "-9.9", "10");
        setMoney(mine, "-9.9", "10");
        assertEquals(CandidateSources.canAfford(mine, 42), CandidateSources.canAfford(ai, 42));
        assertNull(CandidateSources.placeAdvert(g, ai, "scottish-referee", Advert.ANY, MAY, root));
        setMoney(ai, "300", "0");
        assertNotNull(CandidateSources.placeAdvert(g, ai, "scottish-referee", Advert.ANY, MAY, root));
    }
}

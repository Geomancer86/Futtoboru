package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-REV88-09c (D31): on day one of the 1888 start every League club's wage bill is within the committee's budget
 * (the player's club and the AI's alike, seeded), so no career opens "over the committee's budget".
 */
@Tag("slow")
class FixRev88NineCTest extends BaseTest {

    /** placeholder band (D30): a League club's day-one bill against its budget */
    static final double LOW = 0.5;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void everyLeagueClubStartsWithinItsWageBudget() {
        SaveGame g = PlayerBot.newGame(1888L, new PlayerBot.Strategy()).game();
        LocalDate day = g.getGameDate().toLocalDate();
        Collection<String> league = DatabaseLoader.getInstance().getSeasonLeagueClubs(1888);
        assertEquals(12, league.size());
        int seen = 0;
        for (Club c : g.getAllClubs()) {
            if (c == null || !league.contains(c.getDataId())) {
                continue;
            }
            seen++;
            WageBudget w = WageBudget.of(g, c);
            assertNotNull(w, c.getDataId() + ": a budget on day one");
            assertEquals(StartingTerms.MeansBasis.GROUND, w.basis(), c.getDataId() + " on " + day);
            double ratio = w.bill().doubleValue() / w.budget().doubleValue();
            System.out.println("FIXREV88-09c " + c.getDataId() + " budget " + w.budget() + " bill " + w.bill()
                    + " ratio " + String.format("%.2f", ratio));
            assertFalse(w.over(), c.getDataId() + ": bill " + w.bill() + " over the budget " + w.budget());
            assertEquals(5, w.keeping(), c.getDataId());
            assertTrue(ratio >= LOW, c.getDataId() + ": bill " + w.bill() + " far under the budget " + w.budget());
            assertTrue(w.budget().compareTo(BigDecimal.ONE) > 0, c.getDataId());
        }
        assertEquals(12, seen);
    }
}

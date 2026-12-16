package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;

/** NAT-20: aim levels, verdicts on confidence and reputation, dismissal of the player and of an AI manager. */
@Tag("slow") // D111: 2.9 s, over the 2 s of a per-merge test
class NationalAimsTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1966, 8, 1);

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(20L);
        Person me = new Person();
        me.setId(7L);
        me.setName("Bot");
        me.setLastname("Manager");
        me.setReputation(50);
        g.setOwner(me);
        return g;
    }

    @Test
    void aimLevelFollowsTierAndFormat() {
        assertEquals(NationalAims.WIN, NationalAims.levelFor(1, true));
        assertEquals(NationalAims.ROUND, NationalAims.levelFor(2, true));
        assertEquals(NationalAims.QUALIFY, NationalAims.levelFor(4, true));
        assertEquals(NationalAims.ROUND, NationalAims.levelFor(4, false), "no qualifying: a round at least");
    }

    @Test
    void failingBadlyDismissesThePlayerAndReopensThePost() {
        SaveGame g = game();
        NationalJob.appoint(g, "nowhere", DAY, false, null);
        NationalManagers.Post p = NationalManagers.post(g, "nowhere");
        p.aim("some-cup", NationalAims.WIN);
        assertTrue(NationalAims.verdict(g, p, 0, DAY.plusDays(60), null), "two levels short: dismissed");
        assertFalse(NationalJob.holds(g, "nowhere"));
        assertNull(NationalManagers.post(g, "nowhere"));
        assertNotNull(NationalOffers.vacancy(g, "nowhere"), "the post is on the job board");
        assertTrue(g.getOwner().getReputation() < 50);
    }

    @Test
    void missingByOneKeepsHimAndMeetingRaisesReputation() {
        SaveGame g = game();
        NationalJob.appoint(g, "nowhere", DAY, false, null);
        NationalManagers.Post p = NationalManagers.post(g, "nowhere");
        p.aim("some-cup", NationalAims.ROUND);
        assertFalse(NationalAims.verdict(g, p, NationalAims.QUALIFY, DAY, null));
        assertEquals(NationalManagers.START_CONFIDENCE - NationalAims.MISS_PENALTY, p.confidence());
        p.aim("some-cup", NationalAims.QUALIFY);
        NationalAims.verdict(g, p, NationalAims.ROUND, DAY, null);
        assertEquals(40 + NationalAims.MET_BONUS, p.confidence());
        assertEquals(50 - 1 + 3, g.getOwner().getReputation());
    }

    @Test
    void anAiManagerIsReplacedAfterAFailedEdition() {
        SaveGame g = game();
        NationalManagers.Post p = NationalManagers.ensure(g, null, "nowhere", DAY);
        assertNotNull(p);
        p.aim("some-cup", NationalAims.WIN);
        assertTrue(NationalAims.verdict(g, p, 0, DAY, null));
        assertNull(NationalManagers.post(g, "nowhere"));
        assertNotNull(NationalOffers.vacancy(g, "nowhere"));
    }
}

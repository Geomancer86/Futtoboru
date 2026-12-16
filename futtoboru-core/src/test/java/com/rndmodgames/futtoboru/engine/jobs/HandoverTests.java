package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * SUCC-07: the voluntary hand-over. At any age; before 60 the legacy pays a share, said in a why line; the old man's
 * fate is the player's pick; nothing changes until he takes a man.
 */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class HandoverTests extends JobGameTestBase {

    private RandomSource root;

    @BeforeEach
    void setUp() {
        root = Futtoboru.randomOf(application);
        game.setGameDate(game.getGameDate().withDayOfMonth(1));
        owner.setReputation(90);
    }

    private void age(int years) {
        owner.setBirthDate(game.getGameDate().minusYears(years).minusDays(10));
    }

    @Test
    void atFiftyFiveItCostsALegacyShareAndSaysSoBeforeConfirming() {
        age(55);
        Club club = game.getCurrentClub();
        SuccessionOffer offer = Succession.handOver(game);
        assertNotNull(offer);
        assertEquals(SuccessionOffer.HANDOVER, offer.getReason());
        assertFalse(offer.isForced());
        assertFalse(Succession.awaitsPlayer(game), "a voluntary hand-over never stops the day");
        assertTrue(Succession.earlyHandover(game));
        assertEquals(6, Succession.legacyFame(owner));
        assertEquals(3, Succession.legacyFor(game));
        assertNotNull(Succession.handoverCostLine(game));
        // nothing has changed yet
        assertSame(owner, game.getOwner());
        assertEquals(club.getId(), owner.getCurrentClubId());
        assertFalse(owner.isRetired());

        Person man = Succession.choose(game, root, 0);
        assertNotNull(man);
        assertEquals(Succession.legacyTrust(3), man.getLegacyTrust());
        assertTrue(owner.isRetired(), "the default fate is retirement");
    }

    @Test
    void atSixtyFiveThereIsNoCost() {
        age(65);
        Succession.handOver(game);
        assertFalse(Succession.earlyHandover(game));
        assertEquals(6, Succession.legacyFor(game));
        assertNull(Succession.handoverCostLine(game));
        Person man = Succession.choose(game, root, 0);
        assertEquals(Succession.legacyTrust(6), man.getLegacyTrust());
    }

    @Test
    void stayingOnLeavesEverythingAsItWas() {
        age(40);
        Succession.handOver(game);
        assertTrue(Succession.decline(game));
        assertNull(game.getSuccession());
        assertSame(owner, game.getOwner());
        assertFalse(owner.isRetired());
        assertNotNull(owner.getCurrentClubId());
    }

    @Test
    void theOldMansFateIsChosen() {
        age(65);
        Succession.handOver(game);
        assertTrue(Succession.setFate(game, SuccessionOffer.FATE_ELSEWHERE));
        assertFalse(Succession.setFate(game, "nonsense"));
        Succession.choose(game, root, 0);
        assertFalse(owner.isRetired(), "elsewhere: he is free to look for a post");
        assertNull(owner.getCurrentClubId());
    }

    @Test
    void aSeatOnTheCommitteeLeavesTheSuccessorGoodwill() {
        age(65);
        Succession.handOver(game);
        Succession.setFate(game, SuccessionOffer.FATE_COMMITTEE);
        Person man = Succession.choose(game, root, 0);
        // SUCC-11's backing replaced SUCC-07's flat seat bonus: the seat adds whatever his name earns (none at a middling name)
        assertTrue(man.getLegacyTrust() >= Succession.legacyTrust(6), "a seat never costs a man of good standing");
        assertTrue(man.getBackingUntil() != null || man.getLegacyTrust() == Succession.legacyTrust(6));
        assertTrue(owner.isRetired());
    }

    @Test
    void aManWithoutAClubCannotHandOver() {
        owner.setCurrentClubId(null);
        assertNull(Succession.handOver(game));
    }

    @Test
    void anAiManUnderSixtyMayHandOverByTheSameRule() {
        Club other = null;
        Person ai = null;
        for (Person p : game.getAllPersons()) {
            if (p != owner && p.getCurrentClubId() != null && !p.isRetired()
                    && com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(p.getPrimaryProfession())) {
                ai = p;
                break;
            }
        }
        if (ai == null) {
            return;
        }
        boolean any = false;
        for (int m = 0; m < 20000 && !any; m++) {
            java.time.LocalDateTime day = game.getGameDate().plusMonths(m);
            ai.setBirthDate(day.minusYears(55).minusDays(10));
            any = Succession.handOverAi(game, ai, day, root, staff);
        }
        assertTrue(any);
        assertNull(ai.getCurrentClubId());
    }
}

package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** CAREER-01 (D31): reputation moves at season end, so a winning secretary reaches a leading club's minimum. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class SecretaryFameTests extends JobGameTestBase {

    @Test
    void aWinningSeasonRaisesAndABadOneLowers() {
        int champion = SecretaryFame.seasonDelta(1, 6, 1, true, 0, 0);
        int fair = SecretaryFame.seasonDelta(5, 6, 0, true, 0, 1);
        int bad = SecretaryFame.seasonDelta(11, 6, -1, false, 0, 1);
        assertTrue(champion > fair && fair > 0, champion + " " + fair);
        assertTrue(bad < 0, "bad " + bad);
        assertTrue(champion <= SecretaryFame.MAX_RISE && bad >= -SecretaryFame.MAX_FALL);
        assertEquals(champion, SecretaryFame.seasonDelta(1, 6, 1, true, 0, 0), "no dice: same inputs, same value");
    }

    @Test
    void aBiggerClubCountsMoreAndYearsHelp() {
        assertTrue(SecretaryFame.seasonDelta(3, 6, 0, true, 0, 2) > SecretaryFame.seasonDelta(3, 6, 0, true, 0, 0));
        assertTrue(SecretaryFame.seasonDelta(3, 6, 0, true, 3, 0) > SecretaryFame.seasonDelta(3, 6, 0, true, 0, 0));
    }

    @Test
    void theClampsHold() {
        owner.setReputation(98);
        assertEquals(2, SecretaryFame.move(owner, 10));
        assertEquals(100, owner.getReputation());
        owner.setReputation(3);
        assertEquals(-3, SecretaryFame.move(owner, -8));
        assertEquals(0, owner.getReputation());
    }

    @Test
    void aChampionReachesALeadingClubAndGetsAnOffer() {
        becomeJobSeeker();
        owner.setReputation(50);
        int seasons = 0;
        while (owner.getReputation() < JobConstants.MIN_REPUTATION_LEADING && seasons < 10) {
            SecretaryFame.move(owner, SecretaryFame.seasonDelta(1, 6, 1, true, seasons, 0));
            seasons++;
        }
        assertTrue(seasons <= 2, "two good seasons are enough: " + seasons);
        assertTrue(owner.getReputation() >= JobConstants.MIN_REPUTATION_LEADING);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        CommitteeManager.ensure(game, derby, Futtoboru.randomOf(application)).setStanding("leading");
        assertEquals(ApplicationStatus.OFFER_RECEIVED, jobs.applyForJob(owner, opening("derby-county", manager)).getStatus());
    }
}

package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** CAREER-02: the season review and a dismissal write the fame log, for the player and an AI secretary. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FameLogReviewTests extends BaseTest {

    @Test
    void aReviewLogsTheChangeAndItsReasonsForPlayerAndAiAlike() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        LocalDateTime today = game.getGameDate();
        for (Club club : new Club[] { game.getCurrentClub(), DatabaseLoader.getInstance().getClubByDataId("stoke") }) {
            ClubCommittee c = CommitteeManager.ensure(game, club, Futtoboru.randomOf(application));
            Person man = game.getOwner();
            if (club != game.getCurrentClub()) {
                man = new Person();
                man.setName("Ai");
                man.setLastname("Secretary");
                game.assignId(man);
                game.getAllPersons().add(man);
            }
            man.setReputation(50);
            c.setSecretaryId(man.getId());
            c.setSecretarySince(today.minusYears(3));
            c.setSeasonYear(1888);
            c.setTargetPosition(6);
            c.setKeepBalancePositive(true);
            int before = man.getReputation();
            CommitteeManager.review(game, club, c, today, false, null);
            List<FameLog.Entry> log = FameLog.entries(man);
            assertEquals(1, log.size(), club.getName());
            FameLog.Entry e = log.get(0);
            assertEquals(1888, e.year());
            assertEquals(man.getReputation() - before, e.change(), "the logged change is the change made");
            assertTrue(e.reasons().contains(FameLog.BOOKS_MET) || e.reasons().contains(FameLog.BOOKS_MISSED));
            // dismissal is a line too
            CommitteeManager.dismiss(game, club, c, today, false, null, man, null);
            assertEquals(FameLog.DISMISSED, FameLog.entries(man).get(1).reasons().get(0));
        }
    }
}

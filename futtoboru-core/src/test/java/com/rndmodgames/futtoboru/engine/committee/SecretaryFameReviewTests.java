package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.SecretaryFame;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** CAREER-01 (D31): the season review moves the secretary's reputation, the player's and an AI club's; dismissal drops it. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SecretaryFameReviewTests extends BaseTest {

    @Test
    void theReviewMovesPlayerAndAiAlikeAndADismissalDrops() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Person owner = game.getOwner();
        LocalDateTime today = game.getGameDate();
        for (Club club : new Club[] { game.getCurrentClub(), DatabaseLoader.getInstance().getClubByDataId("stoke") }) {
            ClubCommittee c = CommitteeManager.ensure(game, club, Futtoboru.randomOf(application));
            Person man = owner;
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
            CommitteeManager.review(game, club, c, today, false, null);
            assertTrue(man.getReputation() != 50, "moved for " + club.getName());
            int after = man.getReputation();
            CommitteeManager.dismiss(game, club, c, today, false, null, man, null);
            assertEquals(after - SecretaryFame.DISMISSED_DROP, man.getReputation(), "dismissal drops it");
        }
    }

}

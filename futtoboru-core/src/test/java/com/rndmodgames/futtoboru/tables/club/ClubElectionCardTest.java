package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * ASM-08b (D89, D46): the club's election card on the Committee screen. The stand action shows only where the club
 * elects and the player is eligible (with a why line otherwise), standing registers the candidacy, and the card fits
 * at 960x540 and 1280x720.
 */
@Tag("slow")
class ClubElectionCardTest extends ScreenHarness {

    private static final float[][] SIZES = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private Club english;
    private Club lomas;

    @BeforeEach
    void world() {
        application.setSeed(1965L);
        save = NewGameFixture.newGame(application);
        english = save.getCurrentClub();
        save.setGameDate(LocalDateTime.of(1965, 6, 1, 12, 0));
        lomas = new Club("Test Lomas");
        Country c = new Country();
        c.setDataId("argentina");
        lomas.setId(save.getIdAllocator().nextId());
        lomas.setDataId("test-lomas");
        lomas.setCountry(c);
        lomas.setClubBalance(new BigDecimal(200));
        List<Club> clubs = new ArrayList<>(save.getAllClubs());
        clubs.add(lomas);
        save.setAllClubs(clubs);
        CommitteeManager.ensure(save, lomas, RandomSource.seeded(5L));
        save.getOwner().setCurrentClubId(lomas.getId());
    }

    private ClubElectionCard card() {
        return new ClubElectionCard(save, lomas, RandomSource.seeded(9L), () -> {
        });
    }

    private Actor named(Actor root, String name) {
        return root instanceof com.badlogic.gdx.scenes.scene2d.Group g ? g.findActor(name) : null;
    }

    @Test
    void theActionShowsOnlyWhenEligibleAndStandingRegistersTheCandidacy() {
        assertNull(ClubElectionCard.whyNot(save, lomas));
        assertNotNull(named(card().build(), ClubElectionCard.STAND_BUTTON));
        assertTrue(ClubBoardElection.stand(save, "prices"));
        assertEquals("asm_club_why_standing", ClubElectionCard.whyNot(save, lomas));
        assertNotNull(named(card().build(), ClubElectionCard.WITHDRAW_BUTTON));
        assertNull(named(card().build(), ClubElectionCard.STAND_BUTTON));
        assertNotNull(ClubBoardElection.standing(save, lomas));
        ClubBoardElection.withdraw(save);
        save.getBlocs().put("clubboard/office/" + ClubBoardElection.bodyId(lomas), ClubBoardElection.PRESIDENT);
        assertEquals("asm_club_why_president", ClubElectionCard.whyNot(save, lomas));
        // a club that does not elect says why
        save.getOwner().setCurrentClubId(english.getId());
        assertEquals("asm_club_why_none", ClubElectionCard.whyNot(save, english));
        assertNotNull(named(new ClubElectionCard(save, english, RandomSource.seeded(9L), () -> {
        }).build(), ClubElectionCard.WHY));
    }

    @Test
    void theCardFitsAt960x540And1280x720() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                var card = card().build();
                place(stage, size, card);
                assertFits(stage, card, where("club election card", size));
                assertEveryButtonListens(card, where("club election card", size));
            } finally {
                stage.dispose();
            }
        }
    }
}

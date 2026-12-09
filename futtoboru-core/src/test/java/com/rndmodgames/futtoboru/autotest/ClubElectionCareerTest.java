package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.club.ClubElectionCard;

/**
 * ASM-08b (D89): a real 1965 Argentine career (Boca Juniors): the card shows the next election date, the player stands
 * from the card's action, the days are played to election day and ASM-08's letter arrives.
 */
@Tag("slow")
class ClubElectionCareerTest extends com.rndmodgames.futtoboru.tables.ScreenHarness {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theNextElectionIsShownThePlayerStandsAndTheLetterArrivesOnTheDay() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        Club boca = run.game.getCurrentClub();
        assertTrue(ClubBoardElection.elects(run.game, boca), "Boca's body is a comision directiva");
        LocalDate when = ComisionElections.nextDate(boca, run.today());
        assertNotNull(when, "the card shows a next election date");
        assertNull(ClubElectionCard.whyNot(run.game, boca));

        ClubElectionCard card = new ClubElectionCard(run.game, boca, Futtoboru.randomOf(run.app), () -> {
        });
        Actor stand = ((com.badlogic.gdx.scenes.scene2d.Group) card.build()).findActor(ClubElectionCard.STAND_BUTTON);
        assertNotNull(stand, "the stand action is there");
        stand.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
        assertNotNull(ClubBoardElection.standing(run.game, boca), "standing registered the candidacy");

        run.playTo(when);
        // the same day's confidence vote (MGR-12) may dismiss him after his own vote was held and answered: only "no club" is allowed
        assertTrue(run.problems.isEmpty() || run.noClub != null, run.problems.toString());
        assertTrue(run.letter(ClubBoardElection.MSG), "the elected / not elected letter arrived");
        assertNull(ClubBoardElection.standing(run.game, boca), "the stand is spent");
        assertFalse(run.game.getBlocs().get("clubboard/last/" + ClubBoardElection.bodyId(boca)) == null);
    }
}

package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SHEET-ECS (D31): a player's club whose training the secretary never set trains to the week its trainer picks by the
 * AI clubs' rule ({@link Training#aiTemplate}), so it trains like its AI self; the pre-season letter still waits for
 * his word, and a plan he sets is his and is never replaced.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TrainerWeekTests extends BaseTest {

    private void days(SaveGame game, int from, int n) {
        LocalDateTime day = game.getGameDate();
        for (int d = from; d < from + n; d++) {
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null),
                    day.plusDays(d));
        }
    }

    @Test
    void anUntouchedClubTrainsToTheTrainersWeekAndAPlanThePlayerSetStays() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        ClubTraining t = Training.of(mine);
        assertTrue(Training.untouchedMine(game, mine, t), "a new career's training is untouched");
        days(game, 0, 8); // a Monday comes round
        assertTrue(t.isTrainerWeek(), "the trainer set the week");
        assertTrue(t.getTemplate() != null, "by the AI clubs' rule");
        assertFalse(t.isSettled(), "the secretary has still not set it");
        // the secretary sets his own week: it stays
        List<String> plan = List.copyOf(Training.planDays(mine, game.getGameDate().getYear(),
                TrainingRules.of(DatabaseLoader.getInstance())));
        Training.setPlan(mine, plan, null);
        assertFalse(t.isTrainerWeek());
        assertFalse(Training.untouchedMine(game, mine, t), "his plan is his");
        days(game, 8, 15);
        assertNull(t.getTemplate(), "never replaced by the trainer");
        assertEquals(plan, t.getDays());
    }

    /** SHEET-INDIV (D31): the men's own work is the trainer's too, until the player sets or stops one */
    @Test
    void anUntouchedClubsTrainerGivesAWornManHisCureUntilThePlayerDecides() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        ClubTraining t = Training.of(mine);
        days(game, 0, 8);
        com.rndmodgames.futtoboru.data.Player man = mine.getPlayers().get(3);
        for (com.rndmodgames.futtoboru.data.Player p : List.copyOf(mine.getPlayers())) {
            IndividualTraining.stop(mine, p);
        }
        man.setInjury(null);
        man.setCondition(10.0);
        days(game, 8, 7);
        assertTrue(IndividualTraining.workOf(mine, man) != null, "the trainer gives him a walking cure, as an AI club's does");
        IndividualTraining.stopByPlayer(mine, man);
        man.setCondition(10.0);
        days(game, 15, 7);
        assertNull(IndividualTraining.workOf(mine, man), "the player stopped it: it does not come back");
    }

    /** SHEET-METHODS (D31): the table, the baths and the drink rule too, until the player picks or clears a method */
    @Test
    void anUntouchedClubsTrainerSetsTheMethodsUntilThePlayerDoes() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        ClubTraining t = Training.of(mine);
        int year = game.getGameDate().getYear();
        days(game, 0, 8);
        assertFalse(t.getRegime().isEmpty(), "the trainer set what he advises");
        assertEquals(List.of(), TrainingMethods.changesHeWouldMake(game, mine, year), "and would change nothing");
        TrainingMethods.clear(mine);
        days(game, 8, 8);
        assertTrue(t.getRegime().isEmpty(), "the player cleared them: they stay cleared");
    }
}

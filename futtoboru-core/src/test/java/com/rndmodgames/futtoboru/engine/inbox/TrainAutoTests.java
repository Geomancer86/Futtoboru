package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TRAIN-AUTO: the trainer runs training on a standing policy. With the policy set the weekly plan is auto-picked by
 * the same rule AI clubs train by ({@link Training#aiTemplate}), deterministically; without it the secretary is left
 * to set the week himself (the prompt is not suppressed). The policy is an ordinary {@link DelegationPolicy}, so it
 * survives a save round-trip. A new 1888-89 game, seed 1888, the manager at Preston.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class TrainAutoTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private RandomSource root;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root); // the club has a trainer to run it
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private LocalDate monday() {
        return Training.weekStartOf(game.getGameDate()).toLocalDate();
    }

    @Test
    void withoutThePolicyTheSecretaryKeepsTheWeekAndNothingIsAutoPicked() {
        assertFalse(TrainingDelegate.isDelegated(game, preston), "training is the secretary's by default");
        assertNull(TrainingDelegate.applyWeekly(game, preston, monday(), rules()),
                "no auto pick while the secretary holds training");
    }

    @Test
    void whenDelegatedTheWeeklyTrainingIsAutoPickedDeterministicallyAndThePromptIsSuppressed() {
        TrainingRules rules = rules();
        LocalDate monday = monday();

        TrainingDelegate.delegate(game, preston, game.getGameDate());
        assertTrue(TrainingDelegate.isDelegated(game, preston), "training handed to the trainer");

        String expected = Training.aiTemplate(preston, monday, rules); // the trainer's rule-based pick
        assertNotNull(expected);

        String applied = TrainingDelegate.applyWeekly(game, preston, monday, rules);
        assertEquals(expected, applied, "the trainer picked the week by rule (the secretary is not asked)");
        assertEquals(expected, Training.of(preston).getTemplate(), "and the club's week is set to it");

        // deterministic: the same pick on a repeat, and in a fresh game with the same seed
        assertEquals(expected, TrainingDelegate.applyWeekly(game, preston, monday, rules), "a repeat picks the same");

        application.setSeed(1888L);
        SaveGame twin = NewGameFixture.newGame(application);
        StaffRoles.ensure(twin, twin.getGameDate(), application.random());
        Club other = twin.getCurrentClub();
        TrainingDelegate.delegate(twin, other, twin.getGameDate());
        String twinApplied = TrainingDelegate.applyWeekly(twin, other,
                Training.weekStartOf(twin.getGameDate()).toLocalDate(), rules());
        assertEquals(expected, twinApplied, "the same seed trains the same week");
    }

    @Test
    void theTrainingPolicySurvivesASaveRoundTrip() {
        TrainingDelegate.delegate(game, preston, game.getGameDate());
        assertNotNull(InboxDelegate.policyFor(game, preston, TrainingDelegate.SCOPE, TrainingDelegate.KEY),
                "the toggle wrote a training policy");

        String text = SaveCodec.encode(game, "TRAIN-AUTO", game.getGameDate());
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());

        List<DelegationPolicy> loaded = result.getGame().getDelegationPolicies();
        DelegationPolicy found = null;
        for (DelegationPolicy p : loaded) {
            if (TrainingDelegate.SCOPE.equals(p.getScope()) && TrainingDelegate.KEY.equals(p.getKey())) {
                found = p;
            }
        }
        assertNotNull(found, "the training policy is on the loaded save");
        assertEquals(DelegationPolicy.ROLE_TRAINER, found.getRole());
        assertTrue(found.isEnabled());
        assertTrue(TrainingDelegate.isDelegated(result.getGame(), result.getGame().getCurrentClub()),
                "and it still governs the loaded club");
    }
}

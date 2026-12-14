package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate;
import com.rndmodgames.futtoboru.engine.inbox.WhoRuns;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** WHO-RUNS (D93): the three who-runs lines follow the delegation state; the answer is asked once and is saved. */
class WhoRunsTests extends ScreenHarness {

    private static final LocalDateTime NOW = LocalDate.of(1965, 10, 4).atTime(10, 0);

    private final SaveGame game = new SaveGame();
    private final Club mine = new Club();

    private WhoRunsTests world() {
        mine.setId(game.getIdAllocator().nextId());
        mine.setName("Everton");
        game.getAllClubs().add(mine);
        Person owner = new Person();
        owner.setId(game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        game.setOwner(owner);
        game.setGameDate(NOW);
        return this;
    }

    private static List<String> kinds(List<WhoRuns.Line> lines) {
        List<String> out = new ArrayList<>();
        lines.forEach(l -> out.add(l.kind()));
        return out;
    }

    @Test
    void untouchedClubShowsThreeLinesAndATouchedSheetDropsItsOwn() {
        world();
        assertEquals(List.of("training", "sheet", "tactic"), kinds(WhoRuns.lines(game, mine)));
        mine.setTeamSheet(new TeamSheet(mine.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING)); // never the selector's
        assertEquals(List.of("training"), kinds(WhoRuns.lines(game, mine)));
        assertEquals(GameScreenId.TRAINING, WhoRuns.lines(game, mine).get(0).screen());
    }

    @Test
    void theAnswerHandsTrainingOverOrKeepsItAndIsAskedOnce() {
        world();
        assertTrue(WhoRuns.askPending(game));
        WhoRuns.answer(game, mine, true, NOW);
        assertFalse(WhoRuns.askPending(game));
        assertTrue(TrainingDelegate.isDelegated(game, mine));
        WhoRuns.Line training = WhoRuns.lines(game, mine).get(0);
        assertTrue(training.why().contains("handed"), training.why());
        assertEquals(GameScreenId.TRAINING, WhoRuns.takeBack(game, mine, training));
        assertFalse(TrainingDelegate.isDelegated(game, mine), "taking it back ends the standing policy");
        assertEquals(WhoRuns.MANAGER, game.getTrainingRunner());
        assertFalse(WhoRuns.askPending(game), "never asked twice");
    }

    @Test
    void theAnswerSurvivesASave() {
        world();
        WhoRuns.answer(game, mine, true, NOW);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "WHO-RUNS", game.getGameDate()));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(WhoRuns.TRAINER, loaded.getGame().getTrainingRunner());
        assertFalse(WhoRuns.askPending(loaded.getGame()));
    }

    @Test
    void theCardWithItsLinesAndTheQuestionFitsAndItsButtonsAct() {
        world();
        List<Boolean> answers = new ArrayList<>();
        List<String> taken = new ArrayList<>();
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                ManagerWeekCard card = new ManagerWeekCard(new ArrayList<>(), WhoRuns.lines(game, mine), true, s -> {
                }, l -> taken.add(l.kind()), answers::add);
                place(stage, size, card);
                assertFits(stage, card, where("who-runs card", size));
                assertNotNull(card.findActor(ManagerWeekCard.NAME + "-who-tactic"));
                ((com.badlogic.gdx.scenes.scene2d.ui.Button) card.findActor(ManagerWeekCard.NAME + "-ask-trainer")).toggle();
            } finally {
                stage.dispose();
            }
        }
        assertEquals(List.of(true, true), answers);
    }
}

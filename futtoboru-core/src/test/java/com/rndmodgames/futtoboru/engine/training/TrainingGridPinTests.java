package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TR-2: the week grid leaves a game whose grids are its templates' exactly as before. A new 1888-89 game (seed
 * 1888, Preston on his own hard plan, so his week goes through the grid too) trains 70 days, every club through
 * {@link Training#daily} and the drift step, twice: once on the path before TR-2 ({@link TrainingGrids#legacy}: the
 * plan's single sessions, no afternoons, no AI grid) and once as shipped with the one new AI behaviour (a hard club's
 * cup-week afternoons) off. The two save texts must be equal, byte for byte; with the afternoons on, they differ.
 * Relative, so any other change on develop moves both runs alike.
 *
 * <p>TR-IND: the legacy path has no individual work either; with the AI's individual work off (its men-at-once
 * numbers 0) the shipped path still saves the same text, and the TR-IND hook off ({@link IndividualTraining#off})
 * changes nothing. With the AI's work on, the text moves (AI clubs give individual work on purpose, D31).
 */
@Tag("slow") // D111: 70 s, over the 2 s of a per-merge test
class TrainingGridPinTests extends BaseTest {

    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    @AfterEach
    void clean() {
        TrainingGrids.legacy = false;
        IndividualTraining.off = false;
        TrainingTuning.reset();
    }

    private String seventyDays(boolean legacy, int hardAfternoons) {
        return seventyDays(legacy, hardAfternoons, 0, false);
    }

    private String seventyDays(boolean legacy, int hardAfternoons, int aiIndividual, boolean individualOff) {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        hardAfternoons(hardAfternoons, aiIndividual); // after the new game, which resets what was installed
        // FIX-R88 (R88-04): a cup week is only a week with a tie in it, so every club gets two ties in the 70 days
        long tieId = 9_000_000L;
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (int days : new int[] { 10, 40 }) {
                com.rndmodgames.futtoboru.data.Match tie = new com.rndmodgames.futtoboru.data.Match();
                tie.setId(tieId++);
                tie.setMatchType(com.rndmodgames.futtoboru.data.Match.CUP_MATCH);
                tie.setHomeClubId(club.getId());
                tie.setAwayClubId(club.getId() + 1_000_000L);
                tie.setMatchDateTime(game.getGameDate().plusDays(days));
                tie.setIsPlayed(false);
                club.getScheduledMatches().add(tie);
            }
        }
        TrainingGrids.legacy = legacy;
        IndividualTraining.off = individualOff;
        try {
            RandomSource root = application.random();
            StaffRoles.ensure(game, game.getGameDate(), root);
            Training.setPlan(game.getCurrentClub(), List.of("rest", "walking", "sprints", "ball-practice", "skipping",
                    "rest"), "hard");
            PlayerAttributeGenerator generator = new PlayerAttributeGenerator();
            for (int i = 0; i < 70; i++) {
                LocalDateTime today = game.getGameDate().plusDays(1);
                game.setGameDate(today);
                Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), root, null), today);
                for (Club club : ContractManager.uniqueClubs(game)) {
                    for (Player p : club.getPlayers()) {
                        TrainingDrift drift = Training.driftFor(game, club, p, today.toLocalDate(), trainingRules());
                        Training.noteDrift(club, generator.applyDailyAttributeChanges(p, today,
                                root.fork("training:" + p.getId() + ":" + today.toLocalDate()), drift));
                    }
                }
            }
            return SaveCodec.encode(game, "Pin", LocalDateTime.of(2000, 1, 1, 0, 0));
        } finally {
            TrainingGrids.legacy = false;
            IndividualTraining.off = false;
        }
    }

    /**
     * the shipped tuning with the hard clubs' cup-week afternoons set to {@code n} and the AI's men on individual work
     * at once to {@code men} (every profile) from the first day
     */
    private static void hardAfternoons(int n, int men) {
        List<TrainingTuning.Entry> entries = new ArrayList<>();
        for (TrainingTuning.Entry e : TrainingTuning.from(GameData.loadDefault())) {
            entries.add(e.key().equals("ai-hard-cup-afternoons")
                    ? new TrainingTuning.Entry(e.id(), e.group(), e.key(), n, e.text(), 1800, e.to())
                    : e.group().equals("individual") && e.key().startsWith("ai-men-")
                            ? new TrainingTuning.Entry(e.id(), e.group(), e.key(), men, e.text(), 1800, e.to())
                            : men > 0 && e.group().equals("individual") && e.key().equals("ai-low-condition")
                                    ? new TrainingTuning.Entry(e.id(), e.group(), e.key(), 101, e.text(), 1800,
                                            e.to()) // every fit man is "short of condition": work surely given
                                    : e);
        }
        TrainingTuning.install(entries);
    }

    @Test
    void seventyDaysOfTemplateGridsSaveTheSameTextAsBeforeTheGrid() {
        String before = seventyDays(true, 0);
        String grid = seventyDays(false, 0);
        assertEquals(before.length(), grid.length(), "the same save length");
        assertEquals(before, grid, "70 days of training save byte for byte as on the path before TR-2");
    }

    @Test
    void theHardClubsCupWeekAfternoonsAreTheOnlyNewWork() {
        String before = seventyDays(true, 2);
        assertNotEquals(before, seventyDays(false, 2), "hard AI clubs walk twice a day in a cup week (D31, TR-6a)");
    }

    @Test
    void withoutIndividualWorkTheShippedPathSavesTheSameText() {
        String off = seventyDays(false, 0, 0, true);
        assertEquals(off, seventyDays(false, 0, 0, false), "TR-IND with no man on work changes nothing");
        assertEquals(seventyDays(true, 0, 0, false), off, "and both equal the path before TR-2");
    }

    @Test
    void theAisIndividualWorkIsTheOnlyNewIndividualWork() {
        String off = seventyDays(false, 0, 2, true);
        assertNotEquals(off, seventyDays(false, 0, 2, false), "AI clubs give men work of their own (D31)");
    }
}

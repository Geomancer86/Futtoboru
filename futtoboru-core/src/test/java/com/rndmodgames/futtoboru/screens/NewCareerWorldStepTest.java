package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.RealismPreset;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NG-WORLD (DIV-02, DIV-03), headless: the World step of New Career shows the world seed (the drawn one), a typed
 * seed is badged in the summary and a roll clears the badge; the season step shows the research depth word and its
 * "why" line; the seed row stays inside the stage at 1280x720 and 960x540.
 */
@Tag("slow")
class NewCareerWorldStepTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    @Test
    void theWorldStepOffersTheSeedAndTheSeasonItsResearchDepth() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            long drawn = application.getSeed();
            assertEquals(Long.toString(drawn), screen.seedField().getText(), "the seed the session drew");
            assertEquals(Long.valueOf(drawn), screen.choices().seed());
            assertFalse(screen.choices().seedTyped());

            // the season step: "Well researched" with its why line
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            layout(screen.stage(), 1280, 720);
            Label word = screen.stage().getRoot().findActor("research-word");
            assertNotNull(word, "the research depth word");
            assertEquals(LanguageModLoader.getValue("research_depth_4"), word.getText().toString());
            Label why = screen.stage().getRoot().findActor("research-why");
            assertNotNull(why, "the why line");
            assertTrue(why.getText().toString().contains("35"), why.getText().toString());

            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                Actor row = screen.stage().getRoot().findActor("seed-row");
                assertNotNull(row, "the seed row");
                assertNotNull(screen.stage().getRoot().findActor("seed-roll"), "the dice");
                float right = row.localToStageCoordinates(new Vector2(row.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the seed row ends at " + right);
                assertNull(screen.stage().getRoot().findActor("seed-badge"), "no badge for the drawn seed");
            }

            // typing a seed: chosen, badged
            screen.seedField().setText("424242");
            screen.seedField().fire(new ChangeEvent());
            assertEquals(Long.valueOf(424242L), screen.choices().seed());
            assertTrue(screen.choices().seedTyped());
            assertNotNull(screen.stage().getRoot().findActor("seed-badge"), "a typed seed is badged");

            // the dice: a fresh seed, not a typed one
            Actor roll = screen.stage().getRoot().findActor("seed-roll");
            roll.fire(new ChangeEvent());
            assertNotEquals(Long.valueOf(424242L), screen.choices().seed());
            assertEquals(screen.seedField().getText(), Long.toString(screen.choices().seed()));
            assertFalse(screen.choices().seedTyped());
            assertNull(screen.stage().getRoot().findActor("seed-badge"));

            // clearing the field keeps the rolled seed, untyped
            Long rolled = screen.choices().seed();
            screen.seedField().setText("");
            screen.seedField().fire(new ChangeEvent());
            assertEquals(rolled, screen.choices().seed());
            assertFalse(screen.choices().seedTyped());
        } finally {
            screen.dispose();
        }
    }

    /** SET-PRESET: one dial, Historical picked with its why line; a preset moves the inflation row, a hand change is Custom */
    @Test
    void theRealismPresetDialSetsTheRowsBelowIt() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                ShellChoice dial = screen.stage().getRoot().findActor("preset-dial");
                assertNotNull(dial, "the preset dial");
                float right = dial.localToStageCoordinates(new Vector2(dial.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the dial ends at " + right);
            }
            ShellChoice dial = screen.stage().getRoot().findActor("preset-dial");
            ShellChoice inflation = screen.stage().getRoot().findActor("inflation-choice");
            Label why = screen.stage().getRoot().findActor("preset-why");
            assertEquals(RealismPreset.HISTORICAL.ordinal(), dial.selected(), "Historical, already picked");
            assertEquals(LanguageModLoader.getValue("newgame_preset_historical_why"), why.getText().toString());
            assertEquals(indexOf(Inflation.HISTORICAL), inflation.selected());
            assertNull(screen.stage().getRoot().findActor("preset-badge"), "the default is not badged");

            // Balanced: the inflation row below moves to Reduced, the why line follows, the summary badges it
            dial.button(RealismPreset.BALANCED.ordinal()).setChecked(true);
            dial.button(RealismPreset.BALANCED.ordinal()).fire(new ChangeEvent());
            assertEquals(RealismPreset.BALANCED, screen.choices().preset());
            assertEquals(indexOf(Inflation.REDUCED), inflation.selected());
            assertEquals(Inflation.REDUCED, Inflation.selectedId());
            assertEquals(LanguageModLoader.getValue("newgame_preset_balanced_why"), why.getText().toString());
            assertNotNull(screen.stage().getRoot().findActor("preset-badge"), "Balanced is badged");

            // a hand change of the inflation row: the dial turns to Custom
            inflation.button(indexOf(Inflation.OFF)).setChecked(true);
            inflation.button(indexOf(Inflation.OFF)).fire(new ChangeEvent());
            assertEquals(RealismPreset.CUSTOM, screen.choices().preset());
            assertEquals(RealismPreset.CUSTOM.ordinal(), dial.selected());
            assertEquals(Inflation.OFF, Inflation.selectedId());

            // back to Historical
            screen.pickPreset(RealismPreset.HISTORICAL.ordinal());
            assertEquals(indexOf(Inflation.HISTORICAL), inflation.selected());
            assertNull(screen.stage().getRoot().findActor("preset-badge"));
        } finally {
            Inflation.select(Inflation.DEFAULT);
            screen.dispose();
        }
    }

    /**
     * E06-PLUMB, E06-FLIP (D53): the world's match engine, New (the ECS engine) by default, Classic (the legacy instant
     * result) still a pick, badged as not the default; each mode has its one-line why; inside 1280x720 and 2560x1440
     */
    @Test
    void theEngineRowChoosesTheWorldsMatchEngine() {
        MatchEngines.select(MatchEngine.INSTANT);
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                ShellChoice engine = screen.stage().getRoot().findActor("engine-choice");
                assertNotNull(engine, "the engine row");
                float right = engine.localToStageCoordinates(new Vector2(engine.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the engine row ends at " + right);
                for (String name : new String[] { "engine-why", "engine-hint" }) {
                    Label line = screen.stage().getRoot().findActor(name);
                    assertNotNull(line, name);
                    float lineRight = line.localToStageCoordinates(new Vector2(line.getWidth(), 0)).x;
                    assertTrue(lineRight <= size[0] + EPS, size[0] + ": " + name + " ends at " + lineRight);
                    float lineLeft = line.localToStageCoordinates(new Vector2(0, 0)).x;
                    assertTrue(lineLeft >= -EPS, size[0] + ": " + name + " starts at " + lineLeft);
                }
            }
            ShellChoice engine = screen.stage().getRoot().findActor("engine-choice");
            Label why = screen.stage().getRoot().findActor("engine-why");
            assertEquals(1, engine.selected(), "New, the default since D53");
            assertTrue(screen.choices().ecsEngine());
            assertEquals(LanguageModLoader.getValue("newcareer_engine_why_ecs"), why.getText().toString());
            assertNull(screen.stage().getRoot().findActor("engine-badge"), "the default is not badged");

            engine.button(0).setChecked(true);
            engine.button(0).fire(new ChangeEvent());
            assertFalse(screen.choices().ecsEngine(), "Classic, the legacy mode, is still a pick");
            assertEquals(LanguageModLoader.getValue("newcareer_engine_why_instant"), why.getText().toString());
            assertNotNull(screen.stage().getRoot().findActor("engine-badge"), "Classic is badged");

            screen.pickEngine(1);
            assertTrue(screen.choices().ecsEngine());
            assertEquals(LanguageModLoader.getValue("newcareer_engine_why_ecs"), why.getText().toString());
            assertNull(screen.stage().getRoot().findActor("engine-badge"));
        } finally {
            MatchEngines.reset();
            screen.dispose();
        }
    }

    /** W-01: the world setting row: Historical by default, a pick is badged and turns the dial to Custom, B is greyed */
    @Test
    void theWorldModeDialIsFixedPerCareerAndBadged() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                ShellChoice mode = screen.stage().getRoot().findActor("world-mode-dial");
                assertNotNull(mode, "the world setting dial");
                float right = mode.localToStageCoordinates(new Vector2(mode.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the dial ends at " + right);
                ShellChoice preset = screen.stage().getRoot().findActor("preset-dial");
                float pr = preset.localToStageCoordinates(new Vector2(preset.getWidth(), 0)).x;
                assertTrue(pr <= size[0] + EPS, size[0] + ": the five-way preset dial ends at " + pr);
            }
            ShellChoice mode = screen.stage().getRoot().findActor("world-mode-dial");
            assertEquals(WorldMode.HISTORICAL.ordinal(), mode.selected());
            assertNull(screen.stage().getRoot().findActor("world-mode-badge"));
            assertTrue(screen.divergenceGuidedAllowed());

            screen.pickWorldMode(WorldMode.LIVING_HISTORY.ordinal());
            assertEquals(WorldMode.LIVING_HISTORY, screen.choices().worldMode());
            assertEquals(RealismPreset.CUSTOM, screen.choices().preset(), "a hand pick is Custom");
            assertFalse(screen.divergenceGuidedAllowed(), "option B is greyed under Living History");
            Label why = screen.stage().getRoot().findActor("world-mode-why");
            assertTrue(why.getText().toString().contains(LanguageModLoader.getValue("world_mode_living_sub")));
            assertNotNull(screen.stage().getRoot().findActor("world-mode-badge"), "badged in the summary");

            // the preset sets the mode: Sandbox preset, then back to Historical
            screen.pickPreset(RealismPreset.SANDBOX.ordinal());
            assertEquals(WorldMode.SANDBOX, screen.choices().worldMode());
            assertEquals(RealismPreset.SANDBOX, screen.choices().preset());
            screen.pickPreset(RealismPreset.HISTORICAL.ordinal());
            assertEquals(WorldMode.HISTORICAL, screen.choices().worldMode());
            assertNull(screen.stage().getRoot().findActor("world-mode-badge"));
        } finally {
            Inflation.select(Inflation.DEFAULT);
            screen.dispose();
        }
    }

    /** W-11: the Sandbox preset opens the rule book at New Career; it fits 1280x720 and 2560x1440; a pick is kept */
    @Test
    void theSandboxPresetOpensTheRuleBook() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            layout(screen.stage(), 1280, 720);
            Group holder = screen.stage().getRoot().findActor("rule-book");
            assertEquals(0, holder.getChildren().size, "no rule book outside Sandbox");

            screen.pickPreset(RealismPreset.SANDBOX.ordinal());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                layout(screen.stage(), size[0], size[1]);
                assertTrue(holder.getChildren().size > 0, "the rule book is on the page");
                String id = com.rndmodgames.futtoboru.engine.era.SandboxRules.rows().get(0).id();
                for (String name : new String[] { "rulebook-row-" + id, "rulebook-pick-" + id,
                        com.rndmodgames.futtoboru.tables.authority.RuleBookPanel.FLOORS }) {
                    Actor actor = screen.stage().getRoot().findActor(name);
                    assertNotNull(actor, name);
                    float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + EPS, size[0] + ": " + name + " ends at " + right);
                }
            }
            var first = com.rndmodgames.futtoboru.engine.era.SandboxRules.rows().get(0);
            ShellChoice pick = screen.stage().getRoot().findActor("rulebook-pick-" + first.id());
            pick.button(3).setChecked(true);
            pick.button(3).fire(new ChangeEvent());
            assertEquals(com.rndmodgames.futtoboru.engine.era.SandboxRules.Mode.NEVER,
                    screen.choices().sandboxPicks().get(first).mode(), "never, in words");

            screen.pickPreset(RealismPreset.HISTORICAL.ordinal());
            assertEquals(0, holder.getChildren().size, "the rule book goes with Sandbox");
        } finally {
            Inflation.select(Inflation.DEFAULT);
            screen.dispose();
        }
    }

    /** W-10: the rule book carries the "hazards on/off" tick (off by default); it fits 1280x720 and 2560x1440 and sets the pick */
    @Test
    void theRuleBookHasTheHazardsTick() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            screen.pickPreset(RealismPreset.SANDBOX.ordinal());
            assertFalse(screen.choices().sandboxPicks().hazards(), "off by default");
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                layout(screen.stage(), size[0], size[1]);
                Actor tick = screen.stage().getRoot()
                        .findActor(com.rndmodgames.futtoboru.tables.authority.RuleBookPanel.HAZARDS);
                assertNotNull(tick, "the hazards tick");
                float right = tick.localToStageCoordinates(new Vector2(tick.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the tick ends at " + right);
            }
            com.kotcrab.vis.ui.widget.VisCheckBox tick = screen.stage().getRoot()
                    .findActor(com.rndmodgames.futtoboru.tables.authority.RuleBookPanel.HAZARDS);
            tick.setChecked(true);
            tick.fire(new ChangeEvent());
            assertTrue(screen.choices().sandboxPicks().hazards(), "the pick is kept");
        } finally {
            Inflation.select(Inflation.DEFAULT);
            screen.dispose();
        }
    }

    /** DIFF-01: the difficulty row: Normal by default, a live table of the modifier rows in words, badged when not Normal */
    @Test
    void theDifficultyRowShowsItsModifierRowsLive() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                for (String name : new String[] { "difficulty-dial", "difficulty-why", "difficulty-table" }) {
                    Actor actor = screen.stage().getRoot().findActor(name);
                    assertNotNull(actor, name);
                    float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + EPS, size[0] + ": " + name + " ends at " + right);
                }
            }
            ShellChoice dial = screen.stage().getRoot().findActor("difficulty-dial");
            assertEquals(com.rndmodgames.futtoboru.system.newgame.Difficulty.NORMAL.ordinal(), dial.selected());
            assertNull(screen.stage().getRoot().findActor("difficulty-badge"), "Normal is not badged");
            Group table = screen.stage().getRoot().findActor("difficulty-table");
            int rows = com.rndmodgames.futtoboru.system.newgame.DifficultyMods.rows().size();
            assertEquals(rows * 3, table.getChildren().size, "name, value and label per row");
            assertFalse(labels(table).contains(LanguageModLoader.getValue("difficulty_label_aid")), "no label on Normal");

            screen.pickDifficulty(com.rndmodgames.futtoboru.system.newgame.Difficulty.EASY.ordinal());
            assertEquals(com.rndmodgames.futtoboru.system.newgame.Difficulty.EASY, screen.choices().difficulty());
            assertEquals(com.rndmodgames.futtoboru.system.newgame.Difficulty.EASY.ordinal(), dial.selected());
            assertTrue(labels(table).contains(LanguageModLoader.getValue("difficulty_label_aid")), "Game aid on Easy");
            assertTrue(labels(table).contains("one band kinder"));
            Label why = screen.stage().getRoot().findActor("difficulty-why");
            assertTrue(why.getText().toString().contains(LanguageModLoader.getValue("difficulty_easy_sub")));
            assertNotNull(screen.stage().getRoot().findActor("difficulty-badge"), "Easy is badged in the summary");

            screen.pickDifficulty(com.rndmodgames.futtoboru.system.newgame.Difficulty.HARD.ordinal());
            assertTrue(labels(table).contains(LanguageModLoader.getValue("difficulty_label_burden")), "Game burden on Hard");
            assertEquals(rows * 3, table.getChildren().size, "the table is rebuilt, not grown");

            screen.pickDifficulty(com.rndmodgames.futtoboru.system.newgame.Difficulty.NORMAL.ordinal());
            assertNull(screen.stage().getRoot().findActor("difficulty-badge"));
        } finally {
            screen.dispose();
        }
    }

    private static java.util.List<String> labels(Group group) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Actor child : group.getChildren()) {
            if (child instanceof Label label) {
                out.add(label.getText().toString());
            }
        }
        return out;
    }

    private static int indexOf(String mode) {
        return java.util.Arrays.asList(Inflation.MODES).indexOf(mode);
    }

    private static void layout(Stage stage, int w, int h) {
        stage.getViewport().update(w, h, true);
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    /** WORLD-AIONLY: the Abroad group is on the World step of the England 1965-66 start, not tickable, and fits */
    @Test
    void theAbroadGroupFitsAndIsNotTickable() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            int index = -1;
            for (int i = 0; i < screen.seasonOptions().size(); i++) {
                if ("1965-66".equals(screen.seasonOptions().get(i).season().getDataId())) {
                    index = i;
                }
            }
            assertTrue(index >= 0, "the 1965-66 card");
            screen.pickSeasonAt(index);
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                Actor card = screen.stage().getRoot().findActor("abroad-argentina");
                assertNotNull(card, "Argentina in the Abroad group");
                assertTrue(((com.badlogic.gdx.scenes.scene2d.ui.Button) card).isDisabled());
                float right = card.localToStageCoordinates(new Vector2(card.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the card ends at " + right);
            }
            assertFalse(screen.choices().countries().stream().anyMatch(c -> "argentina".equals(c.getDataId())));
        } finally {
            screen.dispose();
        }
    }
}

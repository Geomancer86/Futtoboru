package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.foreign.AiSquads;
import com.rndmodgames.futtoboru.engine.foreign.DetailChanges;
import com.rndmodgames.futtoboru.engine.foreign.DetailCrossing;
import com.rndmodgames.futtoboru.engine.foreign.DetailMaterialiser;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-11 (D46): the World tab's "Leagues and detail" section at 1280x720 and 960x540: Raise on a background league
 * asks for a change shown as pending ("From 1896: Scores to Squads"); it applies on the opening day of that season,
 * not the day before, and the ledger under the rows shows it. No raw keys, nothing scrolls sideways.
 */
@Tag("slow")
class SettingsLeagueDetailLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { UiScale.AUTO, 1f, 960, 540 } };
    private static final String ARG = ForeignLeagues.ARGENTINA;
    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void restore() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void aDetailChangeAppliesOnTheRightDayAndTheLedgerShowsIt() {
        SaveGame before = application.getCurrentGame();
        try {
            SaveGame game = new SaveGame();
            game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            Season season = new Season();
            season.setStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            WorldOptions.record(game, season, "ecs");
            game.setSeed(11L);
            LocalDate day = LocalDate.of(1895, 6, 1);
            game.setGameDate(day.atStartOfDay());
            application.setCurrentGame(game);

            // the section lists Argentina at Scores, the ledger empty; Raise asks for Squads from the next season
            onTab(texts -> {
                assertTrue(texts.contains(LanguageModLoader.getValue("ld11_section")), "the section");
                assertTrue(texts.contains(LanguageModLoader.getValue("ld11_ledger_empty")), "an empty ledger");
                assertTrue(texts.contains(LeagueDetailWords.detailWithStars(Detail.SCORES)), "Scores with its stars");
            }, null);
            onTab(null, settings -> {
                VisTextButton raise = settings.stage().getRoot().findActor("ld11-raise-" + ARG);
                assertNotNull(raise, "a Raise button for Argentina");
                assertFalse(raise.isDisabled());
                raise.fire(new ChangeListener.ChangeEvent());
            });
            DetailChange c = DetailChanges.pending(game, ARG);
            assertNotNull(c, "the press asked for a change");
            assertEquals("squads", c.getTo());
            assertEquals(1896, c.getSeason());
            String pendingLine = DetailChanges.pendingLine(c);
            assertTrue(pendingLine.startsWith("From 1896: "), pendingLine);
            onTab(texts -> {
                assertTrue(texts.contains(pendingLine), "the row says when it applies");
                assertTrue(texts.stream().anyMatch(t -> t.contains(LanguageModLoader.format("ld11_ledger_waits", "1896"))),
                        "the ledger lists it as waiting");
            }, null);

            // the day before the 1896 opening nothing changes; on the opening day it applies
            LocalDate opening = ForeignLeagueManifest.entry(ARG).rules().opening(1896);
            assertTrue(DetailChanges.daily(game, opening.minusDays(1), () -> env(game, 1896)).isEmpty());
            assertNull(c.getApplied());
            game.setGameDate(opening.atStartOfDay());
            assertEquals(List.of(c), DetailChanges.daily(game, opening, () -> env(game, 1896)));
            assertEquals(opening, c.getApplied());
            assertEquals(Detail.SQUADS, DetailChanges.current(game, ARG));

            String ledgerLine = DetailChanges.ledgerLine(c);
            assertTrue(ledgerLine.startsWith(GameFormat.longDate(opening)), ledgerLine);
            onTab(texts -> {
                assertTrue(texts.contains(ledgerLine), "the ledger shows the applied change: " + ledgerLine);
                assertTrue(texts.contains(LeagueDetailWords.detailWithStars(Detail.SQUADS)), "Argentina at Squads");
                assertFalse(texts.contains(pendingLine), "nothing pending any more");
            }, null);
        } finally {
            application.setCurrentGame(before);
        }
    }

    private static DetailCrossing.Env env(SaveGame game, int year) {
        return new DetailCrossing.Env(RandomSource.seeded(year), null,
                new DetailMaterialiser.FullWorld(LocalDate.of(year, 7, 1), c -> NAMES, id -> null, (c, p) -> false),
                DetailMaterialiser.NOBODY);
    }

    /** builds the World tab at both sizes, checks it fits, then hands the texts and/or the screen to the checks */
    private void onTab(Consumer<Set<String>> textsCheck, Consumer<SettingsScreen> screenCheck) {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                settings.resize(w, h);
                settings.render(1 / 60f);
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), w + "x" + h, texts);
                if (textsCheck != null) {
                    textsCheck.accept(texts);
                }
                if (screenCheck != null) {
                    screenCheck.accept(settings);
                    return; // a press changes the game: once is enough
                }
            } finally {
                settings.dispose();
            }
        }
    }

    private static void check(Actor actor, String where, Set<String> texts) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            texts.add(label.getText().toString());
            assertFalse(label.getText().toString().matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"),
                    where + ": raw key " + label.getText());
        }
        // the stage's own overflow scroll (UiScale.addOverflowScroll) holds the 960-wide window and may scroll at a
        // 960x540 stage by design; every pane inside the window must not
        if (actor instanceof ScrollPane pane && pane.getActor() != null && pane.getParent() != pane.getStage().getRoot()) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, texts);
            }
        }
    }
}

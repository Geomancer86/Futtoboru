package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalStandIn;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.OrderState;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.review.WireframeSvg;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable;
import com.rndmodgames.futtoboru.tables.tactics.TacticSheetScreenTable;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TACUI-SHOT (FUT-07 card 8, D95): the producer's contact sheet of the Tactics screen without a window. Lays out the
 * real tables headless (no GL), draws every actor as an SVG wireframe ({@link WireframeSvg}) and writes
 * {@code target/tactics-shots/<view>_<w>x<h>.svg} plus a text dump of each view's words ({@code <view>.txt}). The page
 * that wraps them is made by hand from these files. Not an assertion test: it only needs every view to build.
 * Output folder override: {@code -Dtacticsshots.dir=...}.
 */
@ReviewDump(minutes = 20)
class TacticsShotReviewDumpTest extends ScreenHarness {

    private static final Path OUT = Path.of(System.getProperty("tacticsshots.dir", "target/tactics-shots"));
    /** 1280x720 at scale 1; 2560x1440 at scale 2 (what Auto picks there) */
    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static final List<String> failed = new ArrayList<>();

    @AfterAll
    static void report() throws IOException {
        Files.createDirectories(OUT);
        Files.writeString(OUT.resolve("_failed.txt"), String.join("\n", failed), StandardCharsets.UTF_8);
        Career1965.finish();
    }

    /** a view: builds its actor on a fresh stage at a window size and returns the height it asks for (0 = the window's) */
    private interface View {
        Actor build(Stage stage, float[] size);
    }

    private void shoot(String name, boolean content, String backdrop, View view) {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                Actor a = view.build(stage, size);
                if (content) { // the game's content panel; taller than the window when the sheet is (it scrolls there)
                    place(stage, size, a);
                    float asks = a instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout l ? l.getPrefHeight() : 0f;
                    float gap = UiTheme.size("game.gap");
                    float worldH = stage.getHeight();
                    if (asks + 2 * gap > worldH) {
                        stage.dispose();
                        stage = stage();
                        a = view.build(stage, size);
                        ScreenViewport vp = (ScreenViewport) stage.getViewport();
                        vp.setUnitsPerPixel(1f / size[2]);
                        vp.setScreenSize((int) size[0], (int) Math.ceil((asks + 2 * gap) * size[2]));
                        vp.update((int) size[0], (int) Math.ceil((asks + 2 * gap) * size[2]), true);
                        stage.getRoot().clear();
                        place(stage, new float[] { size[0], (float) Math.ceil((asks + 2 * gap) * size[2]), size[2] }, a);
                    }
                }
                String file = name + "_" + (int) size[0] + "x" + (int) size[1] + ".svg";
                int pixelH = Math.round(stage.getHeight() * size[2]);
                Files.createDirectories(OUT);
                Files.writeString(OUT.resolve(file), WireframeSvg.of(stage, (int) size[0], pixelH, backdrop),
                        StandardCharsets.UTF_8);
                if (size == WINDOWS[0]) {
                    StringBuilder words = new StringBuilder();
                    words(stage.getRoot(), words);
                    Files.writeString(OUT.resolve(name + ".txt"), words, StandardCharsets.UTF_8);
                }
            } catch (IOException | RuntimeException | AssertionError e) {
                failed.add(name + " " + (int) size[0] + ": " + e);
            } finally {
                stage.dispose();
            }
        }
    }

    private static void words(Actor a, StringBuilder sb) {
        if (!a.isVisible()) {
            return;
        }
        if (a instanceof Label l && l.getText().length() > 0) {
            sb.append(l.getText()).append('\n');
        } else if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton b) {
            sb.append("[button] ").append(b.getText()).append('\n');
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                words(c, sb);
            }
        }
    }

    private static TacticSheetScreenTable sheet(SaveGame game, Club club, Path dir) {
        TacticSheetScreenTable s = new TacticSheetScreenTable(null);
        s.setFilesDir(dir.toFile());
        s.show(game, club, null);
        return s;
    }

    @Test
    void shoot1888CaptainsBook() throws IOException {
        DatabaseLoader.chooseStartSeason(null);
        SaveGame game = NewGameFixture.newGame(application);
        Path dir = Files.createTempDirectory("tacshot");
        shoot("1888-captains-book", true, "#1f2a24", (stage, size) -> sheet(game, game.getCurrentClub(), dir));
        shoot("empty-state-no-game", true, "#1f2a24", (stage, size) -> sheet(null, null, dir));
        shoot("empty-state-between-jobs", true, "#1f2a24", (stage, size) -> sheet(game, null, dir));
        Club bare = new Club();
        bare.setPlayers(new ArrayList<>());
        shoot("empty-state-no-squad", true, "#1f2a24", (stage, size) -> sheet(game, bare, dir));
    }

    @Test
    void shoot1965SheetsAndBoards() throws IOException {
        Career1965 run = Career1965.start();
        Path dir = Files.createTempDirectory("tacshot");
        SaveGame game = run.game;
        shoot("1965-team-sheet", true, "#1f2a24", (stage, size) -> sheet(game, game.getCurrentClub(), dir));
        // the national side, 1966: a stand-in club made as the national desk makes it
        LocalDate day = LocalDate.of(1966, 3, 2);
        game.setGameDate(day.atTime(8, 0));
        CallUps.Fixture f = new CallUps.Fixture("tacshot-england", day, "england", "scotland", null, "friendly");
        NationalMatchDay.Sides sides = NationalMatchDay.sides(game, f);
        assertNotNull(sides, "England can field a side");
        Tactic start = NationalMatchScreenTable.startTactic(null, "england", day);
        Club side = NationalStandIn.of("england", null, CallUps.countryName("england"), sides.home(), start, null,
                day.atTime(15, 0));
        TacticLibrary.ensure(side, game.getGameDate());
        shoot("national-sheet", true, "#1f2a24", (stage, size) -> sheet(game, side, dir));

        // the orders pop-out of the watch screen (MatchWatchView.openOrders), on the 1965 modern book
        shoot("orders-popout", false, "#2b3a2b", (stage, size) -> {
            VisTable pop = new VisTable();
            pop.setName(WireframeSvg.PAPER);
            pop.setBackground(new com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable());
            pop.pad(UiTheme.space("md"));
            OrdersGrid grid = new OrdersGrid(0, 30, false, false, "ticker.ink", "ticker.ink.soft", c -> { }, 1965,
                    "england", false, true);
            grid.refresh(new OrderState(0, 0, TeamInstruction.NONE.ordinal(), -1, -1, -1));
            pop.add(grid).growX().row();
            pop.add(new com.kotcrab.vis.ui.widget.VisTextButton(LanguageModLoader.getValue("watch_orders_close")))
                    .growX().padTop(UiTheme.space("xs"));
            ScreenViewport vp = (ScreenViewport) stage.getViewport();
            vp.setUnitsPerPixel(1f / size[2]);
            vp.update((int) size[0], (int) size[1], true);
            stage.addActor(pop);
            float w = Math.min(UiTheme.size("ticker.w") * 1.25f, stage.getWidth() * 0.6f);
            pop.setWidth(w);
            pop.pack();
            pop.setWidth(Math.max(w, pop.getWidth()));
            pop.validate();
            float[] at = PauseMenu.position(stage.getWidth(), stage.getHeight(), UiTheme.size("ticker.w"),
                    pop.getWidth(), pop.getHeight());
            pop.setPosition(at[0], at[1]);
            settle(stage);
            return pop;
        });

        // the substitute board (TB-10b), the 1965 first eleven with the bench
        Club club = game.getCurrentClub();
        TeamSheet ts = TeamSheets.standing(club);
        List<Long> bench = new ArrayList<>();
        for (var p : TeamSheets.squadById(club).values()) {
            if (!ts.isSelected(p.getId()) && bench.size() < 5) {
                bench.add(p.getId());
            }
        }
        ts.setBench(new ArrayList<>(bench));
        SubstituteMenu.State state = SubstituteMenu.of(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), List.of(0, 1, 2, 3, 4),
                (slot, place) -> null, s -> "man " + s, p -> "bench " + p);
        shoot("substitute-board", false, "#2b3a2b", (stage, size) -> {
            VisTable pop = new VisTable();
            pop.setName(WireframeSvg.PAPER);
            pop.setBackground(new com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable());
            SubstituteBoard.pop(pop, new TacticBoardPanel(
                    new SubstituteBoard(club, ts, day, () -> state, (s, p) -> { }), null), () -> { });
            ScreenViewport vp = (ScreenViewport) stage.getViewport();
            vp.setUnitsPerPixel(1f / size[2]);
            vp.update((int) size[0], (int) size[1], true);
            stage.addActor(pop);
            SubstituteBoard.layout(pop, stage.getWidth(), stage.getHeight());
            settle(stage);
            return pop;
        });
    }
}

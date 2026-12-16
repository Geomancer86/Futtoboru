package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.CollapsibleWidget;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.SlimGauge;
import com.rndmodgames.futtoboru.ui.SquadRow;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** TB-R3: the squad rows, the slim gauges and the inspector card, alone and on the tactics screen at three sizes. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class TacticBoardPanelsTest extends ScreenHarness {

    private static final float[][] SCREENS = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };
    private static final File SHOTS = new File("C:/git/futtoboru-private/tactics-ui/shots-tb-r3");

    // ------------------------------------------------------------------------------------------ SquadRow

    @Test
    void aSquadRowShowsHoverSelectedAndLiftedInTheirOrder() {
        SquadRow row = new SquadRow("CF", "E. Marsland", null, 4, false, false);
        assertEquals(SquadRow.State.NORMAL, row.state());
        assertEquals("CF", row.placeWord());
        assertEquals("E. Marsland", row.nameText());
        assertEquals(4, row.band());
        assertTrue(row.getBackground() == null, "a plain row has no surface");
        row.setHover(true);
        assertEquals(SquadRow.State.HOVER, row.state());
        assertNotNull(row.getBackground(), "hover is the lighter surface");
        row.setSelected(true);
        assertEquals(SquadRow.State.SELECTED, row.state(), "selected beats hover");
        assertEquals(1f, row.getColor().a, 1e-4);
        row.setLifted(true);
        assertEquals(SquadRow.State.LIFTED, row.state(), "lifted beats selected");
        assertEquals(UiTheme.size("board.lifted.alpha.pct") / 100f, row.getColor().a, 1e-4, "the lifted row fades");
        row.setLifted(false);
        row.setSelected(false);
        row.setHover(false);
        assertEquals(SquadRow.State.NORMAL, row.state());
        assertEquals(1f, row.getColor().a, 1e-4);
    }

    @Test
    void aSquadRowKeepsItsHeightAndCutsALongName() {
        Stage stage = stage();
        try {
            SquadRow row = new SquadRow("GK", "A very long name that cannot fit the list the pane gives it at all", null,
                    0, true, true);
            com.badlogic.gdx.scenes.scene2d.ui.Table t = new com.badlogic.gdx.scenes.scene2d.ui.Table();
            t.add(row).width(UiTheme.size("tactics.squad.min.w")).height(UiTheme.size("board.row.h"));
            t.setSize(UiTheme.size("tactics.squad.min.w"), UiTheme.size("board.row.h"));
            stage.addActor(t);
            settle(stage);
            assertEquals(UiTheme.size("board.row.h"), row.getHeight(), EPS);
            assertTrue(row.getPrefWidth() <= UiTheme.size("tactics.squad.min.w") + EPS, "the name never asks for more");
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------ SlimGauge

    @Test
    void aSlimGaugeFillsByTheStarsItIsSureOf() {
        assertEquals(0f, SlimGauge.fillOf(null), 0f);
        assertEquals(0f, SlimGauge.fillOf(PerceptionStars.NONE), 0f);
        assertEquals(0.6f, SlimGauge.fillOf(new PerceptionStars.Rating(true, 6, 6)), 1e-4);
        assertEquals(0.4f, SlimGauge.fillOf(new PerceptionStars.Rating(true, 4, 8)), 1e-4, "an unsure reading: what he is sure of");
        assertEquals(1f, SlimGauge.fillOf(new PerceptionStars.Rating(true, 10, 10)), 0f);
        SlimGauge g = new SlimGauge("Fit", "good", new PerceptionStars.Rating(true, 8, 8));
        assertEquals("Fit", g.labelLabel().getText().toString());
        assertEquals("good", g.wordLabel().getText().toString());
        assertEquals(0.8f, g.fill(), 1e-4);
    }

    // ------------------------------------------------------------------------------------------ the screen

    @Test
    void thePanelsFitEverySizeReadInWordsAndFoldAndSaveShots(@TempDir Path dir) throws Exception {
        SHOTS.mkdirs();
        for (float[] size : SCREENS) {
            LocalDate day = LocalDate.of(1965, 9, 4);
            SaveGame game = NewGameFixture.newGame(application);
            TeamSheets.standing(game.getCurrentClub());
            game.setGameDate(day.atTime(8, 0));
            Club club = game.getCurrentClub();
            Stage stage = stage();
            try {
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, club, null);
                place(stage, size, sheet);
                String where = where("panels", size);
                TacticBoardPanel panel = sheet.findActor(TacticBoardPanel.NAME);
                assertNotNull(panel, where);
                panel.select(1);
                settle(stage);
                assertFits(stage, sheet, where);

                List<SquadRow> rows = collect(panel, SquadRow.class);
                assertFalse(rows.isEmpty(), where + ": the squad has rows");
                float lastY = Float.MAX_VALUE;
                for (SquadRow r : rows) { // clean rows: one under the other, none over another, the height of the grid
                    float[] b = bounds(r);
                    assertTrue(b[3] <= lastY + EPS, where + ": row " + r.getName() + " overlaps the one above");
                    assertEquals(UiTheme.size("board.row.h"), r.getHeight(), EPS, where);
                    lastY = b[1];
                }
                for (String name : new String[] { TacticBoardPanel.INSPECT_PLACE, TacticBoardPanel.INSPECT_ROLE,
                        TacticBoardPanel.INSPECT_DUTIES, TacticBoardPanel.UNDO, TacticBoardPanel.SAVE }) {
                    assertNotNull(panel.findActor(name), where + ": " + name + " on the card");
                }
                for (String key : new String[] { "tb_sec_role", "tb_sec_duties" }) {
                    assertNotNull(panel.findActor(TacticBoardPanel.SECTION + key), where + ": section " + key);
                }
                // the gauges: four slim gauges with their words
                List<SlimGauge> gauges = collect(sheet, SlimGauge.class);
                assertTrue(gauges.size() >= 3, where + ": the gauges");
                for (SlimGauge g : gauges) {
                    assertFalse(g.wordLabel().getText().toString().isBlank(), where + ": a gauge has its word");
                }
                String shown = text(sheet);
                assertFalse(shown.matches("(?s).*\\b(tb|tac|perceive)_[a-z_]+.*") || shown.contains("{"), where + ": raw key in\n" + shown);
                // folding: closing a section collapses its body
                CollapsibleWidget role = panel.findActor(TacticBoardPanel.SECTION + "tb_sec_role");
                assertFalse(role.isCollapsed(), where + ": sections start open");
                role.setCollapsed(true);
                assertTrue(role.isCollapsed());
                role.setCollapsed(false);
                screenshot(stage, sheet, size, new File(SHOTS, "panels-" + (int) size[0] + "x" + (int) size[1] + ".png"));
            } finally {
                stage.dispose();
            }
        }
    }

    /** the picture: the laid-out panels composed in software (the font is AWT's); a headless run has no GL */
    private static void screenshot(Stage stage, Actor root, float[] size, File out) throws Exception {
        float k = size[2];
        int w = Math.round(stage.getWidth() * k), h = Math.round(stage.getHeight() * k);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x121619));
        g.fillRect(0, 0, w, h);
        for (Actor a : collect(stage.getRoot(), Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            Vector2 p = a.localToStageCoordinates(new Vector2(0, 0));
            int x = Math.round(p.x * k), y = Math.round((stage.getHeight() - p.y - a.getHeight()) * k);
            int aw = Math.round(a.getWidth() * k), ah = Math.round(a.getHeight() * k);
            String n = a.getName();
            if (a instanceof SquadRow r) {
                if (r.state() != SquadRow.State.NORMAL) {
                    g.setColor(r.state() == SquadRow.State.SELECTED ? new Color(0x2E, 0x26, 0x14) : new Color(0x232B31));
                    g.fillRect(x, y, aw, ah);
                }
            } else if (n != null && (n.equals("tactic-inspector-area") || n.equals(TacticBoardPanel.SQUAD_LIST)
                    || n.equals(TacticGaugesBar.NAME))) {
                g.setColor(new Color(0x1B2126));
                g.fillRoundRect(x, y, aw, ah, 8 * (int) k, 8 * (int) k);
            } else if (a instanceof SlimGauge sg) {
                g.setColor(new Color(0x232B31));
                g.fillRect(x, y + ah - 4 * (int) k, aw, 4 * (int) k);
                g.setColor(new Color(0xE0B04A));
                g.fillRect(x, y + ah - 4 * (int) k, Math.round(aw * sg.fill()), 4 * (int) k);
            } else if (a instanceof Label l) {
                g.setColor(new Color(0xE6E2D8));
                g.setFont(new Font("SansSerif", Font.PLAIN, Math.round(12 * k * l.getFontScaleY() * 0.9f + 2)));
                g.drawString(l.getText().toString(), x, y + ah - 2 * (int) k);
            }
        }
        g.dispose();
        javax.imageio.ImageIO.write(img, "png", out);
    }
}

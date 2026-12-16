package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.PitchGeometry;
import com.rndmodgames.futtoboru.ui.PitchTexture;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TacticBoardSkins;
import com.rndmodgames.futtoboru.ui.TokenActor;
import com.rndmodgames.futtoboru.ui.TokenArt;
import com.rndmodgames.futtoboru.ui.TokenLayout;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TB-R1: the tactics screen at 1280x720, 1920x1080 and 2560x1440 shows the full pitch with the eleven places spread over
 * it, and saves the board (pitch texture plus the tokens where the layout put them) to target/tb-r2/ for the producer
 * to compare with the mock. A headless run has no GL, so the picture is composed in software from the same render code.
 */
@Tag("slow") // D111: 27 s, over the 2 s of a per-merge test
class TacticBoardPitchLayoutTest extends ScreenHarness {

    private static final float[][] SCREENS = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };

    @Test
    void theFullPitchFitsEverySizeAndTheShapeSpreadsOverIt(@TempDir Path dir) throws Exception {
        for (float[] size : SCREENS) {
            for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1965, 9, 4) }) {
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
                    String where = where(day.toString(), size);
                    assertFits(stage, sheet, where);
                    TacticBoard board = sheet.findActor(TacticBoard.NAME);
                    assertNotNull(board, where);
                    String era = TacticBoardSkins.shipped().forEra(day).id();
                    assertEquals(era, board.skin().id(), where + ": the era's skin is the default");
                    PitchGeometry.Fit f = board.fit();
                    assertEquals(68f / 105f, f.pitchW() / f.pitchH(), 1e-3, where + ": real proportions");
                    assertTrue(f.pitchH() > 0.8f * board.getHeight() - 1, where + ": the pitch fills the board");
                    double lowest = 1e9, highest = -1e9;
                    for (TacticBoard.Slot s : board.model().slots()) {
                        TokenActor disc = (TokenActor) board.findActor(TacticBoard.DISC + s.index());
                        float cy = disc.getY() + disc.discCentreY();
                        lowest = Math.min(lowest, cy);
                        highest = Math.max(highest, cy);
                        assertTrue(disc.getX() >= -EPS && disc.getRight() <= board.getWidth() + EPS
                                && disc.getY() >= -EPS && disc.getTop() <= board.getHeight() + EPS,
                                where + " disc " + s.index());
                    }
                    assertTokens(board, where);
                    assertTrue(lowest < f.y(PitchGeometry.AREA_DEPTH + 6f), where + ": the keeper stands near his own box");
                    assertTrue(highest > f.y(52.5f), where + ": the front line is in the far half");
                    for (String skin : new String[] { "pitch", "chalkboard", "magnetic" }) {
                        board.setSkin(TacticBoardSkins.shipped().byId(skin));
                        save(board, size, day, skin);
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    /** TB-R2: every token is a TokenActor inside the board, none overlaps another, the words read as the rules say */
    private static void assertTokens(TacticBoard board, String where) {
        java.util.List<TokenActor> all = new java.util.ArrayList<>();
        for (TacticBoard.Slot s : board.model().slots()) {
            Actor a = board.findActor(TacticBoard.DISC + s.index());
            assertTrue(a instanceof TokenActor, where + ": place " + s.index() + " is a token");
            TokenActor t = (TokenActor) a;
            all.add(t);
            assertEquals(TokenLayout.placeWord(s.place()), t.placeWord(), where);
            assertTrue(!t.placeWord().isEmpty(), where + ": the place word goes inside the token");
            assertTrue(t.diameter() > 8f && t.diameter() <= UiTheme.size("token.disc.max") + EPS, where + ": disc size");
            assertTrue(t.discCentreY() + t.diameter() / 2f <= t.getHeight() + EPS, where + ": disc inside its token");
            assertTrue(t.plateText().matches("(\\p{L}\\. )?\\S.*"), where + ": plate '" + t.plateText() + "'");
            assertTrue(t.look() != null, where + ": a token has its colours");
            for (TacticBoard.Mark m : s.marks()) {
                Actor g = t.findActor(TacticBoard.MARK + s.index() + "-" + m.id());
                assertNotNull(g, where + " mark " + m.id());
                assertTrue(g.getX() >= -EPS && g.getRight() <= t.getWidth() + EPS && g.getTop() <= t.getHeight() + EPS,
                        where + ": mark " + m.id() + " leaves its token");
            }
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                TokenActor a = all.get(i), b = all.get(j);
                boolean apart = a.getRight() <= b.getX() + EPS || b.getRight() <= a.getX() + EPS
                        || a.getTop() <= b.getY() + EPS || b.getTop() <= a.getY() + EPS;
                assertTrue(apart, where + ": token " + i + " overlaps " + j);
            }
        }
    }

    /** the picture: the pitch texture with the tokens composed in software (the font is AWT's, the shapes follow the real ones) */
    private static void save(TacticBoard board, float[] size, LocalDate day, String skin) throws Exception {
        float k = size[2];
        int w = Math.round(board.getWidth() * k), h = Math.round(board.getHeight() * k);
        Pixmap pm = PitchTexture.render(board.skin(), w, h);
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        try {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = pm.getPixel(x, y); // RGBA8888
                    img.setRGB(x, y, (c << 24) | (c >>> 8));
                }
            }
        } finally {
            pm.dispose();
        }
        TokenActor.Look look = board.look();
        for (TacticBoard.Slot s : board.model().slots()) { // the glows first, then the tokens
            TokenLayout.Glow g = board.glowAt(s.index());
            if (g != null) {
                TokenActor t = board.token(s.index());
                glow(img, (t.getX() + t.discCentreX()) * k, (h - 1) - (t.getY() + t.discCentreY()) * k,
                        t.diameter() * 2.8f * k, UiTheme.color(g.token()), g.alpha(), g.additive());
            }
        }
        java.awt.Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (TacticBoard.Slot s : board.model().slots()) {
            TokenActor t = board.token(s.index());
            float d = t.diameter() * k;
            float cx = (t.getX() + t.discCentreX()) * k, cy = (h - 1) - (t.getY() + t.discCentreY()) * k;
            g2.setColor(awt(UiTheme.color("token.shadow"), 0.3f));
            g2.fill(new java.awt.geom.Ellipse2D.Float(cx - d * 0.62f, cy - d * 0.5f + d * 0.08f, d * 1.24f, d * 1.24f));
            g2.setColor(awt(look.shirt(), 1f));
            g2.fill(new java.awt.geom.Ellipse2D.Float(cx - d / 2, cy - d / 2, d, d));
            g2.setColor(awt(TokenLayout.rim(look.shirt()), 1f));
            g2.setStroke(new java.awt.BasicStroke(Math.max(1f, d * 0.07f)));
            g2.draw(new java.awt.geom.Ellipse2D.Float(cx - d / 2, cy - d / 2, d, d));
            g2.setColor(awt(UiTheme.color("token.highlight"), 0.22f));
            g2.fill(new java.awt.geom.Ellipse2D.Float(cx - d * 0.36f, cy - d * 0.46f, d * 0.72f, d * 0.4f));
            float ph = t.plateHeight() * k;
            text(g2, t.placeWord(), cx, cy, d * 0.3f, d * 0.88f, TokenLayout.ink(look.shirt()));
            float py = (h - 1) - (t.getY() + t.getHeight() - t.diameter() - 0.5f) * k + ph;
            g2.setColor(awt(look.plate(), 1f));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(t.getX() * k, py - ph, t.getWidth() * k, ph, ph * 0.6f, ph * 0.6f));
            text(g2, t.plateText(), t.getX() * k + t.getWidth() * k / 2f, py - ph / 2f, ph * 0.62f,
                    t.getWidth() * k - ph * 0.5f, look.plateInk());
            float pillH = t.pillHeight() * k, pillY = py + 0.5f * k;
            if (!t.pillText().isEmpty()) {
                float pw = t.getWidth() * k * 0.8f;
                g2.setColor(awt(look.plateInk(), 0.22f));
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(cx - pw / 2, pillY, pw, pillH, pillH * 0.6f, pillH * 0.6f));
                text(g2, t.pillText(), cx, pillY + pillH / 2f, pillH * 0.6f, pw - pillH, look.plateInk());
            }
            if (!t.fitWord().isEmpty()) {
                text(g2, t.fitWord(), cx, pillY + (t.pillText().isEmpty() ? pillH * 0.5f : pillH * 1.5f), ph * 0.6f,
                        t.getWidth() * k, look.fitColoured() ? UiTheme.color("fit.glow." + t.band()) : look.plateInk());
            }
        }
        g2.dispose();
        File out = new File("target/tb-r2/tactics-" + (int) size[0] + "x" + (int) size[1] + "-" + day.getYear() + "-" + skin
                + ".png");
        out.getParentFile().mkdirs();
        javax.imageio.ImageIO.write(img, "png", out);
        assertTrue(out.length() > 500, out.getPath());
    }

    private static java.awt.Color awt(Color c, float alpha) {
        return new java.awt.Color(c.r, c.g, c.b, Math.max(0f, Math.min(1f, c.a * alpha)));
    }

    private static void text(java.awt.Graphics2D g2, String text, float cx, float cy, float px, float avail, Color ink) {
        if (text == null || text.isEmpty()) {
            return;
        }
        java.awt.Font f = new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, Math.max(6, Math.round(px)));
        java.awt.FontMetrics m = g2.getFontMetrics(f);
        float w = m.stringWidth(text);
        if (w > avail) {
            f = f.deriveFont(f.getSize2D() * Math.max(0.4f, avail / w));
            m = g2.getFontMetrics(f);
            w = m.stringWidth(text);
        }
        g2.setFont(f);
        g2.setColor(awt(ink, 1f));
        g2.drawString(text, cx - w / 2f, cy + (m.getAscent() - m.getDescent()) / 2f);
    }

    /** the radial glow sprite, added to the pitch pixels (dark skins) or laid over them */
    private static void glow(java.awt.image.BufferedImage img, float cx, float cy, float size, Color c, float alpha,
            boolean additive) {
        for (int y = Math.max(0, (int) (cy - size / 2)); y < Math.min(img.getHeight(), cy + size / 2); y++) {
            for (int x = Math.max(0, (int) (cx - size / 2)); x < Math.min(img.getWidth(), cx + size / 2); x++) {
                float r = (float) Math.hypot(x - cx, y - cy) / (size / 2f);
                float a = TokenArt.glowAlpha(r) * alpha;
                if (a <= 0f) {
                    continue;
                }
                int p = img.getRGB(x, y);
                float[] dst = { (p >> 16 & 255) / 255f, (p >> 8 & 255) / 255f, (p & 255) / 255f };
                float[] src = { c.r, c.g, c.b };
                int out = 0xFF000000;
                for (int i = 0; i < 3; i++) {
                    float v = additive ? dst[i] + src[i] * a : dst[i] * (1 - a) + src[i] * a;
                    out |= Math.round(255f * Math.min(1f, v)) << (16 - 8 * i);
                }
                img.setRGB(x, y, out);
            }
        }
    }
}

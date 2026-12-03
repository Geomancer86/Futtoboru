package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** MD-02b: the kit-clash rule and the chips that follow it, headless. */
class KitColoursTest {

    private static final SpriteIndex INDEX = SpriteIndex.load();
    private static final String SEASON = "1888-89";

    @BeforeAll
    static void theme() throws IOException {
        UiTheme.install(UiTheme.parse(text(UiTheme.THEME_PATH), text(UiTheme.SKIN_PATH)));
    }

    @AfterAll
    static void noTheme() {
        UiTheme.install(null);
    }

    private static String text(String path) {
        return new String(SpriteIndex.resource(path), java.nio.charset.StandardCharsets.UTF_8);
    }

    @Test
    void distanceIsZeroForTheSameColourAndLargeForWhiteAgainstNavy() {
        assertEquals(0, KitColours.distance(0xE8E4D6, 0xE8E4D6));
        assertTrue(KitColours.distance(0xE8E4D6, 0x2C3456) > 500);
        assertEquals(Double.MAX_VALUE, KitColours.distance(-1, 0xE8E4D6), "unknown is never close");
    }

    @Test
    void sameKitsMakeTheVisitorsChange() {
        KitColours.Resolution r = KitColours.resolve(INDEX, SEASON, "preston-north-end", "preston-north-end");
        assertEquals(KitColours.Change.NEUTRAL, r.awayChange(), "no change sheet in the index: the neutral shirt");
        assertEquals(0xE8E4D6, r.homeShirt(), "the home side keeps its white");
        assertEquals(KitColours.NEUTRAL_DARK, r.awayShirt(), "against white the neutral is the dark one");
        assertFalse(KitColours.clash(r.homeShirt(), r.awayShirt()));
    }

    @Test
    void differentKitsChangeNothing() {
        KitColours.Resolution r = KitColours.resolve(INDEX, SEASON, "preston-north-end", "accrington");
        assertEquals(KitColours.Change.NONE, r.awayChange());
        assertEquals(0xE8E4D6, r.homeShirt());
        assertEquals(0xA82C28, r.awayShirt(), "Accrington keep their red");
    }

    @Test
    void aWhiteShirtWithABlueSashClashesWithWhite() {
        KitColours.Resolution r = KitColours.resolve(INDEX, SEASON, "preston-north-end", "burnley");
        assertEquals(KitColours.Change.NEUTRAL, r.awayChange());
    }

    @Test
    void aChangeSheetIsWornWhenTheIndexHasOne() {
        String json = new String(SpriteIndex.resource(SpriteIndex.PATH), java.nio.charset.StandardCharsets.UTF_8)
                .replaceFirst("\"sheets\": \\[", "\"sheets\": [{\"id\": \"kits/1888-89/burnley_change_1x\", "
                        + "\"file\": \"kits/1888-89/accrington_1x.png\", \"kind\": \"kit\", \"layout\": \"doll_1x\", "
                        + "\"scale\": 1, \"club\": \"burnley\", \"season\": \"1888-89\", \"variant\": \"change\", "
                        + "\"pattern\": \"plain\", \"colours\": [\"#a82c28\"]},");
        SpriteIndex index = SpriteIndex.parse(json);
        assertEquals("burnley", index.kit(SEASON, "burnley", 1).club());
        assertFalse(index.kit(SEASON, "burnley", 1).change(), "the change sheet is never the club's own kit");
        KitColours.Resolution r = KitColours.resolve(index, SEASON, "preston-north-end", "burnley");
        assertEquals(KitColours.Change.CHANGE_KIT, r.awayChange());
        assertEquals(0xA82C28, r.awayShirt());
        IndexActorSprites sprites = new IndexActorSprites(index, SEASON, "preston-north-end", "burnley");
        assertTrue(sprites.awaySheet(1).change());
    }

    @Test
    void rampMatchesTheBaker() {
        // tools/art/match/match_art.py ramp(): shade, base, highlight (seen in the baked sheets)
        assertArrayEquals(new int[] { 0x7E7D7E, 0xE8E4D6, 0xEEE8D8 }, KitColours.ramp(0xE8E4D6));
        assertArrayEquals(new int[] { 0x5E1F25, 0xA82C28, 0xBD5C54 }, KitColours.ramp(0xA82C28));
    }

    @Test
    void recolourChangesShirtTonesOnly() {
        List<Integer> red = List.of(0xA82C28);
        int[] to = KitColours.ramp(KitColours.NEUTRAL_LIGHT);
        assertEquals(to[1] << 8 | 0xFF, KitColours.recolour(0xA82C28FF, red, KitColours.NEUTRAL_LIGHT));
        assertEquals(to[2] << 8 | 0xFF, KitColours.recolour(0xBD5C54FF, red, KitColours.NEUTRAL_LIGHT));
        assertEquals(0x1E1A1EFF, KitColours.recolour(0x1E1A1EFF, red, KitColours.NEUTRAL_LIGHT), "outline");
        assertEquals(0xE0BC9CFF, KitColours.recolour(0xE0BC9CFF, red, KitColours.NEUTRAL_LIGHT), "skin");
        assertEquals(0, KitColours.recolour(0, red, KitColours.NEUTRAL_LIGHT), "transparent");
    }

    @Test
    void chipsMatchTheKitsOnThePitch() throws IOException {
        IndexActorSprites sprites = new IndexActorSprites(INDEX, SEASON, "preston-north-end", "preston-north-end");
        KitColours.Resolution kits = sprites.kits();
        for (int team = 0; team < 2; team++) {
            Color chip = Scoreboard.chipColour(sprites.shirtColour(team));
            assertEquals(sprites.shirtColour(team), Color.rgb888(chip), "chip " + team);
        }
        assertNotEquals(Color.rgb888(Scoreboard.chipColour(sprites.shirtColour(0))),
                Color.rgb888(Scoreboard.chipColour(sprites.shirtColour(1))));
        // the away sheet as uploaded: its white shirt pixels now wear the neutral the away chip shows
        SpriteIndex.Sheet sheet = sprites.awaySheet(1);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(
                SpriteIndex.resource(IndexActorSprites.ART_ROOT + sheet.file())));
        int neutralBase = 0;
        int whiteLeft = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int rgba = argb << 8 | argb >>> 24;
                int out = KitColours.recolour(rgba, sheet.colours(), kits.neutral());
                if ((out & 0xFF) == 0xFF && out >>> 8 == kits.awayShirt()) {
                    neutralBase++;
                }
                if ((out & 0xFF) == 0xFF && out >>> 8 == 0xE8E4D6) {
                    whiteLeft++;
                }
            }
        }
        assertTrue(neutralBase > 1000, "the shirt wears the chip's colour: " + neutralBase);
        assertEquals(0, whiteLeft, "no white shirt pixel left");
        // no clash: the chips are the index's own shirt colours
        IndexActorSprites plain = new IndexActorSprites(INDEX, SEASON, "preston-north-end", "accrington");
        assertEquals(0xA82C28, Color.rgb888(Scoreboard.chipColour(plain.shirtColour(1))));
        assertEquals(UiTheme.color(Scoreboard.NO_KIT), Scoreboard.chipColour(-1));
    }

    @Test
    void screenChipsAreTheShirtsNeverTheOutlineInk() {
        java.time.LocalDate day = java.time.LocalDate.of(1888, 10, 1);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        int clubs = 0;
        for (SpriteIndex.Sheet s : INDEX.sheets()) {
            if (!"kit".equals(s.kind()) || s.scale() != 1 || !SEASON.equals(s.season())) {
                continue;
            }
            Club club = new Club();
            club.setDataId(s.club());
            int rgb = Color.rgb888(MatchPreviewScreenTable.kitColour(club, day));
            assertNotEquals(KitColours.OUTLINE, rgb, s.club());
            assertEquals(s.colours().get(0), rgb, s.club() + ": the kit's main shirt colour");
            seen.add(rgb);
            clubs++;
        }
        assertTrue(clubs >= 12 && seen.size() > 5, clubs + " clubs, " + seen.size() + " chip colours");
        // two sides meeting: the preview / result chips follow the clash rule, as the watch screen draws them
        Club preston = new Club();
        preston.setDataId("preston-north-end");
        Club burnley = new Club();
        burnley.setDataId("burnley");
        Color[] chips = MatchPreviewScreenTable.kitColours(preston, burnley, day);
        IndexActorSprites pitch = new IndexActorSprites(INDEX, SEASON, "preston-north-end", "burnley");
        assertEquals(pitch.shirtColour(0), Color.rgb888(chips[0]));
        assertEquals(pitch.shirtColour(1), Color.rgb888(chips[1]));
        assertEquals(KitColours.NEUTRAL_DARK, Color.rgb888(chips[1]), "Burnley change against Preston's white");
        // a later season with no kits yet is drawn in the default season's kits, chips too
        assertEquals(0xA82C28, Color.rgb888(MatchPreviewScreenTable.kitColour(club("accrington"),
                java.time.LocalDate.of(1895, 10, 1))));
        assertEquals(UiTheme.color(Scoreboard.NO_KIT), MatchPreviewScreenTable.kitColour(new Club(), day));
    }

    private static Club club(String id) {
        Club c = new Club();
        c.setDataId(id);
        return c;
    }

    @Test
    void labelModesCycleAndParse() {
        assertEquals(LabelPass.Mode.ALL, LabelPass.Mode.BALL.next());
        assertEquals(LabelPass.Mode.OFF, LabelPass.Mode.ALL.next());
        assertEquals(LabelPass.Mode.BALL, LabelPass.Mode.OFF.next());
        assertEquals(LabelPass.Mode.ALL, LabelPass.Mode.parse("all"));
        assertEquals(LabelPass.Mode.BALL, LabelPass.Mode.parse(null));
        assertEquals(LabelPass.Mode.BALL, LabelPass.Mode.parse("nonsense"));
    }

    @Test
    void theLuminanceFloorTellsLightFromDarkAndLikeFromLike() {
        assertTrue(KitColours.clash(0xE8E4D6, 0xD8D8C8, false), "two creams are one shirt");
        assertFalse(KitColours.clash(0xE8E4D6, 0x2C3456, false), "white against navy");
        assertTrue(KitColours.lightness(0xFFFFFF) > 99 && KitColours.lightness(0x000000) < 1);
    }

    @Test
    void sameLightnessButFarApartHuesDoNotClashForNormalSight() {
        // a mid red and a mid green are the classic confusion pair; a normal eye tells them apart
        int red = 0xA83C28;
        int green = 0x3C8A28;
        assertFalse(KitColours.clash(red, green, false));
    }

    @Test
    void colourBlindSafeAlsoChecksHowADeutanAndProtanSeeThem() {
        int red = 0xB03030;
        int green = 0x2E8B2E;
        assertFalse(KitColours.clash(red, green, false), "told apart by a normal eye");
        assertTrue(KitColours.clash(red, green, true), "red and green collapse for a deutan or a protan");
        // light against dark stays apart for everyone
        assertFalse(KitColours.clash(0xE8E4D6, 0x2C3456, true));
        assertFalse(KitColours.clash(-1, 0xE8E4D6, true), "unknown never clashes");
    }

    @Test
    void theClashRuleReadsTheAccessibilityOption() {
        try {
            com.rndmodgames.futtoboru.ui.shell.AccessOptions.setColourBlindSafe(true);
            assertTrue(KitColours.clash(0xB03030, 0x2E8B2E));
            com.rndmodgames.futtoboru.ui.shell.AccessOptions.setColourBlindSafe(false);
            assertFalse(KitColours.clash(0xB03030, 0x2E8B2E));
        } finally {
            com.rndmodgames.futtoboru.ui.shell.AccessOptions.reset();
        }
    }
}

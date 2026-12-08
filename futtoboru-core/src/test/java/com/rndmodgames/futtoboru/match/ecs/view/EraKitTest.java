package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.watch.MatchWatchView;

/** ERA-KIT (FUT-04 G-6): the viewer's kits follow the match's season; a club with no kit wears a plain one. Headless. */
class EraKitTest {

    private static final SpriteIndex INDEX = SpriteIndex.load();

    /** The shipped index plus Accrington kits for 1890-91 (green) and 1892-93 (blue), drawn from their 1888-89 PNG. */
    private static SpriteIndex laterSeasons() {
        String json = new String(SpriteIndex.resource(SpriteIndex.PATH), StandardCharsets.UTF_8);
        return SpriteIndex.parse(json.replaceFirst("\"sheets\": \\[", "\"sheets\": [" + sheet("1890-91", 1, "#2c8a3c")
                + sheet("1890-91", 2, "#2c8a3c") + sheet("1892-93", 1, "#2c3c8a") + sheet("1892-93", 2, "#2c3c8a")));
    }

    private static String sheet(String season, int scale, String colour) {
        return "{\"id\": \"kits/" + season + "/accrington_" + scale + "x\", \"file\": \"kits/1888-89/accrington_" + scale
                + "x.png\", \"kind\": \"kit\", \"layout\": \"doll_" + scale + "x\", \"scale\": " + scale
                + ", \"club\": \"accrington\", \"season\": \"" + season + "\", \"pattern\": \"plain\", \"colours\": [\""
                + colour + "\"]},";
    }

    @Test
    void seasonLookupTakesTheSeasonOrTheNearestEarlierThenTheFirst() {
        SpriteIndex index = laterSeasons();
        assertEquals("1890-91", index.kitSeason("1890-91", "accrington"), "the season itself");
        assertEquals("1890-91", index.kitSeason("1891-92", "accrington"), "nearest earlier, never the later one");
        assertEquals("1892-93", index.kitSeason("1895-96", "accrington"));
        assertEquals("1888-89", index.kitSeason("1889-90", "accrington"));
        assertEquals("1888-89", index.kitSeason("1880-81", "accrington"), "before every kit: 1888-89");
        assertEquals("1888-89", index.kitSeason("1891-92", "everton"), "a club with only 1888-89 kits");
        assertNull(index.kitSeason("1891-92", "no-such-club"), "no kit at all");
        assertEquals("1890-91", KitColours.drawnSeason(index, "1891-92"));
        assertEquals("1888-89", KitColours.drawnSeason(INDEX, "1891-92"));
    }

    @Test
    void anUnknownClubWearsThePlainKitNeverAnotherClubs() {
        KitColours.Resolution r = KitColours.resolve(INDEX, "1891-92", "no-such-club", "accrington");
        assertTrue(r.homePlain());
        assertEquals(KitColours.NO_KIT_WHITE, r.homeShirt());
        assertEquals(KitColours.NO_KIT_WHITE, r.homeRecolour(), "the template's shirt recoloured at load");
        assertEquals(0xA82C28, r.awayShirt(), "Accrington in their own red");
        assertEquals(KitColours.NO_KIT_WHITE, KitColours.shirtColour(INDEX, "1891-92", "no-such-club"));
        for (SpriteIndex.Sheet s : INDEX.sheets()) {
            if ("kit".equals(s.kind()) && s.scale() == 1) {
                assertNotEquals(s.colours().get(0), r.homeShirt(), "not " + s.club() + "'s shirt");
            }
        }
        // the neutral template: one colour, so the whole shirt is recoloured; dark knickers (preston-north-end)
        SpriteIndex.Sheet template = INDEX.neutralTemplate();
        assertEquals(SpriteIndex.NEUTRAL_TEMPLATE_CLUB, template.club());
        assertEquals(1, template.colours().size());
    }

    @Test
    void anUnknownVisitorTakesAContrastingPlainShirt() {
        // against Preston's white the plain white clashes: grey
        KitColours.Resolution r = KitColours.resolve(INDEX, "1891-92", "preston-north-end", "no-such-club");
        assertTrue(r.awayPlain());
        assertEquals(KitColours.Change.NEUTRAL, r.awayChange());
        assertEquals(KitColours.NO_KIT_GREY, r.awayShirt());
        assertEquals(r.awayShirt(), r.neutral(), "the away sheet is recoloured to the chip's colour");
        assertFalse(KitColours.clash(r.homeShirt(), r.awayShirt(), false));
        // against red the plain white is worn
        assertEquals(KitColours.NO_KIT_WHITE, KitColours.resolve(INDEX, "1891-92", "accrington", "nobody").awayShirt());
        // two unknown clubs: white against grey
        KitColours.Resolution both = KitColours.resolve(INDEX, "1891-92", "nobody", "nobody-else");
        assertEquals(KitColours.NO_KIT_WHITE, both.homeShirt());
        assertEquals(KitColours.NO_KIT_GREY, both.awayShirt());
        assertTrue(both.homePlain() && both.awayPlain());
        // a dark home shirt never pushes the plain visitors into a clash
        for (int home : new int[] { 0xF0F0EC, 0x9A9A9E, 0x34343C, 0x2C3456, 0xA82C28 }) {
            assertFalse(KitColours.clash(home, KitColours.plainShirt(home), false), Integer.toHexString(home));
        }
    }

    @Test
    void theClashRuleStillWorksAcrossSeasons() {
        // Preston (1888-89 white) at home to Burnley (white with a sash) in 1891-92: Burnley still change
        KitColours.Resolution r = KitColours.resolve(INDEX, "1891-92", "preston-north-end", "burnley");
        assertEquals("1888-89", r.homeSeason());
        assertEquals("1888-89", r.awaySeason());
        assertEquals(KitColours.Change.NEUTRAL, r.awayChange());
        assertFalse(r.awayPlain());
        assertTrue(r.describe().contains("1888-89"), r.describe());
    }

    @Test
    void a1965ArgentineMatchWearsItsOwnColoursOnThe1960sSheet() {
        String season = MatchWatchView.kitSeason(LocalDateTime.of(1965, 5, 2, 15, 30));
        assertEquals("1964-65", season);
        KitColours.Resolution r = KitColours.resolve(INDEX, season, "river-plate-buenos-aires",
                "brown-de-adrogue-1965");
        assertEquals("1964-65", r.homeSeason(), "River's own 1960s sheet, not 1888-89");
        assertFalse(r.homePlain());
        assertEquals(0xE8E4D6, r.homeShirt(), "white, red sash");
        assertTrue(r.awayPlain(), "Brown has no kit yet: plain kit labelled with the match's season");
        assertTrue(r.describe().contains("plain kit " + season) && !r.describe().contains("1888-89"), r.describe());
        assertEquals(0xC8102E, KitColours.main(KitColours.shirt(INDEX.kit("1964-65", "river-plate-buenos-aires", 1))
                .subList(1, 2)));
        assertEquals(0x1C3F94, KitColours.shirtColour(INDEX, season, "boca-juniors"));
        assertEquals(0xC8102E, KitColours.shirtColour(INDEX, season, "club-atletico-independiente"));
        assertEquals(0x7AB7E0, KitColours.shirtColour(INDEX, season, "racing-club-avellaneda"));
        assertEquals(0x1C3F94, KitColours.shirtColour(INDEX, season, "san-lorenzo-de-almagro"));
        assertEquals(0xC8102E, KitColours.shirtColour(INDEX, season, "estudiantes-la-plata"));
    }

    @Test
    void aFixtureOf1891DrawsKitsOf1891OrEarlier() {
        LocalDateTime kickOff = LocalDateTime.of(1891, 10, 3, 15, 30);
        assertEquals("1891-92", MatchWatchView.kitSeason(kickOff));
        assertEquals("1890-91", MatchWatchView.kitSeason(LocalDateTime.of(1891, 3, 7, 15, 0)));
        assertEquals(IndexActorSprites.DEFAULT_SEASON, MatchWatchView.kitSeason(null));
        IndexActorSprites sprites = new IndexActorSprites(laterSeasons(), MatchWatchView.kitSeason(kickOff),
                "accrington", "everton");
        assertEquals("1890-91", sprites.kits().homeSeason(), "Accrington's 1890-91 kit, not 1892-93's");
        assertEquals(0x2C8A3C, sprites.shirtColour(0));
        assertEquals("1888-89", sprites.kits().awaySeason());
        assertEquals("1888-89", sprites.awaySheet(1).season(), "Everton's sheet as loaded");
        assertTrue(SpriteIndex.startYear(sprites.kits().homeSeason()) <= 1891);
        assertTrue(SpriteIndex.startYear(sprites.kits().awaySeason()) <= 1891);
    }
}

package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * GALA-02: a gala day is dressed in the viewer (bunting, flags, the band, a track edge), a plain fixture is not, the
 * colours follow the home club, and the whole look is a pure function of (seed, clock). Placeholder looks (D30).
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class GalaDressingTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalDate DAY = LocalDate.of(1890, 6, 14);
    private static final LocalTime KO = LocalTime.of(15, 0);

    private static ViewFrame frame(AtmosphereContext ctx) {
        ViewFrame f = new ViewFrame(com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality.load());
        f.setAtmosphere(ctx, ERA);
        return f;
    }

    private static AtmosphereContext gala(String kind) {
        return AtmosphereContext.gala(DAY, KO, "england", kind);
    }

    @Test
    void aGalaTurnsTheDressingOnAndAPlainFriendlyDoesNot() {
        GalaDressing.Plan sports = GalaDressing.plan(frame(gala("athletic-sports")));
        assertTrue(sports.bunting() && sports.flags() && sports.hurdles() && sports.lanes(), sports.toString());
        for (AtmosphereContext plain : new AtmosphereContext[] { AtmosphereContext.plain(DAY, KO, "england", "friendly"),
                AtmosphereContext.plain(DAY, KO, "england", "league"),
                AtmosphereContext.plain(DAY, KO, "england", "cup", "cup-tie-big") }) {
            assertEquals(GalaDressing.Plan.NONE, GalaDressing.plan(frame(plain)), plain.eventKinds().toString());
        }
        assertEquals(GalaDressing.Plan.NONE, GalaDressing.plan(new ViewFrame(
                com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality.load())), "no context: default deny");
    }

    @Test
    void theTrackEdgeFollowsTheGalaKind() {
        GalaDressing.Plan cycling = GalaDressing.plan(frame(gala("cycling-meeting")));
        assertTrue(cycling.bunting() && cycling.flags() && cycling.lanes());
        assertFalse(cycling.hurdles(), "a cycling meeting has pegs, no hurdles");
        GalaDressing.Plan band = GalaDressing.plan(frame(gala("band-and-display")));
        assertTrue(band.bunting() && band.flags());
        assertFalse(band.hurdles() || band.lanes(), "a band day has no track");
    }

    @Test
    void theShippedRowsAreGalaOnlyAndPlaceholder() {
        for (String effect : new String[] { "bunting", "flags", "gala-track" }) {
            long rows = ERA.rows().stream().filter(r -> r.effect().equals(effect)).count();
            assertEquals(1, rows, effect);
            ERA.rows().stream().filter(r -> r.effect().equals(effect)).forEach(r -> {
                assertEquals("gala", r.event());
                assertEquals("placeholder", r.confidence());
            });
        }
        // outside the era of the galas nothing else switches it on, and a league day never does
        assertFalse(ERA.allow("bunting", DAY, "england", Set.of("league")).allowed());
        assertTrue(ERA.allow("bunting", DAY, "england", Set.of("friendly", "gala")).allowed());
    }

    @Test
    void theBandShowsOnAGalaAndPlaysBeforeKickOffAndAtHalfTime() {
        ViewFrame f = frame(gala("band-and-display"));
        assertTrue(AtmosphereEmitters.allowed(f, "band"), "the band row fires on occasion=gala");
        assertFalse(AtmosphereEmitters.allowed(frame(AtmosphereContext.plain(DAY, KO, "england", "friendly")), "band"));
        assertTrue(GalaDressing.bandPlays(true, true, false), "before kick-off");
        assertTrue(GalaDressing.bandPlays(true, false, true), "at half-time");
        assertFalse(GalaDressing.bandPlays(true, false, false), "not during play on a gala");
        assertTrue(GalaDressing.bandPlays(false, false, false), "a big cup tie keeps the stock band on the line");
        assertTrue(GalaDressing.BAND_AT > TouchlineLife.BAND_AT, "the gala band stands nearer the centre");
    }

    @Test
    void theTouchlineBandIsOnTheLineForAGalaOnlyAtTheBreaksAndForABigTieAlways() {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = GroundStandsTest.viewer(w, null, "anfield", 9000, 10000);
        v.setAtmosphere(gala("band-and-display"), ERA);
        v.frame(1.0 / 60);
        TouchlinePass line = w.engine().getSystem(TouchlinePass.class);
        TouchlineLife.Plan live = line.plan();
        assertFalse(live.band(), "live play on a gala: the band has put its instruments down");
        assertEquals(GalaDressing.BAND_AT, live.bandAt());
        v.setAtmosphere(AtmosphereContext.plain(DAY, KO, "england", "cup", "cup-tie-big"), ERA);
        TouchlineLife.Plan tie = line.plan();
        assertTrue(tie.band(), "the stock band is unchanged");
        assertEquals(TouchlineLife.BAND_AT, tie.bandAt());
        var band = TouchlineLife.figures(new TouchlineLife.Plan(false, false, false, false, true, 24, 0, 7,
                GalaDressing.BAND_AT), 1, 52, 34, 0.5, 0);
        assertEquals(7, band.size());
        assertEquals(GalaDressing.BAND_AT * 52, band.get(0).x(), 0.2);
    }

    @Test
    void coloursFollowTheHomeClub() {
        int[] red = GalaDressing.palette(0xB02020);
        int[] blue = GalaDressing.palette(0x2040B0);
        assertEquals(0xB02020, red[0]);
        assertEquals(0x2040B0, blue[0]);
        assertNotEquals(red[2], blue[2], "the accent follows the club");
        assertEquals(ArtMath.CREAM, red[1]);
        // a white-shirted club still gets three distinct colours (no vanishing cream on cream)
        int[] white = GalaDressing.palette(0xF0F0F0);
        assertEquals(3, new HashSet<>(java.util.List.of(white[0], white[1], white[2])).size());
        assertNotEquals(ArtMath.CREAM, white[1]);
        // every pennant is one of the club's three colours, and all three turn up on a long run
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            int c = GalaDressing.pennantColour(red, 99, 3, i);
            assertTrue(c == red[0] || c == red[1] || c == red[2]);
            seen.add(c);
        }
        assertEquals(3, seen.size());
    }

    @Test
    void theLookIsAPureFunctionOfSeedAndClock() {
        assertArrayEquals(GalaDressing.flagXs(5, -20, 20), GalaDressing.flagXs(5, -20, 20));
        assertFalse(java.util.Arrays.equals(GalaDressing.flagXs(5, -20, 20), GalaDressing.flagXs(6, -20, 20)),
                "another seed jitters the flags differently");
        assertEquals(GalaDressing.flutter(5, 2, 0.5, 3.0), GalaDressing.flutter(5, 2, 0.5, 3.0));
        assertNotEquals(GalaDressing.flutter(5, 2, 1.0, 3.0), GalaDressing.flutter(5, 2, 1.0, 4.0), "it moves with the clock");
        assertEquals(0, GalaDressing.sag(0, 6), 1e-9);
        assertEquals(0, GalaDressing.sag(1, 6), 1e-9);
        assertTrue(GalaDressing.sag(0.5, 6) > 0.3 && GalaDressing.sag(0.5, 6) < 0.5, "a swag, not a slack rope");
        assertTrue(GalaDressing.pennants(-20, 20) >= 40 / GalaDressing.STRAND_M);
        double[] xs = GalaDressing.flagXs(1, -20, 20);
        assertEquals(-20, xs[0]);
        assertEquals(20, xs[xs.length - 1]);
    }

    private static int[] standsPieces(String ground, AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = GroundStandsTest.viewer(w, new GroundStandsTest.HashBatch().batch, ground, 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        if (ctx != null) {
            v.setAtmosphere(ctx, ERA);
        }
        v.frame(1.0 / 60);
        v.frame(1.0 / 60);
        return new int[] { w.engine().getSystem(StandsPass.class).galaPieces(),
                w.engine().getSystem(StandsPass.Front.class).galaPieces(),
                w.engine().getSystem(StandsPass.Near.class).galaPieces() };
    }

    @Test
    void theStandsCarryFlagsOnTheRoofsAndBuntingOnTheFronts() {
        NoGl.install();
        try {
            stands();
        } finally {
            NoGl.uninstall();
        }
    }

    private void stands() {
        int[] plain = standsPieces("anfield", AtmosphereContext.plain(DAY, KO, "england", "friendly"));
        assertEquals(0, plain[0] + plain[1] + plain[2], "a plain friendly: no dressing");
        int[] none = standsPieces("anfield", null);
        assertEquals(0, none[0] + none[1] + none[2]);
        int[] day = standsPieces("anfield", gala("band-and-display"));
        assertTrue(day[0] > 0, "flags on the roof of the covered stand: " + day[0]);
        assertTrue(day[1] > 0, "bunting along the stand fronts: " + day[1]);
        assertArrayEquals(day, standsPieces("anfield", gala("band-and-display")), "same match, same dressing");
        // a ground with no stands of its own still gets its bunting along the rope
        int[] bare = standsPieces(null, gala("band-and-display"));
        assertTrue(bare[1] > 0, "rope bunting " + bare[1]);
    }

    @Test
    void aGalaDrawsMoreThanAPlainFriendlyAndDrawsTheSameTwice() {
        NoGl.install();
        try {
            assertArrayEquals(render(gala("athletic-sports")), render(gala("athletic-sports")), "A/A");
            long[] gala = render(gala("athletic-sports"));
            long[] plain = render(AtmosphereContext.plain(DAY, KO, "england", "friendly"));
            assertNotEquals(gala[0], plain[0], "the gala picture differs");
            assertTrue(gala[1] > plain[1], "bunting, flags and the track edge are extra draws");
        } finally {
            NoGl.uninstall();
        }
    }

    private static long[] render(AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
        MatchViewer v = GroundStandsTest.viewer(w, hb.batch, "anfield", 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        v.setAtmosphere(ctx, ERA);
        for (int i = 0; i < 20; i++) {
            v.frame(1.0 / 60);
        }
        v.dispose();
        return new long[] { hb.hash, hb.draws };
    }
}

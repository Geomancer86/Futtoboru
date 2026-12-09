package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Sight;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.view.ViewWeather;

/** ENG-SIGHT-a: the adapter fills the engine's sight from the day's fog and the exhibition night's lamps. */
class MatchSightTest {

    private static final LocalDateTime SAT = LocalDateTime.of(1888, 11, 3, 15, 0);
    private static final LocalDateTime NIGHT = LocalDateTime.of(1888, 11, 7, 19, 30);
    private static final MatchWeather FOGGY = new MatchWeather(Surface.WET, PitchConditions.RAIN);
    private static final MatchWeather CLEAR = MatchWeather.DRY;

    private static Club club(long id) {
        Stadium ground = new Stadium();
        ground.setDataId(id == 7L ? "gregory-ground" : null);
        Club c = new Club();
        c.setId(id);
        c.setStadium(ground);
        return c;
    }

    private static MatchFixture fixture(LocalDateTime when, MatchWeather weather, ExhibitionPlan plan) {
        return new MatchFixture("sight", club(7L), club(8L), when, weather, false, new TeamSheet(), new TeamSheet())
                .withExhibition(plan);
    }

    private static ExhibitionPlan wells() {
        return new ExhibitionPlan("wells-light", 8, 800);
    }

    private static EcsMatchInput input(MatchFixture f) {
        EcsMatchEngineAdapter.Eleven[] sides = EcsMatchEngineAdapter.Eleven.pair(f);
        return EcsMatchEngineAdapter.input(f, sides[0], sides[1], (MatchToss) null);
    }

    @Test
    void aFoggyDayHasAVisibilityAndAClearDayNone() {
        Sight foggy = input(fixture(SAT, FOGGY, null)).sight();
        assertTrue(foggy.foggy());
        double thickness = ViewWeather.fog(FOGGY.wetness(), FOGGY.surface());
        assertTrue(thickness > 0);
        assertEquals(MatchSight.FOG_VISIBILITY_M / thickness, foggy.visibilityM(), 1e-9);
        assertTrue(foggy.darkZones().isEmpty(), "a day match has no unlit patch");

        assertSame(Sight.CLEAR, input(fixture(SAT, CLEAR, null)).sight(), "a dry day: nothing limits sight");
        Sight frost = MatchSight.of(new MatchWeather(Surface.FROZEN, 0), null, 100, 64);
        assertTrue(frost.foggy(), "frost mist");
    }

    @Test
    void anExhibitionNightHasUnlitPatchesAndADayMatchNone() {
        MatchFixture night = fixture(NIGHT, CLEAR, wells());
        Sight sight = input(night).sight();
        assertFalse(sight.foggy());
        assertFalse(sight.darkZones().isEmpty(), "the Wells lights do not reach the middle");
        PitchParams size = EcsMatchEngineAdapter.pitchParams(night);
        double hl = size.lengthM() / 2;
        double hw = size.widthM() / 2;
        for (Sight.DarkZone z : sight.darkZones()) {
            assertEquals(0, z.fromMinute(), "every lamp burns, the patches are dark from kick-off");
            assertTrue(z.area().minX() >= -hl - 1e-9 && z.area().maxX() <= hl + 1e-9, "on the pitch");
            assertTrue(z.area().minY() >= -hw - 1e-9 && z.area().maxY() <= hw + 1e-9, "on the pitch");
        }
        assertTrue(sight.dark(0, 0, 0), "centre spot, far from both touchlines' lamps");
        assertFalse(sight.dark(-hl + 1, -hw + 1, 0), "under the first touchline lamp");
        assertTrue(input(fixture(SAT, CLEAR, null)).sight().darkZones().isEmpty(), "a day match");
    }

    @Test
    void aPartialFailureDarkensItsLampsPatchesFromItsMinute() {
        ExhibitionPlan plan = wells();
        plan.setFailure(ExhibitionPlan.Failure.PARTIAL, 40, 0b11); // the first two lamps go out at minute 40
        Sight sight = MatchSight.of(CLEAR, plan, 100, 64);
        assertTrue(sight.darkZones().stream().anyMatch(z -> z.fromMinute() == 40));
        // lamps 0 and 1 stand at the west ends of the touchlines; mid-pitch at that end was theirs alone
        assertFalse(sight.dark(-46, -4, 39));
        assertTrue(sight.dark(-46, -4, 40));
        assertFalse(sight.dark(-49, -31, 40), "the next lamp along still reaches the corner (ENG-SIGHT-b sight reach)");
        // a FLICKER changes nothing
        ExhibitionPlan flicker = wells();
        flicker.setFailure(ExhibitionPlan.Failure.FLICKER, 40, 0);
        assertEquals(MatchSight.of(CLEAR, wells(), 100, 64), MatchSight.of(CLEAR, flicker, 100, 64));
    }

    /** ENG-SIGHT-b: a well-lit night is mostly lit (the drawn 11 m pool left four fifths of the ground dark). */
    @Test
    void aWellLitNightIsMostlyLit() {
        Sight sight = MatchSight.of(CLEAR, new ExhibitionPlan("wells-light", 14, 800), 100, 64);
        int dark = 0;
        int cells = 0;
        for (double x = -49; x <= 49; x += 2) {
            for (double y = -31; y <= 31; y += 2) {
                cells++;
                dark += sight.dark(x, y, 0) ? 1 : 0;
            }
        }
        double share = dark / (double) cells;
        assertTrue(share > 0 && share < 0.2, "fourteen Wells lights leave a few dark patches: " + share);
        assertFalse(sight.dark(-49, -31, 0), "a corner under the end lamp");
        assertFalse(sight.dark(0, -20, 0), "the ground in front of a touchline lamp");
    }

    @Test
    void fogAndLampsTogether() {
        Sight s = input(fixture(NIGHT, FOGGY, wells())).sight();
        assertTrue(s.foggy() && !s.darkZones().isEmpty());
    }

    /** FIX-CONTSLICE-b: a European tie at 19:30 is a floodlit night, however unlit the ground; the domestic one dusks. */
    @Test
    void aContinentalTieHasNoDuskWindow() {
        LocalDateTime april = LocalDateTime.of(1966, 4, 13, 19, 30);
        MatchFixture domestic = fixture(april, CLEAR, null);
        assertTrue(input(domestic).sight().dusky(), "the same evening fixture, domestic, runs into the dusk");
        Sight tie = input(domestic.withContinental(true)).sight();
        assertFalse(tie.dusky(), tie.toString());
        assertTrue(tie.clear(), "fog and lamps are read as before");
    }

    /**
     * ENG-SIGHT-c: a late kick-off in midwinter runs into the gloom (the darkness stop's own light); the sides read it
     * from its minute (perception does not: dusk alone leaves sight clear). An autumn afternoon ends in the light, and a
     * match kicked off in the dark is an evening under lamps, not dusk.
     */
    @Test
    void aLateMidwinterKickOffRunsIntoDusk() {
        Sight dusk = input(fixture(LocalDateTime.of(1888, 12, 22, 15, 30), CLEAR, null)).sight();
        assertTrue(dusk.dusky(), dusk.toString());
        assertTrue(dusk.clear(), "dusk is not read by perception");
        assertTrue(dusk.duskFromMinute() > 20 && dusk.duskFromMinute() < 90, dusk.toString());
        assertTrue(dusk.duskFullMinute() > dusk.duskFromMinute(), dusk.toString());
        assertEquals(0, dusk.gloom(dusk.duskFromMinute()));
        assertTrue(dusk.gloom(90) > 0, dusk.toString());
        assertFalse(input(fixture(SAT, CLEAR, null)).sight().dusky(), "a November 3 o'clock match ends in the light");
        assertFalse(input(fixture(LocalDateTime.of(1888, 9, 8, 15, 30), CLEAR, null)).sight().dusky());
        assertFalse(input(fixture(LocalDateTime.of(1888, 12, 22, 19, 30), CLEAR, null)).sight().dusky(),
                "kicked off in the dark");
        assertFalse(input(fixture(NIGHT, CLEAR, wells())).sight().dusky(), "an exhibition night has its lamps");
    }
}

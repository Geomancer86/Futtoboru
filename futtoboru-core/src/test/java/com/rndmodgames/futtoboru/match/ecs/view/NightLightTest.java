package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** VIEW-NIGHT: the light state by date, kick-off, ground flag and clock; the pylons, the pools and the night sky. */
class NightLightTest {

    static final double FULL_TIME = 90 * 60;
    static final LocalDateTime SUMMER_AFTERNOON = LocalDateTime.of(1960, 6, 18, 15, 0);
    static final LocalDateTime DECEMBER_AFTERNOON = LocalDateTime.of(1960, 12, 17, 15, 0);
    static final LocalDateTime EVENING_1960 = LocalDateTime.of(1960, 11, 16, 19, 30);
    static final LocalDateTime EVENING_1888 = LocalDateTime.of(1888, 11, 14, 19, 30);

    private static NightLight.State at(LocalDateTime kickOff, double seconds, boolean lit) {
        return NightLight.at(kickOff, seconds, Double.NaN, Double.NaN, lit);
    }

    @Test
    void aSummerAfternoonIsDaylightEvenUnderLights() {
        NightLight.State s = at(SUMMER_AFTERNOON, FULL_TIME, true);
        assertTrue(s.darkness() < 0.01, "" + s);
        assertFalse(s.night());
        assertFalse(s.lightsOn());
        assertTrue(s.pylons(), "the masts stand by day");
    }

    @Test
    void aDecemberAfternoonDarkensAndTheLightsComeOnLate() {
        NightLight.State start = at(DECEMBER_AFTERNOON, 0, true);
        NightLight.State end = at(DECEMBER_AFTERNOON, FULL_TIME, true);
        assertFalse(start.lightsOn(), "bright enough at 3 pm: " + start);
        assertTrue(end.darkness() > start.darkness());
        assertTrue(end.lightsOn(), "lit by full time: " + end);
        assertFalse(at(DECEMBER_AFTERNOON, FULL_TIME, false).lightsOn(), "no flag, no lights");
    }

    @Test
    void an1888EveningHasNoLightsSoNoEveningGames() {
        NightLight.State s = at(EVENING_1888, 0, false);
        assertTrue(s.night());
        assertFalse(s.pylons());
        assertFalse(s.lightsOn());
        assertEquals(0, s.lampFade());
        assertTrue(NightLight.unlitNightMatch(EVENING_1888, Double.NaN, Double.NaN, false),
                "a night kick-off without lights is reported");
        assertFalse(NightLight.unlitNightMatch(DECEMBER_AFTERNOON, Double.NaN, Double.NaN, false));
        assertFalse(NightLight.unlitNightMatch(SUMMER_AFTERNOON, Double.NaN, Double.NaN, false));
        assertFalse(NightLight.unlitNightMatch(EVENING_1888.withMonth(6), Double.NaN, Double.NaN, false),
                "a June 7.30 pm kick-off is still light");
        assertFalse(NightLight.unlitNightMatch(EVENING_1960, Double.NaN, Double.NaN, true));
    }

    @Test
    void a1960FloodlitEveningIsNightUnderFullLights() {
        NightLight.State s = at(EVENING_1960, 0, true);
        assertTrue(s.night(), "" + s);
        assertTrue(s.pylons() && s.lightsOn());
        assertEquals(1.0, s.lampFade(), 1e-9);
    }

    @Test
    void noDateIsDaylightAndTheSkyColourKeepsDay() {
        assertFalse(NightLight.at(null, 0, Double.NaN, Double.NaN, true).lightsOn());
        assertEquals(0x96A0AA, NightLight.skyColour(0x96A0AA, 0));
        assertEquals(NightLight.NIGHT_SKY_RGB, NightLight.skyColour(0x96A0AA, 1));
    }

    @Test
    void theCornerPylonsStandOutsideThePitch() {
        for (int i = 0; i < 4; i++) {
            assertTrue(Math.abs(NightLight.pylonX(i, 52.5)) > 52.5);
            assertTrue(Math.abs(NightLight.pylonY(i, 34)) > 34);
        }
        assertEquals(4, java.util.stream.IntStream.range(0, 4)
                .mapToObj(i -> NightLight.pylonX(i, 50) + "," + NightLight.pylonY(i, 30)).distinct().count());
    }

    private static ViewFrame frame(LocalDateTime kickOff, boolean floodlit) {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.HIGH);
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(kickOff, Double.NaN, Double.NaN);
        view.setFloodlit(floodlit);
        return view;
    }

    @Test
    void pylonsOnlyOnAGroundWithTheFlag() {
        ViewFrame view = frame(EVENING_1960, true);
        PylonPass pass = new PylonPass(view);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(4, pass.pylonsDrawn());
        assertTrue(pass.state().lightsOn());
        view.setFloodlit(false);
        pass.draw(null);
        assertEquals(0, pass.pylonsDrawn(), "no flag, no pylons");
        assertNull(pass.state());
    }

    @Test
    void poolsOfLightOnlyOnAFloodlitGroundWhenDark() {
        ViewFrame view = frame(EVENING_1960, true);
        LightPass pass = new LightPass(view);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(4, pass.lights().size(), "a pool under each pylon");
        view = frame(EVENING_1960, false);
        pass = new LightPass(view);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(0, pass.lights().size(), "no flag, no pools");
        view = frame(SUMMER_AFTERNOON, true);
        pass = new LightPass(view);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(0, pass.lights().size(), "daylight, no pools");
    }
}

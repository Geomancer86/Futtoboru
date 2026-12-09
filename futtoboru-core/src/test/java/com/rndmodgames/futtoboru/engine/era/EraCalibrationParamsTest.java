package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.ai.AiParams;

/**
 * CAL-E: the era-driven engine parameters behind the 1889-93 season bands. The penalty kick of 1891 is given for
 * intentional fouls only (a share of the zone fouls, from the era data), and the cover man holds nearer each season
 * after 1889-90; 1888-89 and 1889-90 play exactly as before.
 */
class EraCalibrationParamsTest {

    private static PhysicsParams at(LocalDate day) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return new PhysicsParams().withEra(EraRules.at(day), season);
    }

    @Test
    void thePenaltyShareComesWithThe1891Laws() {
        assertEquals(0.0, at(LocalDate.of(1888, 9, 8)).laws.penaltyAwardShare);
        assertEquals(0.0, at(LocalDate.of(1891, 8, 31)).laws.penaltyAwardShare);
        PhysicsParams p1891 = at(LocalDate.of(1891, 9, 5));
        assertTrue(p1891.rules.penalties());
        assertEquals(0.2, p1891.laws.penaltyAwardShare, 1e-9);
        assertEquals(1.0, new PhysicsParams().laws.penaltyAwardShare, "the engine as built: every zone foul");
    }

    @Test
    void theEraCopiesTheLawsWithoutTouchingTheBase() {
        PhysicsParams base = new PhysicsParams();
        PhysicsParams p = base.withEra(EraRules.at(LocalDate.of(1891, 9, 5)), 1891);
        assertTrue(p.laws != base.laws);
        assertEquals(1.0, base.laws.penaltyAwardShare);
        assertEquals(base.laws.appealTrip, p.laws.appealTrip);
    }

    @Test
    void theCoverTightensFrom1890DownToItsFloor() {
        AiParams a = new AiParams();
        assertEquals(a.coverBehindM, a.coverBehindM(1888));
        assertEquals(a.coverBehindM, a.coverBehindM(1889));
        assertEquals(a.coverBehindM - a.coverTightenPerSeasonM, a.coverBehindM(1890), 1e-9);
        assertEquals(a.coverBehindM - 3 * a.coverTightenPerSeasonM, a.coverBehindM(1892), 1e-9);
        assertTrue(a.coverBehindM(1891) < a.coverBehindM(1890));
        assertEquals(a.coverBehindMinM, a.coverBehindM(1925), 1e-9);
    }
}

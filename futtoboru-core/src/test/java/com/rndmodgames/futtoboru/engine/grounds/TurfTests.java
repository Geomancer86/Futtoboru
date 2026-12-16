package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** WEAR-01: the turf wears per match (more when wet), mends between matches and over the summer, faster with care. */
@Tag("slow") // D111: 12 s, over the 2 s of a per-merge test
class TurfTests extends BaseTest {

    private static final LocalDateTime WINTER = LocalDateTime.of(1889, 1, 5, 4, 0);
    private static final LocalDateTime JUNE = LocalDateTime.of(1889, 6, 5, 4, 0);
    private static final int GOAL = 3 * Turf.COLS; // column 0, row 3: a goalmouth cell

    private static Stadium ground() {
        Stadium s = new Stadium();
        s.setCapacity(8000);
        return s;
    }

    @Test
    void aFreshGroundHasNoWearAndTopQuality() {
        Stadium s = ground();
        assertEquals(Turf.CELLS, Turf.cells(s).length);
        assertEquals(0f, Turf.cells(s)[GOAL]);
        assertEquals(100, Turf.quality(s));
        assertNull(s.getTurf(), "nothing stored until a match is played");
    }

    @Test
    void eachMatchWearsMoreAndGoalmouthsAndCentreMost() {
        Stadium s = ground();
        Turf.afterMatch(s, Surface.DRY, 0);
        float one = Turf.cells(s)[GOAL];
        int q1 = Turf.quality(s);
        Turf.afterMatch(s, Surface.DRY, 0);
        assertTrue(Turf.cells(s)[GOAL] > one, "a second match wears more");
        assertTrue(Turf.quality(s) < q1);
        float[] t = Turf.cells(s);
        int centre = (Turf.ROWS / 2) * Turf.COLS + Turf.COLS / 2;
        assertTrue(t[GOAL] > t[Turf.COLS + 2] * 3, "goalmouth wears far more than open field");
        assertTrue(t[centre] > t[Turf.COLS + 2] * 3, "the centre too");
    }

    @Test
    void aWetMatchWearsMoreThanADryOne() {
        Stadium dry = ground();
        Stadium wet = ground();
        Stadium mud = ground();
        Turf.afterMatch(dry, Surface.DRY, 0);
        Turf.afterMatch(wet, Surface.WET, 0.6);
        Turf.afterMatch(mud, Surface.MUDDY, 1.0);
        assertTrue(Turf.cells(wet)[GOAL] > Turf.cells(dry)[GOAL]);
        assertTrue(Turf.cells(mud)[GOAL] > Turf.cells(wet)[GOAL]);
        assertTrue(Turf.quality(mud) < Turf.quality(dry));
    }

    @Test
    void itMendsSlowlyBetweenMatchesAndStronglyOverTheSummer() {
        Stadium s = ground();
        for (int i = 0; i < 6; i++) {
            Turf.afterMatch(s, Surface.WET, 0.5);
        }
        float worn = Turf.cells(s)[GOAL];
        for (int d = 0; d < 14; d++) {
            Turf.recover(s, WINTER.plusDays(d), 1);
        }
        float fortnight = Turf.cells(s)[GOAL];
        assertTrue(fortnight < worn && fortnight > worn - 0.1f, "a fortnight in season mends only a little");
        for (int d = 0; d < 120; d++) {
            Turf.recover(s, JUNE.plusDays(d % 60), 1);
        }
        assertNull(s.getTurf(), "the close season mends it all: fresh again");
        assertEquals(100, Turf.quality(s));
    }

    @Test
    void groundsmenSpeedTheMending() {
        Stadium small = ground();
        Stadium big = ground();
        for (int i = 0; i < 6; i++) {
            Turf.afterMatch(small, Surface.DRY, 0);
            Turf.afterMatch(big, Surface.DRY, 0);
        }
        Club a = new Club("Small");
        small.setCapacity(4000);
        a.setStadium(small);
        Club b = new Club("Big");
        big.setCapacity(20000);
        b.setStadium(big);
        assertEquals(1.0, Turf.care(a));
        assertTrue(Turf.care(b) > 1.3, "four men keep it better");
        for (int d = 0; d < 20; d++) {
            Turf.recover(small, WINTER.plusDays(d), Turf.care(a));
            Turf.recover(big, WINTER.plusDays(d), Turf.care(b));
        }
        assertTrue(Turf.cells(big)[GOAL] < Turf.cells(small)[GOAL], "the better kept ground mends faster");
    }

    @Test
    void theDayStepMendsEveryClubsGroundTheAiClubsToo() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (!TeamSheets.isManaged(c, game) && c.getStadium() != null) {
                ai = c;
                break;
            }
        }
        assertTrue(ai != null);
        Turf.afterMatch(mine.getStadium(), Surface.DRY, 0);
        Turf.afterMatch(ai.getStadium(), Surface.DRY, 0);
        float myBefore = Turf.cells(mine.getStadium())[GOAL];
        float aiBefore = Turf.cells(ai.getStadium())[GOAL];
        assertTrue(Turf.daily(game, JUNE) >= 2);
        assertTrue(Turf.cells(mine.getStadium())[GOAL] < myBefore);
        assertTrue(Turf.cells(ai.getStadium())[GOAL] < aiBefore, "AI clubs mend by the same path");
    }

    @Test
    void theTurfSurvivesASaveRoundTripAndAnOldSaveLoadsFresh() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Stadium s = game.getCurrentClub().getStadium();
        Turf.afterMatch(s, Surface.WET, 0.7);
        Turf.afterMatch(s, Surface.DRY, 0);
        float[] before = Turf.cells(s);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "WEAR-01", LocalDateTime.of(2000, 1, 1, 0, 0)));
        float[] after = Turf.cells(loaded.getGame().getCurrentClub().getStadium());
        for (int k = 0; k < Turf.CELLS; k++) {
            assertEquals(before[k], after[k], 0.001f, "cell " + k);
        }
        s.setTurf(null); // an old save has no "turf" key
        LoadResult old = SaveCodec.decode(SaveCodec.encode(game, "WEAR-01", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertNull(old.getGame().getCurrentClub().getStadium().getTurf());
        assertEquals(100, Turf.quality(old.getGame().getCurrentClub().getStadium()));
    }
}

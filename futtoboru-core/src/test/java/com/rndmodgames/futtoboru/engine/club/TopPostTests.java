package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * MGR-03b (D73): a club latches the highest rung it has reached ({@link TopPost#latch}) and {@link ClubRoles#rungOf}
 * never reads lower once it is set, though a fallen stature would move its seeded date later.
 */
class TopPostTests {

    private static final Ladder SHIPPED = Ladder.parse(Arrays.asList(new JsonReader()
            .parse(new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json")).child));

    private static Club club(String id, Double stature) {
        Club c = new Club(id);
        c.setId((long) id.hashCode());
        c.setDataId(id);
        Country k = new Country();
        k.setDataId("england");
        c.setCountry(k);
        c.setStature(stature);
        return c;
    }

    private static ClubRoles roles() {
        return new ClubRoles(SHIPPED, WorldMode.HISTORICAL, new HashMap<>(), RandomSource.seeded(42L));
    }

    @Test
    void aLatchedClubNeverStepsBackWhenItsStatureFalls() {
        ClubRoles r = roles();
        Club great = club("aston-villa", 95.0);
        LocalDate reached = r.rungFrom(great, "secretary-manager");
        Club fallen = club("aston-villa", 5.0);
        assertTrue(r.rungFrom(fallen, "secretary-manager").isAfter(reached),
                "a small club of the same seed reaches the rung later: " + r.rungFrom(fallen, "secretary-manager"));
        assertEquals("secretary", r.rungOf(fallen, reached), "unlatched, the fallen club reads the lower rung");

        assertNull(great.getRung());
        assertEquals("secretary", TopPost.latch(r, great, reached.minusDays(1)));
        assertEquals("secretary", great.getRung());
        assertEquals("secretary-manager", TopPost.latch(r, great, reached));
        assertEquals("secretary-manager", great.getRung());

        great.setStature(5.0); // the stature falls: the dates now read later, the latch holds
        assertEquals("secretary-manager", r.rungOf(great, reached));
        assertEquals("secretary-manager", TopPost.latch(r, great, reached.plusDays(1)));
        assertEquals("secretary-manager", great.getRung(), "never steps back");
    }

    @Test
    void theLatchOnlyRisesAndAnUnknownIdIsIgnored() {
        ClubRoles r = roles();
        Club c = club("everton", 50.0);
        c.setRung("manager");
        assertEquals("manager", TopPost.latch(r, c, LocalDate.of(1888, 9, 8)));
        assertEquals("manager", c.getRung());
        Club odd = club("everton", 50.0);
        odd.setRung("chairman");
        assertEquals("secretary", r.rungOf(odd, LocalDate.of(1880, 1, 1)));
        assertEquals("secretary", TopPost.latch(r, odd, LocalDate.of(1880, 1, 1)));
        assertEquals("secretary", odd.getRung());
    }

    @Test
    void ranksFollowTheLadder() {
        assertEquals(-1, TopPost.rank(null));
        assertEquals(0, TopPost.rank("secretary"));
        assertEquals(1, TopPost.rank("secretary-manager"));
        assertEquals(2, TopPost.rank("manager"));
    }
}

package com.rndmodgames.futtoboru.engine.officials;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;

/** ARG67-REF (D85): 1966-67 Argentine matches are refereed by the real men printed in those seasons, seeded as ever. */
class Arg67RefereesTest {

    private static Club club(long id) {
        Club c = new Club("C" + id);
        c.setId(id);
        Country k = new Country();
        k.setDataId("argentina");
        c.setCountry(k);
        return c;
    }

    private static Match match(Club home, Club away, int year) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(year, 5, 14, 15, 30));
        return m;
    }

    @Test
    void the1967PoolIsTheRealRefereesOfThatYear() {
        OfficialsPool p = OfficialsPool.forCountry("argentina").onYear(1967);
        assertTrue(p.referees().size() >= 15, "referees: " + p.referees().size());
        for (Official o : p.referees()) {
            assertTrue(o.id().endsWith("-referee-1967") || o.id().endsWith("-referee-1966"), o.id());
        }
    }

    @Test
    void aMatchOf1967DrawsFromThePoolAndIsSeeded() {
        Set<String> pool = new HashSet<>();
        OfficialsPool.forCountry("argentina").onYear(1967).referees().forEach(o -> pool.add(o.id()));
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            Club h = club(100 + i);
            Club a = club(200 + i);
            Match m = match(h, a, 1967);
            String ref = MatchOfficials.of(m, h, a).referee().id();
            assertTrue(pool.contains(ref), ref);
            assertEquals(ref, MatchOfficials.of(m, h, a).referee().id());
            seen.add(ref);
        }
        assertTrue(seen.size() > 5, "spread: " + seen.size());
    }
}

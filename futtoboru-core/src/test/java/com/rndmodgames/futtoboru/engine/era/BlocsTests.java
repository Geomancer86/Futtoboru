package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.State;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/** ASM-03: clubs fall into blocs from the world (division, stature, region), kept per season start; elections tally by bloc. */
class BlocsTests {

    private static final LocalDate DAY = LocalDate.of(1967, 8, 1);

    private static Club club(long id, int level, double stature, long state, Country country) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club " + id);
        c.setCountry(country);
        League l = new League();
        l.setLevel(level);
        c.setCurrentLeague(l);
        c.setStature(stature);
        State s = new State();
        s.setId(state);
        c.setState(s);
        return c;
    }

    private static SaveGame game() {
        Country xx = new Country();
        xx.setDataId("xx");
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1967, 8, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        List<Club> clubs = new ArrayList<>();
        // 8 top-flight clubs, five of them in region 1 (the capital region), stature falling with the id; 2 lower clubs
        for (long i = 1; i <= 8; i++) {
            clubs.add(club(i, 1, 90 - i, i <= 5 ? 1 : 2, xx));
        }
        clubs.add(club(9, 2, 20, 1, xx));
        clubs.add(club(10, 2, 10, 3, xx));
        g.setAllClubs(clubs);
        return g;
    }

    @Test
    void clubsFallInBlocsFromTheWorldAndTheElectionTalliesByBloc() {
        SaveGame g = game();
        Map<String, List<Long>> blocs = Blocs.refresh(g, "xx", DAY);
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), blocs.get("big"));
        assertEquals(List.of(6L, 7L, 8L), blocs.get("small-top"));
        assertEquals(List.of(9L, 10L), blocs.get("lower"));
        assertEquals(List.of(6L, 7L, 8L, 10L), blocs.get("regions")); // outside region 1, which holds most top-flight clubs
        assertEquals(List.of("big"), Blocs.blocsOf(g, g.getAllClubs().get(0), DAY));
        assertEquals(List.of("lower", "regions"), Blocs.blocsOf(g, g.getAllClubs().get(9), DAY));
        assertEquals("1,2,3,4,5", g.getBlocs().get("xx/big")); // kept in the save for the season

        // a stature change shows on the next season start only
        g.getAllClubs().get(7).setStature(99.0);
        assertEquals(List.of(6L, 7L, 8L), Blocs.members(g, "xx", "small-top", DAY));
        Blocs.refreshAll(g, DAY.plusYears(1));
        assertEquals(List.of(5L, 6L, 7L), Blocs.members(g, "xx", "small-top", DAY)); // club 8 rose into the big five
        assertEquals(List.of(1L, 2L, 3L, 4L, 8L), Blocs.members(g, "xx", "big", DAY));

        // non-voting stakeholders exist with a placeholder disposition
        assertTrue(Blocs.stakeholders("xx", "any", DAY).stream().anyMatch(s -> s.id().equals("fans")));

        // the tally weighs a bloc voter by its member clubs, seeded
        String json = "{\"bodies\":[{\"id\":\"t\",\"name\":\"T\",\"from\":\"1950-01-01\",\"majority\":0.6,"
                + "\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":[{\"id\":\"president\",\"seats\":1,"
                + "\"electorate\":[{\"from\":\"1960-01-01\",\"voters\":[{\"kind\":\"bloc\",\"of\":\"big\",\"weight\":1},"
                + "{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}]}]}]}]}";
        LivingHistoryData.Electorate e = LivingHistoryData.parse(List.of(json), null).body("t").offices().get(0)
                .electorateOn(DAY);
        double[] t = OfficeHolders.tally(e, 3, RandomSource.seeded(3),
                v -> Blocs.members(g, "xx", v.of(), DAY).size());
        assertEquals(10 * (5 + 2), t[0] + t[1] + t[2], 1e-9); // 10 ballots per group, weighted by 5 and 2 clubs
        assertEquals(t[0], OfficeHolders.tally(e, 3, RandomSource.seeded(3),
                v -> Blocs.members(g, "xx", v.of(), DAY).size())[0], 0);
    }
}

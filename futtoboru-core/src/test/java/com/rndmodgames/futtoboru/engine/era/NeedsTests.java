package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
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

/** ASM-04: needs from a synthetic world, kept per season start, seen with a spread, and an election that follows them. */
class NeedsTests {

    private static final LocalDate DAY = LocalDate.of(1967, 8, 1);

    private static Club club(long id, int level, double stature, long state, long balance, Country country) {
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
        c.setClubBalance(BigDecimal.valueOf(balance));
        return c;
    }

    private static SaveGame game() {
        Country xx = new Country();
        xx.setDataId("xx");
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1967, 8, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 8; i++) { // top flight: the rich big names, the small ones in the red
            clubs.add(club(i, 1, 90 - i, i <= 5 ? 1 : 2, i <= 5 ? 5000 : -200, xx));
        }
        clubs.add(club(9, 2, 20, 1, -50, xx));
        clubs.add(club(10, 2, 10, 3, -80, xx));
        g.setAllClubs(clubs);
        return g;
    }

    @Test
    void needsFollowTheSituationAndTheElectionFollowsNeeds() {
        SaveGame g = game();
        Needs.refreshAll(g, DAY);
        Map<String, Double> big = Needs.of(g, "xx", "big", DAY);
        Map<String, Double> lower = Needs.of(g, "xx", "lower", DAY);
        Map<String, Double> small = Needs.of(g, "xx", "small-top", DAY);
        assertTrue(Needs.DIMS.stream().allMatch(d -> big.get(d) >= 0 && big.get(d) <= 1));
        assertTrue(lower.get("grants") > big.get("grants"));        // the lower divisions need grants more
        assertTrue(small.get("safety") > big.get("safety"));        // the indebted small clubs need safety
        assertEquals("grants", Needs.top(lower));                   // the poorest group asks for grants first
        assertTrue(Needs.of(g, "xx", "players-union", DAY).get("wages") > 0.5); // clubs in debt: wage guarantees
        assertEquals("1,2,3,4,5", g.getBlocs().get("xx/big"));      // the blocs are untouched

        // the vector moves on the next season start only
        double before = big.get("grants");
        g.getAllClubs().get(0).setClubBalance(BigDecimal.valueOf(-9000));
        assertEquals(before, Needs.of(g, "xx", "big", DAY).get("grants"), 0);
        Needs.refreshAll(g, DAY.plusYears(1));
        assertTrue(Needs.of(g, "xx", "big", DAY).get("grants") != before);

        // perception: the spread narrows with knowledge (own bloc vs a far one), bands run 1..5
        var near = Needs.stars(0.5, Needs.KNOWN_OWN);
        var far = Needs.stars(0.5, Needs.KNOWN_OTHER);
        assertTrue(far.hi() - far.lo() >= near.hi() - near.lo());
        assertTrue(Needs.band(0.9) == 5 && Needs.band(0.1) == 1);

        // the tally follows needs: groups needing safety back the candidate who offers it; needing tv, the other
        Map<String, Double> offersSafety = Map.of("safety", 1.0, "tv", 0.0);
        Map<String, Double> offersTv = Map.of("safety", 0.0, "tv", 1.0);
        String json = "{\"bodies\":[{\"id\":\"t\",\"name\":\"T\",\"from\":\"1950-01-01\",\"majority\":0.6,"
                + "\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":[{\"id\":\"president\",\"seats\":1,"
                + "\"electorate\":[{\"from\":\"1960-01-01\",\"voters\":[{\"kind\":\"bloc\",\"of\":\"a\",\"weight\":1},"
                + "{\"kind\":\"bloc\",\"of\":\"b\",\"weight\":1}]}]}]}]}";
        LivingHistoryData.Electorate e = LivingHistoryData.parse(List.of(json), null).body("t").offices().get(0)
                .electorateOn(DAY);
        double[] safety = OfficeHolders.tally(e, 2, RandomSource.seeded(5), v -> 1,
                v -> Map.of("safety", 0.9, "tv", 0.1), List.of(offersSafety, offersTv));
        double[] tv = OfficeHolders.tally(e, 2, RandomSource.seeded(5), v -> 1,
                v -> Map.of("safety", 0.1, "tv", 0.9), List.of(offersSafety, offersTv));
        assertEquals(20, safety[0] + safety[1], 1e-9);
        assertTrue(safety[0] > safety[1]);
        assertTrue(tv[1] > tv[0]);
    }
}

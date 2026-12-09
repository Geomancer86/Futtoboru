package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

/** ASM-05: the bloc vote: same seed, same result; a trusting bloc follows its needs; forecast, saved result and why. */
class BlocVoteTests {

    private static final LocalDate DAY = LocalDate.of(1967, 8, 1);

    private static BlocVote.Group bloc(String id, Map<String, Double> needs, double trust) {
        return new BlocVote.Group(id, "bloc", 5, true, needs, trust, 0, 0);
    }

    @Test
    void sameSeedSameResultAndATrustingBlocFollowsItsNeeds() {
        Map<String, Double> needsSafety = Map.of("safety", 0.9, "tv", 0.1);
        List<BlocVote.Option> gives = BlocVote.motion("the motion", Map.of("safety", 1.0));
        List<BlocVote.Option> takes = BlocVote.motion("the motion", Map.of("safety", -1.0));

        // high trust: the bloc follows its needs, for a motion that meets them, against one that takes them away
        BlocVote.Stance yes = BlocVote.stances(List.of(bloc("a", needsSafety, 0.9)), gives).get(0);
        BlocVote.Stance no = BlocVote.stances(List.of(bloc("a", needsSafety, 0.9)), takes).get(0);
        assertTrue(yes.share()[0] > 0.8, "trusting and served: for");
        assertTrue(no.share()[0] < 0.2, "trusting and harmed: against");
        assertEquals("safety", yes.need());
        // low trust discounts the same offer: far less sure for it
        BlocVote.Stance wary = BlocVote.stances(List.of(bloc("a", needsSafety, 0.1)), gives).get(0);
        assertTrue(wary.share()[0] < 0.6 && wary.share()[0] < yes.share()[0]);
        // favours owed to the chair move a bloc toward his motion
        BlocVote.Group owing = new BlocVote.Group("a", "bloc", 5, true, needsSafety, 0.1, 1, 0);
        assertTrue(BlocVote.stances(List.of(owing), gives).get(0).share()[0] > wary.share()[0]);

        // same seed, same ballots; every group casts BALLOTS ballots of its weight
        List<BlocVote.Group> groups = List.of(bloc("a", needsSafety, 0.5), bloc("b", Map.of("tv", 0.8), 0.7),
                new BlocVote.Group("fans", BlocVote.STAKEHOLDER, 0, false, Map.of("prices", 0.9), 0.5, 0, 0));
        BlocVote.Result r1 = BlocVote.vote(groups, gives, RandomSource.seeded(42).fork("pol:t:1967-08-01"));
        BlocVote.Result r2 = BlocVote.vote(groups, gives, RandomSource.seeded(42).fork("pol:t:1967-08-01"));
        assertArrayEquals(r1.tally(), r2.tally());
        assertEquals(BlocVote.encode(DAY, r1, gives), BlocVote.encode(DAY, r2, gives));
        assertEquals(2 * BlocVote.BALLOTS * 5, r1.cast(), 1e-9);
        assertEquals(0, r1.groups().get(2).cast(), 1e-9, "a stakeholder never votes");
    }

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

    @Test
    void anElectorateVoteGoesThroughMeetingsWithAForecastAndAWhyPerBloc() {
        Country xx = new Country();
        xx.setDataId("xx");
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1967, 8, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 8; i++) {
            clubs.add(club(i, 1, 90 - i, i <= 5 ? 1 : 2, i <= 5 ? 5000 : -200, xx));
        }
        clubs.add(club(9, 2, 20, 1, -50, xx));
        clubs.add(club(10, 2, 10, 3, -80, xx));
        g.setAllClubs(clubs);
        String json = "{\"bodies\":[{\"id\":\"t\",\"name\":\"T\",\"from\":\"1950-01-01\",\"majority\":0.6,"
                + "\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":[{\"id\":\"president\",\"seats\":1,"
                + "\"electorate\":[{\"from\":\"1960-01-01\",\"voters\":[{\"kind\":\"bloc\",\"of\":\"big\",\"weight\":1},"
                + "{\"kind\":\"bloc\",\"of\":\"small-top\",\"weight\":1},{\"kind\":\"bloc\",\"of\":\"lower\",\"weight\":1}]}]}]}]}";
        LivingHistoryData.Body body = LivingHistoryData.parse(List.of(json), null).body("t");
        LivingHistoryData.Electorate e = BlocVote.assembly(body, DAY);
        assertNotNull(e, "a bloc electorate is the body's assembly");

        List<BlocVote.Option> motion = BlocVote.motion("a solvency law", BlocVote.effect(PressureLedger.SOLVENCY));
        List<BlocVote.Stance> forecast = Meetings.electorateForecast(g, "t", "xx", e, DAY, motion);
        assertEquals(3 + Blocs.stakeholders("xx", "t", DAY).size(), forecast.size());
        assertFalse(BlocVote.forecastText(forecast.get(0), motion, Needs.KNOWN_OTHER).isEmpty());

        BlocVote.Result r = Meetings.electorateVote(g, "t", "xx", e, DAY, motion, RandomSource.seeded(3).fork("pol:t"));
        assertEquals((5 + 3 + 2) * BlocVote.BALLOTS, r.cast(), 1e-9, "each bloc weighs its member clubs");
        String saved = BlocVote.encode(DAY, r, motion);
        assertEquals(saved, BlocVote.encode(DAY,
                Meetings.electorateVote(g, "t", "xx", e, DAY, motion, RandomSource.seeded(3).fork("pol:t")), motion));
        BlocVote.Saved back = BlocVote.decode(saved);
        assertEquals(DAY, back.day());
        assertEquals(forecast.size(), back.groups().size());
        for (BlocVote.SavedGroup sg : back.groups()) {
            assertFalse(BlocVote.whyText(sg, back.winner()).isEmpty());
        }

        // trust is saved per body and group; a new chair starts it again
        BlocVote.setTrust(g, "t", "big", 0.9);
        assertEquals(0.9, BlocVote.trust(g, "t", "big"), 1e-9);
        BlocVote.newChair(g, "t");
        assertEquals(BlocVote.TRUST_DEFAULT, BlocVote.trust(g, "t", "big"), 1e-9);
    }
}

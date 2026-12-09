package com.rndmodgames.futtoboru.engine.travel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tour;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SEA-LEG-01 / TOUR-01: the sea leg (days at sea by era, a ferry for the Irish Sea, the fare), the tour's economics and
 * rules, and the whole tour through the day loop's step: sail, play, come home tired, one news line.
 */
class TourTests extends BaseTest {

    private static final TravelRules R = TravelRules.CODE;

    private static Club club(long id, double stature, String balance) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setStature(stature);
        c.setClubBalance(new BigDecimal(balance));
        return c;
    }

    @Test
    void theSeaRulesArePinned() {
        assertEquals(1900.0, R.get("sea-anchor-year-1"));
        assertEquals(24.0, R.get("sea-days-1"));
        assertEquals(1925.0, R.get("sea-anchor-year-2"));
        assertEquals(16.0, R.get("sea-days-2"));
        assertEquals(22.0, R.get("sea-fare-pounds-per-man"));
        assertEquals(8.0, R.get("ferry-hours"));
        assertEquals(1904.0, R.get("tour-from-season"));
        assertEquals(4.0, R.get("tour-games"));
        assertEquals(900.0, R.get("tour-guarantee-pounds"));
    }

    @Test
    void daysAtSeaFallWithTheEra() {
        assertEquals(24, Travel.oceanDays(R, 1900), "3-4 weeks around 1900");
        assertEquals(16, Travel.oceanDays(R, 1925), "2-3 weeks by the 1920s");
        int d1910 = Travel.oceanDays(R, 1910);
        assertTrue(d1910 < 24 && d1910 > 16, "between: " + d1910);
        assertEquals(32, Travel.oceanDays(R, 1850), "never past the bound");
        assertEquals(12, Travel.oceanDays(R, 1990), "never under the bound");
    }

    @Test
    void theIrishSeaIsAFerryAndTheFareIsPerMan() {
        Travel.Journey j = Travel.journey(R, "ulsterville-avenue", "anfield", 1888);
        assertNotNull(j.sea(), "Belfast to Liverpool crosses the water");
        assertFalse(j.sea().ocean());
        assertEquals(120, j.sea().farePence());
        Travel.Journey land = Travel.journey(R, "anfield", "turf-moor", 1888);
        assertNull(land.sea());
        TravelPlan plan = new TravelPlan(TravelPlan.Mode.THIRD, true);
        Travel.Option withSea = Travel.option(R, j, plan);
        Travel.Option without = Travel.option(R, new Travel.Journey(j.km(), j.known(), j.season()), plan);
        assertEquals(120 * 2 * 14, withSea.costPence() - without.costPence(), "the ferry fare, there and back, per man");
        assertTrue(withSea.fatigueAdd() > without.fatigueAdd());
        assertEquals(without.hours() + 8, withSea.hours(), 1e-9);
    }

    @Test
    void anOceanLegCostsFaresAndDays() {
        Travel.Journey j = new Travel.Journey(100, true, 1900, Travel.ocean(R, 1900));
        Travel.Option o = Travel.option(R, j, new TravelPlan(TravelPlan.Mode.THIRD, true));
        assertTrue(o.hours() > 24 * 24);
        assertTrue(o.costPence() >= 22 * 240 * 2 * 14, "the fares of the whole party both ways");
        assertEquals(24, o.sea().days());
    }

    @Test
    void theOfferIsPricedFromTheRules() {
        Club c = club(5, 50, "5000");
        assertNull(Tours.offerFor(R, c, 1903, LocalDate.of(1903, 5, 2)), "no tours before the era");
        Tours.Offer o = Tours.offerFor(R, c, 1904, LocalDate.of(1904, 5, 2));
        assertNotNull(o);
        assertEquals(LocalDate.of(1904, 5, 15), o.departure());
        assertEquals(23, o.seaDays());
        assertEquals(58, o.returning().toEpochDay() - o.departure().toEpochDay());
        assertEquals(9, o.weeksAway());
        int fares = 22 * 240 * 2 * 14;
        int keep = 60 * 14 * 58;
        assertEquals(fares + keep, o.costPence());
        assertEquals(Math.round(900 * 240 * (0.8 + 50 * 0.01)), o.guaranteePence());
        assertEquals(Math.round(120 * 240 * 0.4 * 4), o.gatePence());
        assertTrue(o.netPence() > 0, "the guarantee covers the fares by default");
    }

    @Test
    void aClubMayOnlyTakeWhatItCanAndOnlyInTheWindow() {
        Club c = club(5, 50, "5000");
        LocalDate may = LocalDate.of(1904, 5, 2);
        Tours.Offer o = Tours.offerFor(R, c, 1904, may);
        assertEquals(Tours.Reason.NONE, Tours.check(R, c, o, may, false));
        assertEquals(Tours.Reason.CLOSED, Tours.check(R, c, o, LocalDate.of(1904, 7, 1), false));
        assertEquals(Tours.Reason.SMALL, Tours.check(R, club(6, 10, "5000"), o, may, false));
        assertEquals(Tours.Reason.POOR, Tours.check(R, club(7, 50, "100"), o, may, false));
        assertEquals(Tours.Reason.NONE, Tours.accept(null, R, c, o, may, false));
        assertEquals(Tours.Reason.ALREADY, Tours.check(R, c, o, may, false));
        Tour t = Tours.open(c);
        assertNotNull(t);
        assertEquals(4, t.getGames().size());
        assertTrue(t.getGames().get(0).isGenerated(), "no club of the host country is loaded: generated sides");
        assertTrue(Tours.awayOn(c, LocalDate.of(1904, 6, 20)));
        assertFalse(Tours.awayOn(c, LocalDate.of(1904, 5, 14)));
        assertFalse(Tours.awayOn(c, o.returning()));
    }

    @Test
    void anAiClubIsKeptFromARiskyTour() {
        Club c = club(5, 50, "900");
        LocalDate may = LocalDate.of(1904, 5, 2);
        Tours.Offer o = Tours.offerFor(R, c, 1904, may);
        // 900 pounds covers the cost (about 820 pounds) but not twice over
        assertEquals(Tours.Reason.POOR, Tours.check(R, club(5, 50, "900"), o, may, true));
        assertEquals(Tours.Reason.NONE, Tours.check(R, club(5, 50, "900"), o, may, false));
    }

    @Test
    @Tag("slow") // a new game: over 2 s
    void aTourRunsThroughTheDayLoopsStepAndTheMenComeHomeTired() {
        application.setSeed(1904L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        mine.setStature(60.0);
        mine.setClubBalance(new BigDecimal("5000"));
        mine.getScheduledMatches().clear();
        mine.getProposedMatches().clear();
        LocalDate may = LocalDate.of(1904, 5, 2);
        Tours.Offer o = Tours.offerFor(R, mine, 1904, may);
        assertEquals(Tours.Reason.NONE, Tours.accept(game, R, mine, o, may, false));
        Tour t = Tours.open(mine);
        for (Player p : mine.getPlayers()) {
            p.setFatigue(10.0);
        }
        BigDecimal before = mine.getClubBalance();
        List<Message> news = new ArrayList<>();
        RandomSource root = RandomSource.seeded(1904L);
        for (LocalDate d = may; !d.isAfter(o.returning().plusDays(1)); d = d.plusDays(1)) {
            Tours.daily(game, R, d, root, news::add);
        }
        assertEquals(Tour.HOME, t.getState());
        assertEquals(4, t.getGames().stream().filter(Tour.Game::isPlayed).count());
        assertTrue(t.isGuaranteePaid());
        assertEquals(Math.round(120 * 240 * 0.4) * 4L, t.getGatePence());
        BigDecimal net = mine.getClubBalance().subtract(before);
        assertEquals(0, net.compareTo(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(o.netPence())),
                "the books end where the offer said: " + net);
        double tired = Math.min(R.get("sea-fatigue-max"), R.get("sea-fatigue-per-day") * 24) + 1.5 * 4;
        assertEquals(10.0 + tired, Fatigue.of(mine.getPlayers().get(0)), 1e-6, "tired on return");
        assertEquals(1, news.stream().filter(m -> "TOUR_NEWS".equals(m.getMessageType())).count(), "one line per tour");
        assertNotNull(t.getNews());
        assertFalse(com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.hasMatchOn(mine,
                LocalDate.of(1904, 8, 30), null), "free again once home");
    }

    @Test
    @Tag("slow") // a new game: over 2 s
    void theAiClubsTourAlsoAndTheSameSeedGivesTheSameSummer() {
        application.setSeed(1904L);
        SaveGame game = NewGameFixture.newGame(application);
        for (Club c : game.getAllClubs()) {
            c.setStature(70.0);
            c.setClubBalance(new BigDecimal("9000"));
            c.getScheduledMatches().clear();
            c.getProposedMatches().clear();
        }
        LocalDate day = LocalDate.of(1904, 5, 5);
        Tours.daily(game, R, day, RandomSource.seeded(7L), null);
        List<Long> first = touring(game);
        assertTrue(first.size() <= 3, "at most the cap");
        for (Club c : game.getAllClubs()) {
            c.getTours().clear();
        }
        Tours.daily(game, R, day, RandomSource.seeded(7L), null);
        assertEquals(first, touring(game), "deterministic");
        for (Club c : game.getAllClubs()) {
            if (c == game.getCurrentClub()) {
                assertTrue(c.getTours().isEmpty(), "the player's club is never sent");
            }
        }
    }

    private static List<Long> touring(SaveGame game) {
        List<Long> ids = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c.getId() != null && Tours.open(c) != null && !ids.contains(c.getId())) {
                ids.add(c.getId());
            }
        }
        return ids;
    }
}

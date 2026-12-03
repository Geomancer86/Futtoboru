package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GRD-02: some of the gate goes missing, by the ground, the gatemen and the crowd; turnstiles and a watch cut it. */
@Tag("slow")
class GateLeakageTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 8, 4, 0);
    private SaveGame game;
    private Club club;
    private ClubCommittee committee;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        committee = CommitteeManager.ensure(game, club, application.random());
        committee.getMotions().clear();
        committee.getGroundWorks().clear();
        committee.getGroundBuilt().clear();
        committee.setGateWatched(false);
        club.setClubBalance(new BigDecimal("5000"));
        club.getStadium().setCapacity(8000);
    }

    private void build(Club c, String kind) {
        c.getCommittee().getGroundBuilt().add(new GroundWork(kind, MAY, MAY, 1, 0));
    }

    @Test
    void theShareFallsWithFencingAndMoreWithTurnstiles() {
        double open = GateLeakage.share(club, 50, GateLeakage.CROWD_FULL);
        build(club, GroundWorks.FENCING);
        double fenced = GateLeakage.share(club, 50, GateLeakage.CROWD_FULL);
        build(club, GroundWorks.TURNSTILES);
        double turnstiles = GateLeakage.share(club, 50, GateLeakage.CROWD_FULL);
        assertEquals(0.12, open, 1e-9, "an open ground, middling gatemen, a full crowd: 6% climbs in, 6% pocketed");
        assertTrue(fenced < open, "fencing keeps climbers out");
        assertTrue(turnstiles < fenced / 2, "turnstiles count every man in: " + turnstiles);
    }

    @Test
    void honestGatemenAndAWatchLoseLess() {
        assertTrue(GateLeakage.share(club, 20, 4000) > GateLeakage.share(club, 80, 4000), "honesty counts");
        double unwatched = GateLeakage.share(club, 30, 4000);
        GateLeakage.setWatched(club, true);
        assertTrue(GateLeakage.share(club, 30, 4000) < unwatched, "a committee man at the gate");
        assertEquals(GateLeakage.pocketShare(club, 100), 0.0, 1e-9, "honest men pocket nothing");
    }

    @Test
    void aBigCrowdHidesMoreButNeverPastTheCap() {
        assertTrue(GateLeakage.share(club, 40, 500) < GateLeakage.share(club, 40, 6000));
        assertEquals(GateLeakage.share(club, 40, GateLeakage.CROWD_FULL), GateLeakage.share(club, 40, 40000), 1e-9);
        assertTrue(GateLeakage.share(club, 0, 40000) <= GateLeakage.MAX_SHARE);
    }

    @Test
    void theGatemenAreDrawnOnceAndTheSameForTheSameSeed() {
        int h = GateLeakage.honesty(club, RandomSource.seeded(7L));
        assertTrue(h >= GateLeakage.HONESTY_LOW && h <= GateLeakage.HONESTY_HIGH);
        assertEquals(h, GateLeakage.honesty(club, RandomSource.seeded(99L)), "kept once drawn");
        committee.setGatemenHonesty(null);
        assertEquals(h, GateLeakage.honesty(club, RandomSource.seeded(7L)), "the same seed, the same gatemen");
    }

    @Test
    void countTakesTheShareOffAndKeepsWhatWentMissing() {
        committee.setGatemenHonesty(50);
        Match m = new Match();
        m.setAttendance(GateLeakage.CROWD_FULL);
        BigDecimal counted = GateLeakage.count(club, m, new BigDecimal("100.00"), RandomSource.seeded(1L));
        assertEquals(0, counted.compareTo(new BigDecimal("88.00")), "12% of 100 pounds goes missing");
        assertEquals(0, m.getGateMissing().compareTo(new BigDecimal("12.00")));
        m.setMatchRevenue(counted);
        assertEquals(12, GateLeakage.missingPercent(m));
        assertNotNull(GateLeakage.rowLine(m), "the book names it");
        Match neutral = new Match();
        neutral.setVenue("kennington-oval");
        assertEquals(0, GateLeakage.count(club, neutral, BigDecimal.TEN, RandomSource.seeded(1L)).compareTo(BigDecimal.TEN),
                "a neutral ground is not the club's gate");
        assertNull(GateLeakage.rowLine(neutral));
    }

    @Test
    void turnstilesAreAGroundWorkVotedPaidFittedOnceAndCutTheShare() {
        committee.setConfidence(90);
        for (CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(1.0);
        }
        committee.setGatemenHonesty(50);
        double before = GateLeakage.share(club, 50, GateLeakage.CROWD_FULL);
        assertNull(Motions.whyNot(game, club, GroundWorks.TURNSTILES, MAY));
        BigDecimal purse = club.getClubBalance();
        assertTrue(Motions.put(game, club, GroundWorks.TURNSTILES, MAY, application.random()).isPassed());
        assertEquals(0, purse.subtract(club.getClubBalance()).compareTo(new BigDecimal("60")), "60 pounds paid");
        GroundWorks.daily(game, GroundWorks.underWay(club).getReadyOn(), null);
        assertTrue(GroundWorks.built(club, GroundWorks.TURNSTILES));
        assertEquals(8000, club.getStadium().getCapacity().intValue(), "no room added");
        assertTrue(GateLeakage.share(club, 50, GateLeakage.CROWD_FULL) < before / 2);
        assertEquals("motion_ground_have", GroundWorks.whyNot(club, GroundWorks.TURNSTILES, MAY.plusYears(1)));
    }

    @Test
    void changingTheGatemenCostsTwoPoundsAndWaitsAMonth() {
        committee.setGatemenHonesty(25);
        BigDecimal purse = club.getClubBalance();
        assertTrue(GateLeakage.change(club, MAY, RandomSource.seeded(3L)));
        assertEquals(0, purse.subtract(club.getClubBalance()).compareTo(new BigDecimal("2")));
        int drawn = committee.getGatemenHonesty();
        assertEquals("gatemen_change_wait", GateLeakage.changeWhyNot(club, MAY.plusDays(10)));
        assertFalse(GateLeakage.change(club, MAY.plusDays(10), RandomSource.seeded(3L)));
        assertNull(GateLeakage.changeWhyNot(club, MAY.plusDays(GateLeakage.CHANGE_DAYS)));
        committee.setGatemenHonesty(25);
        committee.setGatemenChangedOn(null);
        GateLeakage.change(club, MAY, RandomSource.seeded(3L));
        assertEquals(drawn, committee.getGatemenHonesty().intValue(), "the same day and seed, the same new men");
        club.setClubBalance(BigDecimal.ONE);
        committee.setGatemenChangedOn(null);
        assertEquals("motion_no_money", GateLeakage.changeWhyNot(club, MAY));
    }

    @Test
    void aWatchIsPaidOnTheFirstOfTheMonth() {
        GateLeakage.setWatched(club, true);
        BigDecimal purse = club.getClubBalance();
        GateLeakage.daily(game, LocalDateTime.of(1889, 6, 2, 4, 0), RandomSource.seeded(1L));
        assertEquals(0, purse.compareTo(club.getClubBalance()), "not on the 2nd");
        GateLeakage.daily(game, LocalDateTime.of(1889, 7, 1, 4, 0), RandomSource.seeded(1L));
        assertEquals(0, purse.subtract(club.getClubBalance()).compareTo(new BigDecimal("0.25")), "five shillings");
    }

    @Test
    void aiClubsChangeLightFingeredGatemenAndWatchMiddlingOnesByTheirBalance() {
        Club rich = null;
        Club poor = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c == club || CommitteeManager.ensure(game, c, application.random()) == null) {
                continue;
            }
            if (rich == null) {
                rich = c;
            } else if (poor == null) {
                poor = c;
            }
        }
        assertNotNull(poor);
        rich.setClubBalance(new BigDecimal("1000"));
        rich.getCommittee().setGatemenHonesty(25);
        rich.getCommittee().setGatemenChangedOn(null);
        poor.setClubBalance(new BigDecimal("1"));
        poor.getCommittee().setGatemenHonesty(25);
        committee.setGatemenHonesty(25);
        LocalDateTime aiDay = LocalDateTime.of(1889, 10, Motions.AI_DAY, 4, 0);
        GateLeakage.daily(game, aiDay.minusDays(1), RandomSource.seeded(5L));
        assertNull(rich.getCommittee().getGatemenChangedOn(), "the 7th: nothing");
        GateLeakage.daily(game, aiDay, RandomSource.seeded(5L));
        assertEquals(aiDay, rich.getCommittee().getGatemenChangedOn(), "a rich AI club changes light-fingered men");
        assertTrue(rich.getClubBalance().compareTo(new BigDecimal("1000")) < 0, "and pays");
        assertNull(poor.getCommittee().getGatemenChangedOn(), "a poor one cannot");
        assertFalse(poor.getCommittee().isGateWatched());
        assertEquals(25, committee.getGatemenHonesty().intValue(), "the player's club is left to its secretary");
        rich.getCommittee().setGatemenHonesty(50);
        rich.getCommittee().setGateWatched(false);
        GateLeakage.daily(game, aiDay.plusMonths(1), RandomSource.seeded(5L));
        assertTrue(rich.getCommittee().isGateWatched(), "middling men: a watch on the gate");
        build(rich, GroundWorks.TURNSTILES);
        GateLeakage.daily(game, aiDay.plusMonths(2), RandomSource.seeded(5L));
        assertFalse(rich.getCommittee().isGateWatched(), "turnstiles: no watch needed");
    }

    @Test
    void theGateLineNamesTheGroundTheGatemenAndTheShare() {
        committee.setGatemenHonesty(20);
        String line = GateLeakage.gateLine(club, null);
        assertTrue(line.contains(com.rndmodgames.localization.LanguageModLoader.getValue("gatemen_honesty_0")), line);
        assertTrue(line.contains(Math.round(GateLeakage.share(club, 20, GateLeakage.CROWD_FULL) * 100) + "%"), line);
    }
}

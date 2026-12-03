package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TR-4b: the week away has venues and tiers (inn, seaside, spa): price, travel, gain, spree risk; a booking above the
 * cost band is voted by name; a full house turns a booking away; AI clubs pick by purse and the tie's weight and vote
 * too; the booking is saved.
 */
@org.junit.jupiter.api.Tag("slow")
class AwayVenuesTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private ClubCommittee committee;
    private long nextTie = 9_500_000L;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        committee = CommitteeManager.ensure(game, club, application.random());
        committee.getMotions().clear();
        club.setClubBalance(new BigDecimal("5000"));
    }

    private static TrainingRules rules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }

    private void mood(int confidence, double generosity) {
        committee.setConfidence(confidence);
        for (CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(generosity);
        }
    }

    private Club other() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getPlayers().size() >= 11) {
                return c;
            }
        }
        throw new IllegalStateException("no other club");
    }

    /** A cup tie in {@code days} days whose house is (or is not) full for that tier; ids are tried until it is so. */
    private Match tie(Club home, Club away, int days, String weekId, boolean full) {
        AwayVenues.Tier tier = AwayVenues.tier(weekId);
        while (true) {
            Match m = new Match();
            m.setId(nextTie++);
            m.setHomeClubId(home.getId());
            m.setAwayClubId(away.getId());
            m.setMatchType(Match.CUP_MATCH);
            m.setMatchDateTime(game.getGameDate().toLocalDate().plusDays(days).atTime(15, 0));
            m.setIsPlayed(false);
            if (AwayVenues.isFull(home, m, tier) == full) {
                home.getScheduledMatches().add(m);
                away.getScheduledMatches().add(m);
                return m;
            }
        }
    }

    @Test
    void eachTierHasItsPriceTravelGainAndSpreeRisk() {
        tie(club, other(), 8, "seaside", false);
        LocalDateTime now = game.getGameDate();
        Training.Quote inn = Training.quote(club, AwayVenues.INN, now, rules());
        Training.Quote sea = Training.quote(club, AwayVenues.SEASIDE, now, rules());
        Training.Quote spa = Training.quote(club, AwayVenues.SPA, now, rules());
        assertTrue(inn.stayPence() < sea.stayPence() && sea.stayPence() < spa.stayPence(), "dearer up the tiers");
        int men = TrainingMethods.squadSize(club);
        AwayVenues.Tier t = AwayVenues.tier(AwayVenues.SEASIDE);
        assertEquals((t.perManDayPence() * sea.days() + t.farePence()) * men, sea.stayPence(), "board a man a day + fare");
        assertEquals(0, AwayVenues.tier(AwayVenues.INN).travelDays());
        assertEquals(1, t.travelDays());
        assertEquals(1, AwayVenues.tier(AwayVenues.SPA).travelDays());
        // the same wages made good in each: the men are away the same days
        assertEquals(Training.awayWagesPence(club, inn.days()), inn.wagesPence());
        // gain: the spa gives the best condition; the sea air the best spirits; the travel day costs the sea a sixth
        double gInn = AwayVenues.conditionOf(AwayVenues.week(rules(), AwayVenues.INN), 6);
        double gSea = AwayVenues.conditionOf(AwayVenues.week(rules(), AwayVenues.SEASIDE), 6);
        double gSpa = AwayVenues.conditionOf(AwayVenues.week(rules(), AwayVenues.SPA), 6);
        assertTrue(gSpa > gSea && gSpa > gInn, "spa best: " + gInn + " " + gSea + " " + gSpa);
        assertEquals(22 * 5 / 6.0, gSea, 1e-9);
        assertTrue(AwayVenues.spiritsMul(AwayVenues.SEASIDE) > AwayVenues.spiritsMul(AwayVenues.INN));
        // spree risk: seaside > inn > spa
        double rInn = TrainingMethods.spreeChance(game, club, AwayVenues.INN, 1888, rules());
        double rSea = TrainingMethods.spreeChance(game, club, AwayVenues.SEASIDE, 1888, rules());
        double rSpa = TrainingMethods.spreeChance(game, club, AwayVenues.SPA, 1888, rules());
        assertTrue(rSea > rInn && rInn > rSpa, rSea + " " + rInn + " " + rSpa);
        // the resorts named
        assertTrue(AwayVenues.tier(AwayVenues.SEASIDE).resorts().containsAll(List.of("Southport", "Lytham", "Blackpool")));
        assertTrue(AwayVenues.tier(AwayVenues.SPA).resorts().contains("Matlock"));
        assertEquals(3, AwayVenues.offers(rules()).size(), "the spa has a code default week");
    }

    @Test
    void aBookingBelowTheBandIsBookedWithoutAVote() {
        club.getPlayers().subList(14, club.getPlayers().size()).clear(); // a small squad keeps the inn under the band
        tie(club, other(), 8, AwayVenues.INN, false);
        Training.Quote q = Training.quote(club, AwayVenues.INN, game.getGameDate(), rules());
        assertFalse(q.needsVote(), "the inn is under the band: " + q.totalPence());
        assertEquals(Training.Booking.BOOKED,
                Training.requestWeek(game, club, AwayVenues.INN, game.getGameDate(), rules(), null));
        assertTrue(committee.getMotions().isEmpty(), "no vote below the band");
    }

    @Test
    void aBookingAboveTheBandIsVotedByNameAndCarried() {
        mood(90, 1.0);
        Match tie = tie(club, other(), 8, AwayVenues.SEASIDE, false);
        Training.Quote q = Training.quote(club, AwayVenues.SEASIDE, game.getGameDate(), rules());
        assertTrue(q.needsVote(), "the seaside is above the band: " + q.totalPence());
        BigDecimal before = club.getClubBalance();
        assertEquals(Training.Booking.BOOKED,
                Training.requestWeek(game, club, AwayVenues.SEASIDE, game.getGameDate(), rules(), null));
        assertEquals(1, committee.getMotions().size());
        CommitteeMotion m = committee.getMotions().get(0);
        assertTrue(m.isPassed() && m.isBooking());
        assertEquals(AwayVenues.SEASIDE, m.getDetail());
        assertEquals(tie.getId(), m.getMatchId());
        assertEquals(committee.getMembers().size(), m.getVotes().size(), "every man votes by name");
        assertEquals(committee.getMembers().get(0).getFullName(), m.getVotes().get(0).getName());
        assertEquals(0, before.subtract(Shortlists.pounds(q.totalPence())).compareTo(club.getClubBalance()));
        SpecialTrainingWeek booked = Training.bookedFor(club, tie);
        assertNotNull(booked);
        assertTrue(AwayVenues.tier(AwayVenues.SEASIDE).resorts().contains(booked.getResort()), booked.getResort());
        // it does not use up the one motion a month
        assertNull(Motions.whyNot(game, club, CommitteeMotion.WAGE_BAND, game.getGameDate()));
    }

    @Test
    void aBookingAboveTheBandCanBeVotedDown() {
        mood(15, 0.0);
        Match tie = tie(club, other(), 8, AwayVenues.SPA, false);
        BigDecimal before = club.getClubBalance();
        assertEquals(Training.Booking.LOST,
                Training.requestWeek(game, club, AwayVenues.SPA, game.getGameDate(), rules(), null));
        assertEquals(1, committee.getMotions().size());
        assertFalse(committee.getMotions().get(0).isPassed());
        assertNull(Training.bookedFor(club, tie), "nothing booked");
        assertEquals(0, before.compareTo(club.getClubBalance()), "nothing paid");
        assertTrue(Motions.askedFor(club, tie));
    }

    @Test
    void aFullHouseTurnsTheBookingAwayTheSameEveryTime() {
        mood(90, 1.0);
        Match tie = tie(club, other(), 8, AwayVenues.SEASIDE, true);
        for (int i = 0; i < 3; i++) {
            assertEquals(Training.Booking.FULL,
                    Training.requestWeek(game, club, AwayVenues.SEASIDE, game.getGameDate(), rules(), null));
        }
        assertNull(Training.bookedFor(club, tie));
        assertTrue(committee.getMotions().isEmpty(), "a full house is turned away before any vote");
        // another place has room (the inn is not full for this tie unless its own draw says so)
        if (!AwayVenues.isFull(club, tie, AwayVenues.tier(AwayVenues.INN))) {
            assertNotNull(Training.quote(club, AwayVenues.INN, game.getGameDate(), rules()));
        }
    }

    @Test
    void anAiClubPicksByPurseAndTheTiesWeight() {
        Club ai = other();
        Match big = new Match();
        big.setRound(5);
        Match small = new Match();
        small.setRound(1);
        ai.setClubBalance(new BigDecimal("5000"));
        assertEquals(AwayVenues.SPA, AwayVenues.aiPick(ai, big, 6, 4.0));
        assertEquals(AwayVenues.INN, AwayVenues.aiPick(ai, small, 6, 4.0));
        Match mid = new Match();
        mid.setRound(3);
        assertEquals(AwayVenues.SEASIDE, AwayVenues.aiPick(ai, mid, 6, 4.0));
        // a thinner purse sends the pick down a tier or two; a bare one cannot go at all
        int men = TrainingMethods.squadSize(ai);
        int inn = AwayVenues.stayPence(ai, AwayVenues.tier(AwayVenues.INN), 6) + Training.awayWagesPence(ai, 6);
        ai.setClubBalance(Shortlists.pounds(inn).multiply(BigDecimal.valueOf(4.5)));
        assertEquals(AwayVenues.INN, AwayVenues.aiPick(ai, big, 6, 4.0), "a thin purse: the inn, " + men + " men");
        ai.setClubBalance(BigDecimal.ONE);
        assertNull(AwayVenues.aiPick(ai, big, 6, 4.0));
    }

    @Test
    void aiClubsGoAwayAboveTheBandThroughTheSameVoteByName() {
        List<Club> ais = new ArrayList<>();
        LocalDate today = game.getGameDate().toLocalDate();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getPlayers() != null && c.getPlayers().size() >= 11 && ais.size() < 24) {
                ais.add(c);
            }
        }
        for (int i = 0; i + 1 < ais.size(); i += 2) {
            Club a = ais.get(i);
            Club b = ais.get(i + 1);
            for (Club c : List.of(a, b)) {
                c.setClubBalance(new BigDecimal("9000"));
                ClubCommittee cc = CommitteeManager.ensure(game, c, application.random());
                cc.getMotions().clear();
                cc.setConfidence(90);
                for (CommitteeMember m : cc.getMembers()) {
                    m.setGenerosity(1.0);
                }
            }
            Match m = new Match();
            m.setId(9_600_000L + i);
            m.setHomeClubId(a.getId());
            m.setAwayClubId(b.getId());
            m.setMatchType(Match.CUP_MATCH);
            m.setRound(5);
            m.setMatchDateTime(today.plusDays(12).atTime(15, 0));
            m.setIsPlayed(false);
            a.getScheduledMatches().add(m);
            b.getScheduledMatches().add(m);
        }
        LocalDateTime day = game.getGameDate();
        for (int i = 0; i < 6; i++) {
            day = day.plusDays(1);
            game.setGameDate(day);
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null), day);
        }
        int dear = 0;
        int voted = 0;
        int away = 0;
        for (Club c : ais) {
            for (SpecialTrainingWeek w : c.getTraining().getWeeks()) {
                if (!AwayVenues.INN.equals(w.getWeek())) {
                    away++;
                }
                if (w.getTotalPence() > AwayVenues.COMMITTEE_BAND_PENCE) {
                    dear++;
                    assertTrue(c.getCommittee().getMotions().stream()
                            .anyMatch(m -> m.isBooking() && m.isPassed() && w.getWeek().equals(m.getDetail())),
                            c.getName() + " voted its week by name");
                    voted++;
                } else {
                    assertTrue(c.getCommittee().getMotions().isEmpty(), "no vote under the band");
                }
            }
        }
        assertTrue(away > 0, "some AI clubs chose the seaside or a spa");
        assertTrue(dear > 0 && voted == dear, "some AI clubs went to the seaside or a spa by a vote: " + dear);
    }

    @Test
    void theBookingAndItsVoteAreSaved() {
        mood(90, 1.0);
        Match tie = tie(club, other(), 8, AwayVenues.SPA, false);
        assertEquals(Training.Booking.BOOKED,
                Training.requestWeek(game, club, AwayVenues.SPA, game.getGameDate(), rules(), null));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "TR-4b", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club back = loaded.getGame().getCurrentClub();
        SpecialTrainingWeek w = back.getTraining().getWeeks().get(0);
        assertEquals(AwayVenues.SPA, w.getWeek());
        assertEquals(Training.bookedFor(club, tie).getResort(), w.getResort());
        assertTrue(AwayVenues.tier(AwayVenues.SPA).resorts().contains(w.getResort()));
        CommitteeMotion m = back.getCommittee().getMotions().get(0);
        assertEquals(AwayVenues.SPA, m.getDetail());
        assertEquals(tie.getId(), m.getMatchId());
        assertTrue(m.isPassed());
    }

    @Test
    void theSpaGivesTheMostConditionOverTheWeek() {
        // the week away works through the same daily step: a spa stay lifts the men more than the inn does
        double inn = meanAfter(AwayVenues.INN);
        double spa = meanAfter(AwayVenues.SPA);
        assertTrue(spa > inn, "spa " + spa + " vs inn " + inn);
    }

    private double meanAfter(String weekId) {
        newGame();
        mood(90, 1.0);
        club.setClubBalance(new BigDecimal("9000"));
        tie(club, other(), 8, weekId, false);
        for (var p : club.getPlayers()) {
            p.setCondition(50.0);
            p.setInjury(null);
        }
        assertEquals(Training.Booking.BOOKED,
                Training.bookSpecialWeek(game, club, weekId, game.getGameDate(), rules()));
        LocalDateTime day = game.getGameDate();
        for (int i = 0; i < 7; i++) {
            day = day.plusDays(1);
            game.setGameDate(day);
            Training.daily(new TrainingContext(game, DatabaseLoader.getInstance(), application.random(), null), day);
        }
        return Training.meanCondition(club, rules());
    }
}

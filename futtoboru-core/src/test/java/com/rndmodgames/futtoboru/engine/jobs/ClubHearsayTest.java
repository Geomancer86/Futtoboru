package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** STARS-03 (D46): a club's standing by hearsay: each source moves it the right way, contact narrows it, no hidden read. */
class ClubHearsayTest {

    /** a middling club: mid-table, half its results won, ten years old, a 10 000 ground, 5 000 gates, never met */
    private static ClubHearsay.Facts base() {
        return new ClubHearsay.Facts(6, 12, 1, List.of(2, 0, 1, 2, 0, 1), 1878, 1888, 10000, 5000, 0);
    }

    private static float centre(ClubHearsay.Facts f) {
        return ClubHearsay.of(f).centre();
    }

    @Test
    void aHigherPlaceRaisesIt() {
        ClubHearsay.Facts f = base();
        ClubHearsay.Facts top = new ClubHearsay.Facts(1, 12, 1, f.recentPoints(), 1878, 1888, 10000, 5000, 0);
        ClubHearsay.Facts bottom = new ClubHearsay.Facts(12, 12, 1, f.recentPoints(), 1878, 1888, 10000, 5000, 0);
        assertTrue(centre(top) > centre(f) && centre(f) > centre(bottom));
        ClubHearsay.Facts lower = new ClubHearsay.Facts(1, 12, 2, f.recentPoints(), 1878, 1888, 10000, 5000, 0);
        assertTrue(centre(top) > centre(lower), "the top of a lower division stands below the top of the first");
    }

    @Test
    void betterResultsRaiseIt() {
        ClubHearsay.Facts won = new ClubHearsay.Facts(6, 12, 1, List.of(2, 2, 2, 2), 1878, 1888, 10000, 5000, 0);
        ClubHearsay.Facts lost = new ClubHearsay.Facts(6, 12, 1, List.of(0, 0, 0, 0), 1878, 1888, 10000, 5000, 0);
        assertTrue(centre(won) > centre(base()) && centre(base()) > centre(lost));
    }

    @Test
    void anOlderClubAndABiggerGroundAndBiggerGatesRaiseIt() {
        ClubHearsay.Facts older = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1865, 1888, 10000, 5000, 0);
        ClubHearsay.Facts younger = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1886, 1888, 10000, 5000, 0);
        assertTrue(centre(older) > centre(base()) && centre(base()) > centre(younger));
        ClubHearsay.Facts big = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1878, 1888, 18000, 5000, 0);
        ClubHearsay.Facts small = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1878, 1888, 3000, 5000, 0);
        assertTrue(centre(big) > centre(base()) && centre(base()) > centre(small));
        ClubHearsay.Facts crowds = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1878, 1888, 10000, 9000, 0);
        ClubHearsay.Facts empty = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1878, 1888, 10000, 1500, 0);
        assertTrue(centre(crowds) > centre(base()) && centre(base()) > centre(empty));
    }

    @Test
    void moreContactNarrowsTheSpreadAndTheStars() {
        float before = Float.MAX_VALUE;
        for (int contact = 0; contact <= 6; contact += 2) {
            ClubHearsay.Facts f = new ClubHearsay.Facts(6, 12, 1, base().recentPoints(), 1878, 1888, 10000, 5000,
                    contact);
            Perception.Range r = ClubHearsay.of(f);
            assertTrue(r.width() < before, "contact " + contact + " narrows " + r);
            assertEquals(centre(base()), r.centre(), 1e-4, "contact moves no estimate");
            before = r.width();
        }
        PerceptionStars.Rating stranger = PerceptionStars.onScale(ClubHearsay.of(base()), ClubHearsay.CUTS);
        PerceptionStars.Rating oldFoe = PerceptionStars.onScale(ClubHearsay.of(new ClubHearsay.Facts(6, 12, 1,
                base().recentPoints(), 1878, 1888, 10000, 5000, 6)), ClubHearsay.CUTS);
        assertFalse(stranger.exact(), "a club never met: sure and doubtful stars " + stranger);
        assertTrue(oldFoe.exact(), "a club met six times: exact stars " + oldFoe);
    }

    @Test
    void lessKnownWidensAndNothingKnownIsNoOpinion() {
        ClubHearsay.Facts noLeague = new ClubHearsay.Facts(null, 0, 1, List.of(), 1878, 1888, 10000, null, 0);
        assertTrue(ClubHearsay.of(noLeague).width() > ClubHearsay.of(base()).width());
        ClubHearsay.Facts nothing = new ClubHearsay.Facts(null, 0, 1, List.of(), null, 1888, null, null, 3);
        assertFalse(ClubHearsay.of(nothing).seen());
        assertEquals("perceive_no_opinion", ClubHearsay.wordKey(ClubHearsay.of(nothing)));
        assertFalse(ClubHearsay.of(null).seen());
    }

    @Test
    void theWordsFollowTheCuts() {
        ClubHearsay.Facts great = new ClubHearsay.Facts(1, 12, 1, List.of(2, 2, 2, 2, 2, 2), 1860, 1888, 25000,
                12000, 0);
        ClubHearsay.Facts minor = new ClubHearsay.Facts(null, 0, 1, List.of(0, 0, 0), 1887, 1888, 1000, 300, 0);
        assertEquals("club_standing_5", ClubHearsay.wordKey(ClubHearsay.of(great)));
        assertEquals("club_standing_1", ClubHearsay.wordKey(ClubHearsay.of(minor)));
    }

    @Test
    void theFactsComeFromPublicRecordsAndContactFromOurMatches() {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(1888, 11, 1, 12, 0));
        Club us = club(1L, 1880, 6000);
        Club them = club(2L, 1875, 12000);
        Club other = club(3L, 1880, 6000);
        League league = new League();
        league.setLevel(1);
        league.setLeagueClubs(new ArrayList<>(List.of(us, them, other)));
        them.setCurrentLeague(league);
        play(them, us, 3, 1, 8000, 1);
        play(other, them, 2, 2, 4000, 2);
        play(them, other, 1, 0, 6000, 3);
        them.setMatchesPlayed(3);
        them.setPoints(5);
        us.setMatchesPlayed(1);
        other.setMatchesPlayed(2);
        other.setPoints(1);

        ClubHearsay.Facts f = ClubHearsay.factsOf(game, us, them);
        assertEquals(1, f.leaguePosition());
        assertEquals(3, f.leagueSize());
        assertEquals(List.of(2, 1, 2), f.recentPoints());
        assertEquals(7000, f.reportedGate(), "the two home gates in the paper");
        assertEquals(1875, f.founded());
        assertEquals(12000, f.ground());
        assertEquals(1, f.contact(), "one match against us");
        assertEquals(0, ClubHearsay.factsOf(game, null, them).contact(), "out of a post: no club's contact");
        assertEquals(0, ClubHearsay.factsOf(game, them, them).contact());

        // no hidden read: the men's ratings and the balance change nothing
        Perception.Range before = ClubHearsay.of(game, us, them);
        Player star = new Player();
        star.setAcceleration(23f);
        them.getPlayers().add(star);
        them.setClubBalance(new BigDecimal("99999"));
        assertEquals(f, ClubHearsay.factsOf(game, us, them));
        assertEquals(before.centre(), ClubHearsay.of(game, us, them).centre(), 0f);
    }

    @Test
    void theSourceReadsNoHiddenRating() throws IOException {
        String src = Files.readString(Path.of(
                "src/main/java/com/rndmodgames/futtoboru/engine/jobs/ClubHearsay.java"), StandardCharsets.UTF_8);
        for (String hidden : new String[] { "getPlayers", "getClubBalance", "perceive(", "ClubJudges", "getCommittee",
                "getSupporters", "getReputation" }) {
            assertFalse(src.contains(hidden), "ClubHearsay reads " + hidden);
        }
    }

    private static Club club(long id, int founded, int capacity) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setYear(founded);
        Stadium s = new Stadium();
        s.setCapacity(capacity);
        c.setStadium(s);
        return c;
    }

    private static void play(Club home, Club away, int hg, int ag, int gate, int day) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setAttendance(gate);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, day, 15, 0));
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
    }
}

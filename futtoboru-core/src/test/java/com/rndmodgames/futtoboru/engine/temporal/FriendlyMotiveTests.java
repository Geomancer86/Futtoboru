package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyMotive.Motive;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FRIENDLY-MOTIVE: the secretary's aim for the friendlies his committee arranges. The money motive favours a big-draw
 * opponent (a bigger gate); the fitness motive favours an opponent of sensible strength; the same seed arranges the
 * same friendlies; and, with the motive set and friendlies delegated, the committee arranges a friendly that carries a
 * one-line reason naming the motive (and none when no motive is set). A new 1888-89 game, seed 1888.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class FriendlyMotiveTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 9, 3);

    // ------------------------------------------------------------------------------------------- scoring

    @Test
    void moneyMotiveRanksABigDrawOpponentFirst() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club own = game.getCurrentClub();
        List<Club> others = otherClubs(game, own, 2);
        Club bigDraw = others.get(0);
        Club smallDraw = others.get(1);
        // a big-draw side wins its matches (strong form); a small-draw side loses them
        bigDraw.setPoints(8);
        bigDraw.setMatchesPlayed(4);
        smallDraw.setPoints(0);
        smallDraw.setMatchesPlayed(4);
        LocalDate day = MONDAY.plusDays(12);

        double big = FriendlyMotive.score(game, own, bigDraw, day, Motive.EARN_MONEY);
        double small = FriendlyMotive.score(game, own, smallDraw, day, Motive.EARN_MONEY);
        assertTrue(big > small, "the big-draw opponent scores higher for money (" + big + " > " + small + ")");
        assertEquals(bigDraw, FriendlyMotive.bestOpponent(game, own, List.of(smallDraw, bigDraw), day,
                Motive.EARN_MONEY), "and is picked first");
    }

    @Test
    void fitnessMotiveRanksASensibleStrengthOpponentFirst() {
        Club own = clubOf(1L, 12f); // ability ~0.45
        Club near = clubOf(2L, 13f); // ~0.50, close to own
        Club far = clubOf(3L, 21f); // ~0.90, a thrashing either way
        LocalDate day = MONDAY.plusDays(12);

        double nearScore = FriendlyMotive.score(null, own, near, day, Motive.MATCH_FITNESS);
        double farScore = FriendlyMotive.score(null, own, far, day, Motive.MATCH_FITNESS);
        assertTrue(nearScore > farScore, "the sensible-strength opponent scores higher for fitness (" + nearScore
                + " > " + farScore + ")");
        assertEquals(near, FriendlyMotive.bestOpponent(null, own, List.of(far, near), day, Motive.MATCH_FITNESS),
                "and is picked first");
    }

    @Test
    void theSameInputsAlwaysPickTheSameOpponent() {
        Club own = clubOf(1L, 12f);
        Club a = clubOf(2L, 12f);
        Club b = clubOf(3L, 12f); // a tie: the lower club id wins, every time
        List<Club> candidates = List.of(b, a);
        Club first = FriendlyMotive.bestOpponent(null, own, candidates, MONDAY, Motive.MATCH_FITNESS);
        assertEquals(a, first, "ties break by the lower club id");
        assertEquals(first, FriendlyMotive.bestOpponent(null, own, candidates, MONDAY, Motive.MATCH_FITNESS),
                "the same inputs pick the same opponent");
    }

    @Test
    void theMotiveIsStoredOnTheClubAndReadsBack() {
        Club club = new Club();
        assertNull(FriendlyMotive.motiveOf(club), "no preference by default");
        FriendlyMotive.set(club, Motive.EARN_MONEY);
        assertEquals(FriendlyMotive.MOTIVE_MONEY, club.getFriendlyMotive());
        assertEquals(Motive.EARN_MONEY, FriendlyMotive.motiveOf(club));
        FriendlyMotive.set(club, null);
        assertNull(FriendlyMotive.motiveOf(club), "cleared");
    }

    // ------------------------------------------------------------------------------------------- the flow

    @Test
    void delegatedFriendliesFollowTheMotiveWithAReason() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club player = game.getCurrentClub();
        delegateFriendlies(game, player);
        FriendlyMotive.set(player, Motive.EARN_MONEY);
        FriendlyArranger arranger = new FriendlyArranger(application);

        Match arranged = firstMotiveFriendly(game, arranger, player);
        assertNotNull(arranged, "the committee arranged a friendly under the motive");
        assertEquals(FriendlyMotive.WHY_MONEY, arranged.getMotiveWhyKey(), "with a one-line reason naming the motive");
        assertTrue(player.getScheduledMatches().contains(arranged), "and it is fixed for the player's club");
    }

    @Test
    void withoutAMotiveNoReasonIsWritten() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club player = game.getCurrentClub();
        delegateFriendlies(game, player); // delegated, but no motive set
        FriendlyArranger arranger = new FriendlyArranger(application);
        runSeason(game, arranger);
        for (Match m : player.getScheduledMatches()) {
            if (FriendlyArranger.isFriendly(m)) {
                assertNull(m.getMotiveWhyKey(), "a friendly arranged without a motive carries no motive reason");
            }
        }
    }

    @Test
    void theSameSeedArrangesTheSamePlayerFriendlies() {
        String first = plan();
        assertFalse(first.isEmpty(), "the committee arranged at least one friendly under the motive");
        assertEquals(first, plan(), "the same seed arranges the same player friendlies");
    }

    // ------------------------------------------------------------------------------------------- helpers

    /** The player's motive-arranged friendlies over the season, as text (opponent@date#why), for determinism. */
    private String plan() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club player = game.getCurrentClub();
        delegateFriendlies(game, player);
        FriendlyMotive.set(player, Motive.EARN_MONEY);
        FriendlyArranger arranger = new FriendlyArranger(application);
        runSeason(game, arranger);
        StringBuilder out = new StringBuilder();
        for (Match m : player.getScheduledMatches()) {
            if (FriendlyArranger.isFriendly(m) && m.getMotiveWhyKey() != null) {
                Long opponent = player.getId().equals(m.getHomeClubId()) ? m.getAwayClubId() : m.getHomeClubId();
                out.append(opponent).append('@').append(m.getMatchDateTime()).append('#')
                        .append(m.getMotiveWhyKey()).append(';');
            }
        }
        return out.toString();
    }

    /** Runs every Monday of the 1888-89 playing season through the arranger. */
    private static void runSeason(SaveGame game, FriendlyArranger arranger) {
        for (int week = 0; week < 24; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
        }
    }

    /** The first friendly the committee arranges for {@code player} under a motive, over the playing season. */
    private static Match firstMotiveFriendly(SaveGame game, FriendlyArranger arranger, Club player) {
        for (int week = 0; week < 24; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Match m : player.getScheduledMatches()) {
                if (FriendlyArranger.isFriendly(m) && m.getMotiveWhyKey() != null) {
                    return m;
                }
            }
        }
        return null;
    }

    /** FRIENDLY-MOTIVE: hands the club's friendlies to the committee (the policy {@link FriendlyArranger} reads). */
    private static void delegateFriendlies(SaveGame game, Club club) {
        LocalDateTime now = game.getGameDate();
        game.getDelegationPolicies().add(new DelegationPolicy(club.getId(), DelegationPolicy.SCOPE_MESSAGE_TYPE,
                FriendlyArranger.MESSAGE_INVITATION, DelegationPolicy.ROLE_COMMITTEE, null, now));
        assertTrue(FriendlyArranger.friendliesDelegated(game, club), "the committee now arranges the club's friendlies");
    }

    private static List<Club> otherClubs(SaveGame game, Club own, int n) {
        List<Club> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(own.getId()) && c.getStadium() != null
                    && !out.contains(c)) {
                out.add(c);
                if (out.size() == n) {
                    break;
                }
            }
        }
        return out;
    }

    /** A detached club of {@code id} with one outfield man whose every judged attribute is {@code attr}. */
    private static Club clubOf(long id, float attr) {
        Club club = new Club();
        club.setId(id);
        Player p = new Player();
        p.setAcceleration(attr);
        p.setSpeed(attr);
        p.setStamina(attr);
        p.setStrength(attr);
        p.setPassing(attr);
        p.setKicking(attr);
        p.setDribbling(attr);
        p.setTackling(attr);
        p.setHeading(attr);
        p.setPositioning(attr);
        p.setTeamwork(attr);
        p.setDetermination(attr);
        club.getPlayers().add(p);
        return club;
    }
}

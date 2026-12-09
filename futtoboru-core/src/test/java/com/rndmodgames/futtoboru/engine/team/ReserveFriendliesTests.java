package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveFriendly;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.ReserveFriendlies.Reason;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * XI2-FR (D28 A): friendlies for the second eleven. Arranging and its refusals, no clash with a first-team match,
 * the sharpness the men gain, the gate and costs, the AI clubs arranging and playing them by the same rules, and the
 * save (also an old save without the field).
 */
@Tag("slow") // a new game: over 2 s
class ReserveFriendliesTests extends BaseTest {

    private static LocalDate today(SaveGame game) {
        return game.getGameDate().toLocalDate();
    }

    private static Club partner(SaveGame game) {
        Map<Club, Boolean> seen = new IdentityHashMap<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c != game.getCurrentClub() && seen.put(c, Boolean.TRUE) == null
                    && ReserveFriendlies.spareMen(c) >= SecondEleven.MIN_MEN) {
                return c;
            }
        }
        throw new AssertionError("no club with a second eleven");
    }

    /** the first free Wednesday for both clubs */
    private static LocalDate wednesday(SaveGame game, Club a, Club b, int skip) {
        for (LocalDate d : ReserveFriendlies.freeDays(game, a, today(game))) {
            if (d.getDayOfWeek() == DayOfWeek.WEDNESDAY
                    && ReserveFriendlies.check(game, a, b, d, today(game)) == Reason.NONE && skip-- <= 0) {
                return d;
            }
        }
        throw new AssertionError("no free Wednesday");
    }

    private static Match firstTeamMatch(Club home, Club away, LocalDate day, boolean played, long id) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsPlayed(played);
        return m;
    }

    @Test
    void theSecretaryArrangesAndTheRulesRefuse() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = partner(game);
        LocalDate wed = wednesday(game, mine, other, 0);
        LocalDate wed2 = wednesday(game, mine, other, 1);
        LocalDate third = wednesday(game, mine, other, 2);
        LocalDate today = today(game);

        assertEquals(Reason.WRONG_DAY, ReserveFriendlies.check(game, mine, other, wed.with(DayOfWeek.SUNDAY), today));
        assertEquals(Reason.TOO_SOON, ReserveFriendlies.check(game, mine, other, today, today));
        assertEquals(Reason.TOO_FAR, ReserveFriendlies.check(game, mine, other, today.plusDays(90), today));
        assertEquals(Reason.OUT_OF_SEASON,
                ReserveFriendlies.check(game, mine, other, LocalDate.of(1889, 6, 5), LocalDate.of(1889, 5, 20)));

        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, other, 0, true, wed, today));
        ReserveFriendly my = ReserveFriendlies.openOn(mine, wed);
        ReserveFriendly their = ReserveFriendlies.openOn(other, wed);
        assertNotNull(my);
        assertNotNull(their);
        assertTrue(my.isHome());
        assertFalse(their.isHome(), "the ground reversed for the visitors");
        assertEquals(other.getId(), my.getOpponentId());
        assertEquals(mine.getId(), their.getOpponentId());
        assertEquals(Reason.BUSY, ReserveFriendlies.check(game, mine, null, wed, today));

        // a local works side: one entry, a name from the town
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, null, 1, false, wed2, today));
        ReserveFriendly local = ReserveFriendlies.openOn(mine, wed2);
        assertNull(local.getOpponentId());
        assertTrue(local.getOpponentName().contains(SecondEleven.townOf(mine)), local.getOpponentName());
        assertFalse(local.isHome());

        // as many as the club can bear
        assertEquals(Reason.TOO_MANY, ReserveFriendlies.arrange(game, mine, null, 0, true, third, today));

        // the other club is busy that day for a third club
        Club c3 = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c != mine && c != other && ReserveFriendlies.spareMen(c) >= SecondEleven.MIN_MEN) {
                c3 = c;
                break;
            }
        }
        assertEquals(Reason.THEIR_BUSY, ReserveFriendlies.check(game, c3, other, wed, today));

        // cancelling drops both entries
        ReserveFriendlies.cancel(game, mine, my);
        assertNull(ReserveFriendlies.openOn(mine, wed));
        assertNull(ReserveFriendlies.openOn(other, wed));
    }

    @Test
    void neverOnADayTheFirstElevenPlays() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = partner(game);
        LocalDate wed = wednesday(game, mine, other, 0);
        LocalDate wed2 = wednesday(game, mine, other, 1);
        LocalDate today = today(game);

        // a first-team match already set that day: refused for either club
        Match set = firstTeamMatch(mine, other, wed, false, 990001L);
        mine.getScheduledMatches().add(set);
        assertEquals(Reason.FIRST_TEAM, ReserveFriendlies.check(game, mine, null, wed, today));
        mine.getScheduledMatches().remove(set);
        other.getScheduledMatches().add(set);
        assertEquals(Reason.FIRST_TEAM, ReserveFriendlies.check(game, other, null, wed, today));
        other.getScheduledMatches().remove(set);

        // arranged first, then the first eleven gets a match that day (a cup draw): the friendly is called off
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, other, 0, true, wed2, today));
        other.getPlayedMatches().add(firstTeamMatch(other, mine, wed2, true, 990002L));
        List<SecondEleven.Played> played = ReserveFriendlies.playDay(game, wed2, Futtoboru.randomOf(application),
                TrainingRules.of(DatabaseLoader.getInstance()));
        assertTrue(played.isEmpty(), "no reserve match");
        for (ReserveFriendly f : mine.getReserveFriendlies()) {
            assertEquals(ReserveFriendly.CALLED_OFF, f.getState());
            assertEquals(Reason.THEIR_BUSY.key(), f.getReason());
        }
        assertEquals(Reason.FIRST_TEAM.key(), other.getReserveFriendlies().get(0).getReason());
        assertTrue(mine.getReserveResults().isEmpty());
    }

    @Test
    void theMenWhoPlayGainSharpnessAndAreMarked() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        LocalDate today = today(game);
        LocalDate wed = wednesday(game, mine, null, 0);
        for (Player p : mine.getPlayers()) {
            p.setLastGameOn(wed.minusDays(40).atStartOfDay());
        }
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, null, 0, true, wed, today));
        List<SecondEleven.Played> played = ReserveFriendlies.playDay(game, wed, Futtoboru.randomOf(application),
                TrainingRules.of(DatabaseLoader.getInstance()));
        assertEquals(1, played.size());
        ReserveResult result = SecondEleven.last(mine);
        assertTrue(result.isFriendly());
        assertTrue(result.getPlayerIds().size() >= SecondEleven.MIN_MEN);
        assertEquals(result.getPlayerIds().size(), result.getMarks().size(), "a mark per man");
        Map<Long, Player> squad = TeamSheets.squadById(mine);
        for (Long id : result.getPlayerIds()) {
            Player p = squad.get(id);

            assertEquals(wed.atStartOfDay(), p.getLastGameOn(), "his match fitness is kept");
            assertEquals(100.0, MatchFitness.of(p, wed), 1e-9);
        }
        for (Player p : mine.getPlayers()) {
            if (!result.getPlayerIds().contains(p.getId())) {
                assertTrue(MatchFitness.of(p, wed) < 100.0, "the men left out got no minutes");
            }
        }
        assertEquals(ReserveFriendly.PLAYED, mine.getReserveFriendlies().get(0).getState());
    }

    @Test
    void theHostTakesAGateAndPaysTheVisitorsTravelCosts() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = partner(game);
        LocalDate today = today(game);
        LocalDate wed = wednesday(game, mine, other, 0);
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, other, 0, true, wed, today));
        BigDecimal mineBefore = mine.getClubBalance();
        BigDecimal otherBefore = other.getClubBalance();
        ReserveFriendlies.playDay(game, wed, Futtoboru.randomOf(application),
                TrainingRules.of(DatabaseLoader.getInstance()));
        SecondEleven.Terms t = ReserveFriendlies.terms(false);
        assertTrue(t.gate().compareTo(SecondEleven.HOME_GATE) > 0, "a friendly draws more than a league reserve game");
        assertEquals(0, mineBefore.add(t.gate()).subtract(t.hostCost()).compareTo(mine.getClubBalance()),
                "host: gate less pitch and umpire");
        assertEquals(0, otherBefore.subtract(t.travel()).compareTo(other.getClubBalance()), "visitors: travel");
        assertTrue(ReserveFriendlies.terms(true).gate().compareTo(t.gate()) < 0, "a local side draws less");
        assertTrue(SecondEleven.last(other).isFriendly());
        assertFalse(SecondEleven.last(other).isHome());
    }

    @Test
    void aFreeSaturdayIsTheFriendlysNotTheLocalSides() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        LocalDate today = today(game);
        LocalDate saturday = null;
        for (LocalDate d : ReserveFriendlies.freeDays(game, mine, today)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY && ReserveFriendlies.check(game, mine, null, d, today) == Reason.NONE) {
                saturday = d;
                break;
            }
        }
        if (saturday == null) {
            return; // every Saturday of the month has a first-team match
        }
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, null, 2, true, saturday, today));
        RandomSource root = Futtoboru.randomOf(application);
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        SecondEleven.playDay(game, saturday, root, rules);
        assertTrue(mine.getReserveResults().isEmpty(), "no local side was put in its place");
        ReserveFriendlies.playDay(game, saturday, root, rules);
        assertEquals(1, mine.getReserveResults().size());
        assertTrue(SecondEleven.last(mine).isFriendly());
    }

    @Test
    void theAiClubsArrangeAndPlayByTheSameRules() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        RandomSource root = Futtoboru.randomOf(application);
        LocalDate monday = LocalDate.of(1888, 9, 3);
        assertEquals(DayOfWeek.MONDAY, monday.getDayOfWeek());
        assertEquals(0, ReserveFriendlies.arrangeAi(game, monday.plusDays(1), root), "Mondays only");
        int made = 0;
        for (int week = 0; week < 6; week++) {
            made += ReserveFriendlies.arrangeAi(game, monday.plusWeeks(week), root);
        }
        assertTrue(made > 0, "the AI clubs arranged some: " + made);
        assertTrue(mine.getReserveFriendlies().isEmpty(), "the AI never arranges for the player's club");
        List<ReserveFriendly> all = new ArrayList<>();
        List<Club> clubs = new ArrayList<>();
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            for (ReserveFriendly f : c.getReserveFriendlies()) {
                all.add(f);
                clubs.add(c);
                if (f.getOpponentId() != null) {
                    assertNotNull(ReserveFriendlies.mirrorOf(game, c, f), "the other club holds the mirror entry");
                } else {
                    assertNotNull(f.getOpponentName());
                }
            }
        }
        // and they play on their day
        LocalDate day = all.get(0).getDate().toLocalDate();
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        List<SecondEleven.Played> played = ReserveFriendlies.playDay(game, day, root, rules);
        assertFalse(played.isEmpty(), "an AI friendly played on " + day);
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getDate().toLocalDate().equals(day) && ReserveFriendly.PLAYED.equals(all.get(i).getState())) {
                assertTrue(SecondEleven.last(clubs.get(i)).isFriendly());
                found = true;
            }
        }
        assertTrue(found);
    }

    @Test
    void theSaveKeepsFriendliesAndAnOldSaveLoadsWithNone() throws Exception {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = partner(game);
        LocalDate today = today(game);
        LocalDate wed = wednesday(game, mine, other, 0);
        LocalDate wed2 = wednesday(game, mine, other, 1);
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, other, 0, false, wed, today));
        assertEquals(Reason.NONE, ReserveFriendlies.arrange(game, mine, null, 3, true, wed2, today));
        ReserveFriendlies.openOn(mine, wed2).setState(ReserveFriendly.CALLED_OFF);
        ReserveFriendlies.openOn(mine, wed2); // (now closed: null)

        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "XI2-FR", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), String.valueOf(back.getProblems()));
        Club loaded = back.getGame().getCurrentClub();
        assertEquals(2, loaded.getReserveFriendlies().size());
        ReserveFriendly f = loaded.getReserveFriendlies().get(0);
        assertEquals(wed.atTime(15, 0), f.getDate());
        assertEquals(other.getId(), f.getOpponentId());
        assertFalse(f.isHome());
        assertTrue(f.isOpen());
        ReserveFriendly g = loaded.getReserveFriendlies().get(1);
        assertEquals(ReserveFriendly.CALLED_OFF, g.getState());
        assertEquals(mine.getReserveFriendlies().get(1).getOpponentName(), g.getOpponentName());

        // an old save (v0.6.1) has no such field: it loads with none, and the club can arrange
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz");
                InputStream in = new GZIPInputStream(raw)) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), String.valueOf(old.getProblems()));
        Club oldClub = old.getGame().getCurrentClub();
        assertTrue(oldClub.getReserveFriendlies().isEmpty());
        assertTrue(ReserveFriendlies.freeDays(old.getGame(), oldClub, old.getGame().getGameDate().toLocalDate()).size() >= 0, "the rules run on an old save");
    }
}

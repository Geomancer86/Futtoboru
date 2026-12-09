package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RES-01: the second eleven. The committee picks it by rule (men back from injury first), a man is never on both
 * sheets the same day, a reserve match plays on the instant result and moves condition, spirits and money, AI clubs
 * field second elevens by the same rule, the player's result goes into the week's digest, and the save keeps it all.
 */
@Tag("slow") // five new games: over 2 s
class SecondElevenTests extends BaseTest {

    /** Saturday 13 October 1888 */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 10, 13);

    private static List<Club> clubs(SaveGame game) {
        Map<Club, Boolean> seen = new IdentityHashMap<>();
        List<Club> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c != game.getCurrentClub() && seen.put(c, Boolean.TRUE) == null
                    && TeamSheets.available(c).size() >= 11 + SecondEleven.MIN_MEN) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * RES-01b: the day's reserve matches between League clubs; the local-side fixtures of the clubs that had no first
     * eleven match (re-pinned: {@code SecondEleven.playDay} now also returns those) are left out here.
     */
    private static List<SecondEleven.Played> leagueDay(SaveGame game, LocalDate day,
            com.rndmodgames.futtoboru.engine.random.RandomSource root, TrainingRules rules) {
        List<SecondEleven.Played> out = new ArrayList<>();
        for (SecondEleven.Played p : SecondEleven.playDay(game, day, root, rules)) {
            if (p.localSide() == null) {
                out.add(p);
            }
        }
        return out;
    }

    /** A first-eleven match of {@code home} and {@code away} on {@code day}, kicked off and put in both played lists. */
    private static Match played(SaveGame game, long id, Club home, Club away, LocalDate day) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        TeamSheets.kickOff(m, home, true, game, Futtoboru.randomOf(application));
        TeamSheets.kickOff(m, away, false, game, Futtoboru.randomOf(application));
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void theCommitteePicksTheManBackFromInjuryFirst() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        List<Player> fit = TeamSheets.available(club);
        assertTrue(fit.size() > TeamShape.SLOTS, "more fit men than places: " + fit.size());
        // with nobody in the first eleven, the plain pick leaves somebody out
        TeamSheet empty = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        TeamSheet plain = SecondEleven.pick(club, empty, SATURDAY);
        Player left = null;
        for (Player p : fit) {
            if (!plain.isSelected(p.getId()) && SecondEleven.need(p, SATURDAY).reason() == SecondEleven.Need.NONE) {
                left = p;
                break;
            }
        }
        assertNotNull(left, "a man the plain pick leaves out");
        left.setFitAgainOn(SATURDAY.minusDays(3).atStartOfDay());
        SecondEleven.Minutes need = SecondEleven.need(left, SATURDAY);
        assertEquals(SecondEleven.Need.BACK_FROM_INJURY, need.reason());
        assertEquals(need.player(), SecondEleven.whoNeedsMinutes(club, Set.of(), SATURDAY).get(0).player(),
                "the man back from injury needs minutes most");
        assertTrue(SecondEleven.pick(club, empty, SATURDAY).isSelected(left.getId()),
                "the committee puts the man back from injury in");
        // a month on he is no longer counted as back from injury
        assertFalse(SecondEleven.need(left, SATURDAY.plusDays(40)).reason() == SecondEleven.Need.BACK_FROM_INJURY);
    }

    /**
     * FIX-FR8: the player's second sheet holds so many fit men that only ten are left off it (a first-eleven man hurt
     * after he picked it): the first eleven still fields eleven, the missing place from the second sheet, and the
     * second eleven is then picked from the men left.
     */
    @Test
    void theFirstElevenFieldsElevenBeforeTheSecondSheetKeepsItsMen() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club other = clubs(game).get(0);
        TeamSheets.standing(preston);
        List<Player> fit = TeamSheets.available(preston);
        assertTrue(fit.size() >= TeamShape.SLOTS + 2, "fit men: " + fit.size());
        // keep 21 fit at most, so ten are left off a full second sheet
        for (int i = 2 * TeamShape.SLOTS - 1; i < fit.size(); i++) {
            fit.get(i).setAwayUntil(SATURDAY.plusDays(1).atStartOfDay());
        }
        fit = TeamSheets.available(preston);
        TeamSheet second = new TeamSheet(preston.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        int slot = 0;
        for (int i = TeamShape.SLOTS - 1; i < fit.size(); i++) {
            second.setPlayerId(slot++, fit.get(i).getId());
        }
        preston.setSecondSheet(second);
        assertEquals(TeamShape.SLOTS - 1, SecondEleven.firstTeamCandidates(preston, SATURDAY).size());

        Match m = played(game, 990002L, preston, other, SATURDAY);
        assertEquals(TeamShape.SLOTS, m.getHomeSheet().selectedCount(), "eleven fit men off the second sheet or not");
        TeamSheet reserves = SecondEleven.pick(preston, m.getHomeSheet(), SATURDAY);
        for (Long id : reserves.selectedIds()) {
            assertFalse(m.getHomeSheet().isSelected(id), id + " on both sheets");
        }
    }

    @Test
    void aManIsNeverOnBothSheetsTheSameDay() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club other = clubs(game).get(0);
        // the player takes the second eleven over and names a man of his standing first eleven in it
        TeamSheet standing = TeamSheets.standing(preston);
        Long star = standing.selectedIds().get(0);
        TeamSheet second = SecondEleven.takeOver(preston, SATURDAY);
        second.setPlayerId(0, star);
        assertTrue(SecondEleven.chosenOn(preston, SATURDAY).contains(star));
        assertTrue(SecondEleven.chosenOn(preston, SATURDAY.plusDays(3)).isEmpty(), "only on a Saturday");

        Match m = played(game, 990001L, preston, other, SATURDAY);
        assertFalse(m.getHomeSheet().isSelected(star), "the first eleven leaves out the man on the second sheet");
        for (Club c : List.of(preston, other)) {
            TeamSheet first = c == preston ? m.getHomeSheet() : m.getAwaySheet();
            TeamSheet reserves = SecondEleven.pick(c, first, SATURDAY);
            for (Long id : reserves.selectedIds()) {
                assertFalse(first.isSelected(id), c.getName() + ": " + id + " on both sheets");
            }
            assertTrue(reserves.selectedCount() >= SecondEleven.MIN_MEN, c.getName() + " raises a second eleven");
        }
        assertTrue(SecondEleven.pick(preston, m.getHomeSheet(), SATURDAY).isSelected(star),
                "the player's man plays in the second eleven");

        // an edit of the first eleven takes the man off the second sheet
        standing.setPlayerId(0, star);
        SecondEleven.dropFirstTeamMen(preston);
        assertFalse(preston.getSecondSheet().isSelected(star));
        SecondEleven.leaveToCommittee(preston);
        assertNull(preston.getSecondSheet());
    }

    @Test
    void aiClubsPlayReserveMatchesOnTheInstantResultAndTheMenFeelIt() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Club> ai = clubs(game);
        assertTrue(ai.size() >= 4, "AI clubs with men enough: " + ai.size());
        Club a = ai.get(0);
        Club b = ai.get(1);
        Match first = played(game, 990002L, a, b, SATURDAY);
        // a man of b's off the first eleven, back from injury and out of sorts
        TeamSheet bReserves = SecondEleven.pick(b, first.getAwaySheet(), SATURDAY);
        Player man = TeamSheets.squadById(b).get(bReserves.selectedIds().get(1));
        man.setFitAgainOn(SATURDAY.minusDays(2).atStartOfDay());
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        double conditionBefore = Training.conditionOf(man, rules);
        double spiritsBefore = Spirits.of(man);
        BigDecimal aBalance = a.getClubBalance();
        BigDecimal bBalance = b.getClubBalance();

        assertTrue(leagueDay(game, SATURDAY.minusDays(1), Futtoboru.randomOf(application), rules).isEmpty(),
                "no reserve matches on a Friday");
        List<SecondEleven.Played> played = leagueDay(game, SATURDAY, Futtoboru.randomOf(application), rules);
        assertEquals(1, played.size());
        SecondEleven.Played p = played.get(0);
        assertEquals(b, p.home(), "the ground reversed: the first eleven's visitors are at home");
        assertEquals(a, p.away());
        for (Long id : p.homeSheet().selectedIds()) {
            assertFalse(first.getAwaySheet().isSelected(id));
        }
        for (Long id : p.awaySheet().selectedIds()) {
            assertFalse(first.getHomeSheet().isSelected(id));
        }
        ReserveResult home = SecondEleven.last(b);
        ReserveResult away = SecondEleven.last(a);
        assertNotNull(home);
        assertNotNull(away);
        assertTrue(home.isHome());
        assertEquals(home.getGoalsFor(), away.getGoalsAgainst());
        assertEquals(home.getGoalsAgainst(), away.getGoalsFor());
        assertEquals(p.homeGoals(), home.getGoalsFor());
        assertTrue(Training.conditionOf(man, rules) < conditionBefore, "the match costs him condition");
        assertTrue(Spirits.of(man) > spiritsBefore, "the minutes lift his spirits");
        assertNull(man.getFitAgainOn(), "he has had his minutes");
        assertEquals(0, b.getClubBalance().compareTo(bBalance.add(SecondEleven.HOME_GATE)), "the home gate");
        assertEquals(0, a.getClubBalance().compareTo(aBalance.subtract(SecondEleven.AWAY_TRAVEL)), "the travel");

        // the same seed and squads give the same score
        SaveGame again = NewGameFixture.newGame(application);
        List<Club> ai2 = clubs(again);
        played(again, 990002L, ai2.get(0), ai2.get(1), SATURDAY);
        TeamSheets.squadById(ai2.get(1)).get(man.getId()).setFitAgainOn(SATURDAY.minusDays(2).atStartOfDay());
        SecondEleven.Played p2 = leagueDay(again, SATURDAY, Futtoboru.randomOf(application), rules).get(0);
        assertEquals(p.homeGoals(), p2.homeGoals());
        assertEquals(p.awayGoals(), p2.awayGoals());
    }

    @Test
    void everyClubThatPlaysOnSaturdayFieldsASecondEleven() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Club> ai = clubs(game);
        int pairs = Math.min(4, ai.size() / 2);
        for (int i = 0; i < pairs; i++) {
            played(game, 990100L + i, ai.get(2 * i), ai.get(2 * i + 1), SATURDAY);
        }
        List<SecondEleven.Played> played = leagueDay(game, SATURDAY, Futtoboru.randomOf(application),
                TrainingRules.of(DatabaseLoader.getInstance()));
        assertEquals(pairs, played.size());
        Set<Club> fielded = new HashSet<>();
        for (SecondEleven.Played p : played) {
            fielded.add(p.home());
            fielded.add(p.away());
        }
        for (int i = 0; i < 2 * pairs; i++) {
            assertTrue(fielded.contains(ai.get(i)), ai.get(i).getName() + " fielded a second eleven");
            assertEquals(1, ai.get(i).getReserveResults().size());
        }
    }

    @Test
    void thePlayersReserveResultIsOneLineInTheWeeksDigestAndTheSaveKeepsIt() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club other = clubs(game).get(0);
        game.setGameDate(SATURDAY.atTime(9, 0));
        played(game, 990003L, other, preston, SATURDAY);
        SecondEleven.takeOver(preston, SATURDAY);
        Long mine = preston.getSecondSheet().selectedIds().get(0);
        List<SecondEleven.Played> played = leagueDay(game, SATURDAY, Futtoboru.randomOf(application),
                TrainingRules.of(DatabaseLoader.getInstance()));
        assertEquals(1, played.size());
        Message digest = InboxBudget.reservesPlayed(game, SATURDAY);
        assertNotNull(digest);
        assertEquals(InboxBudget.MSG_DIGEST, digest.getMessageType());
        String line = InboxBudget.reserveLine(game, SecondEleven.last(preston));
        assertTrue(digest.getPlainTextMessage().contains(line), digest.getPlainTextMessage());
        assertTrue(line.contains(other.getName()), line);
        assertEquals(1, digest.getPlainTextMessage().split(java.util.regex.Pattern.quote(line), -1).length - 1,
                "one line for the match");
        long letters = game.getAllMessages().stream().filter(m -> InboxBudget.MSG_DIGEST.equals(m.getMessageType()))
                .count();
        assertEquals(1, letters, "one digest, no letter per match");

        preston.getPlayers().get(0).setFitAgainOn(LocalDateTime.of(1888, 10, 1, 0, 0));
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "RES-01", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), String.valueOf(back.getProblems()));
        Club loaded = back.getGame().getCurrentClub();
        assertNotNull(loaded.getSecondSheet());
        assertTrue(loaded.getSecondSheet().isSelected(mine));
        assertEquals(1, loaded.getReserveResults().size());
        assertEquals(SecondEleven.last(preston).getGoalsFor(), SecondEleven.last(loaded).getGoalsFor());
        assertEquals(SecondEleven.last(preston).getPlayerIds(), SecondEleven.last(loaded).getPlayerIds());
        Map<Long, Player> squad = new HashMap<>(TeamSheets.squadById(loaded));
        assertEquals(LocalDateTime.of(1888, 10, 1, 0, 0),
                squad.get(preston.getPlayers().get(0).getId()).getFitAgainOn());
    }
}

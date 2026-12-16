package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-SHEET-AUTO (D31): a player who leaves the team sheet alone gets what his club's own selector would pick, match by
 * match, as an AI club does; a sheet he changed or kept is never overwritten; the 1888 committee is the one who picks.
 */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class SheetAutoPickTests extends BaseTest {

    /** placeholder (D30): how many places apart the same club may finish, as the player's (untouched) and as AI */
    static final int PARITY_BAND = 4;
    static final int ROUNDS = 11;
    /** the twelve clubs of the 1888-89 Football League */
    static final List<String> LEAGUE = List.of("preston-north-end", "aston-villa", "wolverhampton-wanderers",
            "blackburn-rovers", "bolton-wanderers", "west-bromwich-albion", "accrington", "everton", "burnley",
            "derby-county", "notts-county", "stoke");

    private static List<Club> league(SaveGame game) {
        List<Club> out = new ArrayList<>();
        for (String id : LEAGUE) {
            out.add(game.getClubById(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getClubByDataId(id)
                    .getId()));
        }
        return out;
    }

    private static Match friendly(long id, Club home, Club away, int week) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusWeeks(week));
        return m;
    }

    private static Player reserve(Club club, TeamSheet sheet) {
        for (Player p : TeamSheets.available(club)) {
            if (!sheet.isSelected(p.getId()) && p.getPosition() != null
                    && p.getPosition() != com.rndmodgames.futtoboru.data.Position.GOALKEEPER) {
                return p;
            }
        }
        throw new AssertionError("no reserve");
    }

    @Test
    void anUntouchedSheetIsTheCommitteesPickIn1888AndPickedAgainForEachMatch() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        TeamSheet standing = TeamSheets.standing(preston);
        assertTrue(standing.isSelectorPick(), "a new career's sheet is the selector's");
        assertEquals(TeamSheets.PickedBy.COMMITTEE,
                TeamSheets.pickedBy(preston, game, game.getGameDate().toLocalDate()), "1888: the committee picks");
        // the committee's pick for the match is the AI's rule: the sheet's mode with the day's seeded form
        Club other = league(game).get(1);
        Match m = friendly(995_001L, preston, other, 0);
        TeamSheet preview = TeamSheets.preview(m, preston, true, game, application.random());
        String previewed = preview.toString();
        TeamSheet frozen = TeamSheets.kickOff(m, preston, true, game, application.random());
        assertEquals(previewed.substring(0, previewed.indexOf(" captain")),
                frozen.toString().substring(0, frozen.toString().indexOf(" captain")),
                "the preview shows the eleven the committee plays");
        assertTrue(TeamSheets.standing(preston).isSelectorPick(), "still the committee's after the match");
    }

    @Test
    void aSheetThePlayerChangedIsNeverOverwritten() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        TeamSheet standing = TeamSheets.standing(preston);
        Player in = reserve(preston, standing);
        standing.setPlayerId(5, in.getId());
        assertFalse(standing.isSelectorPick(), "a change by hand makes it his");
        assertEquals(TeamSheets.PickedBy.PLAYER, TeamSheets.pickedBy(preston, game, null));
        String mine = standing.toString();
        Club other = league(game).get(2);
        for (int week = 0; week < 3; week++) {
            Match m = friendly(995_100L + week, preston, other, week);
            TeamSheet frozen = TeamSheets.kickOff(m, preston, true, game, application.random());
            assertTrue(frozen.isSelected(in.getId()) || !TeamSheets.isAvailable(in), "his man plays");
            assertEquals(mine, TeamSheets.standing(preston).toString(), "his sheet stays as he left it");
        }
        // he hands it back: the committee picks again
        TeamSheets.autoPick(preston);
        assertTrue(TeamSheets.standing(preston).isSelectorPick());
        // he keeps the committee's eleven as his own (the lock): never picked again
        TeamSheets.standing(preston).markPickedByHand();
        assertEquals(TeamSheets.PickedBy.PLAYER, TeamSheets.pickedBy(preston, game, null));
        // a suggestion he accepts is his
        TeamSheets.accept(preston, TeamSheets.bestSuggestion(preston));
        assertFalse(TeamSheets.standing(preston).isSelectorPick());
    }

    @Test
    void anUntouchedSheetPlaysTheClubsAiWayAndATacticThePlayerSetStays() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        assertTrue(TeamSheets.standing(preston).isSelectorTactic(), "a new career's way of playing is the selector's");
        Club other = league(game).get(3);
        TeamSheet frozen = TeamSheets.kickOff(friendly(995_200L, preston, other, 0), preston, true, game,
                application.random());
        // SHEET-ECS (D31): the trainer sets the side as the club's AI self (its TAC-11 identity, roles, book...)
        assertTrue(AiTactics.identity(preston) != null, "the club keeps an identity as an AI club does");
        assertTrue(frozen.getTactic().getId().startsWith(AiTactics.IDENTITY_ID), frozen.getTactic().toString());
        assertTrue(TeamSheets.standing(preston).isSelectorTactic(), "still the selector's after the match");
        // the player sets his own passing game: it is his, and every later match plays it
        com.rndmodgames.futtoboru.data.Tactic mine = TeamSheets.standing(preston).getTactic().copy();
        String passing = "dribbling".equals(mine.getStep(com.rndmodgames.futtoboru.data.Tactic.PASSING)) ? "longRushes"
                : "dribbling";
        mine.setStep(com.rndmodgames.futtoboru.data.Tactic.PASSING, passing);
        TeamSheets.standing(preston).applyTactic(mine);
        assertFalse(TeamSheets.standing(preston).isSelectorTactic(), "a tactic he set is his");
        for (int week = 1; week < 3; week++) {
            TeamSheet next = TeamSheets.kickOff(friendly(995_200L + week, preston, other, week), preston, true, game,
                    application.random());
            assertEquals(passing, next.getTactic().getStep(com.rndmodgames.futtoboru.data.Tactic.PASSING),
                    "his passing game is never overwritten");
        }
    }

    @Test
    void theUntouchedPlayersClubFinishesNearTheSameClubAsAi() {
        int asPlayer = place(false);
        int asAi = place(true);
        System.out.println("FIX-SHEET-AUTO: Preston " + ROUNDS + " rounds, untouched sheet place " + asPlayer
                + ", as AI place " + asAi);
        assertTrue(Math.abs(asPlayer - asAi) <= PARITY_BAND, "player " + asPlayer + " vs AI " + asAi);
    }

    /** Preston's place after {@link #ROUNDS} seeded rounds of friendlies among the League clubs */
    private int place(boolean ai) {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        if (ai) {
            game.setCommitteeInCharge(true);
            AiTactics.ensureAll(game); // SHEET-ECS: its identity, as a new game gives every AI club
        }
        List<Club> clubs = league(game);
        assertTrue(clubs.contains(preston));
        MatchSimulator sim = new MatchSimulator(application);
        int n = clubs.size() - clubs.size() % 2;
        int[] pts = new int[clubs.size()];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        long id = 996_000L;
        for (int round = 0; round < ROUNDS; round++) {
            for (int k = 0; k < n / 2; k++) {
                int home = round % 2 == 0 ? order.get(k) : order.get(n - 1 - k);
                int away = home == order.get(k) ? order.get(n - 1 - k) : order.get(k);
                Match m = friendly(id++, clubs.get(home), clubs.get(away), round);
                assertTrue(sim.simulateMatch(m));
                pts[home] += m.getHomeGoals() > m.getAwayGoals() ? 2 : m.getHomeGoals() == m.getAwayGoals() ? 1 : 0;
                pts[away] += m.getAwayGoals() > m.getHomeGoals() ? 2 : m.getHomeGoals() == m.getAwayGoals() ? 1 : 0;
            }
            order.add(1, order.remove(n - 1));
        }
        int me = clubs.indexOf(preston);
        int place = 1;
        for (int i = 0; i < clubs.size(); i++) {
            if (pts[i] > pts[me]) {
                place++;
            }
        }
        return place;
    }
}

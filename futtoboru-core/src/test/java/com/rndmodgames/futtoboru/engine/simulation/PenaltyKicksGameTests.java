package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * MATCH-05 in a game: at kick-off under the 1891 laws every sheet names its penalty man (an AI club the best from the
 * spot, the secretary's side his choice when he plays), none before; the choice and the kicks are saved and read back.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class PenaltyKicksGameTests extends BaseTest {

    private SaveGame game;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private Club aiClub() {
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() >= 11) {
                return c;
            }
        }
        throw new IllegalStateException("no AI club with a side");
    }

    private Match match(long id, Club home, Club away, LocalDateTime when) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setMatchType(Match.FRIENDLY_MATCH);
        return m;
    }

    @Test
    void aiClubsNameTheBestFromTheSpotOnlyUnderThe1891Laws() {
        Club ai = aiClub();
        Club mine = game.getCurrentClub();
        RandomSource root = RandomSource.seeded(1888L);
        TeamSheet before = TeamSheets.kickOff(match(9_000_001L, ai, mine, LocalDateTime.of(1888, 12, 8, 15, 0)), ai,
                true, game, root);
        assertNull(before.getPenaltyTakerId(), "no penalty man before the laws have the kick");

        TeamSheet after = TeamSheets.kickOff(match(9_000_002L, ai, mine, LocalDateTime.of(1891, 12, 5, 15, 0)), ai,
                true, game, root);
        assertNotNull(after.getPenaltyTakerId());
        Player best = PenaltyKicks.taker(withoutChoice(after), TeamSheets.squadById(ai));
        assertEquals(best.getId(), after.getPenaltyTakerId(), "the AI names the best from the spot");
    }

    @Test
    void theSecretarysChoiceIsKeptWhenHePlays() {
        Club mine = game.getCurrentClub();
        TeamSheet standing = TeamSheets.standing(mine);
        Long chosen = standing.selectedIds().get(standing.selectedIds().size() - 1);
        standing.setPenaltyTakerId(chosen);
        standing.markPickedByHand(); // FIX-SHEET-AUTO: the secretary kept this eleven, so the selector leaves it alone
        TeamSheet frozen = TeamSheets.kickOff(match(9_000_003L, mine, aiClub(), LocalDateTime.of(1891, 12, 5, 15, 0)),
                mine, true, game, RandomSource.seeded(1888L));
        Long expected = frozen.isSelected(chosen) ? chosen
                : PenaltyKicks.taker(withoutChoice(frozen), TeamSheets.squadById(mine)).getId();
        assertEquals(expected, frozen.getPenaltyTakerId());
    }

    @Test
    void theChoiceAndTheKicksAreSavedAndReadBack() {
        Club mine = game.getCurrentClub();
        TeamSheet standing = TeamSheets.standing(mine);
        Long chosen = standing.selectedIds().get(0);
        standing.setPenaltyTakerId(chosen);
        standing.markPickedByHand(); // FIX-SHEET-AUTO: the secretary kept this eleven, so the selector leaves it alone
        Match played = match(9_000_004L, mine, aiClub(), LocalDateTime.of(1891, 12, 5, 15, 0));
        Player taker = TeamSheets.squadById(mine).get(chosen);
        String kicks = PenaltyKicks.encode(List.of(new PenaltyKicks.Kick(33, true, taker.getPerson().getId(),
                PenaltyKicks.Result.SAVED, -1)));
        played.setPenalties(kicks);
        mine.getPlayedMatches().add(played);

        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "Penalties", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), result.getProblems());
        SaveGame loaded = result.getGame();
        Club again = loaded.getClubById(mine.getId());
        assertEquals(chosen, again.getTeamSheet().getPenaltyTakerId());
        Match back = again.getPlayedMatches().stream().filter(m -> Long.valueOf(9_000_004L).equals(m.getId()))
                .findFirst().orElseThrow();
        assertEquals(kicks, back.getPenalties());
        List<MatchFacts.Penalty> told = MatchFacts.penalties(loaded, back);
        assertEquals(1, told.size());
        assertEquals(taker.getPerson().getLastname().trim(), told.get(0).taker());
        assertTrue(told.get(0).home());
    }

    private static TeamSheet withoutChoice(TeamSheet sheet) {
        TeamSheet c = sheet.copy();
        c.setPenaltyTakerId(null);
        return c;
    }
}

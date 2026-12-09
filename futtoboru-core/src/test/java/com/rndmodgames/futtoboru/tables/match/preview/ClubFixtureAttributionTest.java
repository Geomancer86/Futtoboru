package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;

/**
 * FIX-CLUBMSG (playtest 2026-12-03): a manager's club must never be told another club's fixture is its own.
 *
 * <p>The reported symptom: managing Preston North End, a "next match" read as "your club Sunderland Albion plays
 * Wrexham" - a tie of two other clubs (A-01: a later cup round is listed by every entrant, and the draw later fills the
 * shared placeholder with the two clubs that actually reached it). The engine already guards this in
 * {@code nextPlayerMatch} and {@code checkClubMatchDay}; these tests pin the two read-only consumers that address the
 * manager ({@link MatchPreviewData#previewMatch} and {@link HomeDashboard#nextFixture}) to the same rule.
 */
class ClubFixtureAttributionTest {

    private static final LocalDateTime MATCH_DAY = LocalDateTime.of(1890, 2, 1, 15, 0);

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        c.setScheduledMatches(new ArrayList<>());
        c.setPlayedMatches(new ArrayList<>());
        return c;
    }

    private static Match tie(long id, Long home, Long away, LocalDateTime date) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(date);
        m.setIsPlayed(false);
        return m;
    }

    /** previewMatch never returns a drawn tie the club does not play in, even when it sorts first in the list. */
    @Test
    void previewSkipsAnotherClubsTie() {
        Club preston = club(1L, "Preston North End");
        // A foreign tie (Sunderland Albion 101 v Wrexham 102) sitting in Preston's list, dated before Preston's match.
        Match foreign = tie(900L, 101L, 102L, MATCH_DAY.minusDays(1));
        Match ours = tie(901L, 1L, 2L, MATCH_DAY);
        preston.getScheduledMatches().addAll(List.of(foreign, ours));

        Match preview = MatchPreviewData.previewMatch(preston, MATCH_DAY.toLocalDate(), null);
        assertSame(ours, preview, "Preston's own match is previewed, not another club's tie");
        assertFalse(preview.getHomeClubId().equals(101L) || preview.getAwayClubId().equals(102L),
                "the preview never names a club Preston is not playing");
    }

    /** nextFixture attributes the manager's own next match, not a foreign tie that happens to be earlier. */
    @Test
    void dashboardFixtureSkipsAnotherClubsTie() {
        SaveGame game = new SaveGame();
        game.setGameDate(MATCH_DAY.minusDays(3));
        Club preston = club(1L, "Preston North End");
        Club blackburn = club(2L, "Blackburn Rovers");
        Club sunderlandAlbion = club(101L, "Sunderland Albion");
        Club wrexham = club(102L, "Wrexham");
        game.getAllClubs().addAll(List.of(preston, blackburn, sunderlandAlbion, wrexham));

        Match foreign = tie(900L, 101L, 102L, MATCH_DAY.minusDays(1));
        Match ours = tie(901L, 1L, 2L, MATCH_DAY);
        preston.getScheduledMatches().addAll(List.of(foreign, ours));

        HomeDashboard.Fixture fixture = HomeDashboard.nextFixture(game, preston, game.getGameDate());
        assertNotNull(fixture, "Preston has a next fixture");
        assertEquals("Blackburn Rovers", fixture.opponent(),
                "the opponent is Preston's real opponent, never Sunderland Albion or Wrexham");
    }

    /** An undrawn tie (both sides unknown) is still the club's own placeholder and is kept, even with a foreign tie. */
    @Test
    void dashboardKeepsOwnUndrawnTie() {
        SaveGame game = new SaveGame();
        game.setGameDate(MATCH_DAY.minusDays(3));
        Club preston = club(1L, "Preston North End");
        Club sunderlandAlbion = club(101L, "Sunderland Albion");
        Club wrexham = club(102L, "Wrexham");
        game.getAllClubs().addAll(List.of(preston, sunderlandAlbion, wrexham));

        Match foreign = tie(900L, 101L, 102L, MATCH_DAY.minusDays(1));
        Match undrawn = tie(912L, null, null, MATCH_DAY);
        preston.getScheduledMatches().addAll(List.of(foreign, undrawn));

        HomeDashboard.Fixture fixture = HomeDashboard.nextFixture(game, preston, game.getGameDate());
        assertNotNull(fixture, "the undrawn own tie is kept");
        assertNull(fixture.opponent(), "opponent is not decided yet, and never a club Preston is not playing");
        assertEquals(undrawn.getMatchDateTime(), fixture.date());
    }
}

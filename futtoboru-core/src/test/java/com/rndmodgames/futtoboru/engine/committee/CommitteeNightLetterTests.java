package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Comparator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * D36-8b: the player is told before kick-off (preview, same stream) and by letter which place the committee
 * changed, and why; an AI club gets no letter; the season's first month is left alone (D37-5).
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class CommitteeNightLetterTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 11, 3, 15, 0);

    private SaveGame game;
    private Club club;
    private Club other;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(0);
        committee.setSecretarySince(DAY.minusDays(90));
        club.setCommittee(committee);
        TeamSheet sheet = TeamSheets.bestSuggestion(club);
        Player weakest = TeamSheets.available(club).stream().filter(p -> !sheet.isSelected(p.getId()))
                .min(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, sheet.position(1)))).orElseThrow();
        sheet.setPlayerId(1, weakest.getId());
        club.setTeamSheet(sheet);
        other = game.getAllClubs().stream().filter(c -> c != null && !c.getId().equals(club.getId())).findFirst()
                .orElseThrow();
    }

    private Match match(long id, LocalDateTime day) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(day);
        return m;
    }

    @Test
    void thePreviewAndTheKickOffAgree() {
        int seen = 0;
        for (long id = 1; id <= 60; id++) {
            Match m = match(id, DAY);
            CommitteeChange told = TeamSheets.committeeChangeFor(m, club, true, game, application.random());
            assertNull(m.getHomeSheet(), "asking stores nothing");
            TeamSheets.kickOff(m, club, true, game, application.random());
            CommitteeChange made = m.getHomeCommitteeChange();
            assertEquals(told == null, made == null);
            if (made != null) {
                seen++;
                assertEquals(made.getSlot(), told.getSlot());
                assertEquals(made.getInPlayerId(), told.getInPlayerId());
                CommitteeChange later = TeamSheets.committeeChangeFor(m, club, true, game, application.random());
                assertEquals(made.getInPlayerId(), later.getInPlayerId(), "a frozen sheet answers with its own change");
            }
        }
        assertTrue(seen > 0, "a furious committee changed a place in some of 60 matches");
    }

    @Test
    void theLetterNamesTheManInAndWhy() {
        for (long id = 1; id <= 60; id++) {
            Match m = match(id, DAY);
            TeamSheets.kickOff(m, club, true, game, application.random());
            if (m.getHomeCommitteeChange() == null) {
                continue;
            }
            Message letter = TeamSheets.committeeNightLetter(game, m, club);
            assertNotNull(letter);
            assertEquals(TeamSheets.MSG_COMMITTEE_NIGHT, letter.getMessageType());
            Player in = TeamSheets.squadById(club).get(m.getHomeCommitteeChange().getInPlayerId());
            assertTrue(letter.getPlainTextMessage().contains(TeamSheets.nameOf(in)), letter.getPlainTextMessage());
            return;
        }
        throw new AssertionError("no change in 60 matches");
    }

    @Test
    void noLetterWithoutAChangeOrForAnAiClub() {
        Match quiet = match(1000L, DAY);
        TeamSheets.kickOff(quiet, club, true, game, application.random());
        quiet.setHomeCommitteeChange(null);
        assertNull(TeamSheets.committeeNightLetter(game, quiet, club));
        Match m = match(1001L, DAY);
        TeamSheets.kickOff(m, club, true, game, application.random());
        assertNull(TeamSheets.committeeNightLetter(game, m, other), "an AI club gets no letter (D31)");
    }

    @Test
    void neverInTheFirstMonthOfTheSeason() {
        LocalDateTime early = LocalDateTime.of(1888, 9, 15, 15, 0); // days after the league opening
        for (long id = 1; id <= 60; id++) {
            Match m = match(id, early);
            assertNull(TeamSheets.committeeChangeFor(m, club, true, game, application.random()));
        }
    }
}

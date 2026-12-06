package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.engine.season.TestMatches;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;

/**
 * LG-1892f (D46), headless at 1280x720: the player's club's test-match letter (the tie, the ground and day, why: its
 * table place, what is at stake) opens in the inbox and fits; nothing past the window's edge, no error.
 */
@Tag("slow")
class TestMatchLetterLayoutTest extends SaveScreenHarness {

    @Test
    void theFixtureLetterOpensInTheInboxAndFits() {
        League fl = Leagues.topOf(game, Leagues.ENGLAND_FL);
        assertNotNull(fl, "the save has the League");
        League second = new League();
        second.setId(game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        Club own = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c != own && Leagues.of(game, c) == null) {
                other = c;
                break;
            }
        }
        assertNotNull(other, "a club outside the League");
        TestMatchTie tie = new TestMatchTie(own.getId(), 15, other.getId(), 2);
        for (Club c : fl.getLeagueClubs()) {
            if (c != own && c.getStadium() != null && c.getStadium().getDataId() != null) {
                tie.setVenue(c.getStadium().getDataId());
                break;
            }
        }
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.CUP_MATCH);
        m.setTestMatch(true);
        m.setHomeClubId(own.getId());
        m.setAwayClubId(other.getId());
        m.setVenue(tie.getVenue());
        m.setMatchDateTime(game.getGameDate().toLocalDate().plusDays(5).atTime(SeasonCalendar.KICK_OFF));
        m.setIsPlayed(false);
        own.getScheduledMatches().add(m);
        other.getScheduledMatches().add(m);
        tie.getMatchIds().add(m.getId());

        Message letter = TestMatches.fixtureLetter(game, fl, second, tie, own, 3);
        engine().getMessageManager().deliverMessage(letter);
        String body = letter.getPlainTextMessage();
        assertTrue(body.contains("Why: " + own.getName() + " finished in place 15"), body);
        assertTrue(body.contains(other.getName()), body);

        openScreen(1280, 720);
        open(GameScreenId.INBOX);
        InboxScreenTable inbox = screen.menuManager.getInboxScreenTable();
        Message shown = game.getAllMessages().stream()
                .filter(x -> TestMatches.MSG_FIXTURE.equals(x.getMessageType())).findFirst().orElse(null);
        assertNotNull(shown, "the letter is in the inbox");
        inbox.openLetter(shown);
        frame();
        String page = text(stage().getRoot());
        assertTrue(page.contains("Test match"), page);
        assertTrue(page.contains("finished in place 15"), "the why line shows: " + page);
        assertSound("Test match letter");
    }
}

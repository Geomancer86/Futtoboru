package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FaCase;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** DIS-02: complaint after a match, hearing weeks later, a dated suspension; every club alike; saves keep it. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class FaCommissionTests extends BaseTest {

    private SaveGame game;
    private Club preston;
    private Club rival;
    private Match match;
    private Map<String, Double> sure;
    private LocalDateTime saturday;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        for (Club c : game.getAllClubs()) {
            if (c != null && !c.getId().equals(preston.getId())) {
                rival = c;
                break;
            }
        }
        saturday = game.getGameStartDate().plusDays(60);
        match = new Match();
        match.setId(777L);
        match.setMatchType(Match.LEAGUE_MATCH);
        match.setHomeClubId(preston.getId());
        match.setAwayClubId(rival.getId());
        match.setMatchDateTime(saturday);
        match.setHomeSheet(TeamSheets.standing(preston));
        match.setAwaySheet(TeamSheets.standing(rival));
        sure = DisciplineCases.defaults();
        sure.put("fa-rate-per-match", 2.0); // every match
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    @Test
    void noOffenceAtTheShippedRateInAFriendlyOrWithoutADraw() {
        Match friendly = new Match();
        friendly.setId(778L);
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(preston.getId());
        friendly.setAwayClubId(rival.getId());
        friendly.setMatchDateTime(saturday);
        assertNull(FaCommissions.afterMatch(game, friendly, sure, application.random(), messages()));
        sure.put("fa-rate-per-match", 0.0);
        assertNull(FaCommissions.afterMatch(game, match, sure, application.random(), messages()));
        assertTrue(game.getFaCases().isEmpty());
    }

    @Test
    void complaintHearingAndBanFollowTheDates() {
        FaCase c = FaCommissions.afterMatch(game, match, sure, application.random(), messages());
        assertNotNull(c);
        assertEquals(1, game.getFaCases().size());
        int wait = (int) java.time.temporal.ChronoUnit.DAYS.between(c.getOffenceDate(), c.getHearingDate());
        assertTrue(wait >= 21 && wait <= 42, "hearing 3-6 weeks later: " + wait);
        assertTrue(c.getMatches() >= 4 && c.getMatches() <= 8);
        assertEquals(c.getHearingDate().plusDays(7L * c.getMatches()), c.getBanUntil());
        Player man = FaCommissions.playerOf(game, c);
        assertNotNull(man);
        assertNull(man.getFaBanUntil(), "he plays until the commission sits");
        FaCommissions.daily(game, c.getHearingDate().minusDays(1), messages());
        assertFalse(c.isHeard());
        FaCommissions.daily(game, c.getHearingDate(), messages());
        assertTrue(c.isHeard());
        assertEquals(c.getBanUntil(), man.getFaBanUntil());
        assertFalse(TeamSheets.isAvailable(man));
        assertEquals(Availability.Reason.FA_SUSPENDED, TeamSheets.reasonOut(man));
        assertEquals(Availability.Reason.FA_SUSPENDED, Availability.of(man, c.getBanUntil()).getReason());
        assertTrue(Availability.isAvailable(man, c.getBanUntil().plusDays(1)));
        FaCommissions.daily(game, c.getBanUntil().plusDays(1), messages());
        assertNull(man.getFaBanUntil());
        assertTrue(TeamSheets.isAvailable(man));
    }

    @Test
    void theSameDrawGivesTheSameCaseAndAnAiClubIsSuspendedToo() {
        FaCase one = FaCommissions.afterMatch(game, match, sure, application.random(), null);
        game.getFaCases().clear();
        FaCase two = FaCommissions.afterMatch(game, match, sure, application.random(), null);
        assertEquals(one.getPlayerId(), two.getPlayerId());
        assertEquals(one.getBanUntil(), two.getBanUntil());
        // an AI club's man: no letter, same ban
        game.getFaCases().clear();
        Player aiMan = rival.getPlayers().get(0);
        FaCase ai = new FaCase();
        ai.setId(1L);
        ai.setClubId(rival.getId());
        ai.setPlayerId(aiMan.getId());
        ai.setKind(FaCommissions.ROUGH);
        ai.setOffenceDate(saturday);
        ai.setHearingDate(saturday.plusDays(28));
        ai.setMatches(5);
        ai.setBanUntil(saturday.plusDays(63));
        ai.setHeard(false);
        game.getFaCases().add(ai);
        FaCommissions.daily(game, saturday.plusDays(28), messages());
        assertEquals(saturday.plusDays(63), aiMan.getFaBanUntil());
    }

    @Test
    void saveRoundTripKeepsCasesAndBan() {
        FaCase c = FaCommissions.afterMatch(game, match, sure, application.random(), null);
        FaCommissions.daily(game, c.getHearingDate(), null);
        Player man = FaCommissions.playerOf(game, c);
        String text = SaveCodec.encode(game, "DIS-02", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(1, back.getFaCases().size());
        FaCase b = back.getFaCases().get(0);
        assertEquals(c.getPlayerId(), b.getPlayerId());
        assertEquals(c.getBanUntil(), b.getBanUntil());
        assertTrue(b.isHeard());
        Player back1 = FaCommissions.playerOf(back, b);
        assertEquals(man.getFaBanUntil(), back1.getFaBanUntil());
        NewGameFixture.bind(application, game);
    }
}

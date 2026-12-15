package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.GameFormat;

/**
 * QOL-INBOX: other grounds' results are filed into one "Back numbers" digest per week (every result, under its day);
 * the player's own results stay letters; the setting brings back one letter per result.
 */
class ResultsDigestTests extends BaseTest {

    /** A Saturday. */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 10, 13);

    private EngineTestWorld world;
    private MatchResultRecorder recorder;

    @BeforeEach
    void world() {
        GameOptions.reset();
        world = new EngineTestWorld(application, 6);
        world.game.setGameDate(SATURDAY.atTime(15, 0));
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
    }

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    private Match play(Club home, Club away, int h, int a, LocalDate day) {
        world.game.setGameDate(day.atTime(15, 0));
        Match m = world.leagueMatch(home, away);
        EngineTestWorld.score(m, h, a);
        recorder.record(m);
        return m;
    }

    private List<Message> ofType(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    @Test
    void otherResultsOfAWeekShareOneDigestGroupedByDay() {
        play(world.club(2), world.club(3), 5, 2, SATURDAY);
        play(world.club(4), world.club(5), 0, 0, SATURDAY);
        play(world.club(3), world.club(4), 1, 3, SATURDAY.plusDays(1)); // Sunday: same week (Monday to Sunday)

        assertTrue(ofType("MATCH_RESULT").isEmpty(), "no letter for another ground's result");
        List<Message> digests = ofType(ResultsDigest.MSG_TYPE);
        assertEquals(1, digests.size(), "one digest for the week");
        Message digest = digests.get(0);
        assertFalse(digest.getIsRead(), "the digest waits unread in the tray");
        String body = digest.getPlainTextMessage();
        for (String name : List.of(world.club(2).getName(), world.club(3).getName(), world.club(4).getName(),
                world.club(5).getName())) {
            assertTrue(body.contains(name), name + " in " + body);
        }
        String sat = GameFormat.longDate(SATURDAY);
        String sun = GameFormat.longDate(SATURDAY.plusDays(1));
        assertEquals(body.indexOf(sat), body.lastIndexOf(sat), "one heading per day");
        assertTrue(body.indexOf(sat) < body.indexOf(sun), "days in order");
        assertTrue(body.indexOf(sun) < body.lastIndexOf(world.club(3).getName()), "Sunday's result under Sunday");
        assertEquals(3, body.lines().filter(l -> l.matches(".+: .+ \\d+, .+ \\d+")).count(), "one line per result");
    }

    @Test
    void aNewWeekStartsANewDigest() {
        play(world.club(2), world.club(3), 1, 0, SATURDAY);
        Message first = ofType(ResultsDigest.MSG_TYPE).get(0);
        first.setIsRead(true);
        play(world.club(4), world.club(5), 2, 2, SATURDAY.plusDays(7));
        List<Message> digests = ofType(ResultsDigest.MSG_TYPE);
        assertEquals(2, digests.size());
        assertNotSame(first, digests.get(1));
        assertFalse(digests.get(1).getPlainTextMessage().contains(world.club(2).getName()));
        assertSame(first, ResultsDigest.digestOf(world.game, InboxBudget.weekStart(SATURDAY), SATURDAY.atTime(9, 0)));
    }

    @Test
    void theDigestIsNeverCappedOrFolded() {
        play(world.club(2), world.club(3), 1, 0, SATURDAY);
        Message digest = ofType(ResultsDigest.MSG_TYPE).get(0);
        assertFalse(InboxBudget.isInformational(digest), "not counted against the weekly cap");
        InboxBudget.applyCap(world.game, SATURDAY);
        assertEquals(null, digest.getFoldedInto());
    }

    @Test
    void ownClubResultsStillArriveAsLetters() {
        play(world.club(0), world.club(1), 3, 1, SATURDAY);
        play(world.club(5), world.club(0), 0, 2, SATURDAY.plusDays(2));
        assertEquals(2, ofType("MATCH_RESULT").size(), "the player's own results are letters");
        assertTrue(ofType(ResultsDigest.MSG_TYPE).isEmpty());
    }

    @Test
    void theSettingBringsBackOneLetterPerResult() {
        assertTrue(GameOptions.DEFAULT_RESULTS_DIGEST, "the digest is the default");
        GameOptions.setResultsDigest(false);
        play(world.club(2), world.club(3), 5, 2, SATURDAY);
        play(world.club(4), world.club(5), 0, 0, SATURDAY);
        assertEquals(2, ofType("MATCH_RESULT").size());
        assertTrue(ofType(ResultsDigest.MSG_TYPE).isEmpty());
    }

    @Test
    void theSettingIsAPreferenceOnByDefault() {
        PreferencesManager prefs = application.preferences;
        prefs.prefs.remove(PreferencesManager.GAME_RESULTS_DIGEST_PREF);
        assertTrue(prefs.getResultsDigest());
        prefs.updateResultsDigest(false);
        assertFalse(GameOptions.resultsDigest());
        GameOptions.reset();
        assertTrue(GameOptions.resultsDigest());
        GameOptions.load(prefs);
        assertFalse(GameOptions.resultsDigest(), "loaded");
        prefs.prefs.remove(PreferencesManager.GAME_RESULTS_DIGEST_PREF);
    }

    /** FIX-SCO65-B (SCO65-07): another country's league goes to a second sheet, after the career's own country's. */
    @Test
    void anotherCountrysResultsGoToASecondSheet() {
        com.rndmodgames.futtoboru.data.League abroad = new com.rndmodgames.futtoboru.data.League();
        abroad.setId(world.game.getIdAllocator().nextId());
        abroad.setName("Abroad League");
        abroad.setCountryDataId("scotland");
        world.game.getMainAuthority().getLeagues().add(abroad);
        com.rndmodgames.futtoboru.data.League own = world.league;
        own.setCountryDataId(com.rndmodgames.futtoboru.engine.country.CountryContext.home(world.game));

        world.game.setGameDate(SATURDAY.atTime(15, 0));
        Match a = world.leagueMatch(world.club(2), world.club(3));
        a.setCompetitionId(own.getId());
        EngineTestWorld.score(a, 1, 0);
        recorder.record(a);
        Match b = world.leagueMatch(world.club(4), world.club(5));
        b.setCompetitionId(abroad.getId());
        EngineTestWorld.score(b, 2, 2);
        recorder.record(b);

        assertFalse(ResultsDigest.elsewhere(world.game, a));
        assertTrue(ResultsDigest.elsewhere(world.game, b));
        List<Message> digests = ofType(ResultsDigest.MSG_TYPE);
        assertEquals(2, digests.size(), "own country's sheet, then the other countries' sheet");
        assertTrue(digests.get(0).getPlainTextMessage().contains(world.club(2).getName()));
        assertFalse(digests.get(0).getPlainTextMessage().contains(world.club(4).getName()));
        assertTrue(digests.get(1).getPlainTextMessage().contains(world.club(4).getName()));
    }
}

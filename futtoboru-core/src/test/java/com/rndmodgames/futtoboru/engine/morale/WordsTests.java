package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
import com.rndmodgames.futtoboru.data.WordPromise;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** MOR-04: a word moves spirits once, one a week; a promise is kept or broken by the next matches; AI speaks too. */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class WordsTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 4, 0);
    private SaveGame game;
    private Club preston;
    private List<Player> eleven;
    private Player benched;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        eleven = new ArrayList<>(preston.getPlayers().subList(0, 11));
        benched = preston.getPlayers().get(11);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setInjury(null);
            p.setLastWordOn(null);
        }
        game.getPromises().clear();
    }

    private void match(LocalDateTime day, Player picked) {
        Match m = new Match();
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(-1L);
        m.setMatchDateTime(day);
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(0);
        TeamSheet sheet = new TeamSheet();
        for (int i = 0; i < 10; i++) {
            sheet.setPlayerId(i, eleven.get(i).getId());
        }
        sheet.setPlayerId(10, picked.getId());
        m.setHomeSheet(sheet);
        m.setHomeOutIds(new ArrayList<>());
        preston.getPlayedMatches().add(m);
    }

    @Test
    void aWordMovesSpiritsOnceAndOnlyOneAWeek() {
        double start = Spirits.of(benched);
        assertNull(Words.speak(game, preston, benched, Words.PRAISE, 3, MONDAY));
        assertEquals(start + 4.0, Spirits.of(benched), 0.0001);
        assertEquals("word_too_soon", Words.speak(game, preston, benched, Words.WARN, 3, MONDAY.plusDays(3)));
        assertEquals(start + 4.0, Spirits.of(benched), 0.0001);
        assertNull(Words.speak(game, preston, benched, Words.WARN, 3, MONDAY.plusDays(7)));
        assertEquals(start + 2.0, Spirits.of(benched), 0.0001);
    }

    @Test
    void aPromiseKeptWhenHeIsPickedForTheMatches() {
        assertNull(Words.speak(game, preston, benched, Words.PROMISE, 2, MONDAY));
        assertEquals("word_already_promised", Words.whyNotPromise(game, preston, benched, MONDAY.plusDays(9)));
        match(MONDAY.plusDays(2), benched);
        Words.daily(game, MONDAY.plusDays(2), null);
        assertTrue(game.getPromises().get(0).isOpen());
        match(MONDAY.plusDays(9), benched);
        Words.daily(game, MONDAY.plusDays(9), null);
        assertEquals(WordPromise.KEPT, game.getPromises().get(0).getState());
        assertEquals(50.0 + 5.0 + 3.0, Spirits.of(benched), 0.0001);
    }

    @Test
    void aPromiseBrokenWhenFitAndLeftOutCostsSpirits() {
        Words.speak(game, preston, benched, Words.PROMISE, 3, MONDAY);
        match(MONDAY.plusDays(2), eleven.get(0)); // benched is not in the sheet, and was fit
        Words.daily(game, MONDAY.plusDays(2), null);
        WordPromise p = game.getPromises().get(0);
        assertEquals(WordPromise.BROKEN, p.getState());
        assertNotNull(p.getClosedOn());
        assertEquals(50.0 + 5.0 - 10.0, Spirits.of(benched), 0.0001);
    }

    @Test
    void anAiSecretarySpeaksToHisLowestManOnMonday() {
        Club ai = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        for (Player p : ai.getPlayers()) {
            p.setLastWordOn(null);
        }
        Player low = SpiritsWords.lowest(ai.getPlayers());
        low.setSpirits(20.0);
        assertTrue(Words.aiWeekly(game, MONDAY) >= 1);
        assertEquals(MONDAY, low.getLastWordOn());
        assertTrue(Spirits.of(low) > 20.0);
        assertEquals(0, Words.aiWeekly(game, MONDAY.plusDays(1))); // not a Monday
    }

    @Test
    void saveRoundTripKeepsThePromisesAndTheWordDate() {
        Words.speak(game, preston, benched, Words.PROMISE, 3, MONDAY);
        String text = SaveCodec.encode(game, "MOR-04", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(1, back.getPromises().size());
        WordPromise p = back.getPromises().get(0);
        assertEquals(benched.getId(), p.getPlayerId());
        assertEquals(3, p.getMatches());
        assertTrue(p.isOpen());
        assertEquals(MONDAY, back.getCurrentClub().getPlayers().get(11).getLastWordOn());
        NewGameFixture.bind(application, game);
    }
}

package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * MD-01d: a word to the men moves the eleven's spirits on Monday by the result, carries less said again, is chosen by
 * AI secretaries from their state alone, is named in the trainer's note, and is kept in saves.
 */
@Tag("slow") // D111: 28 s, over the 2 s of a per-merge test
class DressingRoomWordTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 4, 0);
    private SaveGame game;
    private Club preston;
    private Club other;
    private List<Player> eleven;
    private Player benched;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != preston && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        eleven = new ArrayList<>(preston.getPlayers().subList(0, 11));
        benched = preston.getPlayers().get(11);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setInjury(null);
        }
        preston.getPlayedMatches().clear();
    }

    /** A played home match of Preston's against {@code other} with the given score and word. */
    private Match played(LocalDateTime day, int mine, int theirs, String word) {
        Match m = new Match();
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(day);
        m.setIsPlayed(true);
        m.setHomeGoals(mine);
        m.setAwayGoals(theirs);
        m.setHomeWord(word);
        TeamSheet sheet = new TeamSheet();
        for (int i = 0; i < 11; i++) {
            sheet.setPlayerId(i, eleven.get(i).getId());
        }
        m.setHomeSheet(sheet);
        m.setHomeOutIds(new ArrayList<>());
        preston.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void eachWordMovesByTheResult() {
        assertEquals(0.0, DressingRoomWord.effect(DressingRoomWord.NOTHING, 3, 0, 0, 0), 1e-9);
        assertEquals(0.0, DressingRoomWord.effect(null, 0, 3, 0, 0), 1e-9);
        assertEquals(0.5, DressingRoomWord.effect(DressingRoomWord.STEADY, 2, 1, 0, 0), 1e-9);
        assertEquals(1.5, DressingRoomWord.effect(DressingRoomWord.STEADY, 0, 1, 0, 0), 1e-9, "softens a defeat");
        assertEquals(3.0, DressingRoomWord.effect(DressingRoomWord.MORE, 2, 1, 0, 0), 1e-9);
        assertEquals(0.0, DressingRoomWord.effect(DressingRoomWord.MORE, 1, 1, 0, 0), 1e-9);
        assertEquals(-2.0, DressingRoomWord.effect(DressingRoomWord.MORE, 0, 1, 0, 0), 1e-9);
        assertEquals(4.0, DressingRoomWord.effect(DressingRoomWord.TOWN, 2, 1, 0, 0), 1e-9);
        assertEquals(-1.5, DressingRoomWord.effect(DressingRoomWord.TOWN, 1, 1, 0, 0), 1e-9);
        assertEquals(-4.0, DressingRoomWord.effect(DressingRoomWord.TOWN, 0, 1, 0, 0), 1e-9);
        // steadying them after a word that stung mends it
        assertEquals(0.5 + 1.0, DressingRoomWord.effect(DressingRoomWord.STEADY, 2, 1, 0, -2.0), 1e-9);
    }

    @Test
    void theSameWordEveryWeekCarriesLessButStillStings() {
        Match a = played(MONDAY.minusDays(23), 2, 0, DressingRoomWord.MORE);
        Match b = played(MONDAY.minusDays(16), 2, 0, DressingRoomWord.MORE);
        Match c = played(MONDAY.minusDays(9), 2, 0, DressingRoomWord.MORE);
        Match d = played(MONDAY.minusDays(2), 0, 1, DressingRoomWord.MORE);
        assertEquals(3.0, DressingRoomWord.spiritsDelta(preston, a), 1e-9);
        assertEquals(1.5, DressingRoomWord.spiritsDelta(preston, b), 1e-9);
        assertEquals(1.0, DressingRoomWord.spiritsDelta(preston, c), 1e-9);
        assertEquals(-2.0, DressingRoomWord.spiritsDelta(preston, d), 1e-9, "a sting never wears thin");
        assertEquals("word_took_stale", DressingRoomWord.taken(preston, c).tookKey());
        assertEquals("word_took_hard", DressingRoomWord.taken(preston, d).tookKey());
        assertEquals(4, DressingRoomWord.repeatsIfSaid(preston, DressingRoomWord.MORE));
        assertEquals(0, DressingRoomWord.repeatsIfSaid(preston, DressingRoomWord.TOWN));
        // a different word breaks the run: full value again
        Match e = played(MONDAY.plusDays(5), 2, 0, DressingRoomWord.TOWN);
        assertEquals(4.0, DressingRoomWord.spiritsDelta(preston, e), 1e-9);
    }

    @Test
    void mondaySpiritsTakeTheWordForTheElevenOnly() {
        Map<String, Double> rules = Spirits.defaults();
        played(MONDAY.minusDays(2), 2, 0, null);
        Spirits.weekly(game, preston, MONDAY, rules);
        double picked = Spirits.of(rules, eleven.get(0));
        double bench = Spirits.of(rules, benched);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
        }
        preston.getPlayedMatches().get(0).setHomeWord(DressingRoomWord.TOWN);
        Spirits.weekly(game, preston, MONDAY, rules);
        double drift = rules.get(Spirits.DRIFT);
        assertEquals(picked + 4.0 * (1 - drift), Spirits.of(rules, eleven.get(0)), 1e-9);
        assertEquals(bench, Spirits.of(rules, benched), 1e-9, "the bench did not hear it");
    }

    @Test
    void chooseKeepsTheWordForTheSideOnly() {
        Match m = new Match();
        m.setHomeClubId(other.getId());
        m.setAwayClubId(preston.getId());
        m.setIsPlayed(false);
        assertFalse(DressingRoomWord.choose(m, preston, "shout"));
        assertTrue(DressingRoomWord.choose(m, preston, DressingRoomWord.STEADY));
        assertEquals(DressingRoomWord.STEADY, m.getAwayWord());
        assertNull(m.getHomeWord());
        assertEquals(DressingRoomWord.STEADY, DressingRoomWord.wordOf(m, preston));
        Club third = new Club();
        third.setId(-99L);
        assertFalse(DressingRoomWord.choose(m, third, DressingRoomWord.MORE));
        m.setIsPlayed(true);
        assertFalse(DressingRoomWord.choose(m, preston, DressingRoomWord.TOWN), "too late after the match");
    }

    @Test
    void aiChoiceIsDeterministicFromTheClubsState() {
        Club ai = preston; // the rule reads only the club's state, any club will do
        for (Player p : ai.getPlayers()) {
            p.setSpirits(60.0);
        }
        assertEquals(DressingRoomWord.TOWN, DressingRoomWord.aiChoice(ai, true));
        assertEquals(DressingRoomWord.TOWN, DressingRoomWord.aiChoice(ai, true), "same state, same word");
        assertEquals(DressingRoomWord.MORE, DressingRoomWord.aiChoice(ai, false));
        // never the same word twice in a row
        played(MONDAY.minusDays(9), 2, 0, DressingRoomWord.TOWN);
        assertEquals(DressingRoomWord.STEADY, DressingRoomWord.aiChoice(ai, true));
        // the last word stung: steady them
        played(MONDAY.minusDays(2), 0, 2, DressingRoomWord.MORE);
        assertEquals(DressingRoomWord.STEADY, DressingRoomWord.aiChoice(ai, false));
        // steadied last time and still wants to: says nothing
        played(MONDAY.plusDays(5), 0, 2, DressingRoomWord.STEADY);
        for (Player p : ai.getPlayers()) {
            p.setSpirits(30.0);
        }
        assertEquals(DressingRoomWord.NOTHING, DressingRoomWord.aiChoice(ai, true));
    }

    @Test
    void atKickOffOnlyTheAiSideChooses() {
        Match m = new Match();
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(other.getId());
        m.setIsPlayed(false);
        DressingRoomWord.atKickOff(m, preston, other, game);
        assertNull(m.getHomeWord(), "the player's word is his own: none said, none given");
        assertEquals(DressingRoomWord.aiChoice(other, false), m.getAwayWord());
        // a word already said is kept
        m.setAwayWord(DressingRoomWord.NOTHING);
        DressingRoomWord.atKickOff(m, preston, other, game);
        assertEquals(DressingRoomWord.NOTHING, m.getAwayWord());
    }

    @Test
    void mondaysTrainerNoteNamesTheWord() {
        played(MONDAY.minusDays(2), 1, 0, DressingRoomWord.STEADY);
        TrainingWeekReport r = new TrainingWeekReport(MONDAY.minusDays(7).toLocalDate().atStartOfDay(), "normal");
        r.addSession();
        String note = Training.trainerNote(game, preston, r, null, trainingRules());
        assertTrue(note.contains(LanguageModLoader.format("trainer_note_word", other.getName(),
                LanguageModLoader.getValue("word_name_steady"), LanguageModLoader.getValue("word_took_well"))), note);
        TrainingWeekReport earlier = new TrainingWeekReport(MONDAY.minusDays(14).toLocalDate().atStartOfDay(),
                "normal");
        earlier.addSession();
        assertFalse(Training.trainerNote(game, preston, earlier, null, trainingRules()).contains(other.getName()),
                "no word that week, none named");
    }

    @Test
    void saveRoundTripKeepsTheWord() {
        Match next = new Match(); // a friendly to come (a new game has no fixtures yet)
        next.setId(990_001L);
        next.setHomeClubId(preston.getId());
        next.setAwayClubId(other.getId());
        next.setMatchDateTime(MONDAY.plusDays(5));
        next.setIsPlayed(false);
        preston.getScheduledMatches().add(next);
        assertTrue(DressingRoomWord.choose(next, preston, DressingRoomWord.TOWN));
        long id = next.getId();
        String text = SaveCodec.encode(game, "MD-01d", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        Match again = null;
        for (Match m : back.getCurrentClub().getScheduledMatches()) {
            if (m != null && m.getId() != null && m.getId() == id) {
                again = m;
            }
        }
        assertNotNull(again);
        assertEquals(DressingRoomWord.TOWN, again.getHomeWord());
        assertNull(again.getAwayWord());
        NewGameFixture.bind(application, game);
    }

    /** RF-02: the loaded data's training rules (tests may look the database up; engine/training may not). */
    private static TrainingRules trainingRules() {
        return TrainingRules.of(DatabaseLoader.getInstance());
    }
}

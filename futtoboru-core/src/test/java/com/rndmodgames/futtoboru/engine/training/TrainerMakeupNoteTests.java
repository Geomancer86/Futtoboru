package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TrainingWeekReport;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** TR-6b: the trainer's Monday note names the constitution and temper of a man he knows: one line, words only. */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class TrainerMakeupNoteTests extends BaseTest {

    private SaveGame game;
    private Club mine;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        StaffRoles.ensure(game, game.getGameDate(), application.random());
        mine = game.getCurrentClub();
        for (Player p : mine.getPlayers()) {
            p.setConstitution(50.0);
            p.setTemperament(50.0);
        }
    }

    private static TrainingWeekReport week(int n) {
        return new TrainingWeekReport(LocalDateTime.of(1888, 9, 3, 0, 0).plusDays(7L * n), "normal");
    }

    @Test
    void namesAKnownManWithAWordWorthSaying() {
        Player p = mine.getPlayers().get(3);
        p.setConstitution(90.0);
        p.setTemperament(85.0);
        String line = Training.makeupLine(game, mine, week(0), q -> true);
        assertNotNull(line);
        assertTrue(line.contains(Training.nameOf(p)), line);
        assertTrue(line.contains(LanguageModLoader.getValue("makeup_const_4")), line);
        assertTrue(line.contains(LanguageModLoader.getValue("makeup_temper_4")), line);
        assertFalse(line.matches(".*\\d.*"), "words only, no number: " + line);
    }

    @Test
    void nothingForMenHeDoesNotKnowOrOrdinaryMen() {
        mine.getPlayers().get(3).setConstitution(10.0);
        assertNull(Training.makeupLine(game, mine, week(0), q -> false), "not known yet");
        mine.getPlayers().get(3).setConstitution(50.0);
        assertNull(Training.makeupLine(game, mine, week(0), q -> true), "all ordinary");
    }

    @Test
    void oneManAWeekRotating() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            mine.getPlayers().get(i).setConstitution(10.0 + i);
        }
        for (int w = 0; w < 3; w++) {
            String line = Training.makeupLine(game, mine, week(w), q -> true);
            assertNotNull(line);
            seen.add(line);
            int named = 0;
            for (int i = 0; i < 3; i++) {
                named += line.contains(Training.nameOf(mine.getPlayers().get(i))) ? 1 : 0;
            }
            assertEquals(1, named, line);
        }
        assertEquals(3, seen.size(), "a different man each week");
    }

    @Test
    void notForARivalClub() {
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        other.getPlayers().get(0).setConstitution(5.0);
        assertNull(Training.makeupLine(game, other, week(0), q -> true));
    }
}

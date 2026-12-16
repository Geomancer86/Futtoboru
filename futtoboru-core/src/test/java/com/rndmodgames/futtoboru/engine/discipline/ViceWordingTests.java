package com.rndmodgames.futtoboru.engine.discipline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.vices.ViceWording;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.ViceMode;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-2a: the content setting "Vices: shown / softened": the wording swap in letters and notes, the pause of the drink
 * rumour letters for the player's club while the same men and sources are drawn, the setting saved and loaded.
 */
@Tag("slow") // D111: 21 s, over the 2 s of a per-merge test
class ViceWordingTests extends BaseTest {

    private static final String[] SOFT_KEYS = { "discipline_kind_drink_soft", "drink_letter_title_soft",
            "drink_letter_second_soft", "drink_letter_relapse_soft", "drink_note_line_soft", "drink_why_pledge_soft",
            "drink_why_fine_soft", "drink_why_retreat_soft", "drink_why_release_soft", "discipline_him_pledge_soft",
            "discipline_him_retreat_soft", "settings_vices", "settings_vices_help", "vice_mode_shown",
            "vice_mode_softened" };

    private SaveGame game;
    private Club preston;
    private LocalDateTime wednesday;
    private LocalDateTime tuesday;

    @BeforeEach
    void newGame() {
        GameOptions.reset();
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setInjury(null);
            p.setSuspendedUntil(null);
            p.setPledgeOn(null);
        }
        wednesday = game.getGameStartDate().plusDays(90).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        tuesday = game.getGameStartDate().plusDays(60).with(TemporalAdjusters.nextOrSame(DayOfWeek.TUESDAY));
    }

    @AfterEach
    void restore() {
        GameOptions.reset();
        VicesTuning.reset();
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private Message letter(Long id) {
        for (Message m : game.getAllMessages()) {
            if (id.equals(m.getId())) {
                return m;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the wording

    @Test
    void theSoftKeysExistInWordsAndTheSwapFollowsTheSetting() {
        for (String key : SOFT_KEYS) {
            String text = LanguageModLoader.getValue(key);
            assertFalse(text == null || text.isBlank() || text.equals(key), key + " has a text");
        }
        GameOptions.setViceMode(ViceMode.SHOWN);
        assertEquals("drink_why_pledge", ViceWording.key("drink_why_pledge"));
        assertEquals("drink_why_pledge", DrinkHabits.whyKey(DrinkHabits.Choice.PLEDGE));
        GameOptions.setViceMode(ViceMode.SOFTENED);
        assertEquals("drink_why_pledge_soft", ViceWording.key("drink_why_pledge"));
        assertEquals("drink_why_retreat_soft", DrinkHabits.whyKey(DrinkHabits.Choice.RETREAT));
        for (String key : SOFT_KEYS) {
            if (key.startsWith("drink_") || key.startsWith("discipline_")) {
                String soft = LanguageModLoader.getValue(key).toLowerCase();
                assertFalse(soft.contains("drink") || soft.contains("beer") || soft.contains("pub")
                        || soft.contains("temperance"), key + " says nothing of drink: " + soft);
            }
        }
    }

    /** the first and the second drink offence of a man, as the engine writes the letters */
    private Message[] twoDrinkLetters() {
        Map<String, Double> sure = DisciplineCases.defaults();
        sure.put("man-week-rate", 1000.0);
        sure.put("kind-absence", 0.0);
        sure.put("kind-late-train", 0.0);
        sure.put("kind-insolence", 0.0);
        for (Player p : preston.getPlayers()) {
            p.setDrinkHabit(40.0);
        }
        DisciplineCase one = DisciplineCases.offence(game, preston, wednesday, sure, RandomSource.seeded(5), messages());
        DisciplineCase two = DisciplineCases.offence(game, preston, wednesday.plusDays(7), sure, RandomSource.seeded(5),
                messages());
        assertTrue(two.isDrinkChoice());
        return new Message[] { letter(one.getLetterId()), letter(two.getLetterId()) };
    }

    @Test
    void softenedDrinkLettersSayAMatterOfConductAndShownOnesSayDrink() {
        GameOptions.setViceMode(ViceMode.SHOWN);
        Message[] shown = twoDrinkLetters();
        assertNotNull(shown[0]);
        assertNotNull(shown[1]);
        assertTrue((shown[0].getPlainTextMessage() + shown[1].getPlainTextMessage()).toLowerCase().contains("drink"));

        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        wednesday = game.getGameStartDate().plusDays(90).with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
        GameOptions.setViceMode(ViceMode.SOFTENED);
        Message[] soft = twoDrinkLetters();
        for (Message m : soft) {
            assertNotNull(m);
            String all = (m.getTitle() + " " + m.getPlainTextMessage()).toLowerCase();
            assertFalse(all.contains("drink") || all.contains("drunk") || all.contains("sober") || all.contains("glass"),
                    all);
            assertTrue(all.contains("conduct"), all);
        }
    }

    // ------------------------------------------------------------------------------------------------ the rumours

    private DrinkRumour hearOne(Club club, long fromSeed) {
        for (long seed = fromSeed; seed < fromSeed + 400; seed++) {
            DrinkRumour d = DrinkRumours.hear(game, club, tuesday, RandomSource.seeded(seed), messages());
            if (d != null) {
                return d;
            }
        }
        return null;
    }

    @Test
    void softenedPausesTheRumourLettersButDrawsTheSameRumour() {
        GameOptions.setViceMode(ViceMode.SHOWN);
        DrinkRumour shown = hearOne(preston, 1);
        assertNotNull(shown);
        assertNotNull(shown.getLetterId(), "shown: a letter waits for the secretary");
        assertNull(shown.getAnswer());

        game.getDrinkRumours().clear();
        long messagesBefore = game.getAllMessages().stream()
                .filter(m -> DrinkRumours.MSG_RUMOUR.equals(m.getMessageType())).count();
        GameOptions.setViceMode(ViceMode.SOFTENED);
        DrinkRumour soft = hearOne(preston, 1);
        assertNotNull(soft);
        assertEquals(shown.getPlayerId(), soft.getPlayerId(), "the same man is named");
        assertEquals(shown.getSource(), soft.getSource(), "from the same source");
        assertEquals(shown.getTrust(), soft.getTrust());
        assertNull(soft.getLetterId(), "softened: no letter");
        assertNotNull(soft.getAnswer(), "the committee answered by its rule book, as an AI club's does");
        assertEquals(messagesBefore, game.getAllMessages().stream()
                .filter(m -> DrinkRumours.MSG_RUMOUR.equals(m.getMessageType())).count(), "no rumour letter delivered");
    }

    @Test
    void anAiClubsRumoursAreTheSameEitherWay() {
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != preston && c.getPlayers() != null && !c.getPlayers().isEmpty()
                    && !com.rndmodgames.futtoboru.engine.team.TeamSheets.isManaged(c, game)) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        GameOptions.setViceMode(ViceMode.SHOWN);
        DrinkRumour a = hearOne(other, 1);
        assertNotNull(a);
        game.getDrinkRumours().clear();
        GameOptions.setViceMode(ViceMode.SOFTENED);
        DrinkRumour b = hearOne(other, 1);
        assertNotNull(b);
        assertEquals(a.getPlayerId(), b.getPlayerId());
        assertEquals(a.getAnswer(), b.getAnswer());
        assertNull(a.getLetterId());
        assertNull(b.getLetterId());
    }

    // ------------------------------------------------------------------------------------------------ the setting

    @Test
    void theSettingIsSavedAndLoadedAndAnUnknownOneIsShown() {
        PreferencesManager prefs = application.preferences;
        prefs.prefs.remove(PreferencesManager.GAME_VICE_MODE_PREF);
        assertEquals(ViceMode.SHOWN, prefs.getViceMode(), "unset: shown");
        prefs.updateViceMode(ViceMode.SOFTENED);
        assertEquals(ViceMode.SOFTENED, prefs.getViceMode());
        assertEquals(ViceMode.SOFTENED, GameOptions.viceMode(), "in force at once");
        assertTrue(ViceWording.softened());
        GameOptions.reset();
        assertEquals(ViceMode.SHOWN, GameOptions.viceMode());
        GameOptions.load(prefs);
        assertEquals(ViceMode.SOFTENED, GameOptions.viceMode(), "loaded at the next start");
        prefs.prefs.putString(PreferencesManager.GAME_VICE_MODE_PREF, "gone");
        assertEquals(ViceMode.SHOWN, prefs.getViceMode(), "damaged value: the default");
        assertEquals(ViceMode.SOFTENED, ViceMode.parse(" softened "));
        assertNotEquals(ViceMode.SHOWN.labelKey(), ViceMode.SOFTENED.labelKey());
        prefs.prefs.remove(PreferencesManager.GAME_VICE_MODE_PREF);
    }
}

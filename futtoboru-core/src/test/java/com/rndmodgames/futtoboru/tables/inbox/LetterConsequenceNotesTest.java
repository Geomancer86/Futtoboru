package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.WageClaim;
import com.rndmodgames.futtoboru.engine.contracts.WageRush;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.contracts.WageClaimLetterActions;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.club.Handover;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-15 and UXP-15b (D46 headless): the buttons of the letter kinds covered so far carry a consequence line under each, with no
 * raw key, at 1920x1080 and 1280x720.
 */
@Tag("slow")
class LetterConsequenceNotesTest extends ScreenHarness {

    private static final float[][] SIZES = { { 1920, 1080, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private Message letter;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        LocalDateTime day = save.getGameDate();
        StaffRoles.ensure(save, day, application.random());
        save.getWorld().put(WorldOptions.WORLD_MODE, WorldMode.SANDBOX.id());
        save.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + mine.getDataId(), "secretary-manager");
        save.setGameDate(day.plusDays(1));
        StaffRoles.ensure(save, save.getGameDate(), application.random());
        for (Message m : save.getAllMessages()) {
            if (Handover.MSG_LETTER.equals(m.getMessageType()) && mine.getId().equals(m.getActionData())) {
                letter = m;
            }
        }
        assertNotNull(letter, "the handover letter arrived");
    }

    private static void noteOf(VisTable actions, String button, String where) {
        assertNotNull(actions.findActor(button), where + ": " + button);
        Label note = actions.findActor(LetterNotes.NOTE_PREFIX + button);
        assertNotNull(note, where + ": consequence under " + button);
        String text = note.getText().toString();
        assertFalse(text.isBlank() || text.startsWith("uxp15_") || text.contains("{") || text.contains("???"),
                where + ": " + text);
    }

    @Test
    void handoverButtonsHaveConsequences() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = HandoverLetterActions.of(save, letter, () -> {
                });
                place(stage, size, actions);
                assertFits(stage, actions, where("handover", size));
                noteOf(actions, HandoverLetterActions.BUTTON_NAME + Handover.ACCEPT, where("handover", size));
                noteOf(actions, HandoverLetterActions.BUTTON_NAME + Handover.REFUSE, where("handover", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void petitionAndAskNotesNeverLeakRawKeys() {
        for (SupportersPetitions.Answer a : new SupportersPetitions.Answer[] { SupportersPetitions.Answer.HEAR,
                SupportersPetitions.Answer.PROMISE, SupportersPetitions.Answer.STAND }) {
            String text = PetitionLetterActions.consequence(a);
            assertFalse(text.startsWith("uxp15_") || text.contains("???"), a + ": " + text);
        }
        for (String key : new String[] { "uxp15_ask_up", "uxp15_ask_down", "uxp15_ask_flat", "uxp15_doctor_note",
                "uxp15_charity_accept", "uxp15_charity_decline", "uxp15_cup_enter", "uxp15_cup_decline" }) {
            String text = LanguageModLoader.getValue(key);
            assertTrue(text != null && !text.startsWith("uxp15_") && !text.contains("???") && !text.isBlank(),
                    key + ": " + text);
        }
    }

    // ---------------------------------------------------------------------------------------------- UXP-15b

    /** every UXP-15b key reads as words in every language (no raw key left on a button) */
    @Test
    void everyUxp15bKeyHasWordsInAllFourLanguages() throws Exception {
        for (String lang : new String[] { "en_uk", "en_us", "sp_la", "sp_sp" }) {
            Properties p = new Properties();
            try (InputStream in = getClass().getResourceAsStream(
                    "/mods/language/fragments/" + lang + "/UXP-15b.properties")) {
                assertNotNull(in, lang);
                p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
            assertTrue(p.size() > 50, lang + ": " + p.size());
            for (String key : p.stringPropertyNames()) {
                String v = p.getProperty(key);
                assertFalse(v.isBlank() || v.startsWith("uxp15b_") || v.contains("???"), lang + ": " + key);
            }
        }
        for (String key : new String[] { "uxp15b_wage_accept", "uxp15b_disc_fine", "uxp15b_unrest_release",
                "uxp15b_tabled_support", "uxp15b_press_no_comment", "uxp15b_delegate_for", "uxp15b_family_not-yet",
                "uxp15b_recruit_pay", "uxp15b_fee_ask", "uxp15b_moves_none", "uxp15b_canvass_paid" }) {
            String text = LanguageModLoader.getValue(key);
            assertTrue(text != null && !text.startsWith("uxp15b_") && !text.isBlank(), key + ": " + text);
        }
        String wage = LanguageModLoader.getValue("uxp16_wage_why");
        assertTrue(wage.contains("{0}"), "the wage-limit why line names the body through its argument: " + wage);
    }

    /** a man's claim for new terms: three answers stack, each with its note, at both sizes */
    @Test
    void wageClaimAnswersStackWithNotes() {
        Club mine = save.getCurrentClub();
        Player p = null;
        for (Player x : mine.getPlayers()) {
            if (mine.getContractForPlayer(x.getId()) != null && !mine.getContractForPlayer(x.getId()).isAmateur()) {
                p = x;
                break;
            }
        }
        assertNotNull(p, "a professional");
        WageClaim w = new WageClaim();
        w.setId(1L);
        w.setClubId(mine.getId());
        w.setPlayerId(p.getId());
        w.setDueOn(LocalDateTime.of(1961, 1, 19, 12, 0));
        w.setAskedPence(Signings.pence(mine.getContractForPlayer(p.getId()).getWeeklyWage()) + 24);
        save.getWageClaims().add(w);
        LocalDateTime day = LocalDateTime.of(1961, 1, 19, 4, 0);
        save.setGameDate(day);
        WageRush.daily(save, day, Futtoboru.randomOf(application), application.getGameEngine().getMessageManager());
        Message claim = null;
        for (Message m : save.getAllMessages()) {
            if (WageRush.MSG_CLAIM.equals(m.getMessageType())) {
                claim = m;
            }
        }
        assertNotNull(claim, "the man writes");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = WageClaimLetterActions.of(save, claim,
                        application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application), () -> {
                        });
                place(stage, size, actions);
                String at = where("wage claim", size);
                assertFits(stage, actions, at);
                float lastY = Float.MAX_VALUE;
                for (WageRush.Answer a : new WageRush.Answer[] { WageRush.Answer.ACCEPT, WageRush.Answer.NEGOTIATE,
                        WageRush.Answer.REFUSE }) {
                    String button = WageClaimLetterActions.BUTTON_NAME + a.name();
                    noteOf(actions, button, at);
                    float y = actions.findActor(button).localToStageCoordinates(new com.badlogic.gdx.math.Vector2()).y;
                    assertTrue(y < lastY, at + ": the answers stack, one under the other");
                    lastY = y;
                }
            } finally {
                stage.dispose();
            }
        }
    }

    /** a result or fixture letter's side card names the match, with its competition as a link when it has one */
    @Test
    void matchLettersGetASideCardWithTheCompetition() {
        com.rndmodgames.futtoboru.data.Competition cup = new com.rndmodgames.futtoboru.data.Competition();
        cup.setId(9_990_002L);
        cup.setName("The Test Cup");
        java.util.List<com.rndmodgames.futtoboru.data.Competition> cups = new ArrayList<>();
        if (save.getAllCups() != null) {
            cups.addAll(save.getAllCups());
        }
        cups.add(cup);
        save.setAllCups(cups);
        Club home = save.getCurrentClub();
        Club away = null;
        for (Club c : save.getAllClubs()) {
            if (c != null && c != home) {
                away = c;
                break;
            }
        }
        assertNotNull(away, "another club");
        Match match = new Match();
        match.setId(9_990_001L);
        match.setHomeClubId(home.getId());
        match.setAwayClubId(away.getId());
        match.setCompetitionId(cup.getId());
        match.setMatchDateTime(save.getGameDate().plusDays(3));
        home.getScheduledMatches().add(match);
        for (String type : new String[] { "MATCH_RESULT", "MATCH_PREVIEW" }) {
            Message m = new Message();
            m.setMessageType(type);
            m.setActionData(match.getId());
            m.setPlainTextMessage("x");
            VisTable side = LetterContext.side(save, m, null, save.getGameDate().toLocalDate(), 300f);
            assertNotNull(side, type + ": a side card");
            VisTable line = side.findActor(LetterContext.MATCH);
            assertNotNull(line, type + ": the match line");
            List<Label> labels = new ArrayList<>();
            collectLabels(line, labels);
            assertTrue(labels.size() >= 4, type + ": home, against, away and the competition: " + labels.size());
        }
        Message other = new Message();
        other.setMessageType("SOMETHING_ELSE");
        other.setActionData(match.getId());
        assertNull(LetterContext.matchOf(save, other), "only match letters name a match");
    }

    // ---------------------------------------------------------------------------------------------- UXP-20

    /** the last letters' keys read as words in all four languages; the vision answers name their axes in words */
    @Test
    void uxp20NotesReadAsWordsAndVisionAnswersNameTheirAxes() throws Exception {
        for (String lang : new String[] { "en_uk", "en_us", "sp_la", "sp_sp" }) {
            Properties p = new Properties();
            try (InputStream in = getClass().getResourceAsStream(
                    "/mods/language/fragments/" + lang + "/UXP-20.properties")) {
                assertNotNull(in, lang);
                p.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
            for (String key : new String[] { "uxp20_vision_leans", "uxp20_vision_none", "uxp20_trial_next",
                    "uxp20_spare_ask", "uxp20_spare_grant", "uxp20_spare_keep", "uxp20_deleg_pick",
                    "uxp20_deleg_pick_open", "uxp20_deleg_myself_note" }) {
                String v = p.getProperty(key);
                assertTrue(v != null && !v.isBlank() && !v.startsWith("uxp20_"), lang + ": " + key);
            }
        }
        for (com.rndmodgames.futtoboru.engine.era.VisionQuiz.Question q
                : com.rndmodgames.futtoboru.engine.era.VisionQuiz.questions()) {
            for (String option : new String[] { com.rndmodgames.futtoboru.engine.era.VisionQuiz.A,
                    com.rndmodgames.futtoboru.engine.era.VisionQuiz.B }) {
                String axes = com.rndmodgames.futtoboru.engine.era.VisionQuiz.leans(q, option);
                assertFalse(axes.isEmpty() || axes.contains("vision_axis_") || axes.contains("???"),
                        q.id() + "/" + option + ": " + axes);
            }
        }
    }

    private static void collectLabels(com.badlogic.gdx.scenes.scene2d.Actor a, List<Label> out) {
        if (a instanceof Label l) {
            out.add(l);
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group g) {
            for (com.badlogic.gdx.scenes.scene2d.Actor c : g.getChildren()) {
                collectLabels(c, out);
            }
        }
    }
}

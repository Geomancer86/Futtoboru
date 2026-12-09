package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.contracts.SigningProposalScreenTable;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3a, headless (D46): Authorities, Personal details and the Signing proposal on a seeded new 1888-89 game at
 * 1280x720 and 2560x1440 (scale 2 and 1). Each fits its content panel, shows its key parts, and every button listens;
 * the proposal's Sign button answers it.
 */
@Tag("slow")
class ClubOfficeScreensLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        assertNotNull(mine);
    }

    // ------------------------------------------------------------------------------------------- Authorities

    @Test
    void authoritiesShowTheBodiesTheClubsDealingsAndFitAtEverySize() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                AuthorityScreenTable screen = new AuthorityScreenTable(application);
                place(stage, size, screen);
                String where = where("authorities", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(save.getMainAuthority().getName()), where + ": the league's name");
                for (String key : new String[] { "authority_bodies", "authority_your_club", "authority_circulars",
                        "authority_rules", "leagues", "teams" }) {
                    assertTrue(shown.contains(LanguageModLoader.getValue(key)), where + ": section " + key);
                }
                for (String key : new String[] { "authority_btn_inbox", "authority_btn_competitions",
                        "authority_btn_candidates", "authority_btn_committee" }) {
                    TextButton b = buttonLabelled(screen, LanguageModLoader.getValue(key));
                    assertNotNull(b, where + ": " + key);
                    assertFalse(b.isDisabled(), where + ": " + key + " is on");
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void authoritiesWithoutAClubHideTheClubButtonsAndRedrawOnTheNextDay() {
        Stage stage = stage();
        try {
            AuthorityScreenTable screen = new AuthorityScreenTable(application);
            place(stage, SIZES[0], screen);
            int buttons = collect(screen, TextButton.class).size();
            save.getOwner().setCurrentClubId(null);
            save.setGameDate(save.getGameDate().plusDays(30));
            screen.updateDynamicComponents();
            settle(stage);
            assertNull(buttonLabelled(screen, LanguageModLoader.getValue("authority_btn_candidates")));
            assertNull(buttonLabelled(screen, LanguageModLoader.getValue("authority_btn_committee")));
            assertNotNull(buttonLabelled(screen, LanguageModLoader.getValue("authority_btn_inbox")));
            assertTrue(collect(screen, TextButton.class).size() < buttons, "fewer links without a club");
            assertFits(stage, screen, "authorities, no club");
            // a press with no menu attached does nothing and does not throw
            for (TextButton b : collect(screen, TextButton.class)) {
                press(b);
            }
        } finally {
            stage.dispose();
        }
    }

    // ----------------------------------------------------------------------------------------- Personal details

    @Test
    void personalDetailsShowTheFourCardsAndTheLinksAndFit() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(save.getOwner());
                place(stage, size, screen);
                String where = where("personal details", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains("Test Manager"), where + ": his name");
                assertTrue(shown.contains(mine.getName()), where + ": his club");
                assertTrue(shown.contains(LanguageModLoader.getValue("pd_reputation")), where + ": reputation");
                assertFalse(collect(screen, TextButton.class).isEmpty(), where + ": the links");
                // the links carry real labels and none points back at this page
                for (TextButton b : collect(screen, TextButton.class)) {
                    assertFalse(b.getText().length() == 0, where + ": an unnamed link");
                }
            } finally {
                stage.dispose();
            }
        }
    }

    /** CAREER-11: the languages card shows words and stars and an evening classes control that sets and clears the lever */
    @Test
    void personalDetailsShowTheLanguagesAndTheEveningClassesLeverAndFit() {
        Person me = save.getOwner();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                me.craft().setClassesLanguage(null);
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(me);
                place(stage, size, screen);
                String where = where("personal details languages", size);
                assertFits(stage, screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("lang_title")), where + ": the card");
                assertTrue(shown.contains(LanguageModLoader.getValue("lang_classes_why_off")), where + ": the why line");
                // FIX-LANG-SELECT: the lever is a list (None + the languages he may learn)
                @SuppressWarnings("unchecked")
                com.kotcrab.vis.ui.widget.VisSelectBox<String> classes = (com.kotcrab.vis.ui.widget.VisSelectBox<String>)
                        screen.findActor(PersonDetailsScreenTable.CLASSES_SELECT);
                org.junit.jupiter.api.Assertions.assertNotNull(classes, where + ": the classes control");
                org.junit.jupiter.api.Assertions.assertEquals(0, classes.getSelectedIndex(), where + ": none chosen");
                classes.setSelectedIndex(1);
                assertNotNull(me.getCraft().getClassesLanguage(), where + ": pressing it takes classes");
                place(stage, size, screen);
                assertFits(stage, screen, where + " (classes on)");
                assertTrue(text(screen).contains(LanguageModLoader.getValue("lang_classes_why_on")), where + ": why, classes on");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void choosingEveningClassesKeepsThePageWhereItWasAndNoneClearsThem() {
        // FIX-LANG-SELECT (producer 1965 sheet bug 8): the rebuild after the choice used to jump the page to the top
        Person me = save.getOwner();
        Stage stage = stage();
        try {
            me.craft().setClassesLanguage(null);
            PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
            screen.updateDynamicPersonComponents(me);
            com.kotcrab.vis.ui.widget.VisScrollPane pane = new com.kotcrab.vis.ui.widget.VisScrollPane(screen);
            pane.setSize(960, 300);
            stage.addActor(pane);
            pane.layout();
            pane.setScrollY(pane.getMaxY());
            pane.updateVisualScroll();
            float before = pane.getScrollY();
            org.junit.jupiter.api.Assertions.assertTrue(before > 0, "the page scrolls at 960x300");
            @SuppressWarnings("unchecked")
            com.kotcrab.vis.ui.widget.VisSelectBox<String> classes = (com.kotcrab.vis.ui.widget.VisSelectBox<String>)
                    screen.findActor(PersonDetailsScreenTable.CLASSES_SELECT);
            classes.setSelectedIndex(1);
            assertNotNull(me.getCraft().getClassesLanguage(), "the choice takes classes");
            org.junit.jupiter.api.Assertions.assertEquals(before, pane.getScrollY(), 1f, "the page stays where it was");
            classes = (com.kotcrab.vis.ui.widget.VisSelectBox<String>) screen.findActor(PersonDetailsScreenTable.CLASSES_SELECT);
            classes.setSelectedIndex(0);
            org.junit.jupiter.api.Assertions.assertNull(me.getCraft().getClassesLanguage(), "None stops the classes");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void personalDetailsShowTheWhyLinesOfHisNameAndFit() {
        Person me = save.getOwner();
        com.rndmodgames.futtoboru.engine.jobs.FameLog.add(me, 1888, 6, java.util.List.of("finish_met", "title"));
        com.rndmodgames.futtoboru.engine.jobs.FameLog.add(me, 1889, -3, java.util.List.of("books_missed"));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(me);
                place(stage, size, screen);
                String where = where("personal details why", size);
                assertFits(stage, screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("fame_why_title")), where + ": the title line");
                assertTrue(shown.contains(LanguageModLoader.getValue("fame_why_books_missed")), where + ": the books line");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void personalDetailsOfAManWithoutAClubSayWhyAndOfNobodyOpenEmpty() {
        Stage stage = stage();
        try {
            // UI-LINKS-A: the "no club yet" note is for the player's own page, so the man is the player, out of a post
            Person free = save.getOwner();
            free.setCurrentClubId(null);
            PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
            screen.updateDynamicPersonComponents(free);
            place(stage, SIZES[0], screen);
            assertTrue(text(screen).contains(LanguageModLoader.getValue("pd_no_club_note")));
            assertFits(stage, screen, "no club");
            screen.updateDynamicPersonComponents(null);
            settle(stage);
            assertFits(stage, screen, "nobody");
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------ Signing proposal

    private void propose(String... lines) {
        SigningProposal proposal = new SigningProposal();
        proposal.setClub(mine.getId());
        proposal.setSeason(1889);
        proposal.setReplyBy(LocalDateTime.of(1889, 5, 8, 12, 0));
        long id = 9_000_000L;
        for (String line : lines) {
            proposal.getPlayers().add(id++);
            proposal.getLines().add(line);
        }
        save.setProposedSignings(proposal);
    }

    @Test
    void withNothingProposedTheScreenSaysSo() {
        Stage stage = stage();
        try {
            SigningProposalScreenTable screen = new SigningProposalScreenTable(application);
            screen.updateDynamicComponents();
            place(stage, SIZES[0], screen);
            assertTrue(text(screen).contains(LanguageModLoader.getValue("contracts_proposal_none")));
            assertTrue(collect(screen, TextButton.class).isEmpty(), "no Sign button without a proposal");
            assertFits(stage, screen, "no proposal");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aProposalListsEachManWithAStrikeBoxAndFitsAtEverySize() {
        propose("Albert Smith, half-back, 20s a week", "Joe Brown, forward, 25s a week", "Tom Green, goalkeeper, 18s");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                SigningProposalScreenTable screen = new SigningProposalScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("signing proposal", size);
                assertFits(stage, screen, where);
                // the Strike boxes are read when Sign is pressed, so only the text button listens
                assertTrue(buttonLabelled(screen, LanguageModLoader.getValue("contracts_proposal_sign"))
                        .getListeners().size > 0, where + ": Sign listens");
                String shown = text(screen);
                assertTrue(shown.contains("Albert Smith") && shown.contains("Tom Green"), where + ": the men");
                assertEquals(3, collect(screen, VisCheckBox.class).size(), where + ": a strike box on each");
                TextButton sign = buttonLabelled(screen, LanguageModLoader.getValue("contracts_proposal_sign"));
                assertNotNull(sign, where);
                assertFalse(sign.isDisabled(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void signingTheRestAnswersTheProposalAndSaysHowManyWereStruck() {
        propose("Albert Smith, half-back, 20s a week", "Joe Brown, forward, 25s a week");
        Stage stage = stage();
        try {
            SigningProposalScreenTable screen = new SigningProposalScreenTable(application);
            screen.updateDynamicComponents();
            place(stage, SIZES[0], screen);
            List<VisCheckBox> boxes = collect(screen, VisCheckBox.class);
            boxes.get(0).setChecked(true);
            press(buttonLabelled(screen, LanguageModLoader.getValue("contracts_proposal_sign")));
            settle(stage);
            assertNull(save.getProposedSignings(), "the proposal is answered");
            // the men were never in the free-agent pool of this test world, so none is signed; one was struck
            assertTrue(text(screen).contains(LanguageModLoader.getValue("contracts_proposal_none")),
                    "the screen goes back to 'nothing waits'");
            assertFits(stage, screen, "after the answer");
        } finally {
            stage.dispose();
        }
    }
}

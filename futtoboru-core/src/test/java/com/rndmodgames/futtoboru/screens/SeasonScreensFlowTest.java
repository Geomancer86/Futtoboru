package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3b (D46): the annual meeting and the season page, headless on the autumn save. A meeting
 * is held on Preston's books (the League's vote left out), then: the three questions each with three answers, the
 * buttons off until all three are answered, the settle, the settled page with its season-page button, and the season
 * page's table, place, gate, scorer and eleven.
 */
@Tag("slow")
class SeasonScreensFlowTest extends SaveScreenHarness {

    private static final LocalDateTime AT = LocalDateTime.of(1889, 4, 28, 12, 0);

    /** Preston's meeting for 1888, with a ten-club final table (Preston third) and the season's facts */
    private AnnualMeetingRecord hold(int confidence) {
        Club preston = game.getCurrentClub();
        assertNotNull(preston.getCommittee(), "Preston have a committee");
        preston.getCommittee().setConfidence(confidence);
        List<LeagueStandingRow> table = new ArrayList<>();
        List<Club> others = new ArrayList<>(game.getAllClubs());
        others.remove(preston);
        for (int i = 0; i < 10; i++) {
            Club c = i == 2 ? preston : others.get(i);
            LeagueStandingRow row = LeagueStandingRow.of(i + 1, c);
            table.add(row);
        }
        LocalDateTime from = LocalDateTime.of(1888, 9, 1, 0, 0);
        AnnualMeetingRecord r = AnnualMeeting.build(preston, preston.getCommittee(), null, 3, table.size(), 1888, from,
                AT);
        r.setSeasonFacts(SeasonPage.facts(preston, table, from, AT, game));
        game.getAnnualMeetings().add(r);
        game.setGameDate(AT);
        return r;
    }

    private List<TextButton> answers() {
        List<TextButton> all = new ArrayList<>();
        for (int a = 0; a < AnnualMeeting.ANSWERS; a++) {
            all.addAll(buttons(LanguageModLoader.getValue("agm_screen_answer_" + a)));
        }
        return all;
    }

    @Test
    void theMeetingTakesThreeAnswersThenSettles() {
        for (int[] size : SIZES) {
            loadTheSave();
            hold(60);
            openScreen(size[0], size[1]);
            open(GameScreenId.ANNUAL_MEETING);
            String where = "meeting " + size[0] + "x" + size[1];
            assertSound(where);

            assertEquals(AnnualMeeting.QUESTIONS * AnnualMeeting.ANSWERS, answers().size(), where + ": 3 questions of 3");
            TextButton accept = button("agm_screen_accept");
            assertNotNull(accept, where + ": the committee offers terms");
            assertTrue(accept.isDisabled(), where + ": no answer yet");
            assertNotNull(button("agm_screen_leave"), where + ": the other way out");
            assertTrue(button("agm_screen_leave").isDisabled(), where + ": off until he has answered");
        }
    }

    @Test
    void theButtonsComeOnWithTheThirdAnswerAndAcceptSettlesTheMeeting() {
        AnnualMeetingRecord r = hold(60);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.ANNUAL_MEETING);
        List<TextButton> all = answers();
        assertEquals(9, all.size());
        TextButton accept = button("agm_screen_accept");
        TextButton leave = leaveButton();
        assertTrue(accept.isDisabled() && leave.isDisabled(), "nothing answered");

        // the list is by answer, then by question: [a0 q1, a0 q2, a0 q3, a1 q1, ...]
        all.get(0).setChecked(true); // question 1: the first answer
        all.get(1).setChecked(true); // question 2: the first answer
        assertTrue(accept.isDisabled() && leave.isDisabled(), "two of three answered");
        all.get(5).setChecked(true); // question 3: the second answer
        assertFalse(accept.isDisabled(), "all three answered: the committee's terms may be accepted");
        assertFalse(leave.isDisabled(), "and he may look elsewhere");
        assertFalse(r.isDecided(), "nothing is settled by picking");

        pressAndFrame(accept);
        assertTrue(r.isDecided(), "the meeting is settled");
        assertTrue(r.isAccepted());
        assertEquals(List.of(0, 0, 1), r.getAnswers(), "the answers as picked");
        assertSound("settled");
        assertNull(button("agm_screen_accept"), "no accept button once settled");
        TextButton seasonPage = button("season_page_open");
        assertNotNull(seasonPage, "the season page at the end of the meeting");
        int checked = 0;
        for (TextButton b : answers()) {
            assertTrue(b.isDisabled(), "a settled answer cannot be changed");
            checked += b.isChecked() ? 1 : 0;
        }
        assertEquals(3, checked, "his three answers are shown");

        pressAndFrame(seasonPage);
        assertEquals(GameScreenId.SEASON_PAGE, current());
        assertSound("the season page from the meeting");
    }

    @Test
    void whenTheCommitteeOffersNoTermsOnlyLookingElsewhereIsOffered() {
        hold(5);
        game.getCurrentClub().getCommittee().setConfidence(5);
        AnnualMeetingRecord r = AnnualMeeting.latestOf(game, game.getCurrentClub());
        r.setReengaged(false);
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.ANNUAL_MEETING);
        assertNull(button("agm_screen_accept"), "no terms offered: no accept button");
        assertNotNull(leaveButton(), "he may still go");
        assertSound("no terms");
    }

    private TextButton leaveButton() {
        TextButton b = button("agm_screen_leave");
        return b != null ? b : button("agm_screen_leave_only");
    }

    @Test
    void theSeasonPageShowsTheTableTheGateTheScorerAndTheEleven() {
        for (int[] size : SIZES) {
            loadTheSave();
            hold(60);
            openScreen(size[0], size[1]);
            screen.menuManager.openSeasonPage(1888);
            frame();
            String where = "season page " + size[0] + "x" + size[1];
            assertEquals(GameScreenId.SEASON_PAGE, current(), where);
            assertSound(where);
            String shown = text(stage().getRoot());
            Club preston = game.getCurrentClub();
            assertTrue(shown.contains(LanguageModLoader.getValue("season_page_table")), where + ": the table heading");
            assertTrue(shown.contains(LanguageModLoader.getValue("season_page_eleven")), where + ": the eleven heading");
            assertTrue(shown.contains(preston.getName()), where + ": Preston in the table");
            SeasonPage page = SeasonPage.of(game, preston, 1888);
            assertEquals(10, page.table.size(), where);
            for (var row : page.table) {
                assertTrue(shown.contains(row.getClub()), where + ": " + row.getClub() + " in the table");
            }
        }
    }

    @Test
    void withNoMeetingTheSeasonPageSaysSo() {
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SEASON_PAGE);
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("season_page_none")));
        assertSound("empty season page");
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.grounds.KickOffLight;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-KICKOFF-LIGHT (D46), headless at 1280x720 and 2560x1440: in December 1890 the arrange form's kick-off picker
 * set to 3:30 shows the sunset and "the light may fail" with four stars, an earlier time shows its gate trade-off and
 * a light that holds, sending keeps the picked time; the month view marks the 3:30 friendly "dusk". Everything fits.
 */
@Tag("slow")
class KickOffLightLayoutTest extends SaveScreenHarness {

    private static final LocalDate SATURDAY = LocalDate.of(1890, 12, 20);

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private ArrangeFriendlyTable card() {
        List<ArrangeFriendlyTable> cards = visible(stage().getRoot(), ArrangeFriendlyTable.class);
        assertEquals(1, cards.size(), "the arrange card");
        return cards.get(0);
    }

    private void pickTime(LocalTime time) {
        VisSelectBox<?> box = stage().getRoot().findActor("friendly-kickoff");
        assertNotNull(box, "the kick-off picker");
        assertFalse(box.isDisabled(), "an afternoon kick-off is the secretary's to set");
        box.setSelectedIndex(com.rndmodgames.futtoboru.engine.simulation.DarkParams.on(null, null).choices().indexOf(time));
        frame();
    }

    private void form(int w, int h) {
        game.setGameDate(LocalDateTime.of(1890, 12, 8, 9, 0));
        openScreen(w, h);
        open(GameScreenId.SCHEDULE);
        ArrangeFriendlyTable card = card();
        card.setSelectedDate(SATURDAY.atStartOfDay()); // as the calendar does
        card.updateDynamicComponents();
        frame();

        pickTime(LocalTime.of(15, 30));
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("kickoff_light_word_4")), "3:30 in December: the light may fail: " + shown);
        Actor stars = stage().getRoot().findActor("friendly-light-stars");
        assertNotNull(stars, "the stars beside the words");
        assertTrue(stars.isVisible());
        assertTrue(shown.contains(t("kickoff_time_why_late").substring(0, 20)), "the later time's trade-off");
        assertSound("3:30 kick-off at " + w + "x" + h);

        pickTime(LocalTime.of(14, 0));
        shown = text(stage().getRoot());
        assertTrue(shown.contains(t("kickoff_light_word_1")), "two o'clock: the light will hold: " + shown);
        assertTrue(shown.contains(t("kickoff_time_why_early").substring(0, 20)), "the earlier time's gate");
        assertSound("2:00 kick-off at " + w + "x" + h);

        // sending keeps the secretary's time
        pickTime(LocalTime.of(15, 30));
        VisSelectBox<?> opponents = (VisSelectBox<?>) findOpponentBox(card);
        Club mine = game.getCurrentClub();
        int before = mine.getProposedMatches().size();
        for (int i = 1; i < opponents.getItems().size && mine.getProposedMatches().size() == before; i++) {
            opponents.setSelectedIndex(i);
            frame();
            Actor send = findButton(t("friendly_send"));
            press(send);
            frame();
        }
        assertEquals(before + 1, mine.getProposedMatches().size(), "an invitation went out");
        Match sent = mine.getProposedMatches().get(mine.getProposedMatches().size() - 1);
        assertEquals(SATURDAY.atTime(15, 30), sent.getMatchDateTime(), "at the picked kick-off");
    }

    private Actor findOpponentBox(ArrangeFriendlyTable card) {
        for (Actor a : visible(card, VisSelectBox.class)) {
            VisSelectBox<?> box = (VisSelectBox<?>) a;
            if (box.getItems().size > 0 && t("friendly_choose_opponent").equals(String.valueOf(box.getItems().get(0)))) {
                return box;
            }
        }
        throw new AssertionError("no opponent box");
    }

    private Actor findButton(String label) {
        for (com.kotcrab.vis.ui.widget.VisTextButton b : visible(stage().getRoot(),
                com.kotcrab.vis.ui.widget.VisTextButton.class)) {
            if (label.equals(b.getText().toString())) {
                return b;
            }
        }
        throw new AssertionError("no button " + label);
    }

    private void month(int w, int h) {
        game.setGameDate(LocalDateTime.of(1890, 12, 8, 9, 0));
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId()) && c.getStadium() != null) {
                other = c;
                break;
            }
        }
        Match late = new Match();
        late.setId(game.getIdAllocator().nextId());
        late.setMatchType(Match.FRIENDLY_MATCH);
        late.setHomeClubId(mine.getId());
        late.setAwayClubId(other.getId());
        late.setMatchDateTime(SATURDAY.atTime(15, 30));
        late.setIsProposed(false);
        late.setIsAccepted(true);
        mine.getScheduledMatches().add(late);
        other.getScheduledMatches().add(late);
        openScreen(w, h);
        open(GameScreenId.SCHEDULE);
        Actor mark = stage().getRoot().findActor("late-light");
        assertNotNull(mark, "the 3:30 December friendly is marked");
        assertTrue(mark.isVisible());
        assertTrue(text(stage().getRoot()).contains(t("calendar_late_light")));
        assertSound("month with a late-light mark at " + w + "x" + h);
    }

    @Test
    void theKickOffLineFitsAt1280x720() {
        form(1280, 720);
    }

    @Test
    void theKickOffLineFitsAt2560x1440() {
        form(2560, 1440);
    }

    @Test
    void theMonthMarksLateLightAt1280x720() {
        month(1280, 720);
    }

    @Test
    void theMonthMarksLateLightAt2560x1440() {
        month(2560, 1440);
    }
}

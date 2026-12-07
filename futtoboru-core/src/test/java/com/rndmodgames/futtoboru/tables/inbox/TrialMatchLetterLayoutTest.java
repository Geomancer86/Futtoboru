package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.TrialMatch;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.TrialMatches;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TS-02a, headless (D46): the trial match letter at 1280x720 and 2560x1440 (scale 2 and 1). Hold and Decline fit and
 * listen; Hold books the day (on the calendar) and turns the letter into the picker of four men with their sides,
 * which fits too; a fifth man's button is off; once played the letter shows the score.
 */
@Tag("slow")
class TrialMatchLetterLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Message letter;
    private TrialMatch match;
    private final List<Player> men = new ArrayList<>();

    private void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        save.getShortlist().removeIf(e -> mine.getId().equals(e.getClub()));
        men.clear();
        for (Candidate c : save.getCandidates()) {
            Player p = c.getPlayer();
            if (men.size() < 6 && p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(save, p)) {
                Shortlists.arrive(save, mine, p, ShortlistEntry.OWN, ShortlistEntry.LISTED, save.getGameDate());
                men.add(p);
            }
        }
        LocalDate d = save.getGameDate().toLocalDate();
        LocalDate start = TrialMatches.seasonStart(d.getMonthValue() < 8 ? LocalDate.of(d.getYear(), 8, 1) : d);
        save.setGameDate(TrialMatches.offerDay(start).atTime(9, 0));
        TrialMatches.daily(save, save.getGameDate(), RandomSource.seeded(7L));
        match = TrialMatches.of(save, mine.getId(), TrialMatches.seasonOf(start));
        letter = null;
        for (Message m : save.getAllMessages()) {
            if (TrialMatches.MSG_OFFER.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter, "the offer letter");
    }

    /** the letter's actions in a holder rebuilt on every answer, as the inbox does */
    private VisTable holder() {
        VisTable holder = new VisTable();
        Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            holder.clearChildren();
            holder.add(TrialMatchLetterActions.of(save, letter, rebuild[0])).growX().top().left();
        };
        rebuild[0].run();
        return holder;
    }

    @Test
    void holdThenPickFourMenFitsAtEverySize() {
        for (float[] size : new float[][] { SIZES[0], SIZES[1] }) {
            world();
            Stage stage = stage();
            try {
                VisTable holder = holder();
                place(stage, size, holder);
                String where = where("trialmatch letter", size);
                assertFits(stage, holder, where);
                assertEveryButtonListens(holder, where);
                TextButton hold = buttonLabelled(holder, LanguageModLoader.getValue(TrialMatches.HOLD));
                assertNotNull(hold, where + ": Hold");
                assertNotNull(buttonLabelled(holder, LanguageModLoader.getValue(TrialMatches.DECLINE)), where);

                press(hold);
                settle(stage);
                assertTrue(match.isArranged(), where + ": held");
                assertEquals(TrialMatches.MAX_TRIALISTS, match.getTrialists().size(), where + ": four suggested");
                assertNull(buttonLabelled(holder, LanguageModLoader.getValue(TrialMatches.HOLD)), where);
                assertFits(stage, holder, where + " picker");
                assertEveryButtonListens(holder, where + " picker");
                assertNotNull(holder.findActor(TrialMatchLetterActions.COUNT_NAME), where + ": the count");

                Player out = null;
                for (Player p : men) {
                    if (match.trialist(p.getId()) == null) {
                        out = p;
                    }
                }
                TextButton fifth = holder.findActor(TrialMatchLetterActions.SIDE_NAME + out.getId());
                assertNotNull(fifth, where + ": every listed man has a button");
                assertTrue(fifth.isDisabled(), where + ": a fifth man cannot be asked");

                Long in = match.getTrialists().get(0).getPlayer();
                press(holder.findActor(TrialMatchLetterActions.SIDE_NAME + in));
                assertTrue(match.trialist(in).isFirst(), where + ": Reserves -> First XI");
                press(holder.findActor(TrialMatchLetterActions.SIDE_NAME + in));
                assertNull(match.trialist(in), where + ": First XI -> out");
                settle(stage);
                assertFalse(((TextButton) holder.findActor(TrialMatchLetterActions.SIDE_NAME + out.getId()))
                        .isDisabled(), where + ": a place came free");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theDayIsOnTheCalendarAndThePlayedLetterShowsTheScore() {
        world();
        assertTrue(TrialMatches.hold(save, match));
        LocalDate day = match.getDate().toLocalDate();
        boolean shown = false;
        for (CalendarData.Cell cell : CalendarData.forGame(save, YearMonth.from(day))) {
            for (CalendarData.Entry e : cell.entries()) {
                if (e.kind() == CalendarData.Kind.TRIAL_MATCH) {
                    assertEquals(day, cell.date());
                    assertFalse(CalendarData.isFreeDay(cell, save.getGameDate().toLocalDate()), "the day is taken");
                    shown = true;
                }
            }
        }
        assertTrue(shown, "the trial match is on the calendar");

        save.setGameDate(day.atTime(9, 0));
        TrialMatches.daily(save, save.getGameDate(), RandomSource.seeded(3L));
        assertTrue(match.isPlayed());
        Stage stage = stage();
        try {
            VisTable holder = holder();
            place(stage, SIZES[0], holder);
            assertNotNull(holder.findActor(TrialMatchLetterActions.DONE_NAME), "the answer replaces the buttons");
            assertTrue(text(holder).contains(match.getFirstGoals() + ""), "the score");
            assertFits(stage, holder, "played letter");
        } finally {
            stage.dispose();
        }
    }
}

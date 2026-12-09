package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SHEET1888-a (playtest 4 Dec): a rival's approach with a long counter answer stays inside the window (the screen
 * no longer widens and squashes to the right), and the greyed "Offer a trial" button says why when clicked.
 */
@Tag("slow")
class Sheet1888aLayoutTest extends ScreenHarness {

    private static final LocalDateTime OCT_1888 = LocalDateTime.of(1888, 10, 4, 12, 0);

    @Test
    void aLongCounterAnswerNeverWidensTheApproach() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Player own = null;
        for (Player p : mine.getPlayers()) {
            if (own == null && p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
            }
        }
        assertNotNull(own);
        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        Approach a = new Approach(rival.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1888, OCT_1888.plusDays(10));
        a.setId(save.getIdAllocator().nextId());
        save.getApproaches().add(a);
        String help = LanguageModLoader.getValue("negotiation_help_counter");
        SigningForm.ANSWERS.put(a.getId(), LanguageModLoader.format("poach_counter_result_voted_down",
                "999 pounds 99 shillings 99 pence") + " " + help + " " + help);
        try {
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    VisTable row = SigningForm.approachActions(save, a, OCT_1888, () -> { });
                    place(stage, size, row);
                    String where = where("approach with a long answer", size);
                    assertNotNull(row.findActor(SigningForm.APPROACH_ANSWER), where);
                    assertFits(stage, row, where);
                    assertTrue(row.getPrefWidth() <= stage.getWidth(), where + ": wants " + row.getPrefWidth());
                } finally {
                    stage.dispose();
                }
            }
        } finally {
            SigningForm.ANSWERS.remove(a.getId());
            save.getApproaches().remove(a);
        }
    }

    @Test
    void theGreyTrialButtonSaysWhyWhenClicked() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Club other = save.getAllClubs().stream()
                .filter(c -> !c.getId().equals(mine.getId()) && !c.getPlayers().isEmpty()).findFirst().get();
        Player man = other.getPlayers().get(0);
        LocalDateTime farFuture = LocalDateTime.of(2100, 1, 1, 12, 0); // no friendly booked after it
        Stage stage = stage();
        try {
            VisTable cell = TrialControl.build(save, mine, man, farFuture, () -> { });
            place(stage, SIZES[0], cell);
            TextButton button = buttonLabelled(cell, LanguageModLoader.getValue("trial_button"));
            assertNotNull(button, "the trial button");
            assertTrue(button.isDisabled(), "no friendly: greyed");
            ClickListener click = null;
            for (EventListener l : button.getListeners()) {
                if (l instanceof ClickListener) {
                    click = (ClickListener) l;
                }
            }
            assertNotNull(click, "a click handler that explains the grey");
            click.clicked(null, 0, 0);
            assertTrue(UiDialogs.isOpenOn(stage), "the reason opens");
        } finally {
            UiDialogs.closeOpen();
            stage.dispose();
        }
    }
}

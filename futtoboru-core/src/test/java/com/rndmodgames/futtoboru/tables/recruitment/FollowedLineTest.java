package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.player.Cards;

/**
 * RG-17: the "Followed since <year>" line (and the schoolmaster note) of the Candidates detail card, headless at 1280x720
 * and 960x540: it shows for a man our club followed as a boy, never for another man or club, and fits the card.
 */
class FollowedLineTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        return c;
    }

    private static Candidate followed(Club by, boolean letter) {
        Candidate c = new Candidate();
        c.setFollowedBy(new ArrayList<>(List.of(by.getId())));
        c.setFollowedSince(1891);
        if (letter) {
            c.setBonusClub(by.getId());
            c.setSchoolmasterBonus(0.1);
        }
        return c;
    }

    @Test
    void theLineReadsFollowedSinceTheYearAndOnlyForTheClubThatFollowed() {
        Club ours = club(1L);
        Club other = club(2L);
        Candidate c = followed(ours, false);
        assertEquals("Followed since 1891", FollowedLine.text(c, ours));
        assertNull(FollowedLine.text(c, other));
        assertNull(FollowedLine.text(new Candidate(), ours), "a man nobody followed has no line");
        VisTable none = new VisTable();
        FollowedLine.add(none, c, other, 300f);
        assertTrue(none.getChildren().isEmpty(), "nothing added for a club that did not follow him");
    }

    @Test
    void theCardLinesFitAtBothWindowSizes() {
        Club ours = club(1L);
        for (boolean letter : new boolean[] { false, true }) {
            for (float[] size : WINDOWS) {
                Stage stage = stage();
                try {
                    VisTable card = Cards.card();
                    FollowedLine.add(card, followed(ours, letter), ours, 240f);
                    place(stage, size, card);
                    String where = where("followed line" + (letter ? " + letter" : ""), size);
                    Label line = card.findActor(FollowedLine.LINE);
                    assertNotNull(line, where + ": the line");
                    assertEquals("Followed since 1891", line.getText().toString(), where);
                    assertFalse(line.getText().toString().startsWith("rg17"), where + ": a bundle key");
                    Label note = card.findActor(FollowedLine.LETTER);
                    assertEquals(letter, note != null, where + ": the letter note only after a letter");
                    if (note != null) {
                        assertFalse(note.getText().toString().startsWith("rg17"), where + ": a bundle key");
                    }
                    assertFits(stage, card, where);
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}

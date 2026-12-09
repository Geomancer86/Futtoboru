package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.committee.CommitteeSelection;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * MGR-06: the eve-of-match choice on the Match Preview. The committee's change is named with its why line, with
 * "Stand firm on ..." and "Accept the committee's eleven"; standing firm keeps the man, costs the confidence shown and
 * the panel then says so; accepting removes the buttons. The panel fits at 960x540 and 1280x720.
 */
@Tag("slow")
class CommitteeSelectionPanelLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 960, 540, 1 }, { 1280, 720, 1 } };
    private static final LocalDateTime DAY = LocalDateTime.of(1888, 11, 3, 15, 0);

    private SaveGame save;
    private Club mine;
    private RandomSource root;
    private Match match;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        save.setGameDate(DAY.minusDays(1));
        root = application.random();
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(5);
        committee.setSecretarySince(DAY.minusDays(90));
        mine.setCommittee(committee);
        // the weakest fit man off the sheet named in place 1: the committee clearly prefers another man
        TeamSheet sheet = TeamSheets.bestSuggestion(mine);
        Player weakest = TeamSheets.available(mine).stream().filter(p -> !sheet.isSelected(p.getId()))
                .min(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, sheet.position(1)))).orElseThrow();
        sheet.setPlayerId(1, weakest.getId());
        mine.setTeamSheet(sheet);
        for (long id = 2000; id < 2200 && match == null; id++) {
            Match m = new Match();
            m.setId(id);
            m.setHomeClubId(mine.getId());
            m.setAwayClubId(-1L);
            m.setMatchDateTime(DAY);
            if (!CommitteeSelectionPanel.lines(save, m, mine, root).isEmpty()) {
                match = m;
            }
        }
        assertNotNull(match, "an uneasy committee changes the sheet on some match");
    }

    @Test
    void theChoiceNamesWhyAndFits() {
        List<CommitteeSelectionPanel.Line> lines = CommitteeSelectionPanel.lines(save, match, mine, root);
        for (CommitteeSelectionPanel.Line l : lines) {
            assertTrue(!l.why().isBlank() && !l.why().contains("committee_"), l.why());
        }
        for (float[] size : FIT_SIZES) {
            Stage stage = stage();
            try {
                VisTable panel = CommitteeSelectionPanel.card(save, match, mine, root, false, null, null);
                assertNotNull(panel);
                place(stage, size, panel);
                assertFits(stage, panel, where("committee selection", size));
                String text = text(panel);
                assertTrue(text.contains("Stand firm on " + lines.get(0).outName()), text);
                assertTrue(text.contains("Accept the committee's eleven"), text);
                assertEveryButtonListens(panel, where("committee selection", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void standingFirmKeepsTheManAndTheChoiceIsGone() {
        CommitteeSelectionPanel.Line first = CommitteeSelectionPanel.lines(save, match, mine, root).get(0);
        int before = mine.getCommittee().getConfidence();
        int[] rebuilt = { 0 };
        Stage stage = stage();
        try {
            VisTable panel = CommitteeSelectionPanel.card(save, match, mine, root, false, null, () -> rebuilt[0]++);
            place(stage, FIT_SIZES[0], panel);
            TextButton firm = buttonLabelled(panel, "Stand firm on " + first.outName());
            assertNotNull(firm);
            press(firm);
            assertEquals(1, rebuilt[0], "the screen rebuilds");
            assertEquals(first.outPlayerId(), CommitteeSelection.stoodFirm(match, true));
            assertTrue(mine.getCommittee().getConfidence() < before, "it cost confidence");
            VisTable after = CommitteeSelectionPanel.card(save, match, mine, root, false, null, null);
            assertNotNull(after);
            place(stage, FIT_SIZES[0], after);
            assertFits(stage, after, where("stood firm", FIT_SIZES[0]));
            String text = text(after);
            assertTrue(text.contains("You stood firm on " + first.outName()), text);
            assertNull(buttonLabelled(after, "Accept the committee's eleven"), "the choice is made");
            for (CommitteeSelectionPanel.Line l : CommitteeSelectionPanel.lines(save, match, mine, root)) {
                assertFalse(first.outPlayerId().equals(l.outPlayerId()), "no change on the man he stood firm on");
            }
        } finally {
            stage.dispose();
        }
    }

    @Test
    void acceptingRemovesTheButtons() {
        int before = mine.getCommittee().getConfidence();
        boolean[] accepted = { false };
        Stage stage = stage();
        try {
            VisTable panel = CommitteeSelectionPanel.card(save, match, mine, root, false, () -> accepted[0] = true,
                    null);
            place(stage, FIT_SIZES[1], panel);
            press(buttonLabelled(panel, "Accept the committee's eleven"));
            assertTrue(accepted[0]);
            VisTable after = CommitteeSelectionPanel.card(save, match, mine, root, true, null, null);
            place(stage, FIT_SIZES[1], after);
            assertTrue(text(after).contains("You accept the committee's changes."), text(after));
            assertNull(buttonLabelled(after, "Accept the committee's eleven"));
            assertEquals(before, mine.getCommittee().getConfidence(), "accepting costs nothing");
        } finally {
            stage.dispose();
        }
    }
}

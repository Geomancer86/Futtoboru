package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-04 (D46): the Committee screen speaks as its body's kind (a members' committee, a board of directors, a
 * comision directiva): title, confidence row and word, members heading and the chairman's role, headless at 1280x720
 * and 960x540. The v0.6.1 save keeps no kind (an older save): it reads as the 1888 English default. Fits, no error.
 */
@Tag("slow")
class CommitteeKindLayoutTest extends SaveScreenHarness {

    private static final int[][] KIND_SIZES = { { 1280, 720 }, { 960, 540 } };

    @Test
    void eachKindHasItsOwnWordsAtEverySize() {
        Club mine = game.getCurrentClub();
        assertEquals(CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.kindOf(game, mine), "an older save: the default");
        int confidence = mine.getCommittee().getConfidence();
        for (String kind : new String[] { CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.BOARD,
                CommitteeBodies.COMISION_DIRECTIVA }) {
            mine.getCommittee().setKind(kind);
            for (int[] size : KIND_SIZES) {
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                open(GameScreenId.COMMITTEE);
                String where = kind + " at " + size[0] + "x" + size[1];
                String shown = text(stage().getRoot());
                assertTrue(shown.contains(LanguageModLoader.format(CommitteeBodies.titleKey(kind), mine.getName())),
                        where + ": the title");
                assertTrue(shown.contains(LanguageModLoader.getValue(CommitteeBodies.confidenceLabelKey(kind))),
                        where + ": the confidence row");
                assertTrue(shown.contains(LanguageModLoader.getValue(CommitteeBodies.confidenceKey(kind, confidence))),
                        where + ": the confidence word");
                assertTrue(shown.contains(LanguageModLoader.getValue(CommitteeBodies.membersKey(kind))),
                        where + ": the members heading");
                assertTrue(shown.contains(LanguageModLoader.getValue(
                        CommitteeBodies.roleKey(kind, CommitteeMember.PRESIDENT))), where + ": the chairman");
                assertFalse(shown.contains("board_") || shown.contains("comision_"), where + ": no raw key");
                if (!CommitteeBodies.MEMBERS_COMMITTEE.equals(kind)) {
                    assertFalse(shown.contains(LanguageModLoader.format("committee_title", mine.getName())),
                            where + ": not the committee's title");
                }
                assertSound("committee as " + where);
            }
        }
    }
}

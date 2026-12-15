package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.squad.BenchSlots;

/**
 * SUB-02, headless: the Match Preview lists a bench under each eleven only when the match's rules name substitutes
 * (none in 1888; a test-only era override shows them). Our own side's slot is a picker of keepers only under the
 * keeper-only rule, the other side's a name, and the screen still fits the window.
 */
@Tag("slow")
class PreviewBenchLayoutTest extends SaveScreenHarness {

    @Test
    void theBenchShowsOnlyUnderAnEraWithSubstitutes() {
        try {
            openScreen(1280, 720);
            Club club = game.getCurrentClub();
            Match next = toMatchDay(club);
            showPreview(next);
            assertNull(find(BenchSlots.TABLE_NAME), "no bench in 1888");

            EraTestOverride.substitutes(1, "GOALKEEPER_INJURY", "1888-09-09");
            showPreview(next);
            List<Actor> tables = named(BenchSlots.TABLE_NAME);
            assertEquals(2, tables.size(), "a bench under each eleven");
            List<Actor> slots = named(BenchSlots.BOX_NAME + 0);
            VisSelectBox<?> mine = null;
            for (Actor a : slots) {
                if (a instanceof VisSelectBox) {
                    mine = (VisSelectBox<?>) a;
                }
            }
            assertNotNull(mine, "our own slot is a picker");
            assertTrue(mine.getItems().size > 0, "a keeper to name");
            for (Long id : TeamSheets.standing(club).getBench()) {
                assertEquals(Position.GOALKEEPER, TeamSheets.squadById(club).get(id).getPosition(),
                        "only a keeper is named");
            }
            Vector2 low = mine.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(low.x >= 0 && low.x + mine.getWidth() <= stage().getWidth() + EPS, "inside the window");
            // GP-04: the trainer's advice sits under our own bench only
            assertEquals(1, named(com.rndmodgames.futtoboru.tables.squad.BenchAdviceLine.TABLE_NAME).size(),
                    "the trainer's bench advice, ours only");
            assertFits("preview with a bench");
            noErrors("preview with a bench");
        } finally {
            EraTestOverride.clear();
        }
    }

    private void showPreview(Match next) {
        screen.menuManager.openMenuEntry(GameScreenId.HOME);
        screen.menuManager.showMatchPreview(next);
        frame();
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the preview");
    }

    private List<Actor> named(String name) {
        List<Actor> out = new ArrayList<>();
        collect(stage().getRoot(), name, out);
        return out;
    }

    private static void collect(Actor a, String name, List<Actor> out) {
        if (name.equals(a.getName())) {
            out.add(a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, name, out);
            }
        }
    }

    private Match toMatchDay(Club club) {
        Match next = club.getScheduledMatches().stream()
                .filter(m -> m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElse(null);
        assertNotNull(next, "a match to come");
        game.setGameDate(next.getMatchDateTime().toLocalDate().atTime(8, 0));
        return next;
    }
}

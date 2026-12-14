package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionSetup;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;

/**
 * TAC66AI-01, headless: the other side's card of a 1965 match carries the AI's setup (steps with stars, a why line),
 * the same one the preview's sheet holds (so the same as kick-off's pick), at 1920x1080 and 2560x1440, nothing clipped.
 */
@Tag("slow")
class OppositionSetupLayoutTest extends SaveScreenHarness {

    private static final LocalDate DAY_1965 = LocalDate.of(1965, 9, 4);

    @Test
    void theOtherSidesCardShowsTheAiSetupAtBothSizes() {
        for (int[] size : new int[][] { { 1920, 1080 }, { 2560, 1440 } }) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            Club club = game.getCurrentClub();
            Match next = club.getScheduledMatches().stream()
                    .filter(m -> m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                    .min(Comparator.comparing(Match::getMatchDateTime)).orElse(null);
            assertNotNull(next, "a match to come");
            boolean home = club.getId().equals(next.getHomeClubId());
            Club other = game.getClubById(home ? next.getAwayClubId() : next.getHomeClubId());
            next.setMatchDateTime(DAY_1965.atTime(15, 0));
            game.setGameDate(DAY_1965.atTime(8, 0));
            screen.menuManager.openMenuEntry(GameScreenId.HOME);
            screen.menuManager.showMatchPreview(next);
            frame();
            // the card is built from the sheet the preview shows: the setup is read off that sheet
            TeamSheet shown = TeamSheets.preview(next, other, !home, game, application.random());
            OppositionSetup.Setup expected = OppositionSetup.of(shown, other, DAY_1965,
                    id -> other.getPlayers().stream().filter(p -> id.equals(p.getId())).findFirst().orElse(null));
            assertFalse(expected.isEmpty(), where + ": a modern sheet has a setup");
            assertNotNull(expected.why(), where + ": and a why line");

            press(find(MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.OTHER_SIDE.name()));
            frame();
            Actor card = find(MatchPreviewScreenTable.OPPOSITION_NAME);
            assertNotNull(card, where + ": the card");
            Actor block = ((Group) card).findActor(MatchPreviewScreenTable.SETUP_NAME);
            assertNotNull(block, where + ": the setup block");
            List<String> texts = new ArrayList<>();
            List<Actor> all = new ArrayList<>();
            collect(block, all);
            int stars = 0;
            for (Actor a : all) {
                if (a instanceof Label l) {
                    texts.add(l.getText().toString());
                }
                stars += a instanceof StarRating ? 1 : 0;
            }
            for (String t : expected.texts()) {
                assertTrue(texts.contains(t) || texts.stream().anyMatch(x -> x.equals(t)), where + ": shows '" + t + "' in " + texts);
            }
            assertEquals(expected.lines().stream().filter(l -> l.stars() != null).count(), stars, where + ": stars");
            assertTrue(texts.stream().noneMatch(t -> t.matches(".*\\b(opp|tac)_[a-z_]+.*")), where + ": no raw keys " + texts);
            assertFits(where + " other side");
            noErrors(where);
        }
    }

    private static void collect(Actor a, List<Actor> out) {
        out.add(a);
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                collect(c, out);
            }
        }
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.SquadRow;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC65-13, headless: the Match Preview and its hub for a 1965 match (our 4-2-4 against their 4-3-3) at 1280x720,
 * 1920x1080 and 2560x1440 (960x540 is no longer a target; 1280x720 is the no-clip smoke size): the shapes read in their era words, the places in the 1965 words (a wing-half is "Midfield", a striker, a
 * centre-half), the hub's orders card offers the 1965 shapes, nothing is clipped and the preview fits its panel. The
 * 1888 preview still reads its old figures and words (2-3-5, half back, centre forward).
 */
@Tag("slow")
class Preview1965LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } };
    private static final LocalDate DAY_1965 = LocalDate.of(1965, 9, 4);

    @Test
    void shapeWordsKeepTheOldFiguresAndNameTheNewShapes() {
        for (TeamShape s : TeamShape.values()) {
            if (!s.modern()) {
                assertEquals(s.label(), MatchHub.shapeWord(s), "an old shape keeps its figures");
            }
        }
        assertEquals("4-2-4", MatchHub.shapeWord(TeamShape.FOUR_TWO_FOUR));
        assertEquals("4-3-3", MatchHub.shapeWord(TeamShape.FOUR_THREE_THREE));
        assertEquals("4-4-2", MatchHub.shapeWord(TeamShape.FOUR_FOUR_TWO));
        assertTrue(MatchHub.shapeWord(TeamShape.CATENACCIO).startsWith("Catenaccio"),
                MatchHub.shapeWord(TeamShape.CATENACCIO));
        assertEquals("", MatchHub.shapeWord(null));
    }

    @Test
    void aFourTwoFourAgainstAFourThreeThreeOf1965FitsAndReadsInTheEraWords() {
        // REV65-01b: the elevens show the era's short place (the full word is on the tooltip)
        String defMid = LanguageModLoader.getValue("position_abbr_place_dm");
        String centreMid = LanguageModLoader.getValue("position_abbr_place_cm");
        String wingHalf = LanguageModLoader.getValue("position_abbr_wing_half");
        String striker = LanguageModLoader.getValue("position_abbr_place_st");
        String centreBack = LanguageModLoader.getValue("position_abbr_place_cb");
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            Club club = game.getCurrentClub();
            Match next = nextMatch(club);
            Club other = game.getClubById(club.getId().equals(next.getHomeClubId()) ? next.getAwayClubId()
                    : next.getHomeClubId());
            assertNotNull(other, "the other side");
            boolean home = club.getId().equals(next.getHomeClubId());
            TeamSheet mine = TeamSelector.pick(club.getId(), TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION,
                    TeamSheets.available(club), null);
            TeamSheet theirs = TeamSelector.pick(other.getId(), TeamShape.FOUR_THREE_THREE, ClubStyle.COMBINATION,
                    TeamSheets.available(other), null);
            club.setTeamSheet(mine); // our standing sheet (not frozen: the orders card opens)
            if (home) {
                next.setAwaySheet(theirs);
            } else {
                next.setHomeSheet(theirs);
            }
            next.setMatchDateTime(DAY_1965.atTime(15, 0));
            game.setGameDate(DAY_1965.atTime(8, 0));
            showPreview(next);

            List<String> texts = texts(preview());
            assertTrue(texts.stream().anyMatch(t -> t.equals(club.getName() + "  4-2-4")), where + ": our 4-2-4");
            assertTrue(texts.stream().anyMatch(t -> t.equals(other.getName() + "  4-3-3")), where + ": their 4-3-3");
            assertEquals(5, count(texts, defMid) + count(texts, centreMid),
                    where + ": two wing-halves of ours, three of theirs read as midfield places");
            assertEquals(0, count(texts, wingHalf), where + ": no Wing-Half in 1965");
            assertEquals(3, count(texts, striker), where + ": two strikers of ours, one of theirs");
            assertEquals(4, count(texts, centreBack), where + ": two centre-halves a side");
            assertFits(where + " preview");
            assertNoClippedLabels(where + " preview");

            // the hub's orders card: the shape box names the 1965 shapes in their words
            press(find(MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.CAPTAIN_ORDERS.name()));
            frame();
            VisSelectBox<?> shapeBox = find(MatchPreviewScreenTable.ORDERS_SHAPE_NAME);
            assertNotNull(shapeBox, where + ": the orders card's shape box");
            assertEquals(TeamShape.FOUR_TWO_FOUR, shapeBox.getSelected());
            assertTrue(List.of(shapeBox.getItems().toArray()).contains(TeamShape.FOUR_THREE_THREE),
                    where + ": 1965 offers the 4-3-3");
            assertFits(where + " orders card");
            assertNoClippedLabels(where + " orders card");

            // the other side's card: their places in the 1965 words
            press(find(MatchPreviewScreenTable.HUB_STEP_NAME + MatchHub.Step.OTHER_SIDE.name()));
            frame();
            Actor card = find(MatchPreviewScreenTable.OPPOSITION_NAME);
            assertNotNull(card, where + ": the other side's card");
            List<String> cardTexts = texts(card);
            assertEquals(3, count(cardTexts, defMid) + count(cardTexts, centreMid), where + ": their three in midfield");
            assertTrue(cardTexts.stream().anyMatch(t -> t.contains("4-3-3")), where + ": their shape named");
            assertFits(where + " other side");
            assertNoClippedLabels(where + " other side");
            noErrors(where);
        }
    }

    @Test
    void theCatenaccioIsNamedInItsWordAndFits() {
        openScreen(1280, 720);
        Club club = game.getCurrentClub();
        Match next = nextMatch(club);
        Club other = game.getClubById(club.getId().equals(next.getHomeClubId()) ? next.getAwayClubId()
                : next.getHomeClubId());
        boolean home = club.getId().equals(next.getHomeClubId());
        TeamSheet theirs = TeamSelector.pick(other.getId(), TeamShape.CATENACCIO, ClubStyle.COMBINATION,
                TeamSheets.available(other), null);
        if (home) {
            next.setAwaySheet(theirs);
        } else {
            next.setHomeSheet(theirs);
        }
        next.setMatchDateTime(DAY_1965.atTime(15, 0));
        game.setGameDate(DAY_1965.atTime(8, 0));
        showPreview(next);
        List<String> texts = texts(preview());
        String word = MatchHub.shapeWord(TeamShape.CATENACCIO);
        assertTrue(texts.stream().anyMatch(t -> t.equals(other.getName() + "  " + word)), "their " + word);
        // the libero is an Italian place (modern-libero set): an English side's sweeper reads as a centre-back in 1965
        assertEquals(0, count(texts, LanguageModLoader.getValue("position_abbr_place_sw")), "no libero in England");
        assertEquals(3, count(texts, LanguageModLoader.getValue("position_abbr_place_cb")), "the sweeper as a centre-back");
        assertFits("catenaccio preview");
        assertNoClippedLabels("catenaccio preview");
        noErrors("catenaccio preview");
    }

    @Test
    void theOld1888PreviewReadsAsBefore() {
        openScreen(1280, 720);
        Club club = game.getCurrentClub();
        Match next = nextMatch(club);
        game.setGameDate(next.getMatchDateTime().toLocalDate().atTime(8, 0));
        showPreview(next);
        TeamSheet sheet = TeamSheets.preview(next, club, club.getId().equals(next.getHomeClubId()), game,
                application.random());
        assertFalse(sheet.getShape().modern(), "an 1888 shape");
        List<String> texts = texts(preview());
        assertTrue(texts.contains(club.getName() + "  " + sheet.getShape().label()), "the old figures: " + texts);
        Set<String> oldWords = new HashSet<>();
        Set<String> newWords = new HashSet<>();
        for (Position p : Position.values()) {
            if (!p.isV2()) {
                oldWords.add(LanguageModLoader.getValue("position_abbr_" + p.name().toLowerCase(java.util.Locale.ROOT)));
            }
        }
        for (String key : new String[] { "gk", "rb", "cb", "lb", "sw", "dm", "cm", "am", "rw", "lw", "st" }) {
            newWords.add(LanguageModLoader.getValue("position_abbr_place_" + key));
        }
        newWords.removeAll(oldWords); // GK, RW, LW read the same in both eras
        int places = 0;
        for (String t : texts) {
            places += oldWords.contains(t) ? 1 : 0;
            assertFalse(newWords.contains(t), "no 1965 word in 1888: " + t);
        }
        assertEquals(2 * TeamShape.SLOTS, places, "both elevens in the old short words");
        assertFits("1888 preview");
        assertNoClippedLabels("1888 preview");
        noErrors("1888 preview");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void showPreview(Match next) {
        screen.menuManager.openMenuEntry(GameScreenId.HOME);
        screen.menuManager.showMatchPreview(next);
        frame();
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the preview");
    }

    private Actor preview() {
        List<Actor> found = new ArrayList<>();
        collect(stage().getRoot(), found);
        for (Actor a : found) {
            if (a instanceof MatchPreviewScreenTable && a.isVisible()) {
                return a;
            }
        }
        throw new AssertionError("no preview table on the stage");
    }

    /** a label that does not wrap gets its whole text's width (WrapLabel wraps; a plain label must not be cut) */
    private void assertNoClippedLabels(String where) {
        List<Actor> all = new ArrayList<>();
        collect(preview(), all);
        List<String> clipped = new ArrayList<>();
        for (Actor a : all) {
            if (a instanceof Label l && visibleChain(l) && l.getWidth() > 0 && !l.getText().toString().isBlank()) {
                // the board's squad list cuts a long name with an ellipsis by design (whole name on the row's tooltip)
                if (!l.getWrap() && l.getWidth() + EPS < l.getPrefWidth() && !(l.getParent() instanceof SquadRow)) {
                    clipped.add("'" + l.getText() + "' " + Math.round(l.getWidth()) + " of " + Math.round(l.getPrefWidth()));
                }
                float left = l.localToStageCoordinates(new Vector2(0, 0)).x;
                float right = l.localToStageCoordinates(new Vector2(l.getWidth(), 0)).x;
                if (left < -EPS || right > stage().getWidth() + EPS) {
                    clipped.add("'" + l.getText() + "' spans " + Math.round(left) + ".." + Math.round(right));
                }
            }
        }
        assertTrue(clipped.isEmpty(), where + ": clipped labels: " + clipped);
    }

    private static boolean visibleChain(Actor a) {
        for (Actor at = a; at != null; at = at.getParent()) {
            if (!at.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static List<String> texts(Actor root) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        List<String> out = new ArrayList<>();
        for (Actor a : all) {
            if (a instanceof Label l && visibleChain(l)) {
                out.add(l.getText().toString());
            }
        }
        return out;
    }

    private static int count(List<String> texts, String word) {
        return (int) texts.stream().filter(word::equals).count();
    }

    private static void collect(Actor a, List<Actor> out) {
        out.add(a);
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }

    private Match nextMatch(Club club) {
        Match next = club.getScheduledMatches().stream()
                .filter(m -> m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElse(null);
        assertNotNull(next, "a match to come");
        return next;
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.GameOptions.FollowMode;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.WrapLabel;

/**
 * QOL-PREVIEW / QOL-DASH (playtest 5 Dec): on the match day the three ways to follow the match (Result only, Minute by
 * minute, Watch) are on screen without scrolling at the default window, at 2x and at a borderless full-HD window; and
 * the shared fixture row ({@link CompetitionUi#fixtureRow}) centres its dash with an even gap to both club names.
 */
@Tag("slow")
class PreviewFollowLayoutTest extends SaveScreenHarness {

    /** width, height, UI scale setting (0 = auto) */
    private static final float[][] WINDOWS = { { 1280, 720, 0f }, { 2560, 1440, 2f }, { 1920, 1080, 0f } };

    @Test
    void followChoicesAreAboveTheFold() {
        try {
            for (float[] w : WINDOWS) {
                UiScale.setSetting(w[2]);
                openScreen((int) w[0], (int) w[1]);
                Match next = toMatchDay(game.getCurrentClub());
                screen.menuManager.openMenuEntry(GameScreenId.HOME);
                screen.menuManager.showMatchPreview(next);
                frame();
                assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the hub");
                String where = (int) w[0] + "x" + (int) w[1] + " scale " + w[2];
                float top = stage().getHeight();
                Actor block = find(MatchPreviewScreenTable.FOLLOW_BLOCK_NAME);
                assertNotNull(block, where + ": the follow block");
                for (FollowMode mode : FollowMode.values()) {
                    assertNotNull(find(MatchPreviewScreenTable.FOLLOW_NAME + mode.name()), where + ": the hub offers " + mode);
                }
                // SUB-INSTANT-STOP: an 1888 day has no substitutes, so the "ask me at 60 and 75" box is not offered
                assertNull(find(MatchPreviewScreenTable.ASK_STOPS_NAME), where + ": no stops box in 1888");
                for (String name : new String[] { MatchPreviewScreenTable.FOLLOW_BLOCK_NAME,
                        MatchPreviewScreenTable.FOLLOW_NAME + FollowMode.RESULT.name(),
                        MatchPreviewScreenTable.FOLLOW_NAME + FollowMode.TICKER.name(),
                        MatchPreviewScreenTable.FOLLOW_NAME + FollowMode.WATCH.name() }) {
                    Actor b = find(name);
                    String mode = name;
                    Vector2 low = b.localToStageCoordinates(new Vector2(0, 0));
                    Vector2 high = b.localToStageCoordinates(new Vector2(b.getWidth(), b.getHeight()));
                    assertTrue(low.y >= 0 && high.y <= top + EPS, where + ": " + mode + " on screen without scrolling, y "
                            + low.y + ".." + high.y + " of " + top);
                    assertTrue(low.x >= 0 && high.x <= stage().getWidth() + EPS, where + ": " + mode + " inside the window");
                }
                assertFits(where);
            }
        } finally {
            UiScale.setSetting(UiScale.AUTO);
        }
    }

    @Test
    void fixtureRowCentresTheDash() {
        openScreen(1280, 720);
        VisTable row = new VisTable();
        Label home = new WrapLabel("Wolverhampton Wanderers");
        Label dash = CompetitionUi.dim("–");
        Label away = new WrapLabel("Everton");
        CompetitionUi.fixtureRow(row, home, dash, away, 260f, 0f);
        row.pack();
        row.validate();
        assertEquals(Align.center, dash.getLabelAlign(), "the dash is centred in its cell");
        // home right-aligned: its text ends at the cell's right edge; away left-aligned: its text starts at the cell's left
        float homeEnd = home.getX() + home.getWidth();
        assertEquals(Align.right, home.getLabelAlign() & Align.right, "home right-aligned");
        assertEquals(Align.left, away.getLabelAlign() & Align.left, "away left-aligned");
        float dashWidth = dash.getGlyphLayout().width;
        float dashStart = dash.getX() + (dash.getWidth() - dashWidth) / 2f;
        float before = dashStart - homeEnd;
        float after = away.getX() - (dashStart + dashWidth);
        assertTrue(before > 0 && after > 0, "a gap on both sides: " + before + " / " + after);
        assertEquals(before, after, 1f, "the dash sits midway between the names");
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

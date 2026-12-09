package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.EuropeHistoryCard;

/**
 * GP-12 (D46), headless at 1280x720 and 960x540: in the winter of 1965-66 the Competitions screen carries the Europe
 * history card (the club's record line and the past finals, newest first) and it fits the window.
 */
@Tag("slow")
class CompetitionsEuropeHistoryLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES = { { 1280, 720 }, { 960, 540 } };

    @Test
    void theEuropeHistoryCardShowsPastFinalsAndFitsTheWindow() {
        game.setGameDate(LocalDateTime.of(1966, 1, 15, 9, 0));
        for (int[] size : SIZES) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.COMPETITIONS);
            Actor card = find(EuropeHistoryCard.NAME);
            assertNotNull(card, "the Europe history card" + at);
            assertNotNull(find(EuropeHistoryCard.RECORD_NAME), "the club's record line" + at);
            Actor first = find(EuropeHistoryCard.ROW_PREFIX + 0);
            assertNotNull(first, "the newest final" + at);
            assertTrue(text(stage().getRoot()).contains("1964-65"), "the 1964-65 final is listed" + at);
            Vector2 p = card.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(p.x >= -EPS && p.x + card.getWidth() <= size[0] + EPS, "inside the window width" + at);
            assertSound("Competitions, Europe history" + at);
        }
    }
}

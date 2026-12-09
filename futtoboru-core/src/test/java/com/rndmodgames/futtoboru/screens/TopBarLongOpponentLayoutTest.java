package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;

/**
 * FIX-ARG-MATCHDAY: the Argentine season tour stood still on 15 April 1893: the next-fixture fact "v Buenos Aires
 * English High School (A)" made the bar too wide at 1280x720, Match Preview went into the "..." menu, and the bar showed
 * neither Match Preview, Match Result nor Continue. A long opponent name now ends in "..." on the bar and both match-day
 * actions stay on it.
 */
@org.junit.jupiter.api.Tag("slow")
class TopBarLongOpponentLayoutTest extends SaveScreenHarness {

    @Test
    void matchPreviewStaysOnTheBarWithALongOpponentName() {
        openScreen(1280, 720);
        for (int i = 0; i < 60 && engine().getNextGameAction() != 2; i++) {
            engine().continueGame();
        }
        assertEquals(2, engine().getNextGameAction(), "a match day");
        for (Match m : game.getCurrentClub().getScheduledMatches()) {
            if (!Boolean.TRUE.equals(m.getIsPlayed())) {
                Long other = game.getCurrentClub().getId().equals(m.getHomeClubId()) ? m.getAwayClubId()
                        : m.getHomeClubId();
                Club c = game.getClubById(other);
                c.setName("Buenos Aires English High School");
                break;
            }
        }
        MainGameMenuTable bar = (MainGameMenuTable) screen.windowParts()[1];
        bar.setMainContainerButton();
        screen.menuManager.updateDynamicComponents();
        for (int k = 0; k < 30; k++) {
            screen.render(0.1f);
        }
        frame();
        String fixture = bar.fixtureLine().getText().toString();
        assertTrue(fixture.contains("Buenos Aires English...") && (fixture.endsWith("(A)") || fixture.endsWith("(H)")),
                fixture);
        assertNotNull(button("play_match_and_continue"), "Play match and continue on the bar");
        assertNotNull(button("match_preview"), "Match Preview on the bar, not in the overflow: " + fixture);
        noErrors("long opponent");
    }
}

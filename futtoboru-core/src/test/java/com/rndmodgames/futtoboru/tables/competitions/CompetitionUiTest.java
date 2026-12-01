package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;
import com.rndmodgames.futtoboru.ui.shell.ThemeTokens;

/** U-20 lane C: the W/D/L form chips read on every front-end theme (headless: no GL). */
class CompetitionUiTest {

    private static final List<String> THEMES = List.of("pavilion", "broadsheet", "ledger");
    private static final List<String> STATES = List.of("state.positive", "state.negative", "state.warning");

    @Test
    void theChipLetterReadsOnItsWashInEveryTheme() {
        for (String id : THEMES) {
            ShellTheme theme = ShellTheme.byId(id);
            Color panel = ThemeTokens.panelOf(theme);
            Map<String, Color> tokens = ThemeTokens.of(theme);
            for (String state : STATES) {
                Color[] c = CompetitionUi.chipColors(tokens.get(state), panel);
                float contrast = ThemeTokens.contrast(c[2], c[0]);
                assertTrue(contrast >= ThemeTokens.MIN_CONTRAST, id + " " + state + ": " + contrast);
                // the wash is a tint of the panel, not the full state colour
                assertNotEquals(tokens.get(state), c[0], id + " " + state);
            }
        }
    }

    @Test
    void aColourTooCloseToItsGroundIsPushedApart() {
        Color grey = new Color(0.5f, 0.5f, 0.5f, 1f);
        Color[] dark = CompetitionUi.chipColors(grey, new Color(0.45f, 0.45f, 0.45f, 1f));
        assertTrue(ThemeTokens.contrast(dark[2], dark[0]) >= ThemeTokens.MIN_CONTRAST);
        Color[] light = CompetitionUi.chipColors(new Color(0.9f, 0.9f, 0.85f, 1f), new Color(0.95f, 0.93f, 0.88f, 1f));
        assertTrue(ThemeTokens.contrast(light[2], light[0]) >= ThemeTokens.MIN_CONTRAST);
    }

    @Test
    void aTieWithAWinnerNamesIt() {
        com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setHomeGoals(1);
        m.setAwayGoals(3);
        assertTrue(Long.valueOf(2L).equals(CupDetailScreenTable.winnerId(m)));
        m.setAwayGoals(1);
        assertTrue(CupDetailScreenTable.winnerId(m) == null); // a draw is replayed
    }
}

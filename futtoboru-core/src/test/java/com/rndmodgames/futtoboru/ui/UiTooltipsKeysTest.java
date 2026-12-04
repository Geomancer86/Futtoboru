package com.rndmodgames.futtoboru.ui;

import java.io.IOException;

import org.junit.jupiter.api.Test;

/** U-09: the tooltip keys built at run time (not visible to the source scan in LanguageBundleKeysTest) exist. */
class UiTooltipsKeysTest {

    @Test
    void leagueColumnLabelsAndTooltipsExist() throws IOException {
        for (String[] column : UiTooltips.LEAGUE_COLUMNS) {
            LanguageBundleKeysTest.assertKeyInAllBundles(column[0]);
            if (column[1] != null) {
                LanguageBundleKeysTest.assertKeyInAllBundles(column[1]);
            }
        }
    }

    @Test
    void squadAttributeTooltipsExist() throws IOException {
        for (String column : UiTooltips.SQUAD_ATTRIBUTE_COLUMNS) {
            LanguageBundleKeysTest.assertKeyInAllBundles("tip_attr_" + column);
        }
    }

    @Test
    void historyTableTooltipsExist() throws IOException {
        for (String key : new String[] { "tip_pos", "tip_played", "tip_won", "tip_drawn", "tip_lost", "tip_goals_for",
                "tip_goals_against", "tip_points" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
    }
    /** UX-03: the tips whose keys are built at run time (not seen by the source scan). */
    @Test
    void uxTooltipKeysBuiltAtRunTimeExist() throws IOException {
        for (String key : com.rndmodgames.futtoboru.tables.finances.FinancesScreenTable.TIPPED_LABELS) {
            LanguageBundleKeysTest.assertKeyInAllBundles("tip_ux_" + key);
        }
        for (com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Action action : com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Action.values()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("tip_ux_" + action.key());
        }
        for (String id : new String[] { "resume", "skip", "settings", "speed1", "speed2", "speed4", "names", "back" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles("tip_ux_watch_pausemenu_" + id);
        }
        for (String talk : new String[] { "praise", "demand_more", "calm", "rouse", "none" }) {
            LanguageBundleKeysTest.assertKeyInAllBundles("tip_ux_watch_talk_" + talk);
        }
    }
}

package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.Relegation;
import com.rndmodgames.localization.LanguageModLoader;

/** ARG-RULES: the rollover letter of a drop under the averages system says descenso, not "relegated". */
class PyramidMoveWordTests extends BaseTest {

    @Test
    void anAveragesDropUsesTheArgentineWords() {
        assertEquals("move_pyr_down_avg_title", PyramidRollCall.moveKey(false, Relegation.AVERAGES, "title"));
        assertEquals("move_pyr_down_title", PyramidRollCall.moveKey(false, Relegation.PLACES, "title"));
        assertEquals("move_pyr_up_text", PyramidRollCall.moveKey(true, Relegation.AVERAGES, "text"));
        String title = LanguageModLoader.format("move_pyr_down_avg_title", "Quilmes", "1959");
        assertTrue(title.contains("descenso") && !title.contains("relegated"), title);
    }
}

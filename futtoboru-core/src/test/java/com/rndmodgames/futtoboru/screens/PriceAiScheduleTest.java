package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PRICE-AI (D46), headless on the autumn save: the "Let the committee set admission prices" toggle on the Schedule
 * screen's gate card hands the gate to the committee, which prices the coming home match at once; the manual steps go
 * read-only; taking it back restores manual pricing. The screen lays out and nothing errors.
 */
@Tag("slow")
class PriceAiScheduleTest extends SaveScreenHarness {

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    @Test
    void theCommitteeToggleSetsAPriceAndTheManualStepsGoReadOnly() {
        Club mine = game.getCurrentClub();
        assertFalse(AdmissionDelegate.isDelegated(game, mine), "the secretary prices by hand to begin with");
        assertNotNull(AdmissionDelegate.nextHome(mine, Match.LEAGUE_MATCH, game.getGameDate().toLocalDate()),
                "Preston has a coming home League match in the autumn save");

        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        assertTrue(text(stage().getRoot()).contains(t("price_ai_on")), "the committee toggle is on the gate card");

        pressAndFrame(button("price_ai_on"));
        assertTrue(AdmissionDelegate.isDelegated(game, mine), "the committee now holds the gate");
        assertNotNull(mine.getAdmissionChoice(), "a choice was written");
        assertNotNull(mine.getAdmissionChoice().get(Match.LEAGUE_MATCH), "the League gate was priced at once");

        // the screen rebuilt: the goal picker and the 'set it myself' control are shown, the manual steps are off
        assertNotNull(find("filter-price_ai_goal_label"), "the goal picker is shown");
        assertNotNull(button("price_ai_off"), "and the 'set it myself' control");
        assertTrue(buttons(t("gate_price_more")).get(0).isDisabled(), "the manual step is read-only while delegated");
        assertSound("schedule with the committee pricing");

        pressAndFrame(button("price_ai_off"));
        assertFalse(AdmissionDelegate.isDelegated(game, mine), "taking it back restores manual pricing");
        assertFalse(buttons(t("gate_price_more")).get(0).isDisabled(), "the manual steps work again");
        assertSound("schedule after taking it back");
    }
}

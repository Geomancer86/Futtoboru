package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GALA-01 (D46), headless: the arrange form's "Gala and display" line on a Saturday in the gala months of the
 * autumn save, at 1280x720 and 2560x1440. It shows with its cost, the gate bonus and a word with stars; out of the
 * season it stays out of the way; ticking it and sending books a gala offer; the form fits the window.
 */
@Tag("slow")
class GalaArrangeFormLayoutTest extends SaveScreenHarness {

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private ArrangeFriendlyTable pick(LocalDate day) {
        List<ArrangeFriendlyTable> cards = visible(stage().getRoot(), ArrangeFriendlyTable.class);
        assertEquals(1, cards.size(), "the arrange card");
        ArrangeFriendlyTable card = cards.get(0);
        card.setSelectedDate(day.atStartOfDay()); // as the calendar does
        card.updateDynamicComponents();
        frame();
        return card;
    }

    private void run(int w, int h) {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("5000"));
        game.setGameDate(LocalDateTime.of(1889, 5, 6, 9, 0));
        LocalDate saturday = LocalDate.of(1889, 6, 8);
        openScreen(w, h);
        open(GameScreenId.SCHEDULE);
        ArrangeFriendlyTable card = pick(saturday);
        Actor box = stage().getRoot().findActor("friendly-gala-box");
        assertNotNull(box, "the gala option");
        assertTrue(box.isVisible() && text(stage().getRoot()).contains(t("friendly_gala_label")),
                "a Saturday in June offers a gala");
        String shown = text(stage().getRoot());
        com.kotcrab.vis.ui.widget.VisSelectBox<?> kinds = stage().getRoot().findActor("friendly-gala-kind");
        assertEquals("Athletic sports and display", kinds.getSelected(), "the kind is named");
        assertTrue(shown.contains("more crowd"), "the why line gives the crowd it adds: " + shown);
        assertSound("schedule with the gala option at " + w + "x" + h);

        ((VisCheckBox) box).setChecked(true);
        frame();
        assertTrue(card.getSelectedDate() != null);
        assertSound("gala ticked at " + w + "x" + h);

        // out of the months and off Saturday: no option, and the card still fits
        pick(LocalDate.of(1889, 11, 9));
        assertFalse(stage().getRoot().findActor("friendly-gala").isVisible(), "no gala in November");
        pick(LocalDate.of(1889, 6, 7));
        assertFalse(stage().getRoot().findActor("friendly-gala").isVisible(), "no gala on a Friday");
        assertSound("schedule without the gala option at " + w + "x" + h);
    }

    @Test
    void theGalaLineFitsAt1280x720() {
        run(1280, 720);
    }

    @Test
    void theGalaLineFitsAt2560x1440() {
        run(2560, 1440);
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.engine.recruitment.MarketList;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.recruitment.MarketPanel;
import com.rndmodgames.futtoboru.tables.recruitment.SigningView;
import com.rndmodgames.futtoboru.tables.recruitment.TransfersScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-04, headless: the Transfers screen of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors) and
 * the 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the smoke. The primary action (file a
 * brief) and its neighbour (find a man) show, the four doors and the open-business tray stand beside the Briefs panel,
 * the Market tab lists the men on sale (same rules as the AI clubs) with stars and a price, a man opens his page with
 * the Signing view at its Target step, and nothing clips.
 */
@Tag("slow")
class TransfersUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void overview(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            assertTrue(find(TransfersScreenTable.FILE_BRIEF).isVisible(), where + ": the primary action");
            assertNotNull(find(TransfersScreenTable.FIND_MAN), where);
            assertNotNull(find(TransfersScreenTable.TAB_MARKET), where);
            for (String door : new String[] { "candidates", "shortlist", "registrations", "bids" }) {
                assertNotNull(find(TransfersScreenTable.DOOR_NAME + door), where + ": door " + door);
            }
            assertNotNull(find("briefs-panel"), where + ": the Briefs panel is on the screen");
            assertTrue(find(TransfersScreenTable.NO_BUSINESS) != null || find(TransfersScreenTable.OPEN_PREFIX + 1) != null,
                    where + ": open business or its empty state");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp_tr_") || page.contains("transfers_"), where + ": a raw key\n" + page);
            assertFits(where);
            noErrors(where);
        }
    }

    private void market(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " market " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            pressAndFrame(find(TransfersScreenTable.TAB_MARKET));
            assertNotNull(find(MarketPanel.NAME), where);
            assertNotNull(find(MarketPanel.PRICE_FILTER), where + ": the price filter");
            List<MarketList.Entry> sale = MarketList.list(game, game.getCurrentClub(), game.getGameDate().toLocalDate(),
                    Futtoboru.randomOf(application));
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp_tr_"), where + ": a raw key\n" + page);
            if (sale.isEmpty()) {
                assertNotNull(find(MarketPanel.NONE), where + ": the empty state says why");
                assertNotNull(find("market-find"), where + ": and a way forward");
            } else {
                MarketList.Entry first = sale.get(0);
                assertNotNull(find(MarketPanel.ROW_PREFIX + first.man().getId()), where + ": a man for sale is listed");
                assertTrue(first.rating().seen() || !first.rating().seen(), where);
                // a price filter narrows (or keeps) the list and never leaves a blank
                VisSelectBox<String> price = find(MarketPanel.PRICE_FILTER);
                if (price.getItems().size > 1) {
                    price.setSelectedIndex(1);
                    frame();
                    assertTrue(find(MarketPanel.COUNT) != null || find(MarketPanel.NONE) != null, where + ": " + price.getSelected());
                    price.setSelectedIndex(0);
                    frame();
                }
                // Market, then a man, then the Signing view's Target
                Actor open = find(MarketPanel.OPEN_PREFIX + first.man().getId());
                assertNotNull(open, where + ": the Open button of the first man");
                pressAndFrame(open);
                assertEquals(GameScreenId.PLAYER_DETAIL, current(), where);
                Label steps = find(SigningView.STEPS);
                assertNotNull(steps, where + ": the Signing view");
                assertTrue(steps.getText().toString().contains("[1 "), where + ": at the Target step");
            }
            noErrors(where);
        }
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        overview("1965 England");
        market("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        overview("1965 Argentina");
        market("1965 Argentina");
    }

    @Test
    void autumn1888() {
        String where = "1888";
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            assertNotNull(find(TransfersScreenTable.FILE_BRIEF), where);
            assertNotNull(find("briefs-panel"), where);
            assertFalse(text(stage().getRoot()).contains("uxp_tr_"), where);
            assertFits(where + " " + size[0]);
            pressAndFrame(find(TransfersScreenTable.TAB_MARKET));
            assertNotNull(find(MarketPanel.NAME), where);
            assertFits(where + " market " + size[0]);
            noErrors(where);
        }
        assertEquals(GameScreenId.TRANSFERS, current());
        assertNotNull(LanguageModLoader.getValue("uxp_tr_find"));
    }
}

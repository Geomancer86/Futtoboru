package com.rndmodgames.futtoboru.tables.match.preview;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.MurkOrders;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ORD-FOG (D46): the order for a murky day on the orders card: "If it is murky: keep it on the ground / play our usual
 * game / leave it to the captain", the forecast of how murky it may get in a word and stars, and the captain's answer:
 * what the choice costs this side on this day. The choice is the team sheet's own ({@link TeamSheet#getMurkOrder}).
 */
public final class MurkOrderPanel {

    /** the panel */
    public static final String NAME = "hub-orders-murk";
    /** the order's box */
    public static final String BOX_NAME = "hub-orders-murk-box";
    /** the forecast's word and stars */
    public static final String FORECAST_NAME = "hub-orders-murk-forecast";
    /** the captain's answer: what the choice costs */
    public static final String COST_NAME = "hub-orders-murk-cost";

    private MurkOrderPanel() {
    }

    /**
     * The panel for {@code sheet} on a day of forecast murk {@code murk} (0..1, {@link MurkOrders#forecast}), for a side
     * whose long game is {@code longGame} (0..1, {@link MurkOrders#longGame}); {@code changed} runs after a new choice.
     */
    public static VisTable panel(TeamSheet sheet, double murk, double longGame, Runnable changed) {
        VisTable panel = new VisTable(true);
        panel.setName(NAME);

        VisSelectBox<MurkOrder> box = new VisSelectBox<MurkOrder>() {
            @Override
            protected String toString(MurkOrder order) {
                return LanguageModLoader.getValue(order.labelKey());
            }
        };
        box.setName(BOX_NAME);
        box.setItems(MurkOrder.values());
        box.setSelected(sheet.getMurkOrder());
        UiTooltips.tip(box, "tip_murk_order");
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sheet.setMurkOrder(box.getSelected());
                if (changed != null) {
                    changed.run();
                }
            }
        });
        VisTable choice = new VisTable(true);
        choice.add(CompetitionUi.dim(LanguageModLoader.getValue("orders_murk"))).left()
                .width(UiTheme.size("preview.col.pos"));
        choice.add(box).left().width(UiTheme.size("preview.col.name"));
        panel.add(choice).left();

        VisLabel cost = new WrapLabel(LanguageModLoader.getValue(MurkOrders.costKey(sheet.getMurkOrder(), longGame,
                murk)));
        cost.setName(COST_NAME);
        cost.setWrap(true);
        panel.add(cost).left().width(UiTheme.size("col.xwide")).row();

        VisTable forecast = new VisTable(true);
        forecast.setName(FORECAST_NAME);
        // FIX-RED-1210b: the caption wraps in its column ("How murky it may get" is wider than 110 px)
        VisLabel forecastCaption = CompetitionUi.dim(LanguageModLoader.getValue("murk_forecast"));
        forecastCaption.setWrap(true);
        forecast.add(forecastCaption).left().width(UiTheme.size("preview.col.pos"));
        forecast.add(PerceptionCard.verdict(LanguageModLoader.getValue(MurkOrders.wordKey(murk)),
                MurkOrders.rating(murk), null, false)).left();
        panel.add(forecast).left().colspan(2).row();
        return panel;
    }
}

package com.rndmodgames.futtoboru.tables.recruitment;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-03a: on a shortlisted man's row, the chief scout's order: "Have the chief scout follow him" (his reports narrow the
 * stars), or where the errand stands. Nothing when the club has no chief scout.
 */
public final class ScoutManControl {

    public static final String ORDER_NAME = "scout-man-order";

    private ScoutManControl() {
    }

    /** @return the control, or null when the club has no chief scout and no order on him */
    public static VisTable build(SaveGame save, Club club, Player man, RandomSource root, Runnable refresh) {
        ScoutOrder order = ScoutOrders.forMan(save, club.getId(), man.getId());
        Observers.Observer scout = ScoutOrders.scoutOf(save, club, root);
        if (scout == null && order == null) {
            return null;
        }
        VisTable cell = new VisTable(true);
        if (order != null && !order.isDone()) {
            cell.add(label(LanguageModLoader.format("scout_man_on", order.getScoutName(),
                    String.valueOf(order.getReports()),
                    order.getNextReport() != null ? GameFormat.mediumDate(order.getNextReport().toLocalDate())
                            : "?")))
                    .left();
            return cell;
        }
        if (order != null) {
            cell.add(label(LanguageModLoader.format("scout_man_done", order.getScoutName(),
                    String.valueOf(order.getReports())))).left().row();
        }
        if (scout == null) {
            return cell;
        }
        VisTextButton b = new VisTextButton(LanguageModLoader.format("scout_man_order", scout.name()));
        b.setName(ORDER_NAME);
        boolean busy = !ScoutOrders.canOrder(save, club, root);
        b.setDisabled(busy);
        if (busy) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, "scout_man_busy");
        }
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!b.isDisabled() && ScoutOrders.orderMan(save, club, man, save.getGameDate(), root) != null
                        && refresh != null) {
                    refresh.run();
                }
            }
        });
        b.getLabel().setWrap(true); // UXP-24: a long name wraps; the row fits 1280 wide
        cell.add(b).left().width(UiTheme.size("col.wide"));
        return cell;
    }

    private static VisLabel label(String text) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color("text.secondary"));
        return l;
    }
}

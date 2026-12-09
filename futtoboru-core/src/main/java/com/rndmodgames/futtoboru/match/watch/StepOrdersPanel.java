package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-14: the modern book's team instructions on the watch dock ({@link StepMenu}): one row per setting, its words
 * and a pick of its steps showing the one in force. Picking another step gives it to {@code give} (a STEP order on the
 * match's logged command path: it takes hold from the next tick, so the pick shows it at once). Each pick's tooltip
 * says what every step does. Refreshing never gives an order.
 */
final class StepOrdersPanel extends VisTable {

    private final List<StepMenu.Row> rows;
    private final List<VisSelectBox<String>> picks = new ArrayList<>();
    private final List<VisLabel> labels = new ArrayList<>();
    private final VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_orders_steps"));
    private boolean refreshing;

    StepOrdersPanel(List<StepMenu.Row> rows, String ink, String inkSoft, IntConsumer give) {
        super(true);
        this.rows = List.copyOf(rows);
        title.setColor(UiTheme.color(ink));
        UiTooltips.tip(title, "watch_orders_steps_tip");
        add(title).colspan(2).growX().left().row();
        for (StepMenu.Row row : this.rows) {
            VisLabel label = new WrapLabel(row.label());
            label.setColor(UiTheme.color(inkSoft));
            VisSelectBox<String> pick = new VisSelectBox<>();
            String[] items = new String[row.choices().size()];
            StringBuilder why = new StringBuilder();
            for (int i = 0; i < items.length; i++) {
                StepMenu.Choice c = row.choices().get(i);
                items[i] = c.label();
                if (why.length() > 0) {
                    why.append("\n");
                }
                why.append(c.label()).append(": ").append(c.does());
            }
            pick.setItems(items);
            pick.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    int at = pick.getSelectedIndex();
                    if (!refreshing && at >= 0) {
                        give.accept(row.choices().get(at).code());
                    }
                }
            });
            UiTooltips.tipText(pick, why.toString());
            MatchWatchView.fit(add(label)).growX().uniformX().left();
            MatchWatchView.fit(add(pick)).growX().uniformX().row();
            labels.add(label);
            picks.add(pick);
        }
    }

    /** The picks as the match has the side's steps now: those ordered in play, else the sheet's tactic. */
    void refresh(Map<String, Integer> ordered, Tactic sheetTactic, boolean disabled) {
        refreshing = true;
        try {
            for (int i = 0; i < rows.size(); i++) {
                StepMenu.Row row = rows.get(i);
                int at = row.indexOf(StepMenu.inForce(row, ordered, sheetTactic));
                VisSelectBox<String> pick = picks.get(i);
                if (at >= 0 && pick.getSelectedIndex() != at) {
                    pick.setSelectedIndex(at);
                }
                pick.setDisabled(disabled);
            }
        } finally {
            refreshing = false;
        }
    }

    List<StepMenu.Row> rows() {
        return rows;
    }

    List<VisSelectBox<String>> picks() {
        return picks;
    }

    List<VisLabel> labels() {
        return labels;
    }

    VisLabel title() {
        return title;
    }
}

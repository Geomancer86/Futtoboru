package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ER66-09 (Q-ER66-5): the secretary picks who takes the kicks of a shoot-out, and in what order, before a cup tie the
 * era may settle from the penalty mark. It opens on the side's order (the trainer's list unless one was chosen); the
 * arrows move a man up or down, the trainer's list puts the advice back, Done gives the order. The eleven only.
 */
public final class ShootoutTakersDialog extends VisDialog {

    /** actor names the tests find the parts by (a row's arrows: the prefix and the row's index) */
    public static final String ROW = "shootout-row-";
    public static final String UP = "shootout-up-";
    public static final String DOWN = "shootout-down-";
    public static final String RESET = "shootout-reset";
    public static final String DONE = "shootout-done";
    public static final String LIST = "shootout-list";

    private final List<Player> order;
    private final List<Player> trainer;
    private final Function<Player, String> name;
    private final VisTable rows = new VisTable(true);
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisScrollPane> scrollCell;

    /**
     * @param current the side's order now (the chosen one, else the trainer's list)
     * @param trainer the trainer's list (the reset)
     * @param name    a man's name as the screen shows it
     * @param onDone  given the order (player ids) on Done
     */
    public ShootoutTakersDialog(List<Player> current, List<Player> trainer, Function<Player, String> name,
            Consumer<List<Long>> onDone) {
        super(LanguageModLoader.getValue("er66_09_takers_title"));
        this.order = new ArrayList<>(current);
        this.trainer = List.copyOf(trainer);
        this.name = name;
        setModal(true);
        setMovable(false);

        VisTable body = new VisTable(true);
        body.add(new WrapLabel(LanguageModLoader.getValue("er66_09_takers_hint")))
                .width(UiTheme.size("text.wrap.narrow")).left().row();
        rows.top().left();
        VisScrollPane scroll = new VisScrollPane(rows);
        scroll.setName(LIST);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        scrollCell = body.add(scroll).left().growX();
        body.row();
        rebuild();
        getContentTable().add(body).pad(UiTheme.space("md"));

        VisTextButton reset = new VisTextButton(LanguageModLoader.getValue("er66_09_takers_reset"));
        reset.setName(RESET);
        reset.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                order.clear();
                order.addAll(ShootoutTakersDialog.this.trainer);
                rebuild();
            }
        });
        VisTextButton done = new VisTextButton(LanguageModLoader.getValue("er66_09_takers_done"),
                UiTheme.style("button.primary"));
        done.setName(DONE);
        done.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                close();
                onDone.accept(ids());
            }
        });
        getButtonsTable().add(reset).padRight(UiTheme.space("sm"));
        getButtonsTable().add(done);
        getButtonsTable().pad(UiTheme.space("sm"));
        UiDialogs.closeOnEscape(this, this::close);
        pack();
    }

    /** The list scrolls within about half the stage's height, so the dialog fits a 960x540 window. */
    @Override
    public VisDialog show(com.badlogic.gdx.scenes.scene2d.Stage stage) {
        scrollCell.height(Math.min(rows.getPrefHeight(), stage.getHeight() * 0.5f));
        pack();
        return (VisDialog) super.show(stage);
    }

    /** The order now, as player ids. */
    public List<Long> ids() {
        List<Long> out = new ArrayList<>();
        for (Player p : order) {
            out.add(p.getId());
        }
        return out;
    }

    /** Moves the man at {@code i} one place ({@code by} -1 up, +1 down); nothing at an end. */
    void move(int i, int by) {
        int j = i + by;
        if (i < 0 || j < 0 || i >= order.size() || j >= order.size()) {
            return;
        }
        Collections.swap(order, i, j);
        rebuild();
    }

    private void rebuild() {
        rows.clearChildren();
        for (int i = 0; i < order.size(); i++) {
            final int at = i;
            VisLabel label = new VisLabel(LanguageModLoader.format("er66_09_takers_row", i + 1, name.apply(order.get(i))));
            label.setName(ROW + i);
            if (i < com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.KICKS) {
                label.setColor(UiTheme.color("text.heading")); // the five who kick before sudden death
            }
            VisTextButton up = new VisTextButton(LanguageModLoader.getValue("er66_09_takers_up"));
            up.setName(UP + i);
            up.setDisabled(i == 0);
            up.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    move(at, -1);
                }
            });
            VisTextButton down = new VisTextButton(LanguageModLoader.getValue("er66_09_takers_down"));
            down.setName(DOWN + i);
            down.setDisabled(i == order.size() - 1);
            down.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    move(at, 1);
                }
            });
            rows.add(label).left().growX().minWidth(WrapLabel.narrowest());
            rows.add(up).right();
            rows.add(down).right().row();
        }
    }
}

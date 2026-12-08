package com.rndmodgames.futtoboru.tables.main;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-06: the manager's "This week" card: a line per thing that needs him, each with a button to its screen. */
public final class ManagerWeekCard extends VisTable {

    public static final String NAME = "manager-week-card";

    /** @param open called with the screen a line's button names */
    public ManagerWeekCard(List<ManagerWeek.Line> lines, Consumer<GameScreenId> open) {
        setName(NAME);
        pad(UiTheme.space("md"));
        top().left();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("gp06_title"));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().growX();
        row();
        addSeparator();
        if (lines.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("gp06_nothing"));
            none.setColor(UiTheme.color("text.muted"));
            add(none).left().growX();
            row();
            return;
        }
        VisTable rows = new VisTable();
        rows.defaults().left().padBottom(UiTheme.space("xxs"));
        for (ManagerWeek.Line line : lines) {
            VisLabel what = new WrapLabel(line.text());
            what.setWrap(true);
            what.setColor(UiTheme.color(line.urgent() ? "state.warning" : "text.primary"));
            rows.add(what).growX().left();
            String label = "staff".equals(line.kind()) ? "staff_hire_button" : "gp06_open";
            VisTextButton go = new VisTextButton(LanguageModLoader.getValue(label));
            go.setName(NAME + "-" + line.kind());
            go.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    open.accept(line.screen());
                }
            });
            rows.add(go).right().padLeft(UiTheme.space("sm"));
            rows.row();
        }
        add(rows).growX().left();
        row();
    }
}

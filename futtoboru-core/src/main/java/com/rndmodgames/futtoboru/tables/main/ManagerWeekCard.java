package com.rndmodgames.futtoboru.tables.main;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.inbox.WhoRuns;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-06: the manager's "This week" card: a line per thing that needs him, each with a button to its screen. */
public final class ManagerWeekCard extends VisTable {

    public static final String NAME = "manager-week-card";

    /** @param open called with the screen a line's button names */
    public ManagerWeekCard(List<ManagerWeek.Line> lines, Consumer<GameScreenId> open) {
        this(lines, List.of(), false, open, null, null);
    }

    /**
     * WHO-RUNS: also the lines of who runs training, the sheet and the tactic (each with "Take it back"), and, until
     * answered, the one question "who runs training?" (asked once).
     *
     * @param takeBack called with a who-runs line when its button is pressed
     * @param answer   called with true when the manager picks his trainer, false when he picks himself
     */
    public ManagerWeekCard(List<ManagerWeek.Line> lines, List<WhoRuns.Line> who, boolean ask,
            Consumer<GameScreenId> open, Consumer<WhoRuns.Line> takeBack, Consumer<Boolean> answer) {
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
            if (who.isEmpty() && !ask) {
                add(none).left().growX();
                row();
            }
        }
        if (!lines.isEmpty()) {
            addLines(lines, open);
        }
        if (ask) {
            addAsk(answer);
        }
        if (!who.isEmpty()) {
            addWho(who, takeBack);
        }
    }

    private void addLines(List<ManagerWeek.Line> lines, Consumer<GameScreenId> open) {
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

    private static String askLabel(boolean trainer) {
        if (trainer) {
            return LanguageModLoader.getValue("whoruns_ask_trainer");
        }
        return LanguageModLoader.getValue("whoruns_ask_me");
    }

    private void addAsk(Consumer<Boolean> answer) {
        VisTable box = new VisTable();
        VisLabel q = new WrapLabel(LanguageModLoader.getValue("whoruns_ask"));
        q.setColor(UiTheme.color("state.warning"));
        box.add(q).left().growX().colspan(2);
        box.row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("whoruns_ask_why"));
        why.setColor(UiTheme.color("text.muted"));
        box.add(why).left().growX().colspan(2).padBottom(UiTheme.space("xs"));
        box.row();
        for (boolean trainer : new boolean[] { true, false }) {
            VisTextButton b = new VisTextButton(askLabel(trainer));
            b.setName(NAME + "-ask-" + (trainer ? "trainer" : "me"));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (answer != null) {
                        answer.accept(trainer);
                    }
                }
            });
            box.add(b).left().padRight(UiTheme.space("sm"));
        }
        box.row();
        add(box).growX().left().padTop(UiTheme.space("sm"));
        row();
    }

    private void addWho(List<WhoRuns.Line> who, Consumer<WhoRuns.Line> takeBack) {
        VisLabel head = new WrapLabel(LanguageModLoader.getValue("whoruns_title"));
        head.setColor(UiTheme.color("text.heading"));
        add(head).left().growX().padTop(UiTheme.space("sm"));
        row();
        VisTable rows = new VisTable();
        rows.defaults().left().padBottom(UiTheme.space("xxs"));
        for (WhoRuns.Line line : who) {
            VisTable text = new VisTable();
            VisLabel what = new WrapLabel(line.text());
            what.setColor(UiTheme.color("text.primary"));
            text.add(what).growX().left();
            text.row();
            VisLabel why = new WrapLabel(line.why());
            why.setColor(UiTheme.color("text.muted"));
            text.add(why).growX().left();
            rows.add(text).growX().left();
            VisTextButton go = new VisTextButton(LanguageModLoader.getValue("whoruns_take_back"));
            go.setName(NAME + "-who-" + line.kind());
            go.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (takeBack != null) {
                        takeBack.accept(line);
                    }
                }
            });
            rows.add(go).right().padLeft(UiTheme.space("sm"));
            rows.row();
        }
        add(rows).growX().left();
        row();
    }
}

package com.rndmodgames.futtoboru.tables.recruitment;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Column;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PT-C04s: the sort and filter state of one list (Candidates or Shortlist) and the widgets that change it: clickable
 * column headings and a filter bar (line, "the committee favours"). It only holds view state; the data work is
 * {@link CandidateListData}.
 */
final class ListControls {

    /** the line choices in the box, null = every line */
    private static final Position.Line[] LINES = { null, Position.Line.FORWARD, Position.Line.HALF,
            Position.Line.BACK, Position.Line.GOAL };
    private static final String[] LINE_KEYS = { "candidates_filter_all", "candidates_filter_forward",
            "candidates_filter_half", "candidates_filter_back", "candidates_filter_goal" };

    private Column column;
    private boolean descending;
    private Position.Line line;
    private boolean favouredOnly;

    ListControls(Column column) {
        setColumn(column);
    }

    Column column() {
        return column;
    }

    void setColumn(Column c) {
        column = c;
        descending = c != null && CandidateListData.defaultDescending(c);
    }

    CandidateListData.Filter filter() {
        return new CandidateListData.Filter(line, favouredOnly);
    }

    boolean sorts(Column c) {
        return c != null && c == column;
    }

    boolean descending() {
        return descending;
    }

    boolean filtering() {
        return line != null || favouredOnly;
    }

    /** A column heading: a click sorts by it, a second click reverses. A null column is a plain heading. */
    VisLabel heading(String key, Column c, Runnable refresh) {
        String arrow = sorts(c) ? (descending ? " v" : " ^") : "";
        VisLabel label = new VisLabel(LanguageModLoader.getValue(key) + arrow);
        if (c != null) {
            label.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (sorts(c)) {
                        descending = !descending;
                    } else {
                        setColumn(c);
                    }
                    refresh.run();
                }
            });
        }
        return label;
    }

    /** The filter bar: line box and the favoured check box. */
    VisTable filterBar(Runnable refresh) {
        VisTable bar = new VisTable(true);
        bar.add(new VisLabel(LanguageModLoader.getValue("candidates_filter_line"))).left();
        VisSelectBox<String> box = new VisSelectBox<>();
        Array<String> names = new Array<>();
        int selected = 0;
        for (int i = 0; i < LINES.length; i++) {
            names.add(LanguageModLoader.getValue(LINE_KEYS[i]));
            if (LINES[i] == line) {
                selected = i;
            }
        }
        box.setItems(names);
        box.setSelectedIndex(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = box.getSelectedIndex();
                if (i >= 0 && i < LINES.length && LINES[i] != line) {
                    line = LINES[i];
                    refresh.run();
                }
            }
        });
        bar.add(box).left();
        VisCheckBox favoured = new VisCheckBox(LanguageModLoader.getValue("candidates_filter_favoured"));
        favoured.setChecked(favouredOnly);
        favoured.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                favouredOnly = favoured.isChecked();
                refresh.run();
            }
        });
        bar.add(favoured).left().padLeft(UiTheme.space("lg"));
        return bar;
    }
}

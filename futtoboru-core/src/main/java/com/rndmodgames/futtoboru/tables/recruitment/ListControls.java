package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.function.Consumer;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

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
 * PT-C04s: the sort and filter state of one list and the widgets that change it: clickable column headings and a
 * filter bar (line, and for Candidates and Shortlist "the committee favours"). It only holds view state; the data
 * work is the list's own pure class ({@link CandidateListData}; QOL-04's {@code PlayersListData} for the squad).
 *
 * @param <C> the list's column type
 */
public final class ListControls<C> {

    /** the line choices in the box, null = every line */
    private static final Position.Line[] LINES = { null, Position.Line.FORWARD, Position.Line.HALF,
            Position.Line.BACK, Position.Line.GOAL, null };
    private static final String[] LINE_KEYS = { "candidates_filter_all", "candidates_filter_forward",
            "candidates_filter_half", "candidates_filter_back", "candidates_filter_goal",
            "candidates_filter_centre_half" };
    /** FIX-CB65: a choice that filters on one place instead of a line (the last box entry: the centre-halves) */
    private static final Position[] PLACES = { null, null, null, null, null, Position.CENTRE_HALF };

    private final Predicate<C> naturalDescending;
    private final boolean favouredBox;
    private C column;
    private boolean descending;
    private Position.Line line;
    private Position place;
    /** POS-c: one place of a modern set, null = every place */
    private String placeId;
    private boolean favouredOnly;

    /**
     * @param column            the starting sort column, null = the order given
     * @param naturalDescending true for a column whose first click sorts high to low
     * @param favouredBox       true to show "the committee favours" in the filter bar
     */
    public ListControls(C column, Predicate<C> naturalDescending, boolean favouredBox) {
        this.naturalDescending = naturalDescending;
        this.favouredBox = favouredBox;
        setColumn(column);
    }

    /** Candidates and Shortlist: their columns, with the favoured box. */
    static ListControls<Column> forCandidates(Column column) {
        return new ListControls<>(column, CandidateListData::defaultDescending, true);
    }

    public C column() {
        return column;
    }

    public void setColumn(C c) {
        column = c;
        descending = c != null && naturalDescending.test(c);
    }

    CandidateListData.Filter filter() {
        return new CandidateListData.Filter(line, favouredOnly, place, placeId);
    }

    /** @return the line filtered on, null = every line */
    public Position.Line line() {
        return line;
    }

    /** UXP-02: the modern place filtered on (its id), null = every place or an era with lines only */
    public String placeId() {
        return placeId;
    }

    /** UXP-02: clears every filter (the "show everyone" a list offers when its filter leaves nothing) */
    public void clearFilters() {
        line = null;
        place = null;
        placeId = null;
        favouredOnly = false;
    }

    public boolean sorts(C c) {
        return c != null && c == column;
    }

    public boolean descending() {
        return descending;
    }

    public boolean filtering() {
        return line != null || place != null || placeId != null || favouredOnly;
    }

    /** A column heading: a click sorts by it, a second click reverses. A null column is a plain heading. */
    public VisLabel heading(String key, C c, Runnable refresh) {
        String arrow = sorts(c) ? (descending ? " v" : " ^") : "";
        VisLabel label = new WrapLabel(LanguageModLoader.getValue(key) + arrow);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(label, com.rndmodgames.futtoboru.ui.UiTooltips.conventionTip(key));
        if (c != null) {
            label.setName("sort-" + c.toString().toLowerCase(java.util.Locale.ROOT)); // QOL-13: tests click it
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

    /**
     * POS-c: the places a list filters on in {@code country} on {@code day}: the day's modern set (GK, RB, CB...) in a
     * modern era, else none (the old line box holds).
     */
    public static java.util.List<com.rndmodgames.futtoboru.engine.positions.Place> placeChoices(
            java.time.LocalDate day, String country) {
        if (!com.rndmodgames.futtoboru.engine.positions.Places.modernAt(day, country)) {
            return java.util.List.of();
        }
        return com.rndmodgames.futtoboru.engine.positions.Places.placesAt(day, country);
    }

    /**
     * POS-c: the filter bar for a club's lists on {@code day}: in a modern era for {@code country} a place box (every
     * place, then each place of the day's set), else the line box of {@link #filterBar(Runnable)}.
     */
    public VisTable filterBar(Runnable refresh, java.time.LocalDate day, String country) {
        java.util.List<com.rndmodgames.futtoboru.engine.positions.Place> choices = placeChoices(day, country);
        if (choices.isEmpty()) {
            placeId = null;
            return filterBar(refresh);
        }
        line = null;
        place = null;
        VisTable bar = bar();
        java.util.List<String> names = new java.util.ArrayList<>();
        names.add(LanguageModLoader.getValue("candidates_filter_all"));
        int selected = 0;
        for (int i = 0; i < choices.size(); i++) {
            names.add(LanguageModLoader.getValue(choices.get(i).labelKey(day)));
            if (choices.get(i).id().equals(placeId)) {
                selected = i + 1;
            }
        }
        choice(bar, "candidates_filter_place", names, selected,
                i -> placeId = i == 0 ? null : choices.get(i - 1).id(), refresh);
        if (favouredBox) {
            check(bar, "candidates_filter_favoured", favouredOnly, on -> favouredOnly = on, refresh);
        }
        return bar;
    }

    /** The filter bar: line box and, when asked for, the favoured check box. */
    public VisTable filterBar(Runnable refresh) {
        VisTable bar = bar();
        java.util.List<String> names = new java.util.ArrayList<>();
        int selected = 0;
        for (int i = 0; i < LINES.length; i++) {
            names.add(LanguageModLoader.getValue(LINE_KEYS[i]));
            if (LINES[i] == line && PLACES[i] == place) {
                selected = i;
            }
        }
        choice(bar, "candidates_filter_line", names, selected, i -> {
            line = LINES[i];
            place = PLACES[i];
        }, refresh);
        if (favouredBox) {
            check(bar, "candidates_filter_favoured", favouredOnly, on -> favouredOnly = on, refresh);
        }
        return bar;
    }

    // ------------------------------------------------------------------ QOL-13: the shared filter row widgets

    /** An empty filter row: a list adds its {@link #choice} boxes and {@link #check} boxes to it. */
    public static VisTable bar() {
        return new VisTable(true);
    }

    /**
     * QOL-13: a labelled choice box on a filter row, named {@code "filter-" + labelKey} (headless tests pick by
     * index). A new pick calls {@code pick} with its index, then {@code refresh}.
     */
    public static VisSelectBox<String> choice(VisTable bar, String labelKey, java.util.List<String> names,
            int selected, IntConsumer pick, Runnable refresh) {
        bar.add(new WrapLabel(LanguageModLoader.getValue(labelKey))).left();
        VisSelectBox<String> box = new VisSelectBox<>();
        box.setName("filter-" + labelKey);
        Array<String> items = new Array<>();
        for (String n : names) {
            items.add(n);
        }
        box.setItems(items);
        box.setSelectedIndex(Math.max(0, Math.min(selected, names.size() - 1)));
        int[] current = { box.getSelectedIndex() };
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = box.getSelectedIndex();
                if (i >= 0 && i < names.size() && i != current[0]) {
                    current[0] = i;
                    pick.accept(i);
                    refresh.run();
                }
            }
        });
        bar.add(box).left().padRight(UiTheme.space("md"));
        return box;
    }

    /** QOL-13: a check box on a filter row, named {@code "filter-" + key}; a change calls {@code set}, then refresh. */
    public static VisCheckBox check(VisTable bar, String key, boolean checked, Consumer<Boolean> set,
            Runnable refresh) {
        VisCheckBox box = new VisCheckBox(LanguageModLoader.getValue(key));
        box.setName("filter-" + key);
        box.setChecked(checked);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                set.accept(box.isChecked());
                refresh.run();
            }
        });
        bar.add(box).left().padLeft(UiTheme.space("lg"));
        return box;
    }

    /** QOL-13: the words line a list shows when its filter leaves nothing (never a blank), named "filter-none". */
    public static VisLabel noneLine(String key) {
        VisLabel none = new WrapLabel(LanguageModLoader.getValue(key));
        none.setName("filter-none");
        none.setWrap(true);
        none.setColor(UiTheme.color("text.muted"));
        return none;
    }
}

package com.rndmodgames.futtoboru.tables.widgets;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UX-02: the reusable sort and text-filter state of one table of rows, for the {@code tables/**} screens without a
 * list of their own. A column is a label key and a comparator on the row's internal value (so a words+stars column
 * sorts by its hidden figure; the figure itself is never shown here, D46). A click on a heading sorts by it, a second
 * click reverses; the arrow marks the sorted column. The data work ({@link #view}) is pure; the widgets only call the
 * screen's {@code refresh}. The heading is named {@code sort-<id>} and the filter field {@code filter-text} so
 * headless tests can drive them. The text field belongs to the screen's fixed part: rebuild only the rows on refresh,
 * or the field loses focus.
 *
 * @param <R> the row type
 */
public final class SortableList<R> {

    /**
     * One sortable column.
     *
     * @param id         lower-case name, part of the heading's widget name
     * @param labelKey   bundle key of the heading
     * @param order      ascending order on the row's internal value
     * @param descending true when the first click sorts high to low
     */
    public record Column<R>(String id, String labelKey, Comparator<R> order, boolean descending) {
        public static <R> Column<R> of(String id, String labelKey, Comparator<R> order) {
            return new Column<>(id, labelKey, order, false);
        }

        public static <R> Column<R> high(String id, String labelKey, Comparator<R> order) {
            return new Column<>(id, labelKey, order, true);
        }
    }

    private final List<Column<R>> columns;
    private final Function<R, String> haystack;
    private Column<R> sorted;
    private boolean descending;
    private String filter = "";

    /**
     * @param columns  the sortable columns; the first sorts the opening view
     * @param haystack the words of a row the filter text is looked for in
     */
    public SortableList(List<Column<R>> columns, Function<R, String> haystack) {
        this.columns = List.copyOf(columns);
        this.haystack = haystack;
        select(this.columns.get(0));
    }

    private void select(Column<R> c) {
        sorted = c;
        descending = c.descending();
    }

    public String sortedId() {
        return sorted.id();
    }

    public boolean isDescending() {
        return descending;
    }

    public String filterText() {
        return filter;
    }

    public void setFilterText(String text) {
        filter = text == null ? "" : text.trim();
    }

    /** Click on a column: a new column sorts its natural way, the same column reverses. */
    public void click(String id) {
        for (Column<R> c : columns) {
            if (c.id().equals(id)) {
                if (c == sorted) {
                    descending = !descending;
                } else {
                    select(c);
                }
                return;
            }
        }
    }

    /** @return the rows that match the filter text, in the sort order (a new list, stable on ties) */
    public List<R> view(List<R> rows) {
        List<R> out = new ArrayList<>();
        String needle = filter.toLowerCase(Locale.ROOT);
        for (R r : rows) {
            if (needle.isEmpty() || haystack.apply(r).toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(r);
            }
        }
        Comparator<R> order = descending ? sorted.order().reversed() : sorted.order();
        out.sort(order);
        return out;
    }

    /** A clickable heading for the column with this id; the sorted one carries an arrow. */
    public VisLabel heading(String id, Runnable refresh) {
        Column<R> c = columns.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        String arrow = c == sorted ? (descending ? " v" : " ^") : "";
        VisLabel label = new WrapLabel(LanguageModLoader.getValue(c.labelKey()) + arrow);
        label.setName("sort-" + id);
        label.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                click(id);
                refresh.run();
            }
        });
        return label;
    }

    /** The small filter row: a label and a text field that calls {@code refresh} on every change. */
    public VisTable filterBar(Runnable refresh) {
        VisTable bar = new VisTable(true);
        bar.add(new WrapLabel(LanguageModLoader.getValue("list_filter_text"))).left();
        VisTextField field = new VisTextField(filter);
        field.setName("filter-text");
        field.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!filter.equals(field.getText().trim())) {
                    setFilterText(field.getText());
                    refresh.run();
                }
            }
        });
        bar.add(field).left().width(UiTheme.size("col.wide"));
        return bar;
    }
}

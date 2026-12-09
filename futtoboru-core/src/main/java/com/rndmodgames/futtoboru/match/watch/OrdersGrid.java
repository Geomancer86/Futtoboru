package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.OrderState;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECS-CMD: the half-time orders panel. Every order the era lets the manager give now, one cell each: the button (its
 * "why" on hover), and under it the judgement of the order for the score and the minute in words and stars (D46, none
 * for a style). The buttons read what is in force and what waits from the engine ({@link OrdersMarks}); a press goes to
 * {@code give}, which orders it on the match's logged command path.
 */
final class OrdersGrid extends VisTable {

    static final int COLUMNS = 3;

    private final List<OrderMenu.Choice> choices = new ArrayList<>();
    private final List<VisTextButton> buttons = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private final List<StarRating> stars = new ArrayList<>();
    private final List<VisLabel> words = new ArrayList<>();
    private final VisLabel note = new WrapLabel();
    private final boolean intervalOnly;

    /**
     * @param goalDiff the manager's side's goals less the other's
     * @param minute   the match minute on 90 (45 at the interval)
     */
    OrdersGrid(int goalDiff, double minute, boolean intervalOnly, boolean atBreak, String ink, String inkSoft,
            Consumer<OrderMenu.Choice> give) {
        this(goalDiff, minute, intervalOnly, atBreak, ink, inkSoft, give, Integer.MAX_VALUE, null, false);
    }

    /**
     * TAC65-05: as above, offering the 1958-70 shapes only from their season ({@link OrderMenu#shapeOffered});
     * TAC65-06: in {@code country} (a country data id, null unknown).
     */
    OrdersGrid(int goalDiff, double minute, boolean intervalOnly, boolean atBreak, String ink, String inkSoft,
            Consumer<OrderMenu.Choice> give, int season, String country, boolean anachronism) {
        this(goalDiff, minute, intervalOnly, atBreak, ink, inkSoft, give, season, country, anachronism, false);
    }

    /**
     * TAC66-14: as above; on the modern book ({@code modern}) the seven classic instructions are left out (the
     * dock's team instructions order its steps, {@link StepOrdersPanel}).
     */
    OrdersGrid(int goalDiff, double minute, boolean intervalOnly, boolean atBreak, String ink, String inkSoft,
            Consumer<OrderMenu.Choice> give, int season, String country, boolean anachronism, boolean modern) {
        super(true);
        this.intervalOnly = intervalOnly && !atBreak; // at the break a new shape waits only for the kick-off
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_orders_half"));
        title.setColor(UiTheme.color(ink));
        UiTooltips.tip(title, "watch_orders_half_tip");
        add(title).colspan(COLUMNS).left().row();
        MatchCommand.Kind last = null;
        int col = 0;
        for (OrderMenu.Choice c : OrderMenu.open(intervalOnly, atBreak, season, country, anachronism)) {
            if (modern && c.kind() == MatchCommand.Kind.INSTRUCTION) {
                continue; // TAC66-14: the modern book orders steps
            }
            if (last != null && c.kind() != last && col > 0) {
                row(); // each kind starts its own row
                col = 0;
            }
            last = c.kind();
            add(cell(c, goalDiff, minute, inkSoft, give)).growX().uniformX().top();
            if (++col == COLUMNS) {
                row();
                col = 0;
            }
        }
        if (col > 0) {
            row();
        }
        note.setWrap(true);
        note.setColor(UiTheme.color(inkSoft));
        add(note).colspan(COLUMNS).growX().width(UiTheme.size("ticker.w"));
    }

    private VisTable cell(OrderMenu.Choice c, int goalDiff, double minute, String inkSoft,
            Consumer<OrderMenu.Choice> give) {
        String label = OrderMenu.label(c);
        VisTextButton b = new VisTextButton(label, UiTheme.style("button.toggle"));
        b.setProgrammaticChangeEvents(false);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                give.accept(c);
            }
        });
        UiTooltips.tip(b, OrderAdvice.whyKey(c.kind(), c.arg()));
        int band = OrderAdvice.band(c.kind(), c.arg(), goalDiff, minute);
        StarRating rating = new StarRating(OrderAdvice.stars(band));
        String wordKey = OrderAdvice.wordKey(band);
        VisLabel word = new WrapLabel(wordKey == null ? "" : LanguageModLoader.getValue(wordKey));
        word.setColor(UiTheme.color(inkSoft));
        word.setFontScale(UiTheme.fontScale("small"));
        VisTable cell = new VisTable();
        cell.add(b).growX().colspan(2).row();
        cell.add(rating).left().padTop(UiTheme.space("xxs"));
        cell.add(word).left().padLeft(UiTheme.space("xs")).padTop(UiTheme.space("xxs")).expandX();
        choices.add(c);
        buttons.add(b);
        labels.add(label);
        stars.add(rating);
        words.add(word);
        return cell;
    }

    /** The buttons, the notes and their marks as the engine has the side's orders now. */
    void refresh(OrderState st) {
        for (int i = 0; i < buttons.size(); i++) {
            OrderMenu.Choice c = choices.get(i);
            OrdersMarks.Mark m = OrdersMarks.mark(st, c.kind(), c.arg());
            VisTextButton b = buttons.get(i);
            b.setChecked(m != OrdersMarks.Mark.OFF);
            b.setText(m == OrdersMarks.Mark.WAITING ? labels.get(i) + " ..." : labels.get(i));
        }
        note.setText(LanguageModLoader.getValue(OrdersMarks.noteKey(st, intervalOnly)));
    }

    List<OrderMenu.Choice> choices() {
        return choices;
    }

    List<VisTextButton> buttons() {
        return buttons;
    }

    List<StarRating> stars() {
        return stars;
    }

    List<VisLabel> words() {
        return words;
    }

    VisLabel note() {
        return note;
    }
}

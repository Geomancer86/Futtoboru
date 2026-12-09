package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.function.Supplier;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-05 (Tactics Core §6): the captain's book on a screen, on the tactic sheet and in the match hub's orders card.
 * The armband captain and how faithfully he carries the book out (words and stars, his delay on hover); the chasing
 * and holding plans picked from the club's library; the triggers in period words, each with a Remove; and a short list
 * to add one (a situation and an action). A note says when the season's laws let a change take hold. The book is the
 * standing team sheet's: a change is written at once ({@link TeamSheet#editCaptainsBook()}, which carries an old
 * standing order over) and {@code onChange} rebuilds the screen.
 */
public class CaptainsBookPanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tac-book", ADHERENCE = "tac-book-adherence", CHASING = "tac-book-chasing",
            HOLDING = "tac-book-holding", WHEN = "tac-book-when", THEN = "tac-book-then", ADD = "tac-book-add",
            REMOVE = "tac-book-remove-", LINE = "tac-book-line-", ERA = "tac-book-era";

    private static final String TAG = "CaptainsBookPanel";

    private final Club club;
    private final Supplier<TeamSheet> sheet;
    private final LocalDateTime today;
    private final Runnable onChange;
    private final TacticCatalogue catalogue = TacticCatalogue.loadDefault();

    /**
     * @param club     the club (its library and squad)
     * @param sheet    its standing team sheet (read at each build)
     * @param today    the game date (the season's laws), null: 1888-89
     * @param onChange called after each change (rebuild the screen); null: the panel rebuilds itself
     */
    public CaptainsBookPanel(Club club, Supplier<TeamSheet> sheet, LocalDateTime today, Runnable onChange) {
        super(true);
        this.club = club;
        this.sheet = sheet;
        this.today = today;
        this.onChange = onChange;
        setName(NAME);
        build();
    }

    /** a choice in a box: the value and its words */
    private record Item<T>(T value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private void build() {
        clearChildren();
        top().left();
        TeamSheet s = sheet.get();
        if (club == null || s == null) {
            return;
        }
        CaptainsBook book = s.getCaptainsBook();
        float wrap = UiTheme.size("text.wrap.narrow");

        VisTable head = new VisTable(true);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("tac_book_title"));
        title.setColor(UiTheme.color("text.heading"));
        head.add(title).left();
        Player captain = CaptainsBooks.captainOf(s, club, null);
        TacticSheetView.Rated rated = CaptainsBooks.rated(captain);
        VisLabel adherence = new WrapLabel(captain != null
                ? LanguageModLoader.format("tac_book_captain", TeamSheets.nameOf(captain),
                        LanguageModLoader.getValue(rated.wordKey()))
                : LanguageModLoader.getValue(rated.wordKey()));
        adherence.setName(ADHERENCE);
        if (captain != null) {
            UiTooltips.tipText(adherence, LanguageModLoader.format("tip_tac_book_captain",
                    CaptainsBooks.delayMinutes(captain)));
        } else {
            adherence.setColor(UiTheme.color("state.critical"));
        }
        head.add(adherence).left().minWidth(WrapLabel.narrowest()); // REV65-12: a long captain name ends in "..."
        if (rated.stars().seen()) {
            head.add(PerceptionCard.stars(rated.stars())).left();
        }
        add(head).left().row();

        // the plans
        VisTable plans = new VisTable(true);
        plans.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_book_plan"))).left();
        Tactic active = TacticLibrary.active(club);
        plans.add(new WrapLabel(active != null ? nameOf(active) : "-")).left().padRight(UiTheme.space("sm"));
        plans.add(UiTooltips.tip(CompetitionUi.dim(LanguageModLoader.getValue("tac_book_chasing")),
                "tip_tac_book_chasing")).left();
        plans.add(planBox(CHASING, book.getChasingId(), true)).width(UiTheme.size("col.label"));
        plans.add(UiTooltips.tip(CompetitionUi.dim(LanguageModLoader.getValue("tac_book_holding")),
                "tip_tac_book_holding")).left();
        plans.add(planBox(HOLDING, book.getHoldingId(), false)).width(UiTheme.size("col.label"));
        add(plans).left().row();

        // the triggers
        List<BookTrigger> triggers = book.getTriggers();
        if (triggers.isEmpty()) {
            VisLabel none = CompetitionUi.dim(LanguageModLoader.getValue("tac_book_empty"));
            none.setName(LINE + "none");
            none.setWrap(true);
            add(none).left().width(wrap).row();
        }
        for (int i = 0; i < triggers.size(); i++) {
            int index = i;
            VisTable row = new VisTable(true);
            VisLabel line = new WrapLabel(lineOf(triggers.get(i), book));
            line.setName(LINE + i);
            line.setWrap(true);
            row.add(line).left().width(wrap - UiTheme.size("col.value"));
            VisTextButton remove = new VisTextButton(LanguageModLoader.getValue("tac_book_remove"));
            remove.setName(REMOVE + i);
            UiTooltips.tip(remove, "tip_tac_book_remove");
            remove.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    s.editCaptainsBook().remove(index);
                    afterChange();
                }
            });
            row.add(remove).left();
            add(row).left().row();
        }

        // add one
        VisTable adding = new VisTable(true);
        VisSelectBox<Item<CaptainsBooks.WhenChoice>> when = new VisSelectBox<>();
        when.setName(WHEN);
        Array<Item<CaptainsBooks.WhenChoice>> whens = new Array<>();
        for (CaptainsBooks.WhenChoice w : CaptainsBooks.whenChoices()) {
            whens.add(new Item<>(w, whenText(w.when(), w.minute())));
        }
        when.setItems(whens);
        VisSelectBox<Item<CaptainsBooks.ThenChoice>> then = new VisSelectBox<>();
        then.setName(THEN);
        Array<Item<CaptainsBooks.ThenChoice>> thens = new Array<>();
        for (CaptainsBooks.ThenChoice t : CaptainsBooks.thenChoices()) {
            thens.add(new Item<>(t, thenText(t.then(), t.setting(), t.step(), t.call(), book)));
        }
        then.setItems(thens);
        boolean full = triggers.size() >= CaptainsBook.MAX_TRIGGERS;
        VisTextButton add = new VisTextButton(LanguageModLoader.getValue("tac_book_add"));
        add.setName(ADD);
        add.setDisabled(full);
        UiTooltips.tip(add, full ? "tip_tac_book_full" : "tip_tac_book_add");
        add.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (add.isDisabled() || when.getSelected() == null || then.getSelected() == null) {
                    return;
                }
                BookTrigger t = CaptainsBooks.triggerOf(when.getSelected().value(), then.getSelected().value());
                if (t == null || !s.editCaptainsBook().add(t)) {
                    Log.debug(Log.UI_CLUB, TAG, "trigger refused: " + when.getSelected() + " / " + then.getSelected());
                }
                afterChange();
            }
        });
        adding.add(when).width(UiTheme.size("col.wide"));
        adding.add(then).width(UiTheme.size("col.wide"));
        adding.add(add);
        add(adding).left().row();

        VisLabel era = CompetitionUi.dim(LanguageModLoader.getValue(eraKey()));
        era.setName(ERA);
        era.setWrap(true);
        add(era).left().width(wrap).row();
    }

    private VisSelectBox<Item<String>> planBox(String name, String selectedId, boolean chasing) {
        VisSelectBox<Item<String>> box = new VisSelectBox<>();
        box.setName(name);
        Array<Item<String>> items = new Array<>();
        Item<String> none = new Item<>(null, LanguageModLoader.getValue("tac_book_no_plan"));
        items.add(none);
        Item<String> selected = none;
        for (Tactic t : club.getTactics()) {
            Item<String> it = new Item<>(t.getId(), nameOf(t));
            items.add(it);
            if (t.getId().equals(selectedId)) {
                selected = it;
            }
        }
        box.setItems(items);
        box.setSelected(selected);
        UiTooltips.tip(box, chasing ? "tip_tac_book_chasing" : "tip_tac_book_holding");
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainsBook b = sheet.get().editCaptainsBook();
                String id = box.getSelected() != null ? box.getSelected().value() : null;
                if (chasing) {
                    b.setChasingId(id);
                } else {
                    b.setHoldingId(id);
                }
                CaptainsBookPanel.this.afterChange();
            }
        });
        return box;
    }

    private void afterChange() {
        if (onChange != null) {
            onChange.run();
        } else {
            build();
        }
    }

    private static String nameOf(Tactic t) {
        return t.getName() != null ? t.getName() : LanguageModLoader.getValue("tac_default_name");
    }

    /** The season's bench rule in words: a plan only at the break (to 1893-94), or at any dead ball. */
    private String eraKey() {
        int bench = 0;
        try {
            java.time.LocalDate day = today != null ? today.toLocalDate() : java.time.LocalDate.of(1888, 9, 8);
            bench = com.rndmodgames.futtoboru.system.data.EraProfile.loadDefault().at(day).getInt("rules.benchOrders");
        } catch (RuntimeException e) {
            Log.debug(Log.UI_CLUB, TAG, "no bench rule for " + TacticContext.seasonOf(today) + ": " + e.getMessage());
        }
        return bench >= 1 ? "tac_book_era_dead_ball" : "tac_book_era_break";
    }

    /** "Behind after 60 minutes" */
    static String whenText(BookTrigger.When when, int minute) {
        return LanguageModLoader.format(when.labelKey(), minute);
    }

    /** "go to the chasing plan (The Preston passing game)", "order: backs play up for offside" */
    String thenText(BookTrigger.Then then, String setting, String step, com.rndmodgames.futtoboru.data.HurtCall call,
            CaptainsBook book) {
        switch (then) {
            case CHASING, HOLDING -> {
                String id = then == BookTrigger.Then.CHASING ? book.getChasingId() : book.getHoldingId();
                Tactic plan = TacticLibrary.find(club, id);
                return plan != null ? LanguageModLoader.format(then.labelKey(), nameOf(plan))
                        : LanguageModLoader.getValue(then.labelKey() + "_none");
            }
            case STEP -> {
                TacticCatalogue.Setting s = catalogue.setting(setting);
                TacticCatalogue.Step st = catalogue.step(setting, step);
                // TAC65-11: the book's words of the day (1965: "Midfield: Get forward")
                boolean modern = com.rndmodgames.futtoboru.engine.tactics.TacticWords.modern(
                        TacticContext.seasonOf(today), club == null || club.getCountry() == null ? null
                                : club.getCountry().getDataId());
                return LanguageModLoader.format(then.labelKey(),
                        s != null ? com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(s.labelKey(), modern)
                                : setting,
                        st != null ? com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(st.labelKey(), modern)
                                : step);
            }
            case HURT_CALL -> {
                return LanguageModLoader.format(then.labelKey(),
                        call != null ? LanguageModLoader.getValue(call.labelKey()) : "-");
            }
            default -> {
                return "";
            }
        }
    }

    /** "If behind after 60 minutes: go to the chasing plan (...)." */
    String lineOf(BookTrigger t, CaptainsBook book) {
        return LanguageModLoader.format("tac_book_line", whenText(t.getWhen(), t.getMinute()),
                thenText(t.getThen(), t.getSetting(), t.getStep(), t.getHurtCall(), book));
    }
}

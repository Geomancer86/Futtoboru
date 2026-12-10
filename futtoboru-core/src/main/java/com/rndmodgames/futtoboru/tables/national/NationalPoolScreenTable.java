package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalDesk;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalPool;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-15 (D88): the national manager's squad screen, reached from the national desk. Every man the side may pick
 * ({@link NationalPool}), best first, with filters (position, club, age, form, watch list), his rating in words + stars
 * as the manager sees him (D46), a watch list, and the squad of N the manager names, then the XI among them. The next
 * international uses the squad and the XI he names ({@link NationalPool#picks}).
 */
public class NationalPoolScreenTable extends VisTable {

    public static final String SUMMARY_NAME = "nat-pool-summary";
    public static final String FILTERS_NAME = "nat-pool-filters";
    public static final String LIST_NAME = "nat-pool-list";
    public static final String NONE_NAME = "nat-pool-none";
    public static final String BACK_NAME = "nat-pool-back";
    /** the row of a man: {@code ROW_PREFIX + player id}; likewise his buttons */
    public static final String ROW_PREFIX = "nat-pool-row-";
    public static final String WATCH_PREFIX = "nat-pool-watch-";
    public static final String NAME_PREFIX = "nat-pool-name-";
    public static final String XI_PREFIX = "nat-pool-xi-";
    public static final String FILTER_LINE = "nat-pool-f-line";
    public static final String FILTER_CLUB = "nat-pool-f-club";
    public static final String FILTER_AGE = "nat-pool-f-age";
    public static final String FILTER_FORM = "nat-pool-f-form";
    public static final String FILTER_WATCH = "nat-pool-f-watch";

    /** the men shown at once (the rest are reached by the filters) */
    static final int SHOWN = 40;

    private static final Position.Line[] LINES = { null, Position.Line.GOAL, Position.Line.BACK, Position.Line.HALF,
            Position.Line.FORWARD };

    private static final String[] AGE_KEYS = { "nat_pool_age_any", "nat_pool_age_young", "nat_pool_age_prime",
            "nat_pool_age_senior" };
    private static final String[] WORD_KEYS = { "nat_pool_word_1", "nat_pool_word_2", "nat_pool_word_3",
            "nat_pool_word_4", "nat_pool_word_5" };
    /** by {@link Position.Line} ordinal: goal, back, half, forward */
    private static final String[] LINE_KEYS = { "nat_pool_line_goal", "nat_pool_line_back", "nat_pool_line_half",
            "nat_pool_line_forward" };

    private final Game game;
    private MainMenuManager menuManager;
    private final VisTable content = new VisTable(false);

    private int lineIx;
    private int clubIx;
    private NationalPool.AgeBand age = NationalPool.AgeBand.ANY;
    private boolean inForm;
    private boolean watchedOnly;

    public NationalPoolScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** rebuilds the page from the game's day */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        LocalDate day = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        String country = save == null ? null : NationalJob.country(save);
        if (country == null || day == null) {
            content.add(CompetitionUi.title(LanguageModLoader.getValue("nat_pool_title_none"))).padLeft(pad).padTop(pad).row();
            VisLabel none = prose(LanguageModLoader.getValue("nat_desk_none"), "text.secondary");
            none.setName(NONE_NAME);
            content.add(none).padLeft(pad).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        String side = CallUps.countryName(country);
        content.add(CompetitionUi.title(LanguageModLoader.format("nat_pool_title", side))).padLeft(pad).padTop(pad).row();

        NationalDesk desk = NationalDesk.of(save, day);
        CallUps.Fixture next = desk == null ? null : desk.next();
        int size = NationalPool.squadSize(country, next, day);
        NationalSideState state = NationalSideState.peek(save, country);
        int named = state == null ? 0 : state.squad().size();
        int inXi = state == null ? 0 : state.xi().size();

        VisTable top = new VisTable(true);
        VisTextButton back = new VisTextButton(LanguageModLoader.getValue("nat_pool_back"));
        back.setName(BACK_NAME);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager != null) {
                    // NAT-19: on the day of his international the sheet goes back to the match
                    menuManager.setActiveMainScreen(NationalMatchDay.today(save, day) != null
                            ? GameScreenId.NATIONAL_MATCH : GameScreenId.NATIONAL_DESK);
                }
            }
        });
        top.add(back).left();
        content.add(top).padLeft(pad).padTop(UiTheme.space("sm")).left().row();

        VisTable summary = card(SUMMARY_NAME, LanguageModLoader.getValue("nat_pool_summary"));
        line(summary, LanguageModLoader.format("nat_pool_count", named, size, inXi, NationalPool.XI), "text.primary");
        line(summary, LanguageModLoader.getValue(named == 0 ? "nat_pool_why_auto" : "nat_pool_why_named"),
                "text.secondary");
        content.add(summary).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        List<NationalPool.Row> all = NationalPool.pool(save, country, day, NationalPool.Filter.NONE);
        Map<Long, Club> clubs = new LinkedHashMap<>();
        for (NationalPool.Row r : all) {
            if (r.club() != null && r.club().getId() != null) {
                clubs.put(r.club().getId(), r.club());
            }
        }
        List<Club> clubList = new ArrayList<>(clubs.values());
        clubList.sort(Comparator.comparing(c -> c.getName() == null ? "" : c.getName()));
        if (clubIx > clubList.size()) {
            clubIx = 0;
        }
        Club clubPick = clubIx == 0 ? null : clubList.get(clubIx - 1);

        VisTable filters = card(FILTERS_NAME, LanguageModLoader.getValue("nat_pool_filters"));
        VisTable bar = new VisTable(true);
        Position.Line line = LINES[lineIx];
        bar.add(cycle(FILTER_LINE, LanguageModLoader.format("nat_pool_f_line", LanguageModLoader.getValue(
                line == null ? "nat_pool_any" : LINE_KEYS[line.ordinal()])), () -> {
                    lineIx = (lineIx + 1) % LINES.length;
                }));
        bar.add(cycle(FILTER_CLUB, LanguageModLoader.format("nat_pool_f_club",
                clubPick == null ? LanguageModLoader.getValue("nat_pool_any") : clubPick.getName()), () -> {
                    clubIx = (clubIx + 1) % (clubList.size() + 1);
                }));
        bar.add(cycle(FILTER_AGE, LanguageModLoader.format("nat_pool_f_age",
                LanguageModLoader.getValue(AGE_KEYS[age.ordinal()])), () -> {
                    age = NationalPool.AgeBand.values()[(age.ordinal() + 1) % NationalPool.AgeBand.values().length];
                }));
        bar.add(cycle(FILTER_FORM, LanguageModLoader.format("nat_pool_f_form", LanguageModLoader.getValue(
                inForm ? "nat_pool_form_good" : "nat_pool_any")), () -> inForm = !inForm));
        bar.add(cycle(FILTER_WATCH, LanguageModLoader.format("nat_pool_f_watch", LanguageModLoader.getValue(
                watchedOnly ? "nat_pool_watch_only" : "nat_pool_any")), () -> watchedOnly = !watchedOnly));
        filters.add(bar).left().row();
        content.add(filters).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        List<NationalPool.Row> rows = NationalPool.pool(save, country, day,
                new NationalPool.Filter(line, clubPick == null ? null : clubPick.getId(), age, inForm, watchedOnly));
        VisTable list = card(LIST_NAME, LanguageModLoader.format("nat_pool_list", rows.size()));
        if (rows.isEmpty()) {
            line(list, LanguageModLoader.getValue("nat_pool_empty"), "text.secondary");
        }
        for (int i = 0; i < Math.min(SHOWN, rows.size()); i++) {
            list.add(row(save, country, size, rows.get(i))).left().row();
        }
        if (rows.size() > SHOWN) {
            line(list, LanguageModLoader.format("nat_pool_more", SHOWN, rows.size()), "text.secondary");
        }
        content.add(list).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        content.add().height(UiTheme.space("lg")).row();
    }

    private VisTable row(SaveGame save, String country, int size, NationalPool.Row r) {
        Player p = r.player();
        Long id = p.getId();
        VisTable row = new VisTable(true);
        row.setName(ROW_PREFIX + id);
        row.left();
        String word = LanguageModLoader.getValue(WORD_KEYS[r.band() - 1]);
        String form = r.form() <= 0 ? LanguageModLoader.getValue("nat_pool_form_unknown")
                : LanguageModLoader.getValue(r.form() >= NationalPool.IN_FORM ? "nat_pool_form_good" : "nat_pool_form_poor");
        String position = com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p.getPosition(), country,
                save.getGameDate().toLocalDate());
        String text = LanguageModLoader.format("nat_pool_man", name(p), position, r.age(),
                r.club() == null ? "" : r.club().getName(), PerceptionStars.withText(word, r.rating()), form);
        String badge = com.rndmodgames.futtoboru.engine.internationals.NationalCapped.badge(p,
                save.getGameDate().toLocalDate());
        if (!badge.isEmpty()) { // NAT-ARG67b
            text = text + " (" + badge + ")";
        }
        VisLabel label = prose(text, r.named() ? "text.primary" : "text.secondary");
        row.add(label).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
        row.add(new StarRating(r.rating())).left();
        row.add(button(WATCH_PREFIX + id, LanguageModLoader.getValue(r.watched() ? "nat_pool_unwatch" : "nat_pool_watch"),
                () -> NationalPool.toggleWatch(save, country, id)));
        row.add(button(NAME_PREFIX + id, LanguageModLoader.getValue(r.named() ? "nat_pool_drop" : "nat_pool_name"),
                () -> {
                    NationalPool.toggleSquad(save, country, id, size);
                    NationalPool.refresh(save, save.getGameDate().toLocalDate());
                }));
        if (r.named()) {
            row.add(button(XI_PREFIX + id, LanguageModLoader.getValue(r.inXi() ? "nat_pool_to_bench" : "nat_pool_to_xi"),
                    () -> {
                        NationalPool.toggleXi(save, country, id);
                        NationalPool.refresh(save, save.getGameDate().toLocalDate());
                    }));
        }
        return row;
    }

    private VisTextButton button(String name, String text, Runnable action) {
        VisTextButton b = new VisTextButton(text);
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                updateDynamicComponents();
            }
        });
        return b;
    }

    private VisTextButton cycle(String name, String text, Runnable action) {
        return button(name, text, action);
    }

    private static String name(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    private static VisTable card(String name, String heading) {
        VisTable card = new VisTable(true);
        card.setName(name);
        card.top().left();
        card.add(CompetitionUi.heading(heading)).growX().left().row();
        return card;
    }

    private static void line(VisTable card, String text, String color) {
        card.add(prose(text, color)).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("md")).row();
    }

    private static VisLabel prose(String text, String color) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        return label;
    }
}

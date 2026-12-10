package com.rndmodgames.futtoboru.tables.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.positions.Place;
import com.rndmodgames.futtoboru.engine.positions.Places;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.MarketList;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-04 / MKT-01 (decision 6): the domestic Market tab of the Transfers screen. The men other clubs of the country would
 * sell ({@link MarketList}: the same selling rules the AI clubs use), filtered by place and by price, each with his
 * stars as the club's staff see him (never his true value), his club and the price asked. Every row opens the man's page,
 * where the Signing view starts at its Target step.
 */
public final class MarketPanel {

    public static final String NAME = "market-panel";
    public static final String ROW_PREFIX = "market-row-";
    public static final String OPEN_PREFIX = "market-open-";
    public static final String NONE = "market-none";
    public static final String COUNT = "market-count";
    public static final String PLACE_FILTER = "filter-uxp_tr_filter_place";
    public static final String PRICE_FILTER = "filter-uxp_tr_filter_price";
    /** the most men a screen lists; the filters narrow the rest */
    static final int SHOWN = 20;
    /** the price steps offered: the cheapest quarter, half and three quarters of what is asked, then everything */
    private static final double[] PRICE_TIERS = { 0.25, 0.5, 0.75 };

    /** what the filters hold; kept by the screen between redraws */
    public static final class State {
        String placeId;
        int price;
    }

    private MarketPanel() {
    }

    /** @return the Market tab for the club, built from the men on sale on the game's day */
    public static VisTable panel(SaveGame save, Club club, RandomSource root, MainMenuManager menu, State state,
            Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(NAME);
        LocalDate day = save.getGameDate().toLocalDate();
        VisLabel hint = new WrapLabel(LanguageModLoader.getValue("uxp_tr_market_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.secondary"));
        t.add(hint).left().growX().row();

        List<MarketList.Entry> all = MarketList.list(save, club, day, root);
        // the filters: the day's places (modern eras) and the price steps of what is asked today
        VisTable bar = ListControls.bar();
        String country = CountryContext.of(club);
        List<Place> places = ListControls.placeChoices(day, country);
        if (!places.isEmpty()) {
            List<String> names = new ArrayList<>();
            names.add(LanguageModLoader.getValue("candidates_filter_all"));
            int selected = 0;
            for (int i = 0; i < places.size(); i++) {
                names.add(LanguageModLoader.getValue(places.get(i).labelKey(day)));
                if (places.get(i).id().equals(state.placeId)) {
                    selected = i + 1;
                }
            }
            ListControls.choice(bar, "uxp_tr_filter_place", names, selected,
                    i -> state.placeId = i == 0 ? null : places.get(i - 1).id(), refresh);
        }
        List<Long> caps = capsOf(all);
        List<String> priceNames = new ArrayList<>();
        priceNames.add(LanguageModLoader.getValue("uxp_tr_price_any"));
        for (Long cap : caps) {
            priceNames.add(LanguageModLoader.format("uxp_tr_price_upto", money(club, cap.intValue())));
        }
        state.price = Math.min(state.price, caps.size());
        ListControls.choice(bar, "uxp_tr_filter_price", priceNames, state.price, i -> state.price = i, refresh);
        t.add(bar).left().row();

        long ceiling = state.price > 0 ? caps.get(state.price - 1) : Long.MAX_VALUE;
        List<MarketList.Entry> shown = new ArrayList<>();
        for (MarketList.Entry e : all) {
            if ((state.placeId == null || state.placeId.equals(e.placeId())) && e.pence() <= ceiling) {
                shown.add(e);
            }
        }
        if (shown.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue(all.isEmpty() ? "uxp_tr_market_empty"
                    : "uxp_tr_market_filtered"));
            none.setName(NONE);
            none.setWrap(true);
            none.setColor(UiTheme.color("text.muted"));
            t.add(none).left().growX().row();
            VisTable ways = new VisTable(true);
            if (!all.isEmpty()) {
                VisTextButton clear = new VisTextButton(LanguageModLoader.getValue("uxp_squad_show_all"));
                clear.setName("market-clear");
                clear.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        state.placeId = null;
                        state.price = 0;
                        refresh.run();
                    }
                });
                ways.add(clear);
            }
            if (all.isEmpty() && menu != null) { // nobody for sale: the way on is the Candidates list (free men, abroad)
                VisTextButton find = new VisTextButton(LanguageModLoader.getValue("uxp_tr_find"));
                find.setName("market-find");
                find.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        menu.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.CANDIDATES);
                    }
                });
                ways.add(find);
            }
            t.add(ways).left().row();
            return t;
        }
        VisLabel count = new WrapLabel(LanguageModLoader.format("uxp_tr_market_count", Math.min(SHOWN, shown.size()),
                all.size()));
        count.setName(COUNT);
        count.setColor(UiTheme.color("text.secondary"));
        t.add(count).left().row();

        VisTable grid = new VisTable(true);
        String[] heads = { "uxp_tr_col_man", "uxp_tr_col_club", "uxp_tr_col_age", "uxp_tr_col_place", "uxp_tr_col_stars",
                "uxp_tr_col_price" };
        for (String h : heads) {
            grid.add(UiTooltips.header(h, null)).left().padRight(UiTheme.space("lg"));
        }
        grid.add().row();
        for (MarketList.Entry e : shown.subList(0, Math.min(SHOWN, shown.size()))) {
            long id = e.man().getId();
            VisLabel man = EntityLink.mention(menu, menu != null ? menu.futtoboru() : null, e.man(),
                    CandidateSourcesText.name(e.man().getPerson()));
            man.setName(ROW_PREFIX + id);
            grid.add(man).left().minWidth(UiTheme.size("col.club")).padRight(UiTheme.space("lg"));
            grid.add(EntityLink.toClub(menu, e.seller(), e.seller().getName())).left().minWidth(UiTheme.size("col.club"))
                    .padRight(UiTheme.space("lg"));
            grid.add(new WrapLabel("" + e.age())).left().padRight(UiTheme.space("lg"));
            Place place = Places.of(e.man(), country, day);
            grid.add(new WrapLabel(LanguageModLoader.getValue(place != null ? place.labelKey(day)
                    : e.man().getPosition().labelKey(day)))).left().minWidth(UiTheme.size("col.label"))
                    .padRight(UiTheme.space("lg"));
            grid.add(PerceptionCard.stars(e.rating())).left().minWidth(UiTheme.size("col.wide"))
                    .padRight(UiTheme.space("lg"));
            grid.add(new WrapLabel(money(club, e.pence()))).left().minWidth(UiTheme.size("col.label"))
                    .padRight(UiTheme.space("lg"));
            VisTextButton open = new VisTextButton(LanguageModLoader.getValue("uxp_tr_open_man"));
            open.setName(OPEN_PREFIX + id);
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    EntityLink.openPlayer(menu, e.man());
                }
            });
            UiTooltips.tip(open, "tip_uxp_tr_open_man");
            grid.add(open).left().row();
        }
        t.add(grid).left().row();
        return t;
    }

    /** the price steps: round caps at the cheapest quarter, half and three quarters of what is asked, no two alike */
    static List<Long> capsOf(List<MarketList.Entry> all) {
        List<Long> caps = new ArrayList<>();
        if (all.size() < PRICE_TIERS.length + 1) {
            return caps;
        }
        List<Integer> prices = new ArrayList<>();
        for (MarketList.Entry e : all) {
            prices.add(e.pence());
        }
        java.util.Collections.sort(prices);
        for (double tier : PRICE_TIERS) {
            long cap = roundUp(prices.get((int) Math.min(prices.size() - 1, Math.floor(tier * prices.size()))));
            if (caps.isEmpty() || cap > caps.get(caps.size() - 1)) {
                caps.add(cap);
            }
        }
        return caps;
    }

    /** two significant figures, upward, so the cap holds the man it was cut at */
    private static long roundUp(long pence) {
        return new BigDecimal(pence).round(new java.math.MathContext(2, RoundingMode.CEILING)).longValue();
    }

    static String money(Club club, int pence) {
        return BookMoney.text(club, BookMoney.toBooks(club, Shortlists.pounds(pence)).setScale(0, RoundingMode.HALF_UP));
    }
}

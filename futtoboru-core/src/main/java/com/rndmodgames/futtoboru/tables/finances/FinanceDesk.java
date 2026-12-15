package com.rndmodgames.futtoboru.tables.finances;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FinanceForecast;
import com.rndmodgames.futtoboru.engine.finances.FinanceTrend;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.engine.finances.WeeklyLedger;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-08: the top of the Finances screen. First the action card, one obvious primary button with a line on why (ask the
 * committee or board for money when the purse is spent or the books are tight, else set the gate prices), then the
 * summary strip: the balance, the last full week's income and outgoings and the wage bill against the board's budget,
 * each with a word for its movement (D46). Before a week is closed it says so and what is already known.
 */
final class FinanceDesk {

    static final String ACTIONS = "uxp08.actions";
    static final String PRIMARY = "uxp08.primary";
    static final String SECONDARY = "uxp08.secondary";
    static final String WHY = "uxp08.why";
    static final String STRIP = "uxp08.strip";
    static final String BALANCE_TREND = "uxp08.balance.trend";
    static final String INCOME = "uxp08.income";
    static final String INCOME_TREND = "uxp08.income.trend";
    static final String OUTGO = "uxp08.outgo";
    static final String OUTGO_TREND = "uxp08.outgo.trend";
    static final String WAGES = "uxp08.wages";
    static final String WAGES_LINE = "uxp08.wages.line";
    static final String EMPTY = "uxp08.empty";

    private FinanceDesk() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static VisTextButton button(String text, String name, boolean primary, String tip, Runnable go) {
        VisTextButton b = primary ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
        b.setName(name);
        UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (go != null) {
                    go.run();
                }
            }
        });
        return b;
    }

    /** what the primary button does: ask the chairman for money, or set the gate prices */
    enum Primary {
        ASK_MONEY, GATE_PRICES
    }

    /**
     * the primary action: asking for money when it can be asked this season and the transfer purse is spent or the
     * books are tight; otherwise the gate prices (the biggest lever the secretary holds on the income)
     */
    static Primary primaryOf(boolean askAvailable, boolean purseSpent, int healthBand) {
        return askAvailable && (purseSpent || healthBand <= 2) ? Primary.ASK_MONEY : Primary.GATE_PRICES;
    }

    /**
     * @param body          the era's word for the club's committee or board
     * @param askAvailable  the money can still be asked this football year
     * @param purseSpent    the transfer purse has nothing left
     * @param matchDay      the season's gate money so far (books)
     * @param seasonIncome  the season's whole income so far (books)
     * @param ask           asks the chairman for money (null: the screen cannot)
     * @param gate          opens the page with the gate prices
     */
    static VisTable actions(String body, FinanceWords.Health health, boolean askAvailable, boolean purseSpent,
            BigDecimal matchDay, BigDecimal seasonIncome, Runnable ask, Runnable gate) {
        Primary primary = primaryOf(askAvailable && ask != null, purseSpent, health.band());
        VisTable buttons = new VisTable(true);
        String why;
        VisTextButton gateButton = button(t("uxp08_gate"), primary == Primary.GATE_PRICES ? PRIMARY : SECONDARY,
                primary == Primary.GATE_PRICES, "tip_uxp08_gate", gate);
        if (primary == Primary.ASK_MONEY) {
            buttons.add(button(LanguageModLoader.format("uxp08_ask", body), PRIMARY, true, "tip_uxp08_ask", ask));
            buttons.add(gateButton);
            why = LanguageModLoader.format(purseSpent ? "uxp08_why_ask_spent" : "uxp08_why_ask_tight", body,
                    t(health.wordKey()));
        } else {
            buttons.add(gateButton);
            boolean none = seasonIncome == null || seasonIncome.signum() <= 0;
            boolean mostly = !none && matchDay != null
                    && matchDay.multiply(BigDecimal.valueOf(2)).compareTo(seasonIncome) >= 0;
            why = t(none ? "uxp08_why_gate_none" : mostly ? "uxp08_why_gate_main" : "uxp08_why_gate_part");
        }
        VisTable card = Cards.card();
        card.setName(ACTIONS);
        card.add(buttons).left().row();
        WrapLabel line = new WrapLabel(why);
        line.setName(WHY);
        line.setColor(UiTheme.color("text.secondary"));
        card.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }

    /** the last full week of the series and the one before it (null where there are none) */
    static WeeklyLedger.Week[] lastWeeks(WeeklyLedger.Series series, LocalDateTime now) {
        List<WeeklyLedger.Week> weeks = series.weeks();
        int last = -1; // a week is full when it ended on or before today
        for (int i = weeks.size() - 1; i >= 0; i--) {
            if (!weeks.get(i).start().plusWeeks(1).isAfter(now)) {
                last = i;
                break;
            }
        }
        if (last < 0) {
            return new WeeklyLedger.Week[] { null, null };
        }
        return new WeeklyLedger.Week[] { weeks.get(last), last > 0 ? weeks.get(last - 1) : null };
    }

    private static VisTable cell(String title, String titleTip) {
        VisTable c = new VisTable();
        c.top().left();
        VisLabel h = Cards.header(title);
        if (titleTip != null) {
            UiTooltips.tip(h, titleTip);
        }
        c.add(h).left().row();
        return c;
    }

    private static VisLabel trendLine(String name, FinanceTrend.Move move, String suffixKey) {
        String word = t(FinanceTrend.wordKey(move));
        String text = suffixKey == null || move == FinanceTrend.Move.UNKNOWN ? word
                : LanguageModLoader.format(suffixKey, word);
        VisLabel l = new WrapLabel(text);
        l.setName(name);
        l.setColor(UiTheme.color(move == FinanceTrend.Move.UNKNOWN ? "text.secondary" : "text.primary"));
        return l;
    }

    private static VisLabel money(Club club, BigDecimal amount, String token) {
        VisLabel v = new WrapLabel(BookMoney.text(club, amount));
        v.setFontScale(UiTheme.fontScale("heading"));
        v.setUserObject(ShellSkin.MONEY);
        v.setColor(UiTheme.color(token));
        return v;
    }

    /**
     * the summary strip
     *
     * @param balanceBlock the balance with its quiet lines (a pound reference, the gold note), made by the screen
     * @param wages        the board's wage budget against the bill, null where it sets none
     * @param weeklyBill   the club's weekly wage bill (books)
     * @param weekWord     the wage-bill judgement of the readout, shown where the board sets no budget
     */
    static VisTable strip(Club club, LocalDateTime now, LocalDateTime seasonStart, VisTable balanceBlock,
            WageBudget wages, BigDecimal weeklyBill, FinanceWords.WageBill weekWord) {
        return strip(club, now, seasonStart, balanceBlock, wages, weeklyBill, weekWord, null);
    }

    /** SEEN-M1: as above, with the tooltip key of the "estimated" mark of the board's wage figures (null: none) */
    static VisTable strip(Club club, LocalDateTime now, LocalDateTime seasonStart, VisTable balanceBlock,
            WageBudget wages, BigDecimal weeklyBill, FinanceWords.WageBill weekWord, String wagesWhyKey) {
        VisTable card = Cards.card();
        card.setName(STRIP);
        float gap = UiTheme.space("lg");
        WeeklyLedger.Series series = WeeklyLedger.of(club, seasonStart, now);
        WeeklyLedger.Week[] weeks = lastWeeks(series, now);

        // the balance: the movement of the weekly snapshots
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        FinanceForecast.Forecast f = FinanceForecast.of(club.getFinancialHistory(), balance,
                club.getBudget() != null ? club.getBudget().getFacilityLimit() : null);
        FinanceTrend.Move balanceMove = f.recent().size() < 2 ? FinanceTrend.Move.UNKNOWN
                : FinanceTrend.of(balance, balance.subtract(f.weeklyRate()));
        balanceBlock.row();
        balanceBlock.add(trendLine(BALANCE_TREND, balanceMove, "uxp08_trend_weeks")).left();
        int perRow = com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 4 : 2; // a narrow page sets the cells two by two
        card.add(balanceBlock).top().left().growX().uniformX().padRight(gap);

        // the last full week's takings and spending
        BigDecimal in = weeks[0] == null ? null : weeks[0].income();
        BigDecimal out = weeks[0] == null ? null : weeks[0].expenditure();
        BigDecimal inBefore = weeks[1] == null ? null : weeks[1].income();
        BigDecimal outBefore = weeks[1] == null ? null : weeks[1].expenditure();
        card.add(weekCell("uxp08_income", INCOME, INCOME_TREND, club, in, inBefore, "state.positive"))
                .top().left().growX().uniformX().padRight(gap);
        if (perRow == 2) {
            card.row();
        }
        card.add(weekCell("uxp08_outgo", OUTGO, OUTGO_TREND, club, out, outBefore, "state.negative"))
                .top().left().growX().uniformX().padRight(gap);

        // the wage bill against the board's budget, in words
        VisTable w = cell(t("uxp08_wages"), "tip_uxp08_wages");
        VisLabel bill = money(club, weeklyBill, wages != null && wages.over() ? "state.negative" : "text.primary");
        bill.setName(WAGES);
        w.add(bill).left().row();
        String line;
        String token;
        if (wages != null) {
            line = LanguageModLoader.format("uxp08_wages_budget", BookMoney.text(club, wages.budget()),
                    t(wages.over() ? "finances_wage_budget_over" : "finances_wage_budget_within"));
            token = wages.over() ? "state.negative" : "state.positive";
        } else {
            line = LanguageModLoader.format("uxp08_wages_nobudget", t(weekWord.wordKey()));
            token = "text.secondary";
        }
        VisLabel l = new WrapLabel(line);
        l.setName(WAGES_LINE);
        l.setColor(UiTheme.color(token));
        w.add(l).left().growX().minWidth(WrapLabel.narrowest()).row();
        if (wagesWhyKey != null) { // SEEN-M1
            w.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated(wagesWhyKey)).left().row();
        }
        card.add(w).top().left().growX().uniformX();
        card.row();

        if (weeks[0] == null) { // early in the season: nothing closed yet
            VisLabel empty = Cards.prose(t("uxp08_empty"), "text.secondary");
            empty.setName(EMPTY);
            card.add(empty).colspan(perRow).left().growX().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("sm")).row();
        }
        return card;
    }

    private static VisTable weekCell(String titleKey, String valueName, String trendName, Club club, BigDecimal now,
            BigDecimal before, String token) {
        VisTable c = cell(t(titleKey), "tip_" + titleKey);
        if (now == null) {
            VisLabel none = new WrapLabel(t("uxp08_week_none"));
            none.setName(valueName);
            none.setColor(UiTheme.color("text.secondary"));
            c.add(none).left().growX().minWidth(WrapLabel.narrowest()).row();
            return c;
        }
        VisLabel v = money(club, now, token);
        v.setName(valueName);
        c.add(v).left().row();
        c.add(trendLine(trendName, FinanceTrend.of(now, before), "uxp08_trend_week")).left().growX()
                .minWidth(WrapLabel.narrowest()).row();
        return c;
    }
}

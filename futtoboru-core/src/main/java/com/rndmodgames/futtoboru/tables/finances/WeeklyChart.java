package com.rndmodgames.futtoboru.tables.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.finances.WeeklyLedger;
import com.rndmodgames.futtoboru.match.watch.EngravingImage;
import com.rndmodgames.futtoboru.match.watch.StatEngraving;
import com.rndmodgames.futtoboru.match.watch.StatEngravings;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-CHART (playtest 4 Dec, bug 10): the season's income and expenditure week by week as a newsprint engraving, in the
 * hand of the match report's cards ({@link StatEngravings}: paper, ink, a hatched tone, the goal red). Per week a
 * solid ink bar for income beside a chequered one for expenditure, and under them a strip with the week's net: ink
 * above its rule for a surplus, red below for a deficit. {@link WeeklyLedger} makes the figures; this only draws them.
 */
public final class WeeklyChart {

    public static final String NAME = "finance-chart";
    public static final String IMAGE = "finance-chart-image";
    public static final String FOOTNOTE = "finance-chart-footnote";

    /** art pixels: a bar is {@link #BAR} wide, a week two bars and a gap; the plot and the net strip's half height */
    static final int BAR = 2, WEEK = 2 * BAR + 1, PLOT_H = 40, NET_HALF = 4, PAD = 2;
    /** the chart is never narrower than this many weeks (an early season is not stretched) */
    static final int MIN_WEEKS = 13;
    static final int NET_H = 2 * NET_HALF + 1;
    static final int HEIGHT = PAD + PLOT_H + 1 + 3 + NET_H + PAD;

    private WeeklyChart() {
    }

    /** the width in art pixels of a chart of {@code weeks} */
    public static int width(int weeks) {
        return 2 * PAD + Math.max(weeks, MIN_WEEKS) * WEEK;
    }

    /** the engraving of the series, RGBA8888 row by row from the top, {@code width(weeks) x HEIGHT} */
    public static int[] pixels(WeeklyLedger.Series series, StatEngraving.Inks c) {
        List<WeeklyLedger.Week> weeks = series.weeks();
        int w = width(weeks.size());
        int[] px = new int[w * HEIGHT];
        Arrays.fill(px, c.paper());
        int base = PAD + PLOT_H; // the rule the bars stand on
        for (int x = 0; x < w; x++) {
            px[base * w + x] = c.ink();
            for (int q = 1; q <= 3; q++) { // faint quarter rules, sparse dots
                int y = base - q * PLOT_H / 4;
                if (x % 4 == 0) {
                    px[y * w + x] = c.soft();
                }
            }
        }
        int netMid = base + 1 + 3 + NET_HALF;
        for (int x = 0; x < w; x += 2) {
            px[netMid * w + x] = c.soft();
        }
        BigDecimal peak = series.peak();
        BigDecimal netPeak = BigDecimal.ZERO;
        for (WeeklyLedger.Week week : weeks) {
            netPeak = netPeak.max(week.net().abs());
        }
        for (int i = 0; i < weeks.size(); i++) {
            WeeklyLedger.Week week = weeks.get(i);
            int x0 = PAD + i * WEEK;
            int in = height(week.income(), peak, PLOT_H);
            int out = height(week.expenditure(), peak, PLOT_H);
            for (int dy = 0; dy < in; dy++) {
                for (int dx = 0; dx < BAR; dx++) {
                    px[(base - 1 - dy) * w + x0 + dx] = c.ink();
                }
            }
            for (int dy = 0; dy < out; dy++) {
                for (int dx = 0; dx < BAR; dx++) {
                    if (dy == out - 1 || (dx + dy) % 2 == 0) { // chequered, a rule across its head
                        px[(base - 1 - dy) * w + x0 + BAR + dx] = c.ink();
                    }
                }
            }
            int net = height(week.net().abs(), netPeak, NET_HALF);
            boolean surplus = week.net().signum() >= 0;
            for (int dy = 1; dy <= net; dy++) {
                for (int dx = 0; dx < 2 * BAR; dx++) {
                    px[(netMid + (surplus ? -dy : dy)) * w + x0 + dx] = surplus ? c.ink() : c.goal();
                }
            }
        }
        return px;
    }

    /** a bar's height in pixels: 0 for nothing, at least 1 for anything, the peak filling {@code max} */
    static int height(BigDecimal value, BigDecimal peak, int max) {
        if (value.signum() <= 0 || peak.signum() <= 0) {
            return 0;
        }
        int h = value.multiply(BigDecimal.valueOf(max)).divide(peak, 0, RoundingMode.HALF_UP).intValue();
        return Math.max(1, Math.min(max, h));
    }

    /** a legend swatch, 6x6: 0 income, 1 expenditure, 2 surplus, 3 deficit */
    private static int[] swatch(int kind, StatEngraving.Inks c) {
        int[] px = new int[36];
        Arrays.fill(px, c.paper());
        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 6; x++) {
                boolean on = kind != 1 || (x + y) % 2 == 0 || y == 0;
                if (on) {
                    px[y * 6 + x] = kind == 3 ? c.goal() : c.ink();
                }
            }
        }
        return px;
    }

    /**
     * The card for the Finances screen: the chart on its own newsprint with the scale, the first and last week's dates,
     * a legend and, when the season totals hold more than the books, a dim note saying so.
     *
     * @return the card; a one-line note instead of a chart before anything is booked
     */
    public static VisTable card(Club club, LocalDateTime from, LocalDateTime now) {
        VisTable card = Cards.card();
        card.setName(NAME);
        Cards.section(card, LanguageModLoader.getValue("fin_chart_title"), 1);
        WeeklyLedger.Series series = WeeklyLedger.of(club, from, now);
        if (series.weeks().isEmpty() || series.peak().signum() <= 0) {
            card.add(Cards.tinted(LanguageModLoader.getValue("fin_chart_none"), "text.secondary")).left().row();
            return card;
        }
        StatEngraving.Inks c = StatEngravings.inks();
        float gap = UiTheme.space("xs");
        VisTable paper = new VisTable();
        paper.setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        paper.pad(UiTheme.space("xs"));
        paper.add(ink(LanguageModLoader.format("fin_chart_scale", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(series.peak())), "ticker.ink.soft"))
                .left().row();
        EngravingImage image = new EngravingImage(width(series.weeks().size()), HEIGHT, pixels(series, c));
        image.setName(IMAGE);
        paper.add(image).left().padTop(gap).row();
        VisTable dates = new VisTable();
        dates.add(ink(GameFormat.mediumDate(series.weeks().get(0).start().toLocalDate()), "ticker.ink.soft")).left()
                .expandX();
        if (series.weeks().size() > 1) {
            dates.add(ink(GameFormat.mediumDate(series.weeks().get(series.weeks().size() - 1).start().toLocalDate()),
                    "ticker.ink.soft")).right();
        }
        paper.add(dates).growX().padTop(gap).row();
        VisTable legend = new VisTable();
        String[] keys = { "fin_chart_income", "fin_chart_expenditure", "fin_chart_surplus", "fin_chart_deficit" };
        for (int k = 0; k < keys.length; k++) {
            legend.add(new EngravingImage(6, 6, swatch(k, c))).padRight(gap);
            legend.add(ink(LanguageModLoader.getValue(keys[k]), "ticker.ink")).padRight(UiTheme.space("sm"));
        }
        paper.add(legend).left().padTop(gap).row();
        card.add(paper).left().row();
        BigDecimal tolerance = new BigDecimal("0.001");
        if (series.incomeGap().abs().compareTo(tolerance) > 0
                || series.expenditureGap().abs().compareTo(tolerance) > 0) {
            VisLabel note = Cards.prose(LanguageModLoader.format("fin_chart_footnote",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(series.incomeGap().abs()), com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(series.expenditureGap().abs())),
                    "text.secondary");
            note.setName(FOOTNOTE);
            card.add(note).left().growX().padTop(gap).row();
        }
        return card;
    }

    private static VisLabel ink(String text, String token) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color(token));
        l.setAlignment(Align.left);
        return l;
    }
}

package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-12: the team stats as three columns, home value, label, away value, the larger side in bold ink. Used by the watch
 * screen's half-time and full-time panel (newsprint tokens) and the Match Result screen (text tokens).
 *
 * <p>MD-01i: never a bare dash. The rows the match has no count of (every row but the goals and the men hurt on an
 * instant result) are not printed as dashes; they are named together under the table with "the reporter kept no
 * count" (no number is drawn for them, pillar 3).
 *
 * <p>PASS-WHY: when the passes are counted, a line under the table says why so few find a man in the era of the match
 * (the dribbling game before 1900) and what is counted: passes along the ground, long balls (lofted kicks and crosses)
 * apart, clearances in neither.
 */
public final class MatchStatsTable extends VisTable {

    /** name of the "kept no count" line (tests) */
    public static final String NO_COUNT = "stats-no-count";
    /** name of the pass "why" line (tests) */
    public static final String PASS_WHY = "stats-pass-why";
    /**
     * PASS-WHY, DC-06w2 (D80): the era event that ends the dribbling game's line ({@code era/events.json}, placeholder
     * D30: combination play spread by 1900); seasons before its year get the dribbling line.
     */
    static final String COMBINATION_EVENT = "press-1900-combination-play";

    /** @param ink colour token of the numbers and names, {@code soft} that of the labels */
    public MatchStatsTable(MatchStats stats, String homeName, String awayName, int year, String ink, String soft) {
        super(true);
        VisLabel home = new WrapLabel(homeName);
        home.setColor(UiTheme.color(ink));
        VisLabel away = new WrapLabel(awayName);
        away.setColor(UiTheme.color(ink));
        List<MatchStats.Row> unknown = stats.unknownRows(year);
        // the centre column fits its widest stat name (capped at the club column; a longer name is cut with an ellipsis),
        // so a label never draws over the away column (PT-FIX-STATS)
        float centre = UiTheme.size("col.value");
        for (MatchStats.Row row : MatchStats.rows(year)) {
            if (stats.shown(row)) {
                centre = Math.max(centre, new WrapLabel(LanguageModLoader.getValue(row.labelKey())).getPrefWidth()
                        + 2 * UiTheme.space("md"));
            }
        }
        centre = Math.min(centre, UiTheme.size("col.club"));
        home.setEllipsis(true);
        away.setEllipsis(true);
        add(home).width(UiTheme.size("col.club")).right();
        add().width(centre);
        add(away).width(UiTheme.size("col.club")).left().row();
        for (MatchStats.Row row : MatchStats.rows(year)) {
            if (!stats.shown(row)) {
                continue;
            }
            int h = stats.value(row, true);
            int a = stats.value(row, false);
            boolean percent = row.percent();
            add(value(h, percent, h > a, ink, soft)).right().padRight(UiTheme.space("xs"));
            VisLabel label = new WrapLabel(LanguageModLoader.getValue(row.labelKey()));
            label.setColor(UiTheme.color(soft));
            label.setEllipsis(true);
            label.setAlignment(com.badlogic.gdx.utils.Align.center);
            add(label).center().width(centre);
            add(value(a, percent, a > h, ink, soft)).left().padLeft(UiTheme.space("xs")).row();
        }
        String why = passWhyLine(stats, year);
        if (why != null) {
            VisLabel w = new WrapLabel(why);
            w.setName(PASS_WHY);
            w.setWrap(true);
            w.setColor(UiTheme.color(soft));
            add(w).colspan(3).growX().padTop(UiTheme.space("xs")).row();
        }
        String note = noCountLine(unknown);
        if (note != null) {
            VisLabel l = new WrapLabel(note);
            l.setName(NO_COUNT);
            l.setWrap(true);
            l.setColor(UiTheme.color(soft));
            add(l).colspan(3).growX()
                    .padTop(UiTheme.space("xs")).row();
        }
    }

    /** MD-01i: "Possession, Shots, ...: the reporter kept no count.", null when every row is counted */
    public static String noCountLine(List<MatchStats.Row> unknown) {
        if (unknown == null || unknown.isEmpty()) {
            return null;
        }
        List<String> labels = new ArrayList<>();
        for (MatchStats.Row r : unknown) {
            labels.add(LanguageModLoader.getValue(r.labelKey()));
        }
        return LanguageModLoader.format("stats_no_count", String.join(", ", labels));
    }

    /**
     * PASS-WHY: why the passes found are few, and what counts as one: the dribbling game's line for a season up to
     * before the year of {@link #COMBINATION_EVENT}, the plain count line later (or with no year, or no such event);
     * null when no pass was counted.
     */
    public static String passWhyLine(MatchStats stats, int year) {
        if (stats == null || !stats.shown(MatchStats.Row.PASSES)) {
            return null;
        }
        java.time.LocalDate ends = year > 0 ? com.rndmodgames.futtoboru.engine.era.EraRules.eventDate(COMBINATION_EVENT)
                : null;
        boolean dribbling = ends != null && year < ends.getYear();
        return LanguageModLoader.getValue(dribbling ? "stats_pass_why_dribbling" : "stats_pass_why");
    }

    private static VisLabel value(int v, boolean percent, boolean leads, String ink, String soft) {
        String text = percent ? v + "%" : String.valueOf(v);
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color(leads ? ink : soft));
        if (leads) {
            l.setFontScale(UiTheme.fontScale("subheading.minor"));
        }
        return l;
    }
}

package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-UX-8: the six key stats of the half-time and full-time card, in two blocks of three rows (home value, name,
 * away value): possession, shots, on target, corners, fouls, saves. A row the match has no count of is replaced by the
 * next of the spare rows that has one; never a bare dash, and fewer than six when the log holds fewer.
 */
public final class BreakStats extends VisTable {

    public static final String NAME = "watch-break-stats";
    static final int COUNT = 6;
    private static final Row[] KEY = { Row.POSSESSION, Row.SHOTS, Row.ON_TARGET, Row.CORNERS, Row.FOULS, Row.SAVES };
    private static final Row[] SPARE = { Row.FREE_KICKS, Row.OFFSIDES, Row.TACKLES, Row.PASSES };

    /** the rows shown: the key rows that exist in {@code year} and are counted, topped up from the spares to six */
    public static List<Row> rowsFor(MatchStats stats, int year) {
        List<Row> existing = MatchStats.rows(year);
        List<Row> out = new ArrayList<>();
        for (Row r : KEY) {
            if (existing.contains(r) && stats.shown(r)) {
                out.add(r);
            }
        }
        for (Row r : SPARE) {
            if (out.size() >= COUNT) {
                break;
            }
            if (existing.contains(r) && stats.shown(r)) {
                out.add(r);
            }
        }
        return out;
    }

    public BreakStats(MatchStats stats, int year, String ink, String soft) {
        super(true);
        setName(NAME);
        List<Row> rows = rowsFor(stats, year);
        VisTable[] blocks = { new VisTable(), new VisTable() };
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            VisTable block = blocks[i < (rows.size() + 1) / 2 ? 0 : 1];
            int h = stats.value(row, true);
            int a = stats.value(row, false);
            block.add(value(h, row.percent(), h > a, ink, soft)).right().width(UiTheme.size("col.short"));
            VisLabel label = new WrapLabel(LanguageModLoader.getValue(row.labelKey()));
            label.setColor(UiTheme.color(soft));
            label.setEllipsis(true);
            label.setAlignment(Align.center);
            block.add(label).center().width(UiTheme.size("col.value")).padLeft(UiTheme.space("xs"))
                    .padRight(UiTheme.space("xs"));
            block.add(value(a, row.percent(), a > h, ink, soft)).left().width(UiTheme.size("col.short")).row();
        }
        add(blocks[0]).top();
        if (rows.size() > 1) {
            add(blocks[1]).top().padLeft(UiTheme.space("md"));
        }
    }

    private static VisLabel value(int v, boolean percent, boolean leads, String ink, String soft) {
        VisLabel l = new WrapLabel(percent ? v + "%" : String.valueOf(v));
        l.setColor(UiTheme.color(leads ? ink : soft));
        l.setAlignment(Align.center);
        if (leads) {
            l.setFontScale(UiTheme.fontScale("subheading.minor"));
        }
        return l;
    }
}

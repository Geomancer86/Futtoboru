package com.rndmodgames.futtoboru.match.watch;

import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-UX-6: one thin strip under the scoreboard and the timeline of the watch screen: possession, shots (on target),
 * corners and fouls of both sides, read from the event log's stats (read only). The movable panels stay as options.
 * What it prints is pure static functions ({@link #possession}, {@link #pair}), tested headless.
 */
public final class StatsStrip extends VisTable {

    /** name of the actor (tests) */
    public static final String NAME = "stats-strip";

    /** placeholder (D30): passes (touches) both sides need before a possession share means anything */
    public static final int MIN_TOUCHES = 12;

    private final VisLabel[] cells = new VisLabel[4];

    public StatsStrip() {
        setName(NAME);
        setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        pad(UiTheme.space("xs"), UiTheme.space("sm"), UiTheme.space("xs"), UiTheme.space("sm"));
        setTouchable(Touchable.disabled);
        for (int i = 0; i < cells.length; i++) {
            cells[i] = new WrapLabel("");
            cells[i].setEllipsis(true);
            cells[i].setAlignment(Align.center);
            cells[i].setColor(UiTheme.color("ticker.ink"));
            add(cells[i]).growX().uniformX();
        }
    }

    /** refreshes the four cells; {@code year} picks the rows the era counted */
    public void update(MatchStats stats, int year) {
        java.util.List<Row> kept = MatchStats.rows(year);
        int touches = touches(stats);
        String dash = LanguageModLoader.getValue("watch_strip_unknown");
        cells[0].setText(caption(Row.POSSESSION) + " " + possessionPair(stats, touches));
        cells[1].setText(caption(Row.SHOTS) + " " + shotsPair(stats, kept, dash));
        cells[2].setText(caption(Row.CORNERS) + " " + countPair(stats, kept, Row.CORNERS, dash));
        cells[3].setText(caption(Row.FOULS) + " " + countPair(stats, kept, Row.FOULS, dash));
    }

    private static String caption(Row row) {
        return LanguageModLoader.getValue(row.labelKey());
    }

    /** both sides' passes: the touches a possession share rests on; unknown when the log has no pass count */
    static int touches(MatchStats stats) {
        int h = stats.value(Row.PASSES, true);
        int a = stats.value(Row.PASSES, false);
        return h == MatchStats.UNKNOWN || a == MatchStats.UNKNOWN ? MatchStats.UNKNOWN : h + a;
    }

    /** true while too few touches are known for a possession share (the panels and the strip then print the dash) */
    static boolean tooFewTouches(MatchStats stats) {
        int touches = touches(stats);
        return touches != MatchStats.UNKNOWN && touches < MIN_TOUCHES;
    }

    private static String possessionPair(MatchStats stats, int touches) {
        return possession(stats.value(Row.POSSESSION, true), touches, LanguageModLoader.getValue("watch_strip_unknown"));
    }

    /**
     * the possession words "52% - 48%", or the dash while under {@link #MIN_TOUCHES} touches are known,
     * never 100/0 from a few events. Each share is 0-100 and the two sum to 100. An unknown touch count (an older
     * log) counts as enough.
     */
    static String possession(int home, int touches, String dash) {
        if (home < 0 || (touches != MatchStats.UNKNOWN && touches < MIN_TOUCHES)) {
            return dash;
        }
        int h = Math.max(0, Math.min(100, home));
        return h + "% - " + (100 - h) + "%";
    }

    private static String shotsPair(MatchStats stats, java.util.List<Row> kept, String dash) {
        if (!known(stats, kept, Row.SHOTS)) {
            return dash;
        }
        return shotsOf(stats, true, kept) + " - " + shotsOf(stats, false, kept);
    }

    private static String shotsOf(MatchStats stats, boolean home, java.util.List<Row> kept) {
        String s = String.valueOf(stats.value(Row.SHOTS, home));
        return known(stats, kept, Row.ON_TARGET) ? s + " (" + stats.value(Row.ON_TARGET, home) + ")" : s;
    }

    private static String countPair(MatchStats stats, java.util.List<Row> kept, Row row, String dash) {
        return known(stats, kept, row) ? pair(stats.value(row, true), stats.value(row, false)) : dash;
    }

    /** "3 - 1" */
    static String pair(int home, int away) {
        return home + " - " + away;
    }

    private static boolean known(MatchStats stats, java.util.List<Row> kept, Row row) {
        return kept.contains(row) && stats.value(row, true) != MatchStats.UNKNOWN
                && stats.value(row, false) != MatchStats.UNKNOWN;
    }
}

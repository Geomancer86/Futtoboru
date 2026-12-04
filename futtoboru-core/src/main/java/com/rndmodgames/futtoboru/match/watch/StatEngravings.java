package com.rndmodgames.futtoboru.match.watch;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VIEW-ENGRAVE (FUT-03 D-14): the match stats as a small printed card of engravings, beside the numbers of
 * {@link MatchStatsTable}: where each side shot from (a shot map, ringed = a goal), the share of the ball (a bar) and
 * each side's shots, saves and fouls as a reporter's tally. Always on newsprint (its own paper, so it reads the same on
 * the watch screen's half-time panel and on the dark Match Result screen); colours are theme tokens.
 */
public final class StatEngravings extends VisTable {

    public static final String NAME = "stat-engravings";
    public static final String SHOT_MAP = "engrave-shot-map";
    public static final String POSSESSION = "engrave-possession";
    public static final String FIGURES = "engrave-figures";
    /** the rows drawn as tallies */
    static final List<MatchStats.Row> TALLIES = List.of(MatchStats.Row.SHOTS, MatchStats.Row.SAVES,
            MatchStats.Row.FOULS);

    private StatEngravings() {
        super();
    }

    /** the card's colours from the theme (paper, ink, soft ink, the goal red of the newsprint) */
    public static StatEngraving.Inks inks() {
        return new StatEngraving.Inks(rgba("ticker.paper"), rgba("ticker.ink"), rgba("ticker.ink.soft"),
                rgba("ticker.goal"));
    }

    private static int rgba(String token) {
        return Color.rgba8888(UiTheme.color(token));
    }

    /**
     * @param log   the match's events so far (null for an instant match)
     * @param stats its stats
     * @return the card, or null when the match has nothing to engrave (an instant match: its goals alone)
     */
    public static StatEngravings of(MatchEventLog log, MatchStats stats, String homeName, String awayName) {
        if (log == null && (stats == null || stats.goalsOnly())) {
            return null;
        }
        StatEngraving.Inks c = inks();
        StatEngravings card = new StatEngravings();
        card.setName(NAME);
        card.setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        card.pad(UiTheme.space("xs"));
        float gap = UiTheme.space("xs");
        if (log != null) {
            List<StatEngraving.ShotMark> marks = StatEngraving.shotMarks(log);
            card.add(ink(LanguageModLoader.getValue("engrave_shots"), "ticker.ink", true)).center().row();
            EngravingImage map = new EngravingImage(StatEngraving.MAP_W, StatEngraving.MAP_H,
                    StatEngraving.shotMap(marks, c));
            map.setName(SHOT_MAP);
            card.add(map).center().padTop(gap).row();
            String keyText = marks.isEmpty() ? LanguageModLoader.getValue("engrave_shots_none")
                    : LanguageModLoader.format("engrave_shots_key", homeName, awayName);
            VisLabel key = ink(keyText, "ticker.ink.soft", false);
            key.setWrap(true);
            key.setAlignment(Align.center);
            card.add(key).width(map.getPrefWidth() * 1.25f).padTop(gap).row();
        }
        if (stats != null) {
            int[] bar = StatEngraving.possessionBar(stats.value(MatchStats.Row.POSSESSION, true),
                    stats.value(MatchStats.Row.POSSESSION, false), c);
            if (bar != null) {
                card.add(ink(LanguageModLoader.getValue("engrave_possession"), "ticker.ink", true)).center()
                        .padTop(UiTheme.space("sm")).row();
                VisTable row = new VisTable();
                row.setName(POSSESSION);
                row.add(ink(stats.value(MatchStats.Row.POSSESSION, true) + "%", "ticker.ink", false)).right()
                        .padRight(gap);
                row.add(new EngravingImage(StatEngraving.BAR_W, StatEngraving.BAR_H, bar));
                row.add(ink(stats.value(MatchStats.Row.POSSESSION, false) + "%", "ticker.ink", false)).left()
                        .padLeft(gap);
                card.add(row).center().padTop(gap).row();
            }
            VisTable figures = figures(stats, c);
            if (figures != null) {
                card.add(ink(LanguageModLoader.getValue("engrave_figures"), "ticker.ink", true)).center()
                        .padTop(UiTheme.space("sm")).row();
                card.add(figures).center().padTop(gap).row();
            }
        }
        return card;
    }

    /** each side's shots, saves and fouls: number, tally gates, the row's name, tally gates, number */
    private static VisTable figures(MatchStats stats, StatEngraving.Inks c) {
        VisTable t = new VisTable();
        t.setName(FIGURES);
        float gap = UiTheme.space("xs");
        boolean any = false;
        for (MatchStats.Row row : TALLIES) {
            int h = stats.value(row, true);
            int a = stats.value(row, false);
            if (h == MatchStats.UNKNOWN || a == MatchStats.UNKNOWN) {
                continue;
            }
            any = true;
            t.add(ink(String.valueOf(h), h > a ? "ticker.ink" : "ticker.ink.soft", false)).right().padRight(gap);
            t.add(new EngravingImage(StatEngraving.TALLY_W, StatEngraving.TALLY_H, StatEngraving.tally(h, true, c)))
                    .padRight(gap);
            VisLabel label = ink(LanguageModLoader.getValue(row.labelKey()), "ticker.ink.soft", false);
            label.setAlignment(Align.center);
            label.setEllipsis(true);
            t.add(label).width(UiTheme.size("col.mid"));
            t.add(new EngravingImage(StatEngraving.TALLY_W, StatEngraving.TALLY_H, StatEngraving.tally(a, false, c)))
                    .padLeft(gap);
            t.add(ink(String.valueOf(a), a > h ? "ticker.ink" : "ticker.ink.soft", false)).left().padLeft(gap).row();
        }
        return any ? t : null;
    }

    private static VisLabel ink(String text, String token, boolean title) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color(token));
        if (title) {
            l.setFontScale(UiTheme.fontScale("subheading.minor"));
        }
        return l;
    }
}

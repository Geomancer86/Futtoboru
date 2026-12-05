package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAT-01: each man's count of a match that stored its events, one block per side: his name (a link to his page), his
 * mark in words and stars (D46), then shots, on target, goals, saves, fouls, offsides and, when the log keeps them,
 * balls won and passes found of passes kicked. The man of the match in gold; the short column heads are spelled out
 * under the table.
 */
final class MenCountTable {

    /** names (tests) */
    static final String NAME = "result-men";
    static final String ROW_NAME = "result-men-row";
    static final String REPORT_NAME = "result-men-report";

    /** the counts given a column of their own; passes are one column "found/kicked" */
    private static final Count[] COLUMNS = { Count.SHOTS, Count.ON_TARGET, Count.GOALS, Count.SAVES, Count.FOULS,
            Count.OFFSIDES, Count.TACKLES, Count.PASSES, Count.LONG_BALLS };

    private MenCountTable() {
    }

    static VisTable of(Futtoboru game, Match match, Club homeClub, Club awayClub, PlayerMatchStats men) {
        SaveGame save = game.getSession().getGame();
        MatchRatings ratings = MatchRatings.of(match);
        List<Count> columns = columns(men);
        VisTable table = new VisTable(true);
        table.setName(NAME);
        table.top().left();
        int span = 2 + columns.size();
        for (boolean home : new boolean[] { true, false }) {
            VisLabel club = new WrapLabel((home ? homeClub : awayClub).getName());
            club.setColor(UiTheme.color("text.heading"));
            club.setEllipsis(true);
            table.add(club).colspan(span).left().growX().padTop(home ? 0 : UiTheme.space("sm")).row();
            table.add().width(UiTheme.size("col.long"));
            table.add().width(UiTheme.size("col.value"));
            for (Count c : columns) {
                VisLabel head = new WrapLabel(LanguageModLoader.getValue(columnKey(c)));
                head.setColor(UiTheme.color("text.secondary"));
                head.setAlignment(Align.center);
                table.add(head).width(width(c)).center();
            }
            table.row();
            for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                int ref = MatchEvent.ref(home ? 0 : 1, slot);
                com.rndmodgames.futtoboru.data.TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
                if (sheet == null || sheet.getPlayerId(slot) == null) {
                    continue;
                }
                String surname = MatchEvents.surname(save, match, ref);
                VisLabel name = com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(
                        game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager(),
                        MatchEvents.player(save, match, ref), surname != null ? surname : "?");
                name.setEllipsis(true);
                name.setName(ROW_NAME);
                if (ratings != null && ratings.isMotm(home, slot)) {
                    name.setColor(UiTheme.color("state.winner"));
                }
                table.add(name).width(UiTheme.size("col.long")).left();
                double mark = ratings == null ? 0 : ratings.rating(home, slot);
                table.add(mark > 0 ? PlayerDetailScreenTable.markStarsCell(mark) : new WrapLabel(""))
                        .width(UiTheme.size("col.value")).left();
                for (Count c : columns) {
                    VisLabel v = new WrapLabel(cell(men, home, slot, c));
                    v.setAlignment(Align.center);
                    v.setColor(UiTheme.color(men.count(home, slot, c) > 0 ? "text.primary" : "text.muted"));
                    table.add(v).width(width(c)).center();
                }
                table.row();
            }
        }
        VisLabel legend = new WrapLabel(legend(columns));
        legend.setWrap(true);
        legend.setColor(UiTheme.color("text.secondary"));
        table.add(legend).colspan(span).growX().left().padTop(UiTheme.space("xs")).row();
        if (ratings != null && ratings.motm() >= 0) {
            VisLabel motm = new WrapLabel(LanguageModLoader.getValue("match_ratings_motm"));
            motm.setColor(UiTheme.color("state.winner"));
            table.add(motm).colspan(span).left().row();
        }
        return table;
    }

    /** the columns of this log: balls won and passes only when it keeps them (MD-02h) */
    static List<Count> columns(PlayerMatchStats men) {
        List<Count> out = new ArrayList<>();
        for (Count c : COLUMNS) {
            if (men.shown().contains(c)) {
                out.add(c);
            }
        }
        return out;
    }

    /** the text of a cell: a number, passes as "found/kicked" */
    static String cell(PlayerMatchStats men, boolean home, int slot, Count c) {
        Count found = PlayerMatchStats.foundOf(c); // passes and (PASS-WHY) long balls as "found/kicked"
        if (found != null) {
            return men.count(home, slot, found) + "/" + men.count(home, slot, c);
        }
        return String.valueOf(men.count(home, slot, c));
    }

    private static float width(Count c) {
        return PlayerMatchStats.foundOf(c) != null ? UiTheme.size("col.value") * 0.75f : UiTheme.size("col.short");
    }

    static String columnKey(Count c) {
        return "men_col_" + c.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** "Sh: shots, OT: on target, ..." */
    static String legend(List<Count> columns) {
        List<String> parts = new ArrayList<>();
        for (Count c : columns) {
            String label = c == Count.PASSES ? LanguageModLoader.getValue("men_legend_passes")
                    : c == Count.LONG_BALLS ? LanguageModLoader.getValue("men_legend_long_balls")
                    : LanguageModLoader.getValue(c.labelKey());
            parts.add(LanguageModLoader.format("men_legend_part", LanguageModLoader.getValue(columnKey(c)), label));
        }
        return String.join(", ", parts);
    }

    /**
     * The report's count of the men: who shot most, the busiest keeper, who won the ball and found his man most often.
     * Null when nobody did any of it.
     */
    static String reportLine(SaveGame save, Match match, PlayerMatchStats men) {
        List<String> parts = new ArrayList<>();
        add(parts, save, match, men, Count.SHOTS, "men_report_shots");
        add(parts, save, match, men, Count.SAVES, "men_report_saves");
        add(parts, save, match, men, Count.TACKLES, "men_report_tackles");
        add(parts, save, match, men, Count.PASSES_FOUND, "men_report_passes");
        return parts.isEmpty() ? null : String.join(" ", parts);
    }

    private static void add(List<String> parts, SaveGame save, Match match, PlayerMatchStats men, Count c,
            String key) {
        int i = men.leader(c);
        if (i < 0) {
            return;
        }
        String name = MatchEvents.surname(save, match, MatchEvent.ref(i / TeamShape.SLOTS, i % TeamShape.SLOTS));
        if (name != null) {
            parts.add(LanguageModLoader.format(key, name, men.count(i, c)));
        }
    }
}

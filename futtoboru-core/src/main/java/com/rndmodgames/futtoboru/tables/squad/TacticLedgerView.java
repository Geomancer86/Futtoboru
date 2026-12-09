package com.rndmodgames.futtoboru.tables.squad;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-10: the tactics ledger of a club, the record of each system it has played (Tactics Core section 5.5). A table
 * with one line per tactic (played, won, drawn, lost, goals, the verdict in words and stars, D46) and, for the
 * tactic picked, a detail panel with the splits: minutes in force, goals in each ninety, by half, home and away, by the
 * ground and the wind, against each opposing shape and passing game, the counts the watched matches kept, and how well
 * the eleven knew each other at the time. Read from {@link TacticLedger}; changes nothing in a match.
 */
public class TacticLedgerView extends VisTable {

    private static final String[] GROUNDS = { "DRY", "WET", "MUDDY", "FROZEN" };
    private static final String[] GROUND_KEYS = { "ledger_ground_dry", "ledger_ground_wet", "ledger_ground_muddy",
            "ledger_ground_frozen" };
    private static final String[] WINDS = { "CALM", "BREEZE", "STRONG", "GALE" };
    private static final String[] WIND_KEYS = { "ledger_wind_calm", "ledger_wind_breeze", "ledger_wind_strong",
            "ledger_wind_gale" };
    private static final String[] WORD_KEYS = { "ledger_word_1", "ledger_word_2", "ledger_word_3", "ledger_word_4",
            "ledger_word_5" };


    private final SaveGame game;
    private final Club club;
    /** season shown (the year it began in); negative: every season */
    private int season;
    private int picked;

    public TacticLedgerView(SaveGame game, Club club) {
        super(true);
        this.game = game;
        this.club = club;
        this.season = game != null && game.getGameDate() != null ? TacticLedger.seasonOf(game.getGameDate().toLocalDate())
                : -1;
        setName("tacticLedger");
        top().left();
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        List<TacticLedger.Row> all = TacticLedger.rows(game, club);
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("ledger_heading"));
        heading.setColor(UiTheme.color("text.heading"));
        add(UiTooltips.tip(heading, "tip_ledger_heading")).left().padRight(UiTheme.space("md"));
        VisTextButton toggle = new VisTextButton(
                LanguageModLoader.getValue(season >= 0 ? "ledger_this_season" : "ledger_all_seasons"));
        toggle.setName("ledgerSeason");
        UiTooltips.tip(toggle, "tip_ledger_season");
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                season = season >= 0 ? -1 : (game != null && game.getGameDate() != null
                        ? TacticLedger.seasonOf(game.getGameDate().toLocalDate()) : -1);
                picked = 0;
                rebuild();
            }
        });
        add(toggle).left();
        row();
        List<TacticLedger.Row> rows = TacticLedger.grouped(all, season);
        if (rows.isEmpty()) {
            VisLabel empty = new WrapLabel(LanguageModLoader.getValue("ledger_empty"));
            empty.setName("ledgerEmpty");
            empty.setColor(UiTheme.color("text.muted"));
            add(empty).left().colspan(2).padTop(UiTheme.space("xs"));
            row();
            return;
        }
        picked = Math.max(0, Math.min(picked, rows.size() - 1));
        VisTable table = new VisTable(true);
        table.add(header("ledger_system", null)).left().width(UiTheme.size("col.wide"));
        table.add(header("ledger_played", "tip_ledger_played")).left().width(UiTheme.size("col.short") + 20);
        table.add(header("ledger_won", null)).left().width(UiTheme.size("col.short"));
        table.add(header("ledger_drawn", null)).left().width(UiTheme.size("col.short"));
        table.add(header("ledger_lost", null)).left().width(UiTheme.size("col.short"));
        table.add(header("ledger_goals", "tip_ledger_goals")).left().width(UiTheme.size("col.value"));
        table.add(header("ledger_verdict", "tip_ledger_verdict")).left();
        table.row();
        for (int i = 0; i < rows.size(); i++) {
            TacticLedger.Row r = rows.get(i);
            long[] t = r.bucket("t");
            final int index = i;
            VisTextButton name = new VisTextButton(displayName(r));
            name.setName("ledgerRow" + i);
            name.setChecked(i == picked);
            name.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    picked = index;
                    rebuild();
                }
            });
            table.add(name).left().width(UiTheme.size("col.wide"));
            table.add(new WrapLabel(String.valueOf(t[TacticLedger.N]))).left();
            table.add(new WrapLabel(String.valueOf(t[TacticLedger.W]))).left();
            table.add(new WrapLabel(String.valueOf(t[TacticLedger.D]))).left();
            table.add(new WrapLabel(String.valueOf(t[TacticLedger.L]))).left();
            table.add(new WrapLabel(t[TacticLedger.GF] + " - " + t[TacticLedger.GA])).left();
            table.add(verdict(t, "ledgerVerdict" + i)).left();
            table.row();
        }
        add(table).left().colspan(2).padTop(UiTheme.space("xs"));
        row();
        add(detail(rows.get(picked))).left().colspan(2).padTop(UiTheme.space("xs"));
        row();
    }

    private static VisLabel header(String key, String tip) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setColor(UiTheme.color("text.muted"));
        if (tip != null) {
            UiTooltips.tip(l, tip);
        }
        return l;
    }

    // ------------------------------------------------------------------------------------------------ the names

    private String displayName(TacticLedger.Row r) {
        String name = r.name().isEmpty() ? (r.tacticId().equals(com.rndmodgames.futtoboru.data.Tactic.DEFAULT_ID)
                ? LanguageModLoader.getValue("tac_default_name") : r.tacticId()) : r.name();
        return name;
    }

    /** "2-3-5, short passing game" */
    static String systemName(String shape, String passing) {
        String key = TacticLedger.passingLabelKey(passing);
        return LanguageModLoader.format("ledger_system_name", shape, key != null ? LanguageModLoader.getValue(key)
                : passing);
    }

    // ----------------------------------------------------------------------------------------------- the verdict

    /** The verdict of a bucket: a word and stars on the share of points; "too few matches" under the minimum. */
    private static Actor verdict(long[] t, String name) {
        if (t[TacticLedger.N] < TacticLedger.MIN_JUDGED) {
            VisLabel few = new WrapLabel(LanguageModLoader.getValue("ledger_too_few"));
            few.setName(name);
            few.setColor(UiTheme.color("text.muted"));
            return few;
        }
        PerceptionStars.Rating rating = PerceptionStars.onScale(TacticLedger.share(t), TacticLedger.STAR_CUTS);
        String word = LanguageModLoader.getValue(WORD_KEYS[PerceptionStars.band(TacticLedger.share(t),
                TacticLedger.STAR_CUTS) - 1]);
        VisLabel w = new WrapLabel(word);
        w.setName(name);
        VisTable cell = new VisTable();
        cell.add(w).left().padRight(UiTheme.space("xs"));
        cell.add(PerceptionCard.stars(rating)).left();
        return cell;
    }

    // ------------------------------------------------------------------------------------------------ the detail

    private VisTable detail(TacticLedger.Row r) {
        VisTable d = new VisTable(true);
        d.setName("ledgerDetail");
        d.top().left();
        long[] t = r.bucket("t");
        VisLabel title = new WrapLabel(LanguageModLoader.format("ledger_detail_title", displayName(r),
                systemName(r.shape(), r.passing())));
        title.setColor(UiTheme.color("text.heading"));
        d.add(title).left().colspan(2);
        d.row();
        if (!r.from().isEmpty()) {
            VisLabel edited = new WrapLabel(LanguageModLoader.format("ledger_edited_from", r.from()));
            edited.setName("ledgerEditedFrom");
            edited.setColor(UiTheme.color("text.muted"));
            d.add(edited).left().colspan(2);
            d.row();
        }
        line(d, "ledger_minutes", LanguageModLoader.format("ledger_minutes_line", t[TacticLedger.MIN]), null);
        line(d, "ledger_per90", LanguageModLoader.format("ledger_per90_line", dec(TacticLedger.per90(t, TacticLedger.GF)),
                dec(TacticLedger.per90(t, TacticLedger.GA))), "ledgerPer90");
        long[] half = r.bucket("f");
        line(d, "ledger_halves", LanguageModLoader.format("ledger_halves_line", half[0], half[1], half[2], half[3]),
                "ledgerHalves");
        d.add(sub("ledger_by_kind")).left().colspan(2).padTop(UiTheme.space("xxs"));
        d.row();
        split(d, r, "m:L", "ledger_kind_league");
        split(d, r, "m:C", "ledger_kind_cup");
        split(d, r, "m:F", "ledger_kind_friendly");
        split(d, r, "v:H", "ledger_home");
        split(d, r, "v:A", "ledger_away");
        for (int i = 0; i < GROUNDS.length; i++) {
            split(d, r, "g:" + GROUNDS[i], GROUND_KEYS[i]);
        }
        for (int i = 0; i < WINDS.length; i++) {
            split(d, r, "w:" + WINDS[i], WIND_KEYS[i]);
        }
        d.add(sub("ledger_against")).left().colspan(2).padTop(UiTheme.space("xxs"));
        d.row();
        for (com.rndmodgames.futtoboru.data.TeamShape ts : com.rndmodgames.futtoboru.data.TeamShape.values()) {
            String shape = ts.label();
            if (r.has("s:" + shape)) {
                split(d, r, "s:" + shape, null, LanguageModLoader.format("ledger_against_shape", shape));
            }
        }
        split(d, r, "p:COMBINATION", null, LanguageModLoader.format("ledger_against_game",
                LanguageModLoader.getValue("ledger_game_combination")));
        split(d, r, "p:DRIBBLING", null, LanguageModLoader.format("ledger_against_game",
                LanguageModLoader.getValue("ledger_game_dribbling")));
        ecs(d, r);
        long[] c = r.bucket("c");
        if (c[0] > 0) {
            double mean = c[1] / 10.0 / c[0];
            VisTable cell = new VisTable();
            VisLabel word = new WrapLabel(LanguageModLoader.getValue(Cohesion.word(mean).key()));
            word.setName("ledgerUnderstanding");
            cell.add(word).left().padRight(UiTheme.space("xs"));
            cell.add(PerceptionCard.stars(Cohesion.stars(mean))).left();
            d.add(new WrapLabel(LanguageModLoader.getValue("ledger_understanding"))).left().width(UiTheme.size("col.wide"));
            d.add(cell).left();
            d.row();
        }
        return d;
    }

    /** The rows the watched matches counted, as an average of each match. */
    private void ecs(VisTable d, TacticLedger.Row r) {
        long[] e = r.bucket("e");
        if (e[0] <= 0) {
            return;
        }
        d.add(sub("ledger_counted")).left().colspan(2).padTop(UiTheme.space("xxs"));
        d.row();
        double n = e[0];
        String[] keys = { MatchStats.Row.POSSESSION.labelKey(), MatchStats.Row.SHOTS.labelKey(),
                MatchStats.Row.PASS_PERCENT.labelKey(), MatchStats.Row.CORNERS.labelKey(),
                MatchStats.Row.OFFSIDES.labelKey(), MatchStats.Row.FOULS.labelKey() };
        String[] values = { dec(e[1] / n) + "%", dec(e[2] / n), e[4] > 0 ? dec(100.0 * e[5] / e[4]) + "%" : "-",
                dec(e[6] / n), dec(e[7] / n), dec(e[8] / n) };
        for (int i = 0; i < keys.length; i++) {
            VisLabel v = new WrapLabel(values[i]);
            v.setName("ledgerCount" + i);
            VisLabel label = new WrapLabel(LanguageModLoader.getValue(keys[i]));
            if (i == 2) {
                UiTooltips.tip(label, "tip_ledger_passes_ground"); // PASS-WHY: ground passes only from 5 Dec
            }
            d.add(label).left().width(UiTheme.size("col.wide"));
            d.add(v).left();
            d.row();
        }
        VisLabel note = new WrapLabel(LanguageModLoader.format("ledger_counted_note", e[0]));
        note.setColor(UiTheme.color("text.muted"));
        d.add(note).left().colspan(2);
        d.row();
    }

    private void split(VisTable d, TacticLedger.Row r, String key, String labelKey) {
        split(d, r, key, labelKey, labelKey == null ? "" : LanguageModLoader.getValue(labelKey));
    }

    private void split(VisTable d, TacticLedger.Row r, String key, String labelKey, String label) {
        if (!r.has(key)) {
            return;
        }
        long[] b = r.bucket(key);
        if (b[TacticLedger.N] <= 0 && b[TacticLedger.MIN] <= 0) {
            return;
        }
        VisLabel v = new WrapLabel(LanguageModLoader.format("ledger_split_line", b[TacticLedger.N], b[TacticLedger.W],
                b[TacticLedger.D], b[TacticLedger.L], b[TacticLedger.GF], b[TacticLedger.GA]));
        v.setName("ledgerSplit_" + key);
        d.add(new WrapLabel(label)).left().width(UiTheme.size("col.wide"));
        d.add(v).left();
        d.row();
    }

    private static void line(VisTable d, String labelKey, String text, String name) {
        VisLabel v = new WrapLabel(text);
        if (name != null) {
            v.setName(name);
        }
        d.add(new WrapLabel(LanguageModLoader.getValue(labelKey))).left().width(UiTheme.size("col.wide"));
        d.add(v).left();
        d.row();
    }

    private static VisLabel sub(String key) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setColor(UiTheme.color("state.warning"));
        return l;
    }

    private static String dec(double v) {
        return v < 0 ? "-" : GameFormat.decimal(v, 1);
    }
}

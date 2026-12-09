package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.RoundRobinTable;
import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps;
import com.rndmodgames.futtoboru.engine.internationals.WorldCupView;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * H-14c (D82 Q-10): the World Cup of a 1965-66 career, reached from the Competitions list. From
 * {@link WorldCupView} on the game's day: before the first match the fixtures with days and venues, then the four
 * group tables and their results as the days pass, the knockout rounds filling in as each ends, the champions after
 * the final, and "Your men": the player's club's men called up, their side and whether they play. Nothing after
 * today is ever shown as a result.
 */
public class WorldCupScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String GROUP_NAME = "wc-group-";
    public static final String STAGE_NAME = "wc-stage-";
    public static final String CHAMPIONS_NAME = "wc-champions";
    public static final String MEN_NAME = "wc-men";
    public static final String LINE_NAME = "wc-line-";
    /** NAT-10: a round-robin tournament's block, its champions line and its table's shared marks */
    public static final String RR_NAME = "rr-";
    public static final String RR_CHAMPIONS_NAME = "rr-champions-";
    public static final String RR_SHARED_NAME = "rr-shared-";

    private final Game game;
    private final VisTable content = new VisTable(false);
    /** a test's own tournament in place of the loaded data's */
    private Tournament.Result override;
    /** a test's own round-robin tournaments in place of the loaded data's */
    private List<Tournament.Result> overrideRoundRobins;

    public WorldCupScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** headless tests: show this tournament instead of the loaded data's */
    public void setTournament(Tournament.Result result) {
        this.override = result;
    }

    /** headless tests: show these round-robin tournaments instead of the loaded data's */
    public void setRoundRobins(List<Tournament.Result> results) {
        this.overrideRoundRobins = results;
    }

    /** rebuilds the page from the game's day */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        LocalDate day = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        Tournament.Result cup = override != null ? override
                : save == null ? null : Tournament.featured(save, day);
        // H-14d: the period name of the tournament (dated data), the bundle's words when the data has none
        content.add(CompetitionUi.title(cup == null ? LanguageModLoader.getValue("wc_title") : cup.name(day))).padLeft(pad)
                .padTop(pad).row();
        if (save == null || cup == null || save.getGameDate() == null) {
            content.add(prose(LanguageModLoader.getValue("wc_none"), "text.secondary")).padLeft(pad).row();
            return;
        }
        LocalDate today = save.getGameDate().toLocalDate();
        if (cup.roundRobin()) {
            roundRobins(save, today, pad);
            content.add().height(UiTheme.space("lg")).row();
            return; // only round-robins in the data: their tables are the page
        }
        WorldCupView view = WorldCupView.of(cup, today);
        content.add(prose(view.started() ? LanguageModLoader.format("wc_intro_on", view.opens().toString())
                : LanguageModLoader.format("wc_intro_before", view.opens().toString()), "text.secondary")).padLeft(pad)
                .row();
        if (view.winner() != null) {
            VisLabel champions = prose(LanguageModLoader.format("wc_champions", CallUps.countryName(view.winner()),
                    CallUps.countryName(view.runnerUp())), "state.winner");
            champions.setName(CHAMPIONS_NAME);
            content.add(champions).padLeft(pad).padTop(UiTheme.space("xs")).row();
        }
        roundRobins(save, today, pad);
        yourMen(save, view, pad);
        for (WorldCupView.Group g : view.groups()) {
            VisTable card = new VisTable(true);
            card.setName(GROUP_NAME + g.name());
            card.top().left();
            card.add(CompetitionUi.heading(LanguageModLoader.format("wc_group", g.name()))).growX().left().row();
            card.add(table(g)).left().padTop(UiTheme.space("xxs")).row();
            for (WorldCupView.Line l : g.lines()) {
                card.add(line(l)).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                        .padLeft(UiTheme.space("md")).row();
            }
            content.add(card).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }
        for (WorldCupView.Stage s : view.stages()) {
            VisTable card = new VisTable(true);
            card.setName(STAGE_NAME + s.stage());
            card.top().left();
            card.add(CompetitionUi.heading(stageTitle(s.stage()))).growX()
                    .left().row();
            for (WorldCupView.Line l : s.lines()) {
                card.add(line(l)).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                        .padLeft(UiTheme.space("md")).row();
            }
            content.add(card).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }
        content.add().height(UiTheme.space("lg")).row();
    }

    /** NAT-10: the table, results and champions (or the shared title) of each round-robin tournament near the day */
    private void roundRobins(SaveGame save, LocalDate today, float pad) {
        List<Tournament.Result> all = overrideRoundRobins != null ? overrideRoundRobins : Tournament.all(save);
        for (Tournament.Result r : all) {
            if (!r.roundRobin() || r.qualifying() || (overrideRoundRobins == null && !WorldCupView.offered(r, today))) {
                continue;
            }
            RoundRobinTable table = RoundRobinTable.of(r, today);
            VisTable block = new VisTable(true);
            block.setName(RR_NAME + r.competition());
            block.top().left();
            block.add(CompetitionUi.heading(r.name(today))).growX().left().row();
            block.add(rrTable(r, table)).left().padTop(UiTheme.space("xxs")).row();
            if (table.complete()) {
                List<String> names = new ArrayList<>();
                table.champions().forEach(c -> names.add(CallUps.countryName(c)));
                VisLabel champions = prose(table.sharedTitle()
                        ? LanguageModLoader.format("nat10_shared", String.join(", ", names))
                        : LanguageModLoader.format("nat10_champions", String.join(", ", names)), "state.winner");
                champions.setName(RR_CHAMPIONS_NAME + r.competition());
                block.add(champions).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                        .padLeft(UiTheme.space("md")).row();
            } else {
                block.add(prose(LanguageModLoader.getValue("nat10_unfinished"), "text.secondary")).left()
                        .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md"))
                        .row();
            }
            boolean goals = table.goalsDecide();
            block.add(prose(LanguageModLoader.format("nat10_rule_points", table.pointsForWin()) + " "
                    + LanguageModLoader.getValue(goals ? "nat10_rule_goals" : "nat10_rule_shared"), "text.secondary"))
                    .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("md")).row();
            for (WorldCupView.Group g : WorldCupView.of(r, today).groups()) {
                for (WorldCupView.Line l : g.lines()) {
                    block.add(line(l)).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                            .padLeft(UiTheme.space("md")).row();
                }
            }
            content.add(block).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }
    }

    private static VisTable rrTable(Tournament.Result r, RoundRobinTable table) {
        VisTable t = new VisTable();
        t.add(CompetitionUi.header("", Align.left)).width(UiTheme.size("col.label")).left();
        for (String h : new String[] { "wc_col_p", "wc_col_w", "wc_col_d", "wc_col_l", "wc_col_f", "wc_col_a", "wc_col_pts" }) {
            t.add(CompetitionUi.header(LanguageModLoader.getValue(h), Align.right)).width(UiTheme.size("col.short")).right();
        }
        t.row();
        for (RoundRobinTable.Line l : table.lines()) {
            Tournament.Row row = l.row();
            VisTable name = new VisTable();
            name.add(new WrapLabel(CallUps.countryName(row.country()))).left();
            if (l.shared()) {
                VisLabel mark = prose(LanguageModLoader.getValue("nat10_shared_tag"), "state.winner");
                mark.setName(RR_SHARED_NAME + r.competition() + "-" + row.country());
                name.add(mark).left().padLeft(UiTheme.space("xs"));
            }
            t.add(name).width(UiTheme.size("col.label")).left();
            for (int v : new int[] { row.played(), row.won(), row.drawn(), row.lost(), row.goalsFor(), row.goalsAgainst(),
                    row.points() }) {
                t.add(new WrapLabel(String.valueOf(v), Align.right)).width(UiTheme.size("col.short")).right();
            }
            t.row();
        }
        return t;
    }

    /** "Your men": the called-up men of the player's club, their side, played or not */
    private void yourMen(SaveGame save, WorldCupView view, float pad) {
        Club club = save.getCurrentClub();
        List<String> lines = new ArrayList<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getWorldCupSide() != null) {
                    lines.add(LanguageModLoader.format(p.isWorldCupPlayed() ? "wc_man_played" : "wc_man_squad",
                            TournamentCallUps.full(p), CallUps.countryName(p.getWorldCupSide())));
                }
            }
        }
        VisTable card = new VisTable(true);
        card.setName(MEN_NAME);
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("wc_men"))).growX().left().row();
        if (lines.isEmpty()) {
            card.add(prose(LanguageModLoader.getValue("wc_men_none"), "text.secondary")).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
        }
        for (String l : lines) {
            card.add(prose(l, "text.primary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("md")).row();
        }
        content.add(card).padLeft(pad).padTop(UiTheme.space("md")).left().row();
    }

    private static VisTable table(WorldCupView.Group g) {
        VisTable t = new VisTable();
        t.add(CompetitionUi.header("", Align.left)).width(UiTheme.size("col.label")).left();
        for (String h : new String[] { "wc_col_p", "wc_col_w", "wc_col_d", "wc_col_l", "wc_col_f", "wc_col_a", "wc_col_pts" }) {
            t.add(CompetitionUi.header(LanguageModLoader.getValue(h), Align.right)).width(UiTheme.size("col.short")).right();
        }
        t.row();
        for (Tournament.Row r : g.table()) {
            t.add(new WrapLabel(CallUps.countryName(r.country()))).width(UiTheme.size("col.label")).left();
            for (int v : new int[] { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst(), r.points() }) {
                t.add(new WrapLabel(String.valueOf(v), Align.right)).width(UiTheme.size("col.short")).right();
            }
            t.row();
        }
        return t;
    }

    /** one match: the result once played, else the day and venue (sides "to be decided" while unknown) */
    private static VisLabel line(WorldCupView.Line l) {
        String home = l.home() == null ? LanguageModLoader.getValue("wc_tbd") : CallUps.countryName(l.home());
        String away = l.away() == null ? LanguageModLoader.getValue("wc_tbd") : CallUps.countryName(l.away());
        String text;
        if (l.played()) {
            text = LanguageModLoader.format("wc_result", l.date().toString(), home, l.homeGoals(), l.awayGoals(), away);
            if (l.lots()) {
                text += " " + LanguageModLoader.format("wc_lots", CallUps.countryName(l.winner()));
            } else if (l.replay()) {
                text += " " + LanguageModLoader.getValue("wc_replay");
            } else if (l.extraTime()) {
                text += " " + LanguageModLoader.getValue("wc_aet");
            }
        } else {
            text = LanguageModLoader.format("wc_fixture", l.date().toString(), home, away, l.venue() == null ? "" : l.venue());
        }
        VisLabel label = prose(text, l.played() ? "text.primary" : "text.secondary");
        label.setName(LINE_NAME + l.id());
        return label;
    }

    private static String stageTitle(String stage) {
        switch (stage) {
        case "quarter-final":
            return LanguageModLoader.getValue("wc_stage_quarter_final");
        case "semi-final":
            return LanguageModLoader.getValue("wc_stage_semi_final");
        case "third-place":
            return LanguageModLoader.getValue("wc_stage_third_place");
        default:
            return LanguageModLoader.getValue("wc_stage_final");
        }
    }

    private static VisLabel prose(String text, String color) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        return label;
    }
}

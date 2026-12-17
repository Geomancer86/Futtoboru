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
import com.rndmodgames.futtoboru.engine.internationals.QualifyingGroups;
import com.rndmodgames.futtoboru.engine.internationals.RoundRobinTable;
import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps;
import com.rndmodgames.futtoboru.engine.internationals.WorldCupView;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.national.NationalUx;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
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
    /** UXP-30: the headline card, its primary button, its why line and its next-tie row */
    public static final String HEAD_NAME = "wc-head";
    public static final String PRIMARY_NAME = "wc-primary";
    public static final String WHY_NAME = "wc-why";
    public static final String NEXT_NAME = "wc-next";

    private static final String[] FORM_KEYS = { "nat23_form_1", "nat23_form_2", "nat23_form_3", "nat23_form_4", "nat23_form_5" };

    private final Game game;
    private final VisTable content = new VisTable(false);
    /** a test's own tournament in place of the loaded data's */
    private Tournament.Result override;
    private MainMenuManager menuManager;
    /** the cards of the page being built, set side by side where the window is wide */
    private CardFlow flow;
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

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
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
            content.add(new EmptyState(LanguageModLoader.getValue("wc_none"), LanguageModLoader.getValue("uxp30_wc_none_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("uxp30_wc_none_go"),
                    () -> menuManager.setActiveMainScreen(GameScreenId.COMPETITIONS))).padLeft(pad).padTop(pad).left().row();
            return;
        }
        LocalDate today = save.getGameDate().toLocalDate();
        flow = new CardFlow(UiTheme.space("sm")).columnCap(640f);
        if (cup.roundRobin()) {
            roundRobins(save, today, pad);
            content.add(flow).padLeft(pad).padTop(UiTheme.space("md")).left().growX().row();
            content.add().height(UiTheme.space("lg")).row();
            return; // only round-robins in the data: their tables are the page
        }
        WorldCupView view = WorldCupView.of(cup, today);
        content.add(prose(view.started() ? LanguageModLoader.format("wc_intro_on", com.rndmodgames.localization.GameFormat.mediumDate(view.opens()))
                : LanguageModLoader.format("wc_intro_before", com.rndmodgames.localization.GameFormat.mediumDate(view.opens())), "text.secondary")).padLeft(pad)
                .row();
        if (view.winner() != null) {
            VisLabel champions = prose(LanguageModLoader.format("wc_champions", CallUps.countryName(view.winner()),
                    CallUps.countryName(view.runnerUp())), "state.winner");
            champions.setName(CHAMPIONS_NAME);
            content.add(champions).padLeft(pad).padTop(UiTheme.space("xs")).row();
        }
        headline(save, view, today);
        yourMen(save, view, pad);
        for (WorldCupView.Group g : view.groups()) {
            VisTable card = NationalUx.card(GROUP_NAME + g.name(), LanguageModLoader.format(view.secondStageGroup(g.name()) ? "wc_group2" : "wc_group", g.name()));
            card.add(table(g)).left().padTop(UiTheme.space("xxs")).row();
            for (WorldCupView.Line l : g.lines()) {
                card.add(line(l)).left().growX().minWidth(WrapLabel.narrowest()).row();
            }
            flow.with(card);
        }
        for (WorldCupView.Stage s : view.stages()) {
            VisTable card = NationalUx.card(STAGE_NAME + s.stage(), stageTitle(s.stage()));
            for (WorldCupView.Line l : s.lines()) {
                card.add(line(l)).left().growX().minWidth(WrapLabel.narrowest()).row();
            }
            flow.with(card);
        }
        roundRobins(save, today, pad);
        content.add(flow).padLeft(pad).padTop(UiTheme.space("md")).left().growX().row();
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
            VisTable block = NationalUx.card(RR_NAME + r.competition(), r.name(today));
            block.add(rrTable(r, table)).left().padTop(UiTheme.space("xxs")).row();
            if (table.complete()) {
                List<String> names = new ArrayList<>();
                table.champions().forEach(c -> names.add(CallUps.countryName(c)));
                VisLabel champions = prose(table.sharedTitle()
                        ? LanguageModLoader.format("nat10_shared", String.join(", ", names))
                        : LanguageModLoader.format("nat10_champions", String.join(", ", names)), "state.winner");
                champions.setName(RR_CHAMPIONS_NAME + r.competition());
                block.add(champions).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX()
                        .row();
            } else {
                NationalUx.line(block, LanguageModLoader.getValue("nat10_unfinished"), "text.secondary");
            }
            boolean goals = table.goalsDecide();
            NationalUx.line(block, LanguageModLoader.format("nat10_rule_points", table.pointsForWin()) + " "
                    + LanguageModLoader.getValue(goals ? "nat10_rule_goals" : "nat10_rule_shared"), "text.secondary");
            if (QualifyingGroups.decidesByPlayOff(DatabaseLoader.getInstance().getGameData(), r.competition())) {
                NationalUx.line(block, LanguageModLoader.getValue("nat66q_rule_play_off"), "text.secondary");
            }
            WorldCupView rounds = WorldCupView.of(r, today);
            for (WorldCupView.Group g : rounds.groups()) {
                for (WorldCupView.Line l : g.lines()) {
                    block.add(line(l)).left().growX().minWidth(WrapLabel.narrowest()).row();
                }
            }
            for (WorldCupView.Stage s : rounds.stages()) { // NAT66C-01b: the leaders' play-off
                NationalUx.line(block, stageTitle(s.stage()), "text.primary");
                for (WorldCupView.Line l : s.lines()) {
                    block.add(line(l)).left().growX().minWidth(WrapLabel.narrowest()).row();
                }
            }
            flow.with(block);
        }
    }

    private VisTable rrTable(Tournament.Result r, RoundRobinTable table) {
        VisTable t = new VisTable();
        t.add(CompetitionUi.header("", Align.left)).width(UiTheme.size("col.label")).left();
        for (String h : new String[] { "wc_col_p", "wc_col_w", "wc_col_d", "wc_col_l", "wc_col_f", "wc_col_a", "wc_col_pts" }) {
            t.add(CompetitionUi.header(LanguageModLoader.getValue(h), Align.right)).width(UiTheme.size("col.short")).right();
        }
        t.row();
        for (RoundRobinTable.Line l : table.lines()) {
            Tournament.Row row = l.row();
            VisTable name = new VisTable();
            name.add(NationalUx.side(menuManager, row.country())).left();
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

    /** "Your men": the called-up men of the player's club as links, their side, played or not */
    private void yourMen(SaveGame save, WorldCupView view, float pad) {
        Club club = save.getCurrentClub();
        if (club == null) {
            return; // REV-NAT66: a desk-only manager has no club men; his squad is named at the national desk
        }
        VisTable card = NationalUx.card(MEN_NAME, LanguageModLoader.getValue("wc_men"));
        int count = 0;
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getWorldCupSide() != null) {
                    count++;
                    NationalUx.row(card, EntityLink.toPlayer(menuManager, p, TournamentCallUps.full(p)),
                            NationalUx.piece(LanguageModLoader.getValue(p.isWorldCupPlayed() ? "uxp30_man_played"
                                    : "uxp30_man_squad"), "text.secondary"),
                            NationalUx.side(menuManager, p.getWorldCupSide()));
                }
            }
        }
        if (count == 0) {
            NationalUx.line(card, LanguageModLoader.getValue("wc_men_none"), "text.secondary");
            NationalUx.line(card, LanguageModLoader.getValue("uxp30_wc_men_why"), "text.secondary");
        } else {
            NationalUx.line(card, LanguageModLoader.format("uxp30_wc_men_cost", count, club.getName()), "text.secondary");
        }
        flow.with(card);
    }

    /** UXP-30: the side the career follows: its post, else its club's country */
    private static String followed(SaveGame save) {
        String country = NationalJob.country(save);
        if (country == null && save.getCurrentClub() != null && save.getCurrentClub().getCountry() != null) {
            country = save.getCurrentClub().getCountry().getDataId();
        }
        return country;
    }

    private static boolean in(WorldCupView.Line l, String country) {
        return country.equals(l.home()) || country.equals(l.away());
    }

    /** the first card: where the followed side stands, what it needs, its next tie, and the one button */
    private void headline(SaveGame save, WorldCupView view, LocalDate today) {
        String country = followed(save);
        boolean post = NationalJob.country(save) != null;
        WorldCupView.Group group = null;
        if (country != null) {
            for (WorldCupView.Group g : view.groups()) {
                for (Tournament.Row r : g.table()) {
                    if (r.country().equals(country)) {
                        group = g;
                    }
                }
            }
        }
        String side = country == null ? "" : CallUps.countryName(country);
        VisTable card = NationalUx.card(HEAD_NAME, LanguageModLoader.format("uxp30_wc_head", side));
        String why;
        if (group == null) {
            NationalUx.line(card, LanguageModLoader.format("uxp30_wc_absent", side), "text.primary");
            why = LanguageModLoader.getValue("uxp30_wc_absent_why");
        } else {
            List<Tournament.Row> table = group.table();
            int pos = 0;
            Tournament.Row mine = null;
            for (int i = 0; i < table.size(); i++) {
                if (table.get(i).country().equals(country)) {
                    pos = i + 1;
                    mine = table.get(i);
                }
            }
            int size = table.size();
            int stars = size < 2 || mine.played() == 0 ? 3 : 5 - Math.round((pos - 1) * 4f / (size - 1));
            String word = LanguageModLoader.getValue(FORM_KEYS[stars - 1]);
            // NAT66B-01: before a ball is kicked every side is level: no "3 of 4 with 0 points from 0 played"
            NationalUx.line(card, (mine.played() == 0 ? LanguageModLoader.format("nat66b_wc_unplayed", side, group.name())
                    : LanguageModLoader.format("uxp30_wc_stand", side, pos, size, group.name(), mine.points(), mine.played())
                            + " " + PerceptionStars.withText(word, PerceptionStars.whole(stars))), "text.primary");
            int advance = advancing(view);
            boolean done = table.stream().allMatch(r -> r.played() >= size - 1);
            boolean knockout = view.stages().stream().anyMatch(st -> st.lines().stream().anyMatch(l -> l.home() != null));
            if (advance > 0 && done && knockout) {
                boolean through = view.stages().stream().anyMatch(st -> st.lines().stream().anyMatch(l -> in(l, country)));
                // REV-NAT66: through the groups but beaten in a knockout round: say it went out
                boolean beaten = through && nextTie(view, country) == null && view.stages().stream()
                        .flatMap(st -> st.lines().stream()).filter(l -> in(l, country) && l.played())
                        .reduce((a, b) -> b).map(l -> l.winner() != null && !country.equals(l.winner())).orElse(false);
                NationalUx.line(card, LanguageModLoader.format(through && !beaten ? "uxp30_wc_through" : "uxp30_wc_out", side),
                        through && !beaten ? "state.winner" : "text.secondary");
            } else if (advance > 0) {
                NationalUx.line(card, LanguageModLoader.format("uxp30_wc_need", advance, size - 1 - mine.played(),
                        LanguageModLoader.getValue(pos <= advance || mine.played() == 0 ? "uxp30_wc_need_in" : "uxp30_wc_need_out")),
                        "text.secondary");
            }
            WorldCupView.Line next = nextTie(view, country);
            if (next != null) {
                String other = country.equals(next.home()) ? next.away() : next.home();
                VisLabel when = NationalUx.piece(LanguageModLoader.format("uxp30_wc_next", com.rndmodgames.localization.GameFormat.mediumDate(next.date())),
                        "text.primary");
                when.setName(NEXT_NAME);
                NationalUx.row(card, when, other == null
                        ? NationalUx.piece(LanguageModLoader.getValue("wc_tbd"), "text.secondary")
                        : NationalUx.side(menuManager, other),
                        NationalUx.piece(next.venue() == null ? "" : next.venue(), "text.secondary"));
            }
            why = LanguageModLoader.getValue(post ? "uxp30_wc_why_post" : "uxp30_wc_why_nopost");
            if (next == null) {
                why = ""; // REV-NAT66: no tie to name a squad for
            }
        }
        VisLabel whyLabel = NationalUx.prose(why, "text.secondary");
        whyLabel.setName(WHY_NAME);
        card.add(whyLabel).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        if (menuManager != null) {
            card.add(NationalUx.primary(PRIMARY_NAME, LanguageModLoader.getValue("uxp30_wc_go"),
                    () -> menuManager.setActiveMainScreen(GameScreenId.NATIONAL_DESK))).left().row();
        }
        flow.with(card);
    }

    /** how many of a group go through: the sides of the first knockout round over the groups, from the data */
    private static int advancing(WorldCupView view) {
        if (view.groups().isEmpty() || view.stages().isEmpty()) {
            return 0;
        }
        return view.stages().get(0).lines().size() * 2 / view.groups().size();
    }

    /** the first match not yet played of {@code country}, groups first */
    private static WorldCupView.Line nextTie(WorldCupView view, String country) {
        for (WorldCupView.Group g : view.groups()) {
            for (WorldCupView.Line l : g.lines()) {
                if (!l.played() && in(l, country)) {
                    return l;
                }
            }
        }
        for (WorldCupView.Stage st : view.stages()) {
            for (WorldCupView.Line l : st.lines()) {
                if (!l.played() && l.home() != null && in(l, country)) {
                    return l;
                }
            }
        }
        return null;
    }

    private VisTable table(WorldCupView.Group g) {
        VisTable t = new VisTable();
        t.add(CompetitionUi.header("", Align.left)).width(UiTheme.size("col.label")).left();
        for (String h : new String[] { "wc_col_p", "wc_col_w", "wc_col_d", "wc_col_l", "wc_col_f", "wc_col_a", "wc_col_pts" }) {
            t.add(CompetitionUi.header(LanguageModLoader.getValue(h), Align.right)).width(UiTheme.size("col.short")).right();
        }
        t.row();
        for (Tournament.Row r : g.table()) {
            t.add(NationalUx.side(menuManager, r.country())).width(UiTheme.size("col.label")).left();
            for (int v : new int[] { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst(), r.points() }) {
                t.add(new WrapLabel(String.valueOf(v), Align.right)).width(UiTheme.size("col.short")).right();
            }
            t.row();
        }
        return t;
    }

    /** one match: the day, the two sides as links and the result once played, else the venue (sides "to be decided") */
    private VisTable line(WorldCupView.Line l) {
        VisLabel home = l.home() == null ? NationalUx.piece(LanguageModLoader.getValue("wc_tbd"), "text.secondary")
                : NationalUx.side(menuManager, l.home());
        VisLabel away = l.away() == null ? NationalUx.piece(LanguageModLoader.getValue("wc_tbd"), "text.secondary")
                : NationalUx.side(menuManager, l.away());
        String color = l.played() ? "text.primary" : "text.secondary";
        VisTable out = new VisTable();
        String tail;
        VisLabel middle;
        if (l.played()) {
            middle = NationalUx.piece(l.homeGoals() + "-" + l.awayGoals(), color);
            tail = l.lots() ? LanguageModLoader.format("wc_lots", CallUps.countryName(l.winner()))
                    : l.replay() ? LanguageModLoader.getValue("wc_replay")
                            : l.extraTime() ? LanguageModLoader.getValue("wc_aet") : "";
        } else {
            middle = NationalUx.piece(LanguageModLoader.getValue("uxp30_wc_v"), color);
            tail = l.venue() == null ? "" : l.venue();
        }
        NationalUx.row(out, NationalUx.piece(com.rndmodgames.localization.GameFormat.mediumDate(l.date()) + ":", color), home, middle, away,
                NationalUx.piece(tail, "text.secondary"));
        out.setName(LINE_NAME + l.id());
        return out;
    }

    private static String stageTitle(String stage) {
        switch (stage) {
        case "round-of-16":
            return LanguageModLoader.getValue("wc_stage_round_of_16");
        case "quarter-final":
            return LanguageModLoader.getValue("wc_stage_quarter_final");
        case "semi-final":
            return LanguageModLoader.getValue("wc_stage_semi_final");
        case "play-off":
            return LanguageModLoader.getValue("wc_stage_play_off");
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

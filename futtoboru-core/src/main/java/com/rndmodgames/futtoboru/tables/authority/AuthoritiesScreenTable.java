package com.rndmodgames.futtoboru.tables.authority;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.function.BiFunction;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MC-05 (D58 rail 5): the governing bodies of the game's world, from the law-makers down to the leagues, each with
 * its founding date, its country and the competitions it runs; every body, country and competition is a link. A body
 * chosen from the list shows its own page (its parent, the bodies under it, its competitions). All of it reads the
 * data ({@link AuthorityDirectory}), so a second country's bodies appear when its data is loaded.
 *
 * @author Geomancer86
 */
public class AuthoritiesScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String ROW_NAME = "authorities-row-";
    public static final String ALL_BUTTON = "authorities-all";
    /** UXP-27: the action card, its primary button and its why line */
    public static final String CARD_NAME = "au-actions";
    public static final String PRIMARY_NAME = "au-primary";
    public static final String WHY_NAME = "au-primary-why";
    private static final int COMPETITION_COLUMNS = 3;

    private final Game game;
    private MainMenuManager menuManager;
    private final VisTable content = new VisTable(false);

    public AuthoritiesScreenTable(Game parent) {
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

    /** rebuilds the page from the data and the game; {@code selected} null shows the whole tree */
    public void updateDynamicComponents(Authority selected) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        if (save != null && save.getGameDate() != null && menuManager != null) { // UXP-27
            content.add(card(save)).left().padLeft(UiTheme.space("sm")).padTop(UiTheme.space("sm")).row();
        }
        // UXP-27: the bodies tree and the page of the bodies' competitions side by side where the window is wide
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(780f);
        content.add(flow).growX().padLeft(UiTheme.space("sm")).padRight(UiTheme.space("sm"))
                .padTop(UiTheme.space("sm")).row();
        if (selected == null && save != null && save.getGameDate() != null) { // GBH-05: the bodies as of today
            java.time.LocalDate today = save.getGameDate().toLocalDate();
            flow.with(new BodiesTreeTable(Meetings.data(), today, body -> Meetings.clubsOf(save, body, today),
                    (club, text) -> EntityLink.toClub(menuManager, club, text),
                    (body, office) -> com.rndmodgames.futtoboru.engine.era.OfficeHolders.holderOf(save, Meetings.data(),
                            body, office, today, Futtoboru.randomOf((Futtoboru) game)),
                    body -> blocLines(save, body, today, Futtoboru.randomOf((Futtoboru) game)))
                .withLobbying(lobbying(save, today, Futtoboru.randomOf((Futtoboru) game)))
                .withFormatting(formatting(save, today, Futtoboru.randomOf((Futtoboru) game),
                        ((Futtoboru) game).getGameEngine() != null
                                ? ((Futtoboru) game).getGameEngine().getMessageManager() : null)));
        }
        flow.with(page(db.getAuthorities(), db.getCompetitions(), selected, menuManager,
                (competition, text) -> competitionLink(menuManager, save, competition, text)));
    }

    /** UXP-27: the primary: your club's body and its next meeting (the Authority page holds the motions) */
    private VisTable card(SaveGame save) {
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        com.rndmodgames.futtoboru.engine.era.MeetingCard meeting = com.rndmodgames.futtoboru.engine.era.MeetingCard.of(save);
        String label;
        String why;
        String tip;
        com.rndmodgames.futtoboru.menu.GameScreenId go = com.rndmodgames.futtoboru.menu.GameScreenId.AUTHORITY;
        if (club == null) {
            label = LanguageModLoader.getValue("uxp27_au_board");
            why = LanguageModLoader.getValue("uxp27_au_why_board");
            tip = "tip_uxp27_au_board";
            go = com.rndmodgames.futtoboru.menu.GameScreenId.JOB_BOARD;
        } else {
            League league = com.rndmodgames.futtoboru.engine.committee.CommitteeManager.leagueOf(save, club);
            String body = league != null && league.getName() != null ? league.getName() : club.getName();
            if (meeting != null && meeting.next() != null) {
                String date = GameFormat.mediumDate(meeting.next());
                label = LanguageModLoader.format("uxp27_au_meeting", meeting.bodyName(), date);
                why = LanguageModLoader.format("uxp27_au_why_meeting", body, meeting.bodyName(), date,
                        meeting.motions().size());
                tip = "tip_uxp27_au_meeting";
            } else {
                label = LanguageModLoader.getValue("uxp27_au_dealings");
                why = LanguageModLoader.format("uxp27_au_why_dealings", body);
                tip = "tip_uxp27_au_dealings";
            }
        }
        com.rndmodgames.futtoboru.menu.GameScreenId target = go;
        return com.rndmodgames.futtoboru.tables.jobs.JobsActions.card(CARD_NAME, PRIMARY_NAME, WHY_NAME, label, tip, why,
                () -> menuManager.openMenuEntry(target));
    }

    /** ASM-17: the player-president's format form: offered at a body he chairs, tabled through the bloc vote */
    static BodiesTreeTable.Formatting formatting(SaveGame save, java.time.LocalDate today,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng,
            com.rndmodgames.futtoboru.engine.messages.MessageManager messages) {
        return new BodiesTreeTable.Formatting() {
            @Override
            public boolean offered(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body) {
                return com.rndmodgames.futtoboru.engine.era.FormatProposal.mayTable(save, body, today);
            }

            @Override
            public int current(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body) {
                return com.rndmodgames.futtoboru.engine.era.FormatProposal.currentSize(save, body, today);
            }

            @Override
            public int fromYear() {
                return com.rndmodgames.futtoboru.engine.era.FormatProposal.nextYear(today);
            }

            @Override
            public java.util.List<String> forecast(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body,
                    int size, int sections, int up, int down) {
                return com.rndmodgames.futtoboru.engine.era.FormatProposal.forecastOf(save, body, today, size, sections,
                        up, down);
            }

            @Override
            public java.util.List<String> effects(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body,
                    int size, int sections, int up, int down) {
                return com.rndmodgames.futtoboru.engine.era.FormatProposal.effectsOf(save, body, today, size, sections,
                        up, down);
            }

            @Override
            public String table(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, int size, int sections,
                    int up, int down) {
                com.rndmodgames.futtoboru.engine.era.FormatProposal.Outcome o = com.rndmodgames.futtoboru.engine.era.FormatProposal
                        .tableFor(save, body, today, rng, messages, size, sections, up, down);
                return o.letter() != null ? o.letter().getPlainTextMessage() : LanguageModLoader.getValue(o.reason());
            }
        };
    }

    /** ASM-06: the player's lobby actions toward a bloc of a body: take one, and the forecast above moves with a why line. */
    static BodiesTreeTable.Lobbying lobbying(SaveGame save, java.time.LocalDate today,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (com.rndmodgames.futtoboru.engine.era.Lobby.Action a : com.rndmodgames.futtoboru.engine.era.Lobby.playerActions()) {
            ids.add(a.id());
        }
        return new BodiesTreeTable.Lobbying() {
            @Override
            public java.util.List<String> actions() {
                return ids;
            }

            @Override
            public boolean can(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, String bloc,
                    String action) {
                return com.rndmodgames.futtoboru.engine.era.Lobby.can(save, action(action), body.id(), bloc, today);
            }

            @Override
            public String take(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, String bloc,
                    String action) {
                return com.rndmodgames.futtoboru.engine.era.Lobby.take(save, action(action), body.id(), bloc, "bloc",
                        today, rng, save.getGameDate()).why();
            }

            private com.rndmodgames.futtoboru.engine.era.Lobby.Action action(String id) {
                return com.rndmodgames.futtoboru.engine.era.Lobby.Action.valueOf(id.toUpperCase(java.util.Locale.ROOT));
            }
        };
    }

    /**
     * ASM-03: one "bloc id|text" line per bloc of the body's country that has member clubs ("The big clubs: 5 clubs");
     * ASM-05: then, per office with a vote due, the forecast per bloc, and the last vote's result per bloc with its why.
     */
    static java.util.List<String> blocLines(SaveGame save,
            com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, java.time.LocalDate day,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng) {
        java.util.List<String> out = blocLines(save, body, day);
        if (save != null && rng != null) {
            for (com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office o : body.offices()) {
                out.addAll(voteLines(save, Meetings.data(), body, o, day, rng));
            }
            out.addAll(com.rndmodgames.futtoboru.engine.era.Promises.lines(save, body.id())); // ASM-07: promises and their why
        }
        return out;
    }

    /** ASM-05: the forecast of an office's next vote per group, then its last vote per group with the why ("id|text"). */
    static java.util.List<String> voteLines(SaveGame save, com.rndmodgames.futtoboru.system.data.LivingHistoryData data,
            com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body,
            com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office office, java.time.LocalDate day,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng) {
        java.util.List<String> out = new java.util.ArrayList<>();
        String post = com.rndmodgames.futtoboru.engine.era.OfficeHolders.word("gbh_office_", office.id());
        com.rndmodgames.futtoboru.engine.era.OfficeHolders.Forecast f = com.rndmodgames.futtoboru.engine.era.OfficeHolders
                .forecast(save, data, body, office, day, rng);
        if (f != null && !f.stances().isEmpty()) {
            out.add("forecast-" + office.id() + "|" + LanguageModLoader.format("asm_forecast_head", post,
                    GameFormat.mediumDate(f.day())));
            for (com.rndmodgames.futtoboru.engine.era.BlocVote.Stance st : f.stances()) {
                double known = com.rndmodgames.futtoboru.engine.era.Needs.knowledge(save, st.group().id(), day);
                out.add("forecast-" + office.id() + "-" + st.group().id() + "|"
                        + com.rndmodgames.futtoboru.engine.era.BlocVote.forecastText(st, f.options(), known));
            }
        }
        com.rndmodgames.futtoboru.engine.era.BlocVote.Saved last = com.rndmodgames.futtoboru.engine.era.OfficeHolders
                .lastVote(save, body, office);
        if (last != null) {
            out.add("vote-" + office.id() + "|" + LanguageModLoader.format("asm_vote_head", post,
                    GameFormat.mediumDate(last.day()), last.winner()));
            for (com.rndmodgames.futtoboru.engine.era.BlocVote.SavedGroup g : last.groups()) {
                out.add("vote-" + office.id() + "-" + g.id() + "|"
                        + com.rndmodgames.futtoboru.engine.era.BlocVote.whyText(g, last.winner()));
            }
        }
        return out;
    }

    /** ASM-03/04: the bloc lines alone. */
    static java.util.List<String> blocLines(SaveGame save,
            com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, java.time.LocalDate day) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (save == null || body.offices().isEmpty()) {
            return out;
        }
        String country = AuthorityOverview.countryOf(Meetings.data(), body, day,
                id -> DatabaseLoader.getInstance().getCountryByDataId(id));
        for (String bloc : com.rndmodgames.futtoboru.engine.era.Blocs.kinds(country, day)) {
            int n = com.rndmodgames.futtoboru.engine.era.Blocs.members(save, country, bloc, day).size();
            if (n > 0) {
                String name = com.rndmodgames.futtoboru.engine.era.OfficeHolders.word("asm_bloc_", bloc);
                java.util.Map<String, Double> needs = com.rndmodgames.futtoboru.engine.era.Needs.of(save, country, bloc, day);
                String top = com.rndmodgames.futtoboru.engine.era.Needs.top(needs); // ASM-04: its top need, words + stars
                out.add(bloc + "|" + (top == null ? LanguageModLoader.format("asm_bloc_line", name, n)
                        : LanguageModLoader.format("asm_bloc_line_needs", name, n,
                                com.rndmodgames.futtoboru.engine.era.Needs.words(top, needs.get(top),
                                        com.rndmodgames.futtoboru.engine.era.Needs.knowledge(save, bloc, day)))));
            }
        }
        return out;
    }

    /** the game's own object for a data competition: its league or cup, then the competition itself for a cup */
    static VisLabel competitionLink(MainMenuManager menu, SaveGame save, Competition competition, String text) {
        String dataId = competition.getDataId();
        if (save != null && dataId != null) {
            for (League league : Leagues.all(save)) {
                if (dataId.equals(Leagues.dataIdOf(save, league))) {
                    return EntityLink.toLeague(menu, league, text);
                }
            }
            if (save.getAllCups() != null) {
                for (Competition cup : save.getAllCups()) {
                    if (cup != null && dataId.equals(cup.getDataId())) {
                        return EntityLink.toCup(menu, cup, text);
                    }
                }
            }
        }
        return new WrapLabel(text); // not in this game: named, not a link
    }

    /** the page for the given data: the tree, or the body {@code selected}; no game, no screen state */
    public static VisTable page(List<Authority> authorities, List<Competition> competitions, Authority selected,
            MainMenuManager menu, BiFunction<Competition, String, VisLabel> competitionLink) {
        VisTable page = new VisTable();
        page.top().left();
        page.defaults().left();
        float pad = UiTheme.space("sm");
        page.add(CompetitionUi.title(LanguageModLoader.getValue("authorities_title"))).padLeft(pad).padTop(pad).row();
        if (authorities == null || authorities.isEmpty()) {
            page.add(CompetitionUi.dim(LanguageModLoader.getValue("authorities_none"))).padLeft(pad).row();
            return page;
        }
        if (selected != null) {
            page.add(detail(authorities, competitions, selected, menu, competitionLink)).padLeft(pad).left().row();
            return page;
        }
        page.add(CompetitionUi.dim(LanguageModLoader.getValue("authorities_intro"))).padLeft(pad).padBottom(pad).row();
        int index = 0;
        for (AuthorityDirectory.Entry entry : AuthorityDirectory.hierarchy(authorities, competitions)) {
            VisTable row = new VisTable();
            row.defaults().left();
            Authority a = entry.authority();
            row.add().width(entry.depth() * UiTheme.size("col.mid") / 2f);
            VisLabel name = EntityLink.toAuthority(menu, a, a.getName());
            name.setName(ROW_NAME + index++);
            // FIX-UXWALK: a long body name ("Confederation of North, Central America and Caribbean...") wraps in its
            // column instead of running under the country
            name.setWrap(true);
            row.add(name).width(UiTheme.size("col.xwide")).left().top();
            row.add(EntityLink.toCountry(menu, a.getCountry(), AuthorityDirectory.countryName(a.getCountry())))
                .width(UiTheme.size("col.label")).left();
            row.add(CompetitionUi.dim(founded(a))).left();
            page.add(row).padLeft(pad).padTop(UiTheme.space("xs")).left().row();
            if (!entry.competitions().isEmpty()) {
                page.add(competitions(entry.competitions(), competitionLink, entry.depth() + 1))
                    .padLeft(pad).left().row();
            }
        }
        page.add().height(UiTheme.space("lg")).row();
        return page;
    }

    private static VisTable competitions(List<Competition> list, BiFunction<Competition, String, VisLabel> link,
            int depth) {
        VisTable t = new VisTable(true);
        t.defaults().left();
        t.add().width(depth * UiTheme.size("col.mid") / 2f);
        // FIX-AUTHWIDTH: a body running many competitions (the Football League, 1965) wraps into rows of three
        // columns instead of one row wider than the window; a long name wraps in its column
        int i = 0;
        for (Competition c : list) {
            VisLabel l = link.apply(c, c.getName() == null ? "" : c.getName());
            l.setWrap(true);
            t.add(l).width(UiTheme.size("col.club")).left().top();
            if (++i % COMPETITION_COLUMNS == 0 && i < list.size()) {
                t.row();
                t.add().width(depth * UiTheme.size("col.mid") / 2f);
            }
        }
        return t;
    }

    private static VisTable detail(List<Authority> all, List<Competition> competitions, Authority a,
            MainMenuManager menu, BiFunction<Competition, String, VisLabel> competitionLink) {
        VisTable t = new VisTable();
        t.defaults().left();
        float gap = UiTheme.space("xs");
        VisTextButton back = new VisTextButton(LanguageModLoader.getValue("authorities_all"));
        back.setName(ALL_BUTTON);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                EntityLink.openAuthority(menu, null);
            }
        });
        t.add(back).left().padBottom(UiTheme.space("sm")).row();
        t.add(CompetitionUi.heading(a.getName() == null ? "" : a.getName())).growX().row();
        fact(t, "authorities_short", new WrapLabel(a.getShortName() == null ? "-" : a.getShortName()), gap);
        fact(t, "authorities_founded", new WrapLabel(founded(a)), gap);
        fact(t, "authorities_country",
            EntityLink.toCountry(menu, a.getCountry(), AuthorityDirectory.countryName(a.getCountry())), gap);
        fact(t, "authorities_parent", a.getParent() == null ? CompetitionUi.dim(LanguageModLoader.getValue("authorities_no_parent"))
            : EntityLink.toAuthority(menu, a.getParent(), a.getParent().getName()), gap);
        VisTable under = new VisTable(true);
        under.defaults().left();
        List<Authority> children = AuthorityDirectory.childrenOf(a, all);
        if (children.isEmpty()) {
            under.add(CompetitionUi.dim(LanguageModLoader.getValue("authorities_children_none")));
        }
        for (Authority child : children) {
            under.add(EntityLink.toAuthority(menu, child, child.getName()));
        }
        fact(t, "authorities_children", under, gap);
        List<Competition> runs = AuthorityDirectory.runBy(a, competitions);
        VisTable runTable = new VisTable(true);
        runTable.defaults().left();
        if (runs.isEmpty()) {
            runTable.add(CompetitionUi.dim(LanguageModLoader.getValue("authorities_runs_none")));
        }
        for (Competition c : runs) {
            runTable.add(competitionLink.apply(c, c.getName() == null ? "" : c.getName()));
        }
        fact(t, "authorities_runs", runTable, gap);
        return t;
    }

    private static void fact(VisTable t, String labelKey, Actor value, float gap) {
        t.add(CompetitionUi.dim(LanguageModLoader.getValue(labelKey))).width(UiTheme.size("col.label")).left().top()
            .padTop(gap);
        t.add(value).left().padTop(gap).row();
    }

    private static String founded(Authority a) {
        return a.getFoundingDate() == null ? "-"
            : GameFormat.mediumDate(a.getFoundingDate().toLocalDate());
    }
}

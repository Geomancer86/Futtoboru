package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-08a: the Statistics view of a division: top scorers, form over the last six, crowds, fouls (only where stored).
 * Built from {@link LeagueStatsData}; the section tables carry the names below for the layout test.
 */
public final class LeagueStatsView extends VisTable {

    public static final String SCORERS_NAME = "stats-scorers";
    public static final String FORM_NAME = "stats-form";
    public static final String CROWDS_NAME = "stats-crowds";
    public static final String DISCIPLINE_NAME = "stats-discipline";
    /** GP-08b: the per-team table, and a header cell's name prefix (+ the column's enum name) */
    public static final String NAME = "stats-view";
    public static final String TEAMS_NAME = "stats-teams";
    public static final String SORT_PREFIX = "stats-sort-";

    /** UXP-14: the primary action (filter to the player's club), the records card, the appearances and the rated column */
    public static final String FILTER_NAME = "stats-filter-mine";
    public static final String FILTER_WHY_NAME = "stats-filter-why";
    public static final String APPEARANCES_NAME = "stats-appearances";
    public static final String RECORDS_NAME = "stats-records";
    public static final String CARDS_NAME = "stats-cards";

    private final java.util.List<LeagueTeamStats.Row> teamRows;
    private final java.util.List<LeagueTeamStats.Col> teamCols;
    private final VisTable teamHolder = new VisTable();
    private LeagueTeamStats.Col sortBy;
    private final League league;
    private final LocalDate today;
    private final Club own;
    private final MainMenuManager menu;
    private final ClubJudges judges;
    private boolean mineOnly;

    public LeagueStatsView(League league, LocalDate today) {
        this(league, today, null, null, null);
    }

    /**
     * @param own  the player's club (the filter and its records), or null
     * @param menu where the links go, or null for plain names
     * @param game for the club's eyes that rate the men; null: no rating column
     */
    public LeagueStatsView(League league, LocalDate today, Club own, MainMenuManager menu, Futtoboru game) {
        super(true);
        setName(NAME);
        this.league = league;
        this.today = today;
        this.own = own;
        this.menu = menu;
        ClubJudges eyes = null;
        if (game != null && own != null && game.getSession() != null && game.getSession().getGame() != null) {
            eyes = ClubJudges.of(game.getSession().getGame(), own, Futtoboru.randomOf(game));
        }
        this.judges = eyes;
        this.teamRows = LeagueTeamStats.of(league, today);
        this.teamCols = LeagueTeamStats.columns(league, today);
        build();
    }

    /** UXP-14: true when the player's club plays in this division (the filter has something to narrow to) */
    private boolean ownInLeague() {
        return own != null && league != null && league.getLeagueClubs() != null && league.getLeagueClubs().contains(own);
    }

    public boolean mineOnly() {
        return mineOnly;
    }

    /** UXP-14: narrow every table to the player's club (or back to the whole division) */
    public void setMineOnly(boolean mine) {
        this.mineOnly = mine && ownInLeague();
        build();
    }

    private boolean shown(Club c) {
        return !mineOnly || c == own;
    }

    private void build() {
        clearChildren();
        top().left();
        defaults().left().growX();
        LeagueStatsData.Stats stats = LeagueStatsData.of(league, today);
        float pad = UiTheme.space("sm");
        float name = UiTheme.size("table.league.club");
        float num = UiTheme.size("table.league.club") * 0.5f;
        float gap = UiTheme.space("lg");

        // UXP-14: the primary action first: narrow everything to your club, with the why
        VisTable bar = new VisTable(true);
        String filterKey = mineOnly ? "uxp14_stats_all" : "uxp14_stats_mine";
        VisTextButton filter = new VisTextButton(LanguageModLoader.format(filterKey,
                own != null && own.getName() != null ? own.getName() : ""), CompetitionUi.PRIMARY);
        filter.setName(FILTER_NAME);
        filter.setDisabled(!ownInLeague());
        UiTooltips.whyOff(filter, "tip_uxp14_stats_off", mineOnly ? "tip_uxp14_stats_all" : "tip_uxp14_stats_mine");
        filter.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (ownInLeague()) {
                    setMineOnly(!mineOnly);
                }
            }
        });
        bar.add(filter).left();
        add(bar).padLeft(pad).padTop(UiTheme.space("xs")).left().fill(false, false).row();
        VisLabel why = CompetitionUi.dim(LanguageModLoader.getValue(!ownInLeague() ? "uxp14_stats_why_off"
                : mineOnly ? "uxp14_stats_why_on" : "uxp14_stats_why"));
        why.setName(FILTER_WHY_NAME);
        why.setWrap(true);
        add(why).padLeft(pad).padTop(UiTheme.space("xxs")).growX().minWidth(UiTheme.space("none"))
                .prefWidth(UiTheme.size("col.wide") * 2f).row();

        CardFlow cards = new CardFlow(gap);
        cards.setName(CARDS_NAME);

        VisTable teams = card(LanguageModLoader.getValue("stats_teams"));
        buildTeams();
        teams.add(teamHolder).left().fill(false, false).row();
        cards.with(teams);

        VisTable scorersCard = card(LanguageModLoader.getValue("stats_scorers"));
        java.util.List<LeagueStatsData.Scorer> scorers = mineOnly ? stats.scorersOf(own) : stats.scorers();
        if (scorers.isEmpty()) {
            none(scorersCard);
        } else {
            VisTable t = table(SCORERS_NAME);
            float[] w = { name, name, num, name };
            boolean rated = judges != null;
            row(t, true, w, rated ? new String[] { "stats_player", "stats_club", "stats_goals", "uxp14_stats_rated" }
                    : new String[] { "stats_player", "stats_club", "stats_goals" });
            for (LeagueStatsData.Scorer s : scorers) {
                t.add(playerCell(s.player(), s.name())).width(name).left().padRight(UiTheme.space("xs"));
                t.add(clubCell(s.club())).width(name).left().padRight(UiTheme.space("xs"));
                t.add(numberCell(String.valueOf(s.goals()))).width(num).right().padRight(UiTheme.space("xs"));
                if (rated) {
                    t.add(ratedCell(s.player())).width(name).left();
                }
                t.row();
            }
            scorersCard.add(t).left().fill(false, false).row();
        }
        cards.with(scorersCard);

        VisTable appsCard = card(LanguageModLoader.getValue("uxp14_stats_appearances"));
        java.util.List<LeagueStatsData.Appearance> apps = new java.util.ArrayList<>();
        for (LeagueStatsData.Appearance a : LeagueStatsData.appearances(league, today)) {
            if (shown(a.club())) {
                apps.add(a);
            }
        }
        if (apps.isEmpty()) {
            appsCard.add(CompetitionUi.dim(LanguageModLoader.getValue("uxp14_stats_apps_none"))).left().row();
        } else {
            VisTable t = table(APPEARANCES_NAME);
            float[] w = { name, name, num, name };
            boolean rated = judges != null;
            row(t, true, w, rated ? new String[] { "stats_player", "stats_club", "uxp14_stats_apps", "uxp14_stats_rated" }
                    : new String[] { "stats_player", "stats_club", "uxp14_stats_apps" });
            for (LeagueStatsData.Appearance a : apps) {
                t.add(playerCell(a.player(), a.name())).width(name).left().padRight(UiTheme.space("xs"));
                t.add(clubCell(a.club())).width(name).left().padRight(UiTheme.space("xs"));
                t.add(numberCell(String.valueOf(a.apps()))).width(num).right().padRight(UiTheme.space("xs"));
                if (rated) {
                    t.add(ratedCell(a.player())).width(name).left();
                }
                t.row();
            }
            appsCard.add(t).left().fill(false, false).row();
        }
        cards.with(appsCard);

        if (own != null) {
            cards.with(recordsCard(name));
        }

        VisTable formCard = card(LanguageModLoader.getValue("stats_form"));
        VisTable form = table(FORM_NAME);
        for (LeagueStatsData.Form f : stats.form()) {
            if (!shown(f.club())) {
                continue;
            }
            form.add(clubCell(f.club())).width(name).left();
            form.add(LeagueDetailScreenTable.formChips(f.results())).left().padLeft(UiTheme.space("sm")).row();
        }
        formCard.add(form).left().fill(false, false).row();
        cards.with(formCard);

        VisTable crowdsCard = card(LanguageModLoader.getValue("stats_crowds"));
        java.util.List<LeagueStatsData.Crowd> crowds = new java.util.ArrayList<>();
        for (LeagueStatsData.Crowd c : stats.crowds()) {
            if (shown(c.club())) {
                crowds.add(c);
            }
        }
        if (crowds.isEmpty()) {
            none(crowdsCard);
        } else {
            VisTable t = table(CROWDS_NAME);
            float[] w = { name, num, num, num };
            row(t, true, w, "stats_club", "stats_crowd_avg", "stats_crowd_high", "stats_crowd_low");
            for (LeagueStatsData.Crowd c : crowds) {
                row(t, false, w, clubName(c.club()), String.valueOf(c.average()), String.valueOf(c.highest()),
                        String.valueOf(c.lowest()));
            }
            crowdsCard.add(t).left().fill(false, false).row();
        }
        cards.with(crowdsCard);

        if (stats.hasDiscipline()) {
            VisTable fouls = card(LanguageModLoader.getValue("stats_discipline"));
            VisTable t = table(DISCIPLINE_NAME);
            float[] w = { name, num, num };
            row(t, true, w, "stats_club", "stats_fouls", "stats_fouls_per");
            for (LeagueStatsData.Fouls f : stats.fouls()) {
                if (!shown(f.club())) {
                    continue;
                }
                row(t, false, w, clubName(f.club()), String.valueOf(f.fouls()),
                        String.format(Locale.ROOT, "%.1f", (double) f.fouls() / f.games()));
            }
            fouls.add(t).left().fill(false, false).row();
            VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue("stats_discipline_note"));
            note.setWrap(true);
            fouls.add(note).growX().minWidth(UiTheme.space("none")).prefWidth(name * 2f).padTop(UiTheme.space("xxs")).row();
            cards.with(fouls);
        }
        add(cards).padLeft(pad).padTop(UiTheme.space("sm")).growX().row();
        add().height(UiTheme.space("lg")).row();
    }

    /** UXP-14: the player's club's records of the season's league matches, each with the match it came from */
    private VisTable recordsCard(float name) {
        VisTable card = card(LanguageModLoader.getValue("uxp14_stats_records"));
        card.setName(RECORDS_NAME);
        LeagueStatsData.Records r = LeagueStatsData.records(league, today, own);
        if (r.empty()) {
            card.add(CompetitionUi.dim(LanguageModLoader.getValue("uxp14_stats_records_none"))).left().row();
            return card;
        }
        VisTable t = new VisTable();
        record(t, "uxp14_stats_rec_win", r.biggestWin(), name);
        record(t, "uxp14_stats_rec_defeat", r.heaviestDefeat(), name);
        record(t, "uxp14_stats_rec_goals", r.highestScoring(), name);
        if (r.biggestCrowd() != null) {
            record(t, "uxp14_stats_rec_crowd", r.biggestCrowd(), name);
        }
        card.add(t).left().fill(false, false).row();
        return card;
    }

    /** one record line: its name, the score (opens the result), the other club (a link) */
    private void record(VisTable t, String key, Match m, float name) {
        t.add(CompetitionUi.dim(LanguageModLoader.getValue(key))).width(name).left().padRight(UiTheme.space("xs"));
        if (m == null) {
            t.add(CompetitionUi.dim("-")).left().colspan(2).row();
            return;
        }
        com.kotcrab.vis.ui.widget.LinkLabel score = new com.kotcrab.vis.ui.widget.LinkLabel(
                m.getHomeGoals() + " - " + m.getAwayGoals());
        score.setListener(url -> {
            if (menu != null) {
                menu.showMatchResult(m);
            }
        });
        t.add(score).left().padRight(UiTheme.space("xs"));
        boolean home = own.getId().equals(m.getHomeClubId());
        Club other = null;
        for (Club c : league.getLeagueClubs()) {
            if (c.getId() != null && c.getId().equals(home ? m.getAwayClubId() : m.getHomeClubId())) {
                other = c;
            }
        }
        t.add(clubCell(other)).width(name).left().row();
    }

    private VisLabel playerCell(Player p, String text) {
        VisLabel l = EntityLink.toPlayer(menu, p, text);
        l.setEllipsis(true);
        return l;
    }

    private VisLabel clubCell(Club c) {
        VisLabel l = EntityLink.toClub(menu, c, clubName(c));
        l.setEllipsis(true);
        return l;
    }

    private static VisLabel numberCell(String text) {
        VisLabel l = new WrapLabel(text, Align.right);
        l.setEllipsis(true);
        return l;
    }

    /** D46: how our club's eyes judge a man, in words with the stars; the goal and appearance counts stay exact */
    private VisLabel ratedCell(Player p) {
        String text = "-";
        if (p != null && judges != null) {
            Perception.Range q = judges.quality(p);
            text = PerceptionStars.withText(LanguageModLoader.getValue(Perception.bandKey(q)), PerceptionStars.of(q));
        }
        VisLabel l = new WrapLabel(text, Align.left);
        l.setEllipsis(true);
        return l;
    }

    /** a card: a rimmed table with its heading, its content added by the caller */
    private VisTable card(String title) {
        VisTable c = new VisTable();
        c.top().left();
        c.setBackground(CompetitionUi.card());
        c.pad(UiTheme.space("sm"));
        c.add(CompetitionUi.heading(title)).left().growX().padBottom(UiTheme.space("xs")).row();
        return c;
    }

    private void none(VisTable card) {
        card.add(CompetitionUi.dim(LanguageModLoader.getValue("stats_none_yet"))).left().row();
    }

    /** GP-08b: a click on a column heading sorts the team table by it (highest first, "-" last); again restores */
    public void sortBy(LeagueTeamStats.Col col) {
        sortBy = col == sortBy ? null : col;
        buildTeams();
    }

    public LeagueTeamStats.Col sortedBy() {
        return sortBy;
    }

    private void buildTeams() {
        teamHolder.clearChildren();
        float club = UiTheme.size("table.league.club") * 0.65f;
        float scorer = UiTheme.size("table.league.club") * 0.55f;
        float num = UiTheme.size("table.league.stat") * 0.65f;
        float gap = UiTheme.space("xs");
        VisTable t = table(TEAMS_NAME);
        VisLabel h0 = CompetitionUi.header(LanguageModLoader.getValue("stats_club"), Align.left);
        h0.setEllipsis(true);
        t.add(h0).width(club).left().padRight(gap);
        for (LeagueTeamStats.Col c : teamCols) {
            String text = LanguageModLoader.getValue(c.labelKey()) + (c == sortBy ? "*" : "");
            VisLabel h = CompetitionUi.header(text, Align.right);
            h.setName(SORT_PREFIX + c.name());
            h.setEllipsis(true);
            h.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    sortBy(c);
                }
            });
            t.add(h).width(num).padRight(gap);
        }
        VisLabel hs = CompetitionUi.header(LanguageModLoader.getValue("stats_t_top_scorer"), Align.left);
        hs.setEllipsis(true);
        t.add(hs).width(scorer).left();
        t.row();
        for (LeagueTeamStats.Row r : LeagueTeamStats.sorted(teamRows, sortBy)) {
            if (!shown(r.club())) {
                continue;
            }
            VisLabel n = new WrapLabel(clubName(r.club()), Align.left);
            n.setEllipsis(true);
            t.add(n).width(club).left().padRight(gap);
            for (LeagueTeamStats.Col c : teamCols) {
                String text = r.text(c);
                if (c == LeagueTeamStats.Col.POSSESSION && r.value(c) != LeagueTeamStats.UNKNOWN) {
                    text += "%";
                }
                VisLabel l = new WrapLabel(text, Align.right);
                l.setEllipsis(true);
                t.add(l).width(num).padRight(gap);
            }
            String top = r.topScorer() == null ? "-" : r.topScorer() + " (" + r.topScorerGoals() + ")";
            VisLabel ts = new WrapLabel(top, Align.left);
            ts.setEllipsis(true);
            t.add(ts).width(scorer).left();
            t.row();
        }
        teamHolder.add(t).left().row();
        VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue(teamCols.contains(LeagueTeamStats.Col.CAUTIONS)
                ? "stats_teams_note_cards" : "stats_teams_note"));
        note.setWrap(true);
        teamHolder.add(note).left().width(club + scorer + (num + gap) * teamCols.size() + gap)
                .padTop(UiTheme.space("xxs")).row();
    }

    private static VisTable table(String name) {
        VisTable t = new VisTable();
        t.setName(name);
        return t;
    }

    private static String clubName(Club c) {
        return c == null || c.getName() == null ? LanguageModLoader.getValue("competitions_unnamed_club") : c.getName();
    }

    /** one line: the first column left, the others right (a header's cells are bundle keys); every cell its width */
    private static void row(VisTable t, boolean header, float[] widths, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            String text = header ? LanguageModLoader.getValue(cells[i]) : cells[i];
            boolean left = i == 0 || (widths[i] == widths[0]); // a name column
            int align = left ? Align.left : Align.right;
            VisLabel l = header ? CompetitionUi.header(text, align) : new WrapLabel(text == null ? "" : text, align);
            l.setEllipsis(true);
            t.add(l).width(widths[i]).left().padRight(UiTheme.space("xs"));
        }
        t.row();
    }
}

package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.CardFlow;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.authority.AuthorityDirectory;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Competitions Screen Table v1
 * 
 *  - This screen will show all the Competitions the Club is registered to play on
 *  
 *      - National Cups
 *      - Leagues
 *      - International Cups (TBD)
 *      - Relegation/Promotion (TBD)
 *      - SuperCups (league winners vs cup winners) (TBD)
 *      - Etc.
 *  
 *  - Each Competition name will be a Link Type button/label and clicking it will redirect
 *      to the Competition Detail Screen showing:
 *          
 *          - Founding Year
 *          - Past editions history:
 *              - Invited Teams
 *              - Participating Teams
 *              - Match History         (TBD)
 *              - Winner, Runner Up
 *              - Prizes
 *              
 *      The Competition Detail Page will show 
 *          
 *          - When the next edition starts and ends
 *          - When the CUP DRAW will take place
 * 
 * @author Geomancer86
 */
public class CompetitionsScreenTable extends VisTable {

    // keep track for easy access
    Futtoboru game;
    SaveGame currentGame;
    com.rndmodgames.futtoboru.menu.MainMenuManager menuManager;
    /** MC-05: the country the lists are narrowed to (null = all); only offered when there is more than one */
    private Country filter;
    /** ARG-AI, W65-06: the leagues played abroad whose cards are open, and the season on each (absent = the latest) */
    private final java.util.Set<String> foreignOpen = new java.util.HashSet<>();
    private final java.util.Map<String, Integer> foreignYear = new java.util.HashMap<>();
    /** W65-06: the foreign leagues' rows of this build, with their league ids (their links are named for the tests) */
    private final java.util.Map<CompetitionListing.Row, String> foreignRows = new java.util.IdentityHashMap<>();

    /** the name of a foreign league's row link (W65-06), for the headless tests */
    public static final String FOREIGN_ROW_PREFIX = "competitions-foreign-";

    /** the names of the filter's buttons and of the country headings, for the headless tests */
    /** H-14c: the name of the World Cup link, for the headless tests */
    public static final String WORLD_CUP_LINK = "competitions-world-cup";
    /** UXP-06: the primary action's name (layout tests) */
    public static final String OPEN_MINE = "competitions-open-mine";
    /** UXP-23: the stake line under the primary action, and the prefix of a row's own-club line (layout tests) */
    public static final String STAKE_NAME = "competitions-stake";
    public static final String DETAIL_PREFIX = "competitions-detail-";
    /** UXP-23: the line under each competition, by its row */
    private final java.util.Map<CompetitionListing.Row, String> details = new java.util.IdentityHashMap<>();
    /** UXP-06: the cards (leagues, cups, history...) lay out side by side where the window is wide */
    private CardFlow cards;
    public static final String FILTER_ALL = "competitions-filter-all";
    public static final String FILTER_PREFIX = "competitions-filter-";
    public static final String GROUP_PREFIX = "competitions-group-";
    /** W65-14: the names of the confederation headings and of a country's tier badge, for the headless tests */
    public static final String CONFEDERATION_PREFIX = "competitions-confederation-";
    public static final String TIER_PREFIX = "competitions-tier-";
    /** W65-14: the heading key of the countries in no confederation on the day */
    public static final String NO_CONFEDERATION = "none";

    /** W65-14: the confederation of a country on the game's day (null: none), and the world pack's tiers, per build */
    private java.util.function.Function<Country, String> confederationOf = c -> null;
    private java.util.Map<String, String> tiers = java.util.Map.of();
    private boolean byConfederation;
    
    public CompetitionsScreenTable(Game parent) {
    
        // automatic vis spacing
        super(true);
        
        //
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
    }
    
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    //
    public void updateDynamicComponents() {

        //
        this.clear();
        this.top().left();
        this.defaults().left();

        float pad = UiTheme.space("sm");

        // Title (U-20 lane C: left, the sections under left-aligned headings with a hairline)
        this.add(CompetitionUi.title(LanguageModLoader.getValue("competitions_title"))).padLeft(pad).padTop(pad).row();

        if (currentGame == null) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_game"))).padLeft(pad).padTop(pad).row();
            return;
        }

        if (currentGame.getMainAuthority() == null) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_association"))).padLeft(pad).padTop(pad).row();
            return;
        }

        List<League> leagues = currentGame.getMainAuthority().getLeagues();
        if (leagues == null || leagues.isEmpty()) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_leagues"))).padLeft(pad).padTop(pad).row();
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_leagues_hint"))).padLeft(pad).row();
            return;
        }

        League yours = currentGame.getCurrentClub() == null ? null
            : com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, currentGame.getCurrentClub());
        if (yours != null && yours.getName() != null && leagues.size() > 1) { // ALL-01f: which of the leagues is his
            this.add(CompetitionUi.dim(LanguageModLoader.format("competitions_your_league", yours.getName())))
                .padLeft(pad).row();
        }
        addPrimary(yours, pad);
        // MC-05: the rows of both sections first, so the country filter knows every country
        details.clear();
        List<CompetitionListing.Row> leagueRows = new ArrayList<>();
        for (League league : leagues) {
            if (league == null) {
                continue;
            }
            final League leagueForClick = league;
            int clubCount = com.rndmodgames.futtoboru.engine.season.SplitYear.playingSize(currentGame, league,
                    currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null); // NAC67-14
            Competition record = dataCompetition(Leagues.dataIdOf(currentGame, league));
            Country country = league.getCountry() != null ? league.getCountry() : countryOf(record);
            CompetitionListing.Row leagueRow = new CompetitionListing.Row(
                league.getName() != null ? Leagues.shownTitle(currentGame, league) // FIX-ARGREV-07
                        : LanguageModLoader.getValue("competitions_unnamed_league"),
                clubCount, country, authorityOf(record), () -> {
                    if (menuManager != null) {
                        menuManager.setSelectedLeague(leagueForClick);
                        menuManager.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                    }
                });
            leagueRows.add(leagueRow);
            details.put(leagueRow, CompetitionStand.leagueLine(currentGame, league, currentGame.getCurrentClub(), dateFormat(),
                country)); // UXP-23
        }
        java.util.Map<String, Country> abroad = foreignRows(leagueRows);
        List<CompetitionListing.Row> cupRows = new ArrayList<>();
        List<Competition> cups = currentGame.getAllCups();
        if (cups != null) {
            for (Competition cup : cups) {
                if (cup == null) continue;
                final Competition cupForClick = cup;
                int participantCount = 0;
                if (cup.getEditions() != null && !cup.getEditions().isEmpty()) {
                    CompetitionEdition latestEdition = cup.getEditions().get(cup.getEditions().size() - 1);
                    if (latestEdition.getParticipantClubs() != null) {
                        participantCount = latestEdition.getParticipantClubs();
                    }
                }
                if (CompetitionListing.hasNoEntrants(participantCount)) {
                    continue; // FIX-REV3-ARG (REV3-06): the Copa Argentina of 1965 has no teams (first played 1969)
                }
                Competition record = cup.getAuthorityId() != null || cup.getCountryId() != null ? cup
                    : dataCompetition(cup.getDataId());
                CompetitionListing.Row cupRow = new CompetitionListing.Row(
                    cup.getName() != null ? cup.getName() : LanguageModLoader.getValue("competitions_unnamed_cup"),
                    participantCount, countryOf(record), authorityOf(record), () -> {
                        if (menuManager != null) {
                            menuManager.setSelectedCup(cupForClick);
                            menuManager.setActiveMainScreen(GameScreenId.CUP_DETAIL);
                        }
                    });
                cupRows.add(cupRow);
                details.put(cupRow, CompetitionStand.cupLine(currentGame, cup, currentGame.getCurrentClub(), dateFormat(),
                    countryOf(record))); // UXP-23
            }
        }
        List<CompetitionListing.Row> everything = new ArrayList<>(leagueRows);
        everything.addAll(cupRows);
        List<Country> countries = CompetitionListing.countries(everything);
        if (filter != null && countries.stream().noneMatch(c -> CompetitionListing.sameCountry(c, filter))) {
            filter = null; // that country has no competition any more
        }
        boolean grouping = countries.size() > 1;
        // W65-14: grouped by confederation once one of the countries is in one on the game's day
        java.time.LocalDate today = currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate();
        com.rndmodgames.futtoboru.engine.era.Bodies.Table bodies = com.rndmodgames.futtoboru.engine.era.Bodies.table();
        confederationOf = c -> ConfederationGroups.confederationOf(bodies, c == null ? null : c.getDataId(), today);
        tiers = ConfederationGroups.tiers(DatabaseLoader.getInstance() == null ? null
            : DatabaseLoader.getInstance().getGameData());
        byConfederation = grouping && ConfederationGroups.anyConfederation(everything, confederationOf);
        if (countries.size() > 1) {
            com.badlogic.gdx.scenes.scene2d.ui.Cell<?> bar = this.add(filterBar(countries)).padLeft(pad)
                .padTop(UiTheme.space("xs")).left();
            if (byConfederation) {
                // the flowing bar takes the panel's width and wraps in it (it asks for none of its own)
                bar.growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
            }
            bar.row();
        }
        // FIX-ARG-WORLD: the player's own country's competitions first (his club's country)
        Country home = currentGame.getCurrentClub() == null ? null : currentGame.getCurrentClub().getCountry();

        cards = new CardFlow(UiTheme.space("lg")); // UXP-06: the sections as cards, in columns where the window is wide
        this.add(cards).growX().padLeft(pad).padTop(UiTheme.space("xs")).left().row();

        // --- LEAGUES SECTION ---
        VisTable leagueTable = section(LanguageModLoader.getValue("competitions_leagues"),
            LanguageModLoader.getValue("competitions_league_name"), LanguageModLoader.getValue("competitions_clubs"),
            LanguageModLoader.getValue("competitions_country"));
        addRows(leagueTable, order(CompetitionListing.filter(leagueRows, filter), home), grouping);

        for (java.util.Map.Entry<String, Country> e : abroad.entrySet()) {
            if (foreignOpen.contains(e.getKey()) && (filter == null || CompetitionListing.sameCountry(e.getValue(), filter))) {
                cards.with(foreignCard(e.getKey()));
            }
        }

        // LG-1892g: the test matches between the divisions, once a series exists
        com.rndmodgames.futtoboru.engine.season.TestMatchReport.Series tests =
            com.rndmodgames.futtoboru.engine.season.TestMatchReport.latest(currentGame);
        if (tests != null && testSeriesActive(tests, today)) { // ENGREV-11: a series of an old season is history, not a competition
            cards.with(TestMatchCard.build(tests));
        }

        // --- CUPS SECTION ---
        List<CompetitionListing.Row> shownCups = order(CompetitionListing.filter(cupRows, filter), home);
        if (!shownCups.isEmpty()) {
            VisTable cupTable = section(LanguageModLoader.getValue("competitions_cups"),
                LanguageModLoader.getValue("competitions_cup_name"), LanguageModLoader.getValue("competitions_teams"),
                LanguageModLoader.getValue("competitions_country"));
            addRows(cupTable, shownCups, grouping);
        }

        VisTable upcoming = upcomingCard(leagues, today); // NAC67-04: a competition of the season not begun yet
        if (upcoming != null) {
            cards.with(upcoming);
        }

        VisTable leaders = leadersCard(leagues); // RES-04b: who leads each league now
        if (leaders != null) {
            cards.with(leaders);
        }

        // GP-12: Europe history, the club's European record and the past finals (once a final is in the past)
        VisTable europe = europeCard();
        if (europe != null) {
            cards.with(europe);
        }

        // H-14c: the World Cup, when the tournament is in the game's data
        com.rndmodgames.futtoboru.engine.internationals.Tournament.Result cup =
            com.rndmodgames.futtoboru.engine.internationals.Tournament.featured(currentGame,
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        if (com.rndmodgames.futtoboru.engine.internationals.WorldCupView.offered(cup,
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate())) {
            VisTable wcCard = new VisTable();
            wcCard.top().left();
            wcCard.add(CompetitionUi.heading(LanguageModLoader.getValue("wc_competitions_heading"))).growX()
                .padBottom(UiTheme.space("xs")).row();
            com.kotcrab.vis.ui.widget.LinkLabel wc = new com.kotcrab.vis.ui.widget.LinkLabel(
                cup.name(currentGame.getGameDate().toLocalDate()));
            wc.setName(WORLD_CUP_LINK);
            wc.setListener(url -> {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.WORLD_CUP);
                }
            });
            wcCard.add(wc).left().row();
            cards.with(wcCard);
        }

        // RES-03b: the reserve competitions of the season (second elevens and local sides)
        VisTable reserves = ReserveTableCard.section(currentGame,
            currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null);
        if (reserves != null) {
            cards.with(reserves);
        }

        // Add spacing at bottom
        this.add().height(UiTheme.space("lg")).row();
    }

    /** ENGREV-11: whether the series belongs to the season of {@code today} or the one just played */
    public static boolean testSeriesActive(com.rndmodgames.futtoboru.engine.season.TestMatchReport.Series tests,
            java.time.LocalDate today) {
        Integer year = tests.series() == null ? null : tests.series().getYear();
        return year == null || today == null
            || year >= com.rndmodgames.futtoboru.engine.era.LawsPage.seasonStartYear(today) - 1;
    }

    /** ENGREV-11: a country's name, or "International" for a competition of no country (never "Unknown") */
    static String countryText(Country country) {
        return country != null ? AuthorityDirectory.countryName(country)
            : LanguageModLoader.getValue("competitions_international");
    }

    /**
     * ARG-AI, W65-06: each league of the foreign manifest played abroad in the background (AI clubs only) as a row of
     * its country, when the career is in or past its first season and does not play it; returns those leagues' ids
     * with their countries, in manifest order (empty when there is none)
     */
    private java.util.Map<String, Country> foreignRows(List<CompetitionListing.Row> rows) {
        java.util.Map<String, Country> out = new java.util.LinkedHashMap<>();
        foreignRows.clear();
        java.time.LocalDate today = currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate();
        long seed = currentGame.getSeed() == null ? 0L : currentGame.getSeed();
        for (String league : com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.running(currentGame)) {
            com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest.Entry entry =
                com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.entry(league);
            Country country = DatabaseLoader.getInstance().getCountryByDataId(entry.country());
            List<Integer> years = com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.yearsOn(league, today, seed);
            if (country == null || years.isEmpty()) {
                continue;
            }
            int clubs = com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues
                .season(league, seed, years.get(years.size() - 1)).clubs().size();
            CompetitionListing.Row row = new CompetitionListing.Row(LanguageModLoader.getValue(entry.textKey()), clubs,
                country, null, () -> {
                    if (!foreignOpen.remove(league)) {
                        foreignOpen.add(league);
                    }
                    updateDynamicComponents();
                });
            rows.add(row);
            Club mine = currentGame.getCurrentClub();
            details.put(row, mine != null && mine.getCountry() != null
                ? LanguageModLoader.format("uxp23_why_abroad_bg", AuthorityDirectory.countryName(country),
                    AuthorityDirectory.countryName(mine.getCountry())) : null); // UXP-23: why your club is not in it
            foreignRows.put(row, league);
            out.put(league, country);
        }
        return out;
    }

    /** GP-12: the Europe history card, or null when there is no data or no final before the game's day */
    /** the name of the leaders card, for the headless tests */
    public static final String LEADERS_CARD = "competitions-leaders";
    /** most leagues the leaders card lists */
    private static final int LEADERS_MAX = 8;

    /** RES-04b: each league's leader on the game's day (club link, points, games played); null while no game is played */
    /** NAC67-04: the card of the competitions to come (name, start date, how clubs qualify), or null when none */
    public static final String UPCOMING_CARD = "competitions-upcoming";

    private VisTable upcomingCard(List<League> leagues, java.time.LocalDate today) {
        List<CompetitionUpcoming.Row> rows = CompetitionUpcoming.rows(currentGame, leagues, today);
        if (rows.isEmpty()) {
            return null;
        }
        VisTable card = new VisTable();
        card.setName(UPCOMING_CARD);
        card.top().left();
        card.add(CompetitionUi.heading(LanguageModLoader.getValue("nac67_upcoming_heading"))).growX()
            .padBottom(UiTheme.space("xs")).row();
        for (CompetitionUpcoming.Row r : rows) {
            card.add(new WrapLabel(r.name() + ": " + LanguageModLoader.format("nac67_upcoming_opens",
                dateFormat().format(r.opens())))).left().growX().minWidth(UiTheme.space("none")).row();
            WrapLabel why = new WrapLabel(r.why(), UiTheme.style("label.small"));
            why.setColor(UiTheme.color("text.secondary"));
            why.setName(DETAIL_PREFIX + r.name());
            card.add(why).left().growX().minWidth(UiTheme.space("none")).row();
        }
        return card;
    }

    private VisTable leadersCard(List<League> leagues) {
        VisTable card = null;
        int shown = 0;
        for (League league : leagues) {
            if (league == null || shown >= LEADERS_MAX) {
                continue;
            }
            // FIX-NAC67-G (NAC67-19/21): a stage's own table (the Nacional decided, the Reclasificatorio)
            List<LeagueTableData.Row> table = LeagueTableData.stageRows(currentGame, league, currentGame.getCurrentClub());
            if (table == null && (league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty())) {
                continue;
            }
            if (table == null) {
                table = LeagueTableData.rows(league, currentGame.getCurrentClub());
            }
            if (table.isEmpty()) {
                continue;
            }
            LeagueTableData.Row top = table.get(0);
            boolean begun = top.played() > 0;
            if (card == null) {
                card = new VisTable();
                card.setName(LEADERS_CARD);
                card.top().left();
                card.add(CompetitionUi.heading(LanguageModLoader.getValue("competitions_leaders"))).growX().colspan(3)
                    .padBottom(UiTheme.space("xs")).row();
            }
            card.add(CompetitionUi.dim(Leagues.shownTitle(currentGame, league))).left().width(UiTheme.size("col.wide"))
                .padRight(UiTheme.space("md"));
            if (begun) {
                card.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, top.club(),
                    top.club().getName())).left().width(UiTheme.size("col.wide")).padRight(UiTheme.space("md"));
                card.add(CompetitionUi.dim(LanguageModLoader.format("competitions_leader_line", top.points(),
                    top.played()))).left().row();
            } else {
                card.add(CompetitionUi.dim(LanguageModLoader.format("competitions_leader_none", table.size())))
                    .left().colspan(2).row();
            }
            shown++;
        }
        return card;
    }

    private VisTable europeCard() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || db.getGameData() == null || currentGame.getGameDate() == null) {
            return null;
        }
        List<com.rndmodgames.futtoboru.engine.cup.EuropeHistory.Row> rows =
            com.rndmodgames.futtoboru.engine.cup.EuropeHistory.rows(db.getGameData().continental(),
                currentGame.getGameDate().toLocalDate());
        if (!EuropeHistoryCard.offeredTo(currentGame.getCurrentClub())) {
            return null; // FIX-REV3-ARG (REV3-06): the European cups' finals only where the player's continent has them
        }
        return EuropeHistoryCard.build(currentGame.getCurrentClub(), rows);
    }

    private VisTable foreignCard(String league) {
        java.time.LocalDate today = currentGame.getGameDate().toLocalDate();
        long seed = currentGame.getSeed() == null ? 0L : currentGame.getSeed();
        List<Integer> years = com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.yearsOn(league, today, seed);
        Integer picked = foreignYear.get(league);
        int year = picked != null && years.contains(picked) ? picked : years.get(years.size() - 1);
        return ForeignLeagueCard.build(league, today, seed, year, y -> {
            foreignYear.put(league, y);
            updateDynamicComponents();
        });
    }

    /** a section: its heading over a hairline, then a table with the header row; returns the table for the rows */
    private VisTable section(String title, String nameHeader, String countHeader, String countryHeader) {
        VisTable card = new VisTable();
        card.top().left();
        card.add(CompetitionUi.heading(title)).growX().padBottom(UiTheme.space("xs")).row();
        VisTable rows = new VisTable();
        rows.add(CompetitionUi.header(nameHeader, com.badlogic.gdx.utils.Align.left)).width(UiTheme.size("col.club")).left();
        rows.add(CompetitionUi.header(countHeader, com.badlogic.gdx.utils.Align.right)).width(UiTheme.size("col.mid")).right();
        rows.add(CompetitionUi.header(countryHeader, com.badlogic.gdx.utils.Align.left)).width(UiTheme.size("col.label"))
            .padLeft(UiTheme.space("lg")).left();
        rows.add(CompetitionUi.header(LanguageModLoader.getValue("competitions_authority"), com.badlogic.gdx.utils.Align.left))
            .width(UiTheme.size("col.club")).padLeft(UiTheme.space("lg")).left().row();
        card.add(rows).left().row();
        cards.with(card);
        return rows;
    }

    /**
     * MC-05: the country filter: All countries, then a button per country (only built when there are two or more).
     * W65-14: a world of confederations has dozens of countries, so there the buttons wrap to the panel's width.
     */
    private Actor filterBar(List<Country> countries) {
        List<Actor> parts = new ArrayList<>();
        VisLabel prompt = CompetitionUi.dim(LanguageModLoader.getValue("competitions_filter"));
        parts.add(prompt);
        parts.add(filterButton(LanguageModLoader.getValue("competitions_filter_all"), null, FILTER_ALL));
        int i = 0;
        for (Country c : countries) {
            parts.add(filterButton(AuthorityDirectory.countryName(c), c, FILTER_PREFIX + i++));
        }
        if (byConfederation) {
            prompt.setWrap(false); // a flow child takes its text's width
            com.kotcrab.vis.ui.layout.HorizontalFlowGroup flow =
                new com.kotcrab.vis.ui.layout.HorizontalFlowGroup(UiTheme.space("xs"));
            for (Actor a : parts) {
                flow.addActor(a);
            }
            return flow;
        }
        VisTable bar = new VisTable(true);
        for (Actor a : parts) {
            bar.add(a).left();
        }
        return bar;
    }

    /** the rows by country (home first, FIX-ARG-WORLD), then by confederation when the screen groups by them (W65-14) */
    private List<CompetitionListing.Row> order(List<CompetitionListing.Row> rows, Country home) {
        List<CompetitionListing.Row> byCountry = CompetitionListing.grouped(rows, home);
        return byConfederation ? ConfederationGroups.ordered(byCountry, confederationOf, home) : byCountry;
    }

    private VisTextButton filterButton(String label, final Country country, String name) {
        VisTextButton b = new VisTextButton(label);
        b.setName(name);
        // the filter in force is the button that cannot be pressed again
        b.setDisabled(country == null ? filter == null : CompetitionListing.sameCountry(country, filter));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                filter = country;
                updateDynamicComponents();
            }
        });
        return b;
    }

    /** the rows, with a country heading before each country's rows when the screen holds more than one country */
    private void addRows(VisTable rows, List<CompetitionListing.Row> list, boolean grouping) {
        String lastKey = null;
        String lastConfederation = null;
        for (CompetitionListing.Row row : list) {
            String key = CompetitionListing.key(row.country());
            if (byConfederation) { // W65-14: a confederation heading before its countries
                String confederation = row.country() == null ? null : confederationOf.apply(row.country());
                String confederationKey = confederation == null ? NO_CONFEDERATION : confederation;
                if (!confederationKey.equals(lastConfederation)) {
                    rows.add(confederationHeading(confederation, confederationKey)).colspan(4).growX().left()
                        .padTop(UiTheme.space("md")).row();
                    lastKey = null;
                }
                lastConfederation = confederationKey;
            }
            if (grouping && !key.equals(lastKey)) {
                VisLabel heading = new WrapLabel(countryText(row.country()));
                heading.setName(GROUP_PREFIX + key);
                heading.setColor(UiTheme.color("text.heading"));
                String tier = byConfederation ? ConfederationGroups.tierOf(tiers, row.country()) : null;
                if (tier == null) {
                    rows.add(heading).colspan(4).left().padTop(UiTheme.space("sm")).row();
                } else { // W65-14: the country's tier of the world pack beside its name
                    VisTable line = new VisTable();
                    line.add(heading).left().minWidth(UiTheme.space("none"));
                    line.add(tierBadge(tier, key)).left().padLeft(UiTheme.space("xs"));
                    rows.add(line).colspan(4).left().padTop(UiTheme.space("sm")).row();
                }
            }
            lastKey = key;
            String league = foreignRows.get(row);
            addRow(rows, row, league == null ? null : FOREIGN_ROW_PREFIX + league, menuManager, details.get(row),
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        }
        com.rndmodgames.futtoboru.ui.UiFit.fit(rows); // W65-14: the fixed columns give way in a 960x540 window
    }

    /** W65-14: a confederation's heading (its short name, else its name) over a hairline; "other countries" for none */
    private static com.badlogic.gdx.scenes.scene2d.ui.Table confederationHeading(String confederation, String key) {
        String text;
        if (confederation == null) {
            text = LanguageModLoader.getValue("competitions_no_confederation");
        } else {
            Authority body = DatabaseLoader.getInstance() == null ? null
                : DatabaseLoader.getInstance().getAuthorityByDataId(confederation);
            text = body != null && body.getShortName() != null && !body.getShortName().isBlank() ? body.getShortName()
                : body != null && body.getName() != null ? body.getName()
                : confederation.toUpperCase(java.util.Locale.ROOT);
        }
        com.badlogic.gdx.scenes.scene2d.ui.Table heading = CompetitionUi.heading(text);
        heading.setName(CONFEDERATION_PREFIX + key);
        return heading;
    }

    /** W65-14: a country's tier as a small badge ("T2"), what the tier means on hover */
    public static VisLabel tierBadge(String tier, String countryKey) {
        VisLabel badge = new WrapLabel(LanguageModLoader.format("competitions_tier_badge", tier.replaceFirst("^T", "")),
            UiTheme.style("label.small")); // ENGREV-11: "Tier 1", not "T1"
        badge.setWrap(false);
        badge.setName(TIER_PREFIX + countryKey);
        badge.setColor(UiTheme.color("accent"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(badge, "competitions_tier_" + tier);
        return badge;
    }

    /** the competition's data record (leagues and cups of competitions.json), or null */
    private static Competition dataCompetition(String dataId) {
        if (dataId == null) {
            return null;
        }
        List<Competition> data = DatabaseLoader.getInstance().getCompetitions();
        if (data != null) {
            for (Competition c : data) {
                if (c != null && dataId.equals(c.getDataId())) {
                    return c;
                }
            }
        }
        return null;
    }

    private static Country countryOf(Competition record) {
        return record == null ? null : DatabaseLoader.getInstance().getCountryById(record.getCountryId());
    }

    private static Authority authorityOf(Competition record) {
        if (record == null || record.getAuthorityId() == null || DatabaseLoader.getInstance().getAuthorities() == null) {
            return null;
        }
        for (Authority a : DatabaseLoader.getInstance().getAuthorities()) {
            if (a != null && record.getAuthorityId().equals(a.getId())) {
                return a;
            }
        }
        return null;
    }

    /** a competition row: the name as a link to its detail screen, the count right, the country, the governing body */
    private static void addRow(VisTable rows, CompetitionListing.Row row, String linkName,
            com.rndmodgames.futtoboru.menu.MainMenuManager menu, String detail, java.time.LocalDate day) {
        com.kotcrab.vis.ui.widget.LinkLabel link = new com.kotcrab.vis.ui.widget.LinkLabel(row.name());
        link.setName(linkName);
        link.setListener(url -> row.open().run());
        float gap = UiTheme.space("xs");
        rows.add(link).left().padTop(gap);
        rows.add(new WrapLabel(String.valueOf(row.count()), com.badlogic.gdx.utils.Align.right)).right().padTop(gap);
        rows.add(new WrapLabel(countryText(row.country()))).left().padLeft(UiTheme.space("lg")).padTop(gap);
        // UXP-17: the governing body is a link to its page
        rows.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toAuthority(menu, row.authority(),
                com.rndmodgames.futtoboru.tables.authority.AuthorityNames.on(row.authority(), day)))
            .left().padLeft(UiTheme.space("lg")).padTop(gap).row();
        if (detail != null && !detail.isBlank()) { // UXP-23: your club's place or round, the next date, or why it is not in
            WrapLabel line = new WrapLabel(detail, UiTheme.style("label.small"));
            line.setColor(UiTheme.color("text.secondary"));
            line.setName(DETAIL_PREFIX + row.name());
            rows.add(line).colspan(4).growX().minWidth(UiTheme.space("none")).left().row();
        }
    }

    /** UXP-23: the date format of the game's language */
    private static java.time.format.DateTimeFormatter dateFormat() {
        return com.rndmodgames.localization.GameFormat.formatter(com.rndmodgames.localization.GameFormat.MEDIUM);
    }

    /** UXP-23: the primary action, with the stake of the race it opens in one line, and its why */
    private void addPrimary(League yours, float pad) {
        Club own = currentGame.getCurrentClub();
        if (own == null || yours == null || yours.getName() == null) {
            return;
        }
        String stake = CompetitionStand.leagueStake(currentGame, yours, own);
        String open = Leagues.shownTitle(currentGame, yours);
        Competition inCup = null;
        if (CompetitionStand.nextLeagueMatch(currentGame, yours, own, currentGame.getGameDate()) == null
                && currentGame.getAllCups() != null) { // the league is done for the season: the cup he is still in
            for (Competition cup : currentGame.getAllCups()) {
                String cupStake = cup == null ? null : CompetitionStand.cupStake(currentGame, cup, own, dateFormat());
                if (cupStake != null) {
                    inCup = cup;
                    stake = cupStake;
                    open = cup.getName();
                    break;
                }
            }
        }
        VisTextButton button = new VisTextButton(LanguageModLoader.format("uxp_comp_open_mine", open), CompetitionUi.PRIMARY);
        button.setName(OPEN_MINE);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "tip_uxp_comp_open_mine");
        final League mine = yours;
        final Competition cupToOpen = inCup;
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager == null) {
                    return;
                }
                if (cupToOpen != null) {
                    menuManager.setSelectedCup(cupToOpen);
                    menuManager.setActiveMainScreen(GameScreenId.CUP_DETAIL);
                } else {
                    menuManager.setSelectedLeague(mine);
                    menuManager.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                }
            }
        });
        this.add(button).padLeft(pad).padTop(UiTheme.space("xs")).left().row();
        WrapLabel line = new WrapLabel(stake);
        line.setColor(UiTheme.color("text.secondary"));
        line.setName(STAKE_NAME);
        this.add(line).padLeft(pad).padTop(UiTheme.space("xxs")).growX().minWidth(UiTheme.space("none")).left().row();
    }
}

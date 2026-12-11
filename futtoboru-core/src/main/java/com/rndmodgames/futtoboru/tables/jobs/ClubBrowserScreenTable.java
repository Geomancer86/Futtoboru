package com.rndmodgames.futtoboru.tables.jobs;

import com.badlogic.gdx.utils.Align;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import com.rndmodgames.localization.LanguageModLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.widgets.SortableList;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * Club Browser Screen Table v1
 * 
 * Displays all clubs in the game, allowing unemployed players to browse and view club details.
 * 
 * @author Geomancer86
 */
public class ClubBrowserScreenTable extends VisTable {

    /** STARS-03: name, country, standing, open posts, actions */
    private static final int COLUMNS = 6;
    
    Game game;
    SaveGame currentGame;
    JobManager jobManager;
    ClubStaffManager clubStaffManager;
    MainMenuManager menuManager;
    
    /** UX-02: one club's line, with the figure behind its standing words (sort key only, never shown) */
    record ClubRow(Club club, String name, String country, String league, float standing, int open) {
    }

    private final SortableList<ClubRow> sorter = new SortableList<>(List.of(
            SortableList.Column.<ClubRow>of("name", "jobs_club_name", Comparator.comparing(ClubRow::name, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<ClubRow>of("country", "jobs_country", Comparator.comparing(ClubRow::country, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<ClubRow>of("league", "jobs_division", Comparator.comparing(ClubRow::league, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<ClubRow>high("standing", "jobs_standing", Comparator.comparingDouble(ClubRow::standing)),
            SortableList.Column.<ClubRow>high("open", "jobs_open_positions", Comparator.comparingInt(ClubRow::open))),
            r -> r.name() + " " + r.country());
    private final List<ClubRow> rows = new ArrayList<>();
    /** UXP-27: the filters (country, league, only clubs with open posts), kept while the screen lives */
    private String countryFilter;
    private String leagueFilter;
    private boolean openOnly;
    private boolean orderedOnce;
    VisTable clubsListTable;
    VisScrollPane clubsScrollPane;
    
    public ClubBrowserScreenTable(Game parent) {
        super(true);
        
        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();
        this.clubStaffManager = ((Futtoboru)game).getClubStaffManager();
        
        // Title
        this.row();
        this.add(Cards.heading(LanguageModLoader.getValue("club_browser"), "heading")).colspan(COLUMNS).left()
                .padLeft(UiTheme.space("sm"));
        this.row();
        this.addSeparator();
        
        // UX-02: the filter field sits outside the rebuilt rows so it keeps focus
        this.row();
        this.add(sorter.filterBar(this::render)).colspan(COLUMNS).left().padLeft(UiTheme.space("sm"));

        // Clubs list
        clubsListTable = new VisTable(true);
        
        clubsScrollPane = UiScroll.vertical(clubsListTable);
        clubsScrollPane.setFadeScrollBars(false);
        
        this.row();
        this.add(clubsScrollPane).grow().colspan(COLUMNS);
        
        updateDynamicComponents();
    }
    
    public void updateDynamicComponents() {
        if (jobManager == null || currentGame == null) {
            return;
        }
        
        rows.clear();
        List<Club> allClubs = currentGame.getAllClubs();
        Club observer = currentGame.getCurrentClub();
        // J-01: each club once, also in a game whose club list has it twice
        java.util.Set<Long> listed = new java.util.HashSet<>();
        if (allClubs != null) {
            for (Club club : allClubs) {
                if (club == null || club.getId() == null || !listed.add(club.getId())) {
                    continue;
                }
                Country country = club.getCountry();
                String countryName = country != null ? country.getCommonName() : LanguageModLoader.getValue("unknown");
                int open = (clubStaffManager != null) ? clubStaffManager.getVacantPositions(club).size() : 0;
                com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                        .leagueOf(currentGame, club);
                String leagueName = league != null && league.getName() != null ? league.getName()
                        : LanguageModLoader.getValue("jobs_no_division");
                rows.add(new ClubRow(club, club.getName() == null ? "" : club.getName(), countryName, leagueName,
                        standingValue(observer, club), open));
            }
        }
        if (!orderedOnce) { // UXP-27: with no club, the clubs with open posts come first
            orderedOnce = true;
            if (observer == null) {
                sorter.click("open");
            }
        }
        render();
    }

    /** the figure behind the standing words, a sort key only (D46: not shown); unknown clubs sort last */
    private float standingValue(Club observer, Club club) {
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range r = com.rndmodgames.futtoboru.engine.jobs.ClubHearsay
                .of(currentGame, observer, club);
        return r != null && r.seen() ? r.centre() : -1f;
    }

    /** UX-02: draws the rows in the sorter's order; the sorted heading carries an arrow */
    private void render() {
        drawRows();
        UiFit.fit(clubsListTable); // QOL2-U2: the columns shrink to the viewport, never outside it
        UiFit.open(clubsScrollPane);
    }

    private void drawRows() {
        clubsListTable.clear();
        Club observer = currentGame.getCurrentClub();
        if (rows.isEmpty()) {
            clubsListTable.row();
            clubsListTable.add(Cards.prose(LanguageModLoader.getValue("jobs_no_clubs"), "text.secondary")).colspan(COLUMNS)
                    .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm"));
            return;
        }
        // UXP-27: the primary (open posts first when jobless, else the next opponent), then the filters
        Person owner = currentGame.getOwner();
        List<Club> listed = new ArrayList<>();
        java.util.Map<Club, Integer> openOf = new java.util.HashMap<>();
        for (ClubRow r : rows) {
            listed.add(r.club());
            openOf.put(r.club(), r.open());
        }
        clubsListTable.row();
        clubsListTable.add(primaryCard(JobsActions.browserPick(currentGame, owner, listed,
                c -> openOf.getOrDefault(c, 0)))).colspan(COLUMNS).left().padBottom(UiTheme.space("xs"));
        clubsListTable.row();
        clubsListTable.add(filterBar()).colspan(COLUMNS).left().padBottom(UiTheme.space("xs"));

        // Header
        clubsListTable.row();
        clubsListTable.add(sorter.heading("name", this::render)).width(UiTheme.size("col.club"));
        clubsListTable.add(sorter.heading("country", this::render)).width(UiTheme.size("col.label")).expandX();
        clubsListTable.add(sorter.heading("league", this::render)).width(UiTheme.size("col.wide")).expandX().fillX();
        clubsListTable.add(sorter.heading("standing", this::render)).width(UiTheme.size("col.wide")).expandX().fillX();
        clubsListTable.add(sorter.heading("open", this::render)).width(UiTheme.size("col.label")).expandX();
        UiFit.pinRight(clubsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_actions"), Align.right))
                .width(UiTheme.size("col.wide")));
        clubsListTable.row();
        clubsListTable.addSeparator().colspan(COLUMNS); // V-01: full width, not the first column only

        List<ClubRow> shown = new ArrayList<>();
        for (ClubRow r : sorter.view(rows)) {
            if ((countryFilter == null || countryFilter.equals(r.country()))
                    && (leagueFilter == null || leagueFilter.equals(r.league())) && (!openOnly || r.open() > 0)) {
                shown.add(r);
            }
        }
        if (shown.isEmpty()) {
            clubsListTable.row();
            clubsListTable.add(com.rndmodgames.futtoboru.tables.recruitment.ListControls.noneLine("list_filter_none"))
                    .colspan(COLUMNS).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm"));
            return;
        }
        for (ClubRow cr : shown) {
            Club club = cr.club();
            String countryName = cr.country();
            final int openPositions = cr.open();
            clubsListTable.row();
            
            // Club name with right-click support
            final Club currentClub = club; // Make final for inner class
            // UXP-20: the name is a link to the club page; the right click (apply, when posts are open) stays
            VisLabel clubNameLabel = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club,
                    club.getName());
            clubNameLabel.setName("club-row");
            clubNameLabel.addCaptureListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    return button == Input.Buttons.RIGHT;
                }

                @Override
                public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    if (button == Input.Buttons.RIGHT && openPositions > 0 && menuManager != null) {
                        menuManager.setSelectedClubForDetail(currentClub);
                        menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                    }
                }
            });
            clubsListTable.add(clubNameLabel).width(UiTheme.size("col.club"));
            clubsListTable.add(new WrapLabel(countryName)).width(UiTheme.size("col.label")).expandX().fillX();
            clubsListTable.add(new WrapLabel(cr.league())).width(UiTheme.size("col.wide")).expandX().fillX(); // UXP-27
            // STARS-03 (D46): the club's standing as he hears it, in words and stars
            clubsListTable.add(JobBoardScreenTable.standing(currentGame, observer, club)).left()
                    .width(UiTheme.size("col.wide")).expandX().fillX();
            // U-20 lane D: the open posts as a chip (vacant in the vacant colour, none muted)
            VisTable chipBox = new VisTable();
            chipBox.add(new StatusChip(LanguageModLoader.format("jobs_vacant", openPositions),
                    openPositions > 0 ? "status.vacant" : "text.muted")).left().expandX().fillX();
            clubsListTable.add(chipBox).left().growX();
            
            // Action buttons
            VisTable actionButtons = new VisTable(true);
            
            // View Details button
            VisTextButton viewButton = new VisTextButton(LanguageModLoader.getValue("jobs_view"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(viewButton, "tip_ux_jobs_view");
            viewButton.addCaptureListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    return true;
                }
                
                @Override
                public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    if (viewButton.isPressed() && menuManager != null) {
                        menuManager.setSelectedClubForDetail(club);
                        menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                    }
                }
            });
            actionButtons.add(viewButton).pad(UiTheme.space("xxs")).expandX().fillX();
            
            // Apply for Job button (only if open positions exist)
            if (openPositions > 0) {
                VisTextButton applyButton = new VisTextButton(LanguageModLoader.getValue("jobs_apply"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(applyButton, "tip_ux_jobs_apply");
                applyButton.addCaptureListener(new InputListener() {
                    @Override
                    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                        return true;
                    }
                    
                    @Override
                    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                        if (applyButton.isPressed() && menuManager != null) {
                            // Go to club detail screen to see available positions and apply
                            menuManager.setSelectedClubForDetail(club);
                            menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                        }
                    }
                });
                actionButtons.add(applyButton).pad(UiTheme.space("xxs")).expandX().fillX();
            }
            
            UiFit.pinRight(clubsListTable.add(actionButtons).width(UiTheme.size("col.wide")));
        }
    }
    
    /** UXP-27: filters by country and league and, when ticked, only clubs with open posts */
    private VisTable filterBar() {
        VisTable bar = com.rndmodgames.futtoboru.tables.recruitment.ListControls.bar();
        List<String> countries = new ArrayList<>();
        List<String> leagues = new ArrayList<>();
        for (ClubRow r : rows) {
            if (!countries.contains(r.country())) {
                countries.add(r.country());
            }
            if (!leagues.contains(r.league())) {
                leagues.add(r.league());
            }
        }
        countries.sort(String.CASE_INSENSITIVE_ORDER);
        leagues.sort(String.CASE_INSENSITIVE_ORDER);
        if (countryFilter != null && !countries.contains(countryFilter)) {
            countryFilter = null;
        }
        if (leagueFilter != null && !leagues.contains(leagueFilter)) {
            leagueFilter = null;
        }
        List<String> countryNames = new ArrayList<>();
        countryNames.add(LanguageModLoader.getValue("uxp27_cb_every_country"));
        countryNames.addAll(countries);
        List<String> leagueNames = new ArrayList<>();
        leagueNames.add(LanguageModLoader.getValue("jobs_filter_every_division"));
        leagueNames.addAll(leagues);
        com.rndmodgames.futtoboru.tables.recruitment.ListControls.choice(bar, "jobs_country", countryNames,
                countryFilter == null ? 0 : countries.indexOf(countryFilter) + 1,
                i -> countryFilter = i == 0 ? null : countries.get(i - 1), this::render);
        com.rndmodgames.futtoboru.tables.recruitment.ListControls.choice(bar, "jobs_division", leagueNames,
                leagueFilter == null ? 0 : leagues.indexOf(leagueFilter) + 1,
                i -> leagueFilter = i == 0 ? null : leagues.get(i - 1), this::render);
        com.rndmodgames.futtoboru.tables.recruitment.ListControls.check(bar, "uxp27_cb_open_only", openOnly,
                on -> openOnly = on, this::render);
        return bar;
    }

    /** UXP-27: the card: the pick as one press to its club page (or the job board) with a line on why */
    private VisTable primaryCard(JobsActions.BrowserPick pick) {
        if (pick.kind() == JobsActions.BrowserKind.BOARD) {
            return JobsActions.card(JobsActions.BROWSER_CARD, JobsActions.BROWSER_PRIMARY, JobsActions.BROWSER_WHY,
                    LanguageModLoader.getValue("uxp27_cb_board"), "tip_uxp27_cb_board",
                    LanguageModLoader.getValue(currentGame.getCurrentClub() == null ? "uxp27_cb_why_none"
                            : "uxp27_cb_why_no_match"), () -> {
                        if (menuManager != null) {
                            menuManager.openMenuEntry(GameScreenId.JOB_BOARD);
                        }
                    });
        }
        Club club = pick.club();
        boolean post = pick.kind() == JobsActions.BrowserKind.OPEN_POST;
        String date = post || pick.match().getMatchDateTime() == null ? ""
                : com.rndmodgames.localization.GameFormat.mediumDate(pick.match().getMatchDateTime().toLocalDate());
        return JobsActions.card(JobsActions.BROWSER_CARD, JobsActions.BROWSER_PRIMARY, JobsActions.BROWSER_WHY,
                LanguageModLoader.format(post ? "uxp27_cb_open" : "uxp27_cb_opponent", club.getName(), pick.open(), date),
                post ? "tip_uxp27_cb_open" : "tip_uxp27_cb_opponent",
                LanguageModLoader.format(post ? "uxp27_cb_why_open" : "uxp27_cb_why_opponent", club.getName(),
                        pick.open(), date), () -> {
                            if (menuManager != null) {
                                menuManager.setSelectedClubForDetail(club);
                                menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                            }
                        });
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
}


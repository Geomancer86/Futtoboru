package com.rndmodgames.futtoboru.menu;

import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.components.AutoFocusScrollPane;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.menu.MenuEntries.MenuEntry;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.club.ClubInfoScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.CupDetailScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.CupPlayoffsTable;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;
import com.rndmodgames.futtoboru.tables.draw.CupDrawScreenTable;
import com.rndmodgames.futtoboru.tables.draw.LeagueDrawScreenTable;
import com.rndmodgames.futtoboru.tables.finances.FinancesScreenTable;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;
import com.rndmodgames.futtoboru.tables.main.HomeScreenTable;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.result.MatchResultScreenTable;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.futtoboru.tables.schedule.ScheduleScreenTable;
import com.rndmodgames.futtoboru.tables.squad.SquadScreenTable;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Main Menu Manager v1
 *
 *  - Create and set the Main Menu Buttons
 *      
 *      - Dynamically depending on Job/Club/Status/Etc
 *      - 
 * 
 * @author Geomancer86
 */
public class MainMenuManager {

    // keep track
    SaveGame currentGame;
    
    // main screen reference
    VisTable parentTable;
    
    //
    private VisTable buttonsMenu = new VisTable();

    /** RF-01: the screen shown, the one before and the one before a match result (the game session's, so it
     * outlives this manager and its MainGameScreen) */
    private final ScreenNavigation navigation;
    
    // Current negotiation offer (v1.0)
    private com.rndmodgames.futtoboru.data.jobs.JobOffer currentNegotiationOffer = null;
    
    /** Left menu buttons by screen id, built from {@link MenuEntries} (U-04b) */
    private final Map<GameScreenId, VisTextButton> entryButtons = new LinkedHashMap<>();

    /** Screens visited since the last menu entry: what Back and Esc go through (U-04b) */
    private final NavigationHistory history = new NavigationHistory();

    //
    private HomeScreenTable homeScreenTable = null;
    private PersonDetailsScreenTable personDetailsScreenTable = null;
    private AuthorityScreenTable authorityScreenTable = null;
    private InboxScreenTable inboxScreenTable = null;
    private SquadScreenTable squadScreenTable = null;
    private ScheduleScreenTable scheduleScreenTable = null;
    private MatchPreviewScreenTable matchPreviewScreenTable = null;
    /** BUG-03: the match the Match Preview shows (a clicked fixture; kept for Back from its Team sheet) */
    private final PreviewSelection previewSelection = new PreviewSelection();
    /** BUG-03: true while Back is showing a screen */
    private boolean goingBack;
    private MatchResultScreenTable matchResultScreenTable = null;
    private MatchHistoryScreenTable matchHistoryScreenTable = null;
    private com.rndmodgames.futtoboru.tables.history.HistoryScreenTable historyScreenTable = null;
    private ClubInfoScreenTable clubInfoScreenTable = null;
    private FinancesScreenTable financesScreenTable = null;
    private com.rndmodgames.futtoboru.tables.club.CommitteeScreenTable committeeScreenTable = null;
    private com.rndmodgames.futtoboru.tables.club.TrainingScreenTable trainingScreenTable = null;
    private CompetitionsScreenTable competitionsScreenTable = null;
    private LeagueDetailScreenTable leagueDetailScreenTable = null;
    private CupDetailScreenTable cupDetailScreenTable = null;
    private CupPlayoffsTable cupPlayoffsTable = null;
    private LeagueDrawScreenTable leagueDrawScreenTable = null;
    private CupDrawScreenTable cupDrawScreenTable = null;
    
    // Selected league for detail view
    private com.rndmodgames.futtoboru.data.League selectedLeague = null;
    private com.rndmodgames.futtoboru.data.Competition selectedCup = null;
    
    // Job System Screens (v1.0)
    private com.rndmodgames.futtoboru.tables.jobs.ClubBrowserScreenTable clubBrowserScreenTable = null;
    private com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable clubDetailScreenTable = null;
    private com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable jobBoardScreenTable = null;
    private com.rndmodgames.futtoboru.tables.jobs.MyApplicationsScreenTable myApplicationsScreenTable = null;
    private com.rndmodgames.futtoboru.tables.jobs.JobOfferScreenTable jobOfferScreenTable = null;
    private com.rndmodgames.futtoboru.tables.jobs.NegotiationScreenTable negotiationScreenTable = null;
    
    // Player Detail Screen (v1.0)
    private com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable playerDetailScreenTable = null;

    // G-04 retained list
    private com.rndmodgames.futtoboru.tables.contracts.RetainedListScreenTable retainedListScreenTable = null;

    // TAC-04 the tactic sheet
    private com.rndmodgames.futtoboru.tables.tactics.TacticSheetScreenTable tacticSheetScreenTable = null;

    // AGM-01b the annual meeting
    private com.rndmodgames.futtoboru.tables.season.AnnualMeetingScreenTable annualMeetingScreenTable = null;
    private com.rndmodgames.futtoboru.tables.season.SeasonPageScreenTable seasonPageScreenTable = null;
    private com.rndmodgames.futtoboru.tables.contracts.SigningProposalScreenTable signingProposalScreenTable = null;

    // R-03 candidate pools
    private com.rndmodgames.futtoboru.tables.recruitment.CandidatesScreenTable candidatesScreenTable = null;
    // R-05 shortlist
    private com.rndmodgames.futtoboru.tables.recruitment.ShortlistScreenTable shortlistScreenTable = null;
    // UI-REG registrations and approaches
    private com.rndmodgames.futtoboru.tables.recruitment.RegistrationsScreenTable registrationsScreenTable = null;
    private com.rndmodgames.futtoboru.tables.recruitment.TransfersScreenTable transfersScreenTable = null;
    /** screen numbers already reported as having no screen (logged once each) */
    private final java.util.Set<GameScreenId> unsetScreensLogged = new java.util.HashSet<>();

    // Selected club for detail view and job application
    private Club selectedClubForDetail = null;
    private Club selectedClubForJobApplication = null;
    
    // Selected player for detail view (v1.0)
    private com.rndmodgames.futtoboru.data.Player selectedPlayer = null;

    // UI-LINKS-A: the person a link opened (null = the player's own page), and the country a nationality link opened
    private com.rndmodgames.futtoboru.data.Person selectedPerson = null;
    private com.rndmodgames.futtoboru.data.Country selectedCountry = null;
    private com.rndmodgames.futtoboru.tables.country.CountryScreenTable countryScreenTable = null;
    private com.rndmodgames.futtoboru.tables.laws.LawsScreenTable lawsScreenTable = null; // POL-06
    private com.rndmodgames.futtoboru.tables.club.StaffScreenTable staffScreenTable = null; // POL-10
    private com.rndmodgames.futtoboru.tables.competitions.WorldCupScreenTable worldCupScreenTable = null; // H-14c
    private com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable nationalDeskScreenTable = null; // NAT-14a
    private com.rndmodgames.futtoboru.tables.national.NationalPoolScreenTable nationalPoolScreenTable = null; // NAT-15
    private com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable nationalMatchScreenTable = null; // NAT-19
    /** NAT-19: the stand-in club the national side's tactics are edited on (null: the player's own club) */
    private com.rndmodgames.futtoboru.data.Club nationalTacticClub = null;
    private com.rndmodgames.futtoboru.tables.national.NationalHistoryScreenTable nationalHistoryScreenTable = null; // NAT-23
    private String selectedNationalSide = null; // NAT-23: the country id whose history is shown
    // MC-05: the governing body a link opened (null = the tree of all of them)
    private com.rndmodgames.futtoboru.data.Authority selectedAuthority = null;
    private com.rndmodgames.futtoboru.tables.authority.AuthoritiesScreenTable authoritiesScreenTable = null;

    // Reference to top menu table for button state updates (v1.0)
    private com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable topMenuTable = null;
    
    /**
     * 
     */
    public MainMenuManager(Game game, SaveGame currentGame, VisTable parentTable,
            com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        
        //
        this.skin = skin;
        this.currentGame = currentGame;
        this.navigation = ((com.rndmodgames.futtoboru.game.Futtoboru) game).getSession().navigation();
        this.gameRef = game;
        
        // this will always .grow()
        this.parentTable = parentTable;
        
        // other windows
        homeScreenTable = new HomeScreenTable(game);
        homeScreenTable.setMenuManager(this);
        homeScreenTable.setSkin(skin); // U-20 polish: the cards on the theme's panels
        personDetailsScreenTable = new PersonDetailsScreenTable(game);
        personDetailsScreenTable.setMenuManager(this);
        // UI-LINKS-A (LINK-03): the read-only country page, reached from any nationality link
        countryScreenTable = new com.rndmodgames.futtoboru.tables.country.CountryScreenTable(game);
        countryScreenTable.setMenuManager(this);
        lawsScreenTable = new com.rndmodgames.futtoboru.tables.laws.LawsScreenTable(game); // POL-06
        lawsScreenTable.setMenuManager(this); // UXP-23
        staffScreenTable = new com.rndmodgames.futtoboru.tables.club.StaffScreenTable(game); // POL-10
        worldCupScreenTable = new com.rndmodgames.futtoboru.tables.competitions.WorldCupScreenTable(game); // H-14c
        worldCupScreenTable.setMenuManager(this); // UXP-30
        nationalDeskScreenTable = new com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable(game); // NAT-14a
        nationalDeskScreenTable.setMenuManager(this);
        nationalPoolScreenTable = new com.rndmodgames.futtoboru.tables.national.NationalPoolScreenTable(game); // NAT-15
        nationalPoolScreenTable.setMenuManager(this);
        nationalMatchScreenTable = new com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable(game); // NAT-19
        nationalMatchScreenTable.setMenuManager(this);
        nationalHistoryScreenTable = new com.rndmodgames.futtoboru.tables.national.NationalHistoryScreenTable(game); // NAT-23
        nationalHistoryScreenTable.setMenuManager(this); // UXP-30
        authoritiesScreenTable = new com.rndmodgames.futtoboru.tables.authority.AuthoritiesScreenTable(game);
        authoritiesScreenTable.setMenuManager(this);
        authorityScreenTable = new AuthorityScreenTable(game);
        authorityScreenTable.setMenuManager(this);
        inboxScreenTable = new InboxScreenTable(game);
        inboxScreenTable.setMenuManager(this);
        inboxScreenTable.setSkin(skin); // U-20 polish: the message list as selectable rows
        squadScreenTable = new SquadScreenTable(game);
        scheduleScreenTable = new ScheduleScreenTable(game);
        scheduleScreenTable.setSkin(skin); // U-21: the cards and days on the theme
        matchPreviewScreenTable = new MatchPreviewScreenTable(game);
        matchResultScreenTable = new MatchResultScreenTable(game);
        matchHistoryScreenTable = new MatchHistoryScreenTable(game);
        historyScreenTable = new com.rndmodgames.futtoboru.tables.history.HistoryScreenTable(game);
        historyScreenTable.setMenuManager(this);
        clubInfoScreenTable = new ClubInfoScreenTable(game);
        financesScreenTable = new FinancesScreenTable(game);
        financesScreenTable.setMenuManager(this); // UXP-08
        committeeScreenTable = new com.rndmodgames.futtoboru.tables.club.CommitteeScreenTable(game);
        trainingScreenTable = new com.rndmodgames.futtoboru.tables.club.TrainingScreenTable(game);
        competitionsScreenTable = new CompetitionsScreenTable(game);
        competitionsScreenTable.setMenuManager(this);
        leagueDetailScreenTable = new LeagueDetailScreenTable(game);
        leagueDetailScreenTable.setMenuManager(this);
        
        cupDetailScreenTable = new CupDetailScreenTable(game);
        cupDetailScreenTable.setMenuManager(this);
        
        cupPlayoffsTable = new CupPlayoffsTable(game);
        cupPlayoffsTable.setMenuManager(this);
        
        // Draw Screen (v1.0)
        leagueDrawScreenTable = new LeagueDrawScreenTable(game);
        leagueDrawScreenTable.setMenuManager(this);
        
        cupDrawScreenTable = new CupDrawScreenTable(game);
        cupDrawScreenTable.setMenuManager(this);
        
        // Job System Screens (v1.0)
        clubBrowserScreenTable = new com.rndmodgames.futtoboru.tables.jobs.ClubBrowserScreenTable(game);
        clubDetailScreenTable = new com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable(game);
        jobBoardScreenTable = new com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable(game);
        myApplicationsScreenTable = new com.rndmodgames.futtoboru.tables.jobs.MyApplicationsScreenTable(game);
        jobOfferScreenTable = new com.rndmodgames.futtoboru.tables.jobs.JobOfferScreenTable(game);
        negotiationScreenTable = new com.rndmodgames.futtoboru.tables.jobs.NegotiationScreenTable(game);
        
        // Player Detail Screen (v1.0)
        playerDetailScreenTable = new com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable(game);
        playerDetailScreenTable.setMenuManager(this);

        // G-04 retained list
        retainedListScreenTable = new com.rndmodgames.futtoboru.tables.contracts.RetainedListScreenTable(game);
        retainedListScreenTable.setMenuManager(this);

        // TAC-04 the tactic sheet
        tacticSheetScreenTable = new com.rndmodgames.futtoboru.tables.tactics.TacticSheetScreenTable(
                (com.rndmodgames.futtoboru.game.Futtoboru) game);
        tacticSheetScreenTable.setMenuManager(this);

        // BUG-12 the committee's proposed signings
        signingProposalScreenTable = new com.rndmodgames.futtoboru.tables.contracts.SigningProposalScreenTable(game);
        signingProposalScreenTable.setMenuManager(this);

        // AGM-01b the annual meeting
        annualMeetingScreenTable = new com.rndmodgames.futtoboru.tables.season.AnnualMeetingScreenTable(game);
        seasonPageScreenTable = new com.rndmodgames.futtoboru.tables.season.SeasonPageScreenTable(game);
        seasonPageScreenTable.setMenuManager(this);
        annualMeetingScreenTable.setMenuManager(this);

        // R-03 candidate pools
        candidatesScreenTable = new com.rndmodgames.futtoboru.tables.recruitment.CandidatesScreenTable(game);
        shortlistScreenTable = new com.rndmodgames.futtoboru.tables.recruitment.ShortlistScreenTable(game);
        shortlistScreenTable.setMenuManager(this);
        registrationsScreenTable = new com.rndmodgames.futtoboru.tables.recruitment.RegistrationsScreenTable(game);
        registrationsScreenTable.setMenuManager(this);
        transfersScreenTable = new com.rndmodgames.futtoboru.tables.recruitment.TransfersScreenTable(game);
        transfersScreenTable.setMenuManager(this);

        // Set menu manager references
        clubBrowserScreenTable.setMenuManager(this);
        jobBoardScreenTable.setMenuManager(this);
        clubDetailScreenTable.setMenuManager(this);
        jobOfferScreenTable.setMenuManager(this);
        negotiationScreenTable.setMenuManager(this);
        myApplicationsScreenTable.setMenuManager(this);
        matchHistoryScreenTable.setMainMenuManager(this);
        
        
        // set the current screen by default; a drill-down (e.g. back from Settings) can still go Back to its entry
        // FIX-PERC-NAV: a page whose subject this manager does not hold (a man, a club...) opens on Home instead
        GameScreenId opening = MenuEntries.openingScreen(navigation.current());
        history.reset(MenuEntries.entryScreenFor(opening, menuHub));
        setActiveMainScreen(opening);
        
        /**
         * Dynamic Buttons Menu depending on the CURRENT_JOB
         */
        setDynamicButtonsMenu();
    }

    /**
     * Builds the left menu from {@link MenuEntries} for the owner's profession (U-04b). Called again when the
     * profession changes (a job offer accepted), so it starts from an empty menu.
     */
    public void setDynamicButtonsMenu() {

        buttonsMenu.clearChildren();
        entryButtons.clear();
        menuForClub = isManager();
        menuForNation = MenuEntries.hasNationalPost(currentGame);
        menuHub = hubRung();

        int lastGroup = -1;
        for (final MenuEntry entry : menuEntries()) {

            if (lastGroup >= 0 && entry.group() != lastGroup) {
                // U-20 polish: a hairline between the groups (the walker makes it 1 px) with air around it
                buttonsMenu.addSeparator().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs"))
                        .padLeft(UiTheme.space("sm")).padRight(UiTheme.space("sm"));
            }
            lastGroup = entry.group();

            final VisTextButton button = new VisTextButton(LanguageModLoader.getValue(entry.labelKey()),
                    UiTheme.style("button.toggle"));
            if (skin != null && !skin.isStock()) {
                // U-20h: a sidebar entry: flat, left aligned, the accent bar and text on the screen shown
                button.setStyle(skin.navStyle);
                button.setFocusBorderEnabled(false);
                button.getLabel().setAlignment(com.badlogic.gdx.utils.Align.left);
            }
            button.setProgrammaticChangeEvents(false);
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    openMenuEntry(entry.screen());
                }
            });

            entryButtons.put(entry.screen(), button);
            buttonsMenu.add(button).fill().growX();
            buttonsMenu.row();
        }

        syncMenuState();
        if (topMenuTable != null) {
            topMenuTable.refreshIdentity(); // U-20h: the club in the top bar follows a new post or a dismissal
        }
    }

    /** U-20h: the theme of the game screen (the menu entries' look) */
    private final com.rndmodgames.futtoboru.ui.shell.ShellSkin skin;

    /** G-05: whether the left menu was built as the club menu (a dismissal turns it into the job-seeker menu). */
    private boolean menuForClub;
    /** NAT-14a: whether the left menu was built with the national desk (a post taken or given up rebuilds it) */
    private boolean menuForNation;
    /** REV65-13: whether the left menu was built with the Transfers hub (a role rung above the base one) */
    private boolean menuHub;

    /** REV65-13: true when the owner's club runs on a role rung above the base one (the rung is data, never a name here) */
    private boolean hubRung() {
        if (currentGame == null || !isManager()) {
            return false;
        }
        com.rndmodgames.futtoboru.data.Club club = currentGame.getCurrentClub();
        String rung = com.rndmodgames.futtoboru.engine.club.RoleTitles.rungOf(currentGame, club);
        return !com.rndmodgames.futtoboru.engine.club.ClubRoles.BASE.equals(rung);
    }

    /** NAT-14a: the left menu's entries for the owner's posts now (club and/or national side) */
    private java.util.List<MenuEntry> menuEntries() {
        return MenuEntries.forPosts(isManager(), MenuEntries.hasNationalPost(currentGame), hubRung());
    }

    /** @return true if the owner works at a club (the club menu), false for the job-seeker menu (J-01) */
    private boolean isManager() {
        return MenuEntries.hasClub(currentGame);
    }

    /** AN-01: opens the season page of a football year (null: the latest), from History or the annual meeting. */
    public void openSeasonPage(Integer year) {
        seasonPageScreenTable.setSeason(year);
        setActiveMainScreen(GameScreenId.SEASON_PAGE);
    }

    /**
     * A menu entry was picked: its screen starts a new Back history. PT1-05: on match day, once the preview was
     * opened, it stays one Back away until the match is played (pre-match actions are not lost).
     */
    public void openMenuEntry(GameScreenId screen) {
        if (matchPreviewPending()) {
            history.resetKeeping(screen, GameScreenId.MATCH_PREVIEW);
        } else {
            history.reset(screen);
        }
        if (screen == GameScreenId.MAIN_SQUAD && squadScreenTable != null) {
            squadScreenTable.showPlayers(); // G-01: the menu entry opens on the players list
        }
        if (screen == GameScreenId.PERSON_DETAILS) {
            selectedPerson = null; // UI-LINKS-A: the menu entry always shows the player's own page
        }
        if (screen == GameScreenId.AUTHORITIES) {
            selectedAuthority = null; // MC-05: the button on the Authority screen opens the whole tree
        }
        setActiveMainScreen(screen);
    }

    /** PT1-05: true on match day while the player's match is still to be played */
    private boolean matchPreviewPending() {
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine engine = gameRef == null ? null
                : ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine();
        return engine != null
                && engine.getNextGameAction() == com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.MATCH_PREVIEW_ACTION;
    }

    /** DEL-RIV: the Inbox on its secretary's-desk overview (from the "Their desk" card of the player's own club). */
    public void openDesk() {
        openMenuEntry(GameScreenId.INBOX);
        if (navigation.current() == GameScreenId.INBOX && inboxScreenTable != null) {
            inboxScreenTable.showDesk(true);
        }
    }

    /** G-01: the Squad screen on its Team Sheet tab. */
    public void openTeamSheet() {
        if (navigation.current() == GameScreenId.MATCH_PREVIEW) {
            // BUG-03: from a preview the Team sheet is a step forward, so Back returns to that same preview
            // (PT1-05: even when the Squad came before the preview)
            history.push(GameScreenId.MAIN_SQUAD);
            setActiveMainScreen(GameScreenId.MAIN_SQUAD);
            if (navigation.current() == GameScreenId.MAIN_SQUAD) {
                squadScreenTable.showTeamSheet();
            }
            return;
        }
        openMenuEntry(GameScreenId.MAIN_SQUAD);
        if (navigation.current() == GameScreenId.MAIN_SQUAD) {
            squadScreenTable.showTeamSheet();
        }
    }

    /** SCOT-PRO2: opens Candidates on this pool region (the Scotch professors' letter), or the club's own when null. */
    public void openCandidatesOn(String regionId) {
        Club club = currentGame != null ? currentGame.getCurrentClub() : null;
        if (club != null && candidatesScreenTable != null) {
            candidatesScreenTable.setCurrentClub(club);
            candidatesScreenTable.showRegion(regionId);
        }
        openMenuEntry(GameScreenId.CANDIDATES);
    }

    /**
     * Back button / Esc: shows the previous screen of the history.
     *
     * @return false if there was nothing to go back to
     */
    public boolean goBack() {
        // MD-01b: on the hub's opposition card, Back closes the card and shows the hub
        if (navigation.current() == GameScreenId.MATCH_PREVIEW && matchPreviewScreenTable != null
                && matchPreviewScreenTable.closeOpposition()) {
            return true;
        }
        GameScreenId previous = history.back();
        if (previous == GameScreenId.NONE) {
            return false;
        }
        showHistoryPage(history.currentEntry());
        return true;
    }

    /** UX-01: Alt+Right, the top bar's Forward and the mouse's forward button: the page Back left last. */
    public boolean goForward() {
        NavigationHistory.Entry next = history.forward();
        if (next == null) {
            return false;
        }
        showHistoryPage(next);
        return true;
    }

    /** UX-01: a breadcrumb click: back to the page at history index {@code index} (the ones after wait in Forward). */
    public boolean goToCrumb(int index) {
        NavigationHistory.Entry page = history.goTo(index);
        if (page == null) {
            return false;
        }
        showHistoryPage(page);
        return true;
    }

    /** UX-01: shows a page of the history again: its subject selected first, the history itself unchanged */
    private void showHistoryPage(NavigationHistory.Entry page) {
        if (page.subject() != null && page.subject().restore() != null) {
            page.subject().restore().run();
        }
        goingBack = true;
        try {
            setActiveMainScreen(page.screen());
        } finally {
            goingBack = false;
        }
    }

    /** @return true if Forward has somewhere to go */
    public boolean canGoForward() {
        return history.canGoForward();
    }

    /**
     * UX-01: what an entity page is about (a player, a person, a club, a league, a cup, a country) when it is shown,
     * for the breadcrumb and so that two pages of one kind are two steps; null for any other screen.
     */
    private NavigationHistory.Subject subjectFor(GameScreenId screen) {
        switch (screen) {
        case PLAYER_DETAIL:
            com.rndmodgames.futtoboru.data.Player player = selectedPlayer;
            return player == null ? null
                    : new NavigationHistory.Subject(fullName(player.getPerson()), player, () -> setSelectedPlayer(player));
        case PERSON_DETAILS:
            com.rndmodgames.futtoboru.data.Person person = selectedPerson != null ? selectedPerson
                    : currentGame == null ? null : currentGame.getOwner();
            return person == null ? null
                    : new NavigationHistory.Subject(fullName(person), person, () -> selectedPerson = person);
        case CLUB_DETAIL:
            Club club = selectedClubForDetail;
            return club == null ? null
                    : new NavigationHistory.Subject(club.getName(), club, () -> selectedClubForDetail = club);
        case LEAGUE_DETAIL:
            com.rndmodgames.futtoboru.data.League league = selectedLeague;
            return league == null ? null
                    : new NavigationHistory.Subject(league.getName(), league, () -> selectedLeague = league);
        case CUP_DETAIL:
        case CUP_PLAYOFFS:
            com.rndmodgames.futtoboru.data.Competition cup = selectedCup;
            return cup == null ? null
                    : new NavigationHistory.Subject(cup.getName(), cup, () -> selectedCup = cup);
        case NATIONAL_HISTORY:
            String side = selectedNationalSide;
            return side == null ? null : new NavigationHistory.Subject(
                    com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(side), side,
                    () -> selectedNationalSide = side);
        case COUNTRY:
            com.rndmodgames.futtoboru.data.Country country = selectedCountry;
            return country == null ? null
                    : new NavigationHistory.Subject(country.getCommonName(), country, () -> selectedCountry = country);
        default:
            return null;
        }
    }

    private static String fullName(com.rndmodgames.futtoboru.data.Person p) {
        if (p == null) {
            return null;
        }
        String last = p.getLastname();
        return last == null || last.isBlank() ? p.getName() : p.getName() + " " + last;
    }

    /** UX-01: the readable title of a history page: its subject's name, else its screen's word */
    String pageTitle(NavigationHistory.Entry page) {
        if (page.subject() != null && page.subject().label() != null && !page.subject().label().isBlank()) {
            return page.subject().label();
        }
        return LanguageModLoader.getValue(Breadcrumb.titleKey(page.screen()));
    }

    /** UX-01: draws the breadcrumb of the history now */
    private void refreshBreadcrumb() {
        if (breadcrumbBar != null) {
            breadcrumbBar.setHelpScreen(history.current()); // HELP-CTX-01
            breadcrumbBar.show(Breadcrumb.crumbs(history.entries(), this::pageTitle, Breadcrumb.MAX_CRUMBS));
        }
    }

    /** UX-01: the bar under the top bar that shows the trail (set by the game screen; null in a bare test) */
    public void setBreadcrumbBar(com.rndmodgames.futtoboru.ui.BreadcrumbBar bar) {
        this.breadcrumbBar = bar;
        refreshBreadcrumb();
    }

    private com.rndmodgames.futtoboru.ui.BreadcrumbBar breadcrumbBar = null;

    /** @return true if Back has somewhere to go */
    public boolean canGoBack() {
        return history.canGoBack();
    }

    /**
     * FIX-CUPDRAW: the open edition of the game's first cup (charity cups aside) on the game date, not yet won; null
     * when there is none.
     */
    static com.rndmodgames.futtoboru.data.CompetitionEdition currentCupEdition(
            com.rndmodgames.futtoboru.system.SaveGame game) {
        if (game == null || game.getAllCups() == null || game.getGameDate() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Competition cup : game.getAllCups()) {
            if (cup == null || cup.getEditions() == null
                    || !com.rndmodgames.futtoboru.data.Competition.COMPETITION_CUP.equals(cup.getCompetitionType())
                    || com.rndmodgames.futtoboru.engine.cup.CharityCups.isCharity(cup)) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : cup.getEditions()) {
                if (e != null && e.getChampionsId() == null && e.getStartDate() != null && e.getEndDate() != null
                        && !game.getGameDate().isBefore(e.getStartDate())
                        && !game.getGameDate().isAfter(e.getEndDate())) {
                    return e;
                }
            }
        }
        return null;
    }

    /** The screen asked for cannot be shown (no club, nothing selected): show {@code screen} in its place. */
    private void redirectTo(GameScreenId screen) {
        history.dropCurrent();
        setActiveMainScreen(screen);
    }

    /** Highlights the menu entry of the current screen and shows or hides the Back button. */
    private void syncMenuState() {
        GameScreenId active = MenuEntries.entryScreenFor(navigation.current(), menuHub);
        for (Map.Entry<GameScreenId, VisTextButton> e : entryButtons.entrySet()) {
            e.getValue().setChecked(e.getKey() == active);
        }
        if (topMenuTable != null) {
            topMenuTable.setBackButtonVisible(history.canGoBack());
            topMenuTable.setForwardButtonVisible(history.canGoForward());
        }
        refreshBreadcrumb();
        refreshInboxBadge();
    }

    /**
     * DESK-01b: the Inbox entry shows how many letters wait for an answer, from any screen. D31: MainGameScreen also
     * calls it after every click or key, so answering a letter updates the count at once.
     */
    public void refreshInboxBadge() {
        VisTextButton inbox = entryButtons.get(GameScreenId.INBOX);
        if (inbox == null || currentGame == null) {
            return;
        }
        int n = currentGame.getGameDate() == null ? 0
                : com.rndmodgames.futtoboru.tables.inbox.InboxData.toAnswer(currentGame, currentGame.getAllMessages(),
                        currentGame.getGameDate().toLocalDate()).size();
        inbox.setText(com.rndmodgames.futtoboru.tables.inbox.InboxData.menuLabel(LanguageModLoader.getValue("inbox"), n));
    }

    /**
     * Handle the Table Switching for the Main Screen
     */
    public void setActiveMainScreen(GameScreenId screen) {

        // QOL2-U4: the Calendar is part of the Fixtures screen now; an old link or history entry lands there
        if (screen == GameScreenId.CALENDAR) {
            screen = GameScreenId.SCHEDULE;
        }

        // Clear the main table
        parentTable.clear();
        
        // Set/Change the active screen (the shown one becomes the previous one)
        navigation.show(screen);
        history.visit(screen, subjectFor(screen));
        if (currentGame != null) {
            currentGame.getPreseason().visit(screen.id()); // FS-01: "done" for the screens the August items point to
        }

        /**
         * Get the Current Club Instance
         * Can be null for unemployed players
         */
        Club currentClub = currentGame.getCurrentClub();
        
        switch (screen) {

        //
        case HOME:
            homeScreenTable.updateDynamicComponents();
            parentTable.add(homeScreenTable).grow();
            break;
            
        // 
        case INBOX:
            // Update inbox to show latest messages; U-21: opening the Inbox shows the list (a letter opens full width)
            inboxScreenTable.showList();
            inboxScreenTable.updateDynamicComponents();
            parentTable.add(inboxScreenTable).grow();
            break;
            
        case LEAGUE_DRAW:
            
            // Ensure selected league is set before showing draw screen
            if (selectedLeague == null) {
                Log.info(Log.UI_MENU, "MainMenuManager: WARNING - selectedLeague is null, attempting to recover from draw message");
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot show draw screen: selectedLeague is null, attempting recovery");
                
                // Try to recover league from mandatory draw message
                com.rndmodgames.futtoboru.data.League recoveredLeague = null;
                if (currentGame != null && currentGame.getAllMessages() != null) {
                    // Find the mandatory LEAGUE_DRAW message
                    for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
                        if (message != null) {
                            boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                            String messageType = message.getMessageType();
                            
                            if (isMandatory && 
                                messageType != null && 
                                (messageType.equals("LEAGUE_DRAW") || 
                                 messageType.equals("FIXTURE_DRAW"))) {
                                
                                Log.info(Log.UI_MENU, "MainMenuManager: Found mandatory draw message: " + message.getTitle());
                                
                                // Method 1: Get league ID from actionData (preferred method)
                                if (message.getActionData() instanceof Long) {
                                    Long leagueId = (Long) message.getActionData();
                                    Log.info(Log.UI_MENU, "MainMenuManager: Recovering league ID from actionData: " + leagueId);
                                    
                                    // Find league in SaveGame
                                    if (currentGame.getMainAuthority() != null && 
                                        currentGame.getMainAuthority().getLeagues() != null) {
                                        for (com.rndmodgames.futtoboru.data.League l : 
                                             currentGame.getMainAuthority().getLeagues()) {
                                            if (l != null && l.getId() != null && l.getId().equals(leagueId)) {
                                                recoveredLeague = l;
                                                Log.info(Log.UI_MENU, "MainMenuManager: Recovered league by ID: " + recoveredLeague.getName());
                                                break;
                                            }
                                        }
                                    }
                                } else {
                                    // Method 2: Extract league name from message title (fallback)
                                    // Title format: "League Fixture Draw - {League Name}"
                                    String title = message.getTitle();
                                    if (title != null && title.contains(" - ")) {
                                        String leagueName = title.substring(title.lastIndexOf(" - ") + 3).trim();
                                        Log.info(Log.UI_MENU, "MainMenuManager: Attempting to recover league by name from title: " + leagueName);
                                        
                                        // Find league by name
                                        if (currentGame.getMainAuthority() != null && 
                                            currentGame.getMainAuthority().getLeagues() != null) {
                                            for (com.rndmodgames.futtoboru.data.League l : 
                                                 currentGame.getMainAuthority().getLeagues()) {
                                                if (l != null && l.getName() != null && l.getName().equals(leagueName)) {
                                                    recoveredLeague = l;
                                                    Log.info(Log.UI_MENU, "MainMenuManager: Recovered league by name: " + recoveredLeague.getName() + " (ID: " + recoveredLeague.getId() + ")");
                                                    break;
                                                }
                                            }
                                        }
                                        
                                        // If exact match failed, try partial match
                                        if (recoveredLeague == null) {
                                            Log.info(Log.UI_MENU, "MainMenuManager: Exact name match failed, trying partial match");
                                            for (com.rndmodgames.futtoboru.data.League l : 
                                                 currentGame.getMainAuthority().getLeagues()) {
                                                if (l != null && l.getName() != null && l.getName().contains(leagueName)) {
                                                    recoveredLeague = l;
                                                    Log.info(Log.UI_MENU, "MainMenuManager: Recovered league by partial name match: " + recoveredLeague.getName() + " (ID: " + recoveredLeague.getId() + ")");
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                    
                                    // Method 3: Try to extract from message content as last resort
                                    if (recoveredLeague == null && message.getPlainTextMessage() != null) {
                                        String content = message.getPlainTextMessage();
                                        // Content format: "The fixture draw for the {League Name} is ready..."
                                        if (content.contains("fixture draw for the ")) {
                                            int startIdx = content.indexOf("fixture draw for the ") + "fixture draw for the ".length();
                                            int endIdx = content.indexOf(" is", startIdx);
                                            if (endIdx > startIdx) {
                                                String leagueName = content.substring(startIdx, endIdx).trim();
                                                Log.info(Log.UI_MENU, "MainMenuManager: Attempting to recover league by name from content: " + leagueName);
                                                
                                                if (currentGame.getMainAuthority() != null && 
                                                    currentGame.getMainAuthority().getLeagues() != null) {
                                                    for (com.rndmodgames.futtoboru.data.League l : 
                                                         currentGame.getMainAuthority().getLeagues()) {
                                                        if (l != null && l.getName() != null && l.getName().equals(leagueName)) {
                                                            recoveredLeague = l;
                                                            Log.info(Log.UI_MENU, "MainMenuManager: Recovered league by name from content: " + recoveredLeague.getName() + " (ID: " + recoveredLeague.getId() + ")");
                                                            break;
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                
                                // If we found a league, stop searching
                                if (recoveredLeague != null) {
                                    break;
                                }
                            }
                        }
                    }
                }
                
                if (recoveredLeague != null) {
                    // Successfully recovered league, set it and continue
                    this.selectedLeague = recoveredLeague;
                    Log.info(Log.UI_MENU, "MainMenuManager: Successfully recovered league, showing draw screen");
                } else {
                    // Failed to recover league, fallback to inbox
                    Log.info(Log.UI_MENU, "MainMenuManager: ERROR - Could not recover league from message, falling back to inbox");
                    Log.error(Log.UI_MENU, "MainMenuManager", "Cannot show draw screen: selectedLeague is null and recovery failed");
                    redirectTo(GameScreenId.INBOX);
                    return;
                }
            }
            
            Log.info(Log.UI_MENU, "MainMenuManager: Showing draw screen for league: " + selectedLeague.getName() + " (ID: " + selectedLeague.getId() + ")");
            
            // Set selected league in draw screen
            leagueDrawScreenTable.setSelectedLeague(selectedLeague);
            
            // Update dynamic components
            leagueDrawScreenTable.updateDynamicComponents();
            
            // Add to parent table
            parentTable.add(leagueDrawScreenTable).grow().fill();
            
            break;
            
        case CUP_DRAW:
            Log.info(Log.UI_MENU, "MainMenuManager: Showing cup draw screen");
            
            // Try to find edition ID from draw message
            com.rndmodgames.futtoboru.data.CompetitionEdition edition = null;
            if (currentGame != null && currentGame.getAllMessages() != null) {
                for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
                    if (message != null && message.getIsMandatory() != null && message.getIsMandatory() &&
                        "CUP_DRAW".equals(message.getMessageType())) {
                        
                        if (message.getActionData() instanceof Long) {
                            Long editionId = (Long) message.getActionData();
                            // Find edition in any cup
                            for (com.rndmodgames.futtoboru.data.Competition cup : currentGame.getAllCups()) {
                                if (cup.getEditions() != null) {
                                    for (com.rndmodgames.futtoboru.data.CompetitionEdition ed : cup.getEditions()) {
                                        if (ed.getId().equals(editionId)) {
                                            edition = ed;
                                            break;
                                        }
                                    }
                                }
                                if (edition != null) break;
                            }
                        }
                        break;
                    }
                }
            }
            
            if (edition == null) {
                // FIX-CUPDRAW: no draw pending: the season's FA Cup, whose screen says when its next draw is
                edition = currentCupEdition(currentGame);
            }
            if (edition != null) {
                cupDrawScreenTable.setCompetitionEdition(edition);
                parentTable.add(cupDrawScreenTable).grow().fill();
            } else {
                Log.error(Log.UI_MENU, "MainMenuManager", "Could not find competition edition for cup draw");
                redirectTo(GameScreenId.INBOX);
            }
            
            break;
           
        // 
        case AUTHORITY:
            
            //
            authorityScreenTable.updateDynamicComponents();
            parentTable.add(authorityScreenTable).grow();
            
            break;
        
        //
        case PERSON_DETAILS:

            // UI-LINKS-A (LINK-02): a link set a person to show; the menu entry (selectedPerson null) shows the owner
            personDetailsScreenTable.updateDynamicPersonComponents(
                    selectedPerson != null ? selectedPerson : currentGame.getOwner());
            parentTable.add(personDetailsScreenTable).grow();

            break;

        // MC-05: the governing bodies
        case AUTHORITIES:
            authoritiesScreenTable.updateDynamicComponents(selectedAuthority);
            parentTable.add(authoritiesScreenTable).grow();
            break;

        // H-14c: the World Cup
        case WORLD_CUP:
            worldCupScreenTable.updateDynamicComponents();
            parentTable.add(worldCupScreenTable).grow();
            break;

        // NAT-14a: the national desk
        case NATIONAL_DESK:
            nationalDeskScreenTable.updateDynamicComponents();
            parentTable.add(nationalDeskScreenTable).grow();
            break;

        // NAT-15: the national manager's squad pool
        case NATIONAL_POOL:
            nationalPoolScreenTable.updateDynamicComponents();
            parentTable.add(nationalPoolScreenTable).grow();
            break;

        // NAT-19: the player's international on its match day
        case NATIONAL_MATCH:
            nationalMatchScreenTable.updateDynamicComponents();
            parentTable.add(nationalMatchScreenTable).grow();
            break;

        // NAT-23: a national side's history
        case NATIONAL_HISTORY:
            if (selectedNationalSide == null) {
                redirectTo(GameScreenId.NATIONAL_DESK);
                return;
            }
            nationalHistoryScreenTable.updateDynamicComponents(selectedNationalSide);
            parentTable.add(nationalHistoryScreenTable).grow();
            break;

        // POL-10: the club's staff posts
        case STAFF:
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            staffScreenTable.updateDynamicComponents();
            parentTable.add(staffScreenTable).grow();
            break;

        // POL-06: the laws of the season
        case LAWS:
            lawsScreenTable.updateDynamicComponents();
            parentTable.add(lawsScreenTable).grow();
            break;

        // UI-LINKS-A (LINK-03): the read-only country page (a nationality link set the country)
        case COUNTRY:
            if (selectedCountry == null) {
                redirectTo(GameScreenId.PERSON_DETAILS);
                return;
            }
            countryScreenTable.updateDynamicComponents(selectedCountry);
            parentTable.add(countryScreenTable).grow();
            break;

        //
        case MAIN_SQUAD:
            
            // Set the Squad that player controls to show on Squad Screen
            // NOTE: Redirect to home if unemployed (no club)
            if (currentClub == null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot access Squad screen: player is unemployed (no club)");
                redirectTo(GameScreenId.HOME);
                return;
            }
            squadScreenTable.setCurrentClub(currentClub);
            
            // Update dynamic components
            squadScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(squadScreenTable).grow();

            break;

        case RETAINED_LIST:
            // G-04: the club's retained list (from the Squad screen or the April letter)
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            retainedListScreenTable.setCurrentClub(currentClub);
            retainedListScreenTable.updateDynamicComponents();
            parentTable.add(retainedListScreenTable).grow();
            break;

        case TACTICS:
            // TAC-04: the tactic sheet (from the team sheet's tactics card or the match hub's orders)
            if (currentClub == null && nationalTacticClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            tacticSheetScreenTable.setCurrentClub(nationalTacticClub != null ? nationalTacticClub : currentClub);
            tacticSheetScreenTable.updateDynamicComponents();
            parentTable.add(com.rndmodgames.futtoboru.ui.UiScroll.vertical(tacticSheetScreenTable)).grow();
            break;

        case SIGNING_PROPOSAL:
            // BUG-12: the men the committee would sign on 1 May (from its letter)
            signingProposalScreenTable.updateDynamicComponents();
            parentTable.add(signingProposalScreenTable).grow();
            break;

        case ANNUAL_MEETING:
            // AGM-01b: the annual meeting (from the League's letter); kept open after the player leaves the club
            if (currentClub != null) {
                annualMeetingScreenTable.setCurrentClub(currentClub);
            }
            annualMeetingScreenTable.updateDynamicComponents();
            parentTable.add(annualMeetingScreenTable).grow();
            break;

        case SEASON_PAGE:
            // AN-01: the season page (from History, or at the end of the annual meeting)
            if (currentClub != null) {
                seasonPageScreenTable.setCurrentClub(currentClub);
            }
            seasonPageScreenTable.updateDynamicComponents();
            parentTable.add(seasonPageScreenTable).grow();
            break;

        case CANDIDATES:
            // R-03: the candidate pools of the club's region (read-only until R-05/R-07)
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            candidatesScreenTable.setCurrentClub(currentClub);
            candidatesScreenTable.updateDynamicComponents();
            parentTable.add(candidatesScreenTable).grow();
            break;

        case SHORTLIST:
            // R-05: the club's shortlist and adverts (from Candidates or a recruitment letter)
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            shortlistScreenTable.setCurrentClub(currentClub);
            shortlistScreenTable.updateDynamicComponents();
            parentTable.add(shortlistScreenTable).grow();
            break;

        case TRANSFERS:
            // REV65-13: the hub of buying and selling
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            transfersScreenTable.setCurrentClub(currentClub);
            transfersScreenTable.updateDynamicComponents();
            parentTable.add(transfersScreenTable).grow();
            break;

        case REGISTRATIONS:
            // UI-REG: read-only list of registrations, approaches, offers and watch trips
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            registrationsScreenTable.setCurrentClub(currentClub);
            registrationsScreenTable.updateDynamicComponents();
            parentTable.add(registrationsScreenTable).grow();
            break;

        case SCHEDULE:

            // REV65-14: the page reserves its scroll bar's lane (MonthView.page), so its width is right on the first frame
            // Set the Club for the Schedule Screen
            // NOTE: Redirect to home if unemployed (no club)
            if (currentClub == null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot access Schedule screen: player is unemployed (no club)");
                redirectTo(GameScreenId.HOME);
                return;
            }
            scheduleScreenTable.setCurrentClub(currentClub);
            
            // Update dynamic components
            scheduleScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(scheduleScreenTable).grow();
            
            break;
            
        case MATCH_PREVIEW:

            // BUG-03: the fixture clicked in the Calendar (again on Back from its Team sheet); any other way here
            // shows the next playable match
            matchPreviewScreenTable.setSelectedMatch(previewSelection.take(goingBack));
            // Update dynamic components
            matchPreviewScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(matchPreviewScreenTable).grow();
            
            // to get back to the previous screen after the match
            navigation.setBeforeMatch(navigation.previous());
            
            break;
            
        case MATCH_RESULT:

            // Update dynamic components
            matchResultScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(matchResultScreenTable).grow();
            
            break;
            
        case MATCH_HISTORY:

            // Set Match History Current Club
            // NOTE: Redirect to home if unemployed (no club)
            if (currentClub == null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot access Match History screen: player is unemployed (no club)");
                redirectTo(GameScreenId.HOME);
                return;
            }
            matchHistoryScreenTable.setCurrentClub(currentClub);
            
            // Update dynamic components
            matchHistoryScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(matchHistoryScreenTable).grow();
            
            break;
            
        case HISTORY:
            // V-01: the menu entry showed an empty panel (the case was missing here)
            historyScreenTable.updateDynamicComponents();
            parentTable.add(historyScreenTable).grow();
            break;

        case COMPETITIONS:
            
            // Update dynamic components
            competitionsScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(competitionsScreenTable).grow();
            
            break;
            
        case LEAGUE_DETAIL:
            
            // Ensure selected league is set before showing league detail screen
            if (selectedLeague == null) {
                Log.info(Log.UI_MENU, "MainMenuManager: WARNING - selectedLeague is null for league detail screen");
                Log.info(Log.UI_MENU, "MainMenuManager", "No league selected for detail view, redirecting to competitions");
                redirectTo(GameScreenId.COMPETITIONS);
                return;
            }
            
            Log.info(Log.UI_MENU, "MainMenuManager: Showing league detail screen for league: " + selectedLeague.getName() + " (ID: " + selectedLeague.getId() + ")");
            
            // Set selected league in league detail screen (this calls updateDynamicComponents internally)
            leagueDetailScreenTable.setSelectedLeague(selectedLeague);
            
            // Set as main content
            parentTable.add(leagueDetailScreenTable).grow().fill();
            
            break;
            
        case CUP_DETAIL:
            if (selectedCup == null) {
                redirectTo(GameScreenId.COMPETITIONS);
                return;
            }
            cupDetailScreenTable.setSelectedCup(selectedCup);
            parentTable.add(cupDetailScreenTable).grow().fill();
            break;
            
        case CUP_PLAYOFFS:
            if (selectedCup == null) {
                redirectTo(GameScreenId.COMPETITIONS);
                return;
            }
            // Find current edition
            com.rndmodgames.futtoboru.data.CompetitionEdition cupEd = null;
            java.time.LocalDateTime now = currentGame.getGameDate();
            for (com.rndmodgames.futtoboru.data.CompetitionEdition ed : selectedCup.getEditions()) {
                if (ed.getStartDate() != null && ed.getEndDate() != null &&
                    !now.isBefore(ed.getStartDate()) && !now.isAfter(ed.getEndDate())) {
                    cupEd = ed;
                    break;
                }
            }
            if (cupEd == null && !selectedCup.getEditions().isEmpty()) {
                cupEd = selectedCup.getEditions().get(selectedCup.getEditions().size() - 1);
            }
            
            if (cupEd != null) {
                cupPlayoffsTable.setCompetitionEdition(cupEd);
                parentTable.add(cupPlayoffsTable).grow().fill();
            } else {
                redirectTo(GameScreenId.COMPETITIONS);
            }
            break;
            
        case CLUB_INFO:
            
            // Update dynamic components
            // NOTE: Redirect to home if unemployed (no club)
            if (currentClub == null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot access Club Info screen: player is unemployed (no club)");
                redirectTo(GameScreenId.HOME);
                return;
            }
            clubInfoScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(clubInfoScreenTable).grow();
            
            break;
            
        case COMMITTEE:
            // G-05: the club's committee (expectations, confidence in words, members)
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            committeeScreenTable.updateDynamicComponents();
            parentTable.add(committeeScreenTable).grow();
            break;

        case TRAINING:
            // G-09: the club's week of training, the trainer, a week away before a cup tie, the last weeks
            if (currentClub == null) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            trainingScreenTable.updateDynamicComponents();
            parentTable.add(trainingScreenTable).grow();
            break;

        case FINANCES:
            
            // Update dynamic components
            // NOTE: Redirect to home if unemployed (no club)
            if (currentClub == null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Cannot access Finances screen: player is unemployed (no club)");
                redirectTo(GameScreenId.HOME);
                return;
            }
            financesScreenTable.updateDynamicComponents();
            
            // Set as main content
            parentTable.add(financesScreenTable).grow();
            
            break;
        
        // Job System Screens (v1.0)
        case CLUB_BROWSER:
            clubBrowserScreenTable.updateDynamicComponents();
            parentTable.add(clubBrowserScreenTable).grow();
            break;
            
        case CLUB_DETAIL:
            Log.info(Log.UI_MENU, "MainMenuManager", "=== Switching to GameScreenId.CLUB_DETAIL ===");
            Log.info(Log.UI_MENU, "[MainMenuManager] ===== Switching to GameScreenId.CLUB_DETAIL =====");
            Log.info(Log.UI_MENU, "[MainMenuManager] clubDetailScreenTable: " + (clubDetailScreenTable != null ? "OK" : "NULL"));
            Log.info(Log.UI_MENU, "[MainMenuManager] selectedClubForDetail: " + (selectedClubForDetail != null ? selectedClubForDetail.getName() : "NULL"));
            
            if (selectedClubForDetail != null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Calling updateDynamicComponents with club: " + selectedClubForDetail.getName());
                Log.info(Log.UI_MENU, "[MainMenuManager] Calling updateDynamicComponents...");
                clubDetailScreenTable.updateDynamicComponents(selectedClubForDetail);
                
                Log.info(Log.UI_MENU, "MainMenuManager", "Adding clubDetailScreenTable to parentTable...");
                Log.info(Log.UI_MENU, "[MainMenuManager] Adding clubDetailScreenTable to parentTable...");
                parentTable.add(clubDetailScreenTable).grow();
                
                Log.info(Log.UI_MENU, "MainMenuManager", "Screen added successfully");
                Log.info(Log.UI_MENU, "[MainMenuManager] GameScreenId.CLUB_DETAIL added to parentTable");
            } else {
                Log.error(Log.UI_MENU, "MainMenuManager", "No club selected for detail view");
                Log.error(Log.UI_MENU, "[MainMenuManager] ERROR: No club selected, redirecting to GameScreenId.CLUB_BROWSER");
                redirectTo(GameScreenId.CLUB_BROWSER);
            }
            break;
            
        case JOB_BOARD:
            Log.info(Log.UI_MENU, "[MainMenuManager] ===== Switching to GameScreenId.JOB_BOARD =====");
            System.out.flush();
            Log.info(Log.UI_MENU, "MainMenuManager", "=== Switching to GameScreenId.JOB_BOARD ===");
            
            if (jobBoardScreenTable != null) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Calling updateDynamicComponents...");
                Log.info(Log.UI_MENU, "[MainMenuManager] Calling updateDynamicComponents...");
                jobBoardScreenTable.updateDynamicComponents();
                
                Log.info(Log.UI_MENU, "MainMenuManager", "Adding jobBoardScreenTable to parentTable...");
                Log.info(Log.UI_MENU, "[MainMenuManager] Adding jobBoardScreenTable to parentTable...");
                parentTable.add(jobBoardScreenTable).grow();
                
                Log.info(Log.UI_MENU, "MainMenuManager", "Screen added successfully");
                Log.info(Log.UI_MENU, "[MainMenuManager] GameScreenId.JOB_BOARD added to parentTable");
            } else {
                Log.error(Log.UI_MENU, "MainMenuManager", "jobBoardScreenTable is NULL!");
                Log.error(Log.UI_MENU, "[MainMenuManager] ERROR: jobBoardScreenTable is NULL!");
            }
            break;
            
        case MY_APPLICATIONS:
            myApplicationsScreenTable.updateDynamicComponents();
            parentTable.add(myApplicationsScreenTable).grow();
            break;
            
        case JOB_OFFER:
            jobOfferScreenTable.updateDynamicComponents();
            parentTable.add(jobOfferScreenTable).grow();
            break;
            
        case NEGOTIATION:
            if (currentNegotiationOffer != null) {
                negotiationScreenTable.setCurrentOffer(currentNegotiationOffer);
            }
            negotiationScreenTable.updateDynamicComponents();
            parentTable.add(negotiationScreenTable).grow();
            break;
            
        case PLAYER_DETAIL:
            if (selectedPlayer != null) {
                playerDetailScreenTable.updateDynamicComponents(selectedPlayer);
                parentTable.add(playerDetailScreenTable).grow();
            } else {
                Log.error(Log.UI_MENU, "MainMenuManager", "No player selected for detail view");
                redirectTo(GameScreenId.MAIN_SQUAD);
            }
            break;
        
        //
        default:
            // an id no screen answers to (LEAGUE, WORLD, NONE, an old save's number): Home, never a blank centre panel
            if (unsetScreensLogged.add(screen)) {
                Log.info(Log.UI_MENU, "SCREEN NOT SET UP: " + screen + ", showing Home");
            }
            if (screen != GameScreenId.HOME) {
                redirectTo(GameScreenId.HOME);
                return;
            }
            break;
        }
        
        /**
         * NOTE: this is where we set the final alignment of the MAIN / CENTRAL SCREEN
         */
        parentTable.top().left();
        fitContent();
        addBackToMatchBar();

        syncMenuState();
    }

    /** Name of the "Back to the match" button, for the headless flow test. */
    public static final String BACK_TO_MATCH_NAME = "hub-back-to-match";

    /**
     * MD-01a: a "Back to the match" bar over a screen whose Back leads to the match preview (opened from the hub);
     * the mouse's Back button and Esc do the same.
     */
    private void addBackToMatchBar() {
        if (!com.rndmodgames.futtoboru.tables.match.preview.MatchHub.showsBackBar(history.screens())
                || parentTable.getChildren().size != 1) {
            return;
        }
        Actor content = parentTable.getChildren().first();
        parentTable.clearChildren();
        VisTable bar = new VisTable(true);
        bar.setBackground(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.card());
        VisTextButton back = new VisTextButton(LanguageModLoader.getValue("hub_back_to_match"),
                UiTheme.style("button.primary"));
        back.setName(BACK_TO_MATCH_NAME);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Log.info(Log.UI_MENU, "MainMenuManager", "Back to the match");
                goBack();
            }
        });
        bar.add(back).left().pad(UiTheme.space("xs"));
        bar.add(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.dim(
                LanguageModLoader.getValue("hub_back_note"))).left().growX();
        parentTable.add(bar).growX().top().row();
        parentTable.add(content).grow();
    }
    
    /**
     * V-01: every content screen starts at the top (not centred in the window), and one that has no scroll pane of
     * its own scrolls vertically when it is taller than the window (Authorities, Finances, Club Info at 1280x720).
     */
    private void fitContent() {
        if (parentTable.getChildren().size != 1) {
            return;
        }
        Actor content = parentTable.getChildren().first();
        if (content instanceof Table) {
            ((Table) content).top();
        }
        if (!(content instanceof VisTable) || containsScrollPane(content)) {
            return;
        }
        parentTable.clearChildren();
        AutoFocusScrollPane scroll = new AutoFocusScrollPane((VisTable) content);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        scroll.setFlickScroll(false);
        scroll.setScrollingDisabled(true, false);
        parentTable.add(scroll).grow();
    }

    private static boolean containsScrollPane(Actor actor) {
        if (actor instanceof ScrollPane) {
            return true;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                if (containsScrollPane(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Allow to call this from other places after data is updated
     * 
     *  - this is used to automatically update the current screen, as it will have dynamic data
     */
    public void updateDynamicComponents() {
        refreshInboxBadge(); // DESK-01b: a new day may bring or lapse letters to answer

        // G-05: the committee dismissed the secretary (or he took a post): the menu follows, and a club screen
        // without a club goes Home
        if (menuForClub != isManager() || menuForNation != MenuEntries.hasNationalPost(currentGame) || menuHub != hubRung()) {
            setDynamicButtonsMenu();
            if (!isManager() && menuEntries().stream()
                    .noneMatch(e -> e.screen() == MenuEntries.entryScreenFor(navigation.current(), menuHub))) {
                openMenuEntry(GameScreenId.HOME);
                return;
            }
        }
        
        switch(navigation.current()) {
        
        case HOME:
            homeScreenTable.updateDynamicComponents();
            break;

        case MAIN_SQUAD:
            squadScreenTable.updateDynamicComponents();
            break;

        case RETAINED_LIST:
            retainedListScreenTable.updateDynamicComponents();
            break;

        case TACTICS:
            tacticSheetScreenTable.updateDynamicComponents();
            break;

        case SIGNING_PROPOSAL:
            signingProposalScreenTable.updateDynamicComponents();
            break;

        case ANNUAL_MEETING:
            annualMeetingScreenTable.updateDynamicComponents();
            break;

        case SEASON_PAGE:
            seasonPageScreenTable.updateDynamicComponents();
            break;

        case CANDIDATES:
            candidatesScreenTable.updateDynamicComponents();
            break;

        case SHORTLIST:
            shortlistScreenTable.updateDynamicComponents();
            break;

        case REGISTRATIONS:
            registrationsScreenTable.updateDynamicComponents();
            break;

        case TRANSFERS:
            transfersScreenTable.updateDynamicComponents(); // REV65-13: a bid answered shows at once
            break;
        
        case AUTHORITY:
            authorityScreenTable.updateDynamicComponents();
            break;
        
        case SCHEDULE:
            scheduleScreenTable.updateDynamicComponents();
            break;

        case FINANCES:
            financesScreenTable.updateDynamicComponents();
            break;

        case COMMITTEE:
            committeeScreenTable.updateDynamicComponents();
            break;

        case TRAINING:
            trainingScreenTable.updateDynamicComponents();
            break;

        case AUTHORITIES:
            authoritiesScreenTable.updateDynamicComponents(selectedAuthority);
            break;

        case WORLD_CUP:
            worldCupScreenTable.updateDynamicComponents(); // H-14c: a new day moves the tournament on
            break;

        case NATIONAL_DESK:
            nationalDeskScreenTable.updateDynamicComponents(); // NAT-14a: call-ups and results show on their day
            break;

        case NATIONAL_POOL:
            nationalPoolScreenTable.updateDynamicComponents(); // NAT-15
            break;

        case NATIONAL_MATCH:
            nationalMatchScreenTable.updateDynamicComponents(); // NAT-19
            break;

        case NATIONAL_HISTORY:
            if (selectedNationalSide != null) {
                nationalHistoryScreenTable.updateDynamicComponents(selectedNationalSide); // NAT-23
            }
            break;

        case STAFF:
            staffScreenTable.updateDynamicComponents(); // POL-10: a hire or a new day shows at once
            break;

        case LAWS:
            lawsScreenTable.updateDynamicComponents(); // POL-06: a rule changing on the day shows at once
            break;

        case COUNTRY:
            // UI-LINKS-A (LINK-03): keep the country page in step with the day (clubs promoted, renamed, etc.)
            if (selectedCountry != null) {
                countryScreenTable.updateDynamicComponents(selectedCountry);
            }
            break;

        case PLAYER_DETAIL:
            // Refresh player detail screen if a player is selected
            if (selectedPlayer != null) {
                playerDetailScreenTable.updateDynamicComponents(selectedPlayer);
            }
            break;
            
        case INBOX:
            inboxScreenTable.updateDynamicComponents();
            break;
            
        case COMPETITIONS:
            competitionsScreenTable.updateDynamicComponents();
            break;
            
        case HISTORY:
            historyScreenTable.updateDynamicComponents();
            break;
            
        case LEAGUE_DETAIL:
            
            // Update dynamic components with selected league
            // Note: Only update if league is selected - don't re-add screen to parentTable
            // The screen is already added in setActiveMainScreen, just update its content
            if (selectedLeague != null) {
                // Ensure the screen's selectedLeague is in sync with MainMenuManager's selectedLeague
                // Sync the reference first, then update (to avoid triggering update twice)
                leagueDetailScreenTable.syncSelectedLeague(selectedLeague);
                leagueDetailScreenTable.updateDynamicComponents();
            } else {
                // If selectedLeague is null, redirect to competitions screen
                Log.info(Log.UI_MENU, "MainMenuManager: selectedLeague is null during updateDynamicComponents, redirecting to competitions");
                setActiveMainScreen(GameScreenId.COMPETITIONS);
            }
            
            break;
            
        case CUP_DETAIL:
            if (selectedCup != null) {
                cupDetailScreenTable.updateDynamicComponents();
            }
            break;
            
        case CUP_PLAYOFFS:
            if (selectedCup != null) {
                cupPlayoffsTable.updateDynamicComponents();
            }
            break;
            
        case LEAGUE_DRAW:
            
            // Update dynamic components with selected league
            if (selectedLeague != null) {
                leagueDrawScreenTable.setSelectedLeague(selectedLeague);
            }
            
            // Set as main content
            parentTable.add(leagueDrawScreenTable).grow();
            
            break;
            
        case CUP_DRAW:
            // Content is already updated in setCompetitionEdition
            parentTable.add(cupDrawScreenTable).grow();
            break;
            
        case MATCH_HISTORY:
            
            // Update match history screen with current club
            Club currentClub = currentGame != null ? currentGame.getCurrentClub() : null;
            if (currentClub != null) {
                matchHistoryScreenTable.setCurrentClub(currentClub);
            }
            matchHistoryScreenTable.updateDynamicComponents();
            
            break;

        // J-01: the job screens follow the day too (offers lapse, posts are filled and advertised)
        case CLUB_BROWSER:
            clubBrowserScreenTable.updateDynamicComponents();
            break;

        case CLUB_DETAIL:
            if (selectedClubForDetail != null) {
                clubDetailScreenTable.updateDynamicComponents(selectedClubForDetail);
            }
            break;

        case JOB_BOARD:
            jobBoardScreenTable.updateDynamicComponents();
            break;

        case MY_APPLICATIONS:
            myApplicationsScreenTable.updateDynamicComponents();
            break;

        case JOB_OFFER:
            jobOfferScreenTable.updateDynamicComponents();
            break;

        case NEGOTIATION:
            negotiationScreenTable.updateDynamicComponents();
            break;

        default:
            //ignore
            break;
        }
    }

    //
    public VisTable getButtonsMenu() {
        return buttonsMenu;
    }

    public void setButtonsMenu(VisTable buttonsMenu) {
        this.buttonsMenu = buttonsMenu;
    }
    
    /**
     * Set current negotiation offer (v1.0)
     */
    public void setCurrentNegotiationOffer(com.rndmodgames.futtoboru.data.jobs.JobOffer offer) {
        this.currentNegotiationOffer = offer;
    }
    
    /**
     * Set selected club for detail view (v1.0)
     */
    public void setSelectedClubForDetail(Club club) {
        this.selectedClubForDetail = club;
    }
    
    /**
     * Set selected club for job application (v1.0)
     */
    public void setSelectedClubForJobApplication(Club club) {
        this.selectedClubForJobApplication = club;
    }
    
    /**
     * Get selected club for detail view (v1.0)
     */
    public Club getSelectedClubForDetail() {
        return selectedClubForDetail;
    }
    
    /**
     * Get selected club for job application (v1.0)
     */
    public Club getSelectedClubForJobApplication() {
        return selectedClubForJobApplication;
    }
    
    /**
     * Set selected league for detail view (v1.0)
     */
    public void setSelectedLeague(com.rndmodgames.futtoboru.data.League league) {
        this.selectedLeague = league;
    }
    
    /**
     * Get selected league for detail view (v1.0)
     */
    public com.rndmodgames.futtoboru.data.League getSelectedLeague() {
        return selectedLeague;
    }

    /**
     * G-03: opens the result and report of a played match (any club's: Match History, a cup's schedule, a league's
     * latest results, an inbox result). Continue on the result screen comes back to the screen it was opened from.
     */
    /**
     * BUG-03: the Match Preview of {@code match} (a click on a fixture in the Calendar or Schedule). A future match
     * is shown read-only (no Play, no Watch); a played one opens its result instead.
     */
    public void showMatchPreview(com.rndmodgames.futtoboru.data.Match match) {
        if (match != null && Boolean.TRUE.equals(match.getIsPlayed())) {
            showMatchResult(match);
            return;
        }
        previewSelection.choose(match);
        setActiveMainScreen(GameScreenId.MATCH_PREVIEW);
    }

    public void showMatchResult(com.rndmodgames.futtoboru.data.Match match) {
        if (match == null || match.getIsPlayed() == null || !match.getIsPlayed()) {
            return;
        }
        matchResultScreenTable.setSelectedMatch(match);
        if (navigation.current() != GameScreenId.MATCH_RESULT) {
            navigation.setBeforeMatch(navigation.current());
        }
        setActiveMainScreen(GameScreenId.MATCH_RESULT);
    }

    /** The result screen shows the current club's latest played match again (the top bar's Match Result). */
    /** CMP-01: the result of the match just played starts with the minute ticker (Play match, not Watch). */
    public void showLatestMatchResultWithTicker() {
        matchResultScreenTable.playTickerNext();
        showLatestMatchResult();
    }

    /**
     * DESK-02: keys 1-9 open the left menu's entries in their order (1 = the first).
     *
     * @return true when there is an entry {@code number}
     */
    public boolean openMenuEntryAt(int number) {
        java.util.List<MenuEntry> entries = menuEntries();
        if (number < 1 || number > entries.size()) {
            return false;
        }
        openMenuEntry(entries.get(number - 1).screen());
        return true;
    }

    /** QOL-05: the Schedule with {@code day} picked in Arrange a friendly (Back returns to the Calendar). */
    public void arrangeFriendlyOn(java.time.LocalDate day) {
        scheduleScreenTable.pickForFriendly(day);
        setActiveMainScreen(GameScreenId.SCHEDULE);
    }

    /**
     * PT1-08: the bar's "Make the draw" pressed while the draw screen shows: the whole draw at once.
     *
     * @return true when a draw screen took the press
     */
    public boolean drawAllOnScreen() {
        if (navigation.current() == GameScreenId.CUP_DRAW) {
            return cupDrawScreenTable.drawAll();
        }
        if (navigation.current() == GameScreenId.LEAGUE_DRAW) {
            return leagueDrawScreenTable.drawAll();
        }
        return false;
    }

    /**
     * POL-27: the full-time panel's one primary click and Enter: back to the desk, the screen the match was opened from.
     *
     * @return true when the result screen was showing and has been left
     */
    public boolean leaveMatchResult() {
        if (navigation.current() != GameScreenId.MATCH_RESULT || matchResultScreenTable.tickerRunning()) {
            return false;
        }
        setActiveMainScreen(navigation.takeBeforeMatch());
        return true;
    }
    /** KEYS: Space skips the result's minute ticker; @return true when a ticker was running */
    public boolean skipMatchTicker() {
        if (navigation.current() == GameScreenId.MATCH_RESULT && matchResultScreenTable.tickerRunning()) {
            matchResultScreenTable.skipTicker();
            return true;
        }
        return false;
    }

    public void showLatestMatchResult() {
        matchResultScreenTable.setSelectedMatch(null);
        navigation.noteMatchStarted(); // FIX-SHEET1888-b: every path (play, watch, ticker) leaves to Home or its origin
        setActiveMainScreen(GameScreenId.MATCH_RESULT);
    }

    /** @return the played match with this id (any club's), or null */
    public com.rndmodgames.futtoboru.data.Match findPlayedMatch(Long matchId) {
        if (matchId == null || currentGame == null || currentGame.getAllClubs() == null) {
            return null;
        }
        for (Club club : currentGame.getAllClubs()) {
            if (club == null || club.getPlayedMatches() == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.Match m : club.getPlayedMatches()) {
                if (m != null && matchId.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }

    public void setSelectedCup(com.rndmodgames.futtoboru.data.Competition cup) {
        this.selectedCup = cup;
    }

    public com.rndmodgames.futtoboru.data.Competition getSelectedCup() {
        return selectedCup;
    }

    public void setSelectedPlayer(com.rndmodgames.futtoboru.data.Player player) {
        if (selectedPlayer != null && player != selectedPlayer) {
            this.previousPlayer = selectedPlayer;
        }
        this.selectedPlayer = player;
    }

    private com.rndmodgames.futtoboru.data.Player previousPlayer = null;

    /** CMP-UI-01: the man the secretary looked at last besides {@code man} (offered first when comparing); may be null */
    public com.rndmodgames.futtoboru.data.Player lastViewedBesides(com.rndmodgames.futtoboru.data.Player man) {
        return selectedPlayer != null && selectedPlayer != man ? selectedPlayer : previousPlayer;
    }

    /** CMP-UI-01: the game this menu belongs to (null in a bare test); the compare dialog reads the club through it */
    public com.rndmodgames.futtoboru.game.Futtoboru futtoboru() {
        return gameRef instanceof com.rndmodgames.futtoboru.game.Futtoboru f ? f : null;
    }

    public com.rndmodgames.futtoboru.data.Player getSelectedPlayer() {
        return selectedPlayer;
    }

    /** UI-LINKS-A (LINK-02): the person a link opened; null makes {@link GameScreenId#PERSON_DETAILS} show the owner. */
    public void setSelectedPerson(com.rndmodgames.futtoboru.data.Person person) {
        this.selectedPerson = person;
    }

    public com.rndmodgames.futtoboru.data.Person getSelectedPerson() {
        return selectedPerson;
    }

    /** UI-LINKS-A (LINK-03): the country a nationality link opened (shown by {@link GameScreenId#COUNTRY}). */
    public void setSelectedCountry(com.rndmodgames.futtoboru.data.Country country) {
        this.selectedCountry = country;
    }

    /** NAT-23: the national side whose history a link opened (shown by {@link GameScreenId#NATIONAL_HISTORY}). */
    public void setSelectedNationalSide(String country) {
        this.selectedNationalSide = country == null ? null : country.intern();
    }

    /** MC-05: the governing body a link opened (shown by {@link GameScreenId#AUTHORITIES}); null shows the tree. */
    public void setSelectedAuthority(com.rndmodgames.futtoboru.data.Authority authority) {
        this.selectedAuthority = authority;
    }

    public com.rndmodgames.futtoboru.data.Authority getSelectedAuthority() {
        return selectedAuthority;
    }

    public com.rndmodgames.futtoboru.data.Country getSelectedCountry() {
        return selectedCountry;
    }

    public InboxScreenTable getInboxScreenTable() {
        return inboxScreenTable;
    }

    public com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable getTopMenu() {
        return topMenuTable;
    }

    public void setTopMenuTable(com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable topMenuTable) {
        this.topMenuTable = topMenuTable;
        syncMenuState();
    }

    /** E-21f: the game screen's way to show a watched match (set by {@code MainGameScreen}). */
    public void setWatchLauncher(java.util.function.Consumer<com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession> launcher) {
        this.watchLauncher = launcher;
    }

    private java.util.function.Consumer<com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession> watchLauncher;

    /** R-06c: opens a trial day in the scene viewer (the game screen sets it; null in headless runs). */
    private java.util.function.Consumer<com.rndmodgames.futtoboru.engine.recruitment.TrialDays.Session> sceneLauncher;

    public void setSceneLauncher(
            java.util.function.Consumer<com.rndmodgames.futtoboru.engine.recruitment.TrialDays.Session> launcher) {
        this.sceneLauncher = launcher;
    }

    /** R-06c: true when a trial day can be shown in the viewer here. */
    public boolean canWatchScenes() {
        return sceneLauncher != null;
    }

    /**
     * R-06c: shows a trial day's scenes in the viewer.
     *
     * @return false when there is no viewer to show them in
     */
    public boolean watchTrialDay(com.rndmodgames.futtoboru.engine.recruitment.TrialDays.Session session) {
        if (sceneLauncher == null || session == null || session.scenes().isEmpty()) {
            return false;
        }
        sceneLauncher.accept(session);
        return true;
    }
    private Game gameRef;

    /** True when the player's match can be watched (ECS engine, a match to play, a screen to show it on). */
    public boolean canWatchMatch() {
        return watchLauncher != null && ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().canWatchMatch();
    }

    /**
     * E-21f: opens the match screen for the player's next match; when it ends the match is recorded and the result
     * screen opens ({@link #matchWatched}).
     *
     * @return false when there is nothing to watch
     */
    public boolean watchMatch() {
        if (watchLauncher == null) {
            return false;
        }
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession session =
                ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().startWatch();
        if (session == null) {
            return false;
        }
        watchLauncher.accept(session);
        return true;
    }

    /**
     * F-07: "Watch again" from the match history: the match replayed read-only; when its rebuild no longer plays to the
     * saved result, the saved report is shown with a note instead.
     */
    public void watchAgain(com.rndmodgames.futtoboru.data.Match match) {
        if (watchLauncher == null || !com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.canWatchAgain(match)) {
            return;
        }
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession session =
                ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().startRewatch(match);
        if (session == null) {
            matchResultScreenTable.setOlderEngineNote(true);
            showMatchResult(match);
            return;
        }
        watchLauncher.accept(session);
    }

    /**
     * NAT-19: opens the match screen of the player's international; the page the player came from is where he lands
     * after it (the national desk when he came from anywhere else than the desk).
     */
    public void openNationalMatch() {
        settleNationalTactic();
        navigation.setBeforeMatch(GameScreenId.NATIONAL_DESK); // the match ends on the national desk
        setActiveMainScreen(GameScreenId.NATIONAL_MATCH);
    }

    /** NAT-19: the national side's tactics, edited as a club's on a stand-in made from its squad; Back returns here. */
    public void openNationalTactics(com.rndmodgames.futtoboru.data.Club standIn) {
        nationalTacticClub = standIn;
        setActiveMainScreen(GameScreenId.TACTICS);
    }

    /**
     * NAT-19: what was edited on the national side's tactic sheet (its tactic in force) becomes the tactic the side is
     * played with, kept on its state; the stand-in is let go.
     */
    public void settleNationalTactic() {
        com.rndmodgames.futtoboru.data.Club club = nationalTacticClub;
        nationalTacticClub = null;
        com.rndmodgames.futtoboru.system.SaveGame save = currentGame;
        String country = com.rndmodgames.futtoboru.engine.internationals.NationalJob.country(save);
        if (club == null || country == null) {
            return;
        }
        com.rndmodgames.futtoboru.data.Tactic active = com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.active(club);
        if (active != null) {
            com.rndmodgames.futtoboru.engine.internationals.NationalSideState.of(save, country).setTactic(active.copy());
        }
        club.setPlayers(new java.util.ArrayList<>());
        club.setTeamSheet(null);
    }

    /** NAT-19: after the match the player lands where the match day began: the national desk. */
    public void leaveNationalMatch() {
        setActiveMainScreen(navigation.takeBeforeMatch());
    }

    /** NAT-19: the bar's main action follows the day (the match played, Continue again). */
    public void refreshTopBar() {
        if (topMenuTable != null) {
            topMenuTable.setMainContainerButton();
        }
    }

    /** NAT-19: the player's international readied to be watched on the ECS world; false when it cannot be. */
    public boolean watchNational() {
        if (watchLauncher == null) {
            return false;
        }
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession session =
                ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().startNationalWatch();
        if (session == null) {
            return false;
        }
        watchLauncher.accept(session);
        return true;
    }

    /** NAT-19: true when the player's international can be watched here. */
    public boolean canWatchNational() {
        return watchLauncher != null && ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().canWatchNational();
    }

    /** The watched match is over: record it and show its result, as the top bar's Match Result does. */
    public void matchWatched(com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.WatchSession session) {
        if (session.isNational()) { // NAT-19: recorded in the national record; the national screen tells it
            ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().finishWatch(session);
            setActiveMainScreen(GameScreenId.NATIONAL_MATCH);
            if (topMenuTable != null) {
                topMenuTable.setMainContainerButton();
            }
            return;
        }
        if (session.readOnly()) { // F-07: nothing to record, back to the match's report
            showMatchResult(session.prepared().match());
            return;
        }
        ((com.rndmodgames.futtoboru.game.Futtoboru) gameRef).getGameEngine().finishWatch(session);
        if (topMenuTable != null) {
            topMenuTable.matchResultShown();
        } else {
            showLatestMatchResult();
        }
    }
}

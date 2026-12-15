package com.rndmodgames.futtoboru.tables.match.preview;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.travel.Travel;
import com.rndmodgames.futtoboru.engine.travel.TravelPlan;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.match.ecs.view.KitColours;
import com.rndmodgames.futtoboru.match.ecs.view.SpriteIndex;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.GroundArt;
import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * Match Preview Screen Table v1
 * 
 *  - basic:
 *      - home and away clubs TBD
 *      - venue TBD
 *      - tickets/attendance/money TBD
 *      - basic players/squads/lineups/etc TBD
 *      
 *      - estimated odds TBD
 *      - league position TBD
 *      - recent form TBD
 *      
 *      - prefered formation TBD
 *      
 *      - previous meetings TBD
 *      
 *      - team news TBD 
 *          - injuries TBD 
 *          - red cards TBD
 *          
 *      - opponent report component TBD
 *      
 *      - match information TBD
 *          - kick off time at stadium TBD
 *          - tickets sold out of / ticket capacity TBD
 *          - pitch status / etc TBD
 *          
 *          - weather TBD
 *          
 *          - referee TBD
 *          
 *      - fixtures component per team TBD
 *      
 *      - todays fixtures component TBD
 *      
 *      
 *      
 *      getting into this screen will change the button to MATCH RESULT
 *          
 *      after match result screen gets back to CONTINUE GAME
 * 
 * Sources:
 * 
 *  - https://2.bp.blogspot.com/-WhZ0gY2RBG0/WeoXOMZDBgI/AAAAAAAAYrg/xmfeVwfNXHcrHaJKmlGwOb8-IV3xebDlACLcBGAs/s1600/Match%2BPreview.png
 *  - https://content.invisioncic.com/Msigames/monthly_2020_12/A1FB6613-5699-42A5-96C5-7C88795EBF61.png.7a77a8b94d1f3590ae38c7d64c248d3d.png
 *  - https://assets2.ignimgs.com/2007/10/12/worldwide-soccer-manager-2008-20071012055657770-2159799.jpg
 * 
 * @author Geomancer86
 */
public class MatchPreviewScreenTable extends VisTable {

    Futtoboru game;

    /** BUG-03: the match chosen in the Calendar (null: the next playable one) */
    private Match selectedMatch;

    /** MD-01b: true while the hub's step 1 card (the other side) is open in place of the hub */
    private boolean showingOpposition;
    /** MD-01b: the match whose opposition card was read (step 1 is done for it) */
    private Match oppositionRead;
    /** MGR-06: the match whose committee changes the player accepted (the choice's buttons go) */
    private Match committeeAccepted;
    
    // Dynamic Components
    VisTable mainTable = new VisTable(true);
    
    public MatchPreviewScreenTable(Game parent) {
        
        //
        super(true);
        
        this.game = (Futtoboru) parent;
    }
    
    /** BUG-03: the next build shows this match (null: the club's next playable match). */
    public void setSelectedMatch(Match match) {
        if (match != selectedMatch) {
            wordOpen = false;
        }
        this.selectedMatch = match;
        this.showingOpposition = false; // MD-01b: a new showing of the preview starts on the hub
    }

    /**
     * MD-01b: Back (the mouse's Back button, Esc, the card's own button) on the opposition card closes it and shows
     * the hub again.
     *
     * @return true when the card was open (Back is handled), false otherwise
     */
    public boolean closeOpposition() {
        if (!showingOpposition) {
            return false;
        }
        showingOpposition = false;
        updateDynamicComponents();
        return true;
    }

    /** @return true while the opposition card is open */
    public boolean isShowingOpposition() {
        return showingOpposition;
    }

    /** RES-03a: where the page's blocks go: this table, or its left pane in a wide window */
    private VisTable page = this;

    public void updateDynamicComponents() {
        page = this;
        
        this.clear();
        
        // BUG-03: the match chosen in the Calendar, else the next playable one (today or past)
        Club currentClub = game.getSession().getGame().getCurrentClub();
        java.time.LocalDateTime today = game.getSession().getGame().getGameDate();
        Match match = MatchPreviewData.previewMatch(currentClub, today != null ? today.toLocalDate() : null,
                selectedMatch);
        boolean future = MatchPreviewData.isFuture(match, today != null ? today.toLocalDate() : null);

        if (match == null) {
            this.row();
            this.add(LanguageModLoader.getValue("match_no_upcoming"));
            return;
        }
        
        // Get clubs with null checks
        Club homeClub = match.getHomeClubId() != null ? 
            game.getSession().database().getClubById(match.getHomeClubId()) : null;
        Club awayClub = match.getAwayClubId() != null ? 
            game.getSession().database().getClubById(match.getAwayClubId()) : null;
        
        if (homeClub == null || awayClub == null) {
            this.row();
            this.add(LanguageModLoader.getValue("match_teams_undecided"));
            if (match.getBracketPath() != null) {
                this.row();
                this.add(LanguageModLoader.format("match_bracket", match.getBracketPath()));
            }
            return;
        }


        this.top();
        // RES-03a: from 1600 design pixels the page is two panes: the hub on the left, the two elevens on the right
        VisTable left = com.rndmodgames.futtoboru.ui.UiScale.isWide() ? new VisTable() : null;
        page = left != null ? left : this;
        if (left != null) {
            left.top();
        }
        // QOL-PREVIEW: the ways to follow the match sit beside the venue card, above the fold
        buildHeader(match, homeClub, awayClub, future || showingOpposition ? null : followChoices(match, homeClub));
        // U-20 lane C: the actions right under the header card, never below the fold
        if (future) {
            // BUG-03: a future fixture is only looked at: no Play, no Watch; the team sheet stays at hand
            VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue("match_preview_future"));
            page.row();
            page.add(note).center();
        }

        // G-01 / F-08: both expected elevens side by side in their shape, each with kit swatch, position, rating
        SaveGame save = game.getSession().getGame();
        Club home = save.getClubById(match.getHomeClubId()) != null ? save.getClubById(match.getHomeClubId()) : homeClub;
        Club away = save.getClubById(match.getAwayClubId()) != null ? save.getClubById(match.getAwayClubId()) : awayClub;
        TeamSheet homeSheet = TeamSheets.preview(match, home, true, save, game.random());
        TeamSheet awaySheet = TeamSheets.preview(match, away, false, save, game.random());

        // MD-01b: the other side as the player's club sees it (null when the player's club is neither side)
        OppositionData.Card opposition = opposition(match, home, homeSheet, away, awaySheet);
        if (showingOpposition && opposition != null) {
            oppositionRead = match;
            buildOpposition(opposition, match);
            if (left != null) {
                this.add(left).top().left();
            }
            page = this;
            return;
        }
        showingOpposition = false;

        // MD-01a: the day's hub (four steps with their state), then the main buttons
        buildHub(match, home, homeSheet, away, awaySheet, opposition);

        // PT-C01-3: who is the stronger side, in the committee's eyes, with each side's place and form
        buildStrength(home, homeSheet, away, awaySheet);

        // REF-01 (D46): the referee and the two umpires, each in words and stars as the secretary knows them
        // RES-03c: at 1900+ the officials and the scout's cards take a third pane (the hub and the elevens fill 1500)
        VisTable extra = left != null && com.rndmodgames.futtoboru.ui.UiScale.isWide() ? new VisTable() : null;
        VisTable cards = extra != null ? extra : page;
        if (extra != null) {
            extra.top().left();
        }
        if (extra != null && opposition != null) {
            // RES-03d: the other side at a glance, in the third pane (their form, the men to fear, the men out)
            extra.add(otherSideGlance(opposition)).top().left().width(UiTheme.size("col.xwide") * 2f);
        }
        cards.row();
        cards.add(OfficialsCard.card(save, match)).center().padTop(UiTheme.space("sm"));

        // GP-03a: the chief scout's order and his reports on the other side
        VisTable scoutCard = ScoutCard.card(save, match, Futtoboru.randomOf(game), this::updateDynamicComponents);
        if (scoutCard != null) {
            cards.row();
            cards.add(scoutCard).center().padTop(UiTheme.space("sm"));
        }

        // TAC65-13: the two elevens side by side where the panel has room, the away eleven under the home one where
        // it has not (960x540: a ~650 panel)
        VisTable homeColumn = new VisTable(true);
        addSheet(homeColumn, match, home, homeSheet);
        VisTable awayColumn = new VisTable(true);
        addSheet(awayColumn, match, away, awaySheet);
        if (left != null) {
            // the elevens go one over the other beside the hub (each pane keeps its own width; they stack if it must)
            VisTable elevens = new VisTable();
            elevens.top().left();
            elevens.add(homeColumn).top().left().padRight(UiTheme.space("md"));
            elevens.add(awayColumn).top().left();
            Actor main = new com.rndmodgames.futtoboru.ui.SideBySide(left, elevens, UiTheme.space("md"), 0f, false);
            this.add(extra != null ? new com.rndmodgames.futtoboru.ui.SideBySide(main, extra, UiTheme.space("md"), 0f, false) : main)
                    .top().left().growX().padTop(UiTheme.space("sm"));
            page = this;
            return;
        }
        page.row();
        page.add(new com.rndmodgames.futtoboru.ui.SideBySide(homeColumn, awayColumn, 0f, 0f, false)).center().top().padTop(UiTheme.space("sm"));
    }

    /** RES-03d: a short card of the other side for a wide window: shape and style, form, men to fear, men out */
    private VisTable otherSideGlance(OppositionData.Card card) {
        VisTable body = new VisTable(true);
        body.setBackground(CompetitionUi.card());
        body.pad(UiTheme.space("sm"));
        body.top().left();
        float w = UiTheme.size("col.xwide") * 2f - 2 * UiTheme.space("sm");
        VisLabel title = new WrapLabel(LanguageModLoader.format("opp_title", card.clubName()));
        title.setWrap(true);
        title.setFontScale(UiTheme.fontScale("subheading"));
        title.setColor(UiTheme.color("text.heading"));
        body.add(title).left().width(w).row();
        if (card.shape() != null && card.style() != null) {
            body.add(wrapped(LanguageModLoader.format("opp_shape_style", MatchHub.shapeWord(card.shape()),
                    LanguageModLoader.getValue(card.style().labelKey())), "text.secondary")).left().width(w).row();
        }
        addSetup(body, card.setup(), w);
        body.add(section("opp_form")).left().row();
        body.add(wrapped(OppositionData.render(card.form()), "text.primary")).left().width(w).row();
        for (OppositionData.Text t : card.results()) {
            body.add(wrapped(OppositionData.render(t), "text.secondary")).left().width(w).row();
        }
        body.add(section("opp_fear")).left().padTop(UiTheme.space("sm")).row();
        for (OppositionData.Text t : card.toFear()) {
            body.add(wrapped(OppositionData.render(t), "text.primary")).left().width(w).row();
        }
        if (!card.out().isEmpty()) {
            body.add(section("opp_out")).left().padTop(UiTheme.space("sm")).row();
            for (OppositionData.Text t : card.out()) {
                body.add(wrapped(OppositionData.render(t), "text.primary")).left().width(w).row();
            }
        }
        return body;
    }

    /** Competition, round, date, the ground picture, the venue and the kick-off forecast. */
    private void buildHeader(Match match, Club homeClub, Club awayClub, VisTable follow) {
        SaveGame save = game.getSession().getGame();

        // U-20 lane C: a header card: both clubs (kit swatch, name) in the title role, then the ground and the details
        LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        VisTable homeSide = new VisTable();
        Color[] chips = kitColours(homeClub, awayClub, day); // MD-02b: the clash rule, as on the pitch
        homeSide.add(swatch(chips[0])).size(UiTheme.size("preview.chip")).padRight(UiTheme.space("xs"));
        int crestScale = (int) UiTheme.size("crest.fixture.scale"); // DESK-ART: each club's crest by its name
        homeSide.add(crest(homeClub, day, crestScale)).padRight(UiTheme.space("xs"));
        homeSide.add(CompetitionUi.title(homeClub.getName()));
        VisLabel vs = CompetitionUi.dim(LanguageModLoader.getValue("match_vs"));
        homeSide.add(vs).padLeft(UiTheme.space("sm")).padRight(UiTheme.space("sm"));
        VisTable awaySide = new VisTable();
        awaySide.add(CompetitionUi.title(awayClub.getName()));
        awaySide.add(crest(awayClub, day, crestScale)).padLeft(UiTheme.space("xs"));
        awaySide.add(swatch(chips[1])).size(UiTheme.size("preview.chip")).padLeft(UiTheme.space("xs"));
        // TAC65-13: two long names (Preston North End v West Bromwich Albion) put the away club on a line of its own
        // in a narrow panel
        Actor fixture = new com.rndmodgames.futtoboru.ui.SideBySide(homeSide, awaySide, 0f, 0f, false);

        // P2-14: the match's neutral ground (a cup semi-final or final), else the home club's season ground
        Stadium venue = NeutralVenues.stadiumOf(match, save);
        VisTable info = new VisTable(true);
        info.top().left();
        String competition = competitionName(match, save);
        String round = match.getRound() != null ? LanguageModLoader.format("preview_round", match.getRound()) : null;
        if (competition != null || round != null) {
            String line = competition != null ? competition : "";
            if (round != null) {
                line = line.isEmpty() ? round : line + ", " + round;
            }
            VisLabel l = new WrapLabel(line);
            l.setColor(UiTheme.color("text.heading"));
            info.add(l).left();
            info.row();
        }
        String tie = com.rndmodgames.futtoboru.engine.cup.FullTimeWords.lineOf(save, match,
                com.rndmodgames.futtoboru.game.Futtoboru.randomOf(game)); // POL-11: the legs so far and the aggregate
        if (tie != null) {
            VisLabel tieLabel = new WrapLabel(tie);
            tieLabel.setName(TIE_LINE_NAME);
            tieLabel.setColor(UiTheme.color("state.warning"));
            info.add(tieLabel).left().growX();
            info.row();
        }
        if (com.rndmodgames.futtoboru.engine.schedule.FixtureTags.isContinental(match)) {
            // CONT-07: a continental tie carries its badge, so it never reads as a domestic cup tie
            VisTable badge = com.rndmodgames.futtoboru.ui.FixtureTagBadge.badge(
                    com.rndmodgames.futtoboru.engine.schedule.FixtureTags.Tag.CONTINENTAL);
            badge.setName(CONTINENTAL_BADGE_NAME);
            info.add(badge).left();
            info.row();
        }
        if (com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(save, match)) {
            String rivalry = com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(save, match); // ARGD-05
            VisLabel derby = new WrapLabel(derbyLine(rivalry));
            derby.setColor(UiTheme.color("state.warning"));
            info.add(derby).left();
            info.row();
        }
        if (match.getMatchDateTime() != null) {
            info.add(new WrapLabel(GameFormat.longDate(match.getMatchDateTime()) + "  "
                    + LanguageModLoader.format("preview_kickoff", GameFormat.time(match.getMatchDateTime())))).left();
            info.row();
        }
        { // PT1-14: the ground's name, else the home club's ground; never "null"
            String line = LanguageModLoader.getValue("ground_venue") + ": " + GroundArt.venueName(venue, homeClub);
            if (NeutralVenues.isNeutral(match)) {
                line += " " + LanguageModLoader.getValue("ground_neutral_suffix");
            }
            info.add(new WrapLabel(line)).left();
            info.row();
        }
        if (venue != null) { // WEAR-01 (D46): the pitch as a word and stars, as worn by the season so far
            VisTable pitch = new VisTable();
            pitch.setName(PITCH_LINE_NAME);
            pitch.add(new WrapLabel(LanguageModLoader.getValue("ground_pitch") + ":")).left().padRight(UiTheme.space("xs"));
            pitch.add(com.rndmodgames.futtoboru.tables.club.GroundRating.pitch(venue, save.getCurrentClub())).left();
            info.add(pitch).left();
            info.row();
            String shape = com.rndmodgames.futtoboru.tables.club.PitchText.line(venue); // PITCH-01a
            if (shape != null) {
                VisLabel size = new WrapLabel(LanguageModLoader.getValue("ground_pitch_shape") + ": " + shape);
                size.setName(PITCH_SHAPE_NAME);
                info.add(size).left();
                info.row();
            }
        }
        // the same weather the match will be played in (MatchSimulator draws it from the same stream)
        String groundKey = NeutralVenues.isNeutral(match) && match.getVenue() != null ? match.getVenue()
                : MatchWeather.groundOf(homeClub);
        MatchWeather weather = MatchWeather.of(game.random(),
                match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null, groundKey);
        MatchPreviewData.Forecast forecast = MatchPreviewData.forecast(weather);
        VisLabel forecastLabel = new WrapLabel(LanguageModLoader.format("weather_forecast",
                LanguageModLoader.getValue(forecast.skyKey()), LanguageModLoader.getValue(forecast.groundKey())));
        forecastLabel.setColor(UiTheme.color("state.warning"));
        info.add(forecastLabel).left();

        VisTable header = new VisTable();
        header.setBackground(CompetitionUi.card());
        header.pad(UiTheme.space("sm"));
        header.add(fixture).center().padBottom(UiTheme.space("sm")).row();
        // TAC65-13: the ground picture and the details side by side, the details under the picture in a narrow panel
        header.add(new com.rndmodgames.futtoboru.ui.SideBySide(game.getGroundArt().picture(GroundArt.groundId(venue), false,
                UiTheme.size("art.ground.panel.w"), UiTheme.size("art.ground.panel.h")), info,
                UiTheme.space("md"), 0f, false)).left();
        page.row();
        if (follow == null) {
            page.add(header).center().pad(UiTheme.space("sm"));
            return;
        }
        // QOL-PREVIEW: the ways to follow the match beside the venue card (no extra height: above the fold at 1280x720)
        // TAC65-13: under the card in a narrow panel
        page.add(new com.rndmodgames.futtoboru.ui.SideBySide(header, follow, UiTheme.space("md"), 0f, false)).center().pad(UiTheme.space("sm"));
    }

    private static String competitionName(Match match, SaveGame save) {
        if (match.getCompetitionId() == null) {
            return null;
        }
        List<Competition> all = new ArrayList<>();
        if (save.getAllLeagues() != null) {
            all.addAll(save.getAllLeagues());
        }
        if (save.getAllCups() != null) {
            all.addAll(save.getAllCups());
        }
        for (Competition c : all) {
            if (c != null && match.getCompetitionId().equals(c.getId())) {
                return c.getName();
            }
        }
        return null;
    }

    /** Prefix of the names of the hub's step buttons (the step's enum name follows), for the headless flow test. */
    /** POL-11: the tie line of a cup match (first leg, aggregate, tiebreak in force; tests). */
    public static final String TIE_LINE_NAME = "preview-tie-line";
    /** CONT-12: the line saying the competition's own rules allow no substitute (tests). */
    public static final String BENCH_RULE_NAME = "preview-bench-rule";
    public static final String HUB_STEP_NAME = "hub-step-";
    /** REV65-15: the line saying how sure the committee's forecast is (tests) */
    public static final String FORECAST_SURE = "preview-forecast-sure", FORECAST_LEAD = "preview-forecast-lead";
    /** Prefix of the names of the hub's step state words (the step's enum name follows). */
    public static final String HUB_STATE_NAME = "hub-state-";
    /** Name of the opposition card, and of its "Back to the match" button. */
    public static final String OPPOSITION_NAME = "hub-opposition";
    public static final String OPPOSITION_BACK_NAME = "hub-opposition-back";

    /** LINK-04: name of a man's name cell on the preview elevens (own club / the opposition), for the links test. */
    /** ARGD-05: the derby line of the preview letter; names the rivalry when the data does. */
    public static String derbyLine(String rivalry) {
        return rivalry == null ? LanguageModLoader.getValue("preview_derby")
                : LanguageModLoader.getValue("preview_derby_named").replace("{0}", rivalry);
    }

    public static final String PREVIEW_MAN_OWN = "preview-man-own";
    public static final String PREVIEW_MAN_OPP = "preview-man-opp";

    /** LINK-04: the menu a name link opens the player's page through (null in tests without the live menu). */
    private MainMenuManager menu() {
        return game.getGameEngine() != null ? game.getGameEngine().getMainMenuManager() : null;
    }

    /**
     * MD-01a (PT1-07): the strip of the four steps for the player's side, each with its title (the button that opens
     * it), its state in a word and one line. A step still coming is disabled with a tooltip. Nothing when the player's
     * club is neither side.
     */
    private void buildHub(Match match, Club home, TeamSheet homeSheet, Club away, TeamSheet awaySheet,
            OppositionData.Card opposition) {
        SaveGame save = game.getSession().getGame();
        Club mine = save.getCurrentClub();
        if (mine == null || (mine != home && mine != away)) {
            return;
        }
        boolean isHome = mine == home;
        TeamSheet sheet = isHome ? homeSheet : awaySheet;
        // TRF-06: a man the transfer deadline bars from this match is named too
        TeamSheets.Check check = sheet != null ? TeamSheets.check(sheet, mine, save, match) : null;
        com.rndmodgames.futtoboru.data.CommitteeChange[] nights = sheet != null
                ? TeamSheets.committeeChangesFor(match, mine, isHome, save, game.random()) : null;
        boolean night = nights != null && (nights[0] != null || nights[1] != null); // MGR-06: the favourite too
        Player captainMan = null;
        if (sheet != null && sheet.getCaptainId() != null && sheet.isSelected(sheet.getCaptainId())) {
            captainMan = TeamSheets.squadById(mine).get(sheet.getCaptainId());
        }
        String captain = captainMan != null ? name(captainMan) : null;
        boolean confirmed = CaptainOrders.confirmed(sheet, match);
        String shape = sheet != null ? MatchHub.shapeWord(sheet.getShape()) : null; // TAC65-13
        String style = sheet != null ? LanguageModLoader.getValue(ordersStyleKey(sheet.getStyle())) : null;
        String word = DressingRoomWord.wordOf(match, mine); // MD-01d
        List<VisTable> cards = new ArrayList<>();
        boolean changed = CaptainOrders.changedSince(sheet, match);
        MatchHub.StepView otherSide = MatchHub.otherSide(opposition != null ? opposition.hubLine() : null,
                oppositionRead == match);
        for (MatchHub.StepView view : MatchHub.steps(otherSide, check, night, captain, confirmed, changed, shape,
                style, word)) {
            VisTable card = stepCard(view);
            if (view.step() == MatchHub.Step.OTHER_SIDE) {
                watchHint(card, save, mine);
            }
            cards.add(card);
        }
        // TAC65-13: the four steps in a row, two and two in a narrow panel (each pair stacks again if it must)
        page.row();
        page.add(stepPairs(cards)).center().padTop(UiTheme.space("xs"));
        buildTravel(match, home, away, mine); // TRAVEL-01
        // MD-01c: step 3's card, in place under the strip
        boolean frozen = (isHome ? match.getHomeSheet() : match.getAwaySheet()) != null;
        if (ordersOpen && sheet != null && !frozen) {
            page.row();
            page.add(ordersCard(match, mine, sheet, check, captainMan)).center().padTop(UiTheme.space("xs"));
        }
        if (wordOpen) {
            page.row();
            page.add(wordCard(match, mine, word)).center().padTop(UiTheme.space("xs"));
        }
    }

    /** TRAVEL-01: whether the travel card is open under the strip. */
    private boolean travelOpen;

    /**
     * TRAVEL-01: before an away match of the player's club (not neutral, journey not yet made), the Travel strip: the
     * plan in force with its cost and the freshness the men arrive with, and the card of plans opened from it.
     */
    private void buildTravel(Match match, Club home, Club away, Club mine) {
        if (mine != away || Boolean.TRUE.equals(match.getIsPlayed()) || match.getAwayTravelPence() != null
                || !Travel.awayTrip(match, NeutralVenues.isNeutral(match))) {
            return;
        }
        com.rndmodgames.futtoboru.system.DatabaseLoader db = game.getSession().database();
        TravelRules rules = TravelRules.of(db != null ? db.getGameData() : null);
        if (com.rndmodgames.futtoboru.engine.travel.AirTravel.applies(rules, match)) {
            return; // CONT-13: a flown continental leg is chosen in its travel letter, not by rail plans
        }
        LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        int season = day == null ? 1888 : SeasonWindow.yearOf(day, java.time.Month.JULY);
        Travel.Journey journey = Travel.journey(rules, away.getStadium() != null ? away.getStadium().getDataId() : null,
                home.getStadium() != null ? home.getStadium().getDataId() : null, season);
        TravelPlan inForce = Travel.planFor(rules, match, mine, journey);
        TravelPlan usual = TravelPlan.decode(mine.getTravelPolicy());
        double base = Fatigue.mean(mine);
        page.row();
        page.add(TravelCard.strip(Travel.option(rules, journey, inForce), inForce.equals(usual), base, () -> {
            travelOpen = !travelOpen;
            updateDynamicComponents();
        })).center().padTop(UiTheme.space("xs"));
        if (travelOpen) {
            page.row();
            page.add(TravelCard.choices(home.getStadium() != null && home.getStadium().getName() != null
                    ? home.getStadium().getName() : home.getName(), Travel.options(rules, journey), inForce, usual, base,
                    plan -> {
                        match.setAwayTravel(plan.encode());
                        travelOpen = false;
                        updateDynamicComponents();
                    }, () -> {
                        mine.setTravelPolicy(inForce.encode());
                        updateDynamicComponents();
                    })).center().padTop(UiTheme.space("xs"));
        }
    }

    /** Name of step 3's card and its widgets, for the headless flow test. */
    public static final String ORDERS_CARD_NAME = "hub-orders-card";
    /** WEAR-01: the pitch line of the header (label and word with stars) */
    public static final String PITCH_LINE_NAME = "preview-pitch-line";
    /** PITCH-01a: the pitch's size and slope line of the header */
    public static final String PITCH_SHAPE_NAME = "preview-pitch-shape";
    public static final String ORDERS_SHAPE_NAME = "hub-orders-shape";
    public static final String ORDERS_STYLE_NAME = "hub-orders-style";
    public static final String ORDERS_CAPTAIN_NAME = "hub-orders-captain";
    public static final String ORDERS_CONFIRM_NAME = "hub-orders-confirm";
    /** MATCH-02: the standing order's box */
    public static final String ORDERS_STANDING_NAME = "hub-orders-standing";
    public static final String ORDERS_ANSWER_NAME = "hub-orders-answer-";

    /** MD-01c: step 3's card is open (stays open while its choices rebuild the screen). */
    private boolean ordersOpen;

    /** {@code orders_style_dribbling}: the style in words for the hub line ("dribbling game"). */
    static String ordersStyleKey(ClubStyle style) {
        return "orders_style_" + style.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** TB-10b: the actor name of the board in the orders card (tests) */
    public static final String ORDERS_BOARD_NAME = "hub-orders-board";
    private com.rndmodgames.futtoboru.tables.tactics.TacticBoardEdit boardEdit;

    /** TB-10b: the shared board over the standing sheet; a move refreshes the hub's orders and warnings */
    private void addBoard(VisTable card, Club club, TeamSheet sheet) {
        SaveGame save = game.getSession().getGame();
        if (boardEdit == null || !boardEdit.isFor(club, save)) {
            boardEdit = new com.rndmodgames.futtoboru.tables.tactics.TacticBoardEdit(club, () -> sheet,
                    () -> sheet.getTactic(), save, TeamSheets.isManaged(club, save));
        }
        com.rndmodgames.futtoboru.ui.TacticBoardPanel panel = new com.rndmodgames.futtoboru.ui.TacticBoardPanel(
                boardEdit, () -> {
                    TacticLibrary.followSheet(club, sheet, save.getGameDate());
                    updateDynamicComponents();
                });
        VisTable wrap = new VisTable();
        wrap.setName(ORDERS_BOARD_NAME);
        wrap.add(panel).left();
        card.add(wrap).colspan(2).left().padBottom(UiTheme.space("sm")).row();
    }

    /** A captain's choice in the card's box (null id: nobody). */
    private record CaptainChoice(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * MD-01c (PT1-07): orders to the captain. Shape, style and captain are the team sheet's own (changing them here
     * changes the sheet), each with the captain's answer in a line; the sheet's warnings; an honest note that today
     * the orders weigh only as the sheet does; Confirm marks the step done.
     */
    private VisTable ordersCard(Match match, Club club, TeamSheet sheet, TeamSheets.Check check, Player captain) {
        VisTable card = new VisTable(true);
        card.setName(ORDERS_CARD_NAME);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("orders_title"));
        title.setColor(UiTheme.color("text.heading"));
        card.add(title).colspan(2).left().row();
        addBoard(card, club, sheet); // TB-10b

        VisSelectBox<TeamShape> shapeBox = new VisSelectBox<TeamShape>() {
            @Override
            protected String toString(TeamShape shape) {
                return MatchHub.shapeWord(shape); // TAC65-13
            }
        };
        shapeBox.setName(ORDERS_SHAPE_NAME);
        // ERA-25: only the shapes the laws of the day allow (the W-M from 1926-27), and the sheet's own
        java.time.LocalDateTime shapeDay = game.getSession().getGame().getGameDate();
        shapeBox.setItems(com.rndmodgames.futtoboru.engine.tactics.TacticEra.shapesOffered(
                shapeDay != null ? com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(shapeDay) : 1888,
                com.rndmodgames.futtoboru.engine.tactics.TacticEra.countryOf(game.getSession().getGame(),
                        sheet.getClubId()),
                com.rndmodgames.futtoboru.engine.tactics.TacticEra.anachronism(game.getSession().getGame()),
                sheet.getShape()));
        shapeBox.setSelected(sheet.getShape());
        UiTooltips.tip(shapeBox, sheet.getShape().tipKey());
        shapeBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainOrders.setShape(sheet, shapeBox.getSelected());
                TacticLibrary.followSheet(club, sheet, game.getSession().getGame().getGameDate()); // TAC-04
                updateDynamicComponents();
            }
        });

        VisSelectBox<ClubStyle> styleBox = new VisSelectBox<ClubStyle>() {
            @Override
            protected String toString(ClubStyle style) {
                return LanguageModLoader.getValue(style.labelKey());
            }
        };
        styleBox.setName(ORDERS_STYLE_NAME);
        styleBox.setItems(ClubStyle.values());
        styleBox.setSelected(sheet.getStyle());
        UiTooltips.tip(styleBox, sheet.getStyle().tipKey());
        styleBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainOrders.setStyle(sheet, styleBox.getSelected());
                TacticLibrary.followSheet(club, sheet, game.getSession().getGame().getGameDate()); // TAC-04
                updateDynamicComponents();
            }
        });

        java.util.Map<Long, Player> squad = TeamSheets.squadById(club);
        com.badlogic.gdx.utils.Array<CaptainChoice> items = new com.badlogic.gdx.utils.Array<>();
        CaptainChoice none = new CaptainChoice(null, "-");
        items.add(none);
        CaptainChoice selected = none;
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                CaptainChoice c = new CaptainChoice(id, name(p));
                items.add(c);
                if (id.equals(sheet.getCaptainId())) {
                    selected = c;
                }
            }
        }
        VisSelectBox<CaptainChoice> captainBox = new VisSelectBox<>();
        captainBox.setName(ORDERS_CAPTAIN_NAME);
        captainBox.setItems(items);
        captainBox.setSelected(selected);
        captainBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainOrders.setCaptain(sheet, captainBox.getSelected().id());
                updateDynamicComponents();
            }
        });

        List<CaptainOrders.Line> answers = CaptainOrders.answers(sheet, captain);
        Actor[] boxes = { shapeBox, styleBox, captainBox };
        String[] labels = { "orders_shape", "orders_style", "orders_captain" };
        for (int i = 0; i < boxes.length; i++) {
            VisTable choice = new VisTable(true);
            choice.add(CompetitionUi.dim(LanguageModLoader.getValue(labels[i]))).left()
                    .width(UiTheme.size("preview.col.pos"));
            choice.add(boxes[i]).left().width(UiTheme.size("preview.col.name"));
            card.add(choice).left();
            // the captain's answer to this choice (with no captain, one line for all)
            CaptainOrders.Line line = answers.size() == boxes.length ? answers.get(i) : i == 0 ? answers.get(0) : null;
            VisLabel answer = new WrapLabel(line != null ? LanguageModLoader.format(line.key(), line.args().toArray())
                    : "");
            answer.setName(ORDERS_ANSWER_NAME + i);
            answer.setWrap(true);
            if (line != null && line.key().equals("orders_answer_no_captain")) {
                answer.setColor(UiTheme.color("state.critical"));
            }
            card.add(answer).left().width(UiTheme.size("col.xwide")).row();
        }

        card.add(tacticRow(club, sheet)).left().colspan(2).row();

        // MATCH-02: the standing order for the change of ends, with the captain's answer
        VisSelectBox<StandingOrder> standingBox = new VisSelectBox<StandingOrder>() {
            @Override
            protected String toString(StandingOrder order) {
                return LanguageModLoader.getValue(order.labelKey());
            }
        };
        standingBox.setName(ORDERS_STANDING_NAME);
        standingBox.setItems(StandingOrder.values());
        standingBox.setSelected(sheet.getStandingOrder());
        standingBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainOrders.setStandingOrder(sheet, standingBox.getSelected());
                updateDynamicComponents();
            }
        });
        VisTable standing = new VisTable(true);
        standing.add(CompetitionUi.dim(LanguageModLoader.getValue("orders_standing"))).left()
                .width(UiTheme.size("preview.col.pos"));
        standing.add(standingBox).left().width(UiTheme.size("preview.col.name"));
        card.add(standing).left();
        VisLabel standingAnswer = new WrapLabel(captain != null
                ? LanguageModLoader.getValue(CaptainOrders.standingAnswerKey(sheet.getStandingOrder())) : "");
        standingAnswer.setName(ORDERS_ANSWER_NAME + "standing");
        standingAnswer.setWrap(true);
        card.add(standingAnswer).left().width(UiTheme.size("col.xwide")).row();

        // ORD-FOG: the order for a murky day, the forecast of the murk in a word and stars, and what the choice costs
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        double murk = com.rndmodgames.futtoboru.engine.tactics.MurkOrders.forecast(game.random(), match,
                save.getClubById(match.getHomeClubId()));
        card.add(MurkOrderPanel.panel(sheet, murk,
                com.rndmodgames.futtoboru.engine.tactics.MurkOrders.longGame(sheet, match.getMatchDateTime()),
                this::updateDynamicComponents)).colspan(2).left().row();

        // TAC-05: the captain's book (the standing order above is its half-time line)
        card.add(new com.rndmodgames.futtoboru.tables.tactics.CaptainsBookPanel(club, () -> sheet,
                game.getSession().getGame().getGameDate(), this::updateDynamicComponents)).colspan(2).left().row();

        // ER66-09 (Q-ER66-5): a tie the era may settle from the penalty mark: the takers, the trainer's list by default
        if (com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.mayDecide(game.getSession().getGame(), match)) {
            card.add(shootoutRow(club, sheet)).colspan(2).left().row();
        }
        for (CaptainOrders.Line warn : CaptainOrders.warnings(check)) {
            VisLabel w = new WrapLabel(LanguageModLoader.format(warn.key(), warn.args().toArray()));
            w.setColor(UiTheme.color("state.critical"));
            card.add(w).colspan(2).left().row();
        }
        VisLabel honest = CompetitionUi.dim(LanguageModLoader.getValue("orders_honest_note"));
        honest.setWrap(true);
        card.add(honest).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        VisTable buttons = new VisTable(true);
        VisTextButton confirm = new VisTextButton(LanguageModLoader.getValue("orders_confirm"),
                UiTheme.style("button.primary"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(confirm, "tip_ux_orders_confirm");
        confirm.setName(ORDERS_CONFIRM_NAME);
        confirm.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                CaptainOrders.confirm(sheet, match);
                ordersOpen = false;
                updateDynamicComponents();
            }
        });
        VisTextButton close = new VisTextButton(LanguageModLoader.getValue("orders_close"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(close, "tip_ux_orders_close");
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                ordersOpen = false;
                updateDynamicComponents();
            }
        });
        buttons.add(confirm).pad(UiTheme.space("xs"));
        buttons.add(close).pad(UiTheme.space("xs"));
        card.add(buttons).colspan(2).center();
        return card;
    }

    /** ER66-09: the orders card's button to the shoot-out takers, for the flow test. */
    public static final String ORDERS_SHOOTOUT_NAME = "hub-orders-shootout";

    /** ER66-09: "Penalty takers" and the first five of the side's order; the button opens the takers dialog. */
    private VisTable shootoutRow(Club club, TeamSheet sheet) {
        java.util.Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> takers = com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.takers(sheet, squad);
        StringBuilder five = new StringBuilder();
        for (int i = 0; i < Math.min(com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.KICKS, takers.size()); i++) {
            five.append(i > 0 ? ", " : "").append(name(takers.get(i)));
        }
        VisTextButton open = new VisTextButton(LanguageModLoader.getValue("er66_09_takers_button"));
        open.setName(ORDERS_SHOOTOUT_NAME);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(open, "tip_er66_09_takers");
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                ShootoutTakersDialog d = new ShootoutTakersDialog(takers,
                        com.rndmodgames.futtoboru.engine.cup.PenaltyShootout.trainerList(sheet, squad),
                        MatchPreviewScreenTable::name, ids -> {
                            sheet.setShootoutTakerIds(ids);
                            updateDynamicComponents();
                        });
                if (getStage() != null) {
                    d.show(getStage());
                }
            }
        });
        VisTable row = new VisTable(true);
        row.add(open).left();
        row.add(new WrapLabel(five.toString())).left().growX().minWidth(WrapLabel.narrowest());
        return row;
    }

    /** TAC-04: the orders card's tactic box and its button to the tactic sheet, for the headless flow test. */
    public static final String ORDERS_TACTIC_NAME = "hub-orders-tactic";
    public static final String ORDERS_TACTIC_SHEET_NAME = "hub-orders-tactic-sheet";

    /** TAC-04: a library tactic in the orders card's box. */
    private record TacticChoice(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * TAC-04: the tactic in force, chosen from the club's library (the shape and style boxes above edit it), and the
     * button to the tactic sheet for everything else.
     */
    private VisTable tacticRow(Club club, TeamSheet sheet) {
        Tactic active = TacticLibrary.reconcile(club, sheet, game.getSession().getGame().getGameDate());
        com.badlogic.gdx.utils.Array<TacticChoice> items = new com.badlogic.gdx.utils.Array<>();
        TacticChoice selected = null;
        for (Tactic t : club.getTactics()) {
            TacticChoice c = new TacticChoice(t.getId(),
                    t.getName() != null ? t.getName() : LanguageModLoader.getValue("tac_default_name"));
            items.add(c);
            if (t == active) {
                selected = c;
            }
        }
        VisSelectBox<TacticChoice> box = new VisSelectBox<>();
        box.setName(ORDERS_TACTIC_NAME);
        box.setItems(items);
        if (selected != null) {
            box.setSelected(selected);
        }
        UiTooltips.tip(box, "tip_orders_tactic");
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                TacticLibrary.setActive(club, box.getSelected().id());
                updateDynamicComponents();
            }
        });
        VisTextButton open = new VisTextButton(LanguageModLoader.getValue("orders_tactic_sheet"));
        open.setName(ORDERS_TACTIC_SHEET_NAME);
        UiTooltips.tip(open, "tip_orders_tactic_sheet");
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menu() != null) {
                    menu().setActiveMainScreen(GameScreenId.TACTICS);
                }
            }
        });
        VisTable row = new VisTable(true);
        row.add(CompetitionUi.dim(LanguageModLoader.getValue("orders_tactic"))).left()
                .width(UiTheme.size("preview.col.pos"));
        row.add(box).left().width(UiTheme.size("preview.col.name"));
        row.add(open).left();
        return row;
    }

    /** Name of the word card, and prefix of its choice buttons' names (the kind follows), for the flow test. */
    public static final String WORD_CARD_NAME = "hub-word-card";
    public static final String WORD_CHOICE_NAME = "hub-word-";

    /** MD-01d: whether the word card is open under the strip. */
    private boolean wordOpen;

    /**
     * MD-01d (MATCH_DAY 1.5): the four words, each with what it does in a line, the honest line (spirits only, not
     * the play) and how the men took the last word. A press chooses it for this match and closes the card.
     */
    private VisTable wordCard(Match match, Club mine, String chosen) {
        VisTable card = new VisTable();
        card.setName(WORD_CARD_NAME);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("word_card_title"));
        title.setColor(UiTheme.color("text.heading"));
        card.add(title).colspan(2).left().row();
        VisLabel honest = new WrapLabel(LanguageModLoader.getValue("word_card_honest"));
        honest.setColor(UiTheme.color("state.warning"));
        card.add(honest).colspan(2).left().row();
        card.add(CompetitionUi.dim(LanguageModLoader.getValue("word_card_monday"))).colspan(2).left()
                .padBottom(UiTheme.space("xs")).row();
        DressingRoomWord.Taken last = DressingRoomWord.lastTaken(mine);
        if (last != null && last.kind() != null) {
            card.add(new WrapLabel(LanguageModLoader.format("word_last",
                    LanguageModLoader.getValue(DressingRoomWord.nameKey(last.kind())),
                    LanguageModLoader.getValue(last.tookKey())))).colspan(2).left().padBottom(UiTheme.space("xs"))
                    .row();
        }
        SaveGame save = game.getSession().getGame();
        for (String kind : DressingRoomWord.kindsFor(Derbies.isDerby(save, match))) { // RIV-01b: "for the town" on a derby
            String label = LanguageModLoader.getValue(DressingRoomWord.nameKey(kind));
            if (kind.equals(chosen)) {
                label += " " + LanguageModLoader.getValue("word_chosen");
            }
            VisTextButton b = new VisTextButton(label);
            b.setName(WORD_CHOICE_NAME + kind);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (DressingRoomWord.chooseIn(save, match, mine, kind)) {
                        wordOpen = false;
                        updateDynamicComponents();
                    }
                }
            });
            card.add(b).left().growX().padRight(UiTheme.space("sm")).padTop(UiTheme.space("xs"));
            String effect = LanguageModLoader.getValue(DressingRoomWord.effectKey(kind));
            if (DressingRoomWord.repeatsIfSaid(mine, kind) > 0) {
                effect += " " + LanguageModLoader.getValue("word_effect_stale");
            }
            VisLabel line = new WrapLabel(effect);
            line.setWrap(true);
            card.add(line).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        }
        return card;
    }

    private VisTable stepCard(MatchHub.StepView view) {
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisTextButton open = new VisTextButton(LanguageModLoader.getValue(view.step().titleKey()));
        open.setName(HUB_STEP_NAME + view.step().name());
        if (view.opens()) {
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    openStep(view.step());
                }
            });
        } else {
            open.setDisabled(true);
            UiTooltips.tip(open, MatchHub.COMING_TIP);
        }
        card.add(open).growX().row();
        VisLabel state = new WrapLabel(LanguageModLoader.getValue(view.state().labelKey()));
        state.setColor(UiTheme.color(switch (view.state()) {
            case DONE -> "state.positive";
            case WARNING -> "state.critical";
            case TO_DO -> "state.warning";
            case COMING -> "text.secondary";
        }));
        state.setName(HUB_STATE_NAME + view.step().name());
        card.add(state).left().padTop(UiTheme.space("xs")).row();
        VisLabel line = new WrapLabel(OppositionData.render(new OppositionData.Text(view.lineKey(), view.args())));
        line.setWrap(true);
        if (view.state() == MatchHub.State.COMING) {
            line.setColor(UiTheme.color("text.secondary"));
        }
        card.add(line).left().growX();
        return card;
    }

    /** TAC65-13: the step cards in pairs, the pairs side by side when the panel has room */
    private static Actor stepPairs(List<VisTable> cards) {
        List<Actor> pairs = new ArrayList<>();
        for (int i = 0; i < cards.size(); i += 2) {
            VisTable a = stepCell(cards.get(i));
            pairs.add(i + 1 < cards.size()
                    ? new com.rndmodgames.futtoboru.ui.SideBySide(a, stepCell(cards.get(i + 1)), 0f, 0f, false) : a);
        }
        Actor row = pairs.get(0);
        for (int i = 1; i < pairs.size(); i++) {
            row = new com.rndmodgames.futtoboru.ui.SideBySide(row, pairs.get(i), 0f, 0f, false);
        }
        return row;
    }

    /** a step card at its width, padded as the strip's cells were */
    private static VisTable stepCell(VisTable card) {
        VisTable cell = new VisTable();
        cell.add(card).top().width(UiTheme.size("preview.hub.step")).pad(UiTheme.space("xs"));
        return cell;
    }

    private void openStep(MatchHub.Step step) {
        MainMenuManager menu = game.getGameEngine() != null ? game.getGameEngine().getMainMenuManager() : null;
        if (step == MatchHub.Step.CAPTAIN_ORDERS) {
            ordersOpen = !ordersOpen; // MD-01c: the card opens in place; a second press folds it
            updateDynamicComponents();
            return;
        }
        if (menu != null && step == MatchHub.Step.TEAM_SHEET) {
            menu.openTeamSheet();
        } else if (step == MatchHub.Step.OTHER_SIDE) {
            showingOpposition = true;
            updateDynamicComponents();
        } else if (step == MatchHub.Step.WORD_TO_MEN) {
            // MD-01d: opens in place, under the strip (a second press closes it)
            wordOpen = !wordOpen;
            updateDynamicComponents();
        }
    }

    /**
     * MD-01b: the card of the other side for the player's club (its trainer's and observers' eyes, ClubJudges), or
     * null when the player's club is neither side. Reads the game only: no draw.
     */
    private OppositionData.Card opposition(Match match, Club home, TeamSheet homeSheet, Club away,
            TeamSheet awaySheet) {
        SaveGame save = game.getSession().getGame();
        Club mine = save.getCurrentClub();
        if (mine == null || (mine != home && mine != away)) {
            return null;
        }
        Club other = mine == home ? away : home;
        TeamSheet sheet = mine == home ? awaySheet : homeSheet;
        ClubJudges judges = ClubJudges.of(save, mine, Futtoboru.randomOf(game));
        return OppositionData.of(judges, match, other, sheet, id -> {
            Club c = save.getClubById(id);
            return c != null ? c.getName() : null;
        }, p -> FanMeter.tierOf(p, other),
                com.rndmodgames.futtoboru.engine.team.RivalView.scouted(save, mine, other,
                        match != null ? match.getMatchDateTime() : null));
    }

    /**
     * MD-01b (MATCH_DAY.md 1.4): the opposition card in place of the hub, under the header: a "Back to the match"
     * bar, their eleven in its shape with our view of each man (a word and stars, as precise as our eyes), shape and
     * style, form, their last why line, the men to fear and the men out. Reading it marks step 1 done.
     */
    /** TAC65-13: the match's day, for the era's words (null: the base words) */
    private static LocalDate dayOf(Match match) {
        return match != null && match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
    }

    private void buildOpposition(OppositionData.Card card, Match match) {
        VisTable bar = new VisTable(true);
        bar.setBackground(CompetitionUi.card());
        VisTextButton back = new VisTextButton(LanguageModLoader.getValue("hub_back_to_match"),
                UiTheme.style("button.primary"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(back, "tip_ux_hub_back");
        back.setName(OPPOSITION_BACK_NAME);
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                closeOpposition();
            }
        });
        bar.add(back).left().pad(UiTheme.space("xs"));
        bar.add(CompetitionUi.dim(LanguageModLoader.getValue("hub_back_note"))).left().growX();
        page.row();
        page.add(bar).growX().top();

        VisTable body = new VisTable(true);
        body.setName(OPPOSITION_NAME);
        body.setBackground(CompetitionUi.card());
        body.pad(UiTheme.space("sm"));
        body.top().left();
        VisLabel title = new WrapLabel(LanguageModLoader.format("opp_title", card.clubName()));
        title.setFontScale(UiTheme.fontScale("subheading"));
        title.setColor(UiTheme.color("text.heading"));
        body.add(title).left().colspan(2).row();
        if (card.shape() != null) {
            VisLabel shape = new WrapLabel(LanguageModLoader.format("opp_shape_style", MatchHub.shapeWord(card.shape()),
                    LanguageModLoader.getValue(card.style().labelKey())));
            UiTooltips.tip(shape, card.style().tipKey());
            body.add(shape).left().colspan(2).row();
        }

        VisTable left = new VisTable(true);
        left.top().left();
        left.add(section("opp_eleven")).left().colspan(4).row();
        if (card.eleven().isEmpty()) {
            left.add(CompetitionUi.dim(LanguageModLoader.getValue("opp_eleven_none"))).left().colspan(4).row();
        }
        // POS-c: their slots' places in the day's words for their country
        Club mine = game.getSession().getGame() != null ? game.getSession().getGame().getCurrentClub() : null;
        Long otherId = mine != null && mine.getId().equals(match.getHomeClubId()) ? match.getAwayClubId()
                : match.getHomeClubId();
        Club other = otherId != null ? game.getSession().database().getClubById(otherId) : null;
        List<com.rndmodgames.futtoboru.data.Position> oppPositions = card.eleven().stream().map(OppositionData.Man::slot)
                .collect(java.util.stream.Collectors.toList());
        List<String> oppSlots = com.rndmodgames.futtoboru.engine.positions.PlaceWords.slotNames(oppPositions,
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(other), dayOf(match));
        List<String> oppShort = com.rndmodgames.futtoboru.engine.positions.PlaceWords.slotAbbreviations(oppPositions,
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(other), dayOf(match));
        int oppSlot = 0;
        for (OppositionData.Man man : card.eleven()) {
            VisLabel pos = new WrapLabel(oppShort.get(oppSlot)); // TAC65-13, REV65-01b: short form, full word on hover
            UiTooltips.tipText(pos, oppSlots.get(oppSlot++));
            pos.setColor(UiTheme.color("text.secondary"));
            left.add(pos).left().width(UiTheme.size("preview.col.pos"));
            // LINK-04: their man's name opens his player page (plain text for an empty place or without a live menu)
            VisLabel oppMan = man.player() != null
                    ? com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu(), man.player(), name(man.player()))
                    : new WrapLabel(LanguageModLoader.getValue("preview_empty_place"));
            oppMan.setName(PREVIEW_MAN_OPP);
            left.add(oppMan).left().width(UiTheme.size("preview.col.name"));
            if (man.view().seen()) {
                left.add(PerceptionCard.strong(LanguageModLoader.getValue(man.wordKey()))).left();
            } else {
                VisLabel none = new WrapLabel(LanguageModLoader.getValue(man.wordKey()));
                none.setColor(UiTheme.color("text.muted"));
                left.add(none).left();
            }
            left.add(PerceptionCard.stars(man.view())).left();
            left.row();
        }
        VisLabel elevenNote = CompetitionUi.dim(LanguageModLoader.getValue("opp_eleven_note"));
        elevenNote.setWrap(true); // TAC65-13: the note wraps to the eleven's width, never widens the card
        left.add(elevenNote).left().colspan(4).growX().padTop(UiTheme.space("xs")).row();

        VisTable right = new VisTable(true);
        right.top().left();
        watchSection(right, match);
        addSetup(right, card.setup(), 0f);
        right.add(section("opp_form")).left().padTop(UiTheme.space("sm")).row();
        right.add(wrapped(OppositionData.render(card.form()), "text.primary")).left().growX().row();
        for (OppositionData.Text t : card.results()) {
            right.add(wrapped(OppositionData.render(t), "text.secondary")).left().growX().row();
        }
        right.add(section("opp_why_heading")).left().padTop(UiTheme.space("sm")).row();
        right.add(wrapped(card.why() != null ? OppositionData.render(card.why())
                : LanguageModLoader.getValue("opp_why_none"), "text.primary")).left().growX().row();
        right.add(section("opp_fear")).left().padTop(UiTheme.space("sm")).row();
        for (OppositionData.Text t : card.toFear()) {
            right.add(wrapped(OppositionData.render(t), "text.primary")).left().growX().row();
        }
        right.add(section("opp_out")).left().padTop(UiTheme.space("sm")).row();
        for (OppositionData.Text t : card.out()) {
            right.add(wrapped(OppositionData.render(t), "text.primary")).left().growX().row();
        }
        addNamedMen(right, card.named());

        // TAC65-13: the form and the fear under the eleven in a narrow panel
        body.add(new com.rndmodgames.futtoboru.ui.SideBySide(left, right, UiTheme.space("md"), UiTheme.size("col.xwide"), false)).top().left();
        page.row();
        page.add(body).center().top().pad(UiTheme.space("sm"));
    }

    /** POL-25: name of the card's list of the men its fear and out lines name (each a link to his page) */
    public static final String NAMED_MEN_NAME = "hub-opposition-named";

    /** POL-25: the men the card's lines name (to fear, out) as links to their pages, under a small caption. */
    private void addNamedMen(VisTable right, java.util.List<Player> named) {
        if (named == null || named.isEmpty()) {
            return;
        }
        VisTable men = new VisTable(true);
        men.setName(NAMED_MEN_NAME);
        men.add(CompetitionUi.dim(LanguageModLoader.getValue("opp_named_men"))).left().row();
        for (Player p : named) {
            VisLabel link = com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu(), p, name(p));
            link.setName(PREVIEW_MAN_OPP);
            men.add(link).left().row();
        }
        right.add(men).left().padTop(UiTheme.space("xs")).row();
    }

    /** OPP-WATCH: name of the watcher's line on the opposition card, and prefix of the send buttons (index follows). */
    public static final String WATCH_LINE_NAME = "hub-watch-line";
    public static final String WATCH_SEND_NAME = "hub-watch-send-";

    /**
     * OPP-WATCH (MATCH_DAY 1.4): "our watcher": his line (the offer and its fare, the man on his way, what he saw, or
     * nothing to watch) and, while a man can be sent, one button per man who may go (trainer, committee men); a press
     * books the fare and sends him ({@link OppositionWatch#send}, the AI clubs' path too).
     */
    private void watchSection(VisTable right, Match match) {
        SaveGame save = game.getSession().getGame();
        Club mine = save.getCurrentClub();
        Club other = OppositionWatch.opponentOf(save, mine, match);
        if (other == null) {
            return;
        }
        OppositionWatch.Plan plan = OppositionWatch.plan(save, mine, match, save.getGameDate(),
                Futtoboru.randomOf(game));
        right.add(section("opp_watch_heading")).left().row();
        VisLabel line = wrapped(OppositionData.render(OppositionData.watchLine(plan, other, id -> {
            Club c = save.getClubById(id);
            return c != null ? c.getName() : null;
        })), "text.primary");
        line.setName(WATCH_LINE_NAME);
        right.add(line).left().growX().row();
        if (plan.trip() == null && plan.target() == null) {
            aheadList(right, save, mine, match);
        }
        if (!plan.canSend()) {
            return;
        }
        boolean afford = CandidateSources.canAfford(mine, plan.fare());
        VisTable buttons = new VisTable(true);
        int i = 0;
        for (Observers.Observer o : plan.watchers()) {
            VisTextButton b = new VisTextButton(LanguageModLoader.format("opp_watch_send",
                    LanguageModLoader.getValue(OppositionData.ROLE_KEY + o.role()), o.name()));
            b.setName(WATCH_SEND_NAME + i++);
            if (!afford) {
                b.setDisabled(true);
                UiTooltips.tip(b, "opp_watch_no_money");
            } else {
                b.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (OppositionWatch.send(save, mine, match, o.key(), save.getGameDate(),
                                Futtoboru.randomOf(game)) != null) {
                            updateDynamicComponents();
                        }
                    }
                });
            }
            buttons.add(b).left().row();
        }
        right.add(buttons).left().row();
    }

    /** OPP-WATCH: names of the hub's pointer line, of the later fixtures' rows and of their Send buttons (index follows). */
    public static final String WATCH_HINT_NAME = "hub-watch-hint";
    public static final String WATCH_OPTION_NAME = "hub-watch-option-";
    public static final String WATCH_OPTION_SEND_NAME = "hub-watch-option-send-";

    private static java.util.function.Function<Long, String> clubNames(SaveGame save) {
        return id -> {
            Club c = save.getClubById(id);
            return c != null ? c.getName() : null;
        };
    }

    /** OPP-WATCH: step 1's pointer, when a man can be sent ahead for any fixture to come (this one or a later one). */
    private void watchHint(VisTable card, SaveGame save, Club mine) {
        LocalDate today = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        List<OppositionWatch.Option> options = OppositionWatch.options(save, mine, today, null, 1);
        if (options.isEmpty() || OppositionWatch.firstWatcher(save, mine, Futtoboru.randomOf(game)) == null) {
            return;
        }
        VisLabel hint = wrapped(OppositionData.render(OppositionData.hint(options.get(0), clubNames(save))),
                "state.warning");
        hint.setName(WATCH_HINT_NAME);
        card.row();
        card.add(hint).left().growX().padTop(UiTheme.space("xs"));
    }

    /**
     * OPP-WATCH: when this opponent cannot be watched, the nearest later fixtures (up to three) whose opponent plays
     * first, each with the match he would see, its date, the fare and a Send button (our first man: the trainer,
     * else a committee man), through the same {@link OppositionWatch#send}.
     */
    private void aheadList(VisTable right, SaveGame save, Club mine, Match match) {
        LocalDate today = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        Observers.Observer who = OppositionWatch.firstWatcher(save, mine, Futtoboru.randomOf(game));
        List<OppositionWatch.Option> options = OppositionWatch.options(save, mine, today, match, 3);
        if (who == null || options.isEmpty()) {
            return;
        }
        right.add(CompetitionUi.dim(LanguageModLoader.getValue("opp_watch_ahead"))).left()
                .padTop(UiTheme.space("xs")).row();
        int i = 0;
        for (OppositionWatch.Option o : options) {
            VisTable row = new VisTable(true);
            VisLabel line = wrapped(OppositionData.render(OppositionData.optionLine(o, clubNames(save))),
                    "text.primary");
            line.setName(WATCH_OPTION_NAME + i);
            row.add(line).left().growX();
            VisTextButton b = new VisTextButton(LanguageModLoader.format("opp_watch_send_short",
                    LanguageModLoader.getValue(OppositionData.ROLE_KEY + who.role()), who.name()));
            b.setName(WATCH_OPTION_SEND_NAME + i++);
            if (!CandidateSources.canAfford(mine, o.fare())) {
                b.setDisabled(true);
                UiTooltips.tip(b, "opp_watch_no_money");
            } else {
                b.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (OppositionWatch.send(save, mine, o.ours(), who.key(), save.getGameDate(),
                                Futtoboru.randomOf(game)) != null) {
                            updateDynamicComponents();
                        }
                    }
                });
            }
            row.add(b).right().padLeft(UiTheme.space("xs"));
            right.add(row).left().growX().row();
        }
    }

    /** name of the setup block of the opposition card and its glance */
    public static final String SETUP_NAME = "opp-setup";

    /**
     * TAC66AI-01 (D46): the other side's modern setup: a heading, each step in words (the intensities with stars), the
     * men with roles and the marker, and the why line. Nothing is added where the sheet has none. {@code w} 0: grow.
     */
    private static void addSetup(VisTable into, OppositionSetup.Setup setup, float w) {
        if (setup == null || setup.isEmpty()) {
            return;
        }
        VisTable block = new VisTable(true);
        block.setName(SETUP_NAME);
        block.top().left();
        block.add(section("opp_setup")).left().colspan(3).row();
        for (OppositionSetup.Line line : setup.lines()) {
            VisLabel set = new WrapLabel(LanguageModLoader.getValue(line.settingKey()));
            set.setColor(UiTheme.color("text.secondary"));
            block.add(set).left();
            block.add(PerceptionCard.strong(LanguageModLoader.getValue(line.stepKey()))).left();
            if (line.stars() != null) {
                block.add(PerceptionCard.stars(line.stars())).left();
            } else {
                block.add();
            }
            block.row();
        }
        for (OppositionData.Text t : setup.men()) {
            block.add(wrapped(OppositionData.render(t), "text.primary")).left().colspan(3).growX().row();
        }
        if (setup.why() != null) {
            block.add(wrapped(OppositionData.render(setup.why()), "text.secondary")).left().colspan(3).growX().row();
        }
        Cell<?> cell = into.add(block).left().padTop(UiTheme.space("xs"));
        if (w > 0) {
            cell.width(w);
        } else {
            cell.growX();
        }
        into.row();
    }

    private static VisLabel section(String key) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setColor(UiTheme.color("text.heading"));
        return l;
    }

    private static VisLabel wrapped(String text, String colour) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        l.setColor(UiTheme.color(colour));
        return l;
    }

    /** MD-01e: prefix of the names of the hub's ways to follow the match (the mode's enum name follows). */
    public static final String FOLLOW_NAME = "hub-follow-";
    /** QOL-PREVIEW: name of the follow block (choices + note) beside the venue card, for the layout test. */
    public static final String FOLLOW_BLOCK_NAME = "preview-follow-block";
    /** SUB-INSTANT-STOP: name of the "Ask me at 60' and 75'" checkbox in the follow block. */
    public static final String ASK_STOPS_NAME = "preview-ask-stops";

    /** SUB-INSTANT-STOP: the stops at 60 and 75 exist only where the day's rule allows any substitute. */
    private static boolean allowsStops(SaveGame save, Match match, Club homeClub) {
        if (match == null || match.getMatchDateTime() == null) {
            return false;
        }
        com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Rule rule =
                com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.rule(
                        match.getMatchDateTime().toLocalDate(),
                        com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(save, match),
                        com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(homeClub));
        return rule != null && rule.reason()
                == com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason.ANY;
    }

    /**
     * MD-01e: the main button offers how to follow the match: the remembered way first (the primary button), then
     * the others; Watch only with "New (beta)" in Settings, otherwise disabled with a tooltip saying why. A press
     * remembers the choice (Settings shows it) and plays the match that way. QOL-PREVIEW: the column and its note are
     * returned to sit beside the venue card, so all three choices show without scrolling at 1280x720.
     * BUG-03: the caller passes none for a future fixture (only looked at).
     */
    private VisTable followChoices(Match match, Club homeClub) {
        // E-21f, BUG-04: only with "New (beta)" selected in Settings can the match be watched (on that engine)
        boolean watchable = game.getGameEngine() != null && game.getGameEngine().canWatchMatch();
        VisTable block = new VisTable();
        block.setName(FOLLOW_BLOCK_NAME);
        float column = UiTheme.size("preview.hub.step");
        VisTable buttons = new VisTable(true);
        buttons.add(new WrapLabel(LanguageModLoader.getValue("follow_title"))).left().row();
        boolean first = true;
        for (GameOptions.FollowMode mode : GameOptions.followChoices(GameOptions.followMode(), watchable)) {
            VisTextButton b = first ? new VisTextButton(LanguageModLoader.getValue(mode.labelKey()),
                    UiTheme.style("button.primary")) : new VisTextButton(LanguageModLoader.getValue(mode.labelKey()));
            first = false;
            b.setName(FOLLOW_NAME + mode.name());
            if (mode == GameOptions.FollowMode.WATCH && !watchable) {
                b.setDisabled(true);
                UiTooltips.tip(b, "follow_watch_off_tip");
            }
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    follow(mode);
                }
            });
            buttons.add(b).width(column).row();
        }
        // MD-01a: the team sheet is the hub's step 2 (no second button for it here)
        block.add(buttons).center().row();
        VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue(watchable ? "watch_match_beta_note"
                : "follow_note"));
        note.setWrap(true);
        block.add(note).width(column).left().padTop(UiTheme.space("xxs")).row();
        // SUB-INSTANT-STOP: only offered on a day whose rule allows a tactical substitute (1967-68 on); 1888 never sees it
        if (allowsStops(game.getSession() != null ? game.getSession().getGame() : null, match, homeClub)) {
            // SUB-INSTANT-STOP: the clock may stop at 60 and 75 minutes for a substitution (default off, remembered)
            com.kotcrab.vis.ui.widget.VisCheckBox ask = new com.kotcrab.vis.ui.widget.VisCheckBox(
                    LanguageModLoader.getValue("follow_ask_stops"));
            ask.setName(ASK_STOPS_NAME);
            ask.setChecked(GameOptions.askAtStops());
            UiTooltips.tip(ask, "follow_ask_stops_tip");
            ask.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (game.preferences != null) {
                        game.preferences.updateAskAtStops(ask.isChecked());
                    } else {
                        GameOptions.setAskAtStops(ask.isChecked());
                    }
                }
            });
            block.add(ask).left().padTop(UiTheme.space("xxs"));
        }
        return block;
    }

    /** MD-01e: remembers {@code mode} and plays the match that way (the top bar's Match Result reads the choice). */
    private void follow(GameOptions.FollowMode mode) {
        if (game.preferences != null) {
            game.preferences.updateFollowMode(mode);
        } else {
            GameOptions.setFollowMode(mode);
        }
        MainMenuManager menu = game.getGameEngine() != null ? game.getGameEngine().getMainMenuManager() : null;
        if (menu != null && menu.getTopMenu() != null) {
            menu.getTopMenu().matchResult();
        }
    }

    /**
     * PT-C01-3: a card with the committee's view ("The committee thinks Preston the stronger side") and, per side,
     * its strength in words and stars and its place in the league. STARS-02 (D46): from our club's view of each
     * eleven ({@link MatchPreviewData#sideView}: ours known, theirs through our judges), never the true strength; the
     * figure of our own side only with "Show figures" on.
     */
    private void buildStrength(Club home, TeamSheet homeSheet, Club away, TeamSheet awaySheet) {
        SaveGame save = game.getSession().getGame();
        Club mine = save.getCurrentClub();
        ClubJudges judges = mine != null && (home != mine || away != mine)
                ? ClubJudges.of(save, mine, Futtoboru.randomOf(game)) : null;
        Perception.Range hv = sideView(home, homeSheet, mine, judges);
        Perception.Range av = sideView(away, awaySheet, mine, judges);
        MatchPreviewData.Favourite fav = MatchPreviewData.favourite(hv, av);
        String view = switch (fav) {
            case HOME -> LanguageModLoader.format("preview_committee_thinks_stronger", home.getName());
            case AWAY -> LanguageModLoader.format("preview_committee_thinks_stronger", away.getName());
            case EVEN -> LanguageModLoader.getValue("preview_committee_thinks_even");
            case UNKNOWN -> LanguageModLoader.getValue("preview_committee_thinks_unknown");
        };
        // REV65-15 (D46): a forecast, not the result: how sure the committee is, in words and stars
        int sure = MatchPreviewData.forecastSure(hv, av);
        VisTable card = new VisTable(true);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel lead = new WrapLabel(LanguageModLoader.getValue("preview_forecast_lead"));
        lead.setName(FORECAST_LEAD);
        lead.setColor(UiTheme.color("text.muted"));
        card.add(lead).colspan(3).center().row();
        VisLabel heading = new WrapLabel(view);
        heading.setColor(UiTheme.color("text.heading"));
        card.add(heading).colspan(3).center().row();
        if (sure > 0) {
            VisLabel sureLine = new WrapLabel(com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                    LanguageModLoader.format("preview_forecast_sure", LanguageModLoader
                            .getValue(MatchPreviewData.forecastSureKey(sure))),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(sure)));
            sureLine.setName(FORECAST_SURE);
            sureLine.setColor(UiTheme.color("text.muted"));
            card.add(sureLine).colspan(3).center().row();
        }
        strengthRow(card, home, hv, home == mine ? TeamStrength.of(homeSheet, TeamSheets.squadById(home)) : null);
        strengthRow(card, away, av, away == mine ? TeamStrength.of(awaySheet, TeamSheets.squadById(away)) : null);
        page.row();
        page.add(card).center().padTop(UiTheme.space("sm"));
    }

    /** STARS-02: our club's view of a side: ours known (exact), another through our judges (null: none of ours) */
    private Perception.Range sideView(Club club, TeamSheet sheet, Club mine, ClubJudges judges) {
        boolean own = club == mine;
        return MatchPreviewData.sideView(MatchPreviewData.eleven(sheet, club), own,
                p -> judges != null ? judges.quality(p) : Perception.UNSEEN);
    }

    /** @param own our own side's true strength for the figure with "Show figures" on; null for another club's */
    private void strengthRow(VisTable card, Club club, Perception.Range view, TeamStrength own) {
        String word = LanguageModLoader.getValue(MatchPreviewData.sideKey(view));
        String figure = own != null ? GameFormat.decimal(own.overall(), 1) : null;
        HomeDashboard.LeaguePosition place = HomeDashboard.leaguePosition(game.getSession().getGame(), club);
        card.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menu(), club, club.getName())).left().padRight(UiTheme.space("md")); // UXP-17
        card.add(PerceptionCard.verdict(word, MatchPreviewData.sideStars(view), figure, false)).left()
                .padRight(UiTheme.space("md"));
        VisLabel where = CompetitionUi.dim(place == null ? LanguageModLoader.getValue("preview_place_none")
                : "preview_place_unplayed".equals(MatchPreviewData.placeKey(place))
                ? LanguageModLoader.format("preview_place_unplayed", place.league()) // REV88-06
                : LanguageModLoader.format("preview_place", GameFormat.integer(place.position()),
                        GameFormat.integer(place.clubs()), place.league()));
        card.add(where).left();
        card.row();
    }

    private void addSheet(VisTable sheets, Match match, Club club, TeamSheet sheet) {
        SaveGame save = game.getSession().getGame();
        LocalDate date = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        // STARS-01: another club's men are judged by our club's eyes (null without a club of our own)
        ClubJudges judges = club != save.getCurrentClub() && save.getCurrentClub() != null
                ? ClubJudges.of(save, save.getCurrentClub(), Futtoboru.randomOf(game)) : null;
        boolean own = club == save.getCurrentClub(); // LINK-04: the opposition column is named apart for the links test

        VisTable column = new VisTable(true);
        column.top().left();
        Color shirt = kitColour(club, date);
        VisLabel title = new WrapLabel(club.getName()
                + (sheet != null ? "  " + MatchHub.shapeWord(sheet.getShape()) : "")); // TAC65-13
        title.setFontScale(UiTheme.fontScale("subheading"));
        title.setColor(UiTheme.color("text.heading"));
        column.add(title).left().colspan(4);
        column.row();
        addForm(column, club);
        List<MatchPreviewData.Line> eleven = MatchPreviewData.eleven(sheet, club);
        if (club == save.getCurrentClub() && MatchPreviewData.jaded(eleven,
                com.rndmodgames.futtoboru.engine.training.TrainingRules.of(game.getSession().database()))) {
            VisLabel jaded = new WrapLabel(LanguageModLoader.getValue("preview_jaded"));
            jaded.setColor(UiTheme.color("state.warning"));
            column.add(jaded).left().colspan(4);
            column.row();
        }
        // BUG-02: a man in the eleven who cannot play is named, with why, before the match (never a silent swap)
        for (MatchPreviewData.Line line : eleven) {
            if (line.unavailable()) {
                VisLabel warn = new WrapLabel(LanguageModLoader.format("team_sheet_unavailable", name(line.player()),
                        LanguageModLoader.getValue(line.out().labelKey())));
                warn.setColor(UiTheme.color("state.critical"));
                warn.setWrap(true);
                column.add(warn).left().colspan(4).width(UiTheme.size("col.xwide"));
                column.row();
            }
        }
        // D36-8b: the place the committee will change at kick-off (the player's club only), named before the match
        // MGR-06: with its favourite too, each with a why line, and the eve-of-match choice: stand firm or accept
        com.rndmodgames.futtoboru.data.CommitteeChange[] nights = club == save.getCurrentClub() && sheet != null
                ? TeamSheets.committeeChangesFor(match, club, club.getId().equals(match.getHomeClubId()), save,
                        game.random())
                : new com.rndmodgames.futtoboru.data.CommitteeChange[2];
        if (club == save.getCurrentClub() && sheet != null) {
            VisTable choice = CommitteeSelectionPanel.card(save, match, club, game.random(),
                    committeeAccepted == match, () -> {
                        committeeAccepted = match;
                        updateDynamicComponents();
                    }, this::updateDynamicComponents);
            if (choice != null) {
                column.add(choice).left().colspan(4).width(UiTheme.size("col.xwide"));
                column.row();
            }
        }
        int place = 0;
        // POS-c: the slots' places in the day's words for the club's country (CB, RB... in a modern era)
        List<String> slotNames = com.rndmodgames.futtoboru.engine.positions.PlaceWords.slotNames(
                eleven.stream().map(MatchPreviewData.Line::slot).collect(java.util.stream.Collectors.toList()),
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), date);
        List<String> slotShort = com.rndmodgames.futtoboru.engine.positions.PlaceWords.slotAbbreviations(
                eleven.stream().map(MatchPreviewData.Line::slot).collect(java.util.stream.Collectors.toList()),
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), date);
        for (MatchPreviewData.Line line : eleven) {
            int slot = place++;
            boolean marked = nights[0] != null && slot == nights[0].getSlot()
                    || nights[1] != null && slot == nights[1].getSlot();
            column.add(swatch(shirt)).size(UiTheme.size("preview.swatch")).left();
            String shown = line.player() != null ? name(line.player())
                    : LanguageModLoader.getValue("preview_empty_place");
            if (line.unavailable()) {
                shown += " (" + LanguageModLoader.getValue("team_sheet_unavailable_mark") + ")";
            }
            if (marked) {
                shown += " (" + LanguageModLoader.getValue("committee_night_mark") + ")";
            }
            // LINK-04: a fit man's name opens his player page; a man who cannot play (or the marked place) keeps its
            // warning colour as plain text, so the warning is never lost to the link's hover paint
            VisLabel man;
            if (line.player() != null && !line.unavailable() && !marked) {
                man = com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu(), line.player(), shown);
            } else if (line.player() != null && line.unavailable() && !marked && menu() != null) {
                // POL-25: a man who cannot play is still a man to look up: a link that keeps the warning colour
                Player out = line.player();
                man = new com.rndmodgames.futtoboru.tables.widgets.EntityLink(shown,
                        () -> com.rndmodgames.futtoboru.tables.widgets.EntityLink.openPlayer(menu(), out),
                        "state.critical");
            } else {
                man = new WrapLabel(shown);
                if (line.unavailable()) {
                    man.setColor(UiTheme.color("state.critical"));
                } else if (marked) {
                    man.setColor(UiTheme.color("state.warning"));
                }
            }
            man.setName(own ? PREVIEW_MAN_OWN : PREVIEW_MAN_OPP);
            column.add(man).left().fillX().width(UiTheme.size("preview.col.name") * (com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 1.35f : 1f)); // RES-03a: room at 1600+; RES-03c: less, so a third pane of cards fits at 1920
            VisLabel pos = new WrapLabel(slotShort.get(slot)); // TAC65-13, POS-c: the day's place, REV65-01b short
            UiTooltips.tipText(pos, slotNames.get(slot));
            pos.setColor(UiTheme.color("text.secondary"));
            column.add(pos).left().fillX().width(UiTheme.size("preview.col.pos"));
            column.add(manStars(save, club, line, judges)).left().width(UiTheme.size("preview.col.rating"));
            column.row();
        }
        // SUB-02: the bench, only when the match's rules name substitutes (none before 1965); our own club picks its
        // men until kick-off, the other side's is the pick its committee would make
        boolean frozen = (club.getId() != null && club.getId().equals(match.getHomeClubId()) ? match.getHomeSheet()
                : match.getAwaySheet()) != null;
        VisTable bench = com.rndmodgames.futtoboru.tables.squad.BenchSlots.rows(club, sheet,
                com.rndmodgames.futtoboru.engine.team.Bench.size(match, save),
                com.rndmodgames.futtoboru.engine.team.Bench.reason(match, save), own && !frozen,
                this::updateDynamicComponents, menu());
        if (bench != null) {
            column.add(section("preview_bench_heading")).left().colspan(4);
            column.row();
            column.add(bench).left().colspan(4);
            column.row();
            if (own && !frozen) { // GP-04: the trainer names the man he would put on the bench
                VisTable advice = com.rndmodgames.futtoboru.tables.squad.BenchAdviceLine.of(club, sheet,
                        com.rndmodgames.futtoboru.engine.team.Bench.size(match, save),
                        com.rndmodgames.futtoboru.engine.team.Bench.reason(match, save),
                        UiTheme.size("preview.col.name") + UiTheme.size("preview.col.pos"), this::updateDynamicComponents);
                if (advice != null) {
                    column.add(advice).left().colspan(4);
                    column.row();
                }
            }
        } else if (own) {
            // CONT-12: a competition whose own rules allow no substitute says so where the bench would be
            String why = com.rndmodgames.futtoboru.engine.team.Bench.competitionWhy(match, save);
            if (why != null) {
                column.add(section("preview_bench_heading")).left().colspan(4);
                column.row();
                VisLabel line = new WrapLabel(why);
                line.setName(BENCH_RULE_NAME);
                line.setWrap(true);
                line.setColor(UiTheme.color("text.secondary"));
                column.add(line).left().growX().colspan(4);
                column.row();
            }
        }
        sheets.add(column).top().left().padLeft(UiTheme.space("md")).padRight(UiTheme.space("md"));
    }

    /**
     * STARS-01 (D46): a man of an eleven as stars, the word on hover, never his figure (it was the hidden truth, the
     * other side's too): our own man fully known in his place (R-04, his rating there); another club's man as our
     * trainer's (else the club's) eye sees him ({@link ClubJudges#quality}), vaguer the less he has been seen, "no
     * opinion" when never. The figure beside only with "Show figures" on, for our own men.
     */
    private Actor manStars(SaveGame save, Club club, MatchPreviewData.Line line, ClubJudges judges) {
        if (line.player() == null) {
            return new WrapLabel("");
        }
        VisTable cell = new VisTable();
        boolean own = club == save.getCurrentClub();
        Perception.Range view = own ? Perception.exact((float) line.rating())
                : judges != null ? judges.quality(line.player()) : Perception.UNSEEN;
        PerceptionStars.Rating stars = own ? PerceptionStars.exact((float) line.rating()) : PerceptionStars.of(view);
        String word = LanguageModLoader.getValue(view.seen() ? Perception.bandKey(view) : "perceive_no_opinion");
        cell.add(PerceptionCard.starsWithWord(word, stars)).left();
        if (own && GameOptions.showFigures()) {
            cell.add(new WrapLabel(GameFormat.decimal(line.rating(), 1))).left().padLeft(UiTheme.space("xxs"));
        }
        return cell;
    }

    /** The last results as W/D/L chips. */
    private void addForm(VisTable column, Club club) {
        VisTable chips = new VisTable(true);
        VisLabel caption = new WrapLabel(LanguageModLoader.getValue("preview_form"));
        caption.setColor(UiTheme.color("text.secondary"));
        chips.add(caption).left().padRight(UiTheme.space("sm"));
        chips.add(CompetitionUi.formChips(MatchPreviewData.recentForm(club))).left();
        column.add(chips).left().colspan(4).padBottom(UiTheme.space("xs"));
        column.row();
    }

    /** CONT-07: actor name of the continental-tie badge in the header (layout tests). */
    public static final String CONTINENTAL_BADGE_NAME = "match-header-continental";

    /** DESK-ART: actor name of a club crest in the preview and result headers (layout tests). */
    public static final String CREST_NAME = "match-header-crest";

    /** DESK-ART: a club's crest for a match header, named {@link #CREST_NAME}; an empty actor without a club. */
    public static com.badlogic.gdx.scenes.scene2d.Actor crest(Club club, LocalDate day, int scale) {
        com.rndmodgames.futtoboru.ui.gfx.PixelPicture crest = com.rndmodgames.futtoboru.ui.gfx.ClubCrest.picture(club, day,
                scale);
        if (crest == null) {
            return new com.badlogic.gdx.scenes.scene2d.Actor();
        }
        crest.setName(CREST_NAME);
        return crest;
    }

    private Image swatch(Color colour) {
        return new Image(VisUI.getSkin().newDrawable("white", colour));
    }

    /**
     * Colour of the club's own shirt (MD-02b): the main shirt colour the sprite index records for its kit
     * ({@link KitColours#shirtColour}); the neutral theme grey when it has no kit sheet. One club on its own: no
     * clash rule (for two sides meeting use {@link #kitColours}).
     */
    public static Color kitColour(Club club, LocalDate date) {
        SpriteIndex index = kitIndex();
        if (index == null || club == null || club.getDataId() == null) {
            return Scoreboard.chipColour(-1);
        }
        String season = KitColours.drawnSeason(index, MatchPreviewData.seasonOf(date));
        return Scoreboard.chipColour(KitColours.shirtColour(index, season, club.getDataId()));
    }

    /**
     * MD-02b: both sides' chip colours for a match, {home, away}, after the same kit-clash rule as the pitch
     * ({@link KitColours#matchColours}), so the preview and result chips match what the watch screen draws.
     */
    public static Color[] kitColours(Club home, Club away, LocalDate date) {
        SpriteIndex index = kitIndex();
        if (index == null || home == null || away == null) {
            return new Color[] { kitColour(home, date), kitColour(away, date) };
        }
        String season = KitColours.drawnSeason(index, MatchPreviewData.seasonOf(date));
        int[] rgb = KitColours.matchColours(index, season, home.getDataId(), away.getDataId());
        return new Color[] { Scoreboard.chipColour(rgb[0]), Scoreboard.chipColour(rgb[1]) };
    }

    private static SpriteIndex kitIndex;
    private static boolean kitIndexFailed;

    /** The sprite index, read once; null (grey chips) when it cannot be read. */
    private static synchronized SpriteIndex kitIndex() {
        if (kitIndex == null && !kitIndexFailed) {
            try {
                kitIndex = SpriteIndex.load();
            } catch (RuntimeException e) {
                kitIndexFailed = true;
                Log.warn(Log.UI_MENU, "MatchPreview", "Kit colours unavailable: " + e);
            }
        }
        return kitIndex;
    }

    private static String name(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }
}

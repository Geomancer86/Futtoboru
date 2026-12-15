package com.rndmodgames.futtoboru.tables.player;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.NationalityModifier;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerProfession;
import com.rndmodgames.futtoboru.data.RegionModifier;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.AttributeChangeCalculator;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Player Detail Screen Table v1
 * 
 * Displays comprehensive player information including all attributes.
 * Tracks attribute changes for testing purposes.
 * 
 * @author Geomancer86
 */
public class PlayerDetailScreenTable extends VisTable {

    private Futtoboru futtoboru;
    private MainMenuManager menuManager;
    
    // Current player being displayed
    private Player currentPlayer;
    
    // Attribute change calculator (30-day tracking)
    private AttributeChangeCalculator changeCalculator;
    
    // Formatting
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    // UI Components
    private VisLabel playerNameLabel;
    private VisTable contentTable; // Main content table that will be scrollable
    private VisScrollPane scrollPane; // Scroll pane for the content
    private VisTable infoTable;
    private VisTable physicalAttributesTable;
    private VisTable mentalAttributesTable;
    private VisTable technicalAttributesTable;
    private VisTable goalkeeperAttributesTable;
    
    public PlayerDetailScreenTable(Game parent) {
        super(true);
        this.futtoboru = (Futtoboru) parent;
        
        // Initialize change calculator
        if (futtoboru != null && futtoboru.getSession().getGame() != null) {
            this.changeCalculator = new AttributeChangeCalculator(futtoboru.getSession().getGame());
        }
        
        
        // Player name (will be set dynamically)
        playerNameLabel = new WrapLabel("");
        playerNameLabel.setFontScale(UiTheme.fontScale("display"));
        
        // Initialize content table (will be inside scroll pane)
        contentTable = new VisTable(true);
        
        // Initialize attribute tables
        infoTable = new VisTable(true);
        physicalAttributesTable = new VisTable(true);
        mentalAttributesTable = new VisTable(true);
        technicalAttributesTable = new VisTable(true);
        goalkeeperAttributesTable = new VisTable(true);
        
        // Create scroll pane for content
        scrollPane = UiScroll.vertical(contentTable);
        scrollPane.setFadeScrollBars(false);
        
        // Add scroll pane to main table (this will stay, only contentTable will be cleared/updated)
        // Note: Using just .grow() to match other screens, not .grow().fill()
        this.row();
        this.add(scrollPane).grow();
    }
    
    /**
     * Update the screen with player data
     */
    public void updateDynamicComponents(Player player) {
        if (player == null || player.getPerson() == null) {
            Log.error(Log.UI_CLUB, "PlayerDetailScreenTable", "Cannot update: player or person is null");
            return;
        }
        
        this.currentPlayer = player;
        
        // Update change calculator if game changed
        if (changeCalculator == null && futtoboru != null && futtoboru.getSession().getGame() != null) {
            this.changeCalculator = new AttributeChangeCalculator(futtoboru.getSession().getGame());
        }
        
        // Clear content table (not the main table - that has the scroll pane)
        contentTable.clear();
        contentTable.top().left();
        // U-20: the player's name is in the header card (the big centred name above it said it twice)
        playerNameLabel.setText(player.getPerson().getName() + " " + player.getPerson().getLastname());

        // UXP-03: 1080p and up lay the page out in columns (they stack at 1280): the header with its one primary action,
        // the staff's opinion beside the signing talks (another club's man or a free man), the season beside the career,
        // the facts beside the contract, then the attributes four across
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        boolean own = save == null || com.rndmodgames.futtoboru.engine.recruitment.Perception.isOwn(save, currentPlayer);
        final Player shown = currentPlayer;
        signingCard = null;
        if (!own) {
            VisTable bid = com.rndmodgames.futtoboru.tables.recruitment.SigningView.view(save, save.getCurrentClub(), shown,
                    save.getGameDate(), futtoboru.random(), () -> updateDynamicComponents(shown), menuManager); // SIGN-UX-01
            if (bid != null) {
                signingCard = Cards.wrap(bid);
                signingCard.setName(SIGNING_CARD);
            }
        }
        target = contentTable;
        buildHeaderSection(own);
        contentTable.row();
        contentTable.add(compareButton(player)).left().row(); // CMP-UI-01
        if (!own) {
            // R-04: another club's man is seen only through our observers (words or ranges)
            VisTable opinion = new VisTable(true);
            opinion.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.card(futtoboru.getSession(),
                    shown.getPerson().getName() + " " + shown.getPerson().getLastname(), shown,
                    com.rndmodgames.futtoboru.engine.recruitment.Perception.report(save, shown, futtoboru.random()),
                    () -> updateDynamicComponents(shown))).left().top().growX().pad(UiTheme.space("xs"));
            VisTable talks = new VisTable(true);
            // WHYNOT (2026-12-03 playtest): say quickly whether the club may sign him, and if not why (read-only)
            talks.add(signingWhyNotCard(save, shown)).left().top().growX().pad(UiTheme.space("xs"));
            if (signingCard != null) {
                talks.row();
                talks.add(signingCard).left().top().growX().pad(UiTheme.space("xs")); // GP-01b: the bid / signing view
            }
            contentTable.add(new com.rndmodgames.futtoboru.ui.SideBySide(opinion, talks, 0f, 0f, false)).left().top().growX();
            contentTable.row();
        }
        VisTable seasonCol = new VisTable(true);
        VisTable careerCol = new VisTable(true);
        target = seasonCol;
        buildSeasonSection();
        target = careerCol;
        buildCareerSection();
        target = contentTable;
        com.rndmodgames.futtoboru.ui.SideBySide seasonCareer = new com.rndmodgames.futtoboru.ui.SideBySide(seasonCol, careerCol, 0f, 0f, false);
        if (save != null && PlayerFormCard.fits()) {
            // RES-04c: 2560x1440 has room for a third column: his form, season and moves as our staff see him
            // (the column takes the width the page's cards leave, so the strip right of them is not empty)
            VisTable row = new VisTable();
            row.top().left();
            row.add(seasonCareer).left().top();
            row.add(PlayerFormCard.card(menuManager, save, squadOf(shown), shown,
                    PerceivedMarks.of(save, shown, futtoboru.random()), save.getGameDate().toLocalDate()))
                    .left().top().growX().minWidth(UiTheme.size("col.club") + UiTheme.size("col.wide") * 0.8f)
                    .padLeft(UiTheme.space("xs"));
            contentTable.add(row).left().top().growX();
        } else {
            contentTable.add(seasonCareer).left().top().growX();
        }
        contentTable.row();

        // details: the facts beside the contract and languages (TEST-01: they ran 190 px past a 1280x720 window, so
        // SideBySide stacks them when the panel is narrow)
        VisTable facts = new VisTable(true);
        target = facts;
        buildInfoSection();
        VisTable side = new VisTable(true);
        target = side;
        buildContractSection();
        side.row();
        buildLanguagesSection();
        target = contentTable;
        contentTable.add(new com.rndmodgames.futtoboru.ui.SideBySide(facts, side, 0f, 0f, false)).left().top().growX();
        contentTable.row();

        // Modifiers & Bonuses Section (v2.0 - 3d6 system)
        buildModifiersSection();
        contentTable.row();
        if (!own) {
            return;
        }

        // the attributes of our own man, four cards across; each pair is a SideBySide, so a narrow panel drops the
        // second card of a pair (and the second pair) under the first (FIX-PLAYERPAGE-960)
        VisTable technical = new VisTable(true);
        VisTable physical = new VisTable(true);
        VisTable mental = new VisTable(true);
        VisTable goalkeeping = new VisTable(true);
        target = technical;
        buildTechnicalAttributesSection();
        target = physical;
        buildPhysicalAttributesSection();
        target = mental;
        buildMentalAttributesSection();
        target = goalkeeping;
        buildGoalkeeperAttributesSection();
        target = contentTable;
        contentTable.add(new com.rndmodgames.futtoboru.ui.SideBySide(
                new com.rndmodgames.futtoboru.ui.SideBySide(technical, physical, 0f, 0f, false),
                new com.rndmodgames.futtoboru.ui.SideBySide(mental, goalkeeping, 0f, 0f, false), 0f, 0f, false))
                .left().top().growX();
    }

    /** UXP-03: names of the page's primary action and of the signing card it scrolls to (headless tests) */
    public static final String PRIMARY = "player-primary";
    public static final String SIGNING_CARD = "player-signing";
    private VisTable signingCard;

    /**
     * UXP-03: the one obvious action: our own man, "Pick the side" (the team sheet, where his role is set); another
     * club's man or a free man, "Sign him", which brings the signing view (its Target step) into view.
     */
    private VisTextButton primaryAction(boolean own) {
        VisTextButton button = new VisTextButton(own ? LanguageModLoader.getValue("uxp_player_pick_side") : LanguageModLoader.getValue("uxp_player_sign"),
                UiTheme.style("button.primary"));
        button.setName(PRIMARY);
        if (own) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "tip_uxp_player_pick_side");
            button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (menuManager != null) {
                        menuManager.openTeamSheet();
                    }
                }
            });
            return button;
        }
        final VisTable card = signingCard;
        if (card == null) {
            button.setDisabled(true); // not ours to sign for: the card beside the opinion says why
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "tip_uxp_player_sign_off");
            return button;
        }
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "tip_uxp_player_sign");
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                scrollTo(card);
            }
        });
        return button;
    }

    /** UXP-03: scrolls the page so that {@code card} is in view */
    private void scrollTo(com.badlogic.gdx.scenes.scene2d.Actor card) {
        scrollPane.layout();
        com.badlogic.gdx.math.Vector2 at = card.localToAscendantCoordinates(contentTable, new com.badlogic.gdx.math.Vector2(0, 0));
        scrollPane.scrollTo(at.x, at.y, card.getWidth(), card.getHeight(), false, true);
    }

    /** U-20: where the section builders put their card (the content, or a row of cards inside it) */
    private VisTable target;

    /** U-20: a section's table in a card, added to the current target */
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<VisTable> place(VisTable section) {
        return target.add(Cards.wrap(section)).left().top().growX().pad(UiTheme.space("xs"));
    }

    /** WHYNOT (2026-12-03 playtest): a card saying whether the player's own club may sign this man, and if not why. */
    private VisTable signingWhyNotCard(com.rndmodgames.futtoboru.system.SaveGame save, Player man) {
        VisTable card = new VisTable(true);
        com.rndmodgames.futtoboru.data.Club mine = save.getCurrentClub();
        java.time.LocalDate day = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        VisLabel line;
        String why = mine == null || day == null
                || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, mine) ? null
                : com.rndmodgames.futtoboru.engine.recruitment.Signings.whyNot(save, mine, man, day);
        if (why != null) {
            line = new WrapLabel(LanguageModLoader.getValue(why));
            line.setColor(UiTheme.color("state.negative"));
        } else {
            String era = day == null ? null
                    : com.rndmodgames.futtoboru.engine.recruitment.Signings.whyNoProfessional(mine, day);
            line = new WrapLabel(era != null ? LanguageModLoader.getValue(era)
                    : LanguageModLoader.getValue("signing_why_may_offer"));
            line.setColor(UiTheme.color("text.secondary"));
        }
        line.setWrap(true);
        line.setName("whynot-offer");
        card.add(line).left().top().width(UiTheme.size("col.wide"));
        String pending = com.rndmodgames.futtoboru.engine.recruitment.BidTalks.pendingLine(save, mine, man); // SIGN-FIX-03
        if (pending != null) {
            card.row();
            VisLabel pl = new WrapLabel(pending);
            pl.setWrap(true);
            pl.setName("pending-answer");
            pl.setColor(UiTheme.color("accent"));
            card.add(pl).left().top().width(UiTheme.size("col.wide"));
        }
        return Cards.wrap(card);
    }

    /** GP-01a: "Asking price: Everton value him at £45,000: ..." (or "will not sell"), or null for a man of no club */
    private static VisLabel askingPriceLine(com.rndmodgames.futtoboru.system.SaveGame save, Player man) {
        Long clubId = man != null && man.getPerson() != null ? man.getPerson().getCurrentClubId() : null;
        com.rndmodgames.futtoboru.data.Club club = clubId != null && save != null ? save.getClubById(clubId) : null;
        java.time.LocalDate day = club != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        if (club == null || day == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.recruitment.AskingPrice.Ask a =
                com.rndmodgames.futtoboru.engine.recruitment.AskingPrice.of(save, club, man, day);
        if (a.why() == null) {
            return null;
        }
        VisLabel l = new WrapLabel(LanguageModLoader.format("gp01a_label_line", a.why()));
        l.setWrap(true);
        l.setColor(UiTheme.color(a.willNotSell() ? "state.negative" : "text.secondary"));
        l.setName(ASKING_PRICE_NAME);
        return l;
    }

    /** GP-01a: the name of the asking-price line (headless tests) */
    public static final String ASKING_PRICE_NAME = "asking-price";

    /**
     * Build player information section
     */
    private void buildInfoSection() {
        infoTable.clear();
        
        if (currentPlayer == null || currentPlayer.getPerson() == null) return;
        
        playerNameLabel.setText(currentPlayer.getPerson().getName() + " " + currentPlayer.getPerson().getLastname());
        
        String age = PersonDisplay.ageText(currentPlayer.getPerson(), futtoboru.getSession().getGame().getGameDate());
        
        infoTable.row();
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_name"))).left().width(UiTheme.size("col.label"));
        infoTable.add(new WrapLabel(currentPlayer.getPerson().getName() + " " + currentPlayer.getPerson().getLastname())).left();
        infoTable.row();
        
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_age"))).left().width(UiTheme.size("col.label"));
        infoTable.add(new WrapLabel(LanguageModLoader.format("player_age_years", age))).left();
        infoTable.row();
        
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_nationality"))).left().width(UiTheme.size("col.label"));
        String countryName = currentPlayer.getPerson().getCountry() != null ? 
            currentPlayer.getPerson().getCountry().getCommonName() : LanguageModLoader.getValue("not_available");
        infoTable.add(new WrapLabel(countryName)).left();
        infoTable.row();
        
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_birth_date"))).left().width(UiTheme.size("col.label"));
        infoTable.add(new WrapLabel(PersonDisplay.date(currentPlayer.getPerson().getBirthDate(), dateFormatter))).left();
        infoTable.row();
        
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_current_club"))).left().width(UiTheme.size("col.label"));
        String clubName = LanguageModLoader.getValue("not_available");
        com.rndmodgames.futtoboru.data.Club infoClub = null;
        if (currentPlayer.getPerson().getCurrentClubId() != null) {
            infoClub = futtoboru.getSession().getGame().getClubById(currentPlayer.getPerson().getCurrentClubId());
            if (infoClub != null) {
                clubName = infoClub.getName();
            }
        }
        infoTable.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, infoClub, clubName)).left(); // UXP-03
        infoTable.row();
        // AGE-01: a man who has retired says in which season
        String retired = PlayerDetailData.retiredSeasonText(currentPlayer);
        if (retired != null) {
            infoTable.add(Cards.dim(LanguageModLoader.getValue("pd_retired_season"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(retired)).left();
            infoTable.row();
        }
        // NAT-09: caps and international goals, in words, per country
        java.util.List<String> caps = com.rndmodgames.futtoboru.engine.internationals.Caps.lines(currentPlayer);
        if (!caps.isEmpty()) {
            infoTable.add(Cards.dim(LanguageModLoader.getValue("nat09_label"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(String.join("\n", caps))).left().growX();
            infoTable.row();
        }
        // NAT-ARG67b: the caps the sourced line-ups print for him, counted up to today
        String sourced = com.rndmodgames.futtoboru.engine.internationals.NationalCapped.capsLine(currentPlayer,
                futtoboru.getSession().getGame().getGameDate().toLocalDate());
        if (!sourced.isEmpty()) {
            infoTable.add(Cards.dim(LanguageModLoader.getValue("nat67b_label"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(sourced)).left().growX();
            infoTable.row();
        }
        // TRF-03: a bar on the man says who laid it, since when and why
        java.util.List<String> bars = PlayerDetailData.barLines(currentPlayer, futtoboru.getSession().getGame().getGameDate());
        if (!bars.isEmpty()) {
            infoTable.add(Cards.dim(LanguageModLoader.getValue("trf03_bars_label"))).left().width(UiTheme.size("col.label"));
            WrapLabel barsLabel = new WrapLabel(String.join("\n", bars));
            barsLabel.setColor(UiTheme.color("state.injured"));
            infoTable.add(barsLabel).left().growX();
            infoTable.row();
        }

        // G-02: fit, or the injury with the days left and the day he is back
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_fitness"))).left().width(UiTheme.size("col.label"));
        com.rndmodgames.futtoboru.engine.injuries.Availability.Status fitness =
                com.rndmodgames.futtoboru.engine.injuries.Availability.of(currentPlayer, futtoboru.getSession().getGame().getGameDate());
        VisLabel fitnessLabel;
        if (fitness.isAvailable()) {
            fitnessLabel = new WrapLabel(LanguageModLoader.getValue("player_fit"));
        } else if (fitness.getInjury() == null) {
            // R-07: signed, waiting for his registration
            fitnessLabel = new WrapLabel(LanguageModLoader.format("player_unregistered_days", fitness.getDaysLeft()));
            fitnessLabel.setColor(UiTheme.color("state.injured"));
        } else {
            com.rndmodgames.futtoboru.data.InjuryKind kind = fitness.getInjury().getKindEnum();
            fitnessLabel = new WrapLabel(LanguageModLoader.format("player_injured_days",
                    LanguageModLoader.getValue(kind != null ? kind.labelKey() : "availability_injured"),
                    fitness.getDaysLeft(), dateFormatter.format(fitness.getUntil())));
            fitnessLabel.setColor(UiTheme.color("state.injured"));
        }
        infoTable.add(fitnessLabel).left();
        infoTable.row();

        // E-01: this season's position in the 2-3-5
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_spirits"))).left().width(UiTheme.size("col.label"));
        // STARS-02 (D46): the word and its stars
        double spirits = com.rndmodgames.futtoboru.engine.morale.Spirits.of(currentPlayer);
        infoTable.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                com.rndmodgames.futtoboru.engine.morale.SpiritsWords.word(spirits),
                com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor.spiritsStars(spirits), null, false)).left();
        infoTable.row();
        addRegenRows(infoTable);
        HypeCard.add(infoTable, futtoboru.getSession().getGame(), currentPlayer); // RG-9: the talk he is the subject of
        addMakeupRows(infoTable);
        addWordRows(infoTable);
        addIndividualWorkRow(infoTable);

        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_position"))).left().width(UiTheme.size("col.label"));
        infoTable.add(new WrapLabel(placeName(currentPlayer))).left(); // POS-a: the day's place
        infoTable.row();
        addRatingBasisRow(infoTable);

        // G-01: his place on his club's team sheet
        com.rndmodgames.futtoboru.data.Club sheetClub = squadOf(currentPlayer);
        if (sheetClub != null) {
            com.rndmodgames.futtoboru.data.TeamSheet sheet =
                    com.rndmodgames.futtoboru.engine.team.TeamSheets.peek(sheetClub);
            int slot = sheet.slotOf(currentPlayer.getId());
            String place = slot < 0 ? LanguageModLoader.getValue("team_sheet_not_selected")
                    : LanguageModLoader.getValue(sheet.position(slot).labelKey());
            if (slot >= 0 && currentPlayer.getId().equals(sheet.getCaptainId())) {
                place = LanguageModLoader.format("team_sheet_place_captain", place);
            }
            infoTable.add(Cards.dim(LanguageModLoader.getValue("team_sheet"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(place)).left();
            infoTable.row();
        }

        // F-06: his average match rating this season
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_season_rating"))).left().width(UiTheme.size("col.label"));
        double seasonRating = com.rndmodgames.futtoboru.engine.report.MatchRatings.seasonAverage(sheetClub,
                currentPlayer.getId(), futtoboru.getSession().getGame().getGameDate().toLocalDate());
        infoTable.add(markVerdict(seasonRating)).left(); // STARS-01: the word and stars, no figure
        infoTable.row();

        // Player Profession (day job for amateur/semi-pro)
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_profession"))).left().width(UiTheme.size("col.label"));
        String professionName = LanguageModLoader.getValue("player_profession_none");
        if (currentPlayer.getPlayerProfession() != null) {
            professionName = currentPlayer.getPlayerProfession().getName();
        }
        infoTable.add(new WrapLabel(professionName)).left();
        infoTable.row();
        
        // Region/State (for region modifiers)
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_region"))).left().width(UiTheme.size("col.label"));
        String regionName = LanguageModLoader.getValue("not_available");
        if (currentPlayer.getPerson().getState() != null && 
            currentPlayer.getPerson().getState().getName() != null) {
            regionName = currentPlayer.getPerson().getState().getName();
        }
        infoTable.add(new WrapLabel(regionName)).left();
        infoTable.row();
        
        // Contract Information (v1.0)
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_contract"))).left().width(UiTheme.size("col.label"));
        String contractInfo = LanguageModLoader.getValue("player_no_contract");
        if (currentPlayer.getPerson().getCurrentClubId() != null && futtoboru.getSession().getGame() != null) {
            com.rndmodgames.futtoboru.data.Club playerClub = futtoboru.getSession().getGame().getClubById(
                currentPlayer.getPerson().getCurrentClubId());
            if (playerClub != null) {
                com.rndmodgames.futtoboru.data.PlayerContract contract = playerClub.getContractForPlayer(
                    currentPlayer.getId() != null ? currentPlayer.getId() : currentPlayer.getPerson().getId());
                if (contract != null) {
                    // G-04: type and pay from the language files, money through Money.format
                    contractInfo = LanguageModLoader.format("player_contract_summary",
                        LanguageModLoader.getValue(com.rndmodgames.futtoboru.data.ContractType.labelKey(contract.getContractType())),
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.terms(contract));
                }
            }
        }
        infoTable.add(new WrapLabel(contractInfo)).left();
        addHistoryRows(sheetClub);
        
        place(infoTable);
    }
    
    /**
     * R-11a (design §10.1): the languages he speaks, understands and reads/writes, home language first, in words
     * ("speaks a little, understands well; reads slowly"). They describe skills, never origins.
     */
    private void buildLanguagesSection() {
        VisTable table = new VisTable(true);
        table.add(Cards.titleLabelKey("player_languages")).colspan(2).left();
        table.row();
        com.rndmodgames.futtoboru.data.Person person = currentPlayer.getPerson();
        table.add(Cards.dim(LanguageModLoader.getValue("player_home_language"))).left().width(UiTheme.size("col.label"));
        table.add(new WrapLabel(person.getHomeLanguage() == null ? LanguageModLoader.getValue("player_languages_none")
                : languageName(person.getHomeLanguage()))).left();
        for (com.rndmodgames.futtoboru.data.language.LanguageSkill s : person.getLanguages()) {
            table.row();
            table.add(new WrapLabel(LanguageModLoader.format("player_language_line", languageName(s.getLanguage()),
                    bundleWord(LANGUAGE_LEVEL_KEY, s.getSpeak()), bundleWord(LANGUAGE_LEVEL_KEY, s.getUnderstand()),
                    bundleWord(READ_WRITE_KEY, s.getReadWrite())))).colspan(2).left();
        }
        place(table);
    }

    /** Bundle key prefixes of the level words (0..4), checked by LanguageLabelsTest. */
    /** STAT-01: name of the season block's count line (tests) */
    public static final String SEASON_COUNT_NAME = "player-season-count";
    public static final String LANGUAGE_LEVEL_KEY = "language_level_";
    public static final String READ_WRITE_KEY = "language_read_write_";
    public static final String LANGUAGE_NAME_KEY = "language_";

    private static String bundleWord(String prefix, int level) {
        String key = prefix + level;
        return LanguageModLoader.getValue(key);
    }

    /** @return the bundle name of a language data id ({@code scottish-gaelic} -> {@code language_scottish_gaelic}) */
    public static String languageName(String languageId) {
        String key = LANGUAGE_NAME_KEY + languageId.replace('-', '_');
        return LanguageModLoader.getValue(key);
    }

    /**
     * Build contract details section (v1.0)
     * Shows contract type, wages, bonuses, and expiry
     */
    private void buildContractSection() {
        VisTable contractTable = new VisTable(true);
        
        contractTable.row();
        contractTable.add(Cards.titleLabelKey("player_contract_details")).colspan(2).left().padBottom(UiTheme.space("xs"));
        contractTable.row();
        
        // Get contract
        com.rndmodgames.futtoboru.data.PlayerContract contract = null;
        if (currentPlayer.getPerson().getCurrentClubId() != null && futtoboru.getSession().getGame() != null) {
            com.rndmodgames.futtoboru.data.Club playerClub = futtoboru.getSession().getGame().getClubById(
                currentPlayer.getPerson().getCurrentClubId());

            if (playerClub != null) {
                // Try player ID first, then person ID as fallback
                Long lookupId = currentPlayer.getId() != null ? currentPlayer.getId() : 
                    (currentPlayer.getPerson() != null ? currentPlayer.getPerson().getId() : null);
                if (lookupId != null) {
                    contract = playerClub.getContractForPlayer(lookupId);
                } else {
                    Log.error(Log.UI_CLUB, "PlayerDetailScreenTable", "Cannot lookup contract: both player ID and person ID are null");
                }
            } else {
                Log.error(Log.UI_CLUB, "PlayerDetailScreenTable", "Player club not found for club ID: " + 
                    currentPlayer.getPerson().getCurrentClubId());
            }
        } else if (futtoboru.getSession().getGame() == null) { // UXP-03: a free man has no club and no contract, which is no error
            Log.error(Log.UI_CLUB, "PlayerDetailScreenTable", "Cannot lookup contract: currentClubId=" + 
                (currentPlayer.getPerson() != null ? currentPlayer.getPerson().getCurrentClubId() : "null") + 
                ", currentGame=" + (futtoboru.getSession().getGame() != null ? "not null" : "null"));
        }
        
        if (contract != null) {
            // G-04: a one-season engagement: amateur or professional, wage in the season, summer pay, the 30 April end
            contractTable.row();
            contractTable.add(Cards.dim(LanguageModLoader.getValue("player_contract_type"))).left().width(UiTheme.size("col.label"));
            contractTable.add(new WrapLabel(LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.data.ContractType.labelKey(contract.getContractType())))).left();
            contractTable.row();
            // GP-01a: what his club would ask for him (the same price AI clubs read), or why it will not sell
            VisLabel ask = askingPriceLine(futtoboru.getSession().getGame(), currentPlayer);
            if (ask != null) {
                contractTable.add(ask).left().colspan(2).width(UiTheme.size("col.wide"));
                contractTable.row();
            }

            if (contract.getSeason() != null) {
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_contract_season"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonName(
                        contract.getSeason()))).left();
                contractTable.row();
                if (contract.getTermSeasons() > 1 || !contract.endsWith(contract.getSeason())) {
                    // TRF-04: a multi-season engagement: its term, its last season and the seasons left
                    contractTable.add(Cards.dim(LanguageModLoader.getValue("trf04_player_term"))).left().width(UiTheme.size("col.label"));
                    VisLabel term = new WrapLabel(LanguageModLoader.format("trf04_player_term_value",
                            com.rndmodgames.localization.GameFormat.plural("trf04_seasons", contract.getTermSeasons()),
                            com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonName(contract.getLastSeason()),
                            com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.leftLine(contract, contract.getSeason())));
                    term.setName("contract-term");
                    contractTable.add(term).left();
                    contractTable.row();
                }
            }

            if (contract.isAmateur()) {
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_weekly_wage"))).left().width(UiTheme.size("col.label"));
                contractTable.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(new WrapLabel(LanguageModLoader.format("player_amateur_expenses",
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(contract, contract.getWeeklyExpenses()))), "player_amateur_expenses")).left();
                contractTable.row();
            } else {
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_weekly_wage"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(LanguageModLoader.format("player_wage_in_season",
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(contract, contract.getWeeklyWage())))).left();
                contractTable.row();
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_summer_pay"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(contract.hasSummerPay()
                        ? LanguageModLoader.format("player_summer_pay_weekly",
                                com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(contract, contract.getSummerWage()))
                        : LanguageModLoader.getValue("player_summer_pay_none"))).left();
                contractTable.row();
            }

            // the retained list (16-30 April): the club's decision and his answer
            if (contract.getRetain() != null) {
                String status = contract.getRetain() == com.rndmodgames.futtoboru.data.PlayerContract.Retain.NOT_RETAINED
                        ? "contracts_not_retained"
                        : contract.getAnswer() == com.rndmodgames.futtoboru.data.PlayerContract.Answer.ACCEPTED
                                ? "contracts_reply_state_accepted"
                                : contract.getAnswer() == com.rndmodgames.futtoboru.data.PlayerContract.Answer.DECLINED
                                        ? "contracts_reply_state_declined" : "contracts_retained";
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_retained_list"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(LanguageModLoader.getValue(status))).left();
                contractTable.row();
            }

            // Contract Dates
            if (contract.getStartDate() != null) {
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_start_date"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(dateFormatter.format(contract.getStartDate()))).left();
                contractTable.row();
            }
            
            if (contract.getEndDate() != null) {
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_end_date"))).left().width(UiTheme.size("col.label"));
                contractTable.add(new WrapLabel(dateFormatter.format(contract.getEndDate()))).left();
                contractTable.row();
                
                // Days remaining
                long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(
                    futtoboru.getSession().getGame().getGameDate(), contract.getEndDate());
                contractTable.add(Cards.dim(LanguageModLoader.getValue("player_days_remaining"))).left().width(UiTheme.size("col.label"));
                VisLabel daysLabel = new WrapLabel(String.valueOf(daysRemaining));
                if (daysRemaining < 90) {
                    daysLabel.setColor(UiTheme.color("state.warning")); // Orange for expiring soon
                }
                if (daysRemaining < 30) {
                    daysLabel.setColor(UiTheme.color("state.critical")); // Red for expiring very soon
                }
                contractTable.add(daysLabel).left();
                contractTable.row();
            }
            
            // G-04: no bonus rows: the old generated bonuses (goal, appearance, league win) were never paid and no
            // 1888 source gives any (a signing-on present comes in the 1890s)
            addReleaseButton(contractTable, contract);
            addBetterTermsButton(contractTable, contract);
            addTurnProfessionalButtons(contractTable, contract);
            addOpenToOffersButton(contractTable);
        } else {
            contractTable.row();
            contractTable.add(new WrapLabel(LanguageModLoader.getValue("player_no_contract_found"))).colspan(2).left();
        }
        
        place(contractTable);
    }
    
    /**
     * MOR-04: "A word with him" on one of the player's own men: praise, warn, or promise him a place in the eleven for
     * a few matches. Each asks first (nothing changes until yes); one word a week; his promises are listed under it
     * (the minute book).
     */
    /** VH-3a: the words the club's judges hold on his constitution and temper (never a number; unknown until seen enough). */
    private void addMakeupRows(VisTable infoTable) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        boolean known = com.rndmodgames.futtoboru.engine.recruitment.MakeupKnown.known(save, currentPlayer);
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_constitution"))).left().width(UiTheme.size("col.label"));
        if (known) {
            infoTable.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.injuries.Constitution.wordKey(currentPlayer)),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(
                            com.rndmodgames.futtoboru.engine.injuries.Constitution.stars(currentPlayer)),
                    null, false)).left();
        } else {
            infoTable.add(Cards.dim(LanguageModLoader.getValue("makeup_unknown"))).left();
        }
        infoTable.row();
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_temper"))).left().width(UiTheme.size("col.label"));
        infoTable.add(known ? new WrapLabel(LanguageModLoader.getValue(
                com.rndmodgames.futtoboru.engine.discipline.Temperament.wordKey(currentPlayer)))
                : Cards.dim(LanguageModLoader.getValue("makeup_unknown"))).left();
        infoTable.row();
    }

    /**
     * RG-7 (REGENS section 5): a regen's provenance in period words ("Said to be cut from the same cloth as W. Goodall")
     * and how alike the two are, a word and stars by the observer (never a number). Nothing for a man who is no regen
     * or whose template is not in the pool.
     */
    private static final String[] ALIKE_WORDS = { "regen_alike_1", "regen_alike_2", "regen_alike_3", "regen_alike_4",
            "regen_alike_5" };

    private void addRegenRows(VisTable infoTable) {
        String id = currentPlayer.getPerson().getRegenOf();
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        if (id == null || save == null || save.getRegenProfiles() == null) {
            return;
        }
        com.rndmodgames.futtoboru.data.RegenProfile template = null;
        for (com.rndmodgames.futtoboru.data.RegenProfile r : save.getRegenProfiles()) {
            if (id.equals(r.getId())) {
                template = r;
                break;
            }
        }
        if (template == null || template.getLabel() == null || template.getLabel().isBlank()) {
            return;
        }
        infoTable.add(Cards.dim(LanguageModLoader.getValue("regen_page_label"))).left().width(UiTheme.size("col.label"));
        WrapLabel line = new WrapLabel(LanguageModLoader.format("regen_page_cloth", template.getLabel()));
        line.setName("regen-provenance");
        infoTable.add(line).left().growX();
        infoTable.row();
        Double like = com.rndmodgames.futtoboru.engine.regen.Regens.likeness(currentPlayer, template);
        if (like != null) {
            boolean own = com.rndmodgames.futtoboru.engine.recruitment.Perception.isOwn(save, currentPlayer);
            infoTable.add(Cards.dim(LanguageModLoader.getValue("regen_page_alike"))).left()
                    .width(UiTheme.size("col.label"));
            infoTable.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                    LanguageModLoader.getValue(ALIKE_WORDS[com.rndmodgames.futtoboru.engine.regen.Regens.likenessBand(like) - 1]),
                    com.rndmodgames.futtoboru.engine.regen.Regens.likenessStars(like, own), null, false)).left();
            infoTable.row();
        }
    }

    /** RAT-E8 (D46): where his rating comes from, and how sure the club is (another club's man: only the public facts). */
    private void addRatingBasisRow(VisTable infoTable) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        boolean own = save == null || com.rndmodgames.futtoboru.engine.recruitment.Perception.isOwn(save, currentPlayer);
        RatingBasisLine.Line line = RatingBasisLine.of(currentPlayer.getRatingBasis(), own);
        if (line == null) {
            return;
        }
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_rating_basis"))).left().width(UiTheme.size("col.label"));
        com.rndmodgames.futtoboru.data.RatingBasis basis = currentPlayer.getRatingBasis();
        // SEEN-M1: stars made from his club's band read as an estimate
        com.kotcrab.vis.ui.widget.VisLabel mark = basis != null && basis.kind() == com.rndmodgames.futtoboru.data.RatingBasis.Kind.BAND
                && com.rndmodgames.futtoboru.ui.RecordMarks.enabled()
                ? com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_stars_tip") : null;
        com.badlogic.gdx.scenes.scene2d.Actor shown = line.stars() == null ? new WrapLabel(line.text())
                : com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(line.text(), line.stars(), null, false);
        infoTable.add(com.rndmodgames.futtoboru.ui.RecordMarks.beside(shown, mark)).left();
        infoTable.row();
    }

    /** TR-IND: a refused request for individual work, shown once after Set. */
    private final String[] individualRefused = new String[1];

    /** TR-IND: one of the player's own men: his individual work (and Stop), or a kind and a length to Set. */
    private void addIndividualWorkRow(VisTable infoTable) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || currentPlayer.getId() == null || squadOf(currentPlayer) != mine
                || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, mine)) {
            return;
        }
        final Player man = currentPlayer;
        infoTable.add(Cards.dim(LanguageModLoader.getValue("training_ind_title"))).left().top()
                .width(UiTheme.size("col.label"));
        infoTable.add(com.rndmodgames.futtoboru.tables.club.IndividualWorkPanel.editor(save, mine, man,
                com.rndmodgames.futtoboru.engine.training.TrainingRules.of(futtoboru.getSession().database()),
                individualRefused, () -> updateDynamicComponents(man))).left();
        infoTable.row();
    }

    private void addWordRows(VisTable infoTable) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || currentPlayer.getId() == null
                || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, squadOf(currentPlayer))) {
            return;
        }
        final Player man = currentPlayer;
        final String name = man.getPerson().getName() + " " + man.getPerson().getLastname();
        java.time.LocalDateTime now = save.getGameDate();
        String why = com.rndmodgames.futtoboru.engine.morale.Words.whyNot(save, mine, man, now);
        String whyPromise = com.rndmodgames.futtoboru.engine.morale.Words.whyNotPromise(save, mine, man, now);
        VisTable buttons = new VisTable(true);
        String[] kinds = { com.rndmodgames.futtoboru.engine.morale.Words.PRAISE,
                com.rndmodgames.futtoboru.engine.morale.Words.WARN,
                com.rndmodgames.futtoboru.engine.morale.Words.PROMISE };
        for (String kind : kinds) {
            final String k = kind;
            boolean off = (com.rndmodgames.futtoboru.engine.morale.Words.PROMISE.equals(k) ? whyPromise : why) != null;
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.morale.Words.PRAISE.equals(k) ? "word_button_praise"
                            : com.rndmodgames.futtoboru.engine.morale.Words.WARN.equals(k) ? "word_button_warn"
                                    : "word_button_promise"));
            b.setDisabled(off);
            b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.word(b.getStage(), k, name, () -> {
                        com.rndmodgames.futtoboru.engine.morale.Words.speak(save, mine, man, k,
                                com.rndmodgames.futtoboru.engine.morale.Words.DEFAULT_MATCHES, save.getGameDate());
                        updateDynamicComponents(man);
                    });
                }
            });
            buttons.add(b);
        }
        infoTable.add(Cards.dim(LanguageModLoader.getValue("word_title"))).left().width(UiTheme.size("col.label"));
        infoTable.add(buttons).left();
        infoTable.row();
        String reason = why != null ? why : null;
        if (reason != null) {
            VisLabel whyLabel = new WrapLabel(LanguageModLoader.getValue(reason));
            whyLabel.setWrap(true);
            whyLabel.setColor(UiTheme.color("state.negative"));
            infoTable.add(whyLabel).left().colspan(2).width(UiTheme.size("col.wide"));
            infoTable.row();
        }
        for (com.rndmodgames.futtoboru.data.WordPromise p
                : com.rndmodgames.futtoboru.engine.morale.Words.minuteBook(save, mine)) {
            if (man.getId().equals(p.getPlayerId())) {
                infoTable.add(Cards.dim(LanguageModLoader.getValue("word_minute_book"))).left()
                        .width(UiTheme.size("col.label"));
                infoTable.add(new WrapLabel(LanguageModLoader.format("word_minute_line", p.getMatches(),
                        dateFormatter.format(p.getGivenOn()),
                        LanguageModLoader.getValue(stateKey(p)))))
                        .left();
                infoTable.row();
            }
        }
    }

    private static String stateKey(com.rndmodgames.futtoboru.data.WordPromise p) {
        if (com.rndmodgames.futtoboru.data.WordPromise.KEPT.equals(p.getState())) {
            return "word_state_KEPT";
        }
        if (com.rndmodgames.futtoboru.data.WordPromise.BROKEN.equals(p.getState())) {
            return "word_state_BROKEN";
        }
        if (com.rndmodgames.futtoboru.data.WordPromise.VOID.equals(p.getState())) {
            return "word_state_VOID";
        }
        return "word_state_OPEN";
    }

    /**
     * SQD-01: "Release him" on one of the player's own men, in any month: the cost and the balance after are shown
     * first (SpendConfirm); nothing changes until the answer is yes. Off with the reason when the club cannot pay or
     * would go under eleven men.
     */
    private void addReleaseButton(VisTable contractTable, com.rndmodgames.futtoboru.data.PlayerContract contract) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, squadOf(currentPlayer))) {
            return;
        }
        final Player man = currentPlayer;
        int pence = com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease.payUpPence(mine, contract,
                save.getGameDate().toLocalDate());
        String why = com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease.whyNot(mine, man);
        VisTextButton release = new VisTextButton(LanguageModLoader.getValue("release_button"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(release, "tip_ux_release");
        String reason = why != null ? LanguageModLoader.getValue(why)
                : com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.whyNot(mine,
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.enginePence(mine, pence)); // ECO-11
        release.setDisabled(reason != null);
        release.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (release.isDisabled()) {
                    return;
                }
                com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.releaseMidSeason(release.getStage(), mine,
                        man.getPerson().getName() + " " + man.getPerson().getLastname(),
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.enginePence(mine, pence), () -> {
                            com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease.release(save, mine, man,
                                    save.getGameDate(), true);
                            // HL-B3b: he is no longer ours (no contract to look up): the squad, not his page again
                            if (menuManager != null) {
                                menuManager.openMenuEntry(com.rndmodgames.futtoboru.menu.GameScreenId.MAIN_SQUAD);
                            } else {
                                updateDynamicComponents(man);
                            }
                        });
            }
        });
        contractTable.add(release).left().colspan(2);
        contractTable.row();
        if (reason != null) {
            VisLabel whyLabel = new WrapLabel(reason);
            whyLabel.setWrap(true);
            whyLabel.setColor(UiTheme.color("state.negative"));
            contractTable.add(whyLabel).left().colspan(2).width(UiTheme.size("col.wide"));
            contractTable.row();
        }
    }

    /**
     * SQD-02: "Better terms" on one of the player's own professionals, in any month: the new weekly wage is on the
     * button, the question says what changes, and the committee votes first when the wage is over its band or the
     * club's means. Nothing changes until the answer is yes.
     */
    private void addBetterTermsButton(VisTable contractTable, com.rndmodgames.futtoboru.data.PlayerContract contract) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, squadOf(currentPlayer))) {
            return;
        }
        final Player man = currentPlayer;
        final int oldPence = com.rndmodgames.futtoboru.data.ContractBand.shillings(contract.getWeeklyWage()) * 12;
        final int newPence = com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.proposedPence(contract);
        String why = com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.whyNot(save, mine, man,
                save.getGameDate().toLocalDate()); // RULE-WAGE: also the League's maximum wage
        VisTextButton terms = new VisTextButton(LanguageModLoader.format("terms_button",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(
                        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(newPence))));
        terms.setDisabled(why != null);
        terms.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (terms.isDisabled()) {
                    return;
                }
                com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.betterTerms(terms.getStage(),
                        man.getPerson().getName() + " " + man.getPerson().getLastname(), oldPence, newPence, () -> {
                            String result = com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.raise(save, mine,
                                    man, newPence, save.getGameDate());
                            com.rndmodgames.futtoboru.ui.UiDialogs.info(terms.getStage(),
                                    LanguageModLoader.getValue("terms_title"),
                                    com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.answer(result, newPence));
                            updateDynamicComponents(man);
                        });
            }
        });
        contractTable.add(terms).left().colspan(2);
        contractTable.row();
        if (why != null) {
            VisLabel whyLabel = new WrapLabel(LanguageModLoader.getValue(why));
            whyLabel.setWrap(true);
            whyLabel.setColor(UiTheme.color("state.negative"));
            contractTable.add(whyLabel).left().colspan(2).width(UiTheme.size("col.wide"));
            contractTable.row();
        }
    }

    /**
     * AMATEUR-PRO: on one of the player's own amateurs, "Offer professional terms" and "Offer semi-professional terms":
     * the wage is on the button, the question names the terms and his likely answer, the committee votes first when
     * the wage is over its band or means; the FA registers him if he accepts.
     */
    private void addTurnProfessionalButtons(VisTable contractTable,
            com.rndmodgames.futtoboru.data.PlayerContract contract) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || !contract.isAmateur()
                || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, squadOf(currentPlayer))) {
            return;
        }
        final Player man = currentPlayer;
        final java.time.LocalDate day = save.getGameDate().toLocalDate();
        String why = com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.whyNot(save, mine, man, day);
        VisTable row = new VisTable(true);
        for (String kind : new String[] { com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.PROFESSIONAL,
                com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.SEMI_PROFESSIONAL }) {
            final com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.Terms terms =
                    com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.draft(save, mine, man, kind, day);
            final boolean semi = terms.semi();
            VisTextButton b = new VisTextButton(LanguageModLoader.format(
                    semi ? "turnpro_button_semi" : "turnpro_button_pro",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(terms.weekly())));
            b.setDisabled(why != null || terms.weekly().signum() <= 0);
            b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.Forecast f =
                            com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.forecast(save, mine, man, kind, day);
                    String likely = LanguageModLoader.getValue(f.chance() >= 0.75 ? "signing_likely_accept"
                            : f.chance() >= 0.4 ? "signing_likely_more" : "signing_likely_refuse");
                    com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.turnProfessional(b.getStage(),
                            man.getPerson().getName() + " " + man.getPerson().getLastname(),
                            com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.terms(terms), likely, () -> {
                                com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.Result r =
                                        com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.offer(save, mine,
                                                man, terms, save.getGameDate(), futtoboru.random());
                                com.badlogic.gdx.scenes.scene2d.Stage stage = b.getStage();
                                updateDynamicComponents(man); // the page first: it rebuilds, and would close the answer
                                com.rndmodgames.futtoboru.ui.UiDialogs.info(stage,
                                        LanguageModLoader.getValue("turnpro_title"),
                                        com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.answer(r, terms));
                            });
                }
            });
            row.add(b);
        }
        contractTable.add(row).left().colspan(2);
        contractTable.row();
        if (why != null) {
            VisLabel whyLabel = new WrapLabel(LanguageModLoader.getValue(why));
            whyLabel.setWrap(true);
            whyLabel.setColor(UiTheme.color("state.negative"));
            contractTable.add(whyLabel).left().colspan(2).width(UiTheme.size("col.wide"));
            contractTable.row();
        }
    }

    /** CMP-UI-01: "Compare with..." on his page; the dialog offers the last man viewed first */
    private VisTextButton compareButton(Player man) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("compare_with_button"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, "tip_ux_compare_with");
        b.setName("player_compare_with");
        b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                com.rndmodgames.futtoboru.tables.recruitment.CompareDialog.open(b.getStage(), futtoboru, man,
                        menuManager != null ? menuManager.lastViewedBesides(man) : null);
            }
        });
        return b;
    }

    /**
     * SQD-03: "Open to offers" on one of the player's own men: the circular the other clubs read. The question says
     * what changes; nothing changes until the answer is yes. The button toggles (list him / take him off the list).
     */
    private void addOpenToOffersButton(VisTable contractTable) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club mine = save != null ? save.getCurrentClub() : null;
        if (mine == null || !com.rndmodgames.futtoboru.engine.recruitment.Shortlists.isHuman(save, squadOf(currentPlayer))) {
            return;
        }
        final Player man = currentPlayer;
        final boolean listed = com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers.isOpen(mine, man);
        VisTextButton open = new VisTextButton(listed ? LanguageModLoader.getValue("opento_button_off")
                : LanguageModLoader.getValue("opento_button_on"));
        open.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.openToOffers(open.getStage(),
                        man.getPerson().getName() + " " + man.getPerson().getLastname(), !listed, () -> {
                            com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers.set(mine, man, !listed);
                            updateDynamicComponents(man);
                        });
            }
        });
        contractTable.add(open).left().colspan(2);
        contractTable.row();
        if (listed) {
            VisLabel state = new WrapLabel(LanguageModLoader.getValue("opento_state"));
            state.setWrap(true);
            contractTable.add(state).left().colspan(2).width(UiTheme.size("col.wide"));
            contractTable.row();
        }
    }

    /**
     * Build modifiers and bonuses section (v2.0 - 3d6 system)
     * Shows nationality modifiers, region modifiers, and profession bonuses
     */
    private void buildModifiersSection() {
        VisTable modifiersTable = new VisTable(true);
        
        modifiersTable.row();
        modifiersTable.add(Cards.titleLabelKey("player_modifiers_title")).colspan(2).left().padBottom(UiTheme.space("xs"));
        modifiersTable.row();
        
        // Get nationality modifier
        NationalityModifier natMod = null;
        if (currentPlayer.getPerson().getCountry() != null && 
            currentPlayer.getPerson().getCountry().getId() != null) {
            Long countryId = currentPlayer.getPerson().getCountry().getId();
            natMod = futtoboru.getSession().database().getNationalityModifier(countryId);
        }
        
        // Get region modifier
        RegionModifier regMod = null;
        if (currentPlayer.getPerson().getState() != null && 
            currentPlayer.getPerson().getState().getName() != null &&
            currentPlayer.getPerson().getCountry() != null && 
            currentPlayer.getPerson().getCountry().getId() != null) {
            String stateName = currentPlayer.getPerson().getState().getName();
            Long countryId = currentPlayer.getPerson().getCountry().getId();
            regMod = futtoboru.getSession().database().getRegionModifier(stateName, countryId);
        }
        
        // Nationality Modifiers
        if (natMod != null) {
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.format("player_nationality_modifiers", natMod.getCountryName()))).colspan(2).left().padTop(UiTheme.space("xs"));
            modifiersTable.row();
            
            addModifierRow(modifiersTable, "Strength", natMod.getStrengthModifier());
            addModifierRow(modifiersTable, "Endurance", natMod.getEnduranceModifier());
            addModifierRow(modifiersTable, "Stamina", natMod.getStaminaModifier());
            addModifierRow(modifiersTable, "Speed", natMod.getSpeedModifier());
            addModifierRow(modifiersTable, "Acceleration", natMod.getAccelerationModifier());
            addModifierRow(modifiersTable, "Jumping", natMod.getJumpingModifier());
            addModifierRow(modifiersTable, "Dexterity", natMod.getDexterityModifier());
            addModifierRow(modifiersTable, "Concentration", natMod.getConcentrationModifier());
            addModifierRow(modifiersTable, "Courage", natMod.getCourageModifier());
            addModifierRow(modifiersTable, "Determination", natMod.getDeterminationModifier());
            addModifierRow(modifiersTable, "Leadership", natMod.getLeadershipModifier());
            addModifierRow(modifiersTable, "Perception", natMod.getPerceptionModifier());
            addModifierRow(modifiersTable, "Positioning", natMod.getPositioningModifier());
            addModifierRow(modifiersTable, "Teamwork", natMod.getTeamworkModifier());
        } else {
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.getValue("player_nationality_modifiers_none"))).colspan(2).left().padTop(UiTheme.space("xs"));
        }
        
        modifiersTable.row();
        modifiersTable.addSeparator().colspan(2).pad(UiTheme.space("xs"));
        
        // Region Modifiers
        if (regMod != null) {
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.format("player_region_modifiers", regMod.getRegionName()))).colspan(2).left().padTop(UiTheme.space("xs"));
            modifiersTable.row();
            
            addModifierRow(modifiersTable, "Strength", regMod.getStrengthModifier());
            addModifierRow(modifiersTable, "Endurance", regMod.getEnduranceModifier());
            addModifierRow(modifiersTable, "Stamina", regMod.getStaminaModifier());
            addModifierRow(modifiersTable, "Speed", regMod.getSpeedModifier());
            addModifierRow(modifiersTable, "Acceleration", regMod.getAccelerationModifier());
            addModifierRow(modifiersTable, "Jumping", regMod.getJumpingModifier());
            addModifierRow(modifiersTable, "Dexterity", regMod.getDexterityModifier());
            addModifierRow(modifiersTable, "Concentration", regMod.getConcentrationModifier());
            addModifierRow(modifiersTable, "Courage", regMod.getCourageModifier());
            addModifierRow(modifiersTable, "Determination", regMod.getDeterminationModifier());
            addModifierRow(modifiersTable, "Leadership", regMod.getLeadershipModifier());
            addModifierRow(modifiersTable, "Perception", regMod.getPerceptionModifier());
            addModifierRow(modifiersTable, "Positioning", regMod.getPositioningModifier());
            addModifierRow(modifiersTable, "Teamwork", regMod.getTeamworkModifier());
        } else {
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.getValue("player_region_modifiers_none"))).colspan(2).left().padTop(UiTheme.space("xs"));
        }
        
        modifiersTable.row();
        modifiersTable.addSeparator().colspan(2).pad(UiTheme.space("xs"));
        
        // Profession Bonuses (only for amateur/semi-pro)
        if (currentPlayer.getPlayerProfession() != null) {
            PlayerProfession profession = currentPlayer.getPlayerProfession();
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.format("player_profession_bonuses", profession.getName()))).colspan(2).left().padTop(UiTheme.space("xs"));
            modifiersTable.row();
            
            addModifierRow(modifiersTable, "Strength", profession.getStrengthBonus());
            addModifierRow(modifiersTable, "Endurance", profession.getEnduranceBonus());
            addModifierRow(modifiersTable, "Stamina", profession.getStaminaBonus());
            addModifierRow(modifiersTable, "Speed", profession.getSpeedBonus());
            addModifierRow(modifiersTable, "Acceleration", profession.getAccelerationBonus());
            addModifierRow(modifiersTable, "Jumping", profession.getJumpingBonus());
            addModifierRow(modifiersTable, "Dexterity", profession.getDexterityBonus());
            addModifierRow(modifiersTable, "Concentration", profession.getConcentrationBonus());
            addModifierRow(modifiersTable, "Courage", profession.getCourageBonus());
            addModifierRow(modifiersTable, "Determination", profession.getDeterminationBonus());
            addModifierRow(modifiersTable, "Leadership", profession.getLeadershipBonus());
            addModifierRow(modifiersTable, "Perception", profession.getPerceptionBonus());
            addModifierRow(modifiersTable, "Positioning", profession.getPositioningBonus());
            addModifierRow(modifiersTable, "Teamwork", profession.getTeamworkBonus());
        } else {
            modifiersTable.row();
            modifiersTable.add(new WrapLabel(LanguageModLoader.getValue("player_profession_bonuses_none"))).colspan(2).left().padTop(UiTheme.space("xs"));
        }
        
        place(modifiersTable);
    }
    
    /**
     * The on-screen label of an attribute: {@code attributeName} is the English id the change calculator uses
     * ("Long Shots"), the text comes from the bundle key {@code attr_long_shots}.
     */
    private static String attributeLabel(String attributeName) {
        String key = "attr_" + attributeName.toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace('-', '_');
        return LanguageModLoader.format("label_with_colon", LanguageModLoader.getValue(key));
    }

    /**
     * Add a modifier row (only shows if modifier is non-zero)
     */
    private void addModifierRow(VisTable table, String attributeName, Integer modifier) {
        if (modifier == null || modifier == 0) {
            return; // Skip zero modifiers
        }
        
        table.row();
        table.add(new WrapLabel(attributeLabel(attributeName))).left().width(UiTheme.size("col.label"));
        
        String modifierText = modifier > 0 ? "+" + modifier : String.valueOf(modifier);
        VisLabel modifierLabel = new WrapLabel(modifierText);
        
        // Color coding: green for positive, red for negative
        if (modifier > 0) {
            modifierLabel.setColor(UiTheme.color("modifier.up")); // Green
        } else {
            modifierLabel.setColor(UiTheme.color("modifier.down")); // Red
        }
        
        table.add(modifierLabel).left();
    }
    
    /**
     * Build physical attributes section
     */
    private void buildPhysicalAttributesSection() {
        physicalAttributesTable.clear();
        
        physicalAttributesTable.row();
        physicalAttributesTable.add(Cards.titleLabelKey("player_physical_attributes")).colspan(4).left().padBottom(UiTheme.space("xs"));
        physicalAttributesTable.row();
        
        addAttributeRow(physicalAttributesTable, "Acceleration", currentPlayer.getAcceleration());
        addAttributeRow(physicalAttributesTable, "Speed", currentPlayer.getSpeed());
        addAttributeRow(physicalAttributesTable, "Stamina", currentPlayer.getStamina());
        addAttributeRow(physicalAttributesTable, "Strength", currentPlayer.getStrength());
        addAttributeRow(physicalAttributesTable, "Endurance", currentPlayer.getEndurance());
        addAttributeRow(physicalAttributesTable, "Jumping", currentPlayer.getJumping());
        addAttributeRow(physicalAttributesTable, "Dexterity", currentPlayer.getDexterity());
        
        place(physicalAttributesTable);
    }
    
    /**
     * Build mental attributes section
     */
    private void buildMentalAttributesSection() {
        mentalAttributesTable.clear();
        
        mentalAttributesTable.row();
        mentalAttributesTable.add(Cards.titleLabelKey("player_mental_attributes")).colspan(4).left().padBottom(UiTheme.space("xs"));
        mentalAttributesTable.row();
        
        addAttributeRow(mentalAttributesTable, "Concentration", currentPlayer.getConcentration());
        addAttributeRow(mentalAttributesTable, "Courage", currentPlayer.getCourage());
        addAttributeRow(mentalAttributesTable, "Determination", currentPlayer.getDetermination());
        addAttributeRow(mentalAttributesTable, "Leadership", currentPlayer.getLeadership());
        addAttributeRow(mentalAttributesTable, "Perception", currentPlayer.getPerception());
        addAttributeRow(mentalAttributesTable, "Positioning", currentPlayer.getPositioning());
        addAttributeRow(mentalAttributesTable, "Teamwork", currentPlayer.getTeamwork());
        // FUT-03 IQ-04: Football sense, the last mental row ("attr_football_iq")
        addAttributeRow(mentalAttributesTable, "Football IQ", currentPlayer.getFootballIq());
        
        place(mentalAttributesTable);
    }
    
    /**
     * Build technical attributes section
     */
    private void buildTechnicalAttributesSection() {
        technicalAttributesTable.clear();
        
        technicalAttributesTable.row();
        technicalAttributesTable.add(Cards.titleLabelKey("player_technical_attributes")).colspan(4).left().padBottom(UiTheme.space("xs"));
        technicalAttributesTable.row();
        
        addAttributeRow(technicalAttributesTable, "Dribbling", currentPlayer.getDribbling());
        addAttributeRow(technicalAttributesTable, "Passing", currentPlayer.getPassing());
        addAttributeRow(technicalAttributesTable, "Kicking", currentPlayer.getKicking());
        addAttributeRow(technicalAttributesTable, "Long Shots", currentPlayer.getLongShots());
        addAttributeRow(technicalAttributesTable, "Trick Shots", currentPlayer.getTrickShots());
        addAttributeRow(technicalAttributesTable, "Heading", currentPlayer.getHeading());
        addAttributeRow(technicalAttributesTable, "One-Twos", currentPlayer.getOneTwos());
        addAttributeRow(technicalAttributesTable, "Free Kicks", currentPlayer.getFreeKicks());
        addAttributeRow(technicalAttributesTable, "Corner Kicks", currentPlayer.getCornerKicks());
        addAttributeRow(technicalAttributesTable, "Penalty Kicks", currentPlayer.getPenaltyKicks());
        addAttributeRow(technicalAttributesTable, "Throw-Ins", currentPlayer.getThrowIns());
        addAttributeRow(technicalAttributesTable, "Marking", currentPlayer.getMarking());
        addAttributeRow(technicalAttributesTable, "Tackling", currentPlayer.getTackling());
        
        place(technicalAttributesTable);
    }
    
    /**
     * Build goalkeeper attributes section
     */
    private void buildGoalkeeperAttributesSection() {
        goalkeeperAttributesTable.clear();
        
        goalkeeperAttributesTable.row();
        goalkeeperAttributesTable.add(Cards.titleLabelKey("player_goalkeeper_attributes")).colspan(4).left().padBottom(UiTheme.space("xs"));
        goalkeeperAttributesTable.row();
        
        addAttributeRow(goalkeeperAttributesTable, "Shot Stopping", currentPlayer.getShotStopping());
        addAttributeRow(goalkeeperAttributesTable, "Area Control", currentPlayer.getAreaControl());
        addAttributeRow(goalkeeperAttributesTable, "Punching", currentPlayer.getPunching());
        addAttributeRow(goalkeeperAttributesTable, "Hand to Hand", currentPlayer.getHandToHand());
        addAttributeRow(goalkeeperAttributesTable, "Rushing Out", currentPlayer.getRushingOut());
        addAttributeRow(goalkeeperAttributesTable, "Area Positioning", currentPlayer.getAreaPositioning());
        
        place(goalkeeperAttributesTable);
    }
    
    /**
     * Add an attribute row with change tracking
     */
    /** @param attributeKey the attribute's id for the change tracking; the label comes from its attr_* key */
    private void addAttributeRow(VisTable table, String attributeKey, Float currentValue) {
        table.row();

        // Attribute name
        // RES-03b: from 1600 design px the attribute names get the wide column, so four cards across use the page
        table.add(Cards.dim(attributeLabel(attributeKey))).left()
                .width(UiTheme.size(com.rndmodgames.futtoboru.ui.UiScale.isWide() ? "col.wide" : "col.label"));
        
        // STARS-01 (D46): our own man is fully known (R-04): his band word and exact stars; the figure only with
        // "Show figures" on (the bar of F-17 drew the hidden number, so it went)
        boolean figures = com.rndmodgames.futtoboru.system.GameOptions.showFigures();
        if (currentValue == null) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("perceive_no_opinion"));
            none.setColor(UiTheme.color("text.muted"));
            table.add(none).left().width(UiTheme.size("col.value")).padRight(UiTheme.space("xs"));
            table.add(new WrapLabel("")).left();
        } else {
            com.rndmodgames.futtoboru.engine.recruitment.Perception.Range known =
                    com.rndmodgames.futtoboru.engine.recruitment.Perception.exact(currentValue);
            String word = LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.recruitment.Perception.bandKey(known));
            VisLabel wordLabel = new WrapLabel(figures
                    ? LanguageModLoader.format("stars_word_figure", word, GameFormat.integer(Math.round(currentValue)))
                    : word);
            table.add(wordLabel).left().width(UiTheme.size("col.value")).padRight(UiTheme.space("xs"));
            table.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.exact(currentValue))).left()
                    .padRight(UiTheme.space("xs"));
        }

        // Change indicator (30-day tracking); U-20: small, coloured, nothing when it did not move; STARS-01: the
        // sign only unless "Show figures" is on
        String shown = Cards.changeShown(formatAttributeChange(attributeKey, currentValue), figures);
        VisLabel changeLabel = Cards.changeLabel(Cards.footballIqChange(attributeKey, shown));
        table.add(changeLabel).left().width(UiTheme.size("col.mid"));
    }
    
    /**
     * Format attribute change for display using 30-day tracking
     */
    private String formatAttributeChange(String attributeName, Float currentValue) {
        if (currentValue == null || changeCalculator == null || currentPlayer == null) {
            return "[=]"; // Show stable if no data
        }
        
        // Calculate change over default period (30 days)
        AttributeChangeCalculator.AttributeChangeResult result = 
            changeCalculator.calculateAttributeChange(currentPlayer, attributeName);
        
        if (result == null) {
            return "[=]"; // Show stable if calculation failed
        }
        
        // If no historical data, show stable (not empty)
        if (result.getDisplayText().equals("No historical data") || result.getDisplayText().isEmpty()) {
            return "[=]";
        }
        
        return result.getDisplayText();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** G-10: fan-love badge, known-as name, nicknames and bio from the history data (rows that have data only). */
    private void addHistoryRows(com.rndmodgames.futtoboru.data.Club club) {
        com.rndmodgames.futtoboru.data.Person person = currentPlayer.getPerson();
        if (person.getDataId() == null) {
            return;
        }
        com.rndmodgames.futtoboru.history.HistoryFacts facts = new com.rndmodgames.futtoboru.history.HistoryFacts(
                futtoboru.getSession().database().getGameData(),
                com.rndmodgames.futtoboru.history.HistoryFacts.dataLanguage(LanguageModLoader.getCurrentLanguage().getId()));
        com.rndmodgames.futtoboru.history.HistoryFacts.PersonHistory h =
                facts.person(person.getDataId(), club == null ? null : club.getDataId());
        // G-10: the tier the club's fans give him now (the runtime meter; the data's tier until his first match)
        h = h.withTier(com.rndmodgames.futtoboru.engine.fans.FanMeter.tierOf(currentPlayer, club));
        infoTable.row();
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_fan_tier"))).left().width(UiTheme.size("col.label"));
        VisLabel badge = new WrapLabel(LanguageModLoader.getValue(com.rndmodgames.futtoboru.history.HistoryFacts.tierKey(h.tier)));
        badge.setColor(UiTheme.color(fanTierColor(h.tier)));
        infoTable.add(fanVerdict(badge, h.tier)).left();
        // G-10: the fans' meter towards the next tier (the tier itself has hysteresis, FanMeter)
        infoTable.row();
        infoTable.add(Cards.dim(LanguageModLoader.getValue("player_fan_meter"))).left().width(UiTheme.size("col.label"));
        int toNext = com.rndmodgames.futtoboru.engine.fans.FanMeter.percentToNext(currentPlayer, club);
        // STARS-03 (D46): the meter in words and stars ("halfway to Favourite"), the % only with "Show figures"
        String meterWord = LanguageModLoader.format(PlayerDetailData.fanMeterKey(toNext),
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.history.HistoryFacts.tierKey(h.tier + 1)));
        infoTable.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(meterWord,
                PlayerDetailData.fanMeterStars(toNext), toNext < 0 ? null
                        : LanguageModLoader.format("player_fan_meter_figure", toNext), false)).left();
        if (h.knownAs != null) {
            infoTable.row();
            infoTable.add(Cards.dim(LanguageModLoader.getValue("player_known_as"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(h.knownAs)).left();
        }
        if (!h.nicknames.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (com.rndmodgames.futtoboru.system.data.HistoryName n : h.nicknames) {
                names.append(names.length() == 0 ? "" : ", ").append(n.getName());
            }
            infoTable.row();
            infoTable.add(Cards.dim(LanguageModLoader.getValue("player_nicknames"))).left().width(UiTheme.size("col.label"));
            infoTable.add(new WrapLabel(names.toString())).left();
        }
        if (h.bio != null && !h.bio.isEmpty()) {
            infoTable.row();
            infoTable.add(new WrapLabel(LanguageModLoader.getValue("player_bio"))).left().top().width(UiTheme.size("col.label"));
            VisLabel bio = new WrapLabel(h.bio);
            bio.setWrap(true);
            infoTable.add(bio).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
        }
    }

    /** STARS-02 (D46): the fan-love word (its tier colour) and the crowd's stars beside it */
    private static VisTable fanVerdict(VisLabel word, int tier) {
        VisTable t = new VisTable();
        t.add(word).left().padRight(UiTheme.space("xs"));
        t.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(
                com.rndmodgames.futtoboru.tables.squad.PlayersListTable.fanStars(tier))).left();
        return t;
    }

    /** The theme colour token of a fan-love tier badge (0 unknown, muted, up to 5 legend, gold). */
    public static String fanTierColor(int tier) {
        switch (tier) {
        case 0: return "text.muted";
        case 1: return "text.secondary";
        case 2: return "text.primary";
        case 3: return "accent";
        case 4: return "state.warning";
        default: return "state.winner";
        }
    }

    /** F-17: portrait, name, age, position, club with its kit swatch, contract status and the fans' tier. */
    private void buildHeaderSection(boolean own) {
        VisTable header = new VisTable(true);
        com.rndmodgames.futtoboru.data.Person person = currentPlayer.getPerson();
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = squadOf(currentPlayer);
        String clubDataId = club == null ? null : club.getDataId();
        int scale = (int) UiTheme.size("portrait.detail.scale");
        java.time.LocalDate today = save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        // DESK-ART: the same look as his sprite on the pitch (one look source)
        header.add(com.rndmodgames.futtoboru.ui.gfx.PortraitArt.image(currentPlayer, clubDataId, today, scale))
                .size(com.rndmodgames.futtoboru.ui.gfx.PortraitArt.W * scale,
                        com.rndmodgames.futtoboru.ui.gfx.PortraitArt.H * scale).top().padRight(UiTheme.space("md"));

        VisTable text = new VisTable(true);
        VisLabel name = new WrapLabel(person.getName() + " " + person.getLastname());
        name.setFontScale(UiTheme.fontScale("title"));
        name.setColor(UiTheme.color("text.heading"));
        text.add(com.rndmodgames.futtoboru.ui.FillerMark.beside(name, futtoboru.getSession().database().getGameData(),
                person)).left(); // FILLER-MARK: a made-up man's mark beside the name
        text.row();
        com.rndmodgames.futtoboru.system.data.GameData recordData = futtoboru.getSession().database() == null ? null
                : futtoboru.getSession().database().getGameData();
        if (com.rndmodgames.futtoboru.ui.RecordMarks.generatedMan(person,
                p -> com.rndmodgames.futtoboru.system.data.Provenance.madeUp(recordData, p.getDataId()),
                com.rndmodgames.futtoboru.ui.RecordMarks.enabled())) { // QM-01: a quiet "generated" line
            text.add(com.rndmodgames.futtoboru.ui.RecordMarks.generated()).left();
            text.row();
        }
        String age = PersonDisplay.ageText(person, save.getGameDate());
        String position = placeName(currentPlayer); // POS-a
        text.add(new WrapLabel(LanguageModLoader.format("player_age_years", age) + "  /  " + position)).left();
        text.row();
        VisTable clubLine = new VisTable(true);
        if (club != null) {
            Color c = com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable.kitColour(club,
                    save.getGameDate().toLocalDate());
            clubLine.add(new Image(VisUI.getSkin().newDrawable("white", c))).size(UiTheme.size("swatch"));
            clubLine.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club, club.getName())).left(); // UXP-03
        } else {
            clubLine.add(new WrapLabel(LanguageModLoader.getValue("not_available"))).left();
        }
        text.add(clubLine).left();
        text.row();
        text.add(new WrapLabel(contractSummary(club))).left();
        text.row();
        int tier = com.rndmodgames.futtoboru.engine.fans.FanMeter.tierOf(currentPlayer, club);
        VisLabel badge = new WrapLabel(LanguageModLoader.getValue("player_fan_tier") + " "
                + LanguageModLoader.getValue(com.rndmodgames.futtoboru.history.HistoryFacts.tierKey(tier)));
        badge.setColor(UiTheme.color(fanTierColor(tier)));
        text.add(fanVerdict(badge, tier)).left();
        text.row();
        text.add(noteLine(save, currentPlayer)).left();
        text.row();
        text.add(primaryAction(own)).left().padTop(UiTheme.space("xs")); // UXP-03
        header.add(text).left().top();
        place(header);
    }

    /** QOL-12: "Note: [..........]" up to 140 characters, saved as he types (the secretary's own book). */
    private VisTable noteLine(com.rndmodgames.futtoboru.system.SaveGame save, Player player) {
        VisTable line = new VisTable(true);
        VisLabel label = new WrapLabel(LanguageModLoader.getValue("player_note_label"));
        label.setColor(UiTheme.color("text.secondary"));
        line.add(label).left();
        com.kotcrab.vis.ui.widget.VisTextField field =
                new com.kotcrab.vis.ui.widget.VisTextField(save.getPlayerNote(player.getId()));
        field.setMaxLength(com.rndmodgames.futtoboru.system.SaveGame.NOTE_MAX);
        field.setMessageText(LanguageModLoader.getValue("player_note_hint"));
        field.setTextFieldListener((f, c) -> save.setPlayerNote(player.getId(), f.getText()));
        // SUB-06: 2.5 columns, not 3, so the header card fits a 960x540 window (it ran 5 px past the panel)
        line.add(field).left().width(UiTheme.size("col.wide") * 2.5f);
        return line;
    }

    /** The contract line: the type and pay from the club's contract, or "no contract". */
    private String contractSummary(com.rndmodgames.futtoboru.data.Club club) {
        String info = LanguageModLoader.getValue("player_no_contract");
        if (club != null) {
            com.rndmodgames.futtoboru.data.PlayerContract contract = club.getContractForPlayer(
                    currentPlayer.getId() != null ? currentPlayer.getId() : currentPlayer.getPerson().getId());
            if (contract != null) {
                info = LanguageModLoader.format("player_contract_summary",
                        LanguageModLoader.getValue(com.rndmodgames.futtoboru.data.ContractType.labelKey(contract.getContractType())),
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.terms(contract));
            }
        }
        return info;
    }

    /** F-17: apps, goals, average rating, the last ratings as bars, and the match log (a row opens the match). */
    private void buildSeasonSection() {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = squadOf(currentPlayer);
        VisTable block = new VisTable(true);
        block.add(Cards.titleLabelKey("player_season_block")).colspan(2).left().padBottom(UiTheme.space("xs"));
        block.row();
        PlayerDetailData.Season season = PlayerDetailData.season(club, currentPlayer, save.getGameDate().toLocalDate());
        // FIX-PERC-NAV (D46): another club's man is seen only through our observers, his own men are known
        PerceivedMarks view = PerceivedMarks.of(save, currentPlayer, futtoboru.random());
        java.util.List<Double> lastRatings = view.perceive(season.lastRatings);
        VisTable seasonFacts = new VisTable(true); // UXP-03: the label column carries tooltips (Cards.pair with a tip key)
        Cards.pair(seasonFacts, LanguageModLoader.getValue("player_season_apps"),
                new WrapLabel(PlayerDetailData.appsText(season.apps, season.subApps, LanguageModLoader::getValue)),
                "tip_uxp_player_season_apps"); // SUB-06
        Cards.pair(seasonFacts, LanguageModLoader.getValue("player_season_goals"),
                new WrapLabel(String.valueOf(season.goals)), "tip_uxp_player_season_goals");
        Cards.pair(seasonFacts, LanguageModLoader.getValue("player_season_rating"), markVerdict(view.perceive(season.average), view),
                "tip_uxp_player_season_rating"); // STARS-01
        block.add(seasonFacts).left().colspan(2);
        block.row();
        // STAT-01: his count this season from the matches that stored their events (none on the instant result)
        String count = PlayerDetailData.seasonCountText(club, currentPlayer, save.getGameDate().toLocalDate(),
                LanguageModLoader::getValue);
        if (count != null) {
            block.add(Cards.dim(LanguageModLoader.getValue("player_season_count"))).left().top()
                    .width(UiTheme.size("col.label"));
            VisLabel countLabel = new WrapLabel(count);
            countLabel.setName(SEASON_COUNT_NAME);
            countLabel.setWrap(true);
            block.add(countLabel).left().width(UiTheme.size("col.club") * 1.6f);
            block.row();
        }
        block.add(Cards.dim(LanguageModLoader.getValue("player_last_ratings"))).left().width(UiTheme.size("col.label"));
        VisTable spark = new VisTable();
        float maxH = UiTheme.size("spark.bar.h");
        for (double r : lastRatings) {
            // STARS-02 (D46): each bar says its mark in words and stars on hover
            Image bar = new Image(VisUI.getSkin().newDrawable("white", UiTheme.color(PlayerDetailData.ratingBandToken(r))));
            com.rndmodgames.futtoboru.ui.UiTooltips.tipText(bar, LanguageModLoader.format("stars_word_tip",
                    LanguageModLoader.getValue(PlayerDetailData.markWord(r).key()),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.starsTip(view.stars(r))));
            spark.add(bar).size(UiTheme.size("spark.bar.w"), Math.max(1f, (float) (maxH * r / 10.0))).bottom()
                    .padRight(UiTheme.space("xs"));
        }
        // STARS-02: the graph labelled in words: the word of the bars' mean and their direction
        PlayerDetailData.MarkWord sparkWord = PlayerDetailData.sparkWord(lastRatings);
        VisLabel caption = Cards.dim(sparkWord == null ? LanguageModLoader.getValue("player_spark_none")
                : LanguageModLoader.format("player_spark_caption", LanguageModLoader.getValue(sparkWord.key()),
                        LanguageModLoader.getValue(PlayerDetailData.trend(lastRatings).key())));
        spark.add(caption).bottom().left().padLeft(UiTheme.space("sm"));
        block.add(spark).left().height(maxH);
        block.row();
        java.util.List<Double> form = view.perceive(PlayerDetailData.lastMarks(club, currentPlayer));
        if (!form.isEmpty()) {
            StringBuilder words = new StringBuilder();
            for (double mark : form) {
                words.append(words.length() == 0 ? "" : ", ").append(PlayerDetailData.markText(mark,
                        com.rndmodgames.futtoboru.system.GameOptions.showFigures(), LanguageModLoader::getValue));
            }
            block.add(Cards.dim(LanguageModLoader.getValue("player_form_title"))).left().width(UiTheme.size("col.label"));
            VisLabel formLabel = new WrapLabel(words + ". " + LanguageModLoader.getValue(PlayerDetailData.trend(form).key()));
            formLabel.setWrap(true);
            block.add(formLabel).left().width(UiTheme.size("col.wide") * 2);
            block.row();
        }

        block.add(Cards.titleLabelKey("player_match_log")).colspan(2).left()
                .padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
        java.util.List<PlayerDetailData.LogRow> rows = PlayerDetailData.log(club, currentPlayer,
                id -> { com.rndmodgames.futtoboru.data.Club c = save.getClubById(id); return c == null ? "?" : c.getName(); },
                id -> competitionName(save, id), LOG_ROWS);
        if (rows.isEmpty()) {
            block.row();
            block.add(new WrapLabel(LanguageModLoader.getValue("player_match_log_empty"))).colspan(2).left();
        }
        VisTable log = new VisTable(true);
        for (PlayerDetailData.LogRow row : rows) {
            log.row();
            log.add(new WrapLabel(row.date.format(dateFormatter))).left().width(UiTheme.size("col.number"));
            log.add(matchLink(row.opponent, row.match)).left().width(UiTheme.size("col.club"));
            // FIX-PLAYERPAGE-960: the competition column is the one that gives (it wraps), so the log is 80 px narrower
            WrapLabel competition = new WrapLabel(row.competition == null ? "" : row.competition);
            competition.setWrap(true);
            log.add(competition).left().width(UiTheme.size("col.long"));
            VisLabel result = new WrapLabel(row.result);
            result.setColor(UiTheme.color(row.outcome > 0 ? "state.positive" : row.outcome < 0 ? "state.negative" : "text.secondary"));
            log.add(result).left().width(UiTheme.size("col.score"));
            // STARS-01 (D46): his mark as stars, its word on hover (a figure only with "Show figures" on)
            if (row.rating > 0) {
                log.add(markStarsCell(view.perceive(row.rating), view)).left();
            } else {
                log.add(new WrapLabel("")).left();
            }
            log.add(new WrapLabel(row.goals > 0 ? String.valueOf(row.goals) : "")).left().width(UiTheme.size("col.short"));
        }
        block.row();
        block.add(log).colspan(2).left();
        place(block);
    }

    private static final int LOG_ROWS = 15;

    /**
     * HIST-01: the career table: a row per season and club (apps, goals, the average mark as stars through our view
     * of the man, its word on hover), the season running today live and marked "now". Any man's page.
     */
    private void buildCareerSection() {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru.getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = squadOf(currentPlayer);
        VisTable block = new VisTable(true);
        block.add(Cards.titleLabelKey("player_career_title")).colspan(5).left()
                .padBottom(UiTheme.space("xs"));
        java.util.List<PlayerDetailData.CareerRow> rows = PlayerDetailData.career(save.getAllClubs(), currentPlayer,
                club, save.getGameDate().toLocalDate(),
                id -> { com.rndmodgames.futtoboru.data.Club c = save.getClubById(id); return c == null ? "?" : c.getName(); });
        if (rows.isEmpty()) {
            block.row();
            block.add(new WrapLabel(LanguageModLoader.getValue("player_career_empty"))).colspan(5).left();
            place(block);
            return;
        }
        block.row();
        // RES-03b: from 1600 design px the career table takes wider columns (the page's right half is used)
        boolean wideCareer = com.rndmodgames.futtoboru.ui.UiScale.isWide();
        float cSeason = UiTheme.size(wideCareer ? "col.long" : "col.number");
        float cClub = UiTheme.size(wideCareer ? "col.xwide" : "col.club");
        float cShort = UiTheme.size(wideCareer ? "col.mid" : "col.short");
        block.add(Cards.dim(LanguageModLoader.getValue("player_career_season"))).left().width(cSeason);
        block.add(Cards.dim(LanguageModLoader.getValue("player_career_club"))).left().width(cClub);
        block.add(Cards.dim(LanguageModLoader.getValue("player_career_apps"))).left().width(cShort);
        block.add(Cards.dim(LanguageModLoader.getValue("player_career_goals"))).left().width(cShort);
        block.add(Cards.dim(LanguageModLoader.getValue("player_career_mark"))).left();
        PerceivedMarks view = PerceivedMarks.of(save, currentPlayer, futtoboru.random());
        for (PlayerDetailData.CareerRow row : rows) {
            block.row();
            VisLabel season = new WrapLabel(row.current
                    ? LanguageModLoader.format("player_career_now", row.seasonName()) : row.seasonName());
            if (row.current) {
                season.setColor(UiTheme.color("accent"));
            }
            block.add(season).left().width(cSeason);
            com.rndmodgames.futtoboru.data.Club rowClub = row.clubId == null ? null : save.getClubById(row.clubId);
            block.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, rowClub, row.club)).left()
                    .width(cClub); // UXP-03: his clubs are links
            block.add(new WrapLabel(PlayerDetailData.appsShort(row.apps, row.subApps, LanguageModLoader::getValue))).left().width(cShort); // SUB-06
            block.add(new WrapLabel(String.valueOf(row.goals))).left().width(cShort);
            double average = view.perceive(row.average);
            if (average > 0) {
                // D46: the word of his average mark with stars as sure as our view of him
                VisTable mark = new VisTable();
                mark.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.starsWithWord(
                        LanguageModLoader.getValue(PlayerDetailData.markWord(average).key()),
                        view.stars(average))).left();
                mark.add(new WrapLabel(LanguageModLoader.getValue(PlayerDetailData.markWord(average).key()))).left()
                        .padLeft(UiTheme.space("xs"));
                if (com.rndmodgames.futtoboru.system.GameOptions.showFigures()) {
                    mark.add(new WrapLabel(GameFormat.decimal(average, 1))).left().padLeft(UiTheme.space("xs"));
                }
                block.add(mark).left();
            } else {
                block.add(Cards.dim(LanguageModLoader.getValue("player_season_rating_none"))).left();
            }
        }
        place(block);
    }

    /**
     * STARS-01 (D46): a mark (a season's average or one match's) as its word and stars, the figure only with "Show
     * figures" on; "not rated yet" when there is none.
     */
    public static com.badlogic.gdx.scenes.scene2d.Actor markVerdict(double mark) {
        return markVerdict(mark, PerceivedMarks.known());
    }

    /** FIX-PERC-NAV: {@code mark} is already perceived through {@code view}; its stars are as sure as the view */
    public static com.badlogic.gdx.scenes.scene2d.Actor markVerdict(double mark, PerceivedMarks view) {
        if (mark <= 0) {
            return new WrapLabel(LanguageModLoader.getValue("player_season_rating_none"));
        }
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(PlayerDetailData.markWord(mark).key()), starsOf(mark, view),
                GameFormat.decimal(mark, 1), false);
    }

    /** STARS-01 (D46): a mark in a dense row: the stars, the word on hover, the figure beside only with "Show figures" */
    public static com.badlogic.gdx.scenes.scene2d.Actor markStarsCell(double mark) {
        return markStarsCell(mark, PerceivedMarks.known());
    }

    private static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating starsOf(double mark,
            PerceivedMarks view) {
        return view.isKnown() ? PlayerDetailData.markStars(mark) : view.stars(mark);
    }

    /** FIX-PERC-NAV: a mark already perceived through {@code view}, as stars (and the figure with "Show figures") */
    public static com.badlogic.gdx.scenes.scene2d.Actor markStarsCell(double mark, PerceivedMarks view) {
        VisTable cell = new VisTable();
        cell.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.starsWithWord(
                LanguageModLoader.getValue(PlayerDetailData.markWord(mark).key()), starsOf(mark, view)))
                .left();
        if (com.rndmodgames.futtoboru.system.GameOptions.showFigures()) {
            cell.add(new WrapLabel(GameFormat.decimal(mark, 1))).left().padLeft(UiTheme.space("xs"));
        }
        return cell;
    }

    private static String competitionName(com.rndmodgames.futtoboru.system.SaveGame save, Long id) {
        java.util.List<com.rndmodgames.futtoboru.data.Competition> all = new java.util.ArrayList<>();
        if (save.getAllLeagues() != null) {
            all.addAll(save.getAllLeagues());
        }
        if (save.getAllCups() != null) {
            all.addAll(save.getAllCups());
        }
        for (com.rndmodgames.futtoboru.data.Competition c : all) {
            if (c != null && id.equals(c.getId())) {
                return c.getName();
            }
        }
        return null;
    }

    /** A link that opens the match result (a LinkLabel without a listener would open its text as a web address). */
    private LinkLabel matchLink(String text, com.rndmodgames.futtoboru.data.Match match) {
        LinkLabel link = new LinkLabel(text);
        link.setListener(url -> {
            if (menuManager != null) {
                menuManager.showMatchResult(match);
            }
        });
        return link;
    }

    /** POS-a: his place on the game day, read for his club's country ("Unknown" without a position). */
    private String placeName(Player player) {
        com.rndmodgames.futtoboru.system.SaveGame save = futtoboru != null ? futtoboru.getSession().getGame() : null;
        java.time.LocalDate day = save != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.Places
                .of(player, save != null ? squadOf(player) : null, day);
        return LanguageModLoader.getValue(place == null ? "position_unknown" : place.labelKey(day));
    }

    /** G-01: the club whose squad holds this very player (a person listed twice has a copy per squad). */
    private com.rndmodgames.futtoboru.data.Club squadOf(Player player) {
        if (futtoboru.getSession().getGame() == null || futtoboru.getSession().getGame().getAllClubs() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Club club : futtoboru.getSession().getGame().getAllClubs()) {
            if (club != null && club.getPlayers() != null) {
                for (Player p : club.getPlayers()) {
                    if (p == player) {
                        return club;
                    }
                }
            }
        }
        return null;
    }
}

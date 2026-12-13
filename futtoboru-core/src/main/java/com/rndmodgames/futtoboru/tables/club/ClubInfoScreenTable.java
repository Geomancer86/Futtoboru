package com.rndmodgames.futtoboru.tables.club;

import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.engine.finances.Money;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.GroundArt;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * Club Info Screen Table v1
 *
 * Displays information about the player's current club.
 *
 * @author Geomancer86
 */
public class ClubInfoScreenTable extends VisTable {
    /** actor name of the cards that tell the club's history (ground story, history panel, records): they may name past seasons */
    public static final String HISTORY_CARD = "club.history";
    /** DEPTH-TICKETS: the season-tickets fact (tests find it by name). */
    public static final String TICKETS_NAME = "club-tickets";
    /** UXP-05: the league link of the club card (tests find it by name) */
    public static final String LEAGUE_NAME = "club-info-league";
    /** UXP-20: the chairman or president, a link to his committee page */
    public static final String CHAIR_NAME = "club-info-chair";


    // keep track for easy access
    Futtoboru game;
    SaveGame currentGame;


    //
    public ClubInfoScreenTable(Game parent) {

        // automatic vis spacing
        super(true);

        //
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
    }

    /**
     * Update display with current club information. U-20 lane D: a header card (badge, name, ground picture in a thin
     * rim), the club's and the ground's facts as aligned rows in two cards side by side, then the ground's history
     * and the club's History panel as left-aligned prose at a readable width.
     */
    public void updateDynamicComponents() {

        this.clear();
        this.top().left();

        Club club = currentGame.getCurrentClub();
        if (club == null) {
            this.add(new WrapLabel(LanguageModLoader.getValue("club_none_selected"))).left().pad(UiTheme.space("lg"));
            return;
        }

        float gap = UiTheme.space("sm");
        this.add(ClubFacts.header(club, game.getGroundArt().picture(GroundArt.groundId(club.getStadium()), false,
                UiTheme.size("art.ground.panel.w"), UiTheme.size("art.ground.panel.h")),
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate()))
                .colspan(2).growX().pad(gap);
        this.row();
        // UXP-05: one obvious thing to do (fill a vacant post, else what the committee or board expects) and why
        if (menu() != null) {
            this.add(ClubActions.own(currentGame, club, menu())).colspan(2).growX().pad(gap).row();
        }

        // the club: its facts, its money, its staff (R-09: the secretary, who is the player, and the trainer)
        VisTable clubCard = Cards.card();
        Cards.sectionKey(clubCard, "club_information", 2);
        ClubFacts.clubFacts(clubCard, club,
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        if (club.getClubBalance() != null) {
            Cards.sectionKey(clubCard, "club_finances", 2);
            ClubFacts.balanceFacts(clubCard, game, currentGame, club);
        }
        if (currentGame.getGameDate() != null) { // DEPTH-TICKETS: the season tickets sold
            Cards.fact(clubCard, LanguageModLoader.getValue("club_season_tickets"),
                    com.rndmodgames.futtoboru.engine.finances.SeasonTickets.clubFact(club,
                            currentGame.getGameDate().toLocalDate())).setName(TICKETS_NAME);
        }
        // UXP-05: the league beside the club's facts, a link (its page has the table and the fixtures)
        com.rndmodgames.futtoboru.data.League inLeague = com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, club);
        if (inLeague != null && inLeague.getName() != null) {
            VisLabel leagueLink = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toLeague(menu(), inLeague,
                    inLeague.getName());
            leagueLink.setName(LEAGUE_NAME);
            Cards.fact(clubCard, LanguageModLoader.getValue("club_league"), leagueLink);
        }
        Cards.sectionKey(clubCard, "club_staff", 2);
        com.rndmodgames.futtoboru.data.Person secretary =
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(currentGame, club);
        String secretaryName = secretary == null ? LanguageModLoader.getValue("club_post_vacant")
                : secretary == currentGame.getOwner()
                        ? LanguageModLoader.format("club_secretary_you", fullName(secretary)) : fullName(secretary);
        // UXP-05: the men are links to their pages; a vacant post says so, and the action card above fills it
        String secretaryLabel = com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, club) + ":";
        VisLabel secretaryLink = person(secretary, secretaryName);
        if (secretary == null) {
            secretaryLink.setColor(UiTheme.color("status.vacant"));
        }
        Cards.fact(clubCard, secretaryLabel, secretaryLink);
        com.rndmodgames.futtoboru.data.Person trainer =
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.trainerOf(currentGame, club);
        VisLabel trainerLink = person(trainer,
                trainer == null ? LanguageModLoader.getValue("club_post_vacant") : fullName(trainer));
        if (trainer == null) {
            trainerLink.setColor(UiTheme.color("status.vacant"));
        }
        Cards.fact(clubCard, LanguageModLoader.getValue("club_trainer"), trainerLink);
        // UXP-20: the man in the chair, a link to his person page (UXP-19); his seat is named in the era's words
        com.rndmodgames.futtoboru.data.ClubCommittee committee = club.getCommittee();
        com.rndmodgames.futtoboru.data.CommitteeMember chair = committee == null || committee.getMembers() == null ? null
                : com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.chair(committee.getMembers());
        if (chair != null) {
            String kind = com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.kindOf(currentGame, club);
            VisLabel chairLink = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu(),
                    com.rndmodgames.futtoboru.engine.committee.CommitteeFolk.personOf(club, chair), chair.getFullName());
            chairLink.setName(CHAIR_NAME);
            Cards.fact(clubCard, LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.roleKey(kind, chair.getRole())) + ":",
                    chairLink);
        }

        VisTable stadiumCard = ClubFacts.stadiumCard(club, club,
                game.getSession().database() == null ? null : game.getSession().database().getGameData(),
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        // RES-01: the cards side by side in as many columns as the width holds (one column at 1280x720)
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(gap);
        flow.with(clubCard);
        if (stadiumCard != null) {
            flow.with(stadiumCard);
        }
        VisTable story = ClubFacts.stadiumStory(club);
        if (story != null) {
            story.setName(HISTORY_CARD); // history text: a test may skip it when it hunts stale live data
            flow.with(story);
        }
        // G-10: the club's History panel
        VisTable historyPanel = ClubHistoryPanel.build(club, game.getSession(), game.getGameEngine().getMainMenuManager());
        if (historyPanel != null) {
            VisTable card = Cards.card();
            card.setName(HISTORY_CARD);
            card.add(historyPanel).left().growX();
            flow.with(card);
        }
        // AN-02: the club's record book, from the matches played
        VisTable records = ClubRecordsPanel.records(currentGame, club);
        records.setName(HISTORY_CARD); // the club's all-time records name their seasons
        flow.with(records);
        this.add(flow).colspan(2).growX().top().left().pad(gap);
        this.row();
    }

    private com.rndmodgames.futtoboru.menu.MainMenuManager menu() {
        return game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager();
    }

    /** a man's name as a link to his page ({@code text} plain when there is no man or no menu) */
    private VisLabel person(com.rndmodgames.futtoboru.data.Person man, String text) {
        return com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu(), man, text);
    }

    private static String fullName(com.rndmodgames.futtoboru.data.Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }
}

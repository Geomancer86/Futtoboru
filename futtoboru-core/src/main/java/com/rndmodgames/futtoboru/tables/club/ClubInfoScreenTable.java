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

        // the club: its facts, its money, its staff (R-09: the secretary, who is the player, and the trainer)
        VisTable clubCard = Cards.card();
        Cards.section(clubCard, LanguageModLoader.getValue("club_information"), 2);
        ClubFacts.clubFacts(clubCard, club,
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        if (club.getClubBalance() != null) {
            Cards.section(clubCard, LanguageModLoader.getValue("club_finances"), 2);
            Cards.fact(clubCard, LanguageModLoader.getValue("club_balance"), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, club.getClubBalance()),
                    club.getClubBalance().signum() < 0 ? "state.negative" : null);
        }
        if (currentGame.getGameDate() != null) { // DEPTH-TICKETS: the season tickets sold
            Cards.fact(clubCard, LanguageModLoader.getValue("club_season_tickets"),
                    com.rndmodgames.futtoboru.engine.finances.SeasonTickets.clubFact(club,
                            currentGame.getGameDate().toLocalDate())).setName(TICKETS_NAME);
        }
        Cards.section(clubCard, LanguageModLoader.getValue("club_staff"), 2);
        com.rndmodgames.futtoboru.data.Person secretary =
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(currentGame, club);
        String secretaryName = secretary == null ? LanguageModLoader.getValue("club_post_vacant")
                : secretary == currentGame.getOwner()
                        ? LanguageModLoader.format("club_secretary_you", fullName(secretary)) : fullName(secretary);
        Cards.fact(clubCard, com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, club) + ":", secretaryName,
                secretary == null ? "status.vacant" : null);
        com.rndmodgames.futtoboru.data.Person trainer =
                com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.trainerOf(currentGame, club);
        Cards.fact(clubCard, LanguageModLoader.getValue("club_trainer"),
                trainer == null ? LanguageModLoader.getValue("club_post_vacant") : fullName(trainer),
                trainer == null ? "status.vacant" : null);

        VisTable stadiumCard = ClubFacts.stadiumCard(club, club,
                game.getSession().database() == null ? null : game.getSession().database().getGameData(),
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        if (stadiumCard != null) {
            this.add(clubCard).top().left().growX().uniformX().fillY().pad(gap);
            this.add(stadiumCard).top().left().growX().uniformX().fillY().pad(gap);
        } else {
            this.add(clubCard).colspan(2).top().left().growX().pad(gap);
        }
        this.row();

        VisTable story = ClubFacts.stadiumStory(club);
        if (story != null) {
            story.setName(HISTORY_CARD); // history text: a test may skip it when it hunts stale live data
            this.add(story).colspan(2).left().growX().pad(gap);
            this.row();
        }
        // G-10: the club's History panel
        VisTable historyPanel = ClubHistoryPanel.build(club, game.getSession(), game.getGameEngine().getMainMenuManager());
        if (historyPanel != null) {
            VisTable card = Cards.card();
            card.setName(HISTORY_CARD);
            card.add(historyPanel).left().growX();
            this.add(card).colspan(2).left().growX().pad(gap);
            this.row();
        }
        // AN-02: the club's record book, from the matches played
        VisTable records = ClubRecordsPanel.records(currentGame, club);
        records.setName(HISTORY_CARD); // the club's all-time records name their seasons
        this.add(records).colspan(2).left().growX().pad(gap);
        this.row();
    }

    private static String fullName(com.rndmodgames.futtoboru.data.Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }
}

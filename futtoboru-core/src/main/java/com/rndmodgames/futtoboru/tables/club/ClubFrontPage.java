package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryFacts;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.gfx.PortraitArt;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-18: the club's front page, the top of Club Detail: header (ground picture, name, founded/origin, ground, shirt,
 * secretary), squad strip, latest results with the league position, and legends. Facts from {@link ClubDetailData}.
 */
public final class ClubFrontPage {

    private ClubFrontPage() {
    }

    public static VisTable build(Club club, Futtoboru game, MainMenuManager menu) {
        SaveGame save = game.getSession().getGame();
        ClubDetailData data = ClubDetailData.of(club, p -> FanMeter.tierOf(p, club), save::getClubById,
                id -> id == null ? null : save.getAllPersons().stream().filter(p -> p != null && id.equals(p.getId()))
                        .findFirst().orElse(null),
                game.getSession().database().getGameData());
        VisTable page = new VisTable(true);
        page.add(header(club, data, game, save, menu)).left().row();
        VisTable squad = new VisTable(true);
        squad.setName(SQUAD_NAME);
        squad.add(heading(LanguageModLoader.getValue("club_front_squad"))).left().row();
        if (!data.strip.isEmpty()) {
            squad.add(strip(data, club, menu,
                    save.getGameDate() == null ? null : save.getGameDate().toLocalDate())).left().row();
        } else { // UXP-05: an empty state with a way forward
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("club_front_no_squad"));
            none.setColor(UiTheme.color("text.muted"));
            squad.add(none).left().row();
        }
        page.add(squad).left().row();
        page.add(heading(LanguageModLoader.getValue("club_front_results"))).left().row();
        page.add(results(data, menu)).left().row();
        if (!data.legends.isEmpty()) {
            page.add(heading(LanguageModLoader.getValue("club_front_legends"))).left().row();
            page.add(legends(data)).left().row();
        }
        return page;
    }

    /** UXP-05: the name of the squad block (the primary action of another club's page scrolls to it) */
    public static final String SQUAD_NAME = "club-front-squad";
    /** UXP-05: the name of the secretary's link */
    public static final String SECRETARY_NAME = "club-front-secretary";

    /** F-18: the name of the current-league link on the front page, for the links test (LINK-04). */
    public static final String LEAGUE_LINK_NAME = "club-front-league";
    /** W-13: the name of the delegate's Standing row on the managed club's front page. */
    public static final String DELEGATE_STANDING_NAME = "club-front-delegate-standing";
    /** LINK-04: the name of a result row's opponent link. */
    public static final String RESULT_OPPONENT_NAME = "club-front-result-opponent";

    private static VisTable header(Club club, ClubDetailData data, Futtoboru game, SaveGame save,
            MainMenuManager menu) {
        VisTable header = new VisTable(true);
        // U-20 lane D: the ground picture in a thin rim (its name and capacity are in the facts beside it)
        header.add(Cards.framed(game.getGroundArt().picture(com.rndmodgames.futtoboru.ui.GroundArt.groundId(
                club.getStadium()), false, UiTheme.size("art.ground.panel.w"), UiTheme.size("art.ground.panel.h"))))
                .top().left().padRight(UiTheme.space("md"));
        VisTable info = new VisTable(true);
        // the badge and the name in the title font
        VisTable title = new VisTable(true);
        // DESK-ART: the club's code-drawn crest in place of the initials badge
        com.rndmodgames.futtoboru.ui.gfx.PixelPicture crest = com.rndmodgames.futtoboru.ui.gfx.ClubCrest.picture(club,
                save.getGameDate() == null ? null : save.getGameDate().toLocalDate(),
                (int) UiTheme.size("crest.header.scale"));
        if (crest != null) {
            crest.setName(com.rndmodgames.futtoboru.ui.gfx.ClubCrest.CREST_NAME);
            title.add(crest).padRight(UiTheme.space("sm"));
        }
        title.add(Cards.heading(club.getName(), "title")).left();
        info.add(title).left().colspan(2).padBottom(UiTheme.space("xs")).row();
        if (club.getYear() != null) {
            line(info, "club_founded", club.getYear().toString());
        }
        HistoryFacts facts = new HistoryFacts(game.getSession().database().getGameData(),
                HistoryFacts.dataLanguage(LanguageModLoader.getCurrentLanguage().getId()));
        String origin = club.getDataId() == null ? null : facts.club(club.getDataId()).origin;
        if (origin != null) {
            line(info, "history_origin", LanguageModLoader.getValue(HistoryFacts.originKey(origin)));
        }
        if (club.getStadium() != null) {
            String ground = club.getStadium().getName() == null ? "" : club.getStadium().getName();
            if (club.getStadium().getCapacity() != null) { // STARS-04 (D46): the size as a word, not a figure
                ground += " (" + GroundRating.capacityText(club.getStadium(), save.getCurrentClub()) + ")";
            }
            line(info, "club_stadium", ground);
            if (com.rndmodgames.futtoboru.ui.RecordMarks.capacityEstimated(game.getSession().database().getGameData(),
                    club.getStadium(), com.rndmodgames.futtoboru.ui.RecordMarks.enabled())) { // QM-01
                info.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated()).left().colspan(2).row();
            }
        }
        // QM-01: how many of the club's men have a record of their own
        String menLine = com.rndmodgames.futtoboru.ui.RecordMarks.menLine(com.rndmodgames.futtoboru.ui.RecordMarks.men(
                game.getSession().database().getGameData(), club.getPlayers()),
                com.rndmodgames.futtoboru.ui.RecordMarks.enabled());
        if (menLine != null) {
            info.add(com.rndmodgames.futtoboru.ui.RecordMarks.menLabel(menLine)).left().colspan(2).row();
        }
        info.add(new WrapLabel(LanguageModLoader.getValue("club_front_kit"))).left();
        LocalDate today = save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        Color shirt = MatchPreviewScreenTable.kitColour(club, today);
        info.add(new Image(VisUI.getSkin().newDrawable("white", shirt))).size(UiTheme.size("preview.chip")).left().row();
        {
            // UXP-05: the secretary (or manager) is a link to his page; a post nobody holds says so
            com.rndmodgames.futtoboru.data.Person top =
                    com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(save, club);
            VisLabel k = new WrapLabel(com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(save, club) + ":");
            k.setColor(UiTheme.color("text.secondary"));
            info.add(k).left().minWidth(UiTheme.size("col.value")).padRight(UiTheme.space("sm"));
            VisLabel who;
            if (top != null && data.secretary != null) {
                who = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu, top, data.secretary);
            } else {
                who = new WrapLabel(data.secretary != null ? data.secretary
                        : LanguageModLoader.getValue("club_post_vacant"));
                if (data.secretary == null) {
                    who.setColor(UiTheme.color("status.vacant"));
                }
            }
            who.setName(SECRETARY_NAME);
            info.add(who).left().row();
        }
        if (save.getCurrentClub() != null && club.getId() != null && club.getId().equals(save.getCurrentClub().getId())
                && (save.getDelegateStanding() != null || !save.getDelegateBook().isEmpty())) {
            // W-13: the club delegate's Standing in the room, in words and stars (D46)
            com.rndmodgames.futtoboru.engine.era.Delegate.Standing standing =
                    com.rndmodgames.futtoboru.engine.era.Delegate.standing(save);
            VisLabel k = new WrapLabel(LanguageModLoader.getValue("club_delegate_standing"));
            k.setColor(UiTheme.color("text.secondary"));
            info.add(k).left().minWidth(UiTheme.size("col.value")).padRight(UiTheme.space("sm"));
            VisTable verdict = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard
                    .verdict(LanguageModLoader.getValue(standing.wordKey()), standing.rating(), null, false);
            verdict.setName(DELEGATE_STANDING_NAME);
            info.add(verdict).left().row();
        }
        com.rndmodgames.futtoboru.data.League inLeague = com.rndmodgames.futtoboru.engine.season.Leagues.of(save, club);
        if (inLeague != null && inLeague.getName() != null && com.rndmodgames.futtoboru.engine.season.Leagues.all(save).size() > 1) {
            // ALL-01f: only where the game has more than one league. LINK-04: the league name opens its page.
            VisLabel k = new WrapLabel(LanguageModLoader.getValue("club_league"));
            k.setColor(UiTheme.color("text.secondary"));
            info.add(k).left().minWidth(UiTheme.size("col.value")).padRight(UiTheme.space("sm"));
            VisLabel leagueLink = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toLeague(menu, inLeague,
                    inLeague.getName());
            leagueLink.setName(LEAGUE_LINK_NAME);
            info.add(leagueLink).left().row();
        }
        if (data.position > 0) {
            VisLabel pos = new WrapLabel(LanguageModLoader.format("club_front_position", data.position, data.leagueSize));
            pos.setColor(UiTheme.color("text.secondary"));
            info.add(pos).left().colspan(2).row();
        }
        header.add(info).top().left();
        return header;
    }

    private static void line(VisTable t, String labelKey, String value) {
        VisLabel k = new WrapLabel(LanguageModLoader.hasValue(labelKey) ? LanguageModLoader.getValue(labelKey) : labelKey);
        k.setColor(UiTheme.color("text.secondary"));
        t.add(k).left().minWidth(UiTheme.size("col.value")).padRight(UiTheme.space("sm"));
        t.add(new WrapLabel(value)).left().row();
    }

    /** POL-23b: portraits to a row of the squad strip */
    private static final int STRIP_PER_ROW = 6;

    private static VisTable strip(ClubDetailData data, Club club, MainMenuManager menu, LocalDate today) {
        VisTable strip = new VisTable(true);
        int inRow = 0;
        for (Player p : data.strip) {
            Person person = p.getPerson();
            VisTable cell = new VisTable();
            cell.add(PortraitArt.image(p, club.getDataId(), today, 2)).row(); // DESK-ART: his pitch look
            VisLabel last = new WrapLabel(person.getLastname() == null ? "" : person.getLastname());
            last.setFontScale(UiTheme.fontScale("small"));
            cell.add(last).row();
            cell.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (menu != null) {
                        menu.setSelectedPlayer(p);
                        menu.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                    }
                }
            });
            strip.add(cell).top();
            if (++inRow == STRIP_PER_ROW) { // POL-23b: a full strip of twelve was wider than the page at 1280x720
                strip.row();
                inRow = 0;
            }
        }
        return strip;
    }

    private static VisTable results(ClubDetailData data, MainMenuManager menu) {
        VisTable t = new VisTable(true);
        if (data.results.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("club_front_no_results"));
            none.setColor(UiTheme.color("text.muted"));
            t.add(none).left();
            return t;
        }
        List<Character> form = new ArrayList<>();
        for (ClubDetailData.Result r : data.results) {
            form.add(r.outcome());
        }
        t.add(LeagueDetailScreenTable.formChips(form)).left().row();
        for (ClubDetailData.Result r : data.results) {
            // LINK-04: the opponent's name opens its club page; the score follows as plain text
            VisTable row = new VisTable();
            VisLabel opponent = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menu, r.opponentClub(),
                    r.opponent());
            opponent.setName(RESULT_OPPONENT_NAME);
            row.add(opponent).left().padRight(UiTheme.space("sm"));
            row.add(new WrapLabel(r.goalsFor() + "-" + r.goalsAgainst())).left();
            t.add(row).left().row();
        }
        return t;
    }

    private static VisTable legends(ClubDetailData data) {
        VisTable t = new VisTable(true);
        for (ClubDetailData.Legend l : data.legends) {
            VisLabel tier = new WrapLabel(LanguageModLoader.getValue(HistoryFacts.tierKey(l.tier())));
            tier.setColor(UiTheme.color(PlayerDetailScreenTable.fanTierColor(l.tier())));
            t.add(tier).left().width(UiTheme.size("col.long"));
            String text = l.nickname() == null ? l.name()
                    : LanguageModLoader.format("history_nickname_line", l.name(), l.nickname());
            t.add(new WrapLabel(text)).left().row();
        }
        return t;
    }

    private static VisLabel heading(String text) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setColor(UiTheme.color("text.heading"));
        return label;
    }
}

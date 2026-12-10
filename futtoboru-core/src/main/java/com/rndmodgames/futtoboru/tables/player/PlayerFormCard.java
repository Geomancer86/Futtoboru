package com.rndmodgames.futtoboru.tables.player;

import java.time.LocalDate;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-04c: the column the player page adds from a 2000 px stage (2560x1440): his form (the last matches and the marks
 * as our staff see them: words and stars, D46), his season so far and the clubs he has moved between. Every mark goes
 * through {@link PerceivedMarks}, so another club's man is read with the observer's doubt, our own men exactly.
 */
final class PlayerFormCard {

    /** the name of the card, for the headless tests */
    static final String NAME = "player-form-card";
    /** matches in the form list */
    private static final int FORM_ROWS = 8;

    private PlayerFormCard() {
    }

    /** from this logical width the player page adds the column */
    static boolean fits() {
        return com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= 2000;
    }

    static VisTable card(MainMenuManager menu, SaveGame save, Club squad, Player man, PerceivedMarks view, LocalDate day) {
        VisTable card = Cards.card();
        card.setName(NAME);
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_title"), "subheading")).left().colspan(2).row();

        // his season so far
        PlayerDetailData.Season season = PlayerDetailData.season(squad, man, day);
        VisTable facts = new VisTable(true);
        Cards.fact(facts, LanguageModLoader.getValue("player_season_apps"),
                PlayerDetailData.appsText(season.apps, season.subApps, LanguageModLoader::getValue));
        Cards.fact(facts, LanguageModLoader.getValue("player_season_goals"), String.valueOf(season.goals));
        Cards.fact(facts, LanguageModLoader.getValue("player_season_rating"),
                PlayerDetailScreenTable.markVerdict(view.perceive(season.average), view));
        card.add(facts).left().colspan(2).growX().row();

        // his form: the last matches, newest first, each with the mark our staff give it
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_form"), "subheading")).left().colspan(2)
                .padTop(UiTheme.space("sm")).row();
        List<PlayerDetailData.LogRow> rows = PlayerDetailData.log(squad, man,
                id -> { Club c = save.getClubById(id); return c == null ? "?" : c.getName(); }, id -> null, FORM_ROWS);
        int rated = 0;
        for (PlayerDetailData.LogRow row : rows) {
            if (row.rating <= 0) {
                continue;
            }
            rated++;
            card.add(new WrapLabel(row.opponent + " " + row.result)).left().width(UiTheme.size("col.wide"))
                    .padRight(UiTheme.space("md"));
            card.add(PlayerDetailScreenTable.markStarsCell(view.perceive(row.rating), view)).left().row();
        }
        if (rated == 0) {
            card.add(Cards.prose(LanguageModLoader.getValue("player_side_form_none"), "text.secondary")).left().colspan(2)
                    .width(UiTheme.size("text.wrap.narrow") - 120f).minWidth(WrapLabel.narrowest()).row();
        }

        // his moves: a line for each club he joined
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_moves"), "subheading")).left().colspan(2)
                .padTop(UiTheme.space("sm")).row();
        List<PlayerDetailData.CareerRow> career = PlayerDetailData.career(save.getAllClubs(), man, squad, day,
                id -> { Club c = save.getClubById(id); return c == null ? "?" : c.getName(); });
        Long last = null;
        int moves = 0;
        for (PlayerDetailData.CareerRow row : career) {
            if (row.clubId != null && row.clubId.equals(last)) {
                continue;
            }
            last = row.clubId;
            moves++;
            card.add(new WrapLabel(row.seasonName())).left().width(UiTheme.size("col.long")).padRight(UiTheme.space("md"));
            Club c = row.clubId == null ? null : save.getClubById(row.clubId);
            card.add(EntityLink.toClub(menu, c, row.club)).left().row();
        }
        if (moves == 0) {
            card.add(Cards.prose(LanguageModLoader.getValue("player_side_moves_none"), "text.secondary")).left().colspan(2)
                    .width(UiTheme.size("text.wrap.narrow") - 120f).minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }
}

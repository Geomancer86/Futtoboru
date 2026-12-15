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
 * as our staff see them: words and stars, D46), the record and mark over them and the clubs he has moved between. Every mark goes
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
        return com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= 1900;
    }

    static VisTable card(MainMenuManager menu, SaveGame save, Club squad, Player man, PerceivedMarks view, LocalDate day) {
        VisTable card = Cards.card();
        card.setName(NAME);
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_title"), "subheading")).left().colspan(2).row();

        // his form: the last matches, newest first, each with the mark our staff give it
        List<PlayerDetailData.LogRow> rows = PlayerDetailData.log(squad, man,
                id -> { Club c = save.getClubById(id); return c == null ? "?" : c.getName(); }, id -> null, FORM_ROWS);
        // UX-DUP: the season's apps, goals and rating are on the page already; this card says what they do not: how the
        // last matches went (the record and his average over them as a verdict), with a why line
        double sum = 0;
        int rated = 0;
        int won = 0;
        int drawn = 0;
        int lost = 0;
        for (PlayerDetailData.LogRow row : rows) {
            if (row.rating > 0) {
                sum += row.rating;
                rated++;
                won += row.outcome > 0 ? 1 : 0;
                drawn += row.outcome == 0 ? 1 : 0;
                lost += row.outcome < 0 ? 1 : 0;
            }
        }
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_form"), "subheading")).left().colspan(2).row();
        if (rated > 0) {
            VisTable facts = new VisTable(true);
            Cards.fact(facts, LanguageModLoader.getValue("player_side_record"),
                    LanguageModLoader.format("player_side_record_value", rated, won, drawn, lost));
            Cards.fact(facts, LanguageModLoader.getValue("player_side_lately"),
                    PlayerDetailScreenTable.markVerdict(view.perceive(sum / rated), view));
            card.add(facts).left().colspan(2).growX().row();
            card.add(Cards.prose(LanguageModLoader.getValue("player_side_why"), "text.secondary")).left().colspan(2)
                    .growX().minWidth(WrapLabel.narrowest()).row();
        }
        rated = 0;
        for (PlayerDetailData.LogRow row : rows) {
            if (row.rating <= 0) {
                continue;
            }
            rated++;
            card.add(new WrapLabel(row.opponent + " " + row.result)).left().width(UiTheme.size("col.xwide"))
                    .padRight(UiTheme.space("md"));
            card.add(PlayerDetailScreenTable.markStarsCell(view.perceive(row.rating), view)).left().row();
        }
        if (rated == 0) {
            card.add(Cards.prose(LanguageModLoader.getValue("player_side_form_none"), "text.secondary")).left().colspan(2)
                    .growX().minWidth(WrapLabel.narrowest()).row();
        }

        // his moves: a line for each club he joined
        card.add(Cards.heading(LanguageModLoader.getValue("player_side_moves"), "subheading")).left().colspan(2)
                .padTop(UiTheme.space("sm")).row();
        List<PlayerDetailData.CareerRow> career = PlayerDetailData.career(save.getAllClubs(), man, squad, day,
                id -> { Club c = save.getClubById(id); return c == null ? "?" : c.getName(); });
        // UX-DUP: the career table on the page already lists every season with its club; this says how long he stayed
        java.util.Map<Long, Integer> stay = new java.util.LinkedHashMap<>();
        java.util.Map<Long, String> names = new java.util.HashMap<>();
        for (PlayerDetailData.CareerRow row : career) {
            Long key = row.clubId == null ? Long.valueOf(-1) : row.clubId;
            stay.merge(key, 1, Integer::sum);
            names.putIfAbsent(key, row.club);
        }
        int moves = 0;
        for (java.util.Map.Entry<Long, Integer> e : stay.entrySet()) {
            moves++;
            Club c = e.getKey() < 0 ? null : save.getClubById(e.getKey());
            card.add(EntityLink.toClub(menu, c, names.get(e.getKey()))).left().width(UiTheme.size("col.xwide"))
                    .padRight(UiTheme.space("md"));
            card.add(new WrapLabel(com.rndmodgames.localization.GameFormat.plural("trf04_seasons", e.getValue()))).left()
                    .row();
        }
        if (moves == 0) {
            card.add(Cards.prose(LanguageModLoader.getValue("player_side_moves_none"), "text.secondary")).left().colspan(2)
                    .growX().minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }
}

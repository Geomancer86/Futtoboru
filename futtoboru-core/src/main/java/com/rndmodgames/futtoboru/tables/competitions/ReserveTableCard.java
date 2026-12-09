package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Edition;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Row;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-03b: the table of a reserve competition edition, in the competitions screen: place, side, played, won, drawn,
 * lost, goals for and against, points. The player's club's second eleven is on the own-row colour. Words from the
 * bundles; no logic beyond {@link ReserveCompetitions#table}.
 */
public final class ReserveTableCard {

    private ReserveTableCard() {
    }

    /** the section of the competitions screen: a heading, a line of text and a table per active edition; null when none */
    public static VisTable section(SaveGame game, LocalDate day) {
        List<Edition> editions = ReserveCompetitions.activeOn(game, day);
        if (editions.isEmpty()) {
            return null;
        }
        VisTable all = new VisTable(true);
        all.setName("reserveCompetitions");
        all.top().left();
        all.add(CompetitionUi.heading(LanguageModLoader.getValue("reserve_comp_heading"))).growX().row();
        VisLabel text = CompetitionUi.dim(LanguageModLoader.getValue("reserve_comp_text"));
        text.setWrap(true);
        all.add(text).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        for (Edition e : editions) {
            all.add(table(game, e)).left().padTop(UiTheme.space("sm")).row();
        }
        return all;
    }

    /** one edition's table */
    public static VisTable table(SaveGame game, Edition edition) {
        VisTable card = new VisTable();
        card.setName("reserveTable_" + edition.id());
        card.top().left();
        VisLabel name = new WrapLabel(edition.name());
        name.setColor(UiTheme.color("text.heading"));
        card.add(name).left().row();
        VisTable header = new VisTable();
        header.add(UiTooltips.header("table_pos", "tip_pos")).width(UiTheme.size("table.league.pos"))
                .padRight(UiTheme.space("xs"));
        VisLabel club = UiTooltips.header("table_club", null);
        club.setAlignment(Align.left);
        header.add(club).width(UiTheme.size("table.league.club")).left();
        for (int c = 2; c <= 7; c++) {
            VisLabel h = UiTooltips.header(UiTooltips.LEAGUE_COLUMNS.get(c)[0], UiTooltips.LEAGUE_COLUMNS.get(c)[1]);
            h.setAlignment(Align.right);
            header.add(h).width(UiTheme.size("table.league.stat")).right();
        }
        VisLabel pts = UiTooltips.header("table_pts", "tip_points");
        pts.setAlignment(Align.right);
        header.add(pts).width(UiTheme.size("table.league.pts")).right();
        card.add(header).left().row();
        List<Row> rows = ReserveCompetitions.table(game, edition);
        com.rndmodgames.futtoboru.data.Club own = game.getCurrentClub();
        int place = 0;
        for (Row r : rows) {
            place++;
            VisTable line = new VisTable();
            if (own != null && r.side().club() == own) {
                line.setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("table.row.own")));
            }
            line.add(new WrapLabel(String.valueOf(place), Align.right)).width(UiTheme.size("table.league.pos")).right()
                    .padRight(UiTheme.space("xs"));
            VisLabel side = new WrapLabel(r.side().name());
            side.setEllipsis(true);
            line.add(side).width(UiTheme.size("table.league.club")).left();
            int[] stats = { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst() };
            for (int s : stats) {
                line.add(new WrapLabel(String.valueOf(s), Align.right)).width(UiTheme.size("table.league.stat")).right();
            }
            line.add(new WrapLabel(String.valueOf(r.points()), Align.right)).width(UiTheme.size("table.league.pts"))
                    .right();
            card.add(line).left().row();
        }
        return card;
    }
}

package com.rndmodgames.futtoboru.tables.season;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Pick;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.TableRow;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AN-01: the season page, read-only: what the season was, from the facts stored at the annual meeting. The table,
 * the club's place, its best gate, its top scorer and the eleven most picked. Opened from History (one line a
 * season) and at the end of the annual meeting. The page itself is {@link SeasonPage}; this table only draws it.
 */
public class SeasonPageScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club club;
    /** The season shown (a football year), or null for the latest one. */
    private Integer year;

    public SeasonPageScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.club = club;
    }

    /** The season the page shows next time it is drawn (null: the latest); {@code MainMenuManager.openSeasonPage}. */
    public void setSeason(Integer year) {
        this.year = year;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        SeasonPage page = pageOf(save);
        if (page == null) {
            this.add(new WrapLabel(text("season_page_none"))).pad(UiTheme.space("lg"));
            return;
        }
        VisLabel title = new WrapLabel(LanguageModLoader.format("season_page_heading", Season.label(page.seasonYear)));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("text.heading"));
        this.add(title).left().pad(UiTheme.space("sm")).row();
        this.addSeparator().pad(UiTheme.space("xs")).row();

        VisTable body = new VisTable(true);
        body.defaults().left();
        body.align(Align.topLeft);
        addYours(body, page);
        addTable(body, page);
        addEleven(body, page);
        VisScrollPane scroll = UiScroll.vertical(body);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    private SeasonPage pageOf(SaveGame save) {
        if (save == null || club == null) {
            return null;
        }
        Integer shown = year;
        if (shown == null) {
            List<Integer> years = SeasonPage.years(save, club);
            shown = years.isEmpty() ? null : years.get(0);
        }
        return shown == null ? null : SeasonPage.of(save, club, shown);
    }

    private void heading(VisTable into, String key) {
        VisLabel h = new WrapLabel(text(key));
        h.setFontScale(UiTheme.fontScale("subheading"));
        h.setColor(UiTheme.color("text.heading"));
        into.add(h).left().padTop(UiTheme.space("md")).row();
    }

    private void addYours(VisTable body, SeasonPage page) {
        heading(body, "season_page_yours");
        if (page.place != null) {
            body.add(new WrapLabel(LanguageModLoader.format("season_page_place", page.clubName, page.place,
                    page.leagueSize != null ? page.leagueSize : page.table.size()))).left().row();
        }
        body.add(new WrapLabel(page.bestGate == null ? text("season_page_no_gate")
                : LanguageModLoader.format(page.bestGateAgainst != null ? "season_page_gate_against" : "season_page_gate",
                        GameFormat.integer(page.bestGate), page.bestGateDate != null
                                ? GameFormat.mediumDate(page.bestGateDate.toLocalDate()) : "",
                        page.bestGateAgainst != null ? page.bestGateAgainst : ""))).left().row();
        body.add(new WrapLabel(page.topScorer == null ? text("season_page_no_scorer")
                : LanguageModLoader.format("season_page_scorer", page.topScorer, page.topScorerGoals))).left().row();
    }

    private void addTable(VisTable body, SeasonPage page) {
        heading(body, "season_page_table");
        VisTable tbl = new VisTable(true);
        tbl.add(new WrapLabel(text("history_pos"))).width(UiTheme.size("table.league.pos"));
        tbl.add(new WrapLabel(text("history_club"))).width(UiTheme.size("table.league.club")).left();
        for (String k : new String[] { "history_p", "history_w", "history_d", "history_l", "history_f", "history_a" }) {
            tbl.add(new WrapLabel(text(k))).width(UiTheme.size("table.league.stat"));
        }
        tbl.add(new WrapLabel(text("history_pts"))).width(UiTheme.size("table.league.pts"));
        tbl.row();
        for (TableRow r : page.table) {
            boolean ours = page.place != null && r.getPosition() == page.place;
            tbl.add(cell(String.valueOf(r.getPosition()), ours)).width(UiTheme.size("table.league.pos"));
            tbl.add(cell(r.getClub(), ours)).width(UiTheme.size("table.league.club")).left();
            int[] stats = { r.getPlayed(), r.getWon(), r.getDrawn(), r.getLost(), r.getGoalsFor(), r.getGoalsAgainst() };
            for (int s : stats) {
                tbl.add(cell(String.valueOf(s), ours)).width(UiTheme.size("table.league.stat"));
            }
            tbl.add(cell(String.valueOf(r.getPoints()), ours)).width(UiTheme.size("table.league.pts"));
            tbl.row();
        }
        body.add(tbl).left().row();
    }

    private void addEleven(VisTable body, SeasonPage page) {
        heading(body, "season_page_eleven");
        if (page.eleven.isEmpty()) {
            body.add(new WrapLabel(text("season_page_no_eleven"))).left().row();
            return;
        }
        VisTable t = new VisTable(true);
        for (Pick p : page.eleven) {
            t.add(new WrapLabel(p.getName())).left().width(UiTheme.size("col.club"));
            t.add(new WrapLabel(LanguageModLoader.format("season_page_games", p.getGames()))).left().row();
        }
        body.add(t).left().row();
    }

    /** One cell's label, in the winner colour for the player's club. */
    private static VisLabel cell(String text, boolean ours) {
        VisLabel l = new WrapLabel(text);
        if (ours) {
            l.setColor(UiTheme.color("state.winner"));
        }
        return l;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}

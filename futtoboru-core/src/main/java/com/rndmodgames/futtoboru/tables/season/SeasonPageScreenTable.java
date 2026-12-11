package com.rndmodgames.futtoboru.tables.season;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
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
            this.add(new com.rndmodgames.futtoboru.ui.EmptyState(text("uxp26_season_none_title"),
                    text("season_page_none"), text("uxp26_season_none_action"), () -> {
                        if (menuManager != null) {
                            menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.MATCH_HISTORY);
                        }
                    })).pad(UiTheme.space("lg"));
            return;
        }
        VisLabel title = new WrapLabel(LanguageModLoader.format("season_page_heading", Season.shown(page.seasonYear)));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("text.heading"));
        this.add(title).left().pad(UiTheme.space("sm")).row();
        this.addSeparator().pad(UiTheme.space("xs")).row();

        VisTable body = new VisTable(true);
        body.defaults().left();
        body.align(Align.topLeft);
        addVerdict(body, page);
        // UXP-26: the cards side by side in as many columns as the width holds (never more columns than cards)
        VisTable yours = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable table = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable eleven = com.rndmodgames.futtoboru.tables.club.Cards.card();
        addYours(yours, page);
        addTable(table, page);
        addEleven(eleven, page);
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("sm")).columnCap(640f);
        flow.with(table).with(yours).with(eleven);
        body.add(flow).growX().left().row();
        VisScrollPane scroll = UiScroll.vertical(body);
        this.scroll = scroll;
        this.body = body;
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    /** UXP-26: actor names (tests) */
    public static final String PRIMARY_NAME = "season-primary";
    public static final String WHY_NAME = "season-primary-why";
    public static final String VERDICT_NAME = "season-verdict";
    public static final String TABLE_NAME = "season-table";
    public static final String SCORER_NAME = "season-scorer";
    public static final String CLUB_LINK_NAME = "season-club-link";
    public static final String PICK_LINK_NAME = "season-pick-link";

    private VisScrollPane scroll;
    private VisTable body;
    private VisTable tableBlock;

    /** the cuts (share of the others the club finished above) of the verdict's 1..5 stars */
    private static final double[] VERDICT_CUTS = { 20, 40, 60, 80 };

    /** UXP-26: the season's verdict as a word with stars: champions, or a band of the table (words, D46) */
    static String verdict(SeasonPage page) {
        if (page.place == null) {
            return null;
        }
        int size = Math.max(page.leagueSize != null ? page.leagueSize : page.table.size(), 1);
        if (page.place == 1 && size > 1) {
            return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(text("uxp26_verdict_champions"),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(5));
        }
        double beaten = size <= 1 ? 50 : 100.0 * (size - page.place) / (size - 1);
        int band = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(beaten, VERDICT_CUTS);
        String word;
        switch (band) {
            case 1: word = text("uxp26_verdict_1"); break;
            case 2: word = text("uxp26_verdict_2"); break;
            case 3: word = text("uxp26_verdict_3"); break;
            case 4: word = text("uxp26_verdict_4"); break;
            default: word = text("uxp26_verdict_5"); break;
        }
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(word,
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(band));
    }

    /** UXP-26: the primary (the final table) with why, and the verdict in words and stars */
    private void addVerdict(VisTable into, SeasonPage page) {
        VisTable card = new VisTable(true);
        String verdict = verdict(page);
        if (verdict != null) {
            VisLabel v = new WrapLabel(LanguageModLoader.format("uxp26_season_verdict", page.clubName, verdict));
            v.setName(VERDICT_NAME);
            v.setFontScale(UiTheme.fontScale("subheading"));
            card.add(v).left().row();
        }
        com.kotcrab.vis.ui.widget.VisTextButton primary = new com.kotcrab.vis.ui.widget.VisTextButton(
                text("uxp26_season_primary"), UiTheme.style("button.primary"));
        primary.setName(PRIMARY_NAME);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(primary, "tip_uxp26_season_primary");
        primary.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                scrollToTable();
            }
        });
        card.add(primary).left().row();
        VisLabel why = new WrapLabel(LanguageModLoader.format("uxp26_season_why", Season.shown(page.seasonYear)));
        why.setName(WHY_NAME);
        why.setColor(UiTheme.color("text.secondary"));
        card.add(why).left().row();
        into.add(card).left().row();
    }

    private void scrollToTable() {
        if (scroll == null || tableBlock == null || body == null) {
            return;
        }
        body.validate();
        com.badlogic.gdx.math.Vector2 at = tableBlock.localToAscendantCoordinates(body,
                new com.badlogic.gdx.math.Vector2(0, tableBlock.getHeight()));
        scroll.setScrollY(body.getHeight() - at.y);
    }

    private com.rndmodgames.futtoboru.data.Player playerNamed(String name) {
        if (club == null || name == null || club.getPlayers() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null
                    && name.equals(p.getPerson().getName() + " " + p.getPerson().getLastname())) {
                return p;
            }
        }
        return null;
    }

    private VisLabel manLink(String name, String actorName) {
        com.rndmodgames.futtoboru.data.Player p = playerNamed(name);
        VisLabel l = p == null || menuManager == null ? new WrapLabel(name)
                : com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPlayer(menuManager, p, name);
        l.setName(actorName);
        return l;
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
        into.add(h).left().growX().padTop(UiTheme.space("md")).row();
    }

    private void addYours(VisTable body, SeasonPage page) {
        heading(body, "season_page_yours");
        if (page.place != null) {
            body.add(new WrapLabel(LanguageModLoader.format("season_page_place", page.clubName, page.place,
                    page.leagueSize != null ? page.leagueSize : page.table.size()))).left().growX().row();
        }
        body.add(new WrapLabel(page.bestGate == null ? text("season_page_no_gate")
                : LanguageModLoader.format(page.bestGateAgainst != null ? "season_page_gate_against" : "season_page_gate",
                        GameFormat.integer(page.bestGate), page.bestGateDate != null
                                ? GameFormat.mediumDate(page.bestGateDate.toLocalDate()) : "",
                        page.bestGateAgainst != null ? page.bestGateAgainst : ""))).left().growX().row();
        if (page.topScorer == null) {
            body.add(new WrapLabel(text("season_page_no_scorer"))).left().row();
        } else { // UXP-26: the man is a link when he is still at the club
            VisTable line = new VisTable(true);
            line.add(new WrapLabel(text("uxp26_season_scorer"))).left();
            line.add(manLink(page.topScorer, SCORER_NAME)).left();
            line.add(new WrapLabel(LanguageModLoader.format("uxp26_season_goals", page.topScorerGoals))).left();
            body.add(line).left().row();
        }
    }

    private void addTable(VisTable body, SeasonPage page) {
        heading(body, "season_page_table");
        VisTable tbl = new VisTable(true);
        tbl.setName(TABLE_NAME);
        tableBlock = tbl;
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
            tbl.add(clubCell(r, ours)).minWidth(UiTheme.size("table.league.club")).growX().left();
            int[] stats = { r.getPlayed(), r.getWon(), r.getDrawn(), r.getLost(), r.getGoalsFor(), r.getGoalsAgainst() };
            for (int s : stats) {
                tbl.add(cell(String.valueOf(s), ours)).width(UiTheme.size("table.league.stat"));
            }
            tbl.add(cell(String.valueOf(r.getPoints()), ours)).width(UiTheme.size("table.league.pts"));
            tbl.row();
        }
        body.add(tbl).left().growX().row();
    }

    private void addEleven(VisTable body, SeasonPage page) {
        heading(body, "season_page_eleven");
        if (page.eleven.isEmpty()) {
            body.add(new WrapLabel(text("season_page_no_eleven"))).left().row();
            return;
        }
        VisTable t = new VisTable(true);
        for (Pick p : page.eleven) {
            t.add(manLink(p.getName(), PICK_LINK_NAME)).left().minWidth(UiTheme.size("col.club")).growX();
            t.add(new WrapLabel(LanguageModLoader.format("season_page_games", p.getGames()))).left().row();
        }
        body.add(t).left().growX().row();
    }

    /** UXP-26: a club of the table is a link to its page */
    private VisLabel clubCell(TableRow r, boolean ours) {
        Club c = r.getClubId() == null || menuManager == null ? null
                : game.getSession().getGame().getClubById(r.getClubId());
        if (c == null) {
            return cell(r.getClub(), ours);
        }
        VisLabel l = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, c, r.getClub());
        l.setName(CLUB_LINK_NAME);
        if (ours) {
            l.setColor(UiTheme.color("state.winner"));
        }
        return l;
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

package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.List;
import java.util.function.IntConsumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Result;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Row;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-AI: the card of a league played abroad in the background (AI clubs only), in the Competitions screen: the season's
 * table as of the game's date, the champions once it is over, the latest results, and which seasons are real and which
 * are simulated by rule (D65). Words from the bundles; the numbers are {@link ForeignLeagues}'.
 */
public final class ForeignLeagueCard {

    /** the card's name, and its buttons', for the headless test */
    public static final String NAME = "foreignLeagueCard";
    public static final String PREV = "foreignPrev";
    public static final String NEXT = "foreignNext";
    /** how many of the latest results the card lists */
    static final int RECENT = 5;

    private ForeignLeagueCard() {
    }

    /** @return the card's name for {@code league} ({@link #NAME} for Argentina's), so each league's card can be found */
    public static String name(String league) {
        return suffixed(NAME, league);
    }

    /** @return the name of the earlier-season button of {@code league}'s card */
    public static String prev(String league) {
        return suffixed(PREV, league);
    }

    /** @return the name of the later-season button of {@code league}'s card */
    public static String next(String league) {
        return suffixed(NEXT, league);
    }

    private static String suffixed(String base, String league) {
        return ForeignLeagues.ARGENTINA.equals(league) ? base : base + "-" + league;
    }

    /** Argentina's card (ARG-AI); see {@link #build(String, LocalDate, long, int, IntConsumer)}. */
    public static VisTable build(LocalDate today, long seed, int year, IntConsumer pick) {
        return build(ForeignLeagues.ARGENTINA, today, seed, year, pick);
    }

    /**
     * @param league the league's id in the foreign manifest (W65-06)
     * @param today  the game's date
     * @param seed   the game's seed (a simulated season is a function of it)
     * @param year   the season shown (one of {@link ForeignLeagues#yearsOn})
     * @param pick   called with the year when the player asks for the earlier or the later season
     */
    public static VisTable build(String league, LocalDate today, long seed, int year, IntConsumer pick) {
        Season season = ForeignLeagues.season(league, seed, year);
        List<Integer> years = ForeignLeagues.yearsOn(league, today, seed);
        VisTable card = new VisTable();
        card.setName(name(league));
        card.top().left();

        String title = LanguageModLoader.format("foreign_card_title",
                LanguageModLoader.getValue(ForeignLeagues.entry(league).textKey()), ForeignLeagues.entry(league).seasonLabel(year));
        VisLabel name = new WrapLabel(title);
        name.setColor(UiTheme.color("text.heading"));
        VisTable head = new VisTable(true);
        head.add(name).left();
        int at = years.indexOf(year);
        head.add(button(prev(league), "foreign_card_prev", "<", at > 0, () -> pick.accept(years.get(years.indexOf(year) - 1))));
        head.add(button(next(league), "foreign_card_next", ">", at >= 0 && at < years.size() - 1,
                () -> pick.accept(years.get(years.indexOf(year) + 1))));
        card.add(head).left().row();

        VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue(
                season.generated() ? "foreign_card_note_sim" : "foreign_card_note_real"));
        note.setName("foreignNote");
        note.setWrap(true);
        card.add(note).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        boolean over = ForeignLeagues.over(season, today);
        VisLabel state = over && season.champion() != null
                ? new WrapLabel(LanguageModLoader.format("foreign_card_champions", ForeignLeagues.clubName(league, season.champion(), season.year())))
                : CompetitionUi.dim(LanguageModLoader.getValue("foreign_card_not_over"));
        state.setName("foreignState");
        card.add(state).left().padTop(UiTheme.space("xs")).row();

        card.add(header()).left().padTop(UiTheme.space("xs")).row();
        for (Row r : ForeignLeagues.tableOn(league, season, today)) {
            card.add(line(league, r, season.year())).left().row();
        }

        List<Result> played = ForeignLeagues.playedOn(season, today);
        if (!played.isEmpty()) {
            VisLabel recent = new WrapLabel(LanguageModLoader.getValue("foreign_card_recent"));
            recent.setColor(UiTheme.color("text.heading"));
            card.add(recent).left().padTop(UiTheme.space("sm")).row();
            for (int i = played.size() - 1; i >= 0 && i >= played.size() - RECENT; i--) {
                Result r = played.get(i);
                VisLabel l = new WrapLabel(r.date() + "  " + ForeignLeagues.clubName(league, r.home(), season.year()) + " " + r.homeGoals() + "-"
                        + r.awayGoals() + " " + ForeignLeagues.clubName(league, r.away(), season.year())
                        + (season.generated() ? " (" + LanguageModLoader.getValue("foreign_card_sim_tag") + ")" : ""));
                l.setWrap(false);
                card.add(l).left().row();
            }
        }
        return card;
    }

    private static VisTextButton button(String name, String tipKey, String label, boolean enabled, Runnable run) {
        VisTextButton b = new VisTextButton(label);
        b.setName(name);
        b.setDisabled(!enabled);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!b.isDisabled()) {
                    run.run();
                }
            }
        });
        return b;
    }

    private static VisTable header() {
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
        return header;
    }

    private static VisTable line(String league, Row r, int year) {
        VisTable line = new VisTable();
        line.add(new WrapLabel(String.valueOf(r.pos()), Align.right)).width(UiTheme.size("table.league.pos")).right()
                .padRight(UiTheme.space("xs"));
        VisLabel club = new WrapLabel(ForeignLeagues.clubName(league, r.club(), year));
        club.setEllipsis(true);
        line.add(club).width(UiTheme.size("table.league.club")).left();
        int[] stats = { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst() };
        for (int s : stats) {
            line.add(new WrapLabel(String.valueOf(s), Align.right)).width(UiTheme.size("table.league.stat")).right();
        }
        line.add(new WrapLabel(String.valueOf(r.points()), Align.right)).width(UiTheme.size("table.league.pts")).right();
        return line;
    }
}

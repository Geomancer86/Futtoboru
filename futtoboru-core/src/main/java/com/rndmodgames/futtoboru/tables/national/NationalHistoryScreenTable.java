package com.rndmodgames.futtoboru.tables.national;

import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.internationals.AiWindows;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalHistory;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-23 (D88): one national side's history from {@link NationalHistory}: its record in the career in words and stars
 * (D46), the internationals it played, the caps leaders and scorers, and its honours.
 */
public class NationalHistoryScreenTable extends VisTable {

    public static final String RECORD_NAME = "nat-hist-record";
    public static final String RESULTS_NAME = "nat-hist-results";
    public static final String CAPS_NAME = "nat-hist-caps";
    public static final String SCORERS_NAME = "nat-hist-scorers";
    public static final String HONOURS_NAME = "nat-hist-honours";
    public static final String PRINTED_NAME = "nat-hist-printed";
    /** UXP-30: the primary, the last-meeting line and the empty state of the record card */
    public static final String PRIMARY_NAME = "nat-hist-primary";
    public static final String MEETING_NAME = "nat-hist-meeting";
    public static final String NEXT_NAME = "nat-hist-next";

    private static final String[] FORM_KEYS = { "nat23_form_1", "nat23_form_2", "nat23_form_3", "nat23_form_4",
            "nat23_form_5" };

    private final Game game;
    private final VisTable content = new VisTable(false);
    private MainMenuManager menuManager;

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public NationalHistoryScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** rebuilds the page of {@code country} */
    public void updateDynamicComponents(String country) {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        String side = CallUps.countryName(country);
        content.add(CompetitionUi.title(LanguageModLoader.format("nat23_title", side))).padLeft(pad).padTop(pad).row();
        NationalHistory.Page page = NationalHistory.of(save, country);

        java.time.LocalDate day = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        CardFlow flow = new CardFlow(UiTheme.space("sm")).columnCap(700f);
        flow.with(record(save, country, side, page, day));

        VisTable results = card(RESULTS_NAME, LanguageModLoader.getValue("nat23_results"));
        if (page.results().isEmpty()) {
            line(results, LanguageModLoader.getValue("nat23_no_results"), "text.secondary");
        }
        for (NationalRecord.Entry e : page.results()) {
            NationalUx.row(results, NationalUx.piece(GameFormat.mediumDate(e.day()) + ":", "text.primary"),
                    NationalUx.side(menuManager, e.home()),
                    NationalUx.piece(e.homeGoals() + "-" + e.awayGoals(), "text.primary"),
                    NationalUx.side(menuManager, e.away()),
                    NationalUx.piece("(" + competition(e.competition(), e.day()) + ")", "text.secondary"));
        }
        flow.with(results);

        VisTable caps = card(CAPS_NAME, LanguageModLoader.getValue("nat23_caps"));
        if (page.capsLeaders().isEmpty()) {
            line(caps, LanguageModLoader.getValue("nat23_no_caps"), "text.secondary");
        }
        for (NationalHistory.Man m : page.capsLeaders()) {
            NationalUx.row(caps, EntityLink.toPlayer(menuManager, m.player(), m.name()), NationalUx.piece(
                    com.rndmodgames.futtoboru.engine.internationals.NationalWords.capsAndGoals(m.caps(), m.goals()),
                    "text.primary"));
        }
        flow.with(caps);

        VisTable scorers = card(SCORERS_NAME, LanguageModLoader.getValue("nat23_scorers"));
        if (page.scorers().isEmpty()) {
            line(scorers, LanguageModLoader.getValue("nat23_no_scorers"), "text.secondary");
        }
        for (NationalHistory.Man m : page.scorers()) {
            NationalUx.row(scorers, EntityLink.toPlayer(menuManager, m.player(), m.name()), NationalUx.piece(
                    com.rndmodgames.futtoboru.engine.internationals.NationalWords.goalsInCaps(m.goals(), m.caps()), "text.primary"));
        }
        flow.with(scorers);

        VisTable honours = card(HONOURS_NAME, LanguageModLoader.getValue("nat23_honours"));
        if (page.honours().isEmpty()) {
            line(honours, LanguageModLoader.getValue("nat23_no_honours"), "text.secondary");
        }
        for (NationalHistory.Honour h : page.honours()) {
            line(honours, LanguageModLoader.format(h.won() ? "nat23_won" : "nat23_runner_up", h.competition(), h.year()),
                    "text.primary");
        }
        flow.with(honours);

        // NAT-ARG67: the sourced line-ups printed before today, as history (read-only; no result is kept, D17)
        java.time.LocalDate today = day;
        List<NationalHistory.Printed> printed = today == null ? List.of() : NationalHistory.printed(country, today);
        if (!printed.isEmpty()) {
            VisTable lineups = card(PRINTED_NAME, LanguageModLoader.getValue("nat67_printed"));
            line(lineups, LanguageModLoader.getValue("nat67_printed_note"), "text.secondary");
            for (NationalHistory.Printed p : printed) {
                line(lineups, LanguageModLoader.format("nat67_printed_line", GameFormat.mediumDate(p.date()),
                        p.opponent(), competition(p.competition(), p.date()), String.join(", ", p.xi())), "text.primary");
            }
            flow.with(lineups);
        }
        content.add(flow).padLeft(pad).padTop(UiTheme.space("md")).left().growX().row();
        content.add().height(UiTheme.space("lg")).row();
    }

    /** UXP-30: the record in words and stars, the next opponent and the last meeting with it, the one button */
    private VisTable record(SaveGame save, String country, String side, NationalHistory.Page page, java.time.LocalDate day) {
        VisTable record = card(RECORD_NAME, LanguageModLoader.getValue("nat23_record"));
        if (page.played() == 0) {
            record.add(new EmptyState(LanguageModLoader.format("nat23_none", side),
                    LanguageModLoader.getValue("uxp30_hist_none_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("uxp30_hist_none_go"),
                    () -> menuManager.setActiveMainScreen(GameScreenId.NATIONAL_DESK))).left().row();
        } else {
            String word = LanguageModLoader.getValue(FORM_KEYS[page.formBand() - 1]);
            line(record, PerceptionStars.withText(word, PerceptionStars.whole(page.formBand())), "text.primary");
            line(record, LanguageModLoader.format("nat23_tally", page.played(), page.won(), page.drawn(), page.lost(),
                    page.goalsFor(), page.goalsAgainst()), "text.secondary");
        }
        CallUps.Fixture next = day == null ? null : nextFixture(save, country, day);
        if (next == null) {
            line(record, LanguageModLoader.getValue("uxp30_hist_no_next"), "text.secondary");
            return record;
        }
        String opponent = country.equals(next.home()) ? next.away() : next.home();
        VisLabel when = NationalUx.piece(LanguageModLoader.format("uxp30_hist_next", GameFormat.mediumDate(next.date())),
                "text.primary");
        when.setName(NEXT_NAME);
        NationalUx.row(record, when, NationalUx.side(menuManager, opponent));
        VisLabel meeting = NationalUx.prose(meeting(save, country, opponent, day), "text.secondary");
        meeting.setName(MEETING_NAME);
        record.add(meeting).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        if (menuManager != null) {
            record.add(NationalUx.primary(PRIMARY_NAME, LanguageModLoader.format("uxp30_hist_go",
                    CallUps.countryName(opponent)), () -> {
                        menuManager.setSelectedNationalSide(opponent);
                        menuManager.setActiveMainScreen(GameScreenId.NATIONAL_HISTORY);
                    })).left().row();
        }
        return record;
    }

    /** the side's next fixture from the day: the sourced ones and the arranged friendlies */
    static CallUps.Fixture nextFixture(SaveGame save, String country, java.time.LocalDate day) {
        CallUps.Fixture best = null;
        List<CallUps.Fixture> all = new java.util.ArrayList<>(CallUps.current());
        if (save != null) {
            all.addAll(save.getArrangedFriendlies());
        }
        for (CallUps.Fixture f : all) {
            if ((country.equals(f.home()) || country.equals(f.away())) && !f.date().isBefore(day)
                    && (best == null || f.date().isBefore(best.date()))
                    && (f.id() == null || !NationalRecord.has(save, f.id()))) {
                best = f;
            }
        }
        return best;
    }

    /** the last meeting of the two: the career's record, else a printed line-up, else the plain absence */
    static String meeting(SaveGame save, String country, String opponent, java.time.LocalDate day) {
        NationalRecord.Entry last = null;
        for (NationalRecord.Entry e : NationalRecord.all(save)) {
            if ((country.equals(e.home()) && opponent.equals(e.away())) || (country.equals(e.away()) && opponent.equals(e.home()))) {
                last = e;
            }
        }
        if (last != null) {
            return LanguageModLoader.format("uxp30_hist_last", GameFormat.mediumDate(last.day()),
                    CallUps.countryName(last.home()), last.homeGoals(), last.awayGoals(), CallUps.countryName(last.away()));
        }
        String name = CallUps.countryName(opponent);
        for (NationalHistory.Printed p : NationalHistory.printed(country, day)) {
            if (name.equals(p.opponent())) {
                return LanguageModLoader.format("uxp30_hist_printed", GameFormat.mediumDate(p.date()), name);
            }
        }
        return LanguageModLoader.format("uxp30_hist_never", CallUps.countryName(country), name);
    }

    private static String competition(String c, java.time.LocalDate day) {
        return c == null || c.isBlank() ? LanguageModLoader.getValue("nat_desk_friendly")
                : AiWindows.KIND_FRIENDLY.equals(c) ? LanguageModLoader.getValue("nat_desk_friendly")
                        : AiWindows.KIND_TOUR.equals(c) ? LanguageModLoader.getValue("nat_desk_tour") : NationalUx.competitionName(c, day);
    }

    private static VisTable card(String name, String heading) {
        return NationalUx.card(name, heading);
    }

    private static void line(VisTable card, String text, String color) {
        NationalUx.line(card, text, color);
    }
}

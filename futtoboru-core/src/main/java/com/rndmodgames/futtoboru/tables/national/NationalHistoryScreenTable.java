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

    private static final String[] FORM_KEYS = { "nat23_form_1", "nat23_form_2", "nat23_form_3", "nat23_form_4",
            "nat23_form_5" };

    private final Game game;
    private final VisTable content = new VisTable(false);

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

        VisTable record = card(RECORD_NAME, LanguageModLoader.getValue("nat23_record"));
        if (page.played() == 0) {
            line(record, LanguageModLoader.format("nat23_none", side), "text.secondary");
        } else {
            String word = LanguageModLoader.getValue(FORM_KEYS[page.formBand() - 1]);
            line(record, PerceptionStars.withText(word, PerceptionStars.whole(page.formBand())), "text.primary");
            line(record, LanguageModLoader.format("nat23_tally", page.played(), page.won(), page.drawn(), page.lost(),
                    page.goalsFor(), page.goalsAgainst()), "text.secondary");
        }
        add(record, pad);

        VisTable results = card(RESULTS_NAME, LanguageModLoader.getValue("nat23_results"));
        if (page.results().isEmpty()) {
            line(results, LanguageModLoader.getValue("nat23_no_results"), "text.secondary");
        }
        for (NationalRecord.Entry e : page.results()) {
            line(results, LanguageModLoader.format("nat_desk_result", GameFormat.mediumDate(e.day()),
                    CallUps.countryName(e.home()), e.homeGoals(), e.awayGoals(), CallUps.countryName(e.away()),
                    competition(e.competition())), "text.primary");
        }
        add(results, pad);

        VisTable caps = card(CAPS_NAME, LanguageModLoader.getValue("nat23_caps"));
        if (page.capsLeaders().isEmpty()) {
            line(caps, LanguageModLoader.getValue("nat23_no_caps"), "text.secondary");
        }
        for (NationalHistory.Man m : page.capsLeaders()) {
            line(caps, LanguageModLoader.format(m.caps() == 1 ? "nat23_man_one" : "nat23_man", m.name(), m.caps(),
                    m.goals()), "text.primary");
        }
        add(caps, pad);

        VisTable scorers = card(SCORERS_NAME, LanguageModLoader.getValue("nat23_scorers"));
        if (page.scorers().isEmpty()) {
            line(scorers, LanguageModLoader.getValue("nat23_no_scorers"), "text.secondary");
        }
        for (NationalHistory.Man m : page.scorers()) {
            line(scorers, LanguageModLoader.format("nat23_scorer", m.name(), m.goals(), m.caps()), "text.primary");
        }
        add(scorers, pad);

        VisTable honours = card(HONOURS_NAME, LanguageModLoader.getValue("nat23_honours"));
        if (page.honours().isEmpty()) {
            line(honours, LanguageModLoader.getValue("nat23_no_honours"), "text.secondary");
        }
        for (NationalHistory.Honour h : page.honours()) {
            line(honours, LanguageModLoader.format(h.won() ? "nat23_won" : "nat23_runner_up", h.competition(), h.year()),
                    "text.primary");
        }
        add(honours, pad);

        // NAT-ARG67: the sourced line-ups printed before today, as history (read-only; no result is kept, D17)
        java.time.LocalDate today = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        List<NationalHistory.Printed> printed = today == null ? List.of() : NationalHistory.printed(country, today);
        if (!printed.isEmpty()) {
            VisTable lineups = card(PRINTED_NAME, LanguageModLoader.getValue("nat67_printed"));
            line(lineups, LanguageModLoader.getValue("nat67_printed_note"), "text.secondary");
            for (NationalHistory.Printed p : printed) {
                line(lineups, LanguageModLoader.format("nat67_printed_line", GameFormat.mediumDate(p.date()),
                        p.opponent(), competition(p.competition()), String.join(", ", p.xi())), "text.primary");
            }
            add(lineups, pad);
        }
        content.add().height(UiTheme.space("lg")).row();
    }

    private void add(VisTable card, float pad) {
        content.add(card).padLeft(pad).padTop(UiTheme.space("md")).left().row();
    }

    private static String competition(String c) {
        return c == null || c.isBlank() ? LanguageModLoader.getValue("nat_desk_friendly")
                : AiWindows.KIND_FRIENDLY.equals(c) ? LanguageModLoader.getValue("nat_desk_friendly")
                        : AiWindows.KIND_TOUR.equals(c) ? LanguageModLoader.getValue("nat_desk_tour") : c;
    }

    private static VisTable card(String name, String heading) {
        VisTable card = new VisTable(true);
        card.setName(name);
        card.top().left();
        card.add(CompetitionUi.heading(heading)).growX().left().row();
        return card;
    }

    private static void line(VisTable card, String text, String color) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        card.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("md")).row();
    }
}

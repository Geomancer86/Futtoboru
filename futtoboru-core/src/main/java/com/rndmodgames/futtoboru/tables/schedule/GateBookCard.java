package com.rndmodgames.futtoboru.tables.schedule;

import java.math.BigDecimal;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.recruitment.ListControls;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FC-01c: the gate book on the Schedule screen: for each friendly of the club, newest first, the expected gate fixed
 * at agreement and, once played, what was taken, what the visitors were paid and the net. Reads {@link GateBook}
 * only; the screen changes nothing. QOL-13: League and Cup gates are in the book too; a click on Date or Gate sorts
 * it, a competition box filters it (the shared {@link ListControls}, the data work {@link GateBookData}).
 */
final class GateBookCard {

    private GateBookCard() {
    }

    /**
     * GATE-01: the admission steps, one line per kind of match, each with the expected gate at the price now charged.
     * A click on a step is the choice; {@code refresh} redraws the screen. Building the card changes nothing.
     */
    private static void addPrices(VisTable card, SaveGame save, Club club, Runnable refresh) {
        if (save == null || save.getGameDate() == null || club == null || club.getId() == null) {
            return;
        }
        VisLabel hint = small(LanguageModLoader.getValue("gate_price_hint"), "text.muted");
        card.add(hint).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        // FAN-02: why the gates run over or under the usual sale (the supporters' mood, as word and stars)
        VisLabel crowd = small(com.rndmodgames.futtoboru.engine.fans.Supporters.gateLine(club), "text.secondary");
        crowd.setName("gate-crowd");
        card.add(crowd).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        java.time.LocalDate today = save.getGameDate().toLocalDate();
        ClubEconomy economy = ClubEconomies.of(save, club, today);
        double[] steps = economy.getAdmissionSteps();
        // PRICE-AI: the committee may be handed the gate; while it holds it the prices are set by rule, not by hand
        boolean committeePrices = addCommittee(card, save, club, refresh);
        int[] kinds = { Match.LEAGUE_MATCH, Match.CUP_MATCH, Match.FRIENDLY_MATCH };
        String[] names = { "gate_price_league", "gate_price_cup", "gate_price_friendly" };
        for (int i = 0; i < kinds.length; i++) {
            int kind = kinds[i];
            double pence = GatePrice.pence(club, economy, kind);
            VisTable line = new VisTable();
            line.defaults().left();
            VisTextButton less = MonthView.button("gate_price_less", () -> {
                GatePrice.step(save, club, kind, -1, today);
                refresh.run();
            });
            less.setDisabled(refresh == null || committeePrices || pence <= steps[0]);
            com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(less, committeePrices ? "tip_help_gate_committee_prices"
                    : "tip_help_gate_price_lowest", "tip_ux_gate_price_less"); // HELP-CTX-02
            VisTextButton more = MonthView.button("gate_price_more", () -> {
                GatePrice.step(save, club, kind, 1, today);
                refresh.run();
            });
            more.setDisabled(refresh == null || committeePrices || pence >= steps[steps.length - 1]);
            com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(more, committeePrices ? "tip_help_gate_committee_prices"
                    : "tip_help_gate_price_highest", "tip_ux_gate_price_more"); // HELP-CTX-02
            line.add(less).padRight(UiTheme.space("xs"));
            line.add(more).padRight(UiTheme.space("xs"));
            String price = priceText(club, economy, kind, false, today, pence);
            VisLabel text = new WrapLabel(LanguageModLoader.format("gate_price_row",
                    LanguageModLoader.getValue(names[i]), price, GateBook.describe(GateBook.forecastKind(save, club, kind))),
                    UiTheme.style("label.small"));
            text.setWrap(true);
            com.rndmodgames.futtoboru.ui.FillerMark.source(text, economy.getConfidence(), economy.getSources()); // FILLER-MARK
            line.add(text).growX().minWidth(UiTheme.space("none"));
            card.add(line).growX().padBottom(UiTheme.space("xs")).row();
        }
        String[] dearer = new String[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            dearer[i] = priceText(club, economy, kinds[i], true, today, GatePrice.occasionPence(club, economy, kinds[i]));
        }
        // GATE-02: the holiday and Cup step is the player's choice (on by default, as at every AI club)
        boolean on = GatePrice.occasionStep(club);
        VisTable occasion = new VisTable();
        occasion.defaults().left();
        VisTextButton toggle = MonthView.button(on ? "gate_occasion_off" : "gate_occasion_on", () -> {
            GatePrice.setOccasionStep(club, !on);
            refresh.run();
        });
        toggle.setName("gate-occasion");
        toggle.setDisabled(refresh == null);
        occasion.add(toggle).padRight(UiTheme.space("xs"));
        VisLabel occasionText = small(on ? LanguageModLoader.format("gate_price_occasion", dearer[0], dearer[1], dearer[2])
                : LanguageModLoader.getValue("gate_occasion_none"), "text.muted");
        occasion.add(occasionText).growX().minWidth(UiTheme.space("none"));
        card.add(occasion).growX().padBottom(UiTheme.space("xs")).row();
        // GATE-02: the season-ticket holders, who pay nothing more at the League gate
        VisLabel tickets = small(com.rndmodgames.futtoboru.engine.finances.SeasonTickets.line(club, today), "text.secondary");
        tickets.setName("gate-tickets");
        com.rndmodgames.futtoboru.ui.FillerMark.source(tickets, economy.getConfidence(), economy.getSources()); // FILLER-MARK
        card.add(tickets).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
    }

    /**
     * PRICE-AI: the "Let the committee set admission prices" toggle and its goal. On, the committee prices each home
     * match by rule (fill the ground / best gate) and the manual steps are read-only; off restores manual pricing.
     *
     * @return true when the committee now holds the gate (the manual steps are disabled)
     */
    private static boolean addCommittee(VisTable card, SaveGame save, Club club, Runnable refresh) {
        boolean on = AdmissionDelegate.isDelegated(save, club);
        AdmissionDelegate.Goal goal = AdmissionDelegate.goalOf(club);
        VisTable row = new VisTable();
        row.defaults().left();
        VisTextButton toggle = MonthView.button(on ? "price_ai_off" : "price_ai_on", () -> {
            if (on) {
                AdmissionDelegate.takeBack(save, club);
            } else {
                AdmissionDelegate.delegate(save, club, AdmissionDelegate.goalOf(club), save.getGameDate());
            }
            refresh.run();
        });
        toggle.setName("gate-ai");
        toggle.setDisabled(refresh == null);
        row.add(toggle).padRight(UiTheme.space("xs"));
        if (on) {
            java.util.List<String> goals = java.util.List.of(LanguageModLoader.getValue("price_ai_goal_fill"),
                    LanguageModLoader.getValue("price_ai_goal_best"));
            int index = goal == AdmissionDelegate.Goal.FILL_GROUND ? 0 : 1;
            VisTable bar = ListControls.bar();
            ListControls.choice(bar, "price_ai_goal_label", goals, index,
                    i -> AdmissionDelegate.delegate(save, club,
                            i == 0 ? AdmissionDelegate.Goal.FILL_GROUND : AdmissionDelegate.Goal.BEST_GATE,
                            save.getGameDate()),
                    refresh != null ? refresh : () -> { });
            row.row(); // FIX-FITPANE: the goal under the toggle; beside it the row ran 22 px past the 340 column
            row.add(bar).left();
        }
        card.add(row).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        if (on) {
            VisLabel note = small(LanguageModLoader.getValue(
                    goal == AdmissionDelegate.Goal.FILL_GROUND ? "price_ai_note_fill" : "price_ai_note_best"),
                    "text.muted");
            note.setName("gate-ai-note");
            card.add(note).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        }
        return on;
    }

    /**
     * FIX-ECORATE: the admission as the gate charges it: from 1946 the country's dated table in the club's money,
     * before it the club's pence step ("2d")
     */
    static String priceText(com.rndmodgames.futtoboru.data.Club club, ClubEconomy economy, int kind, boolean occasion,
            java.time.LocalDate today, double pence) {
        java.math.BigDecimal table = GatePrice.kindTablePounds(club, economy, kind, occasion, today);
        if (table != null) {
            return com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club,
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, table, today));
        }
        return LanguageModLoader.format("gate_price_pence", penceText(pence));
    }

    private static String penceText(double pence) {
        return pence == Math.rint(pence) ? Long.toString((long) pence) : Double.toString(pence);
    }

    /**
     * QOL-13: the gate book's sort (date, gate) and competition filter, kept by the Schedule screen for the session.
     */
    static final class View {
        final ListControls<GateBookData.Column> sort = new ListControls<>(GateBookData.Column.DATE,
                GateBookData::defaultDescending, false);
        /** the competition shown, null = every one */
        String competition;
    }

    /** QOL-13: the competition a line of the book belongs to, as the filter names it. */
    static String competitionOf(SaveGame save, GateBook.Row row) {
        String name = row.friendly() || save == null ? null : HomeDashboard.competitionName(save, row.competitionId());
        return name != null ? name : LanguageModLoader.getValue(row.friendly() ? "list_filter_friendly" : "unknown");
    }

    /**
     * QOL-13: every competition the club plays this season (its fixtures, played or to come) and friendlies: the
     * filter offers a cup before its first home gate, and then says the book has none.
     */
    private static List<String> competitionsOf(SaveGame save, Club club) {
        List<String> out = new ArrayList<>();
        List<Match> all = new ArrayList<>(club.getScheduledMatches());
        all.addAll(club.getPlayedMatches());
        for (Match m : all) {
            if (m != null && !FriendlyArranger.isFriendly(m) && m.getCompetitionId() != null) {
                String name = HomeDashboard.competitionName(save, m.getCompetitionId());
                if (name != null && !out.contains(name)) {
                    out.add(name);
                }
            }
        }
        out.add(LanguageModLoader.getValue("list_filter_friendly"));
        return out;
    }

    static VisTable build(SaveGame save, Club club, ShellSkin skin, Runnable refresh, View view) {
        VisTable card = MonthView.card("gate_book_title", skin);
        addPrices(card, save, club, refresh);
        GateBook.Page page = GateBook.of(save, club);
        if (page.rows().isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("gate_book_empty"), UiTheme.style("label.small"));
            none.setColor(UiTheme.color("text.muted"));
            card.add(none).left().row();
            return card;
        }
        List<GateBookData.Row<GateBook.Row>> all = new ArrayList<>();
        for (GateBook.Row row : page.rows()) {
            BigDecimal gate = row.gate();
            all.add(new GateBookData.Row<>(row, row.date(),
                    gate == null ? 0 : gate.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValue(),
                    competitionOf(save, row)));
        }
        Runnable redraw = refresh != null ? refresh : () -> { };
        // QOL-13: the filter row (competition) and the sortable headings over the lines
        List<String> competitions = competitionsOf(save, club);
        for (String c : GateBookData.competitions(all)) {
            if (!competitions.contains(c)) {
                competitions.add(c);
            }
        }
        if (view.competition != null && !competitions.contains(view.competition)) {
            view.competition = null;
        }
        List<String> names = new ArrayList<>();
        names.add(LanguageModLoader.getValue("list_filter_every_competition"));
        names.addAll(competitions);
        VisTable bar = ListControls.bar();
        VisSelectBox<String> box = ListControls.choice(bar, "list_filter_competition", names,
                view.competition == null ? 0 : competitions.indexOf(view.competition) + 1,
                i -> view.competition = i == 0 ? null : competitions.get(i - 1), redraw);
        bar.getCell(box).width(UiTheme.size("col.label"));
        card.add(bar).left().padBottom(UiTheme.space("xs")).row();
        VisTable heads = new VisTable(true);
        heads.add(view.sort.heading("history_date", GateBookData.Column.DATE, redraw)).left();
        heads.add(view.sort.heading("gate_book_col_gate", GateBookData.Column.GATE, redraw)).left()
                .padLeft(UiTheme.space("md"));
        card.add(heads).left().padBottom(UiTheme.space("xs")).row();
        List<GateBookData.Row<GateBook.Row>> shown = GateBookData.apply(all, view.sort.column(),
                view.sort.descending(), view.competition);
        if (shown.isEmpty()) {
            card.add(ListControls.noneLine("gate_book_filter_none")).growX().minWidth(UiTheme.space("none")).row();
            return card;
        }
        for (GateBookData.Row<GateBook.Row> r : shown.subList(0, Math.min(shown.size(), GateBook.MAX_ROWS))) {
            GateBook.Row row = r.ref();
            VisTable lines = new VisTable();
            lines.defaults().left();
            VisLabel head = new WrapLabel(row.friendly()
                    ? LanguageModLoader.format(row.home() ? "gate_book_head_home" : "gate_book_head_away",
                            FriendlyArranger.formatDate(row.date()), row.opponent())
                    : LanguageModLoader.format("gate_book_head_competition", FriendlyArranger.formatDate(row.date()),
                            row.opponent(), r.competition()));
            head.setName("gate-line");
            head.setWrap(true);
            lines.add(head).growX().minWidth(UiTheme.space("none")).row();
            if (row.gala()) { // GALA-01: the day's cost and what its bonus brought, booked apart from the gate
                VisLabel gala = small(GateBook.galaLine(row), "text.muted");
                gala.setName("gate-gala");
                lines.add(gala).growX().minWidth(UiTheme.space("none")).row();
            }
            // FRIENDLY-MOTIVE: the one-line reason the committee arranged this friendly, naming the motive
            Match fixture = matchById(club, row.matchId());
            if (fixture != null && fixture.getMotiveWhyKey() != null) {
                VisLabel why = small(LanguageModLoader.getValue(fixture.getMotiveWhyKey()), "text.muted");
                why.setName("gate-motive");
                lines.add(why).growX().minWidth(UiTheme.space("none")).row();
            }
            if (row.expected() != null && row.home()) {
                lines.add(small(GateBook.describe(row.expected()), "text.secondary")).growX()
                        .minWidth(UiTheme.space("none")).row();
            }
            if (row.played() && row.home() && row.charged() != null) {
                lines.add(small(LanguageModLoader.format("gate_price_charged", Money.format(row.charged())),
                        "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
                // FIX-REV88-E (REV88-09): the sum is gross of the visitors' share, net of what never reached the till
                lines.add(small(LanguageModLoader.format("gate_sum_basis", com.rndmodgames.futtoboru.engine.finances.SeasonForecast
                        .gateBasis(club, row.date().toLocalDate()).toArray()), "text.secondary")).growX()
                        .minWidth(UiTheme.space("none")).row();
            }
            if (row.played() && !row.friendly()) {
                lines.add(small(LanguageModLoader.format("gate_book_taken", Money.format(row.taken())),
                        "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
            } else if (row.played()) {
                String text = row.home()
                        ? LanguageModLoader.format("gate_book_played", Money.format(row.taken()),
                                Money.format(row.visitors()), Money.format(row.net()))
                        : LanguageModLoader.format("gate_book_played_away", Money.format(row.net()));
                lines.add(small(text, "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
            }
            String leak = GateLeakCard.rowLine(club, row); // GRD-02: paid at the gate v counted
            if (leak != null) {
                lines.add(small(leak, "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
            }
            card.add(lines).growX().padBottom(UiTheme.space("xs")).row();
        }
        return card;
    }

    /** FRIENDLY-MOTIVE: the club's match of this id, from its scheduled then played lists, or null. */
    private static Match matchById(Club club, Long id) {
        if (club == null || id == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m != null && id.equals(m.getId())) {
                return m;
            }
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && id.equals(m.getId())) {
                return m;
            }
        }
        return null;
    }

    private static VisLabel small(String text, String colour) {
        VisLabel label = new WrapLabel(text, UiTheme.style("label.small"));
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }
}

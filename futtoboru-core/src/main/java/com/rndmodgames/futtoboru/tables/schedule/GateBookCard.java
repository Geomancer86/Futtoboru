package com.rndmodgames.futtoboru.tables.schedule;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FC-01c: the gate book on the Schedule screen: for each friendly of the club, newest first, the expected gate fixed
 * at agreement and, once played, what was taken, what the visitors were paid and the net. Reads {@link GateBook}
 * only; the screen changes nothing.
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
        java.time.LocalDate today = save.getGameDate().toLocalDate();
        ClubEconomy economy = ClubEconomies.of(save, club, today);
        double[] steps = economy.getAdmissionSteps();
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
            less.setDisabled(refresh == null || pence <= steps[0]);
            VisTextButton more = MonthView.button("gate_price_more", () -> {
                GatePrice.step(save, club, kind, 1, today);
                refresh.run();
            });
            more.setDisabled(refresh == null || pence >= steps[steps.length - 1]);
            line.add(less).padRight(UiTheme.space("xs"));
            line.add(more).padRight(UiTheme.space("xs"));
            String price = LanguageModLoader.format("gate_price_pence", penceText(pence));
            VisLabel text = new VisLabel(LanguageModLoader.format("gate_price_row",
                    LanguageModLoader.getValue(names[i]), price, GateBook.describe(GateBook.forecastKind(save, club, kind))),
                    UiTheme.style("label.small"));
            text.setWrap(true);
            line.add(text).growX().minWidth(UiTheme.space("none"));
            card.add(line).growX().padBottom(UiTheme.space("xs")).row();
        }
        String[] dearer = new String[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            dearer[i] = LanguageModLoader.format("gate_price_pence", penceText(GatePrice.occasionPence(club, economy, kinds[i])));
        }
        card.add(small(LanguageModLoader.format("gate_price_occasion", dearer[0], dearer[1], dearer[2]), "text.muted"))
                .growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
    }

    private static String penceText(double pence) {
        return pence == Math.rint(pence) ? Long.toString((long) pence) : Double.toString(pence);
    }

    static VisTable build(SaveGame save, Club club, ShellSkin skin, Runnable refresh) {
        VisTable card = MonthView.card("gate_book_title", skin);
        addPrices(card, save, club, refresh);
        GateBook.Page page = GateBook.of(save, club);
        if (page.rows().isEmpty()) {
            VisLabel none = new VisLabel(LanguageModLoader.getValue("gate_book_empty"), UiTheme.style("label.small"));
            none.setColor(UiTheme.color("text.muted"));
            card.add(none).left().row();
            return card;
        }
        for (GateBook.Row row : page.rows()) {
            VisTable lines = new VisTable();
            lines.defaults().left();
            VisLabel head = new VisLabel(LanguageModLoader.format(
                    row.home() ? "gate_book_head_home" : "gate_book_head_away",
                    FriendlyArranger.formatDate(row.date()), row.opponent()));
            head.setWrap(true);
            lines.add(head).growX().minWidth(UiTheme.space("none")).row();
            if (row.expected() != null && row.home()) {
                lines.add(small(GateBook.describe(row.expected()), "text.secondary")).growX()
                        .minWidth(UiTheme.space("none")).row();
            }
            if (row.played() && row.home() && row.charged() != null) {
                lines.add(small(LanguageModLoader.format("gate_price_charged", Money.format(row.charged())),
                        "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
            }
            if (row.played()) {
                String text = row.home()
                        ? LanguageModLoader.format("gate_book_played", Money.format(row.taken()),
                                Money.format(row.visitors()), Money.format(row.net()))
                        : LanguageModLoader.format("gate_book_played_away", Money.format(row.net()));
                lines.add(small(text, "text.secondary")).growX().minWidth(UiTheme.space("none")).row();
            }
            card.add(lines).growX().padBottom(UiTheme.space("xs")).row();
        }
        return card;
    }

    private static VisLabel small(String text, String colour) {
        VisLabel label = new VisLabel(text, UiTheme.style("label.small"));
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }
}

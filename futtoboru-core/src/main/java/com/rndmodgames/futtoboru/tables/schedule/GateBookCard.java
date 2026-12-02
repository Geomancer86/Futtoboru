package com.rndmodgames.futtoboru.tables.schedule;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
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

    static VisTable build(SaveGame save, Club club, ShellSkin skin) {
        VisTable card = MonthView.card("gate_book_title", skin);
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

package com.rndmodgames.futtoboru.tables.history;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.history.OfficialsHistory;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REF-02 (D68): the read-only list of real match officials, one wrapped line a man and season, in words: who, his role,
 * the county FA when printed, and the matches the papers printed for him. Shared by the history screen ("Officials of the
 * season") and the page of a man who is also a person in the game. History only (D17): nothing here reaches a match.
 */
public final class OfficialsView {

    /** most matches written out on one line; the rest are counted ("and 3 more") */
    static final int MATCHES_SHOWN = 4;

    private OfficialsView() {
    }

    /**
     * @param rows the official-season rows
     * @param bySeason true on a person's page (each line starts with the season), false on a season's list (with the name)
     */
    public static VisTable list(List<OfficialsHistory> rows, boolean bySeason) {
        VisTable table = new VisTable(true);
        table.top().left();
        for (OfficialsHistory h : rows) {
            VisLabel line = new WrapLabel(line(h, bySeason));
            line.setWrap(true);
            line.setColor(UiTheme.color("text.primary"));
            table.add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            if (!h.matches().isEmpty()) {
                VisLabel matches = new WrapLabel(matches(h));
                matches.setWrap(true);
                matches.setColor(UiTheme.color("text.secondary"));
                table.add(matches).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
            }
        }
        return table;
    }

    /** "Mr Armitt of Leek, referee (Cheshire Association)" or, by season, "1892-93: referee (Cheshire Association)" */
    static String line(OfficialsHistory h, boolean bySeason) {
        String role = LanguageModLoader.getValue(roleKey(h.role()));
        String who = h.place() == null ? h.name() : LanguageModLoader.format("off_name_place", h.name(), h.place());
        String text = bySeason ? LanguageModLoader.format("off_line_season", h.season(), role)
                : LanguageModLoader.format("off_line_name", who, role);
        return h.association() == null ? text : LanguageModLoader.format("off_with_association", text, h.association());
    }

    /** the bundle key of a role word (literal keys, so the key guard sees them) */
    static String roleKey(String role) {
        switch (role) {
        case "referee":
            return "off_role_referee";
        case "umpire":
            return "off_role_umpire";
        default:
            return "off_role_linesman";
        }
    }

    /** the matches printed for him: the first few as "15 Oct 1892 West Bromwich Albion v Everton", then a count */
    static String matches(OfficialsHistory h) {
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < Math.min(MATCHES_SHOWN, h.matches().size()); i++) {
            OfficialsHistory.Match m = h.matches().get(i);
            shown.add(LanguageModLoader.format("off_match", date(m.date()), m.home(), m.away()));
        }
        String list = String.join("; ", shown);
        int more = h.matches().size() - shown.size();
        return more > 0 ? LanguageModLoader.format("off_matches_more", list, more) : LanguageModLoader.format("off_matches", list);
    }

    private static String date(String iso) {
        try {
            return GameFormat.mediumDate(LocalDate.parse(iso));
        } catch (DateTimeParseException | NullPointerException e) {
            return iso == null ? "?" : iso;
        }
    }
}

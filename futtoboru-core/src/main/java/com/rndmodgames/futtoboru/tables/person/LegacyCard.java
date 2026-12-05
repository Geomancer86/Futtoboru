package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.career.Honours;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-10: the secretary's legacy, read-only rows for any secretary (D31): his honours (titles, cups, promotions and
 * the testimonial of a club's committee), the longest-serving secretaries of his club, and the longest in the game.
 * Rows go into a card the caller owns (the profile card, the player's career card).
 */
public final class LegacyCard {

    /** honours listed on a page, and men in each longest-serving list */
    static final int LINES = 5;
    static final int TOP = 3;

    private LegacyCard() {
    }

    /** "1889-90: won the League with Preston North End" */
    static String honourLine(Honours.Honour h) {
        String club = h.club().isEmpty() ? PersonDisplay.unknown() : h.club();
        String key = switch (h.kind()) {
            case Honours.TITLE -> "legacy_honour_title";
            case Honours.CUP -> "legacy_honour_cup";
            case Honours.PROMOTION -> "legacy_honour_promotion";
            default -> "legacy_honour_testimonial";
        };
        return LanguageModLoader.format(key, Season.label(h.year()), club);
    }

    /** "Harry Jones, 9 seasons at Preston North End (1888-89 to now)" */
    static String tenureLine(Honours.Tenure t, boolean showClub) {
        String name = t.man() == null ? "" : ((t.man().getName() == null ? "" : t.man().getName()) + " "
                + (t.man().getLastname() == null ? "" : t.man().getLastname())).trim();
        String years = t.running() ? LanguageModLoader.format("sp_spell_since", Season.label(t.from()))
                : LanguageModLoader.format("sp_spell_years", Season.label(t.from()),
                        Season.label(t.from() + t.seasons() - 1));
        return LanguageModLoader.format(showClub ? "legacy_tenure_club" : "legacy_tenure", name.isEmpty()
                ? PersonDisplay.unknown() : name, t.seasons(), t.club(), years);
    }

    /** the honours block: counts, the latest lines and a line saying so when there are none */
    public static void honours(VisTable card, Person man, float wrap) {
        card.add(Cards.titleLabel(LanguageModLoader.getValue("legacy_honours"))).left().colspan(2).row();
        List<Honours.Honour> rows = Honours.rows(man);
        if (rows.isEmpty()) {
            Cards.paragraph(card, LanguageModLoader.getValue("legacy_honours_none"), wrap).colspan(2);
            card.row();
            return;
        }
        Cards.pair(card, LanguageModLoader.getValue("legacy_honours_count"),
                new WrapLabel(LanguageModLoader.format("legacy_honours_total",
                        GameFormat.integer(Honours.count(man, Honours.TITLE)),
                        GameFormat.integer(Honours.count(man, Honours.CUP)),
                        GameFormat.integer(Honours.count(man, Honours.PROMOTION)))));
        for (Honours.Honour h : rows.subList(0, Math.min(LINES, rows.size()))) {
            Cards.paragraph(card, honourLine(h), wrap).colspan(2);
            card.row();
        }
    }

    /** the longest-serving block: at {@code club} (when he has one) and in the game */
    public static void longest(VisTable card, SaveGame save, Club club, float wrap) {
        card.add(Cards.titleLabel(LanguageModLoader.getValue("legacy_longest"))).left().colspan(2)
                .padTop(UiTheme.space("xs")).row();
        if (club != null) {
            card.add(new WrapLabel(LanguageModLoader.format("legacy_longest_at", club.getName()))).left().colspan(2).row();
            List<Honours.Tenure> at = Honours.longestAt(save, club, TOP);
            if (at.isEmpty()) {
                Cards.paragraph(card, LanguageModLoader.getValue("legacy_longest_none"), wrap).colspan(2);
                card.row();
            }
            for (Honours.Tenure t : at) {
                Cards.paragraph(card, tenureLine(t, false), wrap).colspan(2);
                card.row();
            }
        }
        card.add(new WrapLabel(LanguageModLoader.getValue("legacy_longest_world"))).left().colspan(2).row();
        for (Honours.Tenure t : Honours.longestWorld(save, TOP)) {
            Cards.paragraph(card, tenureLine(t, true), wrap).colspan(2);
            card.row();
        }
    }
}

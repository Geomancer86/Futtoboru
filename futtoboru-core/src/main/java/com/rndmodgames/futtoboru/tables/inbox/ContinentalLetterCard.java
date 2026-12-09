package com.rndmodgames.futtoboru.tables.inbox;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.ContinentalCups;
import com.rndmodgames.futtoboru.engine.cup.ContinentalPress;
import com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-15 (D46): the block under a continental entry letter (the competition, the why line, the field) and under a
 * draw letter (the opponent's card: club, country, strength in a word with stars, last season's honours, the legs).
 */
public final class ContinentalLetterCard {

    public static final String TABLE_NAME = "continental-letter";

    private ContinentalLetterCard() {
    }

    /** @return the block of this letter, or null when it is neither an entry letter nor a draw letter with a tie */
    public static VisTable of(SaveGame game, Message letter) {
        if (game == null || letter == null) {
            return null;
        }
        if (ContinentalPress.MSG_ENTRY.equals(letter.getMessageType())) {
            return entry(game, letter);
        }
        if (ContinentalPress.MSG_DRAW.equals(letter.getMessageType())) {
            return draw(game, letter);
        }
        return null;
    }

    private static VisTable entry(SaveGame game, Message letter) {
        CompetitionEdition e = ContinentalPress.editionOf(game, letter);
        if (e == null) {
            return null;
        }
        VisTable t = table();
        row(t, LanguageModLoader.getValue("cont15_card_entry"), e.getName(), "cont-entry-name");
        line(t, LanguageModLoader.getValue("cont15_card_why"), ContinentalPress.whyOf(letter), "cont-entry-why");
        row(t, LanguageModLoader.getValue("cont15_card_field"), LanguageModLoader.format("cont15_card_field_value",
                GameFormat.integer(e.getParticipantClubsIds().size())), "cont-entry-field");
        return t;
    }

    private static VisTable draw(SaveGame game, Message letter) {
        Match first = ContinentalPress.tieOf(game, letter);
        Competition comp = first != null ? ContinentalCalendar.competitionOf(game, first.getCompetitionId()) : null;
        ContinentalCompetitions data = ContinentalCups.data();
        ContinentalCompetitions.Competition c = comp != null && data != null ? data.get(comp.getDataId()) : null;
        if (c == null) {
            return null;
        }
        ContinentalPress.Opponent o = ContinentalPress.opponent(game, first, c);
        VisTable t = table();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("cont15_card_title"));
        title.setColor(UiTheme.color("text.secondary"));
        t.add(title).left().colspan(3).row();
        row(t, LanguageModLoader.getValue("cont15_card_name"), o.club().getName(), "cont-opponent-name");
        row(t, LanguageModLoader.getValue("cont15_card_country"), o.country(), "cont-opponent-country");
        VisLabel l = new WrapLabel(LanguageModLoader.getValue("cont15_card_strength"));
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left();
        VisLabel w = new WrapLabel(o.word());
        w.setName("cont-opponent-strength");
        t.add(w).left();
        t.add(PerceptionCard.starsWithWord(o.word(), o.stars())).left().row();
        line(t, LanguageModLoader.getValue("cont15_card_honours"), o.honours(), "cont-opponent-honours");
        CompetitionEdition e = null;
        for (CompetitionEdition x : comp.getEditions()) {
            if (x != null && x.getId() != null && x.getId().equals(first.getCompetitionEditionId())) {
                e = x;
            }
        }
        Match second = e != null ? ContinentalPress.secondLeg(game, e, first) : null;
        String legs = GameFormat.mediumDate(first.getMatchDateTime().toLocalDate())
                + (second != null ? " / " + GameFormat.mediumDate(second.getMatchDateTime().toLocalDate()) : "");
        row(t, LanguageModLoader.getValue("cont15_card_legs"), legs, "cont-opponent-legs");
        return t;
    }

    /** Test hook: the stars of the card's strength row (the D46 rating as the observer sees it). */
    static PerceptionStars.Rating stars(SaveGame game, Message letter) {
        Match first = ContinentalPress.tieOf(game, letter);
        Competition comp = first != null ? ContinentalCalendar.competitionOf(game, first.getCompetitionId()) : null;
        ContinentalCompetitions data = ContinentalCups.data();
        ContinentalCompetitions.Competition c = comp != null && data != null ? data.get(comp.getDataId()) : null;
        return c != null ? ContinentalPress.opponent(game, first, c).stars() : PerceptionStars.NONE;
    }

    private static VisTable table() {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        return t;
    }

    private static void row(VisTable t, String label, String value, String name) {
        VisLabel l = new WrapLabel(label);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left();
        VisLabel v = new WrapLabel(value != null ? value : "");
        v.setName(name);
        t.add(v).left().colspan(2).row();
    }

    private static void line(VisTable t, String label, String text, String name) {
        VisLabel l = new WrapLabel(label);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left().top();
        VisLabel v = new WrapLabel(text != null ? text : "");
        v.setWrap(true);
        v.setName(name);
        t.add(v).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }
}

package com.rndmodgames.futtoboru.tables.national;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.WrapRow;

/** UXP-30: the pieces the World Cup and national-team screens share: cards, the primary, side links, wrapped rows. */
public final class NationalUx {

    private NationalUx() {
    }

    /** a card with its heading, named for the tests */
    public static VisTable card(String name, String heading) {
        VisTable card = Cards.card();
        if (name != null) {
            card.setName(name);
        }
        card.add(CompetitionUi.heading(heading)).growX().left().row();
        return card;
    }

    /** a wrapped line of prose in a card */
    public static void line(VisTable card, String text, String color) {
        card.add(prose(text, color)).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX()
                .row();
    }

    /** a row of widgets that wraps when the card is narrow */
    public static void row(VisTable card, Actor... parts) {
        WrapRow row = new WrapRow(UiTheme.space("xs"));
        for (Actor a : parts) {
            row.with(a);
        }
        card.add(row).left().growX().minWidth(WrapLabel.narrowest()).row();
    }

    public static VisLabel prose(String text, String color) {
        VisLabel label = new WrapLabel(text == null ? "" : text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        return label;
    }

    /** a plain label that does not wrap (a piece of a row) */
    public static VisLabel piece(String text, String color) {
        VisLabel label = new WrapLabel(text == null ? "" : text);
        label.setColor(UiTheme.color(color));
        return label;
    }

    /** a national side as a link to its history page (plain text with no menu) */
    public static VisLabel side(MainMenuManager menu, String id) {
        String name = CallUps.countryName(id);
        if (menu == null || id == null) {
            return new WrapLabel(name == null ? "" : name);
        }
        return new EntityLink(name, () -> {
            menu.setSelectedNationalSide(id);
            menu.setActiveMainScreen(GameScreenId.NATIONAL_HISTORY);
        });
    }

    /** the primary button of a screen */
    public static VisTextButton primary(String name, String text, Runnable run) {
        VisTextButton b = new VisTextButton(text, UiTheme.style("button.primary"));
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                run.run();
            }
        });
        return b;
    }

    /** REV-NAT66: a competition's name from the data (never its raw id); the id when unknown. No day: the edition's own. */
    public static String competitionName(String id) {
        return competitionName(id, null);
    }

    /**
     * NATARG-05: the one resolver of a competition's display name, by the day of the edition (the period name, "Jules
     * Rimet Cup 1966", not the modern "FIFA World Cup 1966"). A null day takes the middle of a one-year edition.
     */
    public static String competitionName(String id, java.time.LocalDate day) {
        com.rndmodgames.futtoboru.system.data.NationalData.Competition c = id == null ? null
                : com.rndmodgames.futtoboru.engine.internationals.CallUps.national().competition(id);
        if (c == null || c.name() == null || c.name().isBlank()) {
            return id;
        }
        java.time.LocalDate on = day != null ? day : c.from() > 0 && c.from() == c.until()
                ? java.time.LocalDate.of(c.from(), 6, 30) : null; // SEASON-WINDOW-OK: mid-year of a one-year edition
        return c.nameOn(on);
    }
}

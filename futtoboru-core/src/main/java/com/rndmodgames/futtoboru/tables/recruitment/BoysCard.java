package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.regen.BoyWatch;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-16 (REGENS.md section 12, P5 youth): the "Boys worth watching" tab of the Transfers (Candidates) screen. Each boy
 * of the club's reach: name, age, home area, position, the club's judge's word and stars for his promise (as precise as
 * the judge, never a number, D46), our status on him and three buttons: keep an eye on him, write to his schoolmaster
 * (free, a small seeded bonus that he picks us at 17), leave him. An empty state says why (regens off, too early for
 * the region, nobody noted yet). The AI clubs have lists of their own (RG-15): no AI side here.
 */
public final class BoysCard {

    /** names the headless tests find */
    public static final String ROOT = "rg16-boys";
    public static final String EMPTY = "rg16-empty";
    public static final String ROW = "rg16-boy";
    public static final String DATE_NOTE = "rg19-date-note";
    public static final String EYE_BUTTON = "rg16-eye";
    public static final String LETTER_BUTTON = "rg16-letter";
    public static final String LEAVE_BUTTON = "rg16-leave";
    public static final String STATUS = "rg16-status";

    private BoysCard() {
    }

    public static VisTable card(SaveGame save, Club club, RandomSource root, Runnable refresh) {
        VisTable card = new VisTable(true);
        card.setName(ROOT);
        VisLabel heading = new WrapLabel(LanguageModLoader.format("rg16_title", club.getName()));
        heading.setFontScale(UiTheme.fontScale("heading"));
        card.add(heading).left().row();
        int year = save.getGameDate() != null ? save.getGameDate().getYear() : 0;
        BoyWatch.State state = BoyWatch.state(save, club, year);
        if (state != BoyWatch.State.LISTED) {
            VisLabel none = wrapped(card, text(state == BoyWatch.State.OFF ? "rg16_empty_off"
                    : state == BoyWatch.State.NOT_YET ? "rg16_empty_not_yet" : "rg16_empty_none"), "text.secondary");
            none.setName(EMPTY);
            card.align(Align.topLeft);
            return card;
        }
        wrapped(card, text("rg16_intro"), "text.muted");
        VisTable content = new VisTable(true);
        List<Boy> boys = BoyWatch.ranked(save, club, root);
        for (Boy b : boys) {
            content.add(row(save, club, b, root, refresh)).left().padBottom(UiTheme.space("sm")).row();
        }
        UiFit.fit(content);
        VisScrollPane scroll = UiScroll.vertical(content);
        UiFit.open(scroll);
        card.add(scroll).grow().left().top().row();
        card.align(Align.topLeft);
        return card;
    }

    private static VisTable row(SaveGame save, Club club, Boy b, RandomSource root, Runnable refresh) {
        VisTable row = Cards.card();
        row.setName(ROW);
        String position = b.getPlayer().getPosition() != null ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(b.getPlayer()) : "-";
        VisLabel who = new WrapLabel(LanguageModLoader.format("rg16_boy_line", b.getPlayer().getPerson().getName() + " "
                + b.getPlayer().getPerson().getLastname(), b.getAge(), area(b.getHomeArea()), position));
        who.setWrap(true);
        row.add(who).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        if (b.isPlaceholderDate()) {
            VisLabel note = new WrapLabel(text("rg19_date_not_sourced"));
            note.setName(DATE_NOTE);
            note.setColor(UiTheme.color("text.muted"));
            row.add(note).left().colspan(2).row();
        }

        Perception.Range promise = BoyWatch.promise(save, club, b, root);
        VisTable view = new VisTable(true);
        view.add(Cards.dim(text("rg16_promise"))).left();
        view.add(new WrapLabel(text(Perception.bandKey(promise)))).left();
        view.add(PerceptionCard.stars(promise)).left();
        row.add(view).left().colspan(2).row();

        VisLabel status = new WrapLabel(text(Boy.WRITTEN.equals(b.getStatus()) ? "rg16_status_written"
                : Boy.NOTED.equals(b.getStatus()) ? "rg16_status_noted" : "rg16_status_none"));
        status.setName(STATUS);
        status.setColor(UiTheme.color(Boy.NONE.equals(b.getStatus()) ? "text.muted" : "text.secondary"));
        row.add(status).left().colspan(2).row();

        // RG-18: the talk about him that our club can hear, as on a man's page (the stored claims only)
        VisTable talk = new VisTable(true);
        com.rndmodgames.futtoboru.tables.player.HypeCard.add(talk, save, b.getPlayer());
        if (talk.hasChildren()) {
            row.add(talk).left().growX().colspan(2).row();
        }

        VisTextButton eye = button(EYE_BUTTON, "rg16_eye", !Boy.NONE.equals(b.getStatus()),
                () -> BoyWatch.keepAnEye(club, b), refresh, "tip_boys_eye_off", "tip_boys_eye_on");
        VisTextButton letter = button(LETTER_BUTTON, "rg16_letter", Boy.WRITTEN.equals(b.getStatus()),
                () -> BoyWatch.writeToSchoolmaster(club, b, root), refresh, "tip_boys_letter_off", "tip_boys_letter_on");
        VisTextButton leave = button(LEAVE_BUTTON, "rg16_leave", Boy.NONE.equals(b.getStatus()),
                () -> BoyWatch.leave(club, b), refresh, "tip_boys_leave_off", "tip_boys_leave_on");
        // the buttons wrap (a pair under a button) rather than ask for the width of all three
        row.add(new SideBySide(eye, new SideBySide(letter, leave, UiTheme.space("xs"), 0f, false),
                UiTheme.space("xs"), 0f, false)).left().colspan(2).row();
        return row;
    }

    private static VisTextButton button(String name, String key, boolean disabled, java.util.function.BooleanSupplier act,
            Runnable refresh, String offKey, String onKey) {
        VisTextButton b = new VisTextButton(text(key));
        b.setName(name);
        b.setDisabled(disabled);
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(b, offKey, onKey); // HELP-CTX-03: why it is greyed
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!b.isDisabled() && act.getAsBoolean() && refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }

    /** "england-other" shown as "England other": an area id as words (areas have no label of their own yet) */
    static String area(String id) {
        if (id == null || id.isBlank()) {
            return "-";
        }
        String s = id.replace('-', ' ').replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static VisLabel wrapped(VisTable t, String s, String color) {
        VisLabel l = new WrapLabel(s);
        l.setWrap(true);
        l.setColor(UiTheme.color(color));
        t.add(l).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return l;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}

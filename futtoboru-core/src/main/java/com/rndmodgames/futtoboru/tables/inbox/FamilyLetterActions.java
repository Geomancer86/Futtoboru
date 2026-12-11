package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.career.FamilyLife;
import com.rndmodgames.futtoboru.engine.career.Heirs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-05 (D83, SUCCESSION_V2 3.1): the three buttons under a marriage letter (Marry her / Not yet / Not for me), or
 * the answer once given. The why line is in the letter itself.
 */
public final class FamilyLetterActions {

    public static final String TABLE_NAME = "family-actions";
    /** a button is named this + the answer ({@code marry}, {@code not-yet}, {@code never}) */
    public static final String BUTTON_NAME = "family-";
    public static final String DONE_NAME = "family-done";

    private FamilyLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a marriage letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game != null && letter != null && FamilyLife.MSG_SCHOOLING.equals(letter.getMessageType())) {
            return schooling(game, letter, refresh);
        }
        if (game == null || letter == null || !FamilyLife.MSG_MARRIAGE.equals(letter.getMessageType())) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!FamilyLife.canAnswer(game, letter)) {
            VisLabel done = new WrapLabel(doneText(game, letter));
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        VisTable buttons = new VisTable(true);
        for (String answer : FamilyLife.ANSWERS) {
            buttons.add(LetterNotes.choice(button(game, answer, letter, refresh), LanguageModLoader.getValue(
                    FamilyLife.MARRY.equals(answer) ? "uxp15b_family_marry"
                            : FamilyLife.NOT_YET.equals(answer) ? "uxp15b_family_not-yet" : "uxp15b_family_never"),
                    UiTheme.size("text.wrap") / 3f)).left().top();
        }
        t.add(buttons).left();
        return t;
    }

    /** SUCC-06: a button per schooling path under a child's letter, or the path he took */
    static VisTable schooling(SaveGame game, Message letter, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        Kin child = FamilyLife.schoolingChild(game, letter);
        if (child == null || child.getSchooling() != null) {
            VisLabel done = new WrapLabel(child != null
                    ? LanguageModLoader.format("family_schooling_answer", child.fullName(),
                            LanguageModLoader.getValue(FamilyLife.schoolingButtonKey(child.getSchooling())))
                    : LanguageModLoader.getValue("family_marriage_answer_closed"));
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        VisTable buttons = new VisTable(true);
        for (String path : Heirs.PATHS) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(FamilyLife.schoolingButtonKey(path)));
            b.setName(BUTTON_NAME + path);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    FamilyLife.chooseSchooling(game, letter, path);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            buttons.add(LetterNotes.choice(b, LanguageModLoader.getValue(Heirs.GRAMMAR.equals(path)
                    ? "uxp15b_school_grammar" : Heirs.TRADE.equals(path) ? "uxp15b_school_trade"
                            : "uxp15b_school_ground-staff"), UiTheme.size("text.wrap") / 3f)).left().top();
        }
        t.add(buttons).left();
        return t;
    }

    /** the line shown once the letter is answered: this letter's answer, else closed */
    static String doneText(SaveGame game, Message letter) {
        Family f = game.getOwner() != null ? game.getOwner().getFamily() : null;
        boolean thisLetter = f != null && letter.getId() != null && letter.getId().equals(f.getMarriageLetterId());
        String answer = thisLetter ? f.getMarriageAnswer() : null;
        if (FamilyLife.MARRY.equals(answer) && f.getSpouse() != null) {
            return LanguageModLoader.format("family_marriage_answer_marry", f.getSpouse().fullName());
        }
        if (FamilyLife.NOT_YET.equals(answer)) {
            return LanguageModLoader.getValue("family_marriage_answer_not_yet");
        }
        if (FamilyLife.NEVER.equals(answer)) {
            return LanguageModLoader.getValue("family_marriage_answer_never");
        }
        return LanguageModLoader.getValue("family_marriage_answer_closed");
    }

    private static VisTextButton button(SaveGame game, String answer, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(FamilyLife.buttonKey(answer)));
        b.setName(BUTTON_NAME + answer);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                FamilyLife.answer(game, letter, answer);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

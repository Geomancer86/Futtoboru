package com.rndmodgames.futtoboru.tables.discipline;

import java.time.LocalDateTime;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** DIS-01: the three buttons under a discipline letter in the inbox (Accept his apology / Fine him / Leave him out). */
public final class DisciplineLetterActions {

    private DisciplineLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a discipline case */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        DisciplineCase c = DisciplineCases.MSG_CASE.equals(letter.getMessageType())
                ? DisciplineCases.ofLetter(game, letter) : null;
        if (c == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!c.isOpen()) {
            t.add(new VisLabel(LanguageModLoader.getValue(switch (c.getAnswer()) {
                case "FINE" -> "discipline_done_fine";
                case "LEAVE_OUT" -> "discipline_done_leave_out";
                default -> "discipline_done_accept";
            })))
                    .left();
            return t;
        }
        t.add(button(LanguageModLoader.getValue("discipline_accept"), DisciplineCases.Answer.ACCEPT, game, c, letter,
                messages, refresh));
        t.add(button(LanguageModLoader.format("discipline_fine", Money.format(c.getFine())),
                DisciplineCases.Answer.FINE, game, c, letter, messages, refresh));
        t.add(button(LanguageModLoader.getValue("discipline_leave_out"), DisciplineCases.Answer.LEAVE_OUT, game, c,
                letter, messages, refresh));
        return t;
    }

    private static VisTextButton button(String text, DisciplineCases.Answer answer, SaveGame game, DisciplineCase c,
            Message letter, MessageManager messages, Runnable refresh) {
        VisTextButton b = new VisTextButton(text);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                LocalDateTime today = game.getGameDate();
                DisciplineCases.answer(game, c, answer, today, messages);
                letter.setIsRead(true);
                refresh.run();
            }
        });
        return b;
    }
}

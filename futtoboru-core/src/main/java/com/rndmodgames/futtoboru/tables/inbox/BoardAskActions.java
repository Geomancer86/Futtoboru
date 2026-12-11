package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.club.BoardAsks;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-09a: the buttons under the chairman's ask (Do it / Plead my case / Refuse), or the answer once given. */
public final class BoardAskActions {

    public static final String TABLE_NAME = "board-ask-actions";
    /** a button is named this + the answer */
    public static final String BUTTON_NAME = "board-ask-";
    public static final String DONE_NAME = "board-ask-done";

    private BoardAskActions() {
    }

    /** @return the actions of this letter, or null when it is not a chairman's ask */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Club club = BoardAsks.ofLetter(game, letter);
        if (club == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (BoardAsks.answered(game, letter)) {
            BoardBook b = club.getBoard();
            String answer = b != null && letter.getId() != null && letter.getId().equals(b.getAskLetter())
                    && b.getLastAnswer() != null ? b.getLastAnswer() : BoardAsks.LAPSED;
            WrapLabel done = new WrapLabel(LanguageModLoader.getValue(BoardAsks.key(BoardAsks.DONE_PREFIX, answer)));
            done.setName(DONE_NAME);
            t.add(done).left();
            return t;
        }
        for (String answer : BoardAsks.ANSWERS) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(BoardAsks.answerKey(answer)));
            b.setName(BUTTON_NAME + answer);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    BoardAsks.answer(DatabaseLoader.getInstance().getGameData(), club, answer, game.getGameDate());
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(LetterNotes.choice(b, consequence(game, club, answer))).top().padRight(UiTheme.space("xs"));
        }
        return t;
    }

    /** UXP-15: what this answer does to the board's confidence, from the call the button makes */
    static String consequence(SaveGame game, Club club, String answer) {
        BoardBook b = club.getBoard();
        int delta = b == null ? 0 : BoardAsks.confidenceDelta(DatabaseLoader.getInstance().getGameData(),
                b.getChairmanTrait(), answer, CommitteeManager.footballYear(game.getGameDate()));
        return LanguageModLoader.getValue(delta > 0 ? "uxp15_ask_up" : delta < 0 ? "uxp15_ask_down" : "uxp15_ask_flat");
    }
}

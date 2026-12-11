package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.DarkGates;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-DARKGATE: under the committee's letter about a stopped match's gate, the three choices (keep the gate / hand it
 * back at the gate / pass-out checks for the replay). Each shows its money and the crowd's goodwill in words and 1-5
 * stars (D46) with a "why" line; the committee's choice, taken if the secretary does not answer by the reply day, is
 * named with its reason. The buttons call the same {@link DarkGates#choose} the AI clubs use.
 */
public final class DarkGateLetterActions {

    public static final String TABLE_NAME = "darkgate-actions";
    /** Actor name of a choice's button: this + the choice's name. */
    public static final String BUTTON_NAME = "darkgate-";
    /** Actor name of the settled gate's line. */
    public static final String DONE_NAME = "darkgate-done";

    private DarkGateLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a stopped gate's letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Match match = DarkGates.ofLetter(game, letter);
        Club home = match != null ? game.getClubById(match.getHomeClubId()) : null;
        if (home == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!match.getDarkGate().isOpen()) {
            VisLabel done = WrapLabel.wrapped(DarkGates.doneText(game, match, home));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        for (DarkGates.Policy p : DarkGates.Policy.values()) {
            DarkGates.Effect e = DarkGates.effect(game, match, p);
            int money = DarkGates.moneyStars(game, match, p);
            int goodwill = DarkGates.goodwillStars(e.mood());
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(DarkGates.nameKey(p)));
            b.setName(BUTTON_NAME + p.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (DarkGates.choose(game, match, home, p, game.getGameDate(), false)) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(b).left().fillX();
            t.add(new WrapLabel(LanguageModLoader.getValue(DarkGates.moneyWordKey(money)))).left();
            t.add(PerceptionCard.stars(PerceptionStars.whole(money))).left();
            t.add(new WrapLabel(LanguageModLoader.getValue(DarkGates.goodwillWordKey(goodwill)))).left();
            t.add(PerceptionCard.stars(PerceptionStars.whole(goodwill))).left();
            t.row();
            VisLabel line = WrapLabel.wrapped(DarkGates.moneyLine(game, match, home, p) + " "
                    + LanguageModLoader.getValue(DarkGates.whyKey(p)));
            line.setColor(UiTheme.color("text.secondary"));
            line.setName(LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b
            t.add(line).left().growX().colspan(5).padBottom(UiTheme.space("xs")).row();
        }
        DarkGates.Policy advice = DarkGates.advise(game, match, home);
        VisLabel committee = WrapLabel.wrapped(LanguageModLoader.format("darkgate_committee_line",
                GameFormat.mediumDate(match.getDarkGate().getReplyBy().toLocalDate()),
                LanguageModLoader.getValue(DarkGates.nameKey(advice)),
                LanguageModLoader.getValue(DarkGates.adviseWhyKey(game, match, home))));
        committee.setColor(UiTheme.color("text.muted"));
        t.add(committee).left().growX().colspan(5).row();
        return t;
    }
}

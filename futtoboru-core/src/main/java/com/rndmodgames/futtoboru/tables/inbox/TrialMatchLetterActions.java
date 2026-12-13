package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.TrialMatch;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.engine.recruitment.TrialMatches;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TS-02a: under the trainer's letter about the August trial match: Hold / Decline; once held, the picker of up to
 * four trialists from the shortlist, each man's button turning him through "not asked", "Reserves" and "First XI";
 * once played or closed, the answer.
 */
public final class TrialMatchLetterActions {

    public static final String TABLE_NAME = "trialmatch-actions";
    public static final String HOLD_NAME = "trialmatch-hold";
    public static final String DECLINE_NAME = "trialmatch-decline";
    public static final String DONE_NAME = "trialmatch-done";
    public static final String COUNT_NAME = "trialmatch-count";
    /** a man's side button is named this + his player id */
    public static final String SIDE_NAME = "trialmatch-side-";

    private TrialMatchLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a trial match offer of this save */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        TrialMatch t = TrialMatches.ofLetter(game, letter);
        if (t == null) {
            return null;
        }
        VisTable table = new VisTable(true);
        table.setName(TABLE_NAME);
        table.left();
        if (TrialMatches.canAnswer(game, t)) {
            VisTextButton hold = new VisTextButton(LanguageModLoader.getValue(TrialMatches.HOLD));
            hold.setName(HOLD_NAME);
            hold.addListener(listener(() -> {
                if (TrialMatches.hold(game, t)) {
                    letter.setIsRead(true);
                }
            }, refresh));
            VisTextButton decline = new VisTextButton(LanguageModLoader.getValue(TrialMatches.DECLINE));
            decline.setName(DECLINE_NAME);
            decline.addListener(listener(() -> {
                if (TrialMatches.decline(game, t)) {
                    letter.setIsRead(true);
                }
            }, refresh));
            float half = UiTheme.size("text.wrap") / 2f;
            table.add(LetterNotes.choice(hold, LanguageModLoader.getValue("uxp15b_trial_hold"), half)).left().top();
            table.add(LetterNotes.choice(decline, LanguageModLoader.getValue("uxp15b_trial_decline"), half)).left()
                    .top();
            return table;
        }
        if (TrialMatches.canPick(game, t)) {
            picker(table, game, t, refresh);
            return table;
        }
        table.add(small(done(t), DONE_NAME)).left().growX();
        return table;
    }

    private static String done(TrialMatch t) {
        switch (t.getState()) {
        case TrialMatch.PLAYED:
            return LanguageModLoader.format("trialmatch_answer_played", t.getFirstGoals(), t.getReserveGoals());
        case TrialMatch.DECLINED:
            return LanguageModLoader.getValue("trialmatch_answer_declined");
        case TrialMatch.CALLED_OFF:
            return LanguageModLoader.format("trialmatch_answer_called_off",
                    LanguageModLoader.getValue(t.getReason() != null ? t.getReason() : "trialmatch_reason_match"));
        default:
            return LanguageModLoader.getValue("trialmatch_answer_closed");
        }
    }

    private static void picker(VisTable table, SaveGame game, TrialMatch t, Runnable refresh) {
        Club club = game.getClubById(t.getClub());
        List<Player> men = club != null ? TrialMatches.candidates(game, club) : List.of();
        VisLabel count = small(LanguageModLoader.format("trialmatch_picker_head", t.getTrialists().size(),
                TrialMatches.MAX_TRIALISTS), COUNT_NAME);
        table.add(count).left().growX().colspan(2).row();
        if (men.isEmpty()) {
            table.add(small(LanguageModLoader.getValue("trialmatch_picker_empty"), null)).left().growX().colspan(2);
            return;
        }
        boolean full = t.getTrialists().size() >= TrialMatches.MAX_TRIALISTS;
        for (Player man : men) {
            TrialMatch.Trialist e = t.trialist(man.getId());
            Position pos = man.getPosition();
            String at = pos != null ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(pos, // POS-c
                    com.rndmodgames.futtoboru.engine.positions.PlaceWords.desk(), t.getDate().toLocalDate()) : "";
            VisLabel name = new WrapLabel(TrialDays.fullName(man) + (at.isEmpty() ? "" : ", " + at));
            table.add(name).left().growX().minWidth(UiTheme.space("none"));
            String sideKey = e == null ? "trialmatch_side_none"
                    : e.isFirst() ? "trialmatch_side_first" : "trialmatch_side_reserves";
            VisTextButton side = new VisTextButton(LanguageModLoader.getValue(sideKey));
            side.setName(SIDE_NAME + man.getId());
            side.setDisabled(e == null && full);
            side.addListener(listener(() -> {
                // not asked -> Reserves -> First XI -> not asked
                String next = e == null ? TrialMatch.RESERVES : e.isFirst() ? null : TrialMatch.FIRST;
                TrialMatches.setSide(game, t, man.getId(), next);
            }, refresh));
            String nextKey = e == null ? "trialmatch_side_reserves" : e.isFirst() ? "trialmatch_side_none"
                    : "trialmatch_side_first";
            String note = side.isDisabled() ? LanguageModLoader.getValue("trialmatch_picker_full")
                    : LanguageModLoader.format("uxp20_trial_next", LanguageModLoader.getValue(nextKey));
            table.add(LetterNotes.choice(side, note, UiTheme.size("col.wide"))).right().row();
        }
        if (full) {
            table.add(small(LanguageModLoader.getValue("trialmatch_picker_full"), null)).left().growX().colspan(2);
        }
    }

    private static VisLabel small(String text, String name) {
        VisLabel l = new WrapLabel(text, UiTheme.style("label.small"));
        l.setWrap(true);
        l.setColor(UiTheme.color("text.secondary"));
        if (name != null) {
            l.setName(name);
        }
        return l;
    }

    private static ChangeListener listener(Runnable action, Runnable refresh) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (actor instanceof VisTextButton b && b.isDisabled()) {
                    return;
                }
                action.run();
                if (refresh != null) {
                    refresh.run();
                }
            }
        };
    }
}

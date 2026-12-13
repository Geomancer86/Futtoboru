package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCT-02: "Offer a trial" beside a candidate (Candidates and Shortlist): the trial on its way (date), the mark of the
 * last one in words, or the button when the club has a friendly in the next two weeks. The screen changes nothing
 * until the question is answered yes.
 */
public final class TrialControl {

    private static final int YES = 1;
    private static final int NO = 0;

    private TrialControl() {
    }

    /** @return the control for this man; {@code refresh} redraws the screen after an offer */
    public static VisTable build(SaveGame save, Club club, Player man, LocalDateTime today, Runnable refresh) {
        return build(null, save, club, man, today, refresh);
    }

    /**
     * R-06: the trial control and, below it, the trial day (the drills on our ground, R-06b) with its "watch" in the
     * scene viewer (R-06c); without the application ({@code game} null) only the trial in a friendly.
     */
    public static VisTable build(com.rndmodgames.futtoboru.game.Futtoboru game, SaveGame save, Club club, Player man,
            LocalDateTime today, Runnable refresh) {
        VisTable both = new VisTable(true);
        both.add(trialCell(save, club, man, today, refresh)).left().row();
        if (game != null && !isOwnMan(save, man)) {
            both.add(TrialDayControl.build(game, save, club, man, today, refresh)).left();
        }
        return both;
    }

    private static VisTable trialCell(SaveGame save, Club club, Player man, LocalDateTime today, Runnable refresh) {
        VisTable cell = new VisTable(true);
        Trial open = Trials.open(save, club.getId(), man.getId());
        if (open != null) {
            cell.add(secondary(LanguageModLoader.format("trial_on", GameFormat.mediumDate(open.getMatchDate()))))
                    .width(UiTheme.size("col.wide")).left();
            return cell;
        }
        Trial last = Trials.latest(save, club.getId(), man.getId());
        if (last != null && last.isPlayed()) {
            // D46: the mark in words and its stars (a mark in the paper: exact for every judge)
            VisTable done = new VisTable();
            done.add(secondary(LanguageModLoader.format("trial_done",
                    LanguageModLoader.getValue(Trials.wordsKey(last.getMarkTenths())))))
                    .width(UiTheme.size("col.wide")).left().row();
            done.add(PerceptionCard.stars(Trials.markStars(last.getMarkTenths()))).left();
            cell.add(done).left();
            return cell;
        }
        Match friendly = Trials.nextFriendly(save, club, today);
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue("trial_button"));
        String why = Trials.whyNot(save, club, man, today);
        button.setDisabled(why != null || friendly == null);
        if (why != null) {
            // TEST-01 sweep: the reason on the disabled button's tooltip; as a label it widened every candidate row
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, why);
        } else {
            // HELP-CTX-03: what it does, or why it is greyed when there is no friendly to play him in
            com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(button, "trial_button_nofriendly_tip", "trial_button_tip");
        }
        if (why != null) {
            // SHEET1888-a: a greyed button says why when it is clicked, not only on a hover nobody tries
            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (button.isDisabled() && button.getStage() != null) {
                        UiDialogs.info(button.getStage(), LanguageModLoader.getValue("trial_button"),
                                LanguageModLoader.getValue(why));
                    }
                }
            });
        }
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (button.isDisabled()) {
                    return;
                }
                Club other = save.getClubById(club.getId().equals(friendly.getHomeClubId())
                        ? friendly.getAwayClubId() : friendly.getHomeClubId());
                ask(button, CandidateSourcesText.name(man.getPerson()),
                        GameFormat.mediumDate(friendly.getMatchDateTime()), other != null ? other.getName() : "?", () -> {
                            Trials.offer(save, club, man, today);
                            refresh.run();
                        });
            }
        });
        cell.add(button).left();
        return cell;
    }

    private static boolean isOwnMan(SaveGame save, Player man) {
        return com.rndmodgames.futtoboru.engine.recruitment.Perception.isOwn(save, man);
    }

    private static VisLabel secondary(String text) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color("text.secondary"));
        l.setWrap(true);
        return l;
    }

    private static void ask(VisTextButton at, String man, String date, String opponent, Runnable action) {
        if (at.getStage() == null) {
            return;
        }
        UiDialogs.confirm(at.getStage(), LanguageModLoader.format("trial_confirm_title", man),
                LanguageModLoader.format("trial_confirm_text", man, date, opponent),
                new String[] { LanguageModLoader.getValue("trial_confirm_yes"), LanguageModLoader.getValue("cancel") },
                new Integer[] { YES, NO }, NO, result -> {
                    if (result != null && result == YES) {
                        action.run();
                    }
                });
    }
}

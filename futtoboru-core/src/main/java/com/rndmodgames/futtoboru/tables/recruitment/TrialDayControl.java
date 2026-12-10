package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-06b/R-06c: "Trial day" beside a candidate (Candidates and Shortlist): asks first, then holds the day on our ground
 * (the drills run, the judges there see him, the trainer writes) and either opens the drills in the scene viewer or
 * shows the trainer's report. The same day the row offers "Watch the trial day"; later in the week it says when it was
 * held. The reason a day is not possible is on the disabled button's tooltip.
 */
public final class TrialDayControl {

    static final int WATCH = 2;
    static final int READ = 1;
    static final int GAME = 3;
    static final int WATCH_GAME = 4;
    static final int NO = 0;

    private TrialDayControl() {
    }

    public static VisTable build(Futtoboru game, SaveGame save, Club club, Player man, LocalDateTime today,
            Runnable refresh) {
        MainMenuManager menu = game.getGameEngine() != null ? game.getGameEngine().getMainMenuManager() : null;
        return build(menu != null && menu.canWatchScenes() ? menu::watchTrialDay : null, Futtoboru.randomOf(game),
                save, club, man, today, refresh);
    }

    /**
     * @param watcher opens a session in the scene viewer (false when it could not), null when there is no viewer
     * @param root    the game's root stream (the scenes fork their names from it)
     */
    static VisTable build(java.util.function.Predicate<TrialDays.Session> watcher,
            com.rndmodgames.futtoboru.engine.random.RandomSource root, SaveGame save, Club club, Player man,
            LocalDateTime today, Runnable refresh) {
        VisTable cell = new VisTable(true);
        boolean viewer = watcher != null;
        TrialDay last = TrialDays.latest(save, club.getId(), man.getId());
        if (viewer && TrialDays.canWatch(last, today)) {
            VisTextButton again = new VisTextButton(LanguageModLoader.getValue("trialday_watch_again"));
            again.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    watcher.test(TrialDays.replay(save, last, today));
                }
            });
            cell.add(again).left();
            return cell;
        }
        String why = TrialDays.whyNot(save, club, man, today);
        if ("trialday_recent".equals(why) && last != null) {
            VisLabel held = new WrapLabel(LanguageModLoader.format("trialday_held", GameFormat.mediumDate(last.getDate())));
            held.setColor(UiTheme.color("text.secondary"));
            cell.add(held).left();
            return cell;
        }
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue("trialday_button"));
        button.setDisabled(why != null);
        if (why != null) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, why);
        } else {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "trialday_button_tip"); // HELP-CTX-03
        }
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (button.isDisabled() || button.getStage() == null) {
                    return;
                }
                String name = CandidateSourcesText.name(man.getPerson());
                // TS-01: drills (watch or read) or a practice game (a report only)
                // FU-PRACTICEWATCH: the game too can be held and watched when there is a viewer
                String[] labels = viewer
                        ? new String[] { LanguageModLoader.getValue("trialday_watch"),
                                LanguageModLoader.getValue("trialday_read"),
                                LanguageModLoader.getValue("trialday_game"),
                                LanguageModLoader.getValue("trialday_game_watch"), LanguageModLoader.getValue("cancel") }
                        : new String[] { LanguageModLoader.getValue("trialday_read"),
                                LanguageModLoader.getValue("trialday_game"), LanguageModLoader.getValue("cancel") };
                Integer[] returns = viewer ? new Integer[] { WATCH, READ, GAME, WATCH_GAME, NO }
                        : new Integer[] { READ, GAME, NO };
                var stage = button.getStage();
                UiDialogs.confirm(stage, LanguageModLoader.format("trialday_confirm_title", name),
                        LanguageModLoader.format("trialday_choice_text", name), labels, returns, NO, result -> {
                            if (result == null || result == NO) {
                                return;
                            }
                            boolean game = result == GAME || result == WATCH_GAME;
                            TrialDays.Session s = TrialDays.hold(save, club, man, today, root,
                                    game ? TrialDays.Kind.GAME : TrialDays.Kind.DRILLS, result == WATCH_GAME);
                            refresh.run();
                            if (s == null) {
                                return;
                            }
                            if ((result == WATCH || result == WATCH_GAME) && watcher.test(s)) {
                                return;
                            }
                            UiDialogs.info(stage, LanguageModLoader.format("trialday_report_title", name),
                                    String.join("\n", s.day().getReport()));
                        });
            }
        });
        cell.add(button).left();
        return cell;
    }
}

package com.rndmodgames.futtoboru.menu.topmenu;

import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.TimeUtils;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisProgressBar;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * S2-HOLIDAY: the holiday running. Each frame plays days for a few milliseconds ({@link CommitteeHoliday#begin()} and
 * {@link CommitteeHoliday#finish(CommitteeHoliday.Press, java.util.List)}), so the window stays alive; PACE-2: a match
 * day's matches are computed on a worker thread while the dialog keeps painting, then applied on the render thread; "Come back now" or Esc ends it before the next day. When it ends the summary letter and the
 * autosave are written ({@link CommitteeHoliday#finish()}) and {@code onDone} runs.
 */
public final class CommitteeHolidayProgress extends VisDialog {

    public static final String STOP = "holiday-stop";
    public static final String LINE = "holiday-line";

    /** days are played for at most this long per frame */
    static final long FRAME_BUDGET_MS = 40;

    private final CommitteeHoliday holiday;
    private final SaveGame game;
    private final Consumer<CommitteeHoliday> onDone;
    private final VisLabel line = new com.rndmodgames.futtoboru.ui.WrapLabel("");
    private final VisProgressBar bar;
    private final VisTextButton stop = new VisTextButton(LanguageModLoader.getValue("holiday_stop"));
    private boolean done;
    private boolean failed;
    /** PACE-2: the match days' outcomes off the render thread (one worker shared by every holiday). */
    private final BusyWork work = new BusyWork(WORKER);
    private static final java.util.concurrent.ExecutorService WORKER =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "holiday-worker");
                t.setDaemon(true);
                return t;
            });

    public CommitteeHolidayProgress(CommitteeHoliday holiday, SaveGame game, Consumer<CommitteeHoliday> onDone) {
        super(LanguageModLoader.getValue("holiday_progress_title"));
        this.holiday = holiday;
        this.game = game;
        this.onDone = onDone;
        setModal(true);
        setMovable(false);
        bar = new VisProgressBar(0, Math.max(1, holiday.totalDays()), 1, false);
        line.setName(LINE);
        stop.setName(STOP);
        getContentTable().add(line).left().pad(UiTheme.space("md")).row();
        getContentTable().add(bar).growX().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("md")).row();
        stop.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                requestStop();
            }
        });
        getButtonsTable().add(stop).pad(UiTheme.space("sm"));
        UiDialogs.closeOnEscape(this, this::requestStop);
        refresh();
        pack();
    }

    private void requestStop() {
        holiday.stop();
        stop.setDisabled(true);
    }

    private void refresh() {
        line.setText(LanguageModLoader.format("holiday_progress_line", GameFormat.mediumDate(game.getGameDate()),
                String.valueOf(holiday.days()), String.valueOf(holiday.totalDays())));
        bar.setValue(Math.min(holiday.days(), holiday.totalDays()));
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (done) {
            return;
        }
        long until = TimeUtils.millis() + FRAME_BUDGET_MS;
        try {
            work.poll(); // PACE-2: a match day computed off the render thread is applied here
            // FIX-SAVE-RACE (D31): no press while a save reads the game (the autosave of a 1st); the next frame tries again
            while (!holiday.finished() && !failed && !work.working() && TimeUtils.millis() < until
                    && !com.rndmodgames.futtoboru.system.save.SaveJob.worldFrozen()) {
                CommitteeHoliday.Press press = holiday.begin();
                if (press == null) {
                    break;
                }
                if (press.needsCompute()) {
                    // PACE-2: the day's matches (the ECS engine, seconds) on the worker, so the window keeps painting
                    work.offThread(press::compute, outcomes -> holiday.finish(press, outcomes), error -> {
                        Log.error(Log.UI_MENU, "CommitteeHolidayProgress",
                                "a holiday match day failed; the committee stops", error);
                        fail();
                    });
                    break;
                }
                holiday.finish(press, java.util.List.of());
            }
        } catch (RuntimeException e) {
            Log.error(Log.UI_MENU, "CommitteeHolidayProgress", "a holiday day failed; the committee stops", e);
            fail();
        }
        refresh();
        if ((holiday.finished() || failed) && !work.working()) {
            done = true;
            holiday.finish();
            hide();
            onDone.accept(holiday);
        }
    }

    private void fail() {
        holiday.stop();
        failed = true; // finish() ends it as stopped
    }

    /** PACE-2: true while a match day is computed off the render thread (tests). */
    boolean computing() {
        return work.working();
    }
}

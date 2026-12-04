package com.rndmodgames.futtoboru.menu.topmenu;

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
 * S2-HOLIDAY: the holiday running. Each frame plays days for a few milliseconds ({@link CommitteeHoliday#step()}), so
 * the window stays alive; "Come back now" or Esc ends it before the next day. When it ends the summary letter and the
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
        getContentTable().add(bar).growX().width(UiTheme.size("text.wrap.narrow")).pad(UiTheme.space("md")).row();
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
        boolean failed = false;
        try {
            while (!holiday.finished() && TimeUtils.millis() < until) {
                holiday.step();
            }
        } catch (RuntimeException e) {
            Log.error(Log.UI_MENU, "CommitteeHolidayProgress", "a holiday day failed; the committee stops", e);
            holiday.stop();
            failed = true; // finish() ends it as stopped
        }
        refresh();
        if (holiday.finished() || failed) {
            done = true;
            holiday.finish();
            hide();
            onDone.accept(holiday);
        }
    }
}

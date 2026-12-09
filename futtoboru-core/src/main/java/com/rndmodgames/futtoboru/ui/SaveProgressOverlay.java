package com.rndmodgames.futtoboru.ui;

import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * FIX-SAVE-HANG-a (D31): "Saving the game..." over the whole stage while a {@link SaveJob} writes on the save worker:
 * the shared {@link LoadingPanel} bar and the step running ("Writing the clubs...", "Compressing..."). The window
 * keeps drawing; the overlay takes every key, click and scroll, so nothing behind it changes the game until the file
 * is in place. When the job ends it leaves and hands the job (written or failed) to its continuation.
 */
public final class SaveProgressOverlay extends VisTable {

    public static final String NAME = "save-overlay";

    private final SaveJob job;
    private final LoadingPanel panel;
    private final Consumer<SaveJob> then;
    private ShellSkin skin;

    private SaveProgressOverlay(ShellSkin skin, SaveJob job, Consumer<SaveJob> then) {
        this.skin = skin;
        this.job = job;
        this.then = then;
        setName(NAME);
        setFillParent(true);
        setTouchable(Touchable.enabled);
        setBackground(skin.dialogPanel);
        panel = new LoadingPanel(skin, job.titleKey(), job, UiTheme.size("text.wrap.narrow"));
        add(panel).minWidth(WrapLabel.narrowest());
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                event.stop();
                return true;
            }

            @Override
            public boolean keyUp(InputEvent event, int keycode) {
                event.stop();
                return true;
            }

            @Override
            public boolean keyTyped(InputEvent event, char character) {
                event.stop();
                return true;
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                event.stop();
                return true;
            }

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                event.stop();
                return true;
            }
        });
    }

    /**
     * Puts the overlay of {@code job} on {@code stage} (its own skin) until the job ends, then runs {@code then} (may be
     * null) on the render thread. Without a stage the job is waited for and {@code then} runs at once.
     */
    public static void show(Stage stage, SaveJob job, Consumer<SaveJob> then) {
        if (stage == null) {
            job.await(SaveJob.DAY_WAIT_MILLIS);
            if (then != null) {
                then.accept(job);
            }
            return;
        }
        SaveProgressOverlay overlay = create(ShellSkin.acquire(), job, then);
        stage.addActor(overlay);
        stage.setKeyboardFocus(overlay);
        stage.setScrollFocus(overlay);
    }

    /**
     * An autosave started by the day (no one waits on it): its overlay on {@code stage} while it runs, unless one is up.
     *
     * @return true when an overlay was put up
     */
    public static boolean showRunning(Stage stage) {
        SaveJob job = SaveJob.latest();
        if (stage == null || job == null || job.isDone() || !SaveJob.worldFrozen()
                || stage.getRoot().findActor(NAME) != null) {
            return false;
        }
        show(stage, job, null);
        return true;
    }

    /** the overlay itself, not yet on a stage (the layout test builds it on a headless stage); it owns {@code skin} */
    public static SaveProgressOverlay create(ShellSkin skin, SaveJob job, Consumer<SaveJob> then) {
        return new SaveProgressOverlay(skin, job, then);
    }

    public LoadingPanel panel() {
        return panel;
    }

    public SaveJob job() {
        return job;
    }

    @Override
    public Actor hit(float x, float y, boolean touchable) {
        return this; // nothing under it takes a click
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        panel.refresh();
        if (job.isDone()) {
            Stage stage = getStage();
            if (stage != null) {
                if (stage.getKeyboardFocus() == this) {
                    stage.setKeyboardFocus(null);
                }
                if (stage.getScrollFocus() == this) {
                    stage.setScrollFocus(null);
                }
            }
            remove();
            if (then != null) {
                then.accept(job);
            }
        }
    }

    @Override
    public boolean remove() {
        boolean removed = super.remove();
        if (skin != null && !hasParent()) {
            ShellSkin.release(skin);
            skin = null;
        }
        return removed;
    }
}

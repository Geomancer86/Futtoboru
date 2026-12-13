package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.screens.SaveLoadingView;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * FIX-LOADING: "Building the world..." over a whole stage while a long rebuild (a new career, a season pick) runs.
 * The steps run on the render thread, a time budget per frame; the overlay is drawn one frame BEFORE the first step
 * so the freeze never starts on a stale screen, and it eats the keys and clicks until the work is done.
 * Without a window ({@code Gdx.gl} null: tests) everything runs at once, as it did before.
 */
public final class LoadingOverlay extends VisTable {

    public static final String NAME = "loading-overlay";
    /** the steps run for at most this long per frame */
    public static final long FRAME_BUDGET_NANOS = 40_000_000L;

    private final LoadProgress steps;
    private final LoadingPanel panel;
    private final Runnable then;
    private int frames;

    private LoadingOverlay(ShellSkin skin, String titleKey, LoadProgress steps, Runnable then) {
        this.steps = steps;
        this.then = then;
        setName(NAME);
        setFillParent(true);
        setBackground(skin.dialogPanel);
        panel = new LoadingPanel(skin, titleKey, steps, UiTheme.size("text.wrap.narrow"));
        add(panel).minWidth(WrapLabel.narrowest());
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                event.stop();
                return true;
            }
        });
    }

    /** Runs {@code steps} behind a loading overlay on {@code stage}, then {@code then} (on the same thread). */
    public static void run(Stage stage, ShellSkin skin, String titleKey, LoadProgress steps, Runnable then) {
        if (Gdx.gl == null || stage == null) {
            steps.runAll();
            then.run();
            return;
        }
        LoadingOverlay overlay = create(skin, titleKey, steps, then);
        stage.addActor(overlay);
        stage.setKeyboardFocus(overlay);
    }

    /**
     * LOAD-H3: {@code steps} behind the loading view while the screen under it is held ({@link Futtoboru#holdScreen}):
     * the screen is neither drawn nor acted and gets no input, so its database may be rebuilt off the render thread
     * ({@link Futtoboru#newGameSteps(Long, boolean, String, boolean)}). The view is drawn first; each frame after the
     * draw runs the steps a budget at a time (a background step only started or collected); when they are done the
     * screen comes back and {@code then} runs on the same thread. {@code batch}: the held screen's batch (the view
     * draws with it), or null. Without a window ({@code Gdx.gl} null: tests) everything runs at once.
     */
    public static void runHeld(Futtoboru game, Batch batch, String titleKey, LoadProgress steps, Runnable then) {
        if (Gdx.gl == null || game == null) {
            steps.runAll();
            then.run();
            return;
        }
        HeldBuild build = new HeldBuild(game, steps, then);
        game.holdScreen(new SaveLoadingView(titleKey, steps, build::poll, batch));
    }

    /** LOAD-H3: a build behind a held screen; {@link #poll} runs after each drawn frame of the view */
    private static final class HeldBuild {
        private final Futtoboru game;
        private final LoadProgress steps;
        private final Runnable then;
        private boolean over;

        HeldBuild(Futtoboru game, LoadProgress steps, Runnable then) {
            this.game = game;
            this.steps = steps;
            this.then = then;
        }

        void poll() {
            if (over) {
                return;
            }
            boolean finished;
            try {
                finished = steps.runFor(FRAME_BUDGET_NANOS);
            } catch (RuntimeException | Error e) {
                over = true;
                game.releaseScreen(); // the crash screen, not a bar that never moves
                throw e;
            }
            if (finished) {
                over = true;
                game.releaseScreen();
                then.run();
            }
        }
    }

    /** the overlay itself, not yet on a stage (the layout test builds it on a headless stage) */
    public static LoadingOverlay create(ShellSkin skin, String titleKey, LoadProgress steps, Runnable then) {
        return new LoadingOverlay(skin, titleKey, steps, then);
    }

    public LoadingPanel panel() {
        return panel;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        frames++;
        if (frames == 1) {
            return; // this frame is drawn first: the player sees the overlay before the work blocks
        }
        steps.runFor(FRAME_BUDGET_NANOS);
        panel.refresh();
        if (steps.finished()) {
            Stage stage = getStage();
            if (stage != null && stage.getKeyboardFocus() == this) {
                stage.setKeyboardFocus(null);
            }
            remove();
            then.run();
        }
    }
}

package com.rndmodgames.futtoboru.match.watch;

import com.rndmodgames.futtoboru.ui.UiStage;
import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;
import com.rndmodgames.futtoboru.match.ecs.view.ActorLabels;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.PitchArt;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-06c (RECRUITMENT_AND_TRIALS.md §5.5 item 4): a trial day watched in the match viewer. Each scene is drawn by its
 * own {@link MatchViewer} on a training field with no stands and no crowd; the camera frames the drill (the sprint's
 * leader, the goal end of the shots, duels and crosses: {@link ViewFrame#setCameraFocus}), every man wears his name
 * over his head, and the dock at the foot gives pause, the speed (1x 2x 4x), "next drill", "skip to the report" and,
 * once the day is over, "done". The trainer's lines come up as each drill ends. Watching changes nothing: the day's
 * knowledge was given when it was held ({@link ScenePlaylist}). Keys: SPACE pause, ESC skip, then done.
 */
public final class SceneWatchView {

    private static final double[] SPEEDS = GameOptions.watchSpeeds();

    private final ScenePlaylist playlist;
    private final String clubDataId;
    /** TS-03: where the day is held and the day's weather; null: the plain field of every scene before it. */
    private final TrialGround ground;
    private final Stage stage;
    private final SpriteBatch batch;
    private ViewFrame frame;
    private MatchViewer viewer;
    private final VisLabel title = new WrapLabel();
    private final VisLabel drill = new WrapLabel();
    private final VisLabel lines = new WrapLabel();
    private final VisTextButton pauseButton;
    private final VisTextButton nextButton;
    private final VisTextButton skipButton;
    private final VisTextButton doneButton;
    private final VisTable dock = new VisTable(true);
    private double speed = GameOptions.DEFAULT_WATCH_SPEED;
    private boolean paused;
    private boolean done;
    private boolean disposed;
    private int shownLines = -1;
    private int viewWidth = -1;
    private int viewHeight = -1;

    /**
     * @param root the game's root stream: the one the day was held on, so each scene is the one judged
     */
    public SceneWatchView(TrialDays.Session session, RandomSource root, String clubDataId) {
        this(session, root, clubDataId, null);
    }

    /**
     * TS-03: as above on {@code ground}, the club's own ground with its pitch, turf, light and the day's weather, or a
     * plain field ({@link TrialGround}).
     */
    public SceneWatchView(TrialDays.Session session, RandomSource root, String clubDataId, TrialGround ground) {
        this.playlist = new ScenePlaylist(session, root);
        this.clubDataId = clubDataId;
        this.ground = ground;
        batch = Gdx.gl == null ? null : new SpriteBatch(2000); // headless tests have no GL
        stage = new UiStage(UiScale.newViewport());
        pauseButton = new VisTextButton(LanguageModLoader.getValue("scene_pause"), UiTheme.style("button.toggle"));
        nextButton = new VisTextButton(LanguageModLoader.getValue("scene_next"));
        skipButton = new VisTextButton(LanguageModLoader.getValue("scene_skip"));
        doneButton = new VisTextButton(LanguageModLoader.getValue("scene_done"));
        stage.addActor(buildDock(session));
        buildViewer();
        refresh();
        Log.info(Log.UI_MATCH, "SceneWatchView", "watching a trial day of " + session.scenes().size() + " scenes");
    }

    private VisTable buildDock(TrialDays.Session session) {
        dock.setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper")));
        dock.pad(UiTheme.space("sm"));
        title.setText(LanguageModLoader.format("scene_watch_title", TrialDays.fullName(session.man())));
        title.setColor(UiTheme.color("ticker.ink"));
        title.setFontScale(UiTheme.fontScale("subheading"));
        drill.setColor(UiTheme.color("ticker.ink"));
        lines.setColor(UiTheme.color("ticker.ink"));
        lines.setWrap(true);
        lines.setAlignment(Align.topLeft);
        VisTable controls = new VisTable(true);
        controls.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(pauseButton, "tip_ux_scene_pause"));
        ButtonGroup<VisTextButton> speeds = new ButtonGroup<>();
        for (double s : SPEEDS) {
            VisTextButton b = new VisTextButton((int) s + "x", UiTheme.style("button.toggle"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, "tip_ux_scene_speed");
            b.setProgrammaticChangeEvents(false);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    setSpeed(s);
                }
            });
            speeds.add(b);
            controls.add(b);
        }
        speeds.getButtons().get(0).setChecked(true);
        controls.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(nextButton, "tip_ux_scene_next"));
        controls.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(skipButton, "tip_ux_scene_skip"));
        controls.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(doneButton, "tip_ux_scene_done"));
        pauseButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setPaused(pauseButton.isChecked());
            }
        });
        nextButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                next();
            }
        });
        skipButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                skip();
            }
        });
        doneButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                finish();
            }
        });
        dock.add(title).left().row();
        dock.add(drill).left().row();
        dock.add(lines).growX().left().row();
        dock.add(controls).left();
        return dock;
    }

    /** A viewer for the scene now on the pitch: a training field, no stands, no crowd, names over every man. */
    private void buildViewer() {
        if (viewer != null) {
            viewer.dispose();
        }
        if (Gdx.gl == null) {
            viewer = null; // headless: the playlist runs, nothing is drawn
            return;
        }
        frame = sceneFrame(GraphicsQuality.load(), playlist.live(), clubDataId, new ActorLabels.Names() {
            @Override
            public String surname(int team, int slot) {
                return playlist.surname(team, slot);
            }

            @Override
            public String position(int team, int slot) {
                return null;
            }
        }, ground);
        frame.setBatch(batch);
        viewer = new MatchViewer(playlist.live().world(), frame, new ViewerClock(playlist.live().world().tickSeconds()),
                playlist::tick);
        if (ground != null) {
            viewer.setWeather(ground.weather().surface(), ground.weather().wetness()); // the day's weather, view only
        }
        viewer.setSpeed(speed);
        viewer.setPaused(paused);
        viewWidth = -1;
    }

    /**
     * The view of one trial scene as this screen draws it (VIEW-PERF: the headless budget test builds the same one):
     * a training field with no stands, the scene's spectators, a name over every man and, for a drill, the camera on
     * the drill. The caller sets the batch.
     */
    public static ViewFrame sceneFrame(GraphicsQuality gfx, TrialScenes.Live live, String clubDataId,
            ActorLabels.Names names) {
        return sceneFrame(gfx, live, clubDataId, names, null);
    }

    /**
     * As {@link #sceneFrame(GraphicsQuality, TrialScenes.Live, String, ActorLabels.Names)} on {@code ground} (TS-03):
     * its pitch, stands, turf, era look and light. The weather is the viewer's ({@code MatchViewer#setWeather}).
     */
    public static ViewFrame sceneFrame(GraphicsQuality gfx, TrialScenes.Live live, String clubDataId,
            ActorLabels.Names names, TrialGround ground) {
        ViewFrame frame = new ViewFrame(gfx);
        if (ground == null) {
            PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
            frame.setPitch(pitch, PitchArt.Style.of1888(), live.input().forkName().hashCode());
            frame.setStands(null); // a training field: pitch P1 with no stands drawn
        } else {
            ground.apply(frame, live.input().forkName().hashCode()); // a plain field has no stands either
        }
        frame.setSprites(new IndexActorSprites(IndexActorSprites.DEFAULT_SEASON, clubDataId, clubDataId));
        frame.setCrowdSize(live.input().spectators());
        frame.setLabelMode(LabelPass.Mode.ALL);
        frame.setNames(names);
        if (live.input().type().drill()) { // a match (trial or practice game) follows the ball
            // the viewer is rebuilt for each scene, so this live is the one shown; the drill's x is in the sim's pitch
            frame.setCameraFocus(() -> frame.pitchMap().x(live.focusX()));
        }
        return frame;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        pauseButton.setChecked(paused);
        if (viewer != null) {
            viewer.setPaused(paused);
        }
    }

    public void setSpeed(double speed) {
        this.speed = speed;
        if (viewer != null) {
            viewer.setSpeed(speed);
        }
    }

    /** "Next drill": the rest of this one at once, then the next on the pitch. */
    public void next() {
        if (playlist.next()) {
            buildViewer();
        }
        refresh();
    }

    /** "Skip to the report": every drill left at once. */
    public void skip() {
        playlist.skipAll();
        refresh();
    }

    public void finish() {
        done = true;
    }

    public boolean active() {
        return !done;
    }

    public ScenePlaylist playlist() {
        return playlist;
    }

    /** The dock (tests read its buttons and lines). */
    public VisTable dock() {
        return dock;
    }

    public Stage stage() {
        return stage;
    }

    /** Runs the scene shown headless for {@code ticks} ticks (the headless flow test; the viewer's step otherwise). */
    void tickHeadless(int ticks) {
        for (int i = 0; i < ticks && !playlist.live().finished(); i++) {
            playlist.tick();
        }
        refresh();
    }

    private void refresh() {
        drill.setText(LanguageModLoader.format("scene_drill_of", playlist.number(), playlist.count(),
                LanguageModLoader.getValue(playlist.scene().type().labelKey())));
        if (playlist.lines().size() != shownLines) {
            shownLines = playlist.lines().size();
            lines.setText(String.join("\n", playlist.lines()));
        }
        boolean over = playlist.finished();
        nextButton.setDisabled(over || playlist.number() >= playlist.count());
        skipButton.setDisabled(over);
        doneButton.setDisabled(!over);
    }

    public InputProcessor input() {
        InputAdapter keys = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.SPACE) {
                    setPaused(!paused);
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    if (playlist.finished()) {
                        finish();
                    } else {
                        skip();
                    }
                    return true;
                }
                return false;
            }
        };
        return new InputMultiplexer(stage, keys);
    }

    public void resize(int width, int height) {
        UiScale.updateStageViewport(stage, width, height);
        viewWidth = -1;
    }

    public void render(float delta) {
        if (disposed) {
            return;
        }
        UiTheme.clearScreen();
        if (playlist.betweenScenes() && !paused) {
            next(); // the next drill follows on its own
        }
        if (viewer != null) {
            int bw = Gdx.graphics.getBackBufferWidth();
            int bh = Gdx.graphics.getBackBufferHeight();
            if (bw != viewWidth || bh != viewHeight) {
                viewWidth = bw;
                viewHeight = bh;
                viewer.view().viewCamera().resize(bw, bh);
            }
            Gdx.gl.glViewport(0, 0, bw, bh);
            viewer.frame(Math.min(0.1, delta));
        }
        refresh();
        layoutDock();
        stage.getViewport().apply(true);
        stage.act(delta);
        stage.draw();
    }

    /** The dock across the foot of the window, as wide as the window. */
    void layoutDock() {
        float w = stage.getViewport().getWorldWidth();
        dock.setWidth(w);
        dock.invalidate();
        dock.setHeight(dock.getPrefHeight());
        dock.setPosition(0, 0);
        dock.validate();
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (viewer != null) {
            viewer.dispose();
        }
        stage.dispose();
        if (batch != null) {
            batch.dispose();
        }
    }
}

package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;

/**
 * R-06c: the order of a watched trial day, without GL (the view draws it, {@link SceneWatchView}): one scene at a
 * time, each from its own stream under the game's root (so each is the scene the day was judged on); "next drill"
 * plays the rest of the current scene at once, "skip" plays every scene left, and the trainer's line for a scene shows
 * once it is over. Never changes the game: the day's knowledge was given when it was held.
 */
public final class ScenePlaylist {

    private final TrialDays.Session session;
    private final RandomSource root;
    private int index;
    private TrialScenes.Live live;
    private final List<String> shown = new ArrayList<>();

    public ScenePlaylist(TrialDays.Session session, RandomSource root) {
        if (session == null || root == null || session.scenes().isEmpty()) {
            throw new IllegalArgumentException("a session with scenes and a root are required");
        }
        this.session = session;
        this.root = root;
        this.live = TrialScenes.start(session.scenes().get(0), root);
    }

    public TrialDays.Session session() {
        return session;
    }

    /** The scene on the pitch now (the last one once the day is over). */
    public TrialScenes.Live live() {
        return live;
    }

    public SceneInput scene() {
        return live.input();
    }

    /** 1-based number of the scene shown. */
    public int number() {
        return index + 1;
    }

    public int count() {
        return session.scenes().size();
    }

    /** One simulation tick of the scene shown (the viewer's step); notes its line when it ends. */
    public void tick() {
        if (!live.finished()) {
            live.tick();
            if (live.finished()) {
                reveal();
            }
        }
    }

    /** The scene shown is over and another follows. */
    public boolean betweenScenes() {
        return live.finished() && index + 1 < count();
    }

    /** Every scene has been played. */
    public boolean finished() {
        return live.finished() && index + 1 >= count();
    }

    /** Plays the rest of the scene shown at once. */
    public void finishScene() {
        while (!live.finished()) {
            tick();
        }
    }

    /**
     * Goes on to the next scene (playing the rest of this one first).
     *
     * @return true when a new scene is on the pitch (the view builds a new viewer for its world)
     */
    public boolean next() {
        finishScene();
        if (index + 1 >= count()) {
            return false;
        }
        index++;
        live = TrialScenes.start(session.scenes().get(index), root);
        return true;
    }

    /** Plays every scene left, to the report. */
    public void skipAll() {
        finishScene();
        while (next()) {
            finishScene();
        }
    }

    /** The trainer's lines of the scenes played so far. */
    public List<String> lines() {
        return java.util.Collections.unmodifiableList(shown);
    }

    /** The label over a drawn man: his surname, or null for a stand-in. */
    public String surname(int team, int slot) {
        SceneParticipant p = live.participant(team, slot);
        return p == null || p.name().isEmpty() ? null : p.name();
    }

    private void reveal() {
        List<String> report = session.day().getReport();
        if (session.day().isGame()) {
            shown.addAll(report); // FU-PRACTICEWATCH: one scene, the whole game's report
        } else if (index < report.size()) {
            shown.add(report.get(index));
        }
    }
}

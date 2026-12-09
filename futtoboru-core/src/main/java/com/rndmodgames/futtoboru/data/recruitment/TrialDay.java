package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * R-06b: a trial day a club held for a man on its own ground: the drills of the trial scenes (R-06a), who watched,
 * the minutes of him they saw and the report the trainer wrote. The scenes replay from the session key and the
 * scene types on the same day. Saved in {@code SaveGame.trialDays} (optional, saveVersion 3).
 */
public class TrialDay implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long club;
    private Long player;
    private LocalDateTime date;
    /** the scenes' streams are {@code "scene:" + session + ":" + index} */
    private String session;
    /** the scene types in order (SceneType names) */
    private List<String> scenes = new ArrayList<>();
    /** the observers who were there (exposure keys) */
    private List<String> observers = new ArrayList<>();
    private float minutes;
    /** the trainer's report, one line per scene */
    private List<String> report = new ArrayList<>();
    /** TS-01: "DRILLS" or "GAME" (a practice game, resolved without scenes); null in older saves = drills */
    private String kind;

    public TrialDay() {
    }

    public TrialDay(Long club, Long player, LocalDateTime date, String session) {
        this.club = club;
        this.player = player;
        this.date = date;
        this.session = session;
    }

    public Long getClub() {
        return club;
    }

    public Long getPlayer() {
        return player;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public String getSession() {
        return session;
    }

    public List<String> getScenes() {
        if (scenes == null) {
            scenes = new ArrayList<>();
        }
        return scenes;
    }

    public List<String> getObservers() {
        if (observers == null) {
            observers = new ArrayList<>();
        }
        return observers;
    }

    public float getMinutes() {
        return minutes;
    }

    public void setMinutes(float minutes) {
        this.minutes = minutes;
    }

    public List<String> getReport() {
        if (report == null) {
            report = new ArrayList<>();
        }
        return report;
    }

    public boolean isGame() {
        return "GAME".equals(kind);
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getKind() {
        return kind == null ? "DRILLS" : kind;
    }
}

package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * G-09: a club's training: the week's plan (one activity a day Monday to Saturday; Sunday is rest), its intensity,
 * the special weeks away booked before cup ties, and the reports of the last weeks. Kept on its {@link Club} (saved
 * with it, optional: an older save reads it as null and the club trains to its era's default plan).
 *
 * <p>Until the player sets his own plan ({@link #isChosen()}), a club trains to the era plan of
 * {@code gamedata/core/training/plans.json}; every AI club does.
 */
public class ClubTraining implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Monday to Saturday. */
    public static final int DAYS = 6;

    /** Activity data ids, Monday first; empty until the player sets a plan. */
    private List<String> days = new ArrayList<>();
    /** Intensity data id; null = the era plan's. */
    private String intensity;
    /** True once the player set this club's plan (AI clubs never do). */
    private Boolean chosen;
    /** TR-2t: the plan template id the week came from (null = set by hand or the era plan untouched). */
    private String template;
    private List<SpecialTrainingWeek> weeks = new ArrayList<>();
    /** The week being trained (closed every Monday into {@link #reports}). */
    private TrainingWeekReport current;
    /** The last weeks, oldest first. */
    private List<TrainingWeekReport> reports = new ArrayList<>();

    public ClubTraining() {
    }

    public List<String> getDays() {
        if (days == null) {
            days = new ArrayList<>();
        }
        return days;
    }

    public void setDays(List<String> days) {
        this.days = days != null ? new ArrayList<>(days) : new ArrayList<>();
    }

    public String getIntensity() {
        return intensity;
    }

    public void setIntensity(String intensity) {
        this.intensity = intensity;
    }

    public boolean isChosen() {
        return Boolean.TRUE.equals(chosen) && getDays().size() == DAYS;
    }

    public void setChosen(boolean chosen) {
        this.chosen = chosen;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public List<SpecialTrainingWeek> getWeeks() {
        if (weeks == null) {
            weeks = new ArrayList<>();
        }
        return weeks;
    }

    public TrainingWeekReport getCurrent() {
        return current;
    }

    public void setCurrent(TrainingWeekReport current) {
        this.current = current;
    }

    public List<TrainingWeekReport> getReports() {
        if (reports == null) {
            reports = new ArrayList<>();
        }
        return reports;
    }
}

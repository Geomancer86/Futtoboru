package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * G-09: what one week of training did for a club (the Training screen shows it in period words): sessions and rest
 * days, attribute steps won and lost by trained work, men hurt at training, the squad's mean condition at the end,
 * the intensity and a special week away if there was one.
 */
public class TrainingWeekReport implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime weekStart;
    private Integer sessions = 0;
    private Integer rests = 0;
    private Integer gains = 0;
    private Integer losses = 0;
    private Integer injuries = 0;
    private Float condition;
    private String intensity;
    /** {@code training/weeks.json} id of a week away trained in this week, or null. */
    private String special;
    /** TR-2t: the plan template id the week was trained to, or null. */
    private String template;
    /** TR-3a: the squad's mean fatigue at the week's close (0..100), or null (older saves). */
    private Float fatigue;
    /** TR-3a: the squad's mean sharpness (match fitness capped by the work done) at the week's close, or null. */
    private Float edge;
    /** TR-3a: days this week the ground was frozen / heavy and wet at the club's training ground (null = none). */
    private Integer frostDays;
    private Integer heavyDays;

    /** TR-5a: sessions the captain took, his name and whether the men took to him (optional in saves). */
    private Integer captainSessions;
    private String captainName;
    private Boolean captainRespected;
    /** TR-5a: days a committee man watched the walks, his name, days he soured the men or overruled the trainer. */
    private Integer visits;
    private String visitor;
    private Integer souredDays;
    private Integer overruledDays;
    /** DEPTH-INDIV: training notes of the week, "man id|kind id|up" or "...|stale" (null: none, older saves) */
    private java.util.List<String> notes;

    public TrainingWeekReport() {
    }

    public TrainingWeekReport(LocalDateTime weekStart, String intensity) {
        this.weekStart = weekStart;
        this.intensity = intensity;
    }

    public LocalDateTime getWeekStart() {
        return weekStart;
    }

    public int getSessions() {
        return sessions != null ? sessions : 0;
    }

    public int getRests() {
        return rests != null ? rests : 0;
    }

    public int getGains() {
        return gains != null ? gains : 0;
    }

    public int getLosses() {
        return losses != null ? losses : 0;
    }

    public int getInjuries() {
        return injuries != null ? injuries : 0;
    }

    public Float getCondition() {
        return condition;
    }

    public void setCondition(Float condition) {
        this.condition = condition;
    }

    public String getIntensity() {
        return intensity;
    }

    public void setIntensity(String intensity) {
        this.intensity = intensity;
    }

    public String getSpecial() {
        return special;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public void setSpecial(String special) {
        this.special = special;
    }

    public Float getFatigue() {
        return fatigue;
    }

    public void setFatigue(Float fatigue) {
        this.fatigue = fatigue;
    }

    public Float getEdge() {
        return edge;
    }

    public void setEdge(Float edge) {
        this.edge = edge;
    }

    public int getFrostDays() {
        return frostDays != null ? frostDays : 0;
    }

    public int getHeavyDays() {
        return heavyDays != null ? heavyDays : 0;
    }

    public void addFrostDay() {
        frostDays = getFrostDays() + 1;
    }

    public void addHeavyDay() {
        heavyDays = getHeavyDays() + 1;
    }

    public void addSession() {
        sessions = getSessions() + 1;
    }

    public void addRest() {
        rests = getRests() + 1;
    }

    public void addInjury() {
        injuries = getInjuries() + 1;
    }

    /** One trained attribute change (+1 a gain, -1 a loss, 0 nothing). */
    public void addChange(int change) {
        if (change > 0) {
            gains = getGains() + change;
        } else if (change < 0) {
            losses = getLosses() - change;
        }
    }

    public int getCaptainSessions() {
        return captainSessions != null ? captainSessions : 0;
    }

    public String getCaptainName() {
        return captainName;
    }

    public boolean isCaptainRespected() {
        return Boolean.TRUE.equals(captainRespected);
    }

    /** TR-5a: the captain took a session. */
    public void addCaptainSession(String name, boolean respected) {
        captainSessions = getCaptainSessions() + 1;
        captainName = name;
        captainRespected = respected;
    }

    public int getVisits() {
        return visits != null ? visits : 0;
    }

    public String getVisitor() {
        return visitor;
    }

    public int getSouredDays() {
        return souredDays != null ? souredDays : 0;
    }

    public int getOverruledDays() {
        return overruledDays != null ? overruledDays : 0;
    }

    /** TR-5a: a committee man watched the day's session; it went well, soured the men or overruled the trainer. */
    public void addVisit(String name, boolean soured, boolean overruled) {
        visits = getVisits() + 1;
        visitor = name;
        if (soured) {
            souredDays = getSouredDays() + 1;
        }
        if (overruled) {
            overruledDays = getOverruledDays() + 1;
        }
    }

    /** @return the week's training notes ("man id|kind id|up/stale"); never null */
    public java.util.List<String> getNotes() {
        return notes != null ? notes : java.util.List.of();
    }

    public void addNote(String note) {
        if (notes == null) {
            notes = new java.util.ArrayList<>();
        }
        notes.add(note);
    }
}

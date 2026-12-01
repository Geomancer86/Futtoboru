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
}

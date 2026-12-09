package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * TR-2: a training week as a grid, Monday to Saturday by morning and afternoon. Each cell is a session kind (a
 * {@code training/activities.json} id; an empty afternoon is no second session) with its own pace (an intensity id;
 * empty = the week's {@link #getIntensity()}). Sunday is always rest. A grid made from a template or the era plan
 * has its plan's days in the mornings, no afternoons and no paces of its own: exactly the single-session week of
 * before (saved optional on {@link ClubTraining}; an older save reads none and trains to its template's grid).
 */
public class TrainingGrid implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Monday to Saturday. */
    public static final int DAYS = ClubTraining.DAYS;
    /** An empty cell: no afternoon session, or the week's pace. */
    public static final String NONE = "";

    private List<String> am = new ArrayList<>();
    private List<String> pm = new ArrayList<>();
    private List<String> amPace = new ArrayList<>();
    private List<String> pmPace = new ArrayList<>();
    private String intensity;

    public TrainingGrid() {
    }

    /** @return the single-session week: {@code days} in the mornings at {@code intensity}, no afternoons */
    public static TrainingGrid single(List<String> days, String intensity) {
        TrainingGrid g = new TrainingGrid();
        for (int d = 0; d < DAYS; d++) {
            g.am.add(days != null && d < days.size() && days.get(d) != null ? days.get(d) : "rest");
            g.pm.add(NONE);
            g.amPace.add(NONE);
            g.pmPace.add(NONE);
        }
        g.intensity = intensity;
        return g;
    }

    /** @return a copy (editing it leaves this one alone) */
    public TrainingGrid copy() {
        TrainingGrid g = single(getAm(), intensity);
        for (int d = 0; d < DAYS; d++) {
            g.pm.set(d, cell(pm, d));
            g.amPace.set(d, cell(amPace, d));
            g.pmPace.set(d, cell(pmPace, d));
        }
        return g;
    }

    private static String cell(List<String> list, int d) {
        String v = list != null && d < list.size() ? list.get(d) : null;
        return v != null ? v : NONE;
    }

    private static void put(List<String> list, int d, String v) {
        while (list.size() <= d) {
            list.add(NONE);
        }
        list.set(d, v != null ? v : NONE);
    }

    private static String orNull(String v) {
        return v == null || v.isEmpty() ? null : v;
    }

    /** @return the six morning sessions, Monday first */
    public List<String> getAm() {
        List<String> out = new ArrayList<>();
        for (int d = 0; d < DAYS; d++) {
            String v = cell(am, d);
            out.add(v.isEmpty() ? "rest" : v);
        }
        return out;
    }

    /** @return the morning session of weekday {@code d} (0 = Monday) */
    public String am(int d) {
        String v = cell(am, d);
        return v.isEmpty() ? "rest" : v;
    }

    /** @return the afternoon session of weekday {@code d}, or null for none */
    public String pm(int d) {
        return orNull(cell(pm, d));
    }

    /** @return the morning's own pace, or null for the week's */
    public String amPace(int d) {
        return orNull(cell(amPace, d));
    }

    /** @return the afternoon's own pace, or null for the week's */
    public String pmPace(int d) {
        return orNull(cell(pmPace, d));
    }

    public void setAm(int d, String activity) {
        put(am, d, activity != null ? activity : "rest");
    }

    public void setPm(int d, String activity) {
        put(pm, d, activity);
    }

    public void setAmPace(int d, String pace) {
        put(amPace, d, pace);
    }

    public void setPmPace(int d, String pace) {
        put(pmPace, d, pace);
    }

    /** @return the week's pace (intensity id) */
    public String getIntensity() {
        return intensity;
    }

    public void setIntensity(String intensity) {
        this.intensity = intensity;
    }

    /** @return true when a cell holds more than the single-session week (an afternoon or a pace of its own) */
    public boolean hasExtras() {
        for (int d = 0; d < DAYS; d++) {
            if (pm(d) != null || amPace(d) != null || pmPace(d) != null) {
                return true;
            }
        }
        return false;
    }

    /** @return the number of afternoon sessions in the week */
    public int afternoons() {
        int n = 0;
        for (int d = 0; d < DAYS; d++) {
            if (pm(d) != null) {
                n++;
            }
        }
        return n;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof TrainingGrid g)) {
            return false;
        }
        for (int d = 0; d < DAYS; d++) {
            if (!am(d).equals(g.am(d)) || !java.util.Objects.equals(pm(d), g.pm(d))
                    || !java.util.Objects.equals(amPace(d), g.amPace(d))
                    || !java.util.Objects.equals(pmPace(d), g.pmPace(d))) {
                return false;
            }
        }
        return java.util.Objects.equals(intensity, g.intensity);
    }

    @Override
    public int hashCode() {
        return getAm().hashCode() * 31 + java.util.Objects.hashCode(intensity);
    }

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder("[").append(intensity).append(' ');
        for (int d = 0; d < DAYS; d++) {
            s.append(am(d)).append(amPace(d) != null ? "@" + amPace(d) : "");
            if (pm(d) != null) {
                s.append('+').append(pm(d)).append(pmPace(d) != null ? "@" + pmPace(d) : "");
            }
            s.append(d < DAYS - 1 ? " " : "]");
        }
        return s.toString();
    }
}

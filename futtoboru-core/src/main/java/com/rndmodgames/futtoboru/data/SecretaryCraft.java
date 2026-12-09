package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * CAREER-04a (docs/design/DIFFICULTY.md section 2, SECRETARY_CAREER.md section 3.3): what a man learns by doing, beside
 * his judging ({@link StaffJudgement}, the four judging groups grow here too). Three skills of the desk on the 3..23
 * scale (negotiating, administration, press handling) and his familiarity with coaching and tactics, plus the
 * bookkeeping of learning: the practice of the week not yet turned into growth, the part of a point earned, the points
 * learned this season (the season cap), the deeds of the last 30 days (the repeat rules) and the last why lines. All
 * optional in saves (an older save gets the defaults on first use, no {@code SAVE_VERSION} bump). Draw-free: nothing
 * here is random. The engine is {@code engine.career.CraftLearning}.
 */
public class SecretaryCraft implements Serializable {

    private static final long serialVersionUID = 1L;

    /** placeholder (D30): a clerk's start (DIFFICULTY.md 2.4: administration 8, others 6) until CAREER-07 backgrounds */
    public static final int DEFAULT_ADMINISTRATION = 8;
    public static final int DEFAULT_OTHER = 6;

    private Integer negotiating;
    private Integer administration;
    private Integer press;
    private Integer tactics;
    /** skill id to the practice of the running week, turned into growth on Mondays */
    private Map<String, Double> practice = new TreeMap<>();
    /** skill id to the part of the next point earned (0..1) */
    private Map<String, Double> progress = new TreeMap<>();
    /** skill id to the points learned this season ({@link #season}) */
    private Map<String, Integer> seasonGain = new TreeMap<>();
    /** skill id to the kind of the last deed that taught it (for the why line) */
    private Map<String, String> lastKind = new TreeMap<>();
    /** the season (its first year, from 1 July) {@link #seasonGain} counts */
    private Integer season;
    /** the deeds of the last 30 days: {@code yyyy-mm-dd|kind|matter} */
    private List<String> deeds = new ArrayList<>();
    /** the last why lines ({@code engine.inbox.WhyLine} specs), newest last */
    private List<String> why = new ArrayList<>();

    /** CAREER-04c: mentor key to the day (yyyy-mm-dd) he was first seen at the club (the 8-week rule); optional in saves */
    private Map<String, String> mentorSince = new TreeMap<>();

    /** CAREER-11: the language he takes evening classes in (null: none); optional in saves */
    private String classesLanguage;
    /** CAREER-11: language id to the months of credit toward the next level; optional in saves */
    private Map<String, Double> languageCredit = new TreeMap<>();
    /** CAREER-11: how fast he learns languages (null: 1; a "born linguist" pick sets 2) */
    private Double languageRate;

    /** DIFF-04: the game aids he took at New Career ({@code engine.career.RpgPicks} entries); optional in saves, empty for an AI man */
    private List<String> picks;

    /** CAREER-05: style key ({@code engine.team.Familiarity} layer key) to his familiarity 0..100; optional in saves */
    private Map<String, Double> styles;

    /** SUCC-02: skill id to the points lost at a succession still to be won back faster; optional in saves */
    private Map<String, Double> relearn;
    /** SUCC-02: the growth multiplier while a skill's relearn pool lasts (null: no pool) */
    private Double relearnRate;

    public SecretaryCraft() {
    }

    /** SUCC-02: @return the relearn pool per skill (a live map; empty when he inherited none) */
    public Map<String, Double> getRelearn() {
        if (relearn == null) {
            relearn = new TreeMap<>();
        }
        return relearn;
    }

    public double getRelearnRate() {
        return relearnRate != null ? relearnRate : 1.0;
    }

    public void setRelearnRate(Double relearnRate) {
        this.relearnRate = relearnRate;
    }

    /** SUCC-02: @return the growth multiplier of a skill now: the relearn rate while its pool lasts, else 1 */
    public double relearnFactor(String skill) {
        return relearn != null && relearn.getOrDefault(skill, 0.0) > 0 ? getRelearnRate() : 1.0;
    }

    /** SUCC-02: one point grown in a skill spends one point of its relearn pool */
    public void spendRelearn(String skill) {
        if (relearn == null) {
            return;
        }
        double left = relearn.getOrDefault(skill, 0.0) - 1;
        if (left > 0) {
            relearn.put(skill, left);
        } else {
            relearn.remove(skill);
        }
    }

    /** DIFF-04: @return his game-aid pick entries (a copy-free live list; empty when he has none) */
    public List<String> getPicks() {
        if (picks == null) {
            picks = new ArrayList<>();
        }
        return picks;
    }

    /** DIFF-04: @return true when he has any pick (does not create the list) */
    public boolean hasPicks() {
        return picks != null && !picks.isEmpty();
    }

    /** @return his familiarity per style he has run (a copy-free live map; empty for an older save) */
    public Map<String, Double> getStyles() {
        if (styles == null) {
            styles = new TreeMap<>();
        }
        return styles;
    }

    /** @return true when he has run any style (does not create the map) */
    public boolean hasStyles() {
        return styles != null && !styles.isEmpty();
    }

    public Map<String, String> getMentorSince() {
        if (mentorSince == null) {
            mentorSince = new TreeMap<>();
        }
        return mentorSince;
    }

    public String getClassesLanguage() {
        return classesLanguage;
    }

    public void setClassesLanguage(String classesLanguage) {
        this.classesLanguage = classesLanguage;
    }

    public Map<String, Double> getLanguageCredit() {
        if (languageCredit == null) {
            languageCredit = new TreeMap<>();
        }
        return languageCredit;
    }

    public double getLanguageRate() {
        return languageRate != null ? languageRate : 1.0;
    }

    public void setLanguageRate(Double languageRate) {
        this.languageRate = languageRate;
    }

    public int getNegotiating() {
        return negotiating != null ? negotiating : DEFAULT_OTHER;
    }

    public void setNegotiating(Integer negotiating) {
        this.negotiating = negotiating;
    }

    public int getAdministration() {
        return administration != null ? administration : DEFAULT_ADMINISTRATION;
    }

    public void setAdministration(Integer administration) {
        this.administration = administration;
    }

    public int getPress() {
        return press != null ? press : DEFAULT_OTHER;
    }

    public void setPress(Integer press) {
        this.press = press;
    }

    public int getTactics() {
        return tactics != null ? tactics : DEFAULT_OTHER;
    }

    public void setTactics(Integer tactics) {
        this.tactics = tactics;
    }

    public Map<String, Double> getPractice() {
        if (practice == null) {
            practice = new TreeMap<>();
        }
        return practice;
    }

    public Map<String, Double> getProgress() {
        if (progress == null) {
            progress = new TreeMap<>();
        }
        return progress;
    }

    public Map<String, Integer> getSeasonGain() {
        if (seasonGain == null) {
            seasonGain = new TreeMap<>();
        }
        return seasonGain;
    }

    public Map<String, String> getLastKind() {
        if (lastKind == null) {
            lastKind = new TreeMap<>();
        }
        return lastKind;
    }

    public Integer getSeason() {
        return season;
    }

    public void setSeason(Integer season) {
        this.season = season;
    }

    public List<String> getDeeds() {
        if (deeds == null) {
            deeds = new ArrayList<>();
        }
        return deeds;
    }

    public List<String> getWhy() {
        if (why == null) {
            why = new ArrayList<>();
        }
        return why;
    }
}

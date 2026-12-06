package com.rndmodgames.futtoboru.engine.messages;

import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PRESS-01 (D60 P5): the numbers of press relations and of the three new committee motions, read from the
 * {@code press-*} and {@code motion-*} records of {@code gamedata/core/committee/rules.json} (all
 * {@code placeholder}, D30) over the code defaults below. {@code DatabaseLoader} installs the loaded set once at
 * build ({@link #install}); until then (a test world) the defaults answer. Nothing here looks the database up.
 */
public final class PressRules {

    public static final String SHARP_AT = "press-sharp-at";
    public static final String SOFT_AT = "press-soft-at";
    public static final String NEEDLES_SHARP = "press-needles-sharp";
    public static final String ATTENTION_PER_BAND = "press-attention-per-band";
    public static final String WEEK_DAYS = "press-statement-days";
    public static final String AI_BLUNT_BELOW = "press-ai-blunt-below";
    public static final String AI_CIVIL_ABOVE = "press-ai-civil-above";
    /** DEPTH-PRESS: what a sharp (-) or soft (+) paper does to the committee and the terraces once a month */
    public static final String STANCE_CONFIDENCE = "press-stance-confidence";
    public static final String STANCE_MOOD = "press-stance-mood";
    /** DEPTH-PRESS: days the secretary has to answer a reporter's letter */
    public static final String REPORTER_DAYS = "press-reporter-days";

    public static final String ADMISSION_STEP = "motion-admission-step-percent";
    public static final String ADMISSION_MAX = "motion-admission-max-percent";
    public static final String ADMISSION_MOOD = "motion-admission-mood";
    public static final String TRAINER_RISE = "motion-trainer-rise-percent";
    public static final String FAMOUS_GUARANTEE = "motion-famous-guarantee-pence";
    public static final String FAMOUS_NOTICE_DAYS = "motion-famous-notice-days";
    public static final String HARD_ADMISSION = "motion-hard-admission";
    public static final String HARD_TRAINER = "motion-hard-trainer";
    public static final String HARD_FAMOUS = "motion-hard-famous";

    private static PressRules installed;
    private static Press installedPress;

    private final Map<String, Double> values;

    private PressRules(Map<String, Double> values) {
        this.values = values;
    }

    /** @return the data id of one move of a statement: {@code press-praise-men-relation} */
    static String key(String statement, String part) {
        return "press-" + statement.replace('_', '-') + "-" + part;
    }

    private static Map<String, Double> base() {
        Map<String, Double> m = new TreeMap<>();
        m.put(SHARP_AT, 30.0);
        m.put(SOFT_AT, 25.0);
        m.put(NEEDLES_SHARP, 3.0);
        m.put(ATTENTION_PER_BAND, 0.25);
        m.put(WEEK_DAYS, 7.0);
        m.put(AI_BLUNT_BELOW, 0.35);
        m.put(AI_CIVIL_ABOVE, 0.65);
        m.put(STANCE_CONFIDENCE, 1.0);
        m.put(STANCE_MOOD, 1.0);
        m.put(REPORTER_DAYS, 3.0);
        for (String s : PressRelations.STATEMENTS) {
            m.put(key(s, "relation"), PressRelations.defaultMove(s)[0]);
            m.put(key(s, "supporters"), PressRelations.defaultMove(s)[1]);
            m.put(key(s, "confidence"), PressRelations.defaultMove(s)[2]);
        }
        m.put(ADMISSION_STEP, 10.0);
        m.put(ADMISSION_MAX, 130.0);
        m.put(ADMISSION_MOOD, -1.0);
        m.put(TRAINER_RISE, 10.0);
        m.put(FAMOUS_GUARANTEE, 2400.0);
        m.put(FAMOUS_NOTICE_DAYS, 14.0);
        m.put(HARD_ADMISSION, 0.1);
        m.put(HARD_TRAINER, 0.05);
        m.put(HARD_FAMOUS, 0.05);
        return m;
    }

    /** @return the code defaults (tests, a world with no data) */
    public static PressRules defaults() {
        return new PressRules(base());
    }

    /** @return the numbers of the loaded data over the defaults */
    public static PressRules from(GameData data) {
        Map<String, Double> m = base();
        if (data != null) {
            for (DataRecord r : data.all(GameData.COMMITTEE_RULE)) {
                BigDecimal v = r.has("value") && (r.id().startsWith("press-") || r.id().startsWith("motion-"))
                        ? r.decimal("value") : null;
                if (v != null) {
                    m.put(r.id(), v.doubleValue());
                }
            }
        }
        return new PressRules(m);
    }

    /** Called by the database loader at build, so the engine reads the data's numbers without looking it up. */
    public static synchronized void install(PressRules rules, Press press) {
        installed = rules;
        installedPress = press;
    }

    /** @return the installed papers (the engine step reads them here), none in a world with no data */
    public static synchronized Press currentPress() {
        return installedPress != null ? installedPress : Press.none();
    }

    /** @return the installed numbers, else the defaults */
    public static synchronized PressRules current() {
        return installed != null ? installed : defaults();
    }

    public double get(String id) {
        Double v = values.get(id);
        return v != null ? v : 0;
    }

    public int getInt(String id) {
        return (int) Math.round(get(id));
    }

    /** @return the three moves of a statement: the paper's relation, the supporters' mood, the committee's confidence */
    public double[] move(String statement) {
        return new double[] { get(key(statement, "relation")), get(key(statement, "supporters")),
                get(key(statement, "confidence")) };
    }
}

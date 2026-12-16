package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CAL-01e: the 1888 running-cost figures of {@link ExpenseCalculator} (ground-value shares, staff wages, kit,
 * administration, the other weekly costs) as data: {@code gamedata/core/finances/rules.json}, kind
 * {@code finance-rule}. All are placeholders (D30); the code defaults below are the shipped values, so a pack without
 * the file plays the same game.
 *
 * @author Geomancer86
 */
public final class FinanceRules {

    public static final String GROUND_UPKEEP_SHARE = "ground-upkeep-share";
    public static final String PITCH_UPKEEP_SHARE = "pitch-upkeep-share";
    public static final String DEFAULT_GROUND_VALUE = "default-ground-value";
    public static final String DEFAULT_GROUND_CAPACITY = "default-ground-capacity";
    public static final String KIT_MIN = "kit-min";
    public static final String KIT_MAX = "kit-max";
    public static final String TRAINER_MIN = "trainer-min";
    public static final String TRAINER_MAX = "trainer-max";
    public static final String GROUNDSMAN_MIN = "groundsman-min";
    public static final String GROUNDSMAN_MAX = "groundsman-max";
    public static final String CAPACITY_PER_GROUNDSMAN = "capacity-per-groundsman";
    public static final String SECRETARY_WAGE = "secretary-wage";
    public static final String CLOSE_SEASON_ADMIN = "close-season-admin";
    public static final String ADMIN_MIN = "admin-min";
    public static final String ADMIN_MAX = "admin-max";
    public static final String MEDICAL_MIN = "medical-min";
    public static final String MEDICAL_MAX = "medical-max";
    public static final String INSURANCE_MIN = "insurance-min";
    public static final String INSURANCE_MAX = "insurance-max";
    public static final String TRAINING_MIN = "training-min";
    public static final String TRAINING_MAX = "training-max";
    public static final String ENTERTAINMENT_MIN = "entertainment-min";
    public static final String ENTERTAINMENT_MAX = "entertainment-max";
    /** FIN-OD: points a year over Bank Rate an overdraft costs */
    public static final String OVERDRAFT_MARGIN = "overdraft-margin";
    /** FIN-OD: share of an owned ground's value the bank lends against */
    public static final String OVERDRAFT_GROUND_SHARE = "overdraft-ground-share";
    /** FIN-OD: pounds a fully generous guarantor of a League club stands for */
    public static final String OVERDRAFT_GUARANTEE_LEAGUE = "overdraft-guarantee-league";
    /** FIN-OD: pounds a fully generous guarantor of any other club stands for */
    public static final String OVERDRAFT_GUARANTEE_OTHER = "overdraft-guarantee-other";
    /** FIN-OD: share of the limit at which the bank writes that it is near */
    public static final String OVERDRAFT_NEAR_SHARE = "overdraft-near-share";

    /** ECO-08: a money figure's year and money (ECONOMY_1965 §4.1); the 1888 pounds when the record names none. */
    public record Base(int baseYear, String currency) {
    }

    /** ECO-08: the base of every figure with no {@code baseYear}/{@code currency} (the 1888 running costs). */
    public static final Base DEFAULT_BASE = new Base(1888, Amount.GBP);

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, BigDecimal> cached;
    private static Map<String, Base> cachedBases = Map.of();

    private FinanceRules() {
    }

    /** The code defaults (the shipped placeholders, the constants ExpenseCalculator had before CAL-01e). */
    public static Map<String, BigDecimal> defaults() {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        m.put(GROUND_UPKEEP_SHARE, new BigDecimal("0.05"));
        m.put(PITCH_UPKEEP_SHARE, new BigDecimal("0.02"));
        m.put(DEFAULT_GROUND_VALUE, new BigDecimal("5000"));
        m.put(DEFAULT_GROUND_CAPACITY, new BigDecimal("10000"));
        m.put(KIT_MIN, new BigDecimal("0.025"));
        m.put(KIT_MAX, new BigDecimal("0.060"));
        m.put(TRAINER_MIN, new BigDecimal("1.00"));
        m.put(TRAINER_MAX, new BigDecimal("2.00"));
        m.put(GROUNDSMAN_MIN, new BigDecimal("0.50"));
        m.put(GROUNDSMAN_MAX, new BigDecimal("1.00"));
        m.put(CAPACITY_PER_GROUNDSMAN, new BigDecimal("5000"));
        m.put(SECRETARY_WAGE, new BigDecimal("1.50"));
        m.put(CLOSE_SEASON_ADMIN, new BigDecimal("0.5"));
        m.put(ADMIN_MIN, new BigDecimal("0.50"));
        m.put(ADMIN_MAX, new BigDecimal("2.00"));
        m.put(MEDICAL_MIN, new BigDecimal("0.20"));
        m.put(MEDICAL_MAX, new BigDecimal("0.50"));
        m.put(INSURANCE_MIN, new BigDecimal("0.10"));
        m.put(INSURANCE_MAX, new BigDecimal("0.30"));
        m.put(TRAINING_MIN, new BigDecimal("0.30"));
        m.put(TRAINING_MAX, new BigDecimal("0.80"));
        m.put(ENTERTAINMENT_MIN, new BigDecimal("0.10"));
        m.put(ENTERTAINMENT_MAX, new BigDecimal("0.30"));
        m.put(OVERDRAFT_MARGIN, new BigDecimal("1"));
        m.put(OVERDRAFT_GROUND_SHARE, new BigDecimal("0.1"));
        m.put(OVERDRAFT_GUARANTEE_LEAGUE, new BigDecimal("100"));
        m.put(OVERDRAFT_GUARANTEE_OTHER, new BigDecimal("50"));
        m.put(OVERDRAFT_NEAR_SHARE, new BigDecimal("0.8"));
        return m;
    }

    /** The rule values of the loaded game data over the code defaults (read-only). */
    public static synchronized Map<String, BigDecimal> rules() {
        return rules(DatabaseLoader.getInstance().getGameData());
    }

    /** The rule values of {@code data} over the code defaults (read-only; cached for the last data seen). */
    static synchronized Map<String, BigDecimal> rules(GameData data) {
        if (data == null) {
            return Collections.unmodifiableMap(defaults());
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, BigDecimal> m = defaults();
            Map<String, Base> bases = new LinkedHashMap<>();
            for (DataRecord r : data.all(GameData.FINANCE_RULE)) {
                BigDecimal v = r.has("value") ? r.decimal("value") : null;
                if (v != null) {
                    m.put(r.id(), v);
                }
                BigDecimal year = r.has("baseYear") ? r.decimal("baseYear") : null;
                String money = r.str("currency", null);
                if (year != null || money != null) {
                    bases.put(r.id(), new Base(year != null ? year.intValue() : DEFAULT_BASE.baseYear(),
                            money != null ? money : DEFAULT_BASE.currency()));
                }
            }
            cached = Collections.unmodifiableMap(m);
            cachedBases = Collections.unmodifiableMap(bases);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** ECO-08: the year and money the loaded data's figure {@code id} is counted in (default 1888 pounds). */
    public static synchronized Base base(String id) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return base(db != null ? db.getGameData() : null, id);
    }

    /** ECO-08: the year and money {@code data}'s figure {@code id} is counted in (default 1888 pounds). */
    static synchronized Base base(GameData data, String id) {
        if (data == null) {
            return DEFAULT_BASE;
        }
        rules(data);
        Base b = cachedBases.get(id);
        return b != null ? b : DEFAULT_BASE;
    }
}

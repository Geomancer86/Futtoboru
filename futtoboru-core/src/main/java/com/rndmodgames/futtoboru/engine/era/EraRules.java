package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * G-11: the one place game code asks "which law, ball, kit or league rule holds on this date". It reads the era
 * profile of the loaded game data ({@link GameData#era()}, core + mods); before the database is loaded (unit tests,
 * tools) it falls back to the shipped core files. Rules code reads {@code EraRules.at(date)} instead of a hard-coded
 * year (e.g. goal nets from 1891-92, points per win); the ECS engine can take {@code RulesProfile.fromEra(at(date),
 * year)} the same way.
 */
public final class EraRules {

    private static volatile EraProfile shipped;

    private EraRules() {
    }

    /** The era profile of the loaded data, or the shipped core one when nothing (valid) is loaded. */
    public static EraProfile profile() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null && data.era() != null) {
            return data.era();
        }
        EraProfile p = shipped;
        if (p == null) {
            p = EraProfile.loadDefault();
            shipped = p;
        }
        return p;
    }

    /** Every parameter on {@code date} (all scoped events apply); a null date is the baseline (1888-89). */
    public static EraProfile.Resolved at(LocalDate date) {
        EraProfile p = profile();
        return date == null ? p.baseline() : p.at(date);
    }

    /** Every parameter on {@code date} for a competition data id (null: every scoped event applies). */
    public static EraProfile.Resolved at(LocalDate date, String competition) {
        EraProfile p = profile();
        return p.at(date == null ? p.baselineDate() : date, null, competition);
    }

    /** True when goal nets are fitted on {@code date} ({@code rules.goalNets}, League clubs from 1891-92). */
    public static boolean goalNets(LocalDate date) {
        return at(date).getBoolean("rules.goalNets");
    }

    /**
     * ERA-1891-VIEW: true when the referee is on the field and the umpires are linesmen on {@code date} ({@code
     * rules.officials} not {@code UMPIRES_AND_REFEREE}; IFAB June 1891, from 1891-92). A null date is 1888-89: false.
     */
    public static boolean refereeOnField(LocalDate date) {
        return date != null && !"UMPIRES_AND_REFEREE".equals(at(date).getString("rules.officials"));
    }

    /**
     * FROST-01: the multiplier on the frozen-ground chance on {@code date} ({@code weather.frostShare}); 1 (off) when
     * the era data sets none, so seeded results do not move outside the 1890-91 hard winter.
     */
    public static double frostShare(LocalDate date) {
        return frostShare(at(date));
    }

    /** The frost multiplier of one resolved date: 1 when absent. */
    public static double frostShare(EraProfile.Resolved r) {
        return r.has("weather.frostShare") ? r.getDouble("weather.frostShare") : 1.0;
    }
}

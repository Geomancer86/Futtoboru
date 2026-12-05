package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * G-11: the one place game code asks "which law, ball, kit or league rule holds on this date". It reads the era
 * profile of the loaded game data ({@link GameData#era()}, core + mods); before the database is loaded (unit tests,
 * tools) it falls back to the shipped core files. Rules code reads {@code EraRules.at(date)} instead of a hard-coded
 * year (e.g. goal nets from 1891-92, points per win); the ECS engine can take {@code RulesProfile.fromEra(at(date),
 * year)} the same way. W-03: it reads the profile of the game being played, so a game with its own era schedule
 * (Living History, Sandbox) resolves its own dates; a Historical game reads the loaded profile untouched.
 */
public final class EraRules {

    private static volatile EraProfile shipped;

    /** W-03: the game whose era schedule applies (the application's current game), or null. */
    private static volatile SaveGame game;

    /** Test hook: build the scheduled profile even for an empty schedule (the Historical identity guard). */
    static volatile boolean alwaysScheduled;

    /** Test hook (W-11): the loaded profile of a test, e.g. the shipped events plus a sandbox-only one. */
    static volatile EraProfile testLoaded;

    /** W-03: the last scheduled profile and what it was built from. */
    private record Scheduled(EraProfile base, Map<String, LocalDate> schedule, LocalDate holdAfter,
            boolean ignoreFloors, EraProfile profile) {
    }

    private static volatile Scheduled scheduled;

    private EraRules() {
    }

    /**
     * W-03: the game whose schedule {@link #profile()} follows; {@code Futtoboru.setCurrentGame} calls it, null when
     * no game is played.
     */
    public static void useGame(SaveGame current) {
        game = current;
    }

    /**
     * The era profile of the game being played: the loaded one ({@link #loadedProfile()}) untouched when the game has
     * no era schedule (Historical, older saves), else {@link EraProfile#withSchedule(Map, LocalDate)} of it with the
     * game's schedule; in Living History and Sandbox the V events after the career's start wait for the schedule.
     */
    public static EraProfile profile() {
        EraProfile base = loadedProfile();
        SaveGame g = game;
        if (g == null || (g.getEraSchedule().isEmpty() && !alwaysScheduled)) {
            return base.hasSandboxEvents() ? base.withSchedule(Map.of(), null, false) : base; // W-11: S stays hidden
        }
        Map<String, LocalDate> schedule = EraSchedule.dates(g);
        LocalDate holdAfter = WorldOptions.worldMode(g) == WorldMode.HISTORICAL || g.getGameStartDate() == null
                || g.getEraSchedule().isEmpty() ? null : g.getGameStartDate().toLocalDate();
        boolean floors = SandboxRules.ignoreFloors(g);
        Scheduled s = scheduled;
        if (s != null && s.base == base && s.schedule.equals(schedule) && Objects.equals(s.holdAfter, holdAfter)
                && s.ignoreFloors == floors) {
            return s.profile;
        }
        EraProfile p = base.withSchedule(schedule, holdAfter, floors);
        scheduled = new Scheduled(base, schedule, holdAfter, floors, p);
        return p;
    }

    /** The era profile of the loaded data, or the shipped core one when nothing (valid) is loaded. */
    public static EraProfile loadedProfile() {
        EraProfile forTest = testLoaded;
        if (forTest != null) {
            return forTest;
        }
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

    /** RULE-90: the era parameter of the penalty kick proposed but not yet law (McCrum, IFAB June 1890, put off). */
    public static final String PENALTY_KICK_PROPOSED = "rules.penaltyKickProposed";

    /**
     * RULE-90: true when the penalty kick is on the table but not the law on {@code date}: the Irish FA's proposal
     * (William McCrum) was put off by the Board in June 1890, so 1890-91 is played without it while the papers argue
     * for it; false once {@code rules.penaltyKick} holds (1891-92, or a Living History meeting's vote) and before 1890.
     */
    public static boolean penaltyKickDebated(LocalDate date) {
        if (date == null) {
            return false;
        }
        EraProfile.Resolved r = at(date);
        return r.has(PENALTY_KICK_PROPOSED) && r.getBoolean(PENALTY_KICK_PROPOSED)
                && !r.getBoolean("rules.penaltyKick");
    }

    /** RULE-91: the levy the League last called from each member club, in pence (five guineas, September 1891). */
    public static final String LEAGUE_MEMBER_LEVY = "league.memberLevyPence";

    /**
     * RULE-91: the levy every Football League club pays on {@code date}: {@code league.memberLevyPence} on the day it
     * takes a new value above 0 (the League meeting of 19 September 1891 levied five guineas a club towards its
     * expenses), else 0, so a levy is charged once and never again on the days after.
     */
    public static int leagueLevyDuePence(LocalDate date) {
        if (date == null) {
            return 0;
        }
        EraProfile.Resolved today = at(date);
        int levy = today.has(LEAGUE_MEMBER_LEVY) ? today.getInt(LEAGUE_MEMBER_LEVY) : 0;
        if (levy <= 0) {
            return 0;
        }
        EraProfile.Resolved before = at(date.minusDays(1));
        int was = before.has(LEAGUE_MEMBER_LEVY) ? before.getInt(LEAGUE_MEMBER_LEVY) : 0;
        return levy != was ? levy : 0;
    }

    /** RULE-91: the League recognises only the vote of a club's members' majority (Manchester meeting, February 1892). */
    public static final String CLUB_MAJORITY_RULE = "league.clubMajorityRule";

    /**
     * RULE-91: true when the League recognises only the action of a majority of a club's members at a duly-constituted
     * meeting on {@code date} (resolved at Manchester in February 1892 over the Everton dispute); false before.
     */
    public static boolean clubMajorityRule(LocalDate date) {
        if (date == null) {
            return false;
        }
        EraProfile.Resolved r = at(date);
        return r.has(CLUB_MAJORITY_RULE) && r.getBoolean(CLUB_MAJORITY_RULE);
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

    // ---------------------------------------------------------------------------------- RULE-DIV: league shape

    /** The era parameter of the League's divisions (1 until 1892-93, 2 from it, 3 from 1920-21). */
    public static final String DIVISIONS = "league.divisions";
    /** The era parameter of how clubs move between the divisions ({@link Promotion}). */
    public static final String PROMOTION = "league.promotion";
    /** The era parameter of the bottom places that seek re-election. */
    public static final String RE_ELECTION_BOTTOM = "league.reElectionBottom";

    /**
     * RULE-DIV: how clubs move between the League's divisions ({@code league.promotion}): none (one division, or no
     * movement), test matches (1893-98) or automatic promotion and relegation (from 1898-99).
     */
    public enum Promotion {
        NONE, TEST_MATCHES, AUTOMATIC;

        /** The data word ("TEST_MATCHES", "testMatches", "automatic"...); NONE when absent or unknown. */
        public static Promotion parse(String word) {
            if (word == null) {
                return NONE;
            }
            String w = word.trim().replace("_", "").replace("-", "").toUpperCase(java.util.Locale.ROOT);
            for (Promotion p : values()) {
                if (p.name().replace("_", "").equals(w)) {
                    return p;
                }
            }
            return NONE;
        }
    }

    /** RULE-DIV: the League's divisions on a resolved date ({@code league.divisions}, 1 when the era says nothing). */
    public static int divisions(EraProfile.Resolved r) {
        return r != null && r.has(DIVISIONS) ? Math.max(1, r.getInt(DIVISIONS)) : 1;
    }

    /** RULE-DIV: how clubs move between divisions on a resolved date; NONE with one division. */
    public static Promotion promotion(EraProfile.Resolved r) {
        if (r == null || divisions(r) < 2 || !r.has(PROMOTION)) {
            return Promotion.NONE;
        }
        return Promotion.parse(r.getString(PROMOTION));
    }

    /** RULE-DIV: the bottom places that seek re-election on a resolved date, or null when the era says nothing. */
    public static Integer reElectionBottom(EraProfile.Resolved r) {
        return r != null && r.has(RE_ELECTION_BOTTOM) ? Math.max(0, r.getInt(RE_ELECTION_BOTTOM)) : null;
    }
}

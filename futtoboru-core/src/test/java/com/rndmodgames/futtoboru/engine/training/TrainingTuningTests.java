package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TR-1: {@code training/tuning.json}: the shipped values equal the old code constants (so seeded tests do not move),
 * the code values are the fallback, and an era is picked by the season's start year.
 */
@Tag("slow") // D111: 17 s, over the 2 s of a per-merge test
class TrainingTuningTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 1, 7);

    @BeforeEach
    @AfterEach
    void clean() {
        TrainingTuning.reset();
    }

    /** the old code value of a group's key; throws for a key the code does not know */
    private static double code(String group, String key) {
        return switch (group) {
        case "fatigue" -> fatigueCode(key);
        case "session-lead" -> sessionCode(key);
        case "profiles" -> profileCode(key);
        case "regime" -> regimeCode(key);
        case "venues" -> venueCode(key);
        case "methods" -> methodCode(key);
        case "arrivals" -> arrivalCode(key);
        case "grid" -> gridCode(key);
        case "individual" -> individualCode(key);
        default -> throw new IllegalArgumentException(group);
        };
    }

    /** the number in force now, read through the accessors the game uses */
    private static double live(String group, String key) {
        return switch (group) {
        case "fatigue" -> fatigueLive(key);
        case "session-lead" -> sessionLive(key);
        case "profiles" -> profileLive(key);
        case "regime" -> regimeLive(key);
        case "venues" -> venueLive(key);
        case "methods" -> methodLive(key);
        case "arrivals" -> arrivalLive(key);
        case "grid" -> gridLive(key);
        case "individual" -> individualLive(key);
        default -> throw new IllegalArgumentException(group);
        };
    }

    // ------------------------------------------------------------------------------------ individual (TR-IND)

    private static double individualCode(String k) {
        if (k.startsWith("focus-cut-")) {
            return IndividualTraining.FOCUS_CUTS[Integer.parseInt(k.substring(10)) - 1];
        }
        return switch (k) {
        case "max-men" -> IndividualTraining.MAX_MEN;
        case "gain" -> IndividualTraining.GAIN;
        case "drain" -> IndividualTraining.DRAIN;
        case "strain" -> IndividualTraining.STRAIN;
        case "knock" -> IndividualTraining.KNOCK;
        case "drift" -> IndividualTraining.DRIFT;
        case "rest-gain" -> IndividualTraining.REST_GAIN;
        case "ai-men-hard" -> IndividualTraining.AI_MEN_HARD;
        case "ai-men-careful" -> IndividualTraining.AI_MEN_CAREFUL;
        case "ai-men-thrifty" -> IndividualTraining.AI_MEN_THRIFTY;
        case "ai-low-condition" -> IndividualTraining.AI_LOW_CONDITION;
        case "ai-tired" -> IndividualTraining.AI_TIRED;
        case "ai-weak-gap" -> IndividualTraining.AI_WEAK_GAP;
        case "ai-weeks-cure" -> IndividualTraining.AI_WEEKS_CURE;
        case "ai-weeks-rest" -> IndividualTraining.AI_WEEKS_REST;
        case "ai-weeks-weak" -> IndividualTraining.AI_WEEKS_WEAK;
        default -> throw new IllegalArgumentException("individual/" + k);
        };
    }

    private static double individualLive(String k) {
        if (k.startsWith("focus-cut-")) {
            return IndividualTraining.focusCut(Integer.parseInt(k.substring(10)) - 1);
        }
        return switch (k) {
        case "max-men" -> IndividualTraining.maxMen();
        case "gain" -> IndividualTraining.gainMul();
        case "drain" -> IndividualTraining.drainMul();
        case "strain" -> IndividualTraining.strainMul();
        case "knock" -> IndividualTraining.knockMul();
        case "drift" -> IndividualTraining.driftMul();
        case "rest-gain" -> IndividualTraining.restGainMul();
        default -> IndividualTraining.aiNum(k);
        };
    }

    // ------------------------------------------------------------------------------------------------- grid (TR-2)

    private static double gridCode(String k) {
        if (k.contains("-cut-")) {
            String scale = k.substring(0, k.indexOf("-cut-"));
            int i = Integer.parseInt(k.substring(k.lastIndexOf('-') + 1)) - 1;
            return ("load".equals(scale) ? TrainingGrids.LOAD_CUTS : "risk".equals(scale) ? TrainingGrids.RISK_CUTS
                    : TrainingGrids.SHARP_CUTS)[i];
        }
        return switch (k) {
        case "pm-gain" -> TrainingGrids.PM_GAIN;
        case "pm-drain" -> TrainingGrids.PM_DRAIN;
        case "pm-strain" -> TrainingGrids.PM_STRAIN;
        case "pm-knock" -> TrainingGrids.PM_KNOCK;
        case "ai-hard-cup-afternoons" -> TrainingGrids.AI_HARD_CUP_AFTERNOONS;
        default -> throw new IllegalArgumentException("grid/" + k);
        };
    }

    private static double gridLive(String k) {
        if (k.contains("-cut-")) {
            String scale = k.substring(0, k.indexOf("-cut-"));
            return TrainingGrids.cut(scale, Integer.parseInt(k.substring(k.lastIndexOf('-') + 1)) - 1);
        }
        return switch (k) {
        case "pm-gain" -> TrainingGrids.pmGain();
        case "pm-drain" -> TrainingGrids.pmDrain();
        case "pm-strain" -> TrainingGrids.pmStrain();
        case "pm-knock" -> TrainingGrids.pmKnock();
        case "ai-hard-cup-afternoons" -> TrainingGrids.aiHardCupAfternoons();
        default -> throw new IllegalArgumentException("grid/" + k);
        };
    }

    // ---------------------------------------------------------------------------------------------- fatigue

    private static double fatigueCode(String k) {
        return switch (k) {
        case "start" -> Fatigue.START;
        case "session-build" -> Fatigue.SESSION_BUILD;
        case "sprint-load" -> Fatigue.SPRINT_LOAD;
        case "away-build" -> Fatigue.AWAY_BUILD;
        case "match-build" -> Fatigue.MATCH_BUILD;
        case "after-away-extra" -> Fatigue.AFTER_AWAY_EXTRA;
        case "after-away-days" -> Fatigue.AFTER_AWAY_DAYS;
        case "match-tired-extra" -> Fatigue.MATCH_TIRED_EXTRA;
        case "rest-keep" -> Fatigue.REST_KEEP;
        case "rest-drop" -> Fatigue.REST_DROP;
        case "day-keep" -> Fatigue.DAY_KEEP;
        case "frost-run-strain" -> Fatigue.FROST_RUN_STRAIN;
        case "heavy-extra" -> Fatigue.HEAVY_EXTRA;
        case "frost-run-gain" -> Fatigue.FROST_RUN_GAIN;
        case "result-weight" -> Fatigue.RESULT_WEIGHT;
        case "result-pivot" -> Fatigue.RESULT_PIVOT;
        case "rust-weight" -> Fatigue.RUST_WEIGHT;
        case "work-for-edge" -> Fatigue.WORK_FOR_EDGE;
        case "knock-extra" -> Fatigue.KNOCK_EXTRA;
        case "ai-recover" -> Fatigue.AI_RECOVER;
        case "cut-1" -> Fatigue.CUTS[0];
        case "cut-2" -> Fatigue.CUTS[1];
        case "cut-3" -> Fatigue.CUTS[2];
        case "cut-4" -> Fatigue.CUTS[3];
        case "age-young-to" -> 21;
        case "age-young-factor" -> 0.9;
        case "age-prime-to" -> 28;
        case "age-step" -> 0.05;
        case "age-max-factor" -> 1.4;
        default -> throw new IllegalArgumentException("fatigue/" + k);
        };
    }

    private static double fatigueLive(String k) {
        return switch (k) {
        case "start" -> Fatigue.start();
        case "session-build" -> Fatigue.sessionBuild();
        case "sprint-load" -> Fatigue.sprintLoad();
        case "away-build" -> Fatigue.awayBuild();
        case "match-build" -> Fatigue.matchBuild();
        case "after-away-extra" -> Fatigue.afterAwayExtra();
        case "after-away-days" -> Fatigue.afterAwayDays();
        case "match-tired-extra" -> Fatigue.matchTiredExtra();
        case "rest-keep" -> Fatigue.restKeep();
        case "rest-drop" -> Fatigue.restDrop();
        case "day-keep" -> Fatigue.dayKeep();
        case "frost-run-strain" -> Fatigue.frostRunStrain();
        case "heavy-extra" -> Fatigue.heavyExtra();
        case "frost-run-gain" -> Fatigue.frostRunGain();
        case "result-weight" -> Fatigue.resultWeight();
        case "result-pivot" -> Fatigue.resultPivot();
        case "rust-weight" -> Fatigue.rustWeight();
        case "work-for-edge" -> Fatigue.workForEdge();
        case "knock-extra" -> Fatigue.knockExtra();
        case "ai-recover" -> Fatigue.aiRecover();
        case "cut-1" -> Fatigue.cut(0);
        case "cut-2" -> Fatigue.cut(1);
        case "cut-3" -> Fatigue.cut(2);
        case "cut-4" -> Fatigue.cut(3);
        default -> TrainingTuning.num("fatigue", k, Double.NaN); // the age numbers are read in place
        };
    }

    // ------------------------------------------------------------------------------------------ session lead

    private static double sessionCode(String k) {
        return switch (k) {
        case "captain-scale-min" -> SessionLead.CAPTAIN_SCALE_MIN;
        case "captain-scale-max" -> SessionLead.CAPTAIN_SCALE_MAX;
        case "respect-at" -> SessionLead.RESPECT_AT;
        case "leadership-default" -> SessionLead.LEADERSHIP_DEFAULT;
        case "captain-spirits" -> SessionLead.CAPTAIN_SPIRITS;
        case "trainer-away" -> SessionLead.TRAINER_AWAY;
        case "own-visit" -> SessionLead.OWN_VISIT;
        case "visit-effort" -> SessionLead.VISIT_EFFORT;
        case "visit-minutes" -> SessionLead.VISIT_MINUTES;
        case "meddler-below" -> SessionLead.MEDDLER_BELOW;
        case "meddle-chance" -> SessionLead.MEDDLE_CHANCE;
        case "overrule-share" -> SessionLead.OVERRULE_SHARE;
        case "overruled-effort" -> SessionLead.OVERRULED_EFFORT;
        case "sour-spirits" -> SessionLead.SOUR_SPIRITS;
        default -> throw new IllegalArgumentException("session-lead/" + k);
        };
    }

    private static double sessionLive(String k) {
        return switch (k) {
        case "captain-scale-min" -> SessionLead.captainScaleMin();
        case "captain-scale-max" -> SessionLead.captainScaleMax();
        case "respect-at" -> SessionLead.respectAt();
        case "leadership-default" -> SessionLead.leadershipDefault();
        case "captain-spirits" -> SessionLead.captainSpirits();
        case "trainer-away" -> SessionLead.trainerAway();
        case "own-visit" -> SessionLead.ownVisit();
        case "visit-effort" -> SessionLead.visitEffort();
        case "visit-minutes" -> SessionLead.visitMinutes();
        case "meddler-below" -> SessionLead.meddlerBelow();
        case "meddle-chance" -> SessionLead.meddleChance();
        case "overrule-share" -> SessionLead.overruleShare();
        case "overruled-effort" -> SessionLead.overruledEffort();
        case "sour-spirits" -> SessionLead.sourSpirits();
        default -> throw new IllegalArgumentException("session-lead/" + k);
        };
    }

    // ---------------------------------------------------------------------------------------------- profiles

    private static double profileCode(String k) {
        if (k.startsWith("captain-day-")) {
            return TrainingProfiles.THRIFTY_CAPTAIN_DAYS.contains(Integer.parseInt(k.substring(12))) ? 1 : 0;
        }
        return switch (k) {
        case "jitter" -> TrainingProfiles.JITTER;
        case "poor-pounds" -> TrainingProfiles.POOR_POUNDS;
        case "hard-week" -> TrainingProfiles.HARD_WEEK;
        case "careful-week" -> TrainingProfiles.CAREFUL_WEEK;
        case "thrifty-week" -> TrainingProfiles.THRIFTY_WEEK;
        case "hard-purse" -> TrainingProfiles.HARD_PURSE;
        case "careful-purse" -> TrainingProfiles.CAREFUL_PURSE;
        case "thrifty-purse" -> TrainingProfiles.THRIFTY_PURSE;
        case "careful-early" -> TrainingProfiles.CAREFUL_EARLY;
        case "hard-late" -> TrainingProfiles.HARD_LATE;
        case "careful-fatigue" -> TrainingProfiles.CAREFUL_FATIGUE;
        case "hard-fatigue" -> TrainingProfiles.HARD_FATIGUE;
        default -> throw new IllegalArgumentException("profiles/" + k);
        };
    }

    private static double profileLive(String k) {
        if (k.startsWith("captain-day-")) {
            return TrainingProfiles.thriftyCaptainDays().contains(Integer.parseInt(k.substring(12))) ? 1 : 0;
        }
        return switch (k) {
        case "jitter" -> TrainingProfiles.jitter();
        case "poor-pounds" -> TrainingProfiles.poorPounds();
        case "hard-week" -> TrainingProfiles.hardWeek();
        case "careful-week" -> TrainingProfiles.carefulWeek();
        case "thrifty-week" -> TrainingProfiles.thriftyWeek();
        case "hard-purse" -> TrainingProfiles.hardPurse();
        case "careful-purse" -> TrainingProfiles.carefulPurse();
        case "thrifty-purse" -> TrainingProfiles.thriftyPurse();
        case "careful-early" -> TrainingProfiles.carefulEarly();
        case "hard-late" -> TrainingProfiles.hardLate();
        case "careful-fatigue" -> TrainingProfiles.carefulFatigue();
        case "hard-fatigue" -> TrainingProfiles.hardFatigue();
        default -> throw new IllegalArgumentException("profiles/" + k);
        };
    }

    // -------------------------------------------------------------------------------------------- regime

    private static double regimeCode(String k) {
        return switch (k) {
        case "wage-pence-per-man-day" -> TrainingMethods.WAGE_PENCE_PER_MAN_DAY;
        case "ai-purse-share" -> TrainingMethods.AI_PURSE_SHARE;
        case "unknown-share" -> TrainingMethods.UNKNOWN_SHARE;
        case "spree-cost" -> TrainingMethods.SPREE_COST;
        case "spree-spirits" -> TrainingMethods.SPREE_SPIRITS;
        case "away-spirits-per-day" -> TrainingMethods.AWAY_SPIRITS_PER_DAY;
        case "away-sharp-per-day" -> TrainingMethods.AWAY_SHARP_PER_DAY;
        case "spree-watch" -> TrainingMethods.SPREE_WATCH;
        default -> throw new IllegalArgumentException("regime/" + k);
        };
    }

    private static double regimeLive(String k) {
        return k.equals("wage-pence-per-man-day") ? TrainingMethods.wagePencePerManDay()
                : TrainingTuning.num("regime", k, regimeCode(k));
    }

    // -------------------------------------------------------------------------------------------- venues

    private static AwayVenues.Tier tierOf(List<AwayVenues.Tier> from, String key) {
        for (AwayVenues.Tier t : from) {
            if (key.startsWith(t.weekId() + "-")) {
                return t;
            }
        }
        return null;
    }

    private static double venueField(AwayVenues.Tier t, String field) {
        return switch (field) {
        case "per-man-day-pence" -> t.perManDayPence();
        case "fare-pence" -> t.farePence();
        case "travel-days" -> t.travelDays();
        case "condition-mul" -> t.conditionMul();
        case "spirits-mul" -> t.spiritsMul();
        case "spree-base" -> t.spreeBase();
        case "full-house" -> t.fullHouse();
        default -> throw new IllegalArgumentException(field);
        };
    }

    private static double venueCode(String k) {
        AwayVenues.Tier t = tierOf(AwayVenues.DEFAULTS, k);
        if (t != null) {
            return venueField(t, k.substring(t.weekId().length() + 1));
        }
        return switch (k) {
        case "committee-band-pence" -> AwayVenues.COMMITTEE_BAND_PENCE;
        case "default-spree-base" -> 0.004;
        case "importance-rounds" -> 5.0;
        case "ai-spa-from" -> 0.75;
        case "ai-seaside-from" -> 0.4;
        default -> throw new IllegalArgumentException("venues/" + k);
        };
    }

    private static double venueLive(String k) {
        AwayVenues.Tier t = tierOf(AwayVenues.tiers(), k);
        if (t != null) {
            return venueField(t, k.substring(t.weekId().length() + 1));
        }
        return k.equals("committee-band-pence") ? AwayVenues.committeeBandPence()
                : TrainingTuning.num("venues", k, venueCode(k));
    }

    // ------------------------------------------------------------------------------------------- methods

    private static double methodField(TrainingMethods.Method m, String field) {
        return switch (field) {
        case "from" -> m.from();
        case "cost-pence" -> m.costPence();
        case "condition" -> m.condition();
        case "sharp" -> m.sharp();
        case "spirits" -> m.spirits();
        case "gain" -> m.gain();
        case "drift" -> m.drift();
        case "injury" -> m.injury();
        case "spree" -> m.spree();
        case "min-skill" -> m.minSkill();
        default -> throw new IllegalArgumentException(field);
        };
    }

    private static double methodCode(String k) {
        return methodValue(TrainingMethods.DEFAULTS.values().stream().flatMap(List::stream).toList(), k);
    }

    private static double methodLive(String k) {
        return methodValue(TrainingMethods.KINDS.stream().flatMap(kind -> TrainingMethods.of(kind).stream()).toList(),
                k);
    }

    private static double methodValue(List<TrainingMethods.Method> all, String k) {
        for (TrainingMethods.Method m : all) {
            if (k.startsWith(m.id() + "-") && TrainingMethods.ids().contains(m.id())
                    && !longerIdMatches(m.id(), k)) {
                return methodField(m, k.substring(m.id().length() + 1));
            }
        }
        throw new IllegalArgumentException("methods/" + k);
    }

    /** "ball-much-from" also starts with a shorter id, never in the shipped list, but keep the match exact */
    private static boolean longerIdMatches(String id, String key) {
        for (String other : TrainingMethods.ids()) {
            if (other.length() > id.length() && key.startsWith(other + "-")) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------ arrivals

    private static double arrivalCode(String k) {
        if (k.startsWith("origin-")) {
            return 1;
        }
        if (k.startsWith("centre-")) {
            String d = k.substring(7, k.lastIndexOf('-'));
            return MethodArrivals.CENTRE.get(d)[k.endsWith("-lat") ? 0 : 1];
        }
        return switch (k) {
        case "near-km" -> MethodArrivals.NEAR_KM;
        case "mid-km" -> MethodArrivals.MID_KM;
        case "lag-near" -> 0;
        case "lag-mid" -> 1;
        case "lag-far" -> 2;
        case "delay-fast" -> MethodArrivals.FAST;
        case "delay-late" -> MethodArrivals.LATE;
        default -> throw new IllegalArgumentException("arrivals/" + k);
        };
    }

    private static double arrivalLive(String k) {
        return TrainingTuning.num("arrivals", k, arrivalCode(k));
    }

    // ---------------------------------------------------------------------------------------------- tests

    @Test
    void theShippedFileHoldsExactlyTheOldCodeValues() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        List<TrainingTuning.Entry> entries = TrainingTuning.from(data);
        assertFalse(entries.isEmpty());
        Set<String> seen = new HashSet<>();
        for (TrainingTuning.Entry e : entries) {
            assertEquals(code(e.group(), e.key()), e.value(), 0, e.id());
            assertEquals(1888, e.from(), e.id());
            assertEquals(null, e.to(), e.id() + " is open-ended");
            assertEquals(e.group() + "-" + e.key() + "-1888", e.id());
            assertTrue(seen.add(e.id()), e.id() + " once");
        }
        // every method has all ten fields, every venue all seven
        for (String id : TrainingMethods.ids()) {
            for (String f : List.of("from", "cost-pence", "condition", "sharp", "spirits", "gain", "drift", "injury",
                    "spree", "min-skill")) {
                assertTrue(seen.contains("methods-" + id + "-" + f + "-1888"), id + " " + f);
            }
        }
        for (AwayVenues.Tier t : AwayVenues.DEFAULTS) {
            assertTrue(seen.contains("venues-" + t.weekId() + "-full-house-1888"), t.weekId());
        }
        // districts and origins as text
        for (var o : MethodArrivals.ORIGIN.entrySet()) {
            TrainingTuning.install(entries);
            TrainingTuning.setDay(DAY);
            assertEquals(o.getValue(), TrainingTuning.text("arrivals", "origin-" + o.getKey(), "?"));
        }
    }

    @Test
    void theNumbersInForceWithTheShippedDataEqualTheCodeOnAnyDay() {
        TrainingTuning.install(TrainingTuning.from(GameData.loadDefault()));
        for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 1), LocalDate.of(1890, 2, 3),
                LocalDate.of(1891, 12, 1) }) {
            TrainingTuning.setDay(day);
            for (TrainingTuning.Entry e : TrainingTuning.from(GameData.loadDefault())) {
                if (e.group().equals("arrivals") && e.key().startsWith("origin-")) {
                    continue;
                }
                assertEquals(code(e.group(), e.key()), live(e.group(), e.key()), 1e-12, day + " " + e.id());
            }
        }
    }

    @Test
    void withNothingLoadedOrNoDayTheCodeValuesApply() {
        TrainingTuning.install(List.of(new TrainingTuning.Entry("x", "fatigue", "session-build", 99, null, 1888, null)));
        assertEquals(Fatigue.SESSION_BUILD, Fatigue.sessionBuild(), 0, "no day set: the code value");
        TrainingTuning.setDay(DAY);
        assertEquals(99, Fatigue.sessionBuild(), 0, "the entry applies once the day is known");
        TrainingTuning.reset();
        TrainingTuning.install(List.of());
        TrainingTuning.setDay(DAY);
        assertEquals(Fatigue.SESSION_BUILD, Fatigue.sessionBuild(), 0, "no entry: the code value");
        assertEquals(0.5, TrainingTuning.num("nowhere", "nothing", 0.5), 0);
    }

    @Test
    void anEraIsPickedBySeasonStartYearAndTheTablesFollowIt() {
        TrainingTuning.install(List.of(
                new TrainingTuning.Entry("a", "venues", "seaside-fare-pence", 36, null, 1888, 1889),
                new TrainingTuning.Entry("b", "venues", "seaside-fare-pence", 50, null, 1890, null),
                new TrainingTuning.Entry("c", "methods", "runs-cost-pence", 5, null, 1890, null),
                new TrainingTuning.Entry("d", "arrivals", "origin-massage", 1, "london", 1890, null)));
        // the season starts in July: Jan 1890 is still 1889-90
        TrainingTuning.setDay(LocalDate.of(1890, 1, 15));
        assertEquals(36, AwayVenues.tier(AwayVenues.SEASIDE).farePence());
        assertEquals(0, TrainingMethods.byId("runs").costPence());
        TrainingTuning.setDay(LocalDate.of(1890, 8, 1));
        assertEquals(50, AwayVenues.tier(AwayVenues.SEASIDE).farePence());
        assertEquals(5, TrainingMethods.byId("runs").costPence());
        assertEquals("london", MethodArrivals.originOf(TrainingMethods.byId("massage")));
        TrainingTuning.setDay(LocalDate.of(1889, 8, 1));
        assertEquals(36, AwayVenues.tier(AwayVenues.SEASIDE).farePence());
        assertEquals("lancashire", MethodArrivals.originOf(TrainingMethods.byId("massage")));
    }

    @Test
    void theLaterStartingEntryWinsWhereErasOverlap() {
        TrainingTuning.install(List.of(
                new TrainingTuning.Entry("a", "fatigue", "day-keep", 0.9, null, 1888, null),
                new TrainingTuning.Entry("b", "fatigue", "day-keep", 0.8, null, 1890, null)));
        assertEquals(0.9, TrainingTuning.numAt(1889, "fatigue", "day-keep", 0), 0);
        assertEquals(0.8, TrainingTuning.numAt(1890, "fatigue", "day-keep", 0), 0);
        assertEquals(-1, TrainingTuning.numAt(1887, "fatigue", "day-keep", -1), 0, "before the first era: the fallback");
    }
}

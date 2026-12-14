package com.rndmodgames.futtoboru.match.watch;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-13: the reporter on the touchline. Turns each match event into one period-phrased line (surnames; the minute is
 * shown by the ticker beside it) out of the 3 to 5 variants the language bundles hold ({@code
 * watch_cm_<token>_<n>}), chosen from the event alone (a hash of minute, type and players, no Random), never the one
 * used last for the same kind of event, with a touch of mud, frost, rain or wind from the ground. Headless; the same
 * log gives the same text when events are fed in order. A line is remembered per event, so asking again never
 * rotates it.
 */
public final class Commentary {

    private static final int SURFACE_MUDDY = 2, SURFACE_FROZEN = 3;
    private static final double WET = 0.4;

    private final String homeName;
    private final String awayName;
    private final IntFunction<String> surname;
    private int surface = -1;
    private double wetness;
    /** ECS-REF-NAMES: the referee's and the two umpires' surnames (home, away); null until {@link #officials} */
    private String referee;
    private String homeUmpire;
    private String awayUmpire;
    /**
     * ERA-1891-VIEW: from 1891-92 the referee decides on the field and the club men are linesmen. A token with
     * {@code watch_cm_<token>_lm_<n>} (or {@code _lm_named_<n>}) variants is then told from those; the umpires' lean
     * is never told (linesmen did not decide) and a disputed goal is always the referee's ruling.
     */
    private boolean linesmen;
    /** FIX-LEFTOVERS-1213: the linesmen are neutral men of the pool (1965), so no club's flag is told */
    private boolean neutral;
    /** ARGMD-05: the name of the rivalry the two clubs share ("Superclasico"), null when none; told at the kick-off */
    private String rivalry;

    /**
     * ECS-REF-NAMES: the tokens that have {@code watch_cm_<token>_named_<n>} variants naming the officials: {7} the
     * referee, {8} the umpire who appealed (a foul: the fouled side's), {9} the other umpire, {10} the home umpire
     * (REF-01: the one whose lean is told). A kick-off is named only when it opens a half.
     */
    static final java.util.Set<String> NAMED = java.util.Set.of("kickoff", "kickoff_second", "offside",
            "disputed_ump_stood", "disputed_ump_off", "disputed_ref_stood", "disputed_ref_off", "sent_off", "foul_3",
            "foul_4", "voice_lean");

    private final Map<MatchEvent, String> done = new HashMap<>();
    private final Map<String, Integer> lastVariant = new HashMap<>();
    private final Map<MatchEventType, Integer> lastFlavour = new EnumMap<>(MatchEventType.class);
    /** ECS-PEN-TAKER: tick of the last saved penalty kick: its keeper's SAVE line is already told by the kick's. */
    private long penaltySavedTick = Long.MIN_VALUE;

    public Commentary(String homeName, String awayName, IntFunction<String> surname) {
        this.homeName = homeName;
        this.awayName = awayName;
        this.surname = surname;
    }

    /** The ground of the match ({@code Surface.ordinal()}, -1 unknown; wetness 0..1): sets the flavour. */
    public void ground(int surface, double wetness) {
        this.surface = surface;
        this.wetness = wetness;
    }

    /**
     * ECS-REF-NAMES: the officials of the fixture by surname ({@code engine.officials.MatchOfficials}); the kick-off,
     * the appeals and the law lines then name them. Null or blank referee: the lines stay unnamed.
     */
    public void officials(String referee, String homeUmpire, String awayUmpire) {
        boolean known = referee != null && !referee.isBlank();
        this.referee = known ? referee : null;
        this.homeUmpire = known ? homeUmpire : null;
        this.awayUmpire = known ? awayUmpire : null;
    }

    /** FIX-LEFTOVERS-1213: neutral linesmen (no club tag) use the {@code _ln_} wording where the bundle holds it. */
    public void neutral(boolean neutral) {
        this.neutral = neutral;
    }

    /** ARGMD-05: the rivalry the two clubs are known by (null or blank: none); the first kick-off tells of it. */
    public void rivalry(String rivalry) {
        this.rivalry = rivalry == null || rivalry.isBlank() ? null : rivalry;
    }

    /** ERA-1891-VIEW: true from 1891-92 (a referee on the field and two linesmen), false in the umpire era. */
    public void linesmen(boolean linesmen) {
        this.linesmen = linesmen;
    }

    /** The line for an event, or null when there is nothing to report (a refused appeal, a quiet kind). */
    public String line(MatchEvent e) {
        if (done.containsKey(e)) {
            return done.get(e);
        }
        String text = build(e);
        done.put(e, text);
        return text;
    }

    private String build(MatchEvent e) {
        if (e.type() == MatchEventType.PENALTY && e.penaltyResult() == MatchEvent.PENALTY_SAVED) {
            penaltySavedTick = e.tick();
        } else if (e.type() == MatchEventType.SAVE && e.tick() == penaltySavedTick) {
            return null;
        }
        String token = token(e);
        if (token == null || (linesmen && "appeal_refused".equals(token) && !e.crowdSwayed() && !e.flagLean())) {
            return null; // ERA-1891-VIEW: a refusal the umpires' lean decided has no place in the linesmen era
        }
        String text = pick(token, e, 0);
        if (e.type() == MatchEventType.DISPUTED_GOAL) {
            String verdict = (e.refereeCalled() || linesmen ? "disputed_ref_" : "disputed_ump_")
                    + (e.goalStood() ? "stood" : "off");
            text = text + " " + pick(verdict, e, 1);
        }
        if (appeal(e) && e.leanDecided() && (e.crowdSwayed() || !linesmen)) {
            // B-19 V10 (MATCH_VOICES 5.1): the umpires' lean (umpire era only), or the crowd's roar, decided it
            text = text + " " + pick(e.crowdSwayed() ? "voice_crowd" : "voice_lean", e, 2);
        } else if (appeal(e) && linesmen && e.flagLean()) {
            // ENG-LINESMEN: a club linesman's flag carried the referee on a close call
            text = text + " " + pick("voice_flag", e, 2);
        }
        if (rivalry != null && e.type() == MatchEventType.KICK_OFF && "kickoff".equals(token) && e.data() == 1) {
            String base = "watch_cm_rivalry_"; // en fragment keys, picked like the other variants
            int n = variants(base);
            if (n > 0) {
                text = text + " " + LanguageModLoader.format(base + (1 + Math.floorMod(hash(e, 3), n)), rivalry,
                        homeName, awayName);
            }
        }
        String flavour = flavour(e);
        return flavour == null ? text : text + " " + flavour;
    }

    private static String token(MatchEvent e) {
        switch (e.type()) {
            case KICK_OFF:
                return e.minute() > 45 ? "kickoff_second" : "kickoff";
            case SHOT:
                return e.header() ? "header" : "shot";
            case SAVE:
                return e.bigSave() ? "save_big" : "save";
            case WOODWORK: // EV-POST: "struck the bar!"; the side's name when a defender touched it last
                return (e.hitBar() ? "bar" : "post") + (e.actor() < 0 ? "_side" : "");
            case NEAR_MISS:
                return e.missOver() ? "miss_over" : "miss_wide";
            case GOAL:
                return e.ownGoal() ? "goal_own" : "goal";
            case DISPUTED_GOAL:
                return "disputed";
            case OFFSIDE_APPEAL: // B-19 V10: a refused appeal is told only when the lean decided it
                return e.given() ? "offside" : e.leanDecided() ? "appeal_refused" : null;
            case FOUL:
                return e.given() ? "foul_" + Math.max(1, Math.min(7, e.foulKind())) : null; // B-16: 6 trip, 7 push
            case INJURY:
                return "injury_" + Math.max(1, Math.min(3, e.severity()));
            case LACE_CUT:
                return "lace";
            case HEAVY_BALL:
                return "heavy";
            case HALF_TIME:
                return "half_time";
            case FULL_TIME:
                return "full_time";
            case SENDING_OFF:
                return "sent_off";
            case TOSS:
                return e.data() == 0 ? "toss_west" : "toss_east";
            case PENALTY: // ECS-PEN-TAKER: "Ross steps up..." and how it ended
                return e.penaltyResult() == MatchEvent.PENALTY_SCORED ? "penalty_scored"
                        : e.penaltyResult() == MatchEvent.PENALTY_SAVED ? "penalty_saved" : "penalty_missed";
            default:
                return null;
        }
    }

    /** An appeal to the officials (the kinds whose data carry the votes). */
    private static boolean appeal(MatchEvent e) {
        return e.type() == MatchEventType.OFFSIDE_APPEAL || e.type() == MatchEventType.FOUL
                || e.type() == MatchEventType.DISPUTED_GOAL;
    }

    /** Variant of a token for this event: hash of the event, stepped on when it is the one used last. */
    private String pick(String token, MatchEvent e, int salt) {
        String base = base(token, e);
        int n = variants(base);
        if (n == 0) {
            return LanguageModLoader.getValue(base + 1);
        }
        int v = Math.floorMod(hash(e, salt), n);
        Integer last = lastVariant.get(token);
        if (n > 1 && last != null && last == v) {
            v = (v + 1) % n;
        }
        lastVariant.put(token, v);
        boolean appealingHome = e.type() == MatchEventType.FOUL ? e.side() == Team.AWAY : e.side() == Team.HOME;
        return LanguageModLoader.format(base + (v + 1), name(e.actor()), name(e.other()), clubOf(e.side()), homeName,
                awayName, e.homeScore(), e.awayScore(), referee, appealingHome ? homeUmpire : awayUmpire,
                appealingHome ? awayUmpire : homeUmpire, homeUmpire);
    }

    /**
     * The key prefix of a token's variants for this event: in the linesmen era (ERA-1891-VIEW) its {@code _lm_named_}
     * or {@code _lm_} set when the bundle holds one, else the {@code _named_} set when the officials can be named, else
     * the plain set.
     */
    String base(String token, MatchEvent e) {
        String plain = "watch_cm_" + token + "_";
        boolean named = named(token, e);
        if (linesmen) {
            if (neutral && variants(plain + "ln_") > 0) {
                return plain + "ln_";
            }
            if (neutral) { // ARGMD-04: 1965 commentary English, the same counts as the sets it stands for
                if (named && variants(plain + "md_named_") > 0) {
                    return plain + "md_named_";
                }
                if (variants(plain + "md_") > 0) {
                    return plain + "md_";
                }
            }
            if (named && variants(plain + "lm_named_") > 0) {
                return plain + "lm_named_";
            }
            if (variants(plain + "lm_") > 0) {
                return plain + "lm_";
            }
        }
        return named && variants(plain + "named_") > 0 ? plain + "named_" : plain;
    }

    /** ECS-REF-NAMES: true when the officials are known and the token may name them for this event */
    private boolean named(String token, MatchEvent e) {
        if (referee == null || !NAMED.contains(token)) {
            return false;
        }
        return !token.startsWith("kickoff") || e.data() == 1; // a restart after a goal is not the start of a half
    }

    private String flavour(MatchEvent e) {
        switch (e.type()) {
            case KICK_OFF:
            case SHOT:
            case SAVE:
            case WOODWORK:
            case NEAR_MISS:
            case GOAL:
            case FOUL:
            case OFFSIDE_APPEAL:
                break;
            default:
                return null;
        }
        String kind = surface == SURFACE_FROZEN ? "frost" : surface == SURFACE_MUDDY ? "mud"
                : wetness >= WET ? "rain" : "wind";
        int h = hash(e, 77);
        if (Math.floorMod(h, "wind".equals(kind) ? 5 : 3) != 0) {
            return null;
        }
        String base = "watch_cm_flavour_" + kind + "_";
        if (linesmen && neutral && variants("watch_cm_flavour_md_" + kind + "_") > 0) { // FIX-ARGMD-07
            base = "watch_cm_flavour_md_" + kind + "_";
        }
        int n = variants(base);
        if (n == 0) {
            return null;
        }
        int v = Math.floorMod(h >>> 4, n);
        Integer last = lastFlavour.get(e.type());
        if (n > 1 && last != null && last == v) {
            v = (v + 1) % n;
        }
        lastFlavour.put(e.type(), v);
        return LanguageModLoader.getValue(base + (v + 1));
    }

    /** How many numbered variants of {@code base} the bundle holds. */
    private static int variants(String base) {
        int n = 0;
        while (LanguageModLoader.hasValue(base + (n + 1))) { // FIX-FH-ENG: a probe, not a read: logs no missing key
            n++;
        }
        return n;
    }

    static int hash(MatchEvent e, int salt) {
        int h = e.minute() * 31 + e.type().code() * 131 + e.actor() * 17 + e.other() * 7 + salt * 1009;
        h ^= h >>> 15;
        h *= 0x2c1b3c6d;
        h ^= h >>> 12;
        return h & 0x7fffffff;
    }

    private String clubOf(Team side) {
        return side == Team.HOME ? homeName : side == Team.AWAY ? awayName : "";
    }

    private String name(int ref) {
        String n = ref < 0 ? null : surname.apply(ref);
        return n != null ? n : LanguageModLoader.getValue("watch_unknown_player");
    }
}

package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;

import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.engine.simulation.IntervalWords;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchToss;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.watch.MatchTickerText;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.CaptainOrders;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01g: the reporter's and the crowd's lines for the minute ticker of a match on the instant result
 * (docs/design/MATCH_DAY.md 2.4). Every line is a function of what the match really produced: the goals and their
 * minutes, the weather of the ground, the gate, a derby, the scorers' standing with the fans, the score at the interval
 * and the whistle. No shot, save or possession is told (pillar 3: the instant result does not know them).
 * ECS-PARITY: a match the ECS engine played also has its own events told ({@link #playLines}: its shots, saves,
 * corners, fouls, offsides and men hurt, read from its stored event log).
 *
 * Pure: the variant of each line is a hash of the match key, the line's kind and its minute, never a random draw, so
 * results and determinism are untouched and the same match always reads the same. Texts are {@code voices_*} keys in
 * the four bundles ({@link #keys()}).
 *
 * <p>MD-01h: at the half-time minute the feed marks the change of ends with the score, then the captain of the
 * secretary's side speaks (from the {@link MatchWhy} codes stored on the match and the orders he was given, MD-01c) and
 * his trainer (from the injuries recorded with the result and the jaded code, the men's condition at kick-off). At the
 * whistle both speak again; the captain names the word to the men when one was said (MD-01d). Same rule: hash-picked,
 * nothing invented, no draw.
 */
public final class MatchVoices {

    /** Who speaks. */
    public enum Voice {
        REPORTER("voices_label_reporter"), CROWD("voices_label_crowd"),
        /** MD-01h: the change-of-ends mark at half time, with the score */
        INTERVAL("voices_label_interval"),
        CAPTAIN("voices_label_captain"), TRAINER("voices_label_trainer"),
        /** REF-01: the referee settles an appeal, or takes charge at the kick-off ({@code engine.officials.OfficialsText}) */
        REFEREE("voices_label_referee");

        /** the small label before the line */
        public final String labelKey;

        Voice(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    /** Whose chip the line carries. */
    public enum Side {
        NONE, HOME, AWAY
    }

    /**
     * One line of the feed, shown when the ticker reaches its minute.
     *
     * @param key MD-01i: a key event (a goal, a man hurt, the change of ends, half time, full time): the lines the
     *            ticker's "Key events" mode keeps
     */
    public record Line(int minute, Voice voice, Side side, String text, boolean key) {

        /** a line that is not a key event */
        public Line(int minute, Voice voice, Side side, String text) {
            this(minute, voice, side, text, false);
        }
    }

    /** MD-01i: a man hurt in the match, either side, as the reporter tells it. */
    public record Injury(boolean home, Hurt hurt) {
    }

    /** A goal as the voices know it: minute, side, scorer's surname (null: own goal or unrecorded), fan tier (-1). */
    public record Goal(int minute, boolean home, String scorer, int fanTier) {
    }

    /** MD-01h: the orders to the captain for this match (MD-01c). */
    public enum Orders {
        /** none were given */
        NONE,
        /** given, and the sheet still plays them */
        KEPT,
        /** given, but the sheet was changed after */
        CHANGED
    }

    /**
     * MD-01h: a man hurt in the match, as the trainer knows it ({@link MatchInjury}).
     *
     * @param name    surname, null when unknown
     * @param back    carried off only: the minute he came back on, or null
     * @param daysOut days out after the match
     */
    public record Hurt(int minute, String name, InjuryKind kind, Integer back, int daysOut) {
    }

    /**
     * MD-01h: what the captain and the trainer of one side speak from.
     *
     * @param home    the side is the home club
     * @param captain the captain's surname, null with no captain (he does not speak)
     * @param why     the side's {@link MatchWhy} codes, a missing regular's id already turned into his surname
     *                ({@code regular_missing:Ross})
     * @param word    the word to the men ({@link DressingRoomWord}), null when none
     * @param hurt    the side's men hurt in the match
     * @param interval MATCH-02: the side's word at the interval ({@code IntervalWord}), null when none
     */
    public record Bench(boolean home, String captain, List<String> why, Orders orders, String word, List<Hurt> hurt,
            IntervalWord interval) {

        /** With no word at the interval. */
        public Bench(boolean home, String captain, List<String> why, Orders orders, String word, List<Hurt> hurt) {
            this(home, captain, why, orders, word, hurt, null);
        }
    }

    /**
     * What the voices are written from.
     *
     * @param matchKey   {@link MatchFacts#key}: the hash seed of every variant
     * @param goals      in minute order (minutes known)
     * @param length     the match's minutes on the ticker (90, or the last goal's minute)
     * @param surface    {@code Surface.ordinal()}, -1 when unknown (no weather line)
     * @param attendance 0 when unknown (no gate line)
     * @param capacity   the ground's capacity, 0 when unknown
     * @param bench      MD-01h: the secretary's side's captain and trainer, null for none (no such lines)
     * @param injuries   MD-01i: the men hurt on both sides (the reporter tells each at its minute), null for none
     * @param toss       MATCH-04: the toss and the wind ({@link MatchToss}), null when not recorded (no such lines)
     * @param penalties  MATCH-05: the penalty kicks (from the 1891 laws), empty for none
     * @param play       ECS-PARITY: the reporter's lines of the match's own events when the ECS engine played it
     *                   ({@link MatchVoices#playLines}: shots, saves, corners, fouls, offsides, the woodwork, men
     *                   hurt), empty for an instant match
     * @param press      CMP-02: what the reporter's period sentences of an instant match are written from, null for
     *                   none (they are told only when {@code play} is empty)
     */
    public record Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
            double wetness, int attendance, int capacity, boolean derby, Bench bench, List<Injury> injuries,
            MatchToss toss, List<MatchFacts.Penalty> penalties, List<Line> play, Press press) {

        public Input {
            penalties = penalties == null ? List.of() : List.copyOf(penalties);
            play = play == null ? List.of() : List.copyOf(play);
        }

        /** without the reporter's period sentences */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby, Bench bench, List<Injury> injuries,
                MatchToss toss, List<MatchFacts.Penalty> penalties, List<Line> play) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench, injuries,
                    toss, penalties, play, null);
        }

        /** without the ECS events (an instant match) */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby, Bench bench, List<Injury> injuries,
                MatchToss toss, List<MatchFacts.Penalty> penalties) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench, injuries,
                    toss, penalties, null);
        }

        /** without penalty kicks */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby, Bench bench, List<Injury> injuries,
                MatchToss toss) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench, injuries,
                    toss, null);
        }

        /** without a toss */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby, Bench bench, List<Injury> injuries) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench, injuries,
                    null);
        }

        /** the reporter, the crowd and the bench, no injury lines */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby, Bench bench) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench, null);
        }

        /** the reporter and the crowd only */
        public Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
                double wetness, int attendance, int capacity, boolean derby) {
            this(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, null);
        }

        /** the same match with this bench */
        public Input withBench(Bench b) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, b,
                    injuries, toss, penalties, play, press);
        }

        /** MD-01i: the same match with these injuries */
        public Input withInjuries(List<Injury> list) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench,
                    list, toss, penalties, play, press);
        }

        /** MATCH-04: the same match with this toss */
        public Input withToss(MatchToss t) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench,
                    injuries, t, penalties, play, press);
        }

        /** MATCH-05: the same match with these penalty kicks */
        public Input withPenalties(List<MatchFacts.Penalty> list) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench,
                    injuries, toss, list, play, press);
        }

        /** ECS-PARITY: the same match with these lines of its own events */
        public Input withPlay(List<Line> list) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench,
                    injuries, toss, penalties, list, press);
        }

        /** CMP-02: the same match with these facts for the reporter's period sentences */
        public Input withPress(Press p) {
            return new Input(matchKey, home, away, goals, length, surface, wetness, attendance, capacity, derby, bench,
                    injuries, toss, penalties, play, p);
        }
    }

    /**
     * CMP-02: what the reporter's period sentences of an instant match are written from, all stored on the match.
     *
     * @param homeWhy the home side's {@link MatchWhy} codes, a missing regular's id already turned into his surname
     * @param awayWhy the away side's, the same way
     * @param referee the referee's surname (REF-01), null when unknown (no line at the whistle)
     */
    public record Press(List<String> homeWhy, List<String> awayWhy, String referee) {

        public Press {
            homeWhy = homeWhy == null ? List.of() : List.copyOf(homeWhy);
            awayWhy = awayWhy == null ? List.of() : List.copyOf(awayWhy);
        }
    }

    /** Fan tier from which the home crowd hails a scorer by name (0..5). placeholder (D30) */
    static final int FAVOURITE_TIER = 4;
    /** A home goal from this minute that wins or saves the match is greeted as a late one. */
    static final int LATE = 80;
    /** Minutes without a goal after which the ropes grow restless (once per spell). placeholder (D30) */
    static final int QUIET_SPELL = 30;
    /** Gates from which the crowd is a fair one and a great one. placeholder (D30) */
    static final int FAIR_GATE = 2000;
    static final int GREAT_GATE = 6000;
    /** Share of the ground's capacity from which it is packed. placeholder (D30) */
    static final double PACKED = 0.9;
    /** Half time. */
    static final int HALF = 45;
    /** Days out from which the trainer speaks of weeks laid up. placeholder (D30) */
    static final int LONG_LAYOFF = 14;

    /**
     * CMP-02: the reporter's period sentences ({@code voices_press_<token>_1..3}): the opening from a side's first
     * why code, the second half from the why codes and the ground, a goal's place in the game, a man carried off or
     * back on, and the whistle.
     */
    static final String[] PRESS_TOKENS = { "short", "out_of_position", "regular_missing", "stronger", "good_heart",
            "low_spirits", "bold_shape", "jaded", "pressed", "ground_fine", "ground_wet", "ground_heavy",
            "ground_frozen", "brace", "hattrick", "equaliser", "turned", "down", "back", "whistle", "comeback",
            "rout" };
    /** CMP-02: a winning margin from which the reporter calls it a rout. placeholder (D30) */
    static final int ROUT = 4;

    /** Variants per token: the keys are {@code voices_<token>_1 .. _n}. */
    static final Map<String, Integer> VARIANTS = new LinkedHashMap<>();
    static {
        VARIANTS.put("weather_fine", 3);
        VARIANTS.put("weather_drizzle", 3);
        VARIANTS.put("weather_rain", 3);
        VARIANTS.put("weather_wet", 3);
        VARIANTS.put("weather_muddy", 3);
        VARIANTS.put("weather_frozen", 3);
        VARIANTS.put("crowd_gate_thin", 3);
        VARIANTS.put("crowd_gate_fair", 3);
        VARIANTS.put("crowd_gate_great", 3);
        VARIANTS.put("crowd_gate_packed", 3);
        VARIANTS.put("crowd_derby", 3);
        VARIANTS.put("goal", 5);
        VARIANTS.put("goal_unknown", 3);
        VARIANTS.put("crowd_home_goal", 4);
        VARIANTS.put("crowd_away_goal", 4);
        VARIANTS.put("crowd_favourite", 3);
        VARIANTS.put("crowd_late", 3);
        VARIANTS.put("crowd_restless", 3);
        VARIANTS.put("crowd_content", 3);
        VARIANTS.put("half_goalless", 3);
        VARIANTS.put("half_level", 3);
        VARIANTS.put("half_lead", 3);
        VARIANTS.put("full_goalless", 3);
        VARIANTS.put("full_draw", 3);
        VARIANTS.put("full_win", 4);
        VARIANTS.put("crowd_full_home", 3);
        VARIANTS.put("crowd_full_draw", 3);
        VARIANTS.put("crowd_full_away", 3);
        // MD-01h: the change of ends, the captain and the trainer
        VARIANTS.put("ends", 2);
        for (String t : new String[] { "short", "short_one", "out_of_position", "jaded", "stronger", "weaker",
                "regular_missing", "bold_shape", "low_spirits", "good_heart", "ahead", "level", "behind" }) {
            VARIANTS.put("cap_half_" + t, 2);
        }
        for (String t : new String[] { "kept", "changed", "none" }) {
            VARIANTS.put("cap_orders_" + t, 2);
        }
        for (String t : new String[] { "win", "draw", "loss" }) {
            VARIANTS.put("cap_full_" + t, 2);
        }
        for (String t : new String[] { "short", "short_one", "out_of_position", "jaded", "stronger", "weaker",
                "regular_missing", "bold_shape", "low_spirits", "good_heart" }) {
            VARIANTS.put("cap_why_" + t, 1);
        }
        for (String t : new String[] { DressingRoomWord.STEADY, DressingRoomWord.MORE, DressingRoomWord.TOWN }) {
            VARIANTS.put("cap_word_" + t, 2);
        }
        // MATCH-02: the captain on his word at the interval
        for (String t : new String[] { "tight", "attack", "steady" }) {
            VARIANTS.put("cap_interval_" + t + "_worked", 1);
            VARIANTS.put("cap_interval_" + t + "_failed", 1);
        }
        // MD-01i: the reporter tells a man hurt at its minute
        VARIANTS.put("injury_off", 3);
        VARIANTS.put("injury_passenger", 2);
        VARIANTS.put("injury_knock", 2);
        for (String t : new String[] { "off", "back", "passenger", "knock", "half_tired", "half_fit", "full_long",
                "full_short", "full_knocks", "full_tired", "full_fit" }) {
            VARIANTS.put("trainer_" + t, 2);
        }
        // MD-02g: the captain and the crowd of a watched match, on live events (match/watch/LiveVoices)
        for (String t : new String[] { "order", "goal_pressed", "goal_clear", "goal_against", "pressed", "on_top",
                "clear_theirs", "clear_ours", "half_better", "half_even", "half_worse", "full_better", "full_even",
                "full_worse" }) {
            VARIANTS.put("cap_live_" + t, 2);
        }
        VARIANTS.put("crowd_live_roar", 3);
        VARIANTS.put("crowd_live_angry", 3);
        VARIANTS.put("crowd_live_ropes", 2);
        // MATCH-04: the wind, the toss, the change of ends with the wind and whether it told
        for (String t : new String[] { "wind_breeze", "wind_strong", "wind_gale", "wind_across", "toss_wind_first",
                "toss_wind_later", "toss_sun", "toss_slope", "ends_wind", "wind_told", "wind_little" }) {
            VARIANTS.put(t, 2);
        }
        // MATCH-05: a penalty kick, scored (the goal's line), saved or put wide
        VARIANTS.put("penalty_scored", 3);
        VARIANTS.put("penalty_saved", 2);
        VARIANTS.put("penalty_missed", 2);
        // REF-01: the referee at the kick-off and at an appeal (engine.officials.OfficialsText)
        VARIANTS.put("referee_kickoff", 2);
        VARIANTS.put("referee_appeal_stood", 2);
        VARIANTS.put("referee_appeal_denied", 2);
        // ERA-1891-VIEW: the same from 1891-92, the referee on the field and two linesmen on the lines
        VARIANTS.put("referee_kickoff_lm", 2);
        VARIANTS.put("referee_appeal_stood_lm", 2);
        VARIANTS.put("referee_appeal_denied_lm", 2);
        // FIX-MATCHREV: neutral linesmen (1965), no club named for them
        VARIANTS.put("referee_kickoff_ln", 2);
        VARIANTS.put("referee_appeal_stood_ln", 2);
        VARIANTS.put("referee_appeal_denied_ln", 2);
        // ECS-PARITY: a corner of an ECS match (the touchline reporter has no line for it)
        VARIANTS.put("corner", 3);
        // CMP-02: the reporter's period sentences of an instant match (stored facts and why codes only)
        for (String t : PRESS_TOKENS) {
            VARIANTS.put("press_" + t, 3);
        }
    }

    /** order of the lines inside one minute */
    private static final int O_WEATHER = 0, O_WIND = 1, O_TOSS = 2, O_GATE = 3, O_DERBY = 4, O_PLAY = 4, O_GOAL = 5,
            O_CHEER = 6, O_INJURY = 7, O_SPELL = 8, O_ENDS = 9, O_HALF = 10, O_CAPTAIN = 11, O_TRAINER = 12,
            O_FULL = 13, O_WIND_FULL = 14, O_CAPTAIN_FULL = 15, O_TRAINER_FULL = 16;

    private MatchVoices() {
    }

    /** Every language key the voices can use (bundle tests). */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, Integer> e : VARIANTS.entrySet()) {
            for (int i = 1; i <= e.getValue(); i++) {
                keys.add("voices_" + e.getKey() + "_" + i);
            }
        }
        for (Voice v : Voice.values()) {
            keys.add(v.labelKey);
        }
        keys.add("voices_unknown_scorer");
        keys.add("voices_unknown_man");
        keys.add("voices_whistle_heading");
        return keys;
    }

    /** The lines of a match in the game's language. */
    public static List<Line> lines(Input in) {
        return lines(in, LanguageModLoader::getValue);
    }

    /**
     * The feed of a match, in minute order (inside a minute: weather, gate, derby, goal, the crowd's answer, a quiet
     * spell, the change of ends, half time, the captain and the trainer, full time, the captain and the trainer).
     *
     * @param text key to template ({@code LanguageModLoader::getValue}, or one bundle in tests)
     */
    public static List<Line> lines(Input in, Function<String, String> text) {
        return new Writer(in, text).write();
    }

    /** The voices' input of a played match: its facts, its ground's weather, the derby flag and the scorers' tiers. */
    public static Input inputOf(SaveGame game, Match match, RandomSource root) {
        MatchFacts facts = MatchFacts.of(game, match);
        Club homeClub = game.getClubById(match.getHomeClubId());
        Club awayClub = game.getClubById(match.getAwayClubId());
        Map<String, Integer> homeTiers = tiers(homeClub);
        Map<String, Integer> awayTiers = tiers(awayClub);
        List<Goal> goals = new ArrayList<>();
        int last = 0;
        for (MatchFacts.Goal g : facts.goals()) {
            Integer tier = g.scorer() == null ? null : (g.home() ? homeTiers : awayTiers).get(g.scorer());
            goals.add(new Goal(g.minute(), g.home(), g.scorer(), tier != null ? tier : -1));
            last = Math.max(last, g.minute());
        }
        int surface = -1;
        double wetness = 0;
        if (facts.play() != null) {
            surface = facts.play().surface();
            wetness = facts.play().wetness();
        } else if (homeClub != null && root != null && facts.date() != null) {
            String ground = NeutralVenues.isNeutral(match) ? match.getVenue() : MatchWeather.groundOf(homeClub);
            MatchWeather weather = MatchWeather.of(root, facts.date(), ground); // the stream MatchSimulator used
            surface = weather.surface().ordinal();
            wetness = weather.wetness();
        }
        com.rndmodgames.futtoboru.data.Stadium ground = NeutralVenues.stadiumOf(match, game);
        if (ground == null && homeClub != null) {
            ground = homeClub.getStadium();
        }
        int capacity = ground != null && ground.getCapacity() != null ? Math.max(0, ground.getCapacity()) : 0;
        Club mine = game.getCurrentClub();
        Bench bench = mine != null && mine == homeClub ? benchOf(match, homeClub, true)
                : mine != null && mine == awayClub ? benchOf(match, awayClub, false) : null;
        List<Injury> injuries = new ArrayList<>();
        // ECS-INJ: a man the ECS engine hurt in play is told from his INJURY event ({@link #playLines}), not again
        for (Hurt h : homeClub != null ? hurtOf(match, homeClub, true, false) : List.<Hurt>of()) {
            injuries.add(new Injury(true, h));
        }
        for (Hurt h : awayClub != null ? hurtOf(match, awayClub, false, false) : List.<Hurt>of()) {
            injuries.add(new Injury(false, h));
        }
        MatchEventLog log = MatchEvents.of(match);
        List<Line> play = log == null ? List.of()
                : playLines(log, facts.matchKey(), facts.home(), facts.away(),
                        ref -> MatchEvents.surname(game, match, ref), MatchOfficials.of(match, homeClub, awayClub),
                        LanguageModLoader::getValue);
        // CMP-02: an instant match gets the reporter's period sentences, from its why codes and its referee
        Press press = log != null ? null : pressOf(match, homeClub, awayClub);
        return new Input(facts.matchKey(), facts.home(), facts.away(), goals, Math.max(90, last), surface, wetness,
                facts.attendance(), capacity, FanMeter.isRival(homeClub, awayClub), bench, injuries,
                MatchToss.decode(match.getToss()), MatchFacts.penalties(game, match), play, press);
    }

    /** CMP-02: the stored facts of a played match the reporter's period sentences are written from */
    static Press pressOf(Match match, Club homeClub, Club awayClub) {
        String referee = null;
        try {
            MatchOfficials.Crew crew = MatchOfficials.of(match, homeClub, awayClub);
            referee = crew != null && crew.referee() != null ? crew.referee().surname() : null;
        } catch (RuntimeException e) {
            referee = null; // no officials pool (headless tools): no line at the whistle
        }
        return new Press(homeClub != null ? whyNames(match.getHomeWhy(), TeamSheets.squadById(homeClub)) : List.of(),
                awayClub != null ? whyNames(match.getAwayWhy(), TeamSheets.squadById(awayClub)) : List.of(), referee);
    }

    /** ECS-PARITY: the event kinds the voices already tell from the result (goals, kicks, the whistles, the toss). */
    private static final Set<MatchEventType> TOLD_ELSEWHERE = EnumSet.of(MatchEventType.GOAL,
            MatchEventType.PENALTY, MatchEventType.KICK_OFF, MatchEventType.HALF_TIME, MatchEventType.FULL_TIME,
            MatchEventType.TOSS);

    /**
     * ECS-PARITY: the reporter's lines of an ECS match's own events, worded as the watch screen's ticker words them
     * ({@link MatchTickerText}) at its default level: every shot, save, near miss, the woodwork, offside and foul given,
     * man hurt, lace cut, disputed goal and sending-off, plus a line for each corner. The goals, the penalty kicks, the
     * whistles and the toss are left out: the voices tell those from the result. A line is a key event when its event
     * shows at the key level (a man hurt badly, a disputed goal, a sending-off).
     *
     * @param surname the surname of the man a player ref names, null when unknown
     * @param crew    the match's officials (named in the appeal lines), null when unknown
     * @param text    key to template, for the corner lines
     */
    public static List<Line> playLines(MatchEventLog log, String matchKey, String home, String away,
            IntFunction<String> surname, MatchOfficials.Crew crew, Function<String, String> text) {
        List<Line> out = new ArrayList<>();
        if (log == null) {
            return out;
        }
        MatchTickerText ticker = new MatchTickerText(home, away, surname);
        ticker.ground(log.surface(), log.wetness());
        if (crew != null) {
            ticker.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
            ticker.linesmen(crew.linesmen()); // ERA-1891-VIEW
            ticker.neutral(crew.neutral());
        }
        Picker corners = new Picker(matchKey, text);
        for (MatchEvent e : log.events()) {
            if (e.type() == null) {
                continue;
            }
            Side side = e.side() == null ? Side.NONE : e.side() == Team.HOME ? Side.HOME : Side.AWAY;
            if (e.type() == MatchEventType.CORNER) {
                if (side != Side.NONE) {
                    out.add(new Line(e.minute(), Voice.REPORTER, side,
                            corners.pick("corner", e.minute(), side == Side.HOME ? home : away)));
                }
                continue;
            }
            if (e.type() == MatchEventType.PENALTY) {
                ticker.line(e); // read, not told: a saved kick's own SAVE is kept quiet only once its PENALTY was read
                continue;
            }
            if (TOLD_ELSEWHERE.contains(e.type()) || !MatchTickerText.passes(null, e)) {
                continue;
            }
            String line = ticker.line(e);
            if (line == null) {
                continue;
            }
            out.add(new Line(e.minute(), Voice.REPORTER, side, line, e.level() == MatchEventLevel.KEY));
        }
        return out;
    }

    /**
     * MD-01h: the captain's and trainer's facts of one side of a played match: its frozen sheet's captain and orders,
     * its why codes, its word and its injuries. Reads only what the match stored.
     */
    public static Bench benchOf(Match match, Club club, boolean home) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        String captain = null;
        Orders orders = Orders.NONE;
        if (sheet != null) {
            Player c = sheet.getCaptainId() != null ? squad.get(sheet.getCaptainId()) : null;
            captain = c != null ? surname(c) : null;
            orders = CaptainOrders.confirmed(sheet, match) ? Orders.KEPT
                    : CaptainOrders.given(sheet, match) ? Orders.CHANGED : Orders.NONE;
        }
        List<String> why = whyNames(home ? match.getHomeWhy() : match.getAwayWhy(), squad);
        return new Bench(home, captain, why, orders, DressingRoomWord.wordOf(match, club), hurtOf(match, club, home),
                IntervalWord.parse(home ? match.getHomeIntervalWord() : match.getAwayIntervalWord()));
    }

    /** a side's stored why codes, a missing regular's id turned into his surname (dropped when he is unknown) */
    private static List<String> whyNames(List<String> codes, Map<Long, Player> squad) {
        List<String> why = new ArrayList<>();
        if (codes == null) {
            return why;
        }
        for (String code : codes) {
            if (code == null) {
                continue;
            }
            if (code.startsWith(MatchWhy.REGULAR_MISSING + ":")) {
                Player p = squad.get(parseLong(code.substring(code.indexOf(':') + 1)));
                String name = p != null ? surname(p) : null;
                if (name != null) {
                    why.add(MatchWhy.REGULAR_MISSING + ":" + name);
                }
            } else {
                why.add(code);
            }
        }
        return why;
    }

    /** MD-01h / MD-01i: the men of one side hurt in a played match, in minute order (what the result recorded) */
    static List<Hurt> hurtOf(Match match, Club club, boolean home) {
        return hurtOf(match, club, home, true);
    }

    /** As {@link #hurtOf(Match, Club, boolean)}; ECS-INJ: without the men the ECS engine hurt in play unless asked. */
    static List<Hurt> hurtOf(Match match, Club club, boolean home, boolean withInPlay) {
        Map<Long, String> byPerson = new HashMap<>();
        if (club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getPerson().getId() != null) {
                    byPerson.putIfAbsent(p.getPerson().getId(), surname(p));
                }
            }
        }
        List<Hurt> hurt = new ArrayList<>();
        List<MatchInjury> recorded = home ? match.getHomeInjuries() : match.getAwayInjuries();
        for (MatchInjury i : recorded != null ? recorded : List.<MatchInjury>of()) {
            if (i == null || i.getKindEnum() == null || i.getMinute() == null || !withInPlay && i.isInPlay()) {
                continue;
            }
            String name = i.getPersonId() != null ? byPerson.get(i.getPersonId()) : null;
            hurt.add(new Hurt(i.getMinute(), name, i.getKindEnum(), i.getReturnedMinute(),
                    i.getDaysOut() != null ? i.getDaysOut() : 0));
            if (i.getWorsenedMinute() != null) {
                // MATCH-03: kept on after the interval, his injury got worse and he was carried off
                hurt.add(new Hurt(i.getWorsenedMinute(), name, InjuryKind.CARRIED_OFF, null, 0));
            }
        }
        hurt.sort(Comparator.comparingInt(Hurt::minute));
        return hurt;
    }

    /** MD-02g: the surname of a side's captain on its frozen sheet, null with no sheet or no captain. */
    public static String captainOf(Match match, Club club, boolean home) {
        TeamSheet sheet = match == null || club == null ? null : home ? match.getHomeSheet() : match.getAwaySheet();
        if (sheet == null || sheet.getCaptainId() == null) {
            return null;
        }
        Player c = TeamSheets.squadById(club).get(sheet.getCaptainId());
        return c != null ? surname(c) : null;
    }

    /** a man's surname, his name when he has none, null without a person */
    public static String surname(Player p) {
        if (p.getPerson() == null) {
            return null;
        }
        String last = p.getPerson().getLastname();
        if (last != null && !last.isBlank()) {
            return last.trim();
        }
        String name = p.getPerson().getName();
        return name != null && !name.isBlank() ? name.trim() : null;
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** surname to fan tier for a club's men (a surname two men share keeps the first) */
    private static Map<String, Integer> tiers(Club club) {
        Map<String, Integer> out = new HashMap<>();
        if (club == null || club.getPlayers() == null) {
            return out;
        }
        for (Player p : club.getPlayers()) {
            if (p == null || p.getPerson() == null) {
                continue;
            }
            String name = p.getPerson().getLastname() != null && !p.getPerson().getLastname().isBlank()
                    ? p.getPerson().getLastname().trim() : p.getPerson().getName();
            if (name != null && !out.containsKey(name.trim())) {
                try {
                    out.put(name.trim(), FanMeter.tierOf(p, club));
                } catch (RuntimeException e) {
                    out.put(name.trim(), -1); // no game data (headless tools): the tier is unknown
                }
            }
        }
        return out;
    }

    /** The weather token of a ground, null when unknown. */
    static String weatherToken(int surface, double wetness) {
        if (surface < 0 || surface >= Surface.values().length) {
            return null;
        }
        switch (Surface.values()[surface]) {
            case FROZEN:
                return "weather_frozen";
            case MUDDY:
                return "weather_muddy";
            case WET:
                return wetness >= PitchConditions.RAIN ? "weather_rain" : "weather_wet";
            default:
                return wetness >= PitchConditions.DRIZZLE ? "weather_drizzle" : "weather_fine";
        }
    }

    /** CMP-02: the reporter's word on how the ground played after the interval, null when unknown. */
    static String groundToken(int surface) {
        if (surface < 0 || surface >= Surface.values().length) {
            return null;
        }
        return switch (Surface.values()[surface]) {
            case FROZEN -> "press_ground_frozen";
            case MUDDY -> "press_ground_heavy";
            case WET -> "press_ground_wet";
            default -> "press_ground_fine";
        };
    }

    /** CMP-02: the men a side was short by, from its {@code short:N} why code (0 with none) */
    static int shortBy(List<String> why) {
        for (String code : why) {
            if (code.startsWith(MatchWhy.SHORT + ":")) {
                return (int) Math.max(0, Math.min(TeamShape.SLOTS - 1, parseLong(code.substring(code.indexOf(':') + 1))));
            }
        }
        return 0;
    }

    /** CMP-02: a side the reporter may say pressed: the better men or the better heart (its why codes) */
    static boolean pressedBy(List<String> why) {
        return why.contains(MatchWhy.STRONGER) || why.contains(MatchWhy.GOOD_HEART);
    }

    /** The gate token, null when the gate is unknown. */
    static String gateToken(int attendance, int capacity) {
        if (attendance <= 0) {
            return null;
        }
        if (capacity > 0 && attendance >= PACKED * capacity) {
            return "crowd_gate_packed";
        }
        return attendance >= GREAT_GATE ? "crowd_gate_great"
                : attendance >= FAIR_GATE ? "crowd_gate_fair" : "crowd_gate_thin";
    }

    /** A stable hash of the match, a token and a salt (no Random: the same match reads the same). */
    static int hash(String matchKey, String token, int salt) {
        int h = (matchKey == null ? 0 : matchKey.hashCode()) * 31 + token.hashCode() * 131 + salt * 1009;
        h ^= h >>> 15;
        h *= 0x2c1b3c6d;
        h ^= h >>> 12;
        return h & 0x7fffffff;
    }

    private static final class Writer {
        private final Input in;
        private final Function<String, String> text;
        private final Picker picker;
        private final List<Line> lines = new ArrayList<>();
        private final List<Integer> order = new ArrayList<>();

        Writer(Input in, Function<String, String> text) {
            this.in = in;
            this.text = text;
            this.picker = new Picker(in.matchKey(), text);
        }

        List<Line> write() {
            String weather = weatherToken(in.surface(), in.wetness());
            if (weather != null) {
                add(0, O_WEATHER, Voice.REPORTER, Side.NONE, pick(weather, 0));
            }
            String gate = gateToken(in.attendance(), in.capacity());
            if (gate != null) {
                add(0, O_GATE, Voice.CROWD, Side.NONE, pick(gate, 0));
            }
            toss();
            if (in.derby()) {
                add(0, O_DERBY, Voice.CROWD, Side.NONE, pick("crowd_derby", 0));
            }
            List<Goal> goals = in.goals() != null ? in.goals() : List.of();
            int home = 0;
            int away = 0;
            int halfHome = 0;
            int halfAway = 0;
            for (Goal g : goals) {
                if (g.home()) {
                    home++;
                } else {
                    away++;
                }
                if (g.minute() <= HALF) {
                    halfHome = home;
                    halfAway = away;
                }
                goal(g, home, away);
            }
            penaltiesNotScored();
            quietSpells(goals);
            if (in.injuries() != null) {
                for (Injury i : in.injuries()) {
                    injury(i);
                }
            }
            for (Line l : in.play()) { // ECS-PARITY: the match's own events, told before a goal of the same minute
                lines.add(l);
                order.add(O_PLAY);
            }
            addKey(HALF, O_ENDS, Voice.INTERVAL, Side.NONE,
                    pick("ends", HALF, in.home(), in.away(), halfHome, halfAway));
            if (in.toss() != null && in.toss().windWith(2) != 0) {
                boolean homeWith = in.toss().windWith(2) > 0;
                add(HALF, O_ENDS, Voice.REPORTER, homeWith ? Side.HOME : Side.AWAY,
                        pick("ends_wind", HALF, homeWith ? in.home() : in.away()));
            }
            addKey(HALF, O_HALF, Voice.REPORTER, Side.NONE, half(halfHome, halfAway));
            if (pressing() && in.press().referee() != null) { // CMP-02: the referee ends it, before the result
                add(in.length(), O_FULL, Voice.REPORTER, Side.NONE, pick("press_whistle", in.length(),
                        in.press().referee()));
            }
            full(home, away);
            windTold(goals);
            if (pressing()) {
                press(goals, halfHome, halfAway, home, away);
            }
            if (in.bench() != null) {
                bench(in.bench(), halfHome, halfAway, home, away);
            }
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                idx.add(i);
            }
            idx.sort(Comparator.<Integer>comparingInt(i -> lines.get(i).minute()).thenComparingInt(order::get)
                    .thenComparingInt(i -> i));
            List<Line> out = new ArrayList<>();
            for (int i : idx) {
                out.add(lines.get(i));
            }
            return Collections.unmodifiableList(out);
        }

        /** MATCH-04: the wind of the day and who won the toss, with the end he chose and why */
        private void toss() {
            MatchToss t = in.toss();
            if (t == null) {
                return;
            }
            if (t.wind() != MatchWeather.Wind.CALM) {
                String token = t.across() ? "wind_across"
                        : "wind_" + t.wind().name().toLowerCase(java.util.Locale.ROOT);
                add(0, O_WIND, Voice.REPORTER, Side.NONE, pick(token, 0, in.home()));
            }
            String winner = t.homeWon() ? in.home() : in.away();
            String loser = t.homeWon() ? in.away() : in.home();
            addKey(0, O_TOSS, Voice.REPORTER, t.homeWon() ? Side.HOME : Side.AWAY,
                    pick("toss_" + t.choice().name().toLowerCase(java.util.Locale.ROOT), 0, winner, loser));
        }

        /** MATCH-04: at the whistle, whether the wind told: goals scored with it at a man's back and against it */
        private void windTold(List<Goal> goals) {
            MatchToss t = in.toss();
            if (t == null || !t.windMatters()) {
                return;
            }
            int with = 0;
            int against = 0;
            for (Goal g : goals) {
                int side = t.windWith(g.minute() <= HALF ? 1 : 2);
                if ((side > 0) == g.home()) {
                    with++;
                } else {
                    against++;
                }
            }
            String token = with > against ? "wind_told" : "wind_little";
            add(in.length(), O_WIND_FULL, Voice.REPORTER, Side.NONE, pick(token, in.length(), with, against));
        }

        /** MATCH-05: a penalty kick saved or put wide, told at its minute as a key event */
        private void penaltiesNotScored() {
            for (MatchFacts.Penalty p : in.penalties()) {
                if (p.result() == com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Result.SCORED) {
                    continue;
                }
                int minute = Math.max(1, Math.min(in.length(), p.minute()));
                String club = p.home() ? in.home() : in.away();
                String taker = p.taker() != null ? p.taker() : text.apply("voices_unknown_man");
                addKey(minute, O_GOAL, Voice.REPORTER, p.home() ? Side.HOME : Side.AWAY,
                        pick("penalty_" + p.result().name().toLowerCase(java.util.Locale.ROOT), minute, club, taker));
            }
        }

        /** MATCH-05: the scored penalty kick of this goal (its side and minute), null when it came from play */
        private MatchFacts.Penalty scoredPenalty(Goal g) {
            for (MatchFacts.Penalty p : in.penalties()) {
                if (p.result() == com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.Result.SCORED
                        && p.home() == g.home() && p.minute() == g.minute()) {
                    return p;
                }
            }
            return null;
        }

        private void goal(Goal g, int home, int away) {
            Side side = g.home() ? Side.HOME : Side.AWAY;
            String club = g.home() ? in.home() : in.away();
            MatchFacts.Penalty penalty = scoredPenalty(g);
            String line = penalty != null
                    ? pick("penalty_scored", g.minute(), club, g.scorer() != null ? g.scorer()
                            : penalty.taker() != null ? penalty.taker() : text.apply("voices_unknown_man"), home, away)
                    : g.scorer() != null
                    ? pick("goal", g.minute(), g.scorer(), club, home, away)
                    : pick("goal_unknown", g.minute(), text.apply("voices_unknown_scorer"), club, home, away);
            addKey(g.minute(), O_GOAL, Voice.REPORTER, side, line);
            String cheer;
            if (!g.home()) {
                cheer = pick("crowd_away_goal", g.minute(), club);
            } else if (g.minute() >= LATE && home - away <= 1 && home - away >= 0) {
                cheer = pick("crowd_late", g.minute(), g.scorer() != null ? g.scorer() : club);
            } else if (g.scorer() != null && g.fanTier() >= FAVOURITE_TIER) {
                cheer = pick("crowd_favourite", g.minute(), g.scorer());
            } else {
                cheer = pick("crowd_home_goal", g.minute(), club);
            }
            add(g.minute(), O_CHEER, Voice.CROWD, side, cheer);
        }

        /** MD-01i: the reporter tells a man hurt at its minute (carried off, a passenger, a knock) */
        private void injury(Injury i) {
            Hurt h = i.hurt();
            if (h == null || h.kind() == null) {
                return;
            }
            String token = switch (h.kind()) {
                case CARRIED_OFF -> "injury_off";
                case PASSENGER -> "injury_passenger";
                default -> "injury_knock";
            };
            int minute = Math.max(1, Math.min(in.length(), h.minute()));
            addKey(minute, O_INJURY, Voice.REPORTER, i.home() ? Side.HOME : Side.AWAY,
                    pick(token, minute, man(h), i.home() ? in.home() : in.away()));
        }

        /** a crowd line after {@link #QUIET_SPELL} minutes without a goal, once per spell, inside its half */
        private void quietSpells(List<Goal> goals) {
            int home = 0;
            int away = 0;
            int from = 0;
            int gi = 0;
            int[][] halves = { { 0, HALF }, { HALF, in.length() } };
            for (int[] half : halves) {
                from = half[0];
                while (true) {
                    int next = gi < goals.size() && goals.get(gi).minute() <= half[1] ? goals.get(gi).minute()
                            : half[1];
                    int at = from + QUIET_SPELL;
                    if (at < next) {
                        String token = home > away ? "crowd_content" : "crowd_restless";
                        add(at, O_SPELL, Voice.CROWD, Side.NONE, pick(token, at, in.home()));
                    }
                    if (gi < goals.size() && goals.get(gi).minute() <= half[1]) {
                        if (goals.get(gi).home()) {
                            home++;
                        } else {
                            away++;
                        }
                        from = goals.get(gi).minute();
                        gi++;
                    } else {
                        break;
                    }
                }
            }
        }

        private String half(int home, int away) {
            if (home == 0 && away == 0) {
                return pick("half_goalless", HALF, in.home(), in.away());
            }
            if (home == away) {
                return pick("half_level", HALF, in.home(), in.away(), home, away);
            }
            String leader = home > away ? in.home() : in.away();
            return pick("half_lead", HALF, leader, home > away ? in.away() : in.home(), Math.max(home, away),
                    Math.min(home, away));
        }

        private void full(int home, int away) {
            int end = in.length();
            String reporter;
            String crowd;
            if (home == 0 && away == 0) {
                reporter = pick("full_goalless", end, in.home(), in.away());
                crowd = pick("crowd_full_draw", end, in.home());
            } else if (home == away) {
                reporter = pick("full_draw", end, in.home(), in.away(), home, away);
                crowd = pick("crowd_full_draw", end, in.home());
            } else {
                String winner = home > away ? in.home() : in.away();
                String loser = home > away ? in.away() : in.home();
                reporter = pick("full_win", end, winner, loser, Math.max(home, away), Math.min(home, away));
                crowd = pick(home > away ? "crowd_full_home" : "crowd_full_away", end, in.home());
            }
            addKey(end, O_FULL, Voice.REPORTER, Side.NONE, reporter);
            add(end, O_FULL, Voice.CROWD, Side.NONE, crowd);
        }

        /** MD-01h: the captain and the trainer at the interval and at the whistle */
        private void bench(Bench b, int halfHome, int halfAway, int home, int away) {
            Side side = b.home() ? Side.HOME : Side.AWAY;
            int end = in.length();
            List<String> why = b.why() != null ? b.why() : List.of();
            List<Hurt> hurt = b.hurt() != null ? b.hurt() : List.of();
            boolean jaded = why.contains(MatchWhy.JADED);
            if (b.captain() != null) {
                int mine = b.home() ? halfHome : halfAway;
                int theirs = b.home() ? halfAway : halfHome;
                String[] cause = cause(why);
                String half = cause != null ? pick("cap_half_" + cause[0], HALF, b.captain(), cause[1])
                        : pick(mine > theirs ? "cap_half_ahead" : mine == theirs ? "cap_half_level" : "cap_half_behind",
                                HALF, b.captain());
                add(HALF, O_CAPTAIN, Voice.CAPTAIN, side, half);
                Orders orders = b.orders() != null ? b.orders() : Orders.NONE;
                add(HALF, O_CAPTAIN, Voice.CAPTAIN, side,
                        pick("cap_orders_" + orders.name().toLowerCase(java.util.Locale.ROOT), HALF, b.captain()));
                int fm = b.home() ? home : away;
                int ft = b.home() ? away : home;
                String full = pick(fm > ft ? "cap_full_win" : fm == ft ? "cap_full_draw" : "cap_full_loss", end,
                        b.captain());
                if (cause != null) {
                    full = full + " " + pick("cap_why_" + cause[0], end, cause[1]);
                }
                add(end, O_CAPTAIN_FULL, Voice.CAPTAIN, side, full);
                if (DressingRoomWord.isKind(b.word()) && !DressingRoomWord.NOTHING.equals(b.word())) {
                    add(end, O_CAPTAIN_FULL, Voice.CAPTAIN, side, pick("cap_word_" + b.word(), end, b.captain()));
                }
                // MATCH-02: whether the word at the interval worked, by the second half alone
                int secondFor = fm - (b.home() ? halfHome : halfAway);
                int secondAgainst = ft - (b.home() ? halfAway : halfHome);
                Boolean worked = IntervalWords.worked(b.interval(), secondFor, secondAgainst);
                if (worked != null) {
                    add(end, O_CAPTAIN_FULL, Voice.CAPTAIN, side, pick("cap_interval_"
                            + b.interval().name().toLowerCase(java.util.Locale.ROOT) + (worked ? "_worked" : "_failed"),
                            end, b.captain()));
                }
            }
            add(HALF, O_TRAINER, Voice.TRAINER, side, trainerHalf(hurt, jaded));
            add(end, O_TRAINER_FULL, Voice.TRAINER, side, trainerFull(hurt, jaded, end));
        }

        /** the first why code the captain speaks of: its token and its argument (a count or a name), or null */
        private String[] cause(List<String> why) {
            for (String code : why) {
                int colon = code.indexOf(':');
                String kind = colon < 0 ? code : code.substring(0, colon);
                String arg = colon < 0 ? "" : code.substring(colon + 1);
                switch (kind) {
                    case MatchWhy.SHORT:
                        return "1".equals(arg) ? new String[] { "short_one", arg } : new String[] { "short", arg };
                    case MatchWhy.OUT_OF_POSITION:
                    case MatchWhy.REGULAR_MISSING:
                        if (!arg.isEmpty()) {
                            return new String[] { kind, arg };
                        }
                        break;
                    case MatchWhy.JADED:
                    case MatchWhy.LOW_SPIRITS:
                    case MatchWhy.GOOD_HEART:
                    case MatchWhy.STRONGER:
                    case MatchWhy.WEAKER:
                    case MatchWhy.BOLD_SHAPE:
                        return new String[] { kind, arg };
                    default:
                        break;
                }
            }
            return null;
        }

        /** CMP-02: the reporter's period sentences belong to an instant match (an ECS match tells its own play) */
        private boolean pressing() {
            return in.press() != null && in.play().isEmpty();
        }

        /** CMP-02: a minute in {@code [from, from + span)} for one kind of sentence, a hash of the match: no draw */
        private int pressMinute(String kind, int from, int span) {
            return Math.min(in.length() - 1, from + Math.floorMod(hash(in.matchKey(), "press_at_" + kind, 0), span));
        }

        /**
         * CMP-02: the reporter's period sentences, each from a stored fact: each side's first telling why code at the
         * kick-off, a goal's place in the game (a brace, three goals, level again, the game turned about), a man
         * carried off for good or back on, the ground and the why codes after the interval (a side that "pressed"
         * had the better men or the better heart and won the second half), and how it ended (from behind, a rout).
         * Nothing is told that the instant result did not record: no shot, save or chance.
         */
        private void press(List<Goal> goals, int halfHome, int halfAway, int home, int away) {
            Press p = in.press();
            int[] men = { TeamShape.SLOTS - shortBy(p.homeWhy()), TeamShape.SLOTS - shortBy(p.awayWhy()) };
            // the kick-off: each side's first why code the reporter can see from the ropes
            int open = pressMinute("open", 2, 8);
            opening(p.homeWhy(), true, men[0], open);
            opening(p.awayWhy(), false, men[1], open);
            // the goals' place in the game
            int h = 0;
            int a = 0;
            boolean homeTrailed = false;
            boolean awayTrailed = false;
            Map<String, Integer> tally = new HashMap<>();
            for (Goal g : goals) {
                boolean wasBehind = g.home() ? h < a : a < h;
                if (g.home()) {
                    h++;
                } else {
                    a++;
                }
                String club = g.home() ? in.home() : in.away();
                String other = g.home() ? in.away() : in.home();
                Side side = g.home() ? Side.HOME : Side.AWAY;
                int count = 0;
                if (g.scorer() != null) {
                    count = tally.merge((g.home() ? "h:" : "a:") + g.scorer(), 1, Integer::sum);
                }
                boolean trailed = g.home() ? homeTrailed : awayTrailed;
                String line = null;
                if (count == 3) {
                    line = pick("press_hattrick", g.minute(), g.scorer(), club);
                } else if (trailed && !wasBehind && (g.home() ? h > a : a > h)) {
                    line = pick("press_turned", g.minute(), club, other);
                } else if (h == a) {
                    line = pick("press_equaliser", g.minute(), club, other, h, a);
                } else if (count == 2) {
                    line = pick("press_brace", g.minute(), g.scorer(), club);
                }
                if (line != null) {
                    add(g.minute(), O_CHEER, Voice.REPORTER, side, line);
                }
                homeTrailed |= h < a;
                awayTrailed |= a < h;
            }
            // a man carried off for good leaves his side short (no substitutes); one back on is told when he returns
            List<Injury> hurt = new ArrayList<>(in.injuries() != null ? in.injuries() : List.of());
            hurt.removeIf(i -> i == null || i.hurt() == null || i.hurt().kind() != InjuryKind.CARRIED_OFF);
            hurt.sort(Comparator.comparingInt(i -> i.hurt().minute()));
            for (Injury i : hurt) {
                Hurt x = i.hurt();
                String club = i.home() ? in.home() : in.away();
                Side side = i.home() ? Side.HOME : Side.AWAY;
                if (x.back() == null) {
                    int left = Math.max(1, --men[i.home() ? 0 : 1]);
                    int minute = Math.max(1, Math.min(in.length(), x.minute()));
                    add(minute, O_INJURY, Voice.REPORTER, side, pick("press_down", minute, club, left));
                } else {
                    int minute = Math.max(1, Math.min(in.length(), x.back()));
                    add(minute, O_INJURY, Voice.REPORTER, side, pick("press_back", minute, man(x), club));
                }
            }
            // after the interval: who pressed (the why codes and the second half's goals agree), the ground, tired legs
            int secondHome = home - halfHome;
            int secondAway = away - halfAway;
            if (secondHome > secondAway && pressedBy(p.homeWhy())) {
                int at = pressMinute("pressed", HALF + 5, 8);
                add(at, O_SPELL, Voice.REPORTER, Side.HOME, pick("press_pressed", at, in.home(), in.away()));
            } else if (secondAway > secondHome && pressedBy(p.awayWhy())) {
                int at = pressMinute("pressed", HALF + 5, 8);
                add(at, O_SPELL, Voice.REPORTER, Side.AWAY, pick("press_pressed", at, in.away(), in.home()));
            }
            String ground = groundToken(in.surface());
            if (ground != null) {
                int at = pressMinute("ground", HALF + 13, 8);
                add(at, O_SPELL, Voice.REPORTER, Side.NONE, pick(ground, at));
            }
            int tired = pressMinute("jaded", HALF + 21, 10);
            if (p.homeWhy().contains(MatchWhy.JADED)) {
                add(tired, O_SPELL, Voice.REPORTER, Side.HOME, pick("press_jaded", tired, in.home()));
            }
            if (p.awayWhy().contains(MatchWhy.JADED)) {
                add(tired, O_SPELL, Voice.REPORTER, Side.AWAY, pick("press_jaded", tired, in.away()));
            }
            // how it ended: from behind, or a rout
            int end = in.length();
            if (home != away) {
                boolean homeWon = home > away;
                String winner = homeWon ? in.home() : in.away();
                String loser = homeWon ? in.away() : in.home();
                Side side = homeWon ? Side.HOME : Side.AWAY;
                if (homeWon ? homeTrailed : awayTrailed) {
                    add(end, O_WIND_FULL, Voice.REPORTER, side, pick("press_comeback", end, winner, loser));
                } else if (Math.abs(home - away) >= ROUT) {
                    add(end, O_WIND_FULL, Voice.REPORTER, side, pick("press_rout", end, winner, loser));
                }
            }
        }

        /** CMP-02: the first why code of a side the reporter tells at the kick-off, if any */
        private void opening(List<String> why, boolean home, int men, int minute) {
            String club = home ? in.home() : in.away();
            String other = home ? in.away() : in.home();
            Side side = home ? Side.HOME : Side.AWAY;
            for (String code : why) {
                int colon = code.indexOf(':');
                String kind = colon < 0 ? code : code.substring(0, colon);
                String arg = colon < 0 ? "" : code.substring(colon + 1);
                String line = switch (kind) {
                    case MatchWhy.SHORT -> pick("press_short", minute, club, men);
                    case MatchWhy.OUT_OF_POSITION -> arg.isEmpty() ? null
                            : pick("press_out_of_position", minute, club, arg);
                    case MatchWhy.REGULAR_MISSING -> arg.isEmpty() ? null
                            : pick("press_regular_missing", minute, club, arg);
                    case MatchWhy.STRONGER -> pick("press_stronger", minute, club, other);
                    case MatchWhy.GOOD_HEART -> pick("press_good_heart", minute, club);
                    case MatchWhy.LOW_SPIRITS -> pick("press_low_spirits", minute, club);
                    case MatchWhy.BOLD_SHAPE -> pick("press_bold_shape", minute, club, other);
                    default -> null; // jaded is told late on; weaker is the other side's stronger
                };
                if (line != null) {
                    add(minute, O_DERBY, Voice.REPORTER, side, line);
                    return;
                }
            }
        }

        private String man(Hurt h) {
            return h.name() != null ? h.name() : text.apply("voices_unknown_man");
        }

        /** the worst hurt by half time, or how the men are blowing */
        private String trainerHalf(List<Hurt> hurt, boolean jaded) {
            Hurt worst = null;
            int rank = 0;
            for (Hurt h : hurt) {
                if (h.minute() > HALF || h.kind() == null) {
                    continue;
                }
                int r = switch (h.kind()) {
                    case CARRIED_OFF -> h.back() != null && h.back() <= HALF ? 3 : 4;
                    case PASSENGER -> 2;
                    default -> 1;
                };
                if (r > rank) {
                    rank = r;
                    worst = h;
                }
            }
            if (worst == null) {
                return pick(jaded ? "trainer_half_tired" : "trainer_half_fit", HALF);
            }
            String token = rank == 4 ? "trainer_off" : rank == 3 ? "trainer_back" : rank == 2 ? "trainer_passenger"
                    : "trainer_knock";
            return pick(token, HALF, man(worst));
        }

        /** who will be out and for how long, or how the men came through */
        private String trainerFull(List<Hurt> hurt, boolean jaded, int end) {
            Hurt worst = null;
            for (Hurt h : hurt) {
                if (worst == null || h.daysOut() > worst.daysOut()) {
                    worst = h;
                }
            }
            if (worst == null) {
                return pick(jaded ? "trainer_full_tired" : "trainer_full_fit", end);
            }
            if (worst.daysOut() >= LONG_LAYOFF) {
                return pick("trainer_full_long", end, man(worst));
            }
            if (worst.daysOut() > 0) {
                return pick("trainer_full_short", end, man(worst));
            }
            return pick("trainer_full_knocks", end);
        }

        private void add(int minute, int o, Voice voice, Side side, String line) {
            lines.add(new Line(minute, voice, side, line));
            order.add(o);
        }

        /** MD-01i: a key event's line (kept by the ticker's "Key events" mode) */
        private void addKey(int minute, int o, Voice voice, Side side, String line) {
            lines.add(new Line(minute, voice, side, line, true));
            order.add(o);
        }

        /** the variant for this match, token and minute; never the one used last for the same token */
        private String pick(String token, int salt, Object... args) {
            return picker.pick(token, salt, args);
        }
    }

    /**
     * Picks the variant of a voices line for one match: a hash of the match key, the token and a salt (the minute),
     * never the variant used last for the same token. Pure; MD-02g's live voices of a watched match share it.
     */
    public static final class Picker {
        private final String matchKey;
        private final Function<String, String> text;
        private final Map<String, Integer> lastVariant = new HashMap<>();

        /** @param text key to template ({@code LanguageModLoader::getValue}, or one bundle in tests) */
        public Picker(String matchKey, Function<String, String> text) {
            this.matchKey = matchKey;
            this.text = text;
        }

        /** The line of {@code token} ({@code voices_<token>_<n>}) with its {@code {i}} filled from {@code args}. */
        public String pick(String token, int salt, Object... args) {
            int n = VARIANTS.getOrDefault(token, 1);
            int v = Math.floorMod(hash(matchKey, token, salt), n);
            Integer last = lastVariant.get(token);
            if (n > 1 && last != null && last == v) {
                v = (v + 1) % n;
            }
            lastVariant.put(token, v);
            String result = text.apply("voices_" + token + "_" + (v + 1));
            for (int i = 0; i < args.length; i++) {
                result = result.replace("{" + i + "}", String.valueOf(args[i]));
            }
            return result;
        }

        /** The plain text of a key (the unknown man). */
        public String text(String key) {
            return text.apply(key);
        }
    }
}

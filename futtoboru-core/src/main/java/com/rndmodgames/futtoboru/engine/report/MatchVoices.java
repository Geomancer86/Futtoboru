package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01g: the reporter's and the crowd's lines for the minute ticker of a match on the instant result
 * (docs/design/MATCH_DAY.md 2.4). Every line is a function of what the match really produced: the goals and their
 * minutes, the weather of the ground, the gate, a derby, the scorers' standing with the fans, the score at the interval
 * and the whistle. No shot, save or possession is told (pillar 3: the instant result does not know them).
 *
 * Pure: the variant of each line is a hash of the match key, the line's kind and its minute, never a random draw, so
 * results and determinism are untouched and the same match always reads the same. Texts are {@code voices_*} keys in
 * the four bundles ({@link #keys()}).
 */
public final class MatchVoices {

    /** Who speaks. */
    public enum Voice {
        REPORTER("voices_label_reporter"), CROWD("voices_label_crowd");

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

    /** One line of the feed, shown when the ticker reaches its minute. */
    public record Line(int minute, Voice voice, Side side, String text) {
    }

    /** A goal as the voices know it: minute, side, scorer's surname (null: own goal or unrecorded), fan tier (-1). */
    public record Goal(int minute, boolean home, String scorer, int fanTier) {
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
     */
    public record Input(String matchKey, String home, String away, List<Goal> goals, int length, int surface,
            double wetness, int attendance, int capacity, boolean derby) {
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
    }

    /** order of the lines inside one minute */
    private static final int O_WEATHER = 0, O_GATE = 1, O_DERBY = 2, O_GOAL = 3, O_CHEER = 4, O_SPELL = 5,
            O_HALF = 6, O_FULL = 7;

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
        return keys;
    }

    /** The lines of a match in the game's language. */
    public static List<Line> lines(Input in) {
        return lines(in, LanguageModLoader::getValue);
    }

    /**
     * The feed of a match, in minute order (inside a minute: weather, gate, derby, goal, the crowd's answer, a quiet
     * spell, half time, full time).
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
        return new Input(facts.matchKey(), facts.home(), facts.away(), goals, Math.max(90, last), surface, wetness,
                facts.attendance(), capacity, FanMeter.isRival(homeClub, awayClub));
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
        private final Map<String, Integer> lastVariant = new HashMap<>();
        private final List<Line> lines = new ArrayList<>();
        private final List<Integer> order = new ArrayList<>();

        Writer(Input in, Function<String, String> text) {
            this.in = in;
            this.text = text;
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
            quietSpells(goals);
            add(HALF, O_HALF, Voice.REPORTER, Side.NONE, half(halfHome, halfAway));
            full(home, away);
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

        private void goal(Goal g, int home, int away) {
            Side side = g.home() ? Side.HOME : Side.AWAY;
            String club = g.home() ? in.home() : in.away();
            String line = g.scorer() != null
                    ? pick("goal", g.minute(), g.scorer(), club, home, away)
                    : pick("goal_unknown", g.minute(), text.apply("voices_unknown_scorer"), club, home, away);
            add(g.minute(), O_GOAL, Voice.REPORTER, side, line);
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
            add(end, O_FULL, Voice.REPORTER, Side.NONE, reporter);
            add(end, O_FULL, Voice.CROWD, Side.NONE, crowd);
        }

        private void add(int minute, int o, Voice voice, Side side, String line) {
            lines.add(new Line(minute, voice, side, line));
            order.add(o);
        }

        /** the variant for this match, token and minute; never the one used last for the same token */
        private String pick(String token, int salt, Object... args) {
            int n = VARIANTS.getOrDefault(token, 1);
            int v = Math.floorMod(hash(in.matchKey(), token, salt), n);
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
    }
}

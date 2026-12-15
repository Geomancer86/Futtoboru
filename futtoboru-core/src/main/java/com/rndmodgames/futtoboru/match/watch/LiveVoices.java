package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.LongToIntFunction;

import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.Official;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Side;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * MD-02g: the secretary's captain, his trainer and the crowd in the feed of a watched match (docs/design/MATCH_DAY.md
 * 2.4), on the events the screen shows. Every line is a function of what the match really produced: the shots, goals,
 * knocks and orders of the event log as it is shown, and the crowd's mood as {@code CrowdSystem} had it.
 *
 * <ul>
 * <li><b>Captain</b>: only when the ball is dead (he is on the field): after a goal against, at the break and the
 * whistle (shots for and against), and at a stoppage (a free kick, a knock, a goal) when his side is pressed back or
 * on top in the last quarter hour, when a man of either side keeps getting clear (shots), or when an order was given
 * (he passes the word).</li>
 * <li><b>Trainer</b>: on a knock, a passenger or a man carried off of his side as it happens; at the break, when no
 * man has been hurt, that all are fit.</li>
 * <li><b>Crowd</b>: the mood of the home people, minute by minute, in words when it swings (cheering, content,
 * restless, angry) and when they press over the ropes.</li>
 * </ul>
 *
 * Rate-limited by placeholder gaps (D30). Pure and headless: it reads what it is fed, draws nothing (variants by
 * {@link MatchVoices.Picker}, a hash of the match), so the match and its world hash are untouched and the same match
 * fed in the same order always reads the same. Feed it in shown order: {@link #crowd} after world ticks, then for each
 * shown event {@link #upTo} its tick and {@link #event}, and {@link #upTo} the shown tick at the end of a frame.
 */
public final class LiveVoices {

    /** One line of the feed, printed at its tick and minute; {@code level} is the least feed level it shows at. */
    public record Line(long tick, int minute, Voice voice, Side side, String text, MatchEventLevel level) {
    }

    /** Least minutes between two captain's lines at a stoppage (orders, goals against and whistles speak). placeholder (D30) */
    static final int CAPTAIN_GAP = 8;
    /** Least minutes between two knocks the trainer speaks of (passengers and men off always). placeholder (D30) */
    static final int TRAINER_GAP = 3;
    /** Least minutes between two lines of the crowd's mood. placeholder (D30) */
    static final int CROWD_GAP = 10;
    /** The captain judges the run of play over this many minutes. placeholder (D30) */
    static final int PRESS_WINDOW = 15;
    /** Shots more than the other side in the window that make a side pressed back. placeholder (D30) */
    static final int PRESS_MARGIN = 3;
    /** Least shots of the pressing side in the window. placeholder (D30) */
    static final int PRESS_MIN = 4;
    /** Minutes before the captain speaks of the run of play again. placeholder (D30) */
    static final int PRESS_REPEAT = 20;
    /** Shots of one man from which he is said to keep getting clear (once per man). placeholder (D30) */
    static final int CLEAR_SHOTS = 3;
    /** Shot difference from which the break and the whistle read better or worse. placeholder (D30) */
    static final int WHISTLE_MARGIN = 2;
    /** Home mood from which the crowd roars, and is content (its negatives: angry, restless). placeholder (D30) */
    static final double ROAR = 0.35;
    static final double CONTENT = 0.15;
    /** Encroachment from which the crowd is said to press over the ropes, and minutes before it is said again. placeholder (D30) */
    static final double ROPES = 0.2;
    static final int ROPES_REPEAT = 15;
    /** EV-POST: least minutes between two crowd lines at a near miss or a big save (the woodwork always speaks). placeholder (D30) */
    static final int NEAR_GAP = 5;
    /** Minutes the crowd's samples are kept for (two halves of 45 and more). */
    static final int MAX_MINUTES = 240;

    private final MatchVoices.Picker picker;
    private final Team mine;
    private final Side side;
    private final String captain;
    private final String homeName;
    private final IntFunction<String> surname;
    private final LongToIntFunction minuteOf;

    // what the shown events said so far
    private final List<Integer>[] shotMinutes;
    private final int[] shots = new int[2];
    private final Map<Integer, Integer> shotsByMan = new HashMap<>();
    private final int[] clearPending = { -1, -1 };
    private final Set<Integer> knocked = new HashSet<>();
    private boolean mineHurt;
    private long orderTick = -1;
    private String orderLabel;
    private int lastCaptain = Integer.MIN_VALUE / 2;
    private int lastPress = Integer.MIN_VALUE / 2;
    private int lastTrainer = Integer.MIN_VALUE / 2;

    // the crowd, sampled by the world's minute
    private final double[] peak = new double[MAX_MINUTES + 1];
    private final double[] encroach = new double[MAX_MINUTES + 1];
    private final long[] sampleTick = new long[MAX_MINUTES + 1];
    private final boolean[] sampled = new boolean[MAX_MINUTES + 1];
    private int nextCrowdMinute = 1;
    private int lastBand;
    private int lastCrowd = Integer.MIN_VALUE / 2;
    private int lastRopes = Integer.MIN_VALUE / 2;
    private int lastNear = Integer.MIN_VALUE / 2;
    // ECS-REF-NAMES: the officials
    private MatchOfficials.Crew crew;
    private String awayName;
    private boolean refereeSpoke;

    /**
     * @param matchKey the hash seed of every variant
     * @param mine     the secretary's side
     * @param captain  his captain's surname, null for none (the captain does not speak)
     * @param surname  the surname of a player ref, null when unknown
     * @param minuteOf the match minute of a tick ({@code MatchEventLog::minuteOf})
     * @param text     key to template ({@code LanguageModLoader::getValue}, or one bundle in tests)
     */
    @SuppressWarnings("unchecked")
    public LiveVoices(String matchKey, Team mine, String captain, String homeName, IntFunction<String> surname,
            LongToIntFunction minuteOf, Function<String, String> text) {
        this.picker = new MatchVoices.Picker(matchKey, text);
        this.mine = mine == null ? Team.HOME : mine;
        this.side = this.mine == Team.HOME ? Side.HOME : Side.AWAY;
        this.captain = captain;
        this.homeName = homeName;
        this.surname = surname;
        this.minuteOf = minuteOf;
        this.shotMinutes = new List[] { new ArrayList<Integer>(), new ArrayList<Integer>() };
    }

    // ---- the crowd ---------------------------------------------------------------------------------------------------

    /**
     * A sample of the crowd after a world tick: the home people's mood (-1..1, {@code CrowdSystem.homeMood}) and the
     * highest encroachment. Each minute keeps its strongest mood and its highest encroachment.
     */
    public void crowd(long tick, double homeMood, double maxEncroach) {
        int m = Math.max(0, Math.min(MAX_MINUTES, minuteOf.applyAsInt(tick)));
        if (!sampled[m] || Math.abs(homeMood) > Math.abs(peak[m])) {
            peak[m] = homeMood;
        }
        encroach[m] = sampled[m] ? Math.max(encroach[m], maxEncroach) : maxEncroach;
        sampled[m] = true;
        sampleTick[m] = tick;
    }

    /** The crowd's lines of the minutes over by {@code shownTick} (a minute speaks once the screen is past it). */
    public List<Line> upTo(long shownTick) {
        List<Line> out = new ArrayList<>();
        int shownMinute = Math.min(MAX_MINUTES, minuteOf.applyAsInt(Math.max(0, shownTick)));
        for (; nextCrowdMinute < shownMinute; nextCrowdMinute++) {
            int m = nextCrowdMinute;
            if (!sampled[m]) {
                continue;
            }
            int band = band(peak[m]);
            if (band == 0) {
                lastBand = 0;
            } else if (band != lastBand && m - lastCrowd >= CROWD_GAP) {
                lastBand = band;
                lastCrowd = m;
                out.add(crowdLine(m, moodToken(band), homeName));
            }
            if (encroach[m] >= ROPES && m - lastRopes >= ROPES_REPEAT) {
                lastRopes = m;
                out.add(crowdLine(m, "crowd_live_ropes"));
            }
        }
        return out;
    }

    /** The band of the home people's mood: 2 roaring, 1 content, 0 calm, -1 restless, -2 angry. */
    static int band(double mood) {
        return mood >= ROAR ? 2 : mood >= CONTENT ? 1 : mood <= -ROAR ? -2 : mood <= -CONTENT ? -1 : 0;
    }

    static String moodToken(int band) {
        return switch (band) {
            case 2 -> "crowd_live_roar";
            case 1 -> "crowd_content";
            case -1 -> "crowd_restless";
            default -> "crowd_live_angry";
        };
    }

    private Line crowdLine(int minute, String token, Object... args) {
        return new Line(sampleTick[minute], minute, Voice.CROWD, Side.NONE, picker.pick(token, minute, args),
                MatchEventLevel.EXTENDED);
    }

    // ---- orders ------------------------------------------------------------------------------------------------------

    /** An order the secretary gave his side at {@code tick} ({@code label}: its words, null for none). */
    public void order(long tick, String label) {
        orderTick = tick;
        orderLabel = label;
    }

    // ---- events ------------------------------------------------------------------------------------------------------

    /** The lines an event shown now brings (the captain's, the trainer's), in order; empty for most. */
    public List<Line> event(MatchEvent e) {
        List<Line> out = new ArrayList<>();
        if (e == null || e.type() == null) {
            return out;
        }
        count(e);
        referee(e, out);
        nearThing(e, out);
        if (captain != null) {
            captain(e, out);
        }
        trainer(e, out);
        return out;
    }

    /**
     * EV-POST: the ground at a near thing (the woodwork always; a near miss or a big save once per
     * {@link #NEAR_GAP} minutes)
     */
    private void nearThing(MatchEvent e, List<Line> out) {
        if (!e.nearThing()) {
            return;
        }
        int m = e.minute();
        if (e.type() != MatchEventType.WOODWORK && m - lastNear < NEAR_GAP) {
            return;
        }
        lastNear = m;
        out.add(new Line(e.tick(), m, Voice.CROWD, Side.NONE, picker.pick("crowd_live_near", m),
                MatchEventLevel.EXTENDED));
    }

    /** the captain at a whistle or a dead ball: at most one line */
    private void captain(MatchEvent e, List<Line> out) {
        int m = e.minute();
        switch (e.type()) {
            case HALF_TIME:
                out.add(captainLine(e, whistle("cap_live_half_"), MatchEventLevel.KEY, shots[mine.ordinal()],
                        shots[1 - mine.ordinal()]));
                return;
            case FULL_TIME:
                out.add(captainLine(e, whistle("cap_live_full_"), MatchEventLevel.KEY, shots[mine.ordinal()],
                        shots[1 - mine.ordinal()]));
                return;
            default:
                break;
        }
        if (!stoppage(e)) {
            return;
        }
        if (orderTick >= 0 && orderTick <= e.tick()) {
            String label = orderLabel;
            orderTick = -1;
            orderLabel = null;
            if (label != null) {
                out.add(captainLine(e, "cap_live_order", MatchEventLevel.EXTENDED, label));
                return;
            }
        }
        if (e.type() == MatchEventType.GOAL && e.side() != null && e.side() != mine) {
            out.add(goalAgainst(e));
            return;
        }
        if (m - lastCaptain < CAPTAIN_GAP) {
            return;
        }
        int me = mine.ordinal();
        int them = 1 - me;
        int ours = recent(me, m);
        int theirs = recent(them, m);
        if (m - lastPress >= PRESS_REPEAT && theirs >= PRESS_MIN && theirs - ours >= PRESS_MARGIN) {
            lastPress = m;
            out.add(captainLine(e, "cap_live_pressed", MatchEventLevel.EXTENDED, theirs, ours));
        } else if (clearPending[them] >= 0) {
            out.add(captainLine(e, "cap_live_clear_theirs", MatchEventLevel.EXTENDED, man(clearPending[them])));
            clearPending[them] = -1;
        } else if (m - lastPress >= PRESS_REPEAT && ours >= PRESS_MIN && ours - theirs >= PRESS_MARGIN) {
            lastPress = m;
            out.add(captainLine(e, "cap_live_on_top", MatchEventLevel.EXTENDED, ours, theirs));
        } else if (clearPending[me] >= 0) {
            out.add(captainLine(e, "cap_live_clear_ours", MatchEventLevel.EXTENDED, man(clearPending[me])));
            clearPending[me] = -1;
        }
    }

    /** the live tally the voices keep: shots by side, minute and man */
    /**
     * ECS-REF-NAMES: the officials of the fixture ({@code MatchOfficials.of}); the feed then says who has charge at the
     * kick-off, as the instant result's minute feed does (REF-01). Null: the referee does not speak.
     */
    public void officials(MatchOfficials.Crew crew, String awayName) {
        this.crew = crew;
        this.awayName = awayName;
    }

    /** the referee's line at the kick-off that opens the match (once) */
    private void referee(MatchEvent e, List<Line> out) {
        if (crew == null || refereeSpoke || e.type() != MatchEventType.KICK_OFF || e.data() != 1) {
            return;
        }
        refereeSpoke = true;
        Official ref = crew.referee();
        out.add(new Line(e.tick(), e.minute(), Voice.REFEREE, Side.NONE,
                picker.pick(com.rndmodgames.futtoboru.engine.officials.OfficialsText.kickoffToken(crew), e.minute(), ref.surname(), ref.town() != null ? ref.town() : "",
                        crew.homeUmpire().surname(), homeName, crew.awayUmpire().surname(),
                        awayName != null ? awayName : ""),
                MatchEventLevel.KEY));
    }

    private void count(MatchEvent e) {
        int s = e.side() == null ? -1 : e.side().ordinal();
        if (e.type() == MatchEventType.SHOT && s >= 0) {
            shots[s]++;
            shotMinutes[s].add(e.minute());
            if (e.actor() >= 0) {
                int n = shotsByMan.merge(e.actor(), 1, Integer::sum);
                if (n == CLEAR_SHOTS) {
                    clearPending[s] = e.actor();
                }
            }
        }
    }

    /** shots of a side in the last {@link #PRESS_WINDOW} minutes */
    private int recent(int s, int minute) {
        int n = 0;
        List<Integer> list = shotMinutes[s];
        for (int i = list.size() - 1; i >= 0 && list.get(i) > minute - PRESS_WINDOW; i--) {
            n++;
        }
        return n;
    }

    /** the ball is dead: a free kick given, a man hurt, a goal (the kick-off to come) */
    private static boolean stoppage(MatchEvent e) {
        switch (e.type()) {
            case GOAL:
            case INJURY:
            case LACE_CUT:
                return true;
            case FOUL:
            case OFFSIDE_APPEAL:
                return e.given();
            default:
                return false;
        }
    }

    private Line goalAgainst(MatchEvent e) {
        int me = mine.ordinal();
        int them = 1 - me;
        int ours = recent(me, e.minute());
        int theirs = recent(them, e.minute());
        Line line;
        if (theirs >= PRESS_MIN && theirs - ours >= PRESS_MARGIN) {
            lastPress = e.minute();
            line = captainLine(e, "cap_live_goal_pressed", MatchEventLevel.KEY, theirs, ours);
        } else if (e.actor() >= 0 && MatchEvent.refTeam(e.actor()) == e.side()
                && shotsByMan.getOrDefault(e.actor(), 0) >= CLEAR_SHOTS - 1) {
            clearPending[them] = -1;
            line = captainLine(e, "cap_live_goal_clear", MatchEventLevel.KEY, man(e.actor()));
        } else {
            line = captainLine(e, "cap_live_goal_against", MatchEventLevel.KEY);
        }
        return line;
    }

    private String whistle(String prefix) {
        int diff = shots[mine.ordinal()] - shots[1 - mine.ordinal()];
        return prefix + (diff >= WHISTLE_MARGIN ? "better" : diff <= -WHISTLE_MARGIN ? "worse" : "even");
    }

    private Line captainLine(MatchEvent e, String token, MatchEventLevel level, Object... args) {
        lastCaptain = e.minute();
        Object[] all = new Object[args.length + 1];
        all[0] = captain;
        System.arraycopy(args, 0, all, 1, args.length);
        return new Line(e.tick(), e.minute(), Voice.CAPTAIN, side, picker.pick(token, e.minute(), all), level);
    }

    /** the trainer on his side's knocks, passengers and men off as they happen; at the break, all fit */
    private void trainer(MatchEvent e, List<Line> out) {
        int m = e.minute();
        if (e.type() == MatchEventType.HALF_TIME) {
            if (!mineHurt) {
                out.add(new Line(e.tick(), m, Voice.TRAINER, side, picker.pick("trainer_half_fit", m),
                        MatchEventLevel.KEY));
            }
            return;
        }
        boolean injury = e.type() == MatchEventType.INJURY;
        if (!injury && e.type() != MatchEventType.LACE_CUT) {
            return;
        }
        Team whose = e.side() != null ? e.side() : MatchEvent.refTeam(e.actor());
        if (whose != mine) {
            return;
        }
        mineHurt = true;
        int severity = injury ? e.severity() : MatchEvent.KNOCK;
        String token;
        MatchEventLevel level;
        if (severity >= MatchEvent.CARRIED_OFF) {
            token = "trainer_off";
            level = MatchEventLevel.KEY;
        } else if (severity == MatchEvent.PASSENGER) {
            token = "trainer_passenger";
            level = MatchEventLevel.KEY;
        } else {
            if (m - lastTrainer < TRAINER_GAP || !knocked.add(e.actor())) {
                return;
            }
            token = "trainer_knock";
            level = MatchEventLevel.EXTENDED;
        }
        lastTrainer = m;
        out.add(new Line(e.tick(), m, Voice.TRAINER, side, picker.pick(token, m, man(e.actor())), level));
    }

    private String man(int ref) {
        String n = ref < 0 || surname == null ? null : surname.apply(ref);
        return n != null ? n : picker.text("voices_unknown_man");
    }
}

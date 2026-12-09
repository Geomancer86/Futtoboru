package com.rndmodgames.futtoboru.match.ecs;

import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.ai.AiParams;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsParams;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;

/**
 * All physics parameters of the match engine in one data class (D14: data, later
 * {@code gamedata/core/engine/physics.json}). Plain public fields with defaults and a no-arg constructor so a JSON
 * reader can fill it; treat an instance as immutable once a {@link MatchWorld} uses it.
 *
 * Defaults are for 1888-89 from docs/data/history/BALL_AND_KIT_PHYSICS.md (BKP). Confidence as in that doc:
 * H measured/primary, M one good secondary source, D design estimate (tune in calibration E-20).
 */
public final class PhysicsParams {

    // ---- clock (D22: 30 Hz bodies, 60 Hz ball, 10 Hz AI) ----------------------------------------------------------

    /**
     * The tick rate every count of ticks in these parameters is tuned at (armTicks, reactionTicks, stumbleTicks...):
     * at another rate ({@link TickProfile}, E-19d) each is read through {@link #ticks(int)} so it keeps its time.
     */
    public static final int REFERENCE_HZ = 30;
    /** The think rate per-think chances are tuned at (10 Hz: every 3rd tick at 30 Hz). */
    public static final double REFERENCE_THINK_HZ = 10.0;

    /**
     * True when a player whose staggered phase is {@code r} (0 .. every-1: {@code (tick + player) % every}) thinks
     * this tick: {@code thinks} times in every {@code every} ticks, evenly. With one think a cycle: {@code r == 0}.
     */
    public static boolean thinksAt(int r, int every, int thinks) {
        return thinks == 1 ? r == 0 : (r * thinks) % every < thinks;
    }

    /** Simulation ticks per second (D22). */
    public int tickHz = 30;
    /** Ball integration substeps per tick: 2 = 60 Hz (D22). */
    public int ballSubsteps = 2;
    /** Instants per tick the ball is offered to reach; 0 = automatic ({@link #reachSamples()}). */
    public int reachSamplesPerTick = 0;
    /** AI thinks every N ticks: 3 = 10 Hz (D22). */
    public int thinkEveryTicks = 3;
    /**
     * E-19d: thinks per player in every {@link #thinkEveryTicks} ticks, spread evenly (1 at 30 Hz; 2 every 3 ticks
     * keeps 10 Hz at 15 Hz).
     */
    public int thinksPerCycle = 1;

    // ---- environment -----------------------------------------------------------------------------------------------

    /** Standard gravity, m/s^2 (H). */
    public double gravity = 9.81;
    /** Air density, kg/m^3: ISA sea level, 15 C (H). A cold winter day is ~1.27; from temperature later. */
    public double airDensity = 1.225;
    /**
     * ECS-WIND: share of the wind's speed the ball in flight feels as moving air (drag on the velocity relative to
     * it): placeholder (D30), kept low so the wind drifts a lofted ball a few yards, not the whole ground, until CAL-01
     * weighs it. 0 turns the wind off. At 0.5 the windy days took the robust E-20 run from 4.49 to 4.67 goals a game
     * (band 4.45 +- 0.25), so it starts at 0.35.
     */
    public double windDriftShare = 0.35;
    /**
     * PITCH-01b: a sloping ground. A man running straight downhill reaches {@code 1 + slopeRunGain * grade} of his top
     * speed (uphill {@code 1 - ...}); a shot struck straight downhill leaves the foot {@code 1 + slopeShotGain * grade}
     * as hard (along the slope's cosine in between). With the steepest fall in the ground file (1.5 m over 112 yd,
     * grade ~0.015) that is ~2 % in running and ~1.5 % in a shot. Placeholders (D30) until a sourced figure; 0 turns
     * the slope off.
     */
    public double slopeRunGain = 1.5, slopeShotGain = 1.0;
    /**
     * A-10 wind (FUT-03, option C, wind first): slow gusts on top of the day's wind. The speed the ball feels is the
     * base times {@code 1 + windGustShare * (0.6 sin(2 pi t / windGustPeriodAS + a) + 0.4 sin(2 pi t / windGustPeriodBS
     * + b))}, the phases drawn once on the match's {@code "weather"} fork. The kicker allows for the day's wind (the
     * launch solver flies it), not for the gust. Placeholder (D30): 0 turns gusts off.
     */
    public double windGustShare = 0.3, windGustPeriodAS = 19, windGustPeriodBS = 53;

    // ---- ball (BKP §1) -------------------------------------------------------------------------------------------

    /** Radius, m: 27-28 in circumference = 10.9-11.3 cm (H, Laws 1872/1883); mid value (D). BKP §1.2. */
    public double ballRadiusM = 0.111;
    /** Dry mass, kg: no rule in 1888-89, 13-15 oz = 369-425 g from 1889 (H); mid value 400 g (D). BKP §1.2. */
    public double ballDryMassKg = 0.400;
    /**
     * Drag coefficient (D: no period measurement; a modern ball is ~0.45 below and ~0.2 above the drag crisis; a
     * stitched leather case with a lace sits between).
     */
    public double ballDragCoefficient = 0.30;
    /**
     * Magnus lift slope: lift coefficient per unit spin parameter (r*omega/v), so the curl force is
     * {@code 0.5 * rho * A * r * slope * omega * v} (D: wind-tunnel studies of modern balls give ~0.8-1.2 at low spin).
     */
    public double ballMagnusLiftSlope = 1.0;
    /** Spin lost per second in the air, share (D). */
    public double ballSpinDecayAirPerS = 0.05;
    /** Spin lost per second while rolling, share (D). */
    public double ballSpinDecayGroundPerS = 2.0;
    /** Water uptake ceiling, share of dry mass: +55.8 % for a laced uncoated leather ball (H, PH-25). BKP §1.3. */
    public double ballWaterUptakeMax = 0.56;
    /** Soak time constant at full submersion, minutes: 90 % of the ceiling in 90 min (D fit to PH-25). BKP §1.3. */
    public double ballUptakeTauMin = 39.0;
    /** Restitution multiplier of a saturated ball vs a dry one (D). BKP §1.4. */
    public double ballWetRestitutionScale = 0.875;
    /** Restitution of the ball on a rigid surface (steel, posts, bar), dry (D: 0.75-0.85). BKP §1.4. For E-12. */
    public double ballRestitutionRigid = 0.80;
    /** Below this downward speed (m/s) a bounce becomes a roll (D). */
    public double ballRollThresholdMps = 0.5;
    /**
     * Base rolling resistance on firm turf: deceleration = coefficient * g * surface factor (D: no historical data,
     * BKP §1.4 "tune in calibration"; 0.1 rolls a 10 m/s ball ~51 m).
     */
    public double ballRollingResistance = 0.10;

    // ---- kick (BKP §1.5) ----------------------------------------------------------------------------------------

    /** Effective foot + boot mass in a kick, kg (D, ~1.2 kg). BKP §1.5. */
    public double footEffectiveMassKg = 1.2;
    /** Foot-ball restitution in a kick (D: not in BKP; ~0.5 in modern kick studies, untested for leather). */
    public double footKickRestitution = 0.5;

    // ---- surfaces (BKP §1.4 and §3: pitch.restitution, pitch.rollDrag) ---------------------------------------------

    /** Firm turf: e 0.63 (BKP §3, FIFA turf band 0.55-0.71, M), roll drag x1. */
    public SurfaceParams dry = new SurfaceParams(0.63, 0.80, 1.0);
    /** Heavy soft pitch: e 0.45 (D, 0.40-0.50), roll drag x2 (D). */
    public SurfaceParams wet = new SurfaceParams(0.45, 0.70, 2.0);
    /** Mud / standing water: e 0.30 (D, 0.25-0.35), roll drag x3.5 (D, x2-x4); the ball "holds up". */
    public SurfaceParams muddy = new SurfaceParams(0.30, 0.55, 3.5);
    /** Hard / frozen ground: e 0.78 (D, 0.75-0.80), roll drag x0.5 (D: runs on). */
    public SurfaceParams frozen = new SurfaceParams(0.78, 0.92, 0.5);

    /** Bounce and roll of one surface. */
    public static final class SurfaceParams {
        /** Coefficient of restitution of a dry ball on this ground (vertical speed kept by a bounce). */
        public double restitution;
        /** Share of horizontal speed (and spin) kept by a bounce (D: no data; tune). */
        public double bounceKeep;
        /** Multiplier on {@link PhysicsParams#ballRollingResistance}. */
        public double rollDrag;

        public SurfaceParams() {
        }

        public SurfaceParams(double restitution, double bounceKeep, double rollDrag) {
            this.restitution = restitution;
            this.bounceKeep = bounceKeep;
            this.rollDrag = rollDrag;
        }
    }

    // ---- player bodies (E-13, §3.3) --------------------------------------------------------------------------------

    /** Locomotion, stamina, contacts, injuries, physique by position, grip per surface and sole. */
    public BodyParams body = new BodyParams();

    // ---- ball actions (E-14, §4.1) ---------------------------------------------------------------------------------

    /** Reach, control, kicks, input noise, headers and lace, keeper handling and carrying, throws. */
    public ActionParams action = new ActionParams();

    // ---- player AI (E-15, §4.1) ----------------------------------------------------------------------------------

    /** Perception noise and delay, utility weights by style, keeper release. */
    public AiParams ai = new AiParams();

    // ---- laws and officials (E-16, §4.2) ---------------------------------------------------------------------------

    /** The Laws of the season (offside, officials, penalties, keeper handling and protection, restarts). */
    public RulesProfile rules = RulesProfile.season1888();

    /** Officials' placement, perception and partisanship; appeal and restart tuning. */
    public LawsParams laws = new LawsParams();

    // ---- voices on the pitch (B-19, MATCH_VOICES) --------------------------------------------------------------------

    /** Shouts, hearing in the crowd's noise, the captain's relay, appeals heard and the crowd's pressure, bench orders. */
    public com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams voice =
            new com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams();

    /** The parameters of a surface. */
    public SurfaceParams surface(Surface s) {
        switch (s) {
            case DRY:
                return dry;
            case WET:
                return wet;
            case MUDDY:
                return muddy;
            case FROZEN:
                return frozen;
            default:
                throw new IllegalArgumentException(String.valueOf(s));
        }
    }

    /** A copy whose top-level fields are those of this one; nested parameter objects are shared (do not mutate). */
    public PhysicsParams copy() {
        return shallow(this, new PhysicsParams());
    }

    private static <T> T shallow(T from, T to) {
        try {
            for (java.lang.reflect.Field f : from.getClass().getFields()) {
                if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.set(to, f.get(from));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return to;
    }

    /**
     * A copy with the era's Laws and ball (F-05): rules from {@link RulesProfile#fromEra}, ball dry mass (g to kg),
     * radius, soak, restitution and lace, and the shin pad injury scale. Nested objects changed are copied first.
     */
    public PhysicsParams withEra(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved era, int seasonStartYear) {
        PhysicsParams p = copy();
        p.rules = RulesProfile.fromEra(era, seasonStartYear);
        p.ballRadiusM = era.getDouble("ball.radiusM");
        p.ballDryMassKg = legalBallMassG(era) / 1000.0;
        p.ballWaterUptakeMax = era.getDouble("ball.waterUptakeMax");
        p.ballUptakeTauMin = era.getDouble("ball.uptakeTauMin");
        p.ballRestitutionRigid = era.getDouble("ball.restitution");
        p.ballWetRestitutionScale = era.getDouble("ball.wetRestitutionScale");
        p.action = shallow(action, new ActionParams());
        p.action.laced = era.getBoolean("ball.laced");
        p.action.laceStrikeShare = era.getDouble("ball.laceStrikeShare");
        p.body = shallow(body, new BodyParams());
        p.body.shinPadInjuryScale = era.getDouble("kit.shinPadInjuryScale");
        p.voice = shallow(voice, new com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams());
        p.voice.benchOrders = era.getInt("rules.benchOrders"); // B-19 V9: what the bench may order in play
        p.laws = laws.copy();
        p.laws.penaltyAwardShare = era.getDouble("rules.penaltyAwardShare"); // CAL-E: intentional fouls only (1891)
        // TAC66-08: the referee takes a time-waster's name where the era does (dated data; a pack without it: never)
        p.laws.timeWastingCaution = era.has("rules.timeWastingCaution") && era.getBoolean("rules.timeWastingCaution");
        return p.validate();
    }

    /**
     * RULE-EFF1: the ball's dry mass on the day, grams: {@code ball.massDryG} held inside the Laws' limits
     * {@code ball.massMinG} .. {@code ball.massMaxG} (13-15 oz = 369-425 g from IFAB 1889, 14-16 oz from 1937; 0 = no
     * limit, as in 1888-89). The 400 g ball of the day was already inside the 1889 limits, so it plays the same; a pack
     * with a lighter or heavier ball is brought to the limit.
     */
    public static double legalBallMassG(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved era) {
        double g = era.getDouble("ball.massDryG");
        double min = era.has("ball.massMinG") ? era.getDouble("ball.massMinG") : 0;
        double max = era.has("ball.massMaxG") ? era.getDouble("ball.massMaxG") : 0;
        if (min > 0 && g < min) {
            g = min;
        }
        if (max > 0 && g > max) {
            g = max;
        }
        return g;
    }

    /** Seconds per simulation tick. */
    public double tickSeconds() {
        return 1.0 / tickHz;
    }

    /** A copy on another clock (E-19d); nested parameter objects are shared. */
    public PhysicsParams withTicks(TickProfile profile) {
        PhysicsParams p = copy();
        p.tickHz = profile.tickHz();
        p.ballSubsteps = profile.ballSubsteps();
        p.thinkEveryTicks = profile.thinkEveryTicks();
        p.thinksPerCycle = profile.thinksPerCycle();
        return p.validate();
    }

    /**
     * A copy with calibration values set by path (E-19d: a tick profile calibrated on its own, D14), e.g.
     * {@code "ai.shotRangeM" -> 25.0}; nested parameter objects are copied first. Unknown paths throw.
     */
    public PhysicsParams withTuning(java.util.Map<String, Double> tuning) {
        if (tuning == null || tuning.isEmpty()) {
            return this;
        }
        PhysicsParams p = copy();
        p.body = shallow(body, new BodyParams());
        p.action = shallow(action, new ActionParams());
        p.ai = shallow(ai, new AiParams());
        p.laws = shallow(laws, new LawsParams());
        p.voice = shallow(voice, new com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams());
        // CAL-D: the ball's surfaces too, so a tuned "wet.rollDrag" never writes into the parameters it was copied from
        p.dry = shallow(dry, new SurfaceParams());
        p.wet = shallow(wet, new SurfaceParams());
        p.muddy = shallow(muddy, new SurfaceParams());
        p.frozen = shallow(frozen, new SurfaceParams());
        for (java.util.Map.Entry<String, Double> e : tuning.entrySet()) {
            set(p, e.getKey(), e.getValue());
        }
        return p.validate();
    }

    /** E-19e: a copy with the AI's perception and decision rates by distance to the ball (see {@code AiParams}). */
    public PhysicsParams withAiBands(double[] withinM, int[] every) {
        PhysicsParams p = copy();
        p.ai = shallow(ai, new AiParams());
        p.ai.bandWithinM = withinM.clone();
        p.ai.bandEvery = every.clone();
        return p.validate();
    }

    private static void set(PhysicsParams p, String path, double value) {
        try {
            Object target = p;
            String[] parts = path.split("\\.");
            for (int i = 0; i < parts.length - 1; i++) {
                target = target.getClass().getField(parts[i]).get(target);
            }
            java.lang.reflect.Field f = target.getClass().getField(parts[parts.length - 1]);
            if (f.getType() == double.class) {
                f.setDouble(target, value);
            } else if (f.getType() == int.class && value == Math.rint(value)) {
                f.setInt(target, (int) value);
            } else {
                throw new IllegalArgumentException("tuning " + path + ": not a number field");
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalArgumentException("tuning " + path + " = " + value + ": " + e.getMessage(), e);
        }
    }

    /**
     * A count of ticks tuned at {@link #REFERENCE_HZ}, at this tick rate: the same time, rounded, at least one tick
     * when it was any. Exactly {@code ticksAt30} at 30 Hz, so the watched profile keeps every bit.
     */
    public int ticks(int ticksAt30) {
        if (tickHz == REFERENCE_HZ || ticksAt30 <= 0) {
            return ticksAt30;
        }
        return (int) Math.max(1, Math.round(ticksAt30 * (double) tickHz / REFERENCE_HZ));
    }

    /** A rate per tick tuned at {@link #REFERENCE_HZ} (e.g. extra down ticks per m/s), at this tick rate. */
    public double ticks(double ticksAt30) {
        return tickHz == REFERENCE_HZ ? ticksAt30 : ticksAt30 * tickHz / REFERENCE_HZ;
    }

    /**
     * A chance per think tuned at {@link #REFERENCE_THINK_HZ}, at this think rate: the same chance per second
     * ({@code 1 - (1 - p)^(10 / thinkHz)}). Unchanged at 10 Hz.
     */
    public double perThink(double chanceAt10Hz) {
        double thinkHz = tickHz * thinksPerCycle / (double) thinkEveryTicks;
        if (thinkHz == REFERENCE_THINK_HZ || chanceAt10Hz <= 0 || chanceAt10Hz >= 1) {
            return chanceAt10Hz;
        }
        return 1 - StrictMath.pow(1 - chanceAt10Hz, REFERENCE_THINK_HZ / thinkHz);
    }

    /**
     * Instants per tick at which a ball in flight is offered to the players' reach (E-19d): one at 30 Hz or faster;
     * at a coarser tick, the 30 Hz instants inside it, so a fast ball cannot skip through a man's reach between ticks.
     */
    public int reachSamples() {
        if (reachSamplesPerTick > 0) {
            return reachSamplesPerTick;
        }
        return tickHz >= REFERENCE_HZ ? 1 : (int) Math.round(REFERENCE_HZ / (double) tickHz);
    }

    /** Throws on values the engine cannot run with. Returns this. */
    public PhysicsParams validate() {
        require(tickHz > 0 && ballSubsteps > 0 && thinkEveryTicks > 0, "tick rates must be positive");
        require(thinksPerCycle > 0 && thinksPerCycle <= thinkEveryTicks, "thinks per cycle");
        require(gravity > 0 && airDensity >= 0, "gravity/air");
        require(windDriftShare >= 0 && windDriftShare <= 1, "wind drift share");
        require(slopeRunGain >= 0 && slopeRunGain <= 5 && slopeShotGain >= 0 && slopeShotGain <= 5, "slope gains");
        require(windGustShare >= 0 && windGustShare < 1 && windGustPeriodAS > 0 && windGustPeriodBS > 0, "wind gusts");
        require(ballRadiusM > 0 && ballDryMassKg > 0, "ball size/mass");
        require(ballDragCoefficient >= 0 && ballMagnusLiftSlope >= 0, "ball aero");
        require(ballWaterUptakeMax >= 0 && ballUptakeTauMin > 0, "ball soak");
        require(ballWetRestitutionScale > 0 && ballWetRestitutionScale <= 1, "wet restitution scale");
        require(ballRollThresholdMps >= 0 && ballRollingResistance >= 0, "roll");
        require(footEffectiveMassKg > 0 && footKickRestitution >= 0 && footKickRestitution <= 1, "kick");
        for (Surface s : Surface.values()) {
            SurfaceParams p = surface(s);
            require(p != null && p.restitution >= 0 && p.restitution < 1 && p.bounceKeep >= 0 && p.bounceKeep <= 1
                    && p.rollDrag >= 0, "surface " + s);
        }
        require(body != null, "body params");
        body.validate();
        require(action != null, "action params");
        action.validate();
        require(ai != null, "ai params");
        ai.validate();
        require(rules != null, "rules profile");
        require(laws != null, "laws params");
        laws.validate();
        require(voice != null, "voice params");
        voice.validate();
        return this;
    }

    private static void require(boolean ok, String what) {
        if (!ok) {
            throw new IllegalArgumentException("invalid physics params: " + what);
        }
    }
}

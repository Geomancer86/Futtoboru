package com.rndmodgames.futtoboru.match.ecs.body;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * Locomotion (E-13, §3.3): steers every body toward its {@link MoveCommand} velocity within its limits, once per
 * tick.
 *
 * <ul>
 * <li><b>Speed:</b> top speed from the athlete, x surface speed factor, x boots (wet boots are heavier), x stamina and
 * reserve, x injury. Acceleration falls linearly to 15 % at top speed; braking is harder than accelerating.</li>
 * <li><b>Grip:</b> forward and sideways acceleration are both capped at grip x g, grip = surface x sole (bars dig in
 * on a heavy pitch, skate on frozen ground). Sideways: a turn at speed v needs v·ω ≤ grip·g.</li>
 * <li><b>Turn:</b> the athlete's turn rate falls with (v/top)^2; a target behind him is reached by braking while
 * turning (speed target x cos of the angle still to turn).</li>
 * <li><b>Stamina:</b> above the aerobic level (v/top)^2 drains short-term stamina, below it refills; every step
 * drains the match reserve; drain x surface fatigue x boots.</li>
 * <li>A body on the ground slides to a stop; a stumbling one has half its limits; an injured one has reduced limits;
 * one that is off lies still where he fell and, once the pitch is set, is helped off beyond the nearest touchline after
 * {@link BodyParams#carryOffSeconds} (E-21-PUSH).</li>
 * </ul>
 * No allocation per tick: heading is a unit vector, turned with a short series ({@link #sinSmall}); StrictMath.atan2
 * only (on JDK 17 StrictMath.sin/cos allocate during argument reduction), and since E-19b-5 only when a turn is within
 * 1e-6 of the tick's limit (otherwise a cosine test decides, with the same outcome).
 */
public final class LocomotionSystem extends EntitySystem implements SimSystem {

    private static final double TWO_PI = 2 * StrictMath.PI;
    private static final Studs[] STUDS = Studs.values();


    private final MatchWorld world;
    private final BodyParams p;
    private final double g;
    private final double dt;
    private final int carryOffTicks;
    /** B-01: a dive's flight and getting up, in ticks. */
    private final int diveFlightTicks;
    private final int diveRecoverTicks;
    /** B-04: a tackle's lunge, in ticks. */
    private final int lungeTicks;
    private PitchGeometry pitch;
    /** A-09: the movers' shared roster slice (Contact and Laws read the same one); no mapper lookups per tick. */
    private MatchRoster.Slice entities;
    /** ENG-PERF1 (A-08): grip x g per sole on a uniform pitch, filled once per tick (no per-body lookup). */
    private final double[] uniformGrip = new double[Studs.values().length];

    public LocomotionSystem(MatchWorld world) {
        super(SystemPriority.LOCOMOTION);
        this.world = world;
        this.p = world.params().body;
        this.g = world.params().gravity;
        this.dt = world.tickSeconds();
        this.carryOffTicks = (int) Math.ceil(p.carryOffSeconds / dt);
        this.diveFlightTicks = Math.max(1, (int) Math.round(p.diveFlightS / dt));
        this.diveRecoverTicks = (int) Math.round(p.diveRecoverS / dt);
        this.lungeTicks = world.params().ticks(world.params().action.tackleLungeTicks);
    }

    /** PITCH-01b: top speed gained per unit of downhill heading along x (gain x grade; 0: a level ground). */
    private double slopeRun;

    /**
     * PITCH-01b: the ground falls {@code grade} m per m toward the EAST goal (negative: WEST). A man running downhill
     * reaches a little more of his top speed, uphill a little less ({@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#slopeRunGain}).
     */
    public void setSlope(double grade) {
        this.slopeRun = world.params().slopeRunGain * grade;
    }

    public double slopeRun() {
        return slopeRun;
    }

    /** The pitch, so a man injured off can be helped off beyond the touchline; without it he lies where he fell. */
    public void setPitch(PitchGeometry pitch) {
        if (pitch == null) {
            throw new IllegalArgumentException("pitch");
        }
        this.pitch = pitch;
    }

    /** The bodies this system moves: body, athlete, kit, injury and command. */
    public static Family family() {
        return Families.all(BodyComponent.class, AthleteComponent.class, KitComponent.class, InjuryComponent.class,
                MoveCommand.class);
    }

    @Override
    public void addedToEngine(Engine engine) {
        entities = world.roster().slice(family());
    }

    @Override
    public void update(float ignoredFrameDelta) {
        PitchConditions pitch = world.pitch();
        double wetness = pitch.wetness();
        // A-08: on a uniform pitch the surface (and grip per sole) is the same under every body: look it up once.
        BodyParams.SurfaceBody uniform = null;
        if (pitch instanceof UniformPitch u) {
            uniform = p.surface(u.surface());
            for (Studs s : STUDS) { // cached: values() clones an array each tick when the JIT does not elide it
                uniformGrip[s.ordinal()] = uniform.grip(s) * g;
            }
        }
        int n = entities.refresh();
        BodyComponent[] body = entities.body;
        AthleteComponent[] athlete = entities.athlete;
        KitComponent[] kit = entities.kit;
        InjuryComponent[] injury = entities.injury;
        MoveCommand[] move = entities.move;
        for (int i = 0; i < n; i++) {
            step(body[i], athlete[i], kit[i], injury[i], move[i], pitch, wetness, uniform);
        }
    }

    private void step(BodyComponent b, AthleteComponent a, KitComponent kit, InjuryComponent inj, MoveCommand cmd,
            PitchConditions conditions, double wetness, BodyParams.SurfaceBody uniform) {
        b.prevX = b.x;
        b.prevY = b.y;
        kit.soak(wetness, dt);
        b.massKg = b.bodyMassKg + kit.carriedMassKg();
        inj.tick();
        if (inj.isOff()) {
            b.vx = 0;
            b.vy = 0;
            b.diveTicks = 0;
            b.diveRecoverTicks = 0;
            b.lungeTicks = 0;
            cmd.dive = false;
            cmd.lunge = false;
            if (!inj.carriedOff && ++inj.offTicks >= carryOffTicks && pitch != null) {
                carryOff(b, inj);
            }
            return;
        }
        BodyParams.SurfaceBody ground;
        double grip;
        if (uniform != null) {
            ground = uniform;
            grip = uniformGrip[kit.studs.ordinal()];
        } else {
            ground = p.surface(conditions.surfaceAt(b.x, b.y));
            grip = ground.grip(kit.studs) * g;
        }
        double excess = kit.pairExcessKg(p);
        double limit = inj.limitFactor(p);
        double v = Math.sqrt(b.vx * b.vx + b.vy * b.vy);

        if (b.downTicks > 0 || b.diveRecoverTicks > 0) {
            if (b.downTicks > 0) {
                b.downTicks--;
                b.diveTicks = 0; // knocked down in the air: the dive is over
                b.diveRecoverTicks = 0;
            } else {
                b.diveRecoverTicks--; // B-01: getting up after a dive
            }
            cmd.dive = false;
            cmd.lunge = false;
            b.lungeTicks = 0;
            double keep = Math.max(0, 1 - p.groundFrictionPerS * dt);
            b.vx *= keep;
            b.vy *= keep;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            stamina(a, v * keep, ground, excess);
            return;
        }

        if (b.diveTicks > 0) {
            // B-01: in the air, committed: he flies on, then lands and slides
            cmd.dive = false;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            if (--b.diveTicks == 0) {
                b.vx *= p.diveLandKeep;
                b.vy *= p.diveLandKeep;
                b.diveRecoverTicks = diveRecoverTicks;
            }
            stamina(a, v, ground, excess);
            return;
        }
        if (b.lungeTicks > 0) {
            // B-04: lunging, committed: he runs on at the launch velocity (ActionSystem ends it when he plays the ball)
            cmd.lunge = false;
            b.lungeTicks--;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            stamina(a, v, ground, excess);
            return;
        }
        if (cmd.lunge) {
            cmd.lunge = false;
            double wanted = Math.sqrt(cmd.targetVx * cmd.targetVx + cmd.targetVy * cmd.targetVy);
            if (b.stumbleTicks == 0 && wanted > 1e-9) {
                double dx = cmd.targetVx / wanted;
                double dy = cmd.targetVy / wanted;
                double launch = lerp(p.lungeSpeedMin, p.lungeSpeedMax, a.agility01(p)) * ground.speedFactor * limit
                        * (1 - p.biteLunge * a.tired(p)); // FATIGUE-BITE: a tired man's lunge is slower
                double along = b.vx * dx + b.vy * dy;
                double vl = Math.max(launch, along);
                b.vx = dx * vl;
                b.vy = dy * vl;
                b.lungeTicks = lungeTicks;
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                stamina(a, vl, ground, excess);
                return;
            }
        }
        if (cmd.dive) {
            cmd.dive = false;
            double wanted = Math.sqrt(cmd.targetVx * cmd.targetVx + cmd.targetVy * cmd.targetVy);
            if (a.isKeeper() && b.stumbleTicks == 0 && wanted > 1e-9) {
                double dx = cmd.targetVx / wanted;
                double dy = cmd.targetVy / wanted;
                double launch = lerp(p.diveSpeedMin, p.diveSpeedMax, a.agility01(p)) * ground.speedFactor * limit;
                double along = b.vx * dx + b.vy * dy;
                double vd = Math.max(launch, along);
                b.vx = dx * vd;
                b.vy = dy * vd;
                b.diveTicks = diveFlightTicks;
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                stamina(a, vd, ground, excess);
                return;
            }
        }

        double vMax = a.topSpeed * ground.speedFactor * (1 - p.topSpeedPerBootKg * excess)
                * lerp(p.speedAtEmptyStamina, 1, a.stamina) * lerp(p.speedAtEmptyReserve, 1, a.reserve) * limit;
        double accel = Math.min(a.accel * (1 - p.accelPerBootKg * excess) * lerp(p.accelAtEmptyStamina, 1, a.stamina)
                * limit, grip);
        double decel = Math.min(a.decel * limit, grip);
        double turn = a.turnRate(v);
        if (b.stumbleTicks > 0) {
            b.stumbleTicks--;
            vMax *= 0.5;
            accel *= 0.5;
            turn *= 0.5;
        }
        if (v > 0.1) {
            turn = Math.min(turn, grip / v); // sideways grip: v * omega <= grip * g
        }

        // Heading as a unit vector: StrictMath.sin/cos allocate on this JDK (argument reduction), atan2 does not.
        double hx;
        double hy;
        if (v > 1e-6) {
            hx = b.vx / v;
            hy = b.vy / v;
        } else {
            hx = b.fx;
            hy = b.fy;
        }
        double wanted = Math.sqrt(cmd.targetVx * cmd.targetVx + cmd.targetVy * cmd.targetVy);
        if (slopeRun != 0 && wanted > 1e-9) {
            vMax *= 1 + slopeRun * (cmd.targetVx / wanted); // PITCH-01b: downhill is a shade quicker, uphill slower
        }
        double speedTarget = Math.min(wanted, vMax);
        if (wanted > 1e-9) {
            double dx = cmd.targetVx / wanted;
            double dy = cmd.targetVy / wanted;
            double cross = hx * dy - hy * dx;
            double dot = hx * dx + hy * dy;
            double maxTurn = Math.min(turn * dt, MAX_TURN_PER_TICK);
            double step = turnStep(cross, dot, maxTurn);
            if (Double.isNaN(step)) {
                hx = dx;
                hy = dy;
            } else {
                double c = cosSmall(step);
                double s = sinSmall(step);
                double rx = hx * c - hy * s;
                double ry = hx * s + hy * c;
                double n = Math.sqrt(rx * rx + ry * ry);
                hx = rx / n;
                hy = ry / n;
            }
            speedTarget *= Math.max(0, hx * dx + hy * dy); // brake for what is still to turn
        }
        if (v < speedTarget) {
            double a01 = Math.max(0.15, 1 - v / vMax);
            v = Math.min(speedTarget, v + accel * a01 * dt);
        } else {
            v = Math.max(speedTarget, v - decel * dt);
        }
        if (hx != b.fx || hy != b.fy) {
            b.turn(hx, hy); // the angle (atan2) only when read: E-19c
        }
        b.vx = v * hx;
        b.vy = v * hy;
        b.x += b.vx * dt;
        b.y += b.vy * dt;
        stamina(a, v, ground, excess);
    }

    /** Helped off: laid down beyond the nearest touchline, level with where he fell (E-21-PUSH). */
    private void carryOff(BodyComponent b, InjuryComponent inj) {
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        b.x = b.x < -hl ? -hl : (b.x > hl ? hl : b.x);
        b.y = (b.y >= 0 ? 1 : -1) * (hw + p.carryOffBeyondTouchlineM);
        b.prevX = b.x;
        b.prevY = b.y;
        inj.carriedOff = true;
    }

    private void stamina(AthleteComponent a, double v, BodyParams.SurfaceBody ground, double bootExcess) {
        double rel = v / a.topSpeed;
        double power = rel * rel;
        double fatigue = ground.fatigueFactor * (1 + p.fatiguePerBootKg * bootExcess);
        double aer = p.aerobicPowerShare;
        if (power > aer) {
            a.stamina -= p.sprintDrainPerS * (power - aer) / (1 - aer) * fatigue / a.capacity * dt;
        } else {
            a.stamina += p.recoverPerS * a.recovery * (1 - power / aer) * (0.5 + 0.5 * a.reserve) * dt;
        }
        a.stamina = a.stamina < 0 ? 0 : (a.stamina > 1 ? 1 : a.stamina);
        a.reserve = Math.max(0, a.reserve - p.reserveDrainPerS * power * fatigue / a.recovery * dt * a.drainScale);
    }

    /** Largest turn in one tick, rad: keeps the series below exact to ~1e-8 even at low tick rates. */
    private static final double MAX_TURN_PER_TICK = StrictMath.PI / 2;
    /**
     * E-19b-5: half-width of the band round cos(maxTurn) where the turn test falls back to atan2. Far above the error
     * of {@link #cosSmall} (~1e-8 at pi/2) and of the unit vectors, so outside it the cosine test and atan2 agree.
     */
    private static final double TURN_EDGE = 1e-6;

    /** sin(x) for |x| <= pi/2 by its Taylor series to x^13: plain arithmetic, same bits everywhere, no allocation. */
    static double sinSmall(double x) {
        double x2 = x * x;
        return x * (1 - x2 / 6 * (1 - x2 / 20 * (1 - x2 / 42 * (1 - x2 / 72 * (1 - x2 / 110 * (1 - x2 / 156))))));
    }

    /** cos(x) for |x| <= pi/2 by its Taylor series to x^14. */
    static double cosSmall(double x) {
        double x2 = x * x;
        return 1 - x2 / 2 * (1 - x2 / 12 * (1 - x2 / 30 * (1 - x2 / 56 * (1 - x2 / 90 * (1 - x2 / 132 * (1 - x2
                / 182))))));
    }

    /**
     * The turn of this tick from heading h toward unit direction d ({@code cross} = h x d, {@code dot} = h . d): NaN
     * when the angle still to turn, {@code atan2(cross, dot)}, is within +-maxTurn (face d at once), else +-maxTurn
     * with that angle's sign.
     * E-19b-5: decided by comparing dot (the cosine of the angle) with cos(maxTurn); StrictMath.atan2 only in a band of
     * {@link #TURN_EDGE} round that limit, so the outcome is the one atan2 gives, bit for bit, at a fraction of the cost.
     */
    static double turnStep(double cross, double dot, double maxTurn) {
        // |atan2(cross, dot)| <= |cross| / dot for dot > 0: well inside maxTurn, no need for the angle itself
        if (dot > 0 && Math.abs(cross) <= 0.99 * maxTurn * dot) {
            return Double.NaN;
        }
        double cosMax = cosSmall(maxTurn);
        if (dot > cosMax + TURN_EDGE) {
            return Double.NaN;
        }
        if (dot < cosMax - TURN_EDGE) {
            return Math.copySign(maxTurn, cross); // atan2's sign is that of cross (+-0 with dot < 0 gives +-pi)
        }
        double delta = StrictMath.atan2(cross, dot); // signed angle still to turn
        if (delta <= maxTurn && delta >= -maxTurn) {
            return Double.NaN;
        }
        return delta > 0 ? maxTurn : -maxTurn;
    }

    /** Angle in [-pi, pi). */
    static double wrap(double angle) {
        return angle - TWO_PI * Math.floor((angle + StrictMath.PI) / TWO_PI);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}

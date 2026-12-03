package com.rndmodgames.futtoboru.match.ecs.voice;

/**
 * Tuning of the voices on the pitch (FUT-03 B-19, docs/design/MATCH_VOICES.md): shouts, hearing in the crowd's noise,
 * the captain's relay of the side's phase, appeals heard by the officials and the crowd's pressure on them, and the
 * bench orders of the era. Plain public fields with defaults (D14), part of
 * {@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#voice}. Every number is a placeholder (D30) until CAL-C.
 * With {@link #enabled} false the world is untouched: no voice state, no noise field, the match as before B-19.
 */
public final class VoiceParams {

    /** The whole layer (V10 flips it on). */
    public boolean enabled = true;

    // ---- ranges (metres) and hearing ----------------------------------------------------------------------------------

    /** Base range of a call, of the keeper's call (a trained voice), of the captain's order and of an appeal. */
    public double callRangeM = 25, keeperRangeM = 40, captainRangeM = 35, appealRangeM = 50;
    /** An appeal nobody heard is shouted once more, louder (team-mates join in): its range times this. */
    public double appealRepeatGain = 1.5;
    /** Range = base x bonus / (1 + noise x noiseFactor). */
    public double noiseFactor = 1.0;
    /** heard = range / distance: understood from 1, confused from this floor, lost below. */
    public double confusedFloor = 0.6;
    /** Extra delay of a confused shout, ticks at 30 Hz. */
    public int confusedDelayTicks = 9;
    /** Chance a confused "man on!" names the wrong man (the nearest team-mate of the true one). */
    public double misreadChance = 0.5;
    /** Home side's calls: 1 + homeCallGain x familiarity (they know the ground's din). */
    public double homeCallGain = 0.1, familiarity = 0.5;

    // ---- the catalogue ------------------------------------------------------------------------------------------------

    /**
     * Chance per think that a man whose beliefs justify a call makes it (times 0.5 + his teamwork). CAL-C (placeholder
     * D30): the data's clock (engine/ticks.json) plays emitChance 0.02, cooldownTicks 2700 and holdTicks 240 (with
     * orderGapTicks 3600): ~430 shouts a match, ~115 in 24 min, from ~5 500 (the design's 60-120); fewer calls held
     * longer keep the calls' weight on the play.
     */
    public double emitChance = 0.2;
    /** Least ticks (30 Hz) between two calls of one kind by one side, and between two calls of one man. */
    public int cooldownTicks = 90;
    /** How long a heard call holds in the hearer's mind, ticks (30 Hz). */
    public int holdTicks = 45;
    /** A team-mate this close to the carrier, unseen by him, is worth a "man on!", m. */
    public double manOnM = 6;
    /** ... and running at the carrier at least this fast, m/s. */
    public double closingMps = 1.5;
    /** No opponent within this of the carrier: "time!", m. */
    public double timeM = 8;
    /** "Here!": nobody within this of the caller, and the carrier between these distances, m. */
    public double hereFreeM = 6, hereMinM = 8, hereMaxM = 35;
    /** "Shoot!": the carrier within this of the goal, m. */
    public double shootM = 25;
    /** "Keeper's!": the loose ball within this of the keeper, m; "Mine!": within this of the caller, m. */
    public double keeperCallM = 14, mineM = 12;
    /** The last toucher has the ball at his feet while it is this close to him, m (else it is loose). */
    public double carrierM = 2.5;
    /** A man farther than this from the carrier does not bother calling to him, m. */
    public double callerMaxM = 40;
    /** Noise factor of a man told where another is (1 = seen straight on). */
    public double heardFactor = 1.0;
    /** "Time!" eases the carrier's pressure by this share. */
    public double timeEase = 0.5;
    /** Utility added by "shoot!" to the shot and by "away!" to the clearance; "here!" multiplies that pass. */
    public double shootBonus = 0.15, awayBonus = 0.2, hereGain = 0.25;

    // ---- captain relay (section 4) -----------------------------------------------------------------------------------

    /** The side's phase reaches each man through the captain's shout (false: everyone knows it at once). */
    public boolean relay = true;
    /** Delay of an order: base ticks + ticks per metre (30 Hz), plus the hearer's reaction. */
    public double relayBaseTicks = 3, relayPerMTicks = 0.25;
    /** Chance an order is missed: missBase x (1 - teamwork); a confused order adds confusedMiss. */
    public double missBase = 0.3, confusedMiss = 0.3;
    /** A hearer with leadership above this repeats the order once; at most this many hops. */
    public double relayLeaderMin = 0.7;
    public int relayMaxHops = 2;
    /** An order called at a dead ball (the first phase after it): delay and miss chance times this. */
    public double deadBallRelayFactor = 0.5;
    /**
     * CAL-C (placeholder D30): least ticks (30 Hz) between two orders of one captain; a phase change inside the gap is
     * not called, every man of the side reads it for himself at once (as at a dead ball). 0 = he calls every change.
     */
    public int orderGapTicks = 0;

    // ---- appeals and the crowd's pressure (section 5) -----------------------------------------------------------------

    /** The home umpire's lean grows by 1 + pressure x pressureGain under a hot home crowd. */
    public double pressureGain = 1.0;
    /** The neutral referee is swayed toward the home side by pressure x this x the appeal's lean. */
    public double refereePressureGain = 0.25;
    /** A lean never exceeds this share of the appeal kind's full lean (a clear call is never reversed). */
    public double maxLeanFactor = 1.0;

    // ---- crowd-noise field (section 2) --------------------------------------------------------------------------------

    /** Cell size, m; margin beyond the touchlines the field covers, m. */
    public double noiseCellM = 5, noiseMarginM = 10;
    /** One diffusion and decay step every this many ticks (30 Hz); decay time constant, s; diffusion share a step. */
    public int noiseStepTicks = 6;
    public double noiseTauS = 3, noiseDiffusion = 0.2;
    /** Noise a section puts out per second: density x (0.3 + |mood|) x this. */
    public double noiseDepositPerS = 0.6;
    /** Bursts on a goal and on a dispute, per section, times its density. */
    public double noiseGoalBurst = 1.5, noiseDisputeBurst = 0.8;
    /** The ground's general din: the field's mean times this is added everywhere. */
    public double noiseMeanGain = 0.5;

    // ---- capacity ------------------------------------------------------------------------------------------------------

    /** Pending deliveries held at most (the newest is dropped and counted beyond). */
    public int maxDeliveries = 256;
    /** Shouts the view log keeps (a ring, the oldest dropped). */
    public int maxLiveShouts = 64;

    // ---- bench orders (section 6) --------------------------------------------------------------------------------------

    /**
     * What the manager may order during play, from the era table ({@code rules.benchOrders}): 0 none in play (1888:
     * the half-time talk and the captain; style and shape only at the break, instructions through the captain at a
     * dead ball, one a stoppage), 1 through the captain at any dead ball, 2 the touchline voice (orders in play), 3
     * full instructions and signals.
     */
    public int benchOrders = 0;

    /** Throws on values the engine cannot run with. Returns this. */
    public VoiceParams validate() {
        req(callRangeM > 0 && keeperRangeM > 0 && captainRangeM > 0 && appealRangeM > 0 && appealRepeatGain >= 1,
                "ranges");
        req(noiseFactor >= 0 && confusedFloor > 0 && confusedFloor < 1 && confusedDelayTicks >= 0 && p(misreadChance),
                "hearing");
        req(homeCallGain >= 0 && p(familiarity), "home calls");
        req(p(emitChance) && cooldownTicks >= 0 && holdTicks > 0, "calls");
        req(manOnM > 0 && closingMps >= 0 && timeM > 0 && hereFreeM > 0 && hereMinM >= 0 && hereMaxM > hereMinM && shootM > 0
                && keeperCallM > 0 && mineM > 0 && callerMaxM > 0 && carrierM > 0, "call distances");
        req(heardFactor >= 0 && p(timeEase) && shootBonus >= 0 && awayBonus >= 0 && hereGain >= 0, "call effects");
        req(relayBaseTicks >= 0 && relayPerMTicks >= 0 && p(missBase) && p(confusedMiss) && relayMaxHops >= 1
                && relayMaxHops <= 4 && deadBallRelayFactor >= 0 && deadBallRelayFactor <= 1 && orderGapTicks >= 0, "relay");
        req(pressureGain >= 0 && pressureGain <= 1 && refereePressureGain >= 0 && refereePressureGain <= 1
                && maxLeanFactor > 0, "pressure");
        req(noiseCellM >= 1 && noiseMarginM >= 0 && noiseStepTicks >= 1 && noiseTauS > 0 && noiseDiffusion >= 0
                && noiseDiffusion <= 0.25 && noiseDepositPerS >= 0 && noiseGoalBurst >= 0 && noiseDisputeBurst >= 0
                && noiseMeanGain >= 0, "noise field");
        req(maxDeliveries >= 16 && maxLiveShouts >= 4, "capacity");
        req(benchOrders >= 0 && benchOrders <= 3, "bench orders");
        return this;
    }

    private static boolean p(double v) {
        return v >= 0 && v <= 1;
    }

    private static void req(boolean ok, String what) {
        if (!ok) {
            throw new IllegalArgumentException("invalid voice params: " + what);
        }
    }
}

package com.rndmodgames.futtoboru.match.ecs.laws;

/**
 * Tuning of the officials and appeals (E-16, docs/design/MATCH_ENGINE_ECS.md §4.2, MATCH_ENGINE_V2.md §2.4). Plain
 * public fields with defaults (D14: later {@code gamedata/core/engine/match_engine.json}), part of
 * {@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#laws}. The Laws themselves are in {@link RulesProfile}.
 *
 * Everything here is D (design estimate, tune in calibration E-20): how umpires split the work and how often they
 * favoured their own club is anecdotal only (V2 §1 "Uncertain").
 */
public final class LawsParams {

    /** Where the two club umpires stand (open question Q7: a parameter; no sourced default yet). */
    public enum UmpireDeployment {
        /** Each umpire in one half (the half his club defends), near his touchline, level with play. */
        EACH_HALF,
        /** Each umpire along one touchline over the whole length, level with the ball. */
        FLANK,
        /** Both follow play from a few yards away, on opposite sides of it. */
        FOLLOW
    }

    // ---- officials -------------------------------------------------------------------------------------------------

    /** Placeholder until lane T researches it (D). */
    public UmpireDeployment umpireDeployment = UmpireDeployment.EACH_HALF;
    /** How far the umpires stand inside their touchline, m (on the field in 1888-89; D). */
    public double umpireInsetM = 3.0;
    /** How far the referee (off the field until 1891) and linesmen (from 1891) stand outside the touchline, m (D). */
    public double offFieldOffsetM = 1.5;
    /** How far the off-field referee walks along the touchline either side of halfway, m (D). */
    public double refereeRoamM = 15.0;
    /** Share of the ball's x the off-field referee follows (D). */
    public double refereeFollowShare = 0.3;
    /** On-field referee (1891+): distance kept from the ball across the pitch, m (D). */
    public double refereeOnFieldGapM = 12.0;
    /** FOLLOW deployment: distance kept from the ball along and across the pitch, m (D). */
    public double followBackM = 8.0, followSideM = 12.0;
    /** Top speeds (umpires jog, the referee walks), m/s, and acceleration, m/s^2 (D). */
    public double umpireSpeedMps = 5.0, refereeSpeedMps = 3.0, officialAccel = 3.0;
    /** Desired speed per metre from the target (slows down as he arrives), 1/s (D). */
    public double officialArriveGain = 0.8;

    /** Lean toward his own club, 0 = neutral .. 1 = strongly partisan (D19-2; D). */
    public double umpirePartisanship = 0.5;
    /** Perception noise multiplier of an umpire / the referee, 1 = average (the referee is more experienced; D). */
    public double umpirePerception = 1.0, refereePerception = 0.7;

    /** Defaults of {@link #linesmanLeanFactor} and {@link #flagTrust}. */
    public static final double DEFAULT_LINESMAN_LEAN_FACTOR = 0.1, DEFAULT_FLAG_TRUST = 1.5;
    /**
     * ENG-LINESMEN (1891+; D): club-appointed linesmen stayed partisan for years, but only flag: the share of the
     * umpire-era club lean left in a linesman's flag (0..1), and how many standard deviations of his own view the
     * referee gives a flag before weighing it by the linesman's position.
     */
    public double linesmanLeanFactor = DEFAULT_LINESMAN_LEAN_FACTOR, flagTrust = DEFAULT_FLAG_TRUST;

    // ---- judgement noise and lean per appeal (evidence units in brackets) ------------------------------------------

    /** Offside [metres beyond the line]: noise base, per metre of distance, per metre off the line; lean at 1. */
    public double offsideSigmaBaseM = 0.4, offsideSigmaPerM = 0.03, offsideSigmaPerLineM = 0.05, offsideLeanM = 1.5;
    /** Fouls and handball [+1 clear foul, -1 clearly fair]: noise base and per metre; lean at partisanship 1. */
    public double foulSigmaBase = 0.5, foulSigmaPerM = 0.02, foulLean = 0.8;
    /** Disputed goal [metres the ball was inside (+) or outside (-) the frame]: noise base and per metre; lean. */
    public double goalSigmaBaseM = 0.05, goalSigmaPerM = 0.004, goalLeanM = 0.15;
    /** Carrying [steps over the limit, minus a tolerance]: noise, tolerance and lean, steps. */
    public double carrySigmaSteps = 0.5, carryToleranceSteps = 0.5, carryLeanSteps = 0.6;

    // ---- appeals (how often the wronged side shouts "How's that?") -------------------------------------------------

    /** Offside: appeal on a real offside, and on a near miss within {@link #offsideNearMarginM} (scaled down). */
    public double appealOffside = 0.9, appealNearOffside = 0.3, offsideNearMarginM = 1.5;
    /** Fouls: appeal on a charge from behind / on a protected keeper, and on a fair charge that floored the man. */
    public double appealFoul = 0.85, appealFairChargeDown = 0.15;
    /** Handball by a player who reached for the ball where hands are not allowed. */
    public double appealHandball = 0.95;
    /**
     * B-16 (FUT-03 "between men", D, placeholder D30): appeal on a trip (a tackle's lunge into the man), and on a man
     * upset from behind without a charge (a push) when the ball is within {@code pushBallRangeM} of the contact.
     * CAL-MEN1 (placeholder D30): the data's clock (engine/ticks.json) plays trip 0.2, push 0.1 (fouls 82 to ~37 a match);
     * CAL-MEN2: trip 0.17 (fouls ~40 to ~38 after ENG-MEN2).
     */
    public double appealTrip = 0.9, appealPush = 0.5, pushBallRangeM = 4.0;
    /** A keeper forced to let the ball go at the carrying limit. */
    public double appealCarry = 0.3;
    /**
     * ERA-94 (placeholder D30): from the referee's full control (IFAB 1895, {@link RulesProfile#refereeFullControl}) the
     * chance the referee takes up a real infringement (positive evidence) that nobody appealed; the appeal chances above
     * still hold where higher. Read on the appeal draw itself, so nothing moves before 1895-96.
     */
    public double refereeOwnCallShare = 0.9;
    /**
     * RULE-EFF1 (placeholder D30): from IFAB 1889 ({@link RulesProfile#refereeFreeKickWithoutAppeal}) the chance the
     * referee gives a free kick himself for a dangerous foul ({@link #dangerousImpulseNs}) that nobody appealed. On the
     * appeal draw itself, so nothing moves before 1889-90.
     */
    public double refereeDangerShare = 0.5;
    /**
     * RULE-EFF1 (placeholder D30): from IFAB 1891 ({@link RulesProfile#refereeActsWithoutAppeal}) the chance the referee
     * on the field takes up a real foul or handball that nobody appealed (offside and carrying still wait for an appeal
     * until 1895). Kept low: a referee new to the field still waited for the shout most of the time.
     * FIX-CAL91: the share is the overall take-up (the larger of it and the appeal chance), so it acts only where it
     * tops the tuned appeal chances (ticks.json, CAL-MEN1: trips 0.17, pushes 0.1): 0.15 took up half as many pushes
     * again and put 1891-92 outside its CAL-E bands (home wins 54.9 %, draws 19.7 % v real 62.6 / 12.6); 0.11 keeps the
     * law a small lift on pushes. CAL-25: 0.11 to 0.105 (penalties going in about 70 % made each one taken up worth more;
     * home wins 1891-92 fell to 55.3 %, just outside the band; 56.8 % at 0.105).
     */
    public double refereeDiscretionShare = 0.105;
    /**
     * RULE-EFF1 (placeholder D30): impulse from which a contact counts as dangerous play, N·s: the 1889 referee may whistle
     * it unappealed, and from 1892 ({@link RulesProfile#dangerousPlay}) a fair charge this hard that floors a man is a
     * foul. Below {@link #violentImpulseNs}.
     */
    public double dangerousImpulseNs = 200;
    /**
     * RULE-EFF2 (placeholder D30): from IFAB 1903 ({@link RulesProfile#advantage}) the chance the referee lets play go on
     * after a foul he has upheld, when the wronged side still has the ball in the other side's half (a free kick would
     * only stop its attack). Never for an offence that earns a penalty kick.
     */
    public double advantageShare = 0.6;
    /**
     * RULE-EFF2 (placeholder D30): from IFAB 1898 ({@link RulesProfile#addedTime}) the share of a half's dead-ball time
     * the referee counts as time lost and adds to the half (most stoppages were the custom of the game, not lost time).
     */
    public double addedTimeShare = 0.1;
    /** RULE-EFF2 (placeholder D30): the most time the referee adds to one half, seconds. */
    public double addedTimeMaxSeconds = 240;
    /**
     * PACK-98 (placeholder D30): from IFAB 1898 ({@link RulesProfile#handballIntentOnly}) the evidence an outfielder's
     * instinctive handball carries [0..1, 1 = clear]: only intentional handling is an offence, and a reflex is seldom
     * plainly on purpose, so fewer are taken up and upheld.
     */
    public double instinctiveHandballEvidence = 0.4;

    // ---- sendings-off (D19-4: very rare) ---------------------------------------------------------------------------

    /** Impulse above which a foul given counts as violent, N·s, and the chance it sends the offender off. */
    public double violentImpulseNs = 280, sendOffChance = 0.03;

    // ---- penalty kicks (from 1891) ----------------------------------------------------------------------------------

    /**
     * CAL-E: of the fouls and handballs given in the defenders' penalty zone, the share the referee punishes with a
     * penalty kick; the rest are free kicks where they happened. The 1891 law gave the kick only for a man who
     * <em>intentionally</em> tripped, held or handled within twelve yards, and (until 1896) only on appeal (H: IFAB
     * 1891, W-Pen); the share is placeholder D30 until research gives a penalties-a-match band. 1 = every zone foul a
     * penalty (the engine as built); the era sets the season's value ({@code rules.penaltyAwardShare}). Drawn on its
     * own fork, so it changes nothing before the laws have the kick.
     */
    public double penaltyAwardShare = 1.0;

    // ---- restarts ---------------------------------------------------------------------------------------------------

    /** Ticks of dead ball before a restart may be taken, s: throw-ins, corners, goal and free kicks (D). */
    public double restartDelaySeconds = 3.0;
    /** Before a kick-off after a goal or at half-time, s (D). */
    public double kickOffDelaySeconds = 10.0;

    // ---- TAC66-08: the side that leads takes its time (the catalogue's leadPlay row) --------------------------------

    /**
     * TAC66-08 (placeholder D30): seconds a side ahead adds to each of its own dead balls per unit of the tactic's
     * {@code keepBall} knob (it takes its time over a throw-in or a goal kick), on top of {@code restartDelayS}.
     */
    public double keepBallDelaySeconds = 2.0;
    /**
     * TAC66-08 (placeholder D30): from IFAB 1898 ({@link RulesProfile#addedTime}) the share of the time a leading side
     * wasted at its dead balls (the delay above {@link #restartDelaySeconds}) that the referee adds back; the rest of
     * the dead time keeps {@link #addedTimeShare}. Both under {@link #addedTimeMaxSeconds}.
     */
    public double wastedTimeShare = 0.5;
    /**
     * TAC66-08: the referee cautions a time-waster (takes his name), from the era's {@code rules.timeWastingCaution}
     * (dated data, {@code PhysicsParams#withEra}); false: he only adds the time back.
     */
    public boolean timeWastingCaution;
    /**
     * MATCHREV-06 (REV65-06): the linesmen are neutral men named by the league or association (the era's
     * {@code rules.officialsAppointment} NEUTRAL, dated data, {@code PhysicsParams#withEra}): they lean to no club, so
     * their flags carry no club lean. False: each club names its own man, who keeps his lean (1888-1891 umpires,
     * club linesmen after).
     */
    public boolean officialsNeutral;
    /** TAC66-08 (placeholder D30): the chance one slowed dead ball draws a caution where the era takes names. */
    public double wasteCautionChance = 0.08;
    /** TAC66-08 (placeholder D30): the most cautions for time-wasting one side takes in a match (no more draws). */
    public int maxWasteCautions = 2;

    /**
     * TAC66-28 (placeholder D30): the stall (restartDelayS, seconds) at which {@link #wasteCautionChance} applies; a
     * longer stall (spoiling) draws the referee's caution in proportion, a shorter one less. The "waste time" step
     * (8 s) is the reference, so it plays as before.
     */
    public double wasteCautionRefSeconds = 8.0;
    /** TAC66-08 (placeholder D30): a cautioned side keeps this share of its time-wasting delay for each caution. */
    public double cautionedDelayShare = 0.5;

    /** CAL-E: a copy with every field of this one. */
    public LawsParams copy() {
        LawsParams to = new LawsParams();
        try {
            for (java.lang.reflect.Field f : LawsParams.class.getFields()) {
                if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.set(to, f.get(this));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return to;
    }

    /** Throws on values the engine cannot run with. Returns this. */
    public LawsParams validate() {
        req(umpireDeployment != null, "umpire deployment");
        req(umpireInsetM >= 0 && offFieldOffsetM >= 0 && refereeRoamM >= 0 && refereeOnFieldGapM >= 0, "placement");
        req(umpireSpeedMps > 0 && refereeSpeedMps > 0 && officialAccel > 0 && officialArriveGain > 0, "movement");
        req(umpirePartisanship >= 0 && umpirePartisanship <= 1, "partisanship");
        req(umpirePerception >= 0 && refereePerception >= 0, "perception");
        req(linesmanLeanFactor >= 0 && linesmanLeanFactor <= 1 && flagTrust >= 0, "linesmen");
        req(offsideSigmaBaseM >= 0 && offsideSigmaPerM >= 0 && offsideSigmaPerLineM >= 0 && offsideLeanM >= 0,
                "offside noise");
        req(foulSigmaBase >= 0 && foulSigmaPerM >= 0 && foulLean >= 0, "foul noise");
        req(goalSigmaBaseM >= 0 && goalSigmaPerM >= 0 && goalLeanM >= 0, "goal noise");
        req(carrySigmaSteps >= 0 && carryLeanSteps >= 0, "carry noise");
        req(p(appealOffside) && p(appealNearOffside) && p(appealFoul) && p(appealFairChargeDown)
                && p(appealHandball) && p(appealCarry) && p(sendOffChance) && offsideNearMarginM > 0
                && p(appealTrip) && p(appealPush) && pushBallRangeM >= 0 && p(refereeOwnCallShare)
                && p(refereeDangerShare) && p(refereeDiscretionShare) && dangerousImpulseNs >= 0
                && p(advantageShare) && p(addedTimeShare) && addedTimeMaxSeconds >= 0
                && p(instinctiveHandballEvidence), "appeals");
        req(restartDelaySeconds >= 0 && kickOffDelaySeconds >= 0, "restart delays");
        req(keepBallDelaySeconds >= 0 && maxWasteCautions >= 0 && p(wastedTimeShare) && p(wasteCautionChance) && p(cautionedDelayShare),
                "time-wasting");
        req(p(penaltyAwardShare), "penalty award share");
        return this;
    }

    private static boolean p(double v) {
        return v >= 0 && v <= 1;
    }

    private static void req(boolean ok, String what) {
        if (!ok) {
            throw new IllegalArgumentException("invalid laws params: " + what);
        }
    }
}

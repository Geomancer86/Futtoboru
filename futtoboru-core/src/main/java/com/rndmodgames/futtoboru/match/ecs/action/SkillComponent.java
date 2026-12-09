package com.rndmodgames.futtoboru.match.ecs.action;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;

/**
 * A player's ball skills (E-14) as 0..1 shares of the rating scale, mapped once from {@link AthleteInputs}. Fixed for
 * the match. Kept apart from the body's {@code AthleteComponent} so the body physics stay untouched.
 *
 * <p>B-14 (FUT-03, D-T3): the nineteen {@link Traits} as 0..1 shares too, each with one named effect (the field
 * comments say where). An average man (0.5) plays as before ENG-MEN2 in every one of them.
 */
public final class SkillComponent implements Component, HashedComponent {

    /** Average in every skill (players without a {@code SkillComponent} act with these). */
    public static final SkillComponent AVERAGE = new SkillComponent(0.5, 0.5, 0.5, 0.5, 0.5);

    /** Full-swing foot speed and accuracy of shots and clearances. */
    public double kicking;
    /** Passing and crossing accuracy, first touch. */
    public double technique;
    /** Header accuracy, drive and jump. */
    public double heading;
    /** Keeper catching and punching. */
    public double handling;
    /** Close control: dribble touches and first touch (E-01 {@code dribbling}). */
    public double dribbling;
    /** B-04: reach and poke of a lunging tackle ({@code tackling}). */
    public double tackling;
    /**
     * B-16: keeps his hands down when a ball comes at him ({@code concentration}); B-14: with his match reserve, the
     * sharpness of his perception (falls as he tires, {@code AiParams#perceptionScale}).
     */
    public double concentration;

    /** B-14: the jump of a header, shared with heading ({@code ActionSystem} reach). */
    public double jumping;
    /** B-14: goes into a tackle rather than a shoulder charge ({@code OnBallRole#tackle}). */
    public double courage;
    /** B-14: keeps his cruising pace as his match reserve empties ({@code AiContext#cruise}). */
    public double determination;
    /** B-14: the captain's half-time talk lands harder (the side's best on the field, {@code DecisionSystem}). */
    public double leadership;
    /** B-14: perception noise ({@code AiParams#perceptionScale}). */
    public double perception;
    /** B-14: recovers to his place in the shape sooner ({@code OffBallRole#defend}). */
    public double positioning;
    /** B-14: gives the pass rather than keeping the ball ({@code OnBallRole} pass utility). */
    public double teamwork;
    /** B-14: accuracy of a shot from beyond {@code ActionParams#longShotFromM}, shared with kicking. */
    public double longShots;
    /** B-14: accuracy of a volley or half-volley shot (the ball off the ground), shared with kicking. */
    public double trickShots;
    /** B-14: the give-and-go: the return pass to the man who just passed to him ({@code OnBallRole}). */
    public double oneTwos;
    /** B-14: accuracy of a free kick, shared with the kick's own skill ({@code ActionSystem}). */
    public double freeKicks;
    /** B-14: accuracy of a corner kick. */
    public double cornerKicks;
    /** B-14: accuracy of a penalty kick. */
    public double penaltyKicks;
    /** B-14: accuracy and length of a throw-in. */
    public double throwIns;
    /** B-14: how tight he marks his man ({@code OffBallRole#defend}). */
    public double marking;
    /** B-14: a keeper who commands his area catches high balls among bodies instead of punching. */
    public double areaControl;
    /** B-14: drive and accuracy of a keeper's punch, shared with handling. */
    public double punching;
    /** B-14: a keeper comes off his line for a loose ball sooner ({@code KeeperRole}). */
    public double rushingOut;
    /** B-14: a keeper narrows the angle by standing out on the ball's line ({@code KeeperRole#keeperPosition}). */
    public double areaPositioning;
    /**
     * B-06H IQ-06: Football sense ({@code footballIq}, MATCH_AI_HYBRID 7): what he sees, when, and what he chooses
     * ({@code Sense}); never the physics of a kick.
     */
    public double sense;
    /** B-06H IQ-07: his condition at kick-off (0..1, not a skill: the {@code Sense} fatigue term). */
    public double condition;

    public SkillComponent(double kicking, double technique, double heading, double handling, double dribbling) {
        this(kicking, technique, heading, handling, dribbling, 0.5, 0.5);
    }

    public SkillComponent(double kicking, double technique, double heading, double handling, double dribbling,
            double tackling, double concentration) {
        this(kicking, technique, heading, handling, dribbling, tackling, concentration, uniform(0.5));
    }

    /** All skills, the B-14 traits as 0..1 shares in {@link Traits#NAMES} order. */
    public SkillComponent(double kicking, double technique, double heading, double handling, double dribbling,
            double tackling, double concentration, double[] traits) {
        if (traits == null || traits.length != Traits.COUNT) {
            throw new IllegalArgumentException("traits: " + Traits.COUNT + " shares");
        }
        this.kicking = kicking;
        this.technique = technique;
        this.heading = heading;
        this.handling = handling;
        this.dribbling = dribbling;
        this.tackling = tackling;
        this.concentration = concentration;
        this.jumping = traits[0];
        this.courage = traits[1];
        this.determination = traits[2];
        this.leadership = traits[3];
        this.perception = traits[4];
        this.positioning = traits[5];
        this.teamwork = traits[6];
        this.longShots = traits[7];
        this.trickShots = traits[8];
        this.oneTwos = traits[9];
        this.freeKicks = traits[10];
        this.cornerKicks = traits[11];
        this.penaltyKicks = traits[12];
        this.throwIns = traits[13];
        this.marking = traits[14];
        this.areaControl = traits[15];
        this.punching = traits[16];
        this.rushingOut = traits[17];
        this.areaPositioning = traits[18];
        this.sense = traits[19];
        this.condition = 1;
    }

    private SkillComponent(SkillComponent s, double condition) {
        this.kicking = s.kicking;
        this.technique = s.technique;
        this.heading = s.heading;
        this.handling = s.handling;
        this.dribbling = s.dribbling;
        this.tackling = s.tackling;
        this.concentration = s.concentration;
        this.jumping = s.jumping;
        this.courage = s.courage;
        this.determination = s.determination;
        this.leadership = s.leadership;
        this.perception = s.perception;
        this.positioning = s.positioning;
        this.teamwork = s.teamwork;
        this.longShots = s.longShots;
        this.trickShots = s.trickShots;
        this.oneTwos = s.oneTwos;
        this.freeKicks = s.freeKicks;
        this.cornerKicks = s.cornerKicks;
        this.penaltyKicks = s.penaltyKicks;
        this.throwIns = s.throwIns;
        this.marking = s.marking;
        this.areaControl = s.areaControl;
        this.punching = s.punching;
        this.rushingOut = s.rushingOut;
        this.areaPositioning = s.areaPositioning;
        this.sense = s.sense;
        this.condition = condition;
    }

    /**
     * SUB-05b (D73): this slot's man is replaced by a substitute: takes every skill of {@code s} in place, so every
     * system's cached reference to this component sees the new man. Never called on {@link #AVERAGE}.
     */
    public void takeOver(SkillComponent s) {
        if (this == AVERAGE) {
            throw new IllegalStateException("the shared average skills are never replaced");
        }
        this.kicking = s.kicking;
        this.technique = s.technique;
        this.heading = s.heading;
        this.handling = s.handling;
        this.dribbling = s.dribbling;
        this.tackling = s.tackling;
        this.concentration = s.concentration;
        this.jumping = s.jumping;
        this.courage = s.courage;
        this.determination = s.determination;
        this.leadership = s.leadership;
        this.perception = s.perception;
        this.positioning = s.positioning;
        this.teamwork = s.teamwork;
        this.longShots = s.longShots;
        this.trickShots = s.trickShots;
        this.oneTwos = s.oneTwos;
        this.freeKicks = s.freeKicks;
        this.cornerKicks = s.cornerKicks;
        this.penaltyKicks = s.penaltyKicks;
        this.throwIns = s.throwIns;
        this.marking = s.marking;
        this.areaControl = s.areaControl;
        this.punching = s.punching;
        this.rushingOut = s.rushingOut;
        this.areaPositioning = s.areaPositioning;
        this.sense = s.sense;
        this.condition = s.condition;
    }

    /** The same skills with this kick-off condition (0..1). */
    public SkillComponent withCondition(double c) {
        return new SkillComponent(this, c < 0 ? 0 : (c > 1 ? 1 : c));
    }

    private static double[] uniform(double u) {
        double[] t = new double[Traits.COUNT];
        java.util.Arrays.fill(t, u);
        return t;
    }

    public static SkillComponent from(AthleteInputs in, BodyParams p) {
        double[] t = in.traits().toArray();
        for (int k = 0; k < t.length; k++) {
            t[k] = unit(t[k], p);
        }
        return new SkillComponent(unit(in.kicking(), p), unit(in.technique(), p), unit(in.heading(), p),
                unit(in.handling(), p), unit(in.dribbling(), p), unit(in.tackling(), p),
                unit(in.concentration(), p), t).withCondition(in.condition());
    }

    private static double unit(double rating, BodyParams p) {
        double u = (rating - p.ratingMin) / (p.ratingMax - p.ratingMin);
        return u < 0 ? 0 : (u > 1 ? 1 : u);
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("skill.kicking", kicking);
        h.mix("skill.technique", technique);
        h.mix("skill.heading", heading);
        h.mix("skill.handling", handling);
        h.mix("skill.dribbling", dribbling);
        h.mix("skill.tackling", tackling);
        h.mix("skill.concentration", concentration);
        h.mix("skill.jumping", jumping);
        h.mix("skill.courage", courage);
        h.mix("skill.determination", determination);
        h.mix("skill.leadership", leadership);
        h.mix("skill.perception", perception);
        h.mix("skill.positioning", positioning);
        h.mix("skill.teamwork", teamwork);
        h.mix("skill.longShots", longShots);
        h.mix("skill.trickShots", trickShots);
        h.mix("skill.oneTwos", oneTwos);
        h.mix("skill.freeKicks", freeKicks);
        h.mix("skill.cornerKicks", cornerKicks);
        h.mix("skill.penaltyKicks", penaltyKicks);
        h.mix("skill.throwIns", throwIns);
        h.mix("skill.marking", marking);
        h.mix("skill.areaControl", areaControl);
        h.mix("skill.punching", punching);
        h.mix("skill.rushingOut", rushingOut);
        h.mix("skill.areaPositioning", areaPositioning);
        h.mix("skill.sense", sense);
        h.mix("skill.condition", condition);
    }
}

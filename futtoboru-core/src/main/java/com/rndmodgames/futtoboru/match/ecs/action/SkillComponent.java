package com.rndmodgames.futtoboru.match.ecs.action;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;

/**
 * A player's ball skills (E-14) as 0..1 shares of the rating scale, mapped once from {@link AthleteInputs}. Fixed for
 * the match. Kept apart from the body's {@code AthleteComponent} so the body physics stay untouched.
 */
public final class SkillComponent implements Component, HashedComponent {

    /** Average in every skill (players without a {@code SkillComponent} act with these). */
    public static final SkillComponent AVERAGE = new SkillComponent(0.5, 0.5, 0.5, 0.5, 0.5);

    /** Full-swing foot speed and accuracy of shots and clearances. */
    public final double kicking;
    /** Passing and crossing accuracy, first touch. */
    public final double technique;
    /** Header accuracy, drive and jump. */
    public final double heading;
    /** Keeper catching and punching. */
    public final double handling;
    /** Close control: dribble touches and first touch (E-01 {@code dribbling}). */
    public final double dribbling;
    /** B-04: reach and poke of a lunging tackle ({@code tackling}). */
    public final double tackling;
    /** B-16: keeps his hands down when a ball comes at him ({@code concentration}). */
    public final double concentration;

    public SkillComponent(double kicking, double technique, double heading, double handling, double dribbling) {
        this(kicking, technique, heading, handling, dribbling, 0.5, 0.5);
    }

    public SkillComponent(double kicking, double technique, double heading, double handling, double dribbling,
            double tackling, double concentration) {
        this.kicking = kicking;
        this.technique = technique;
        this.heading = heading;
        this.handling = handling;
        this.dribbling = dribbling;
        this.tackling = tackling;
        this.concentration = concentration;
    }

    public static SkillComponent from(AthleteInputs in, BodyParams p) {
        return new SkillComponent(unit(in.kicking(), p), unit(in.technique(), p), unit(in.heading(), p),
                unit(in.handling(), p), unit(in.dribbling(), p), unit(in.tackling(), p),
                unit(in.concentration(), p));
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
    }
}

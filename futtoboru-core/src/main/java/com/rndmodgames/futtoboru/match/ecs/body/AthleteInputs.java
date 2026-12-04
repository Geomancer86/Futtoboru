package com.rndmodgames.futtoboru.match.ecs.body;

import com.rndmodgames.futtoboru.data.Position;

/**
 * What the body simulation needs from one player, copied out of the game data by the caller (the match input,
 * E-17), so {@code match.ecs} never reads {@code Player} itself. Ratings on the people data's 3..23 scale (E-01).
 *
 * @param position     this season's position (E-01); sets the physique default (D22) and marks the keeper
 * @param speed        top speed
 * @param acceleration acceleration from standstill
 * @param dexterity    agility: turn rate
 * @param stamina      short-term capacity (sprints)
 * @param endurance    recovery and match reserve
 * @param strength     shoulder charges given and taken
 * @param age          years, for fragility
 * @param condition    fitness 0..1 at kick-off (E-01 condition), for fragility
 * @param shinPads     wears shin pads; null = decided by the season's {@link KitParams#shinPadShare}
 * @param kicking      foot speed of a full swing (shots, clearances, long kicks) and their accuracy (E-14)
 * @param technique    passing and crossing accuracy, first touch (E-14)
 * @param heading      header accuracy, drive and jump (E-14)
 * @param handling     keeper catching and punching (E-14)
 * @param dribbling    close control: dribble touches and first touch (E-01 people data, D19-7)
 * @param tackling     B-04: reach and poke of a lunging tackle
 * @param concentration B-16: how rarely he handles a ball that comes at him by instinct; B-14: how sharp his
 *                     reading stays as he tires
 * @param traits       B-14: the other nineteen ratings ({@link Traits}), each with one named engine effect
 * @param knock        ENG-SIDE: factor on his chance of being hurt in a contact (TR-3a fatigue), 1 = as rated
 */
public record AthleteInputs(Position position, double speed, double acceleration, double dexterity, double stamina,
        double endurance, double strength, double age, double condition, Boolean shinPads, double kicking,
        double technique, double heading, double handling, double dribbling, double tackling, double concentration,
        Traits traits, double knock) {

    /** Middle of the 3..23 scale. */
    public static final double AVERAGE = 13;

    public AthleteInputs {
        if (position == null) {
            throw new IllegalArgumentException("position");
        }
        if (!(condition >= 0 && condition <= 1) || !(age > 0)) {
            throw new IllegalArgumentException("condition " + condition + ", age " + age);
        }
        if (traits == null) {
            throw new IllegalArgumentException("traits");
        }
        if (!(knock > 0)) {
            throw new IllegalArgumentException("knock " + knock);
        }
    }

    /** The B-14 inputs at the rated knock chance ({@code knock} 1). */
    public AthleteInputs(Position position, double speed, double acceleration, double dexterity, double stamina,
            double endurance, double strength, double age, double condition, Boolean shinPads, double kicking,
            double technique, double heading, double handling, double dribbling, double tackling,
            double concentration, Traits traits) {
        this(position, speed, acceleration, dexterity, stamina, endurance, strength, age, condition, shinPads,
                kicking, technique, heading, handling, dribbling, tackling, concentration, traits, 1.0);
    }

    /** B-04 / B-16 inputs with the B-14 {@link Traits} {@link Traits#AVERAGE}. */
    public AthleteInputs(Position position, double speed, double acceleration, double dexterity, double stamina,
            double endurance, double strength, double age, double condition, Boolean shinPads, double kicking,
            double technique, double heading, double handling, double dribbling, double tackling,
            double concentration) {
        this(position, speed, acceleration, dexterity, stamina, endurance, strength, age, condition, shinPads,
                kicking, technique, heading, handling, dribbling, tackling, concentration, Traits.AVERAGE);
    }

    /** The ball skills of E-14 with tackling and concentration (B-04, B-16) {@link #AVERAGE}. */
    public AthleteInputs(Position position, double speed, double acceleration, double dexterity, double stamina,
            double endurance, double strength, double age, double condition, Boolean shinPads, double kicking,
            double technique, double heading, double handling, double dribbling) {
        this(position, speed, acceleration, dexterity, stamina, endurance, strength, age, condition, shinPads,
                kicking, technique, heading, handling, dribbling, AVERAGE, AVERAGE);
    }

    /** Body ratings only; the ball skills (E-14) are {@link #AVERAGE}. */
    public AthleteInputs(Position position, double speed, double acceleration, double dexterity, double stamina,
            double endurance, double strength, double age, double condition, Boolean shinPads) {
        this(position, speed, acceleration, dexterity, stamina, endurance, strength, age, condition, shinPads,
                AVERAGE, AVERAGE, AVERAGE, AVERAGE, AVERAGE);
    }

    /** An average 25-year-old at full fitness: the stub until real ratings reach the match input (E-15/E-17). */
    public static AthleteInputs stub(Position position) {
        return new AthleteInputs(position, AVERAGE, AVERAGE, AVERAGE, AVERAGE, AVERAGE, AVERAGE, 25, 1.0, null);
    }

    public AthleteInputs withSpeed(double rating) {
        return new AthleteInputs(position, rating, acceleration, dexterity, stamina, endurance, strength, age,
                condition, shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                knock);
    }

    public AthleteInputs withShinPads(Boolean pads) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age,
                condition, pads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                knock);
    }

    /** The same player with these ball skills (E-14), all on the 3..23 scale. */
    public AthleteInputs withSkills(double kicking, double technique, double heading, double handling,
            double dribbling) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age,
                condition, shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                knock);
    }

    /** B-04 / B-16: the same player with this tackling and concentration (3..23). */
    public AthleteInputs withDefending(double tackling, double concentration) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age,
                condition, shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                knock);
    }

    /** B-14: the same player with these nineteen ratings. */
    public AthleteInputs withTraits(Traits t) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age,
                condition, shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, t,
                knock);
    }

    /** B-06H IQ-06: Football sense (3..23), the last of the {@link Traits}. */
    public double footballIq() {
        return traits.footballIq();
    }

    /** ENG-SIDE: the same player with this factor on his chance of being hurt in a contact. */
    public AthleteInputs withKnock(double k) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age,
                condition, shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                k);
    }

    /** B-14: the same player at this kick-off condition (0..1). */
    public AthleteInputs withCondition(double c) {
        return new AthleteInputs(position, speed, acceleration, dexterity, stamina, endurance, strength, age, c,
                shinPads, kicking, technique, heading, handling, dribbling, tackling, concentration, traits,
                knock);
    }
}

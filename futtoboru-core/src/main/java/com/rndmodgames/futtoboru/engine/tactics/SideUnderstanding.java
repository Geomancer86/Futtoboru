package com.rndmodgames.futtoboru.engine.tactics;

import java.nio.ByteBuffer;
import java.util.Base64;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding;

/**
 * TAC-08: one side's familiarity and cohesion readings frozen at kick-off, for both engines: the familiarity of the
 * tactic picked and of every tactic the bench can order ({@link TeamUnderstanding#key}), the side's and each line's
 * cohesion, and each pair of sheet places. Built by {@code engine.team.Understanding} from the save; every value is
 * quantised to 1/{@value #STEPS} so the match and its replay (the {@link #encode} text saved on the match) read
 * the same numbers. Immutable.
 */
public final class SideUnderstanding {

    /** Steps of the quantisation (one byte a value). */
    public static final int STEPS = 250;
    static final String PREFIX = "U1:";
    private static final int SLOTS = TeamUnderstanding.SLOTS;
    private static final int PAIRS = SLOTS * (SLOTS - 1) / 2;

    private final double kickOff;
    private final double side;
    private final double backs;
    private final double halfBacks;
    private final double forwards;
    private final double[] byChange;
    private final double[] pairs;

    /**
     * @param kickOff   familiarity with the tactic picked, 0..1
     * @param byChange  familiarity by {@link TeamUnderstanding#key} ({@link TeamUnderstanding#KEYS} entries)
     * @param pairs     cohesion of places i and j at {@code [i * 11 + j]}, symmetric
     * @param side      the side's cohesion; then the backs', half-backs' and forwards' lines
     */
    public SideUnderstanding(double kickOff, double[] byChange, double[] pairs, double side, double backs,
            double halfBacks, double forwards) {
        if (byChange == null || byChange.length != TeamUnderstanding.KEYS || pairs == null
                || pairs.length != SLOTS * SLOTS) {
            throw new IllegalArgumentException("familiarity table or pair matrix of the wrong size");
        }
        this.kickOff = q(kickOff);
        this.side = q(side);
        this.backs = q(backs);
        this.halfBacks = q(halfBacks);
        this.forwards = q(forwards);
        this.byChange = new double[byChange.length];
        for (int k = 0; k < byChange.length; k++) {
            this.byChange[k] = q(byChange[k]);
        }
        this.pairs = new double[SLOTS * SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            for (int j = i + 1; j < SLOTS; j++) {
                double v = q(pairs[i * SLOTS + j]);
                this.pairs[i * SLOTS + j] = v;
                this.pairs[j * SLOTS + i] = v;
            }
        }
    }

    /** A side whose every reading is {@code familiarity} / {@code cohesion} (tests, tools). */
    public static SideUnderstanding uniform(double familiarity, double cohesion) {
        double[] f = new double[TeamUnderstanding.KEYS];
        java.util.Arrays.fill(f, familiarity);
        double[] p = new double[SLOTS * SLOTS];
        java.util.Arrays.fill(p, cohesion);
        return new SideUnderstanding(familiarity, f, p, cohesion, cohesion, cohesion, cohesion);
    }

    /** A value 0..1 on the {@value #STEPS}-step grid. */
    static double q(double x) {
        double v = Double.isNaN(x) ? 0 : Math.max(0, Math.min(1, x));
        return Math.round(v * STEPS) / (double) STEPS;
    }

    public double kickOff() {
        return kickOff;
    }

    public double side() {
        return side;
    }

    public double backs() {
        return backs;
    }

    public double halfBacks() {
        return halfBacks;
    }

    public double forwards() {
        return forwards;
    }

    /** The cohesion of sheet places {@code a} and {@code b}. */
    public double pair(int a, int b) {
        return pairs[a * SLOTS + b];
    }

    /** The familiarity of the ordered tactic at {@code key} ({@link TeamUnderstanding#key}). */
    public double byChange(int key) {
        return byChange[key];
    }

    /**
     * The compile context with these readings in the familiarity and cohesion slots (the instant result): the tactic
     * picked at its familiarity, the side and its lines at their cohesion.
     */
    public TacticContext context(TacticContext base) {
        double f = kickOff;
        TacticContext.Cohesion c = new TacticContext.Cohesion() {
            @Override
            public double of(Tactic tactic) {
                return side;
            }

            @Override
            public double line(TacticContext.Line line, Tactic tactic) {
                return switch (line) {
                    case BACKS -> backs;
                    case HALF_BACKS -> halfBacks;
                    case FORWARDS -> forwards;
                };
            }
        };
        return base.withFamiliarity(t -> f).withCohesion(c);
    }

    /** The ECS engine's view, with the catalogue's neutral points. */
    public TeamUnderstanding ecs(TacticCatalogue.Understanding u) {
        return TeamUnderstanding.of(u.neutralFamiliarity(), u.neutralCohesion(), kickOff, byChange, pairs, side, backs,
                halfBacks, forwards);
    }

    /** {@code "U1:" + Base64}: the five readings, the familiarity table, then the upper triangle of the pairs. */
    public String encode() {
        ByteBuffer b = ByteBuffer.allocate(5 + byChange.length + PAIRS);
        b.put(byteOf(kickOff)).put(byteOf(side)).put(byteOf(backs)).put(byteOf(halfBacks)).put(byteOf(forwards));
        for (double v : byChange) {
            b.put(byteOf(v));
        }
        for (int i = 0; i < SLOTS; i++) {
            for (int j = i + 1; j < SLOTS; j++) {
                b.put(byteOf(pairs[i * SLOTS + j]));
            }
        }
        return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(b.array());
    }

    /** The readings of an {@link #encode} text, or null when it is not one this version reads. */
    public static SideUnderstanding decode(String text) {
        if (text == null || !text.startsWith(PREFIX)) {
            return null;
        }
        try {
            byte[] raw = Base64.getDecoder().decode(text.substring(PREFIX.length()));
            if (raw.length != 5 + TeamUnderstanding.KEYS + PAIRS) {
                return null;
            }
            ByteBuffer b = ByteBuffer.wrap(raw);
            double kickOff = valueOf(b.get());
            double side = valueOf(b.get());
            double backs = valueOf(b.get());
            double halves = valueOf(b.get());
            double forwards = valueOf(b.get());
            double[] f = new double[TeamUnderstanding.KEYS];
            for (int k = 0; k < f.length; k++) {
                f[k] = valueOf(b.get());
            }
            double[] p = new double[SLOTS * SLOTS];
            for (int i = 0; i < SLOTS; i++) {
                for (int j = i + 1; j < SLOTS; j++) {
                    p[i * SLOTS + j] = valueOf(b.get());
                }
            }
            return new SideUnderstanding(kickOff, f, p, side, backs, halves, forwards);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Both sides as one text for the match ({@code home|away}); null when either is missing. */
    public static String encodePair(SideUnderstanding home, SideUnderstanding away) {
        return home == null || away == null ? null : home.encode() + "|" + away.encode();
    }

    /** The two sides of an {@link #encodePair} text ({null, null} when it is not one). */
    public static SideUnderstanding[] decodePair(String text) {
        int bar = text == null ? -1 : text.indexOf('|');
        if (bar < 0) {
            return new SideUnderstanding[2];
        }
        SideUnderstanding h = decode(text.substring(0, bar));
        SideUnderstanding a = decode(text.substring(bar + 1));
        return h == null || a == null ? new SideUnderstanding[2] : new SideUnderstanding[] { h, a };
    }

    private static byte byteOf(double v) {
        return (byte) Math.round(v * STEPS);
    }

    private static double valueOf(byte b) {
        return (b & 0xFF) / (double) STEPS;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SideUnderstanding s && kickOff == s.kickOff && side == s.side && backs == s.backs
                && halfBacks == s.halfBacks && forwards == s.forwards && java.util.Arrays.equals(byChange, s.byChange)
                && java.util.Arrays.equals(pairs, s.pairs);
    }

    @Override
    public int hashCode() {
        return java.util.Arrays.hashCode(pairs) * 31 + java.util.Arrays.hashCode(byChange);
    }
}

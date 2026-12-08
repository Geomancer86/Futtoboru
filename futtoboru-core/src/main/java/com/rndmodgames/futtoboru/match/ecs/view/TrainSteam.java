package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;

/**
 * VIEW-STEAM: the plume of a passing train behind the stand, for a ground flagged as beside a railway ({@link
 * GroundRailways}) and an era that allows the {@code train-steam} row. A pure function of (the match's view seed, the
 * match clock, the wind): every slot of {@link #SLOT} seconds hashes whether a train passes, when, which way and how
 * white its steam runs; the puffs it leaves then drift with the wind and fade. Nothing is random per frame and nothing
 * reads the viewer's cosmetic source, so a replay scrubbed to any minute shows the same plume.
 */
public final class TrainSteam {

    /** The effect row of {@code era/atmosphere.json}. */
    public static final String EFFECT = "train-steam";
    /** Seconds of match clock per slot, and the chance a slot has a train. placeholder (D30) */
    public static final double SLOT = 420;
    public static final double CHANCE = 0.6;
    /** Seconds a train takes to cross the strip, between puffs, and the life of a puff. placeholder (D30) */
    public static final double CROSS = 30;
    public static final double EVERY = 1.5;
    public static final double LIFE = 26;
    /** Share of the strip's width a train covers while it crosses. */
    public static final double REACH = 0.45;
    /** Screen pixels a puff drifts per second for one m/s of wind. placeholder (D30) */
    public static final double WIND_PX = 2.5;
    /** Steam is whiter, coal smoke greyer. */
    public static final int STEAM_RGB = 0xF0F0EC;
    public static final int COAL_RGB = 0x6E6B69;

    private static final long SALT = 0x5452_4E53L;

    /**
     * One puff: {@code along} 0..1 of the strip where it left the funnel, {@code dx} the wind drift since (px),
     * {@code rise} the height above the line (px), radius (px), alpha 0..1, and whether it is white steam.
     */
    public record Puff(double along, double dx, double rise, double radius, double alpha, boolean steam) {
    }

    private TrainSteam() {
    }

    /** Wind, m/s along the screen's x, as px/s of drift; a viewer with no wind reading (NaN) is calm. */
    public static double windPx(double windX) {
        return Double.isNaN(windX) ? 0 : windX * WIND_PX;
    }

    /** The puffs alive at match clock {@code seconds}, oldest first; empty when no train has passed lately. */
    public static List<Puff> plume(long seed, double seconds, double windPxPerSecond) {
        List<Puff> out = new ArrayList<>();
        if (seconds < 0) {
            return out;
        }
        long last = (long) Math.floor(seconds / SLOT);
        long first = Math.max(0, (long) Math.floor((seconds - LIFE - CROSS) / SLOT));
        for (long slot = first; slot <= last; slot++) {
            long h = VfxEvents.mix(seed * 31 + SALT + slot * 0x9E3779B97F4A7C15L);
            if (unit(h) >= CHANCE) {
                continue;
            }
            double start = slot * SLOT + unit(VfxEvents.mix(h + 1)) * (SLOT - CROSS);
            int dir = (VfxEvents.mix(h + 2) & 1) == 0 ? 1 : -1;
            double steamShare = 0.3 + 0.5 * unit(VfxEvents.mix(h + 3));
            double a0 = 0.15 + 0.5 * unit(VfxEvents.mix(h + 4));
            int puffs = (int) (CROSS / EVERY);
            for (int j = 0; j < puffs; j++) {
                double born = start + j * EVERY;
                double age = seconds - born;
                if (age < 0 || age > LIFE) {
                    continue;
                }
                double life = age / LIFE;
                double along = a0 + dir * REACH * (j * EVERY / CROSS);
                along -= Math.floor(along);
                boolean steam = unit(VfxEvents.mix(h + 16 + j)) < steamShare;
                double alpha = (steam ? 0.85 : 0.7) * Math.pow(1 - life, 1.3);
                out.add(new Puff(along, windPxPerSecond * age, 14 * (1 - Math.exp(-age / 8)), 1.5 + 4 * life, alpha,
                        steam));
            }
        }
        return out;
    }

    /** Is a plume drawn at all: the ground is beside a railway and the era table allows the row. */
    public static boolean active(ViewFrame view) {
        AtmosphereContext ctx = view.atmosphere();
        String ground = ctx != null && ctx.groundId() != null ? ctx.groundId()
                : view.stands() == null ? null : view.stands().groundId;
        return GroundRailways.shared().beside(ground, ctx == null ? null : ctx.day()) && AtmosphereEmitters.allowed(view, EFFECT);
    }

    private static double unit(long h) {
        return (h >>> 11) / (double) (1L << 53);
    }
}

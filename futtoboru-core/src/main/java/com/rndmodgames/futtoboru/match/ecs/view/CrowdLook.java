package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;
import java.util.Set;

/**
 * VIEW-CROWD65: what the crowd wears and carries on a given day, read from the era gate table (atmosphere.json rows
 * {@code crowd-hats}, {@code crowd-scarves}, {@code crowd-rosettes}, {@code crowd-rattles}, {@code crowd-favours}). Pure:
 * no state, no random source; the pass picks who carries what with {@link #pick}, a hash of the crowd seed and the figure.
 * View only (never read by the match, D17). {@link #NONE} is the look of a match with no date: nothing worn but the
 * 1888 hat share, so nothing appears before its date.
 *
 * @param rattles      whether rattles are waved when a goal goes in (a row of {@code crowd-rattles} covers the day)
 * @param rattleShare  share of the scoring side's end that carries a rattle (from the row's rarity; placeholder, D30)
 * @param scarfShare   share of figures wearing a club-colour scarf, 0..1
 * @param rosetteShare share of figures wearing a club-colour rosette, 0..1
 * @param hatShare     share of figures still wearing a hat or cap, 0..1
 */
public record CrowdLook(boolean rattles, double rattleShare, double scarfShare, double rosetteShare, double hatShare) {

    /** placeholder (D30): the share of an end that carries a rattle, by the row's rarity. */
    public static final double RATTLE_RARE = 0.04;
    public static final double RATTLE_SPARSE = 0.10;
    public static final double RATTLE_COMMON = 0.20;
    /** placeholder (D30): the share of rosettes a big cup tie adds when the crowd-favours row allows (a few colour dots). */
    public static final double FAVOUR_ROSETTES = 0.04;
    /** The hat share of an undated match (the 1888 look). */
    public static final double UNDATED_HATS = 0.9;

    /** No date: hats as in 1888, no scarves, rosettes or rattles. */
    public static final CrowdLook NONE = new CrowdLook(false, 0, 0, 0, UNDATED_HATS);

    /** The look on {@code day} in {@code region} for a fixture of these event kinds, from the era table. */
    public static CrowdLook at(AtmosphereEra era, LocalDate day, String region, Set<String> kinds) {
        if (era == null || day == null) {
            return NONE;
        }
        AtmosphereEra.Verdict rattle = era.allow("crowd-rattles", day, region, kinds);
        double rattleShare = !rattle.allowed() ? 0
                : rattle.rarity() == AtmosphereEra.Rarity.COMMON ? RATTLE_COMMON
                        : rattle.rarity() == AtmosphereEra.Rarity.SPARSE ? RATTLE_SPARSE : RATTLE_RARE;
        double favours = era.allow("crowd-favours", day, region, kinds).allowed() ? FAVOUR_ROSETTES : 0;
        return new CrowdLook(rattle.allowed(), rattleShare, era.share("crowd-scarves", day, region, kinds),
                Math.min(1, era.share("crowd-rosettes", day, region, kinds) + favours),
                era.share("crowd-hats", day, region, kinds));
    }

    /** The look of a match from its context; {@link #NONE} with no context or day. */
    public static CrowdLook of(AtmosphereContext ctx, AtmosphereEra era) {
        return ctx == null || ctx.day() == null ? NONE : at(era, ctx.day(), ctx.region(), ctx.eventKinds());
    }

    /** A steady 0..1 number for figure {@code i} and a {@code salt}: the same for every frame and every run. */
    public static double pick(long seed, int i, long salt) {
        long z = seed + (i + 1) * 0x9E3779B97F4A7C15L + salt * 0xD1B54A32D192ED03L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }

    public static final long SALT_HAT = 0x4841_5400L;
    public static final long SALT_SCARF = 0x5343_4152L;
    public static final long SALT_ROSETTE = 0x524F_5345L;
    public static final long SALT_RATTLE = 0x5254_544CL;
    public static final long SALT_SIDE = 0x5349_4445L;
}

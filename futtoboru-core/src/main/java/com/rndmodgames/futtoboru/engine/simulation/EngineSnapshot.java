package com.rndmodgames.futtoboru.engine.simulation;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;

/**
 * F-07b: the exact inputs the ECS engine was built from for one match, compact, so "watch again" does not depend on
 * the players' ratings of today. Saved on the match as {@code "S3:" + Base64} (about 1 KB of data): the crowd
 * size, then per side the shape, the style and eleven athletes (position, 32 ratings in 1/8 steps, age, condition
 * in 1/100, shin pads). B-04 added tackling and concentration (S2); B-14 the nineteen {@link Traits} (S3); B-06H
 * IQ-06 Football sense, the twentieth trait (S4). An S1 or S2 snapshot is still read, the missing ratings average;
 * an S3 snapshot derives Football sense from its perception, positioning, teamwork and concentration (no dice, as the
 * game does for a player without a sourced value). The ratings are quantised BEFORE the match is played, so
 * the played match and its replay read the same numbers. PITCH-01b: an S4 snapshot may end with the ground's bare
 * cells at kick-off ({@code PatchPitch} grid, one bit a cell, {@link #BARE_BYTES} bytes); one without them (older)
 * decodes with {@code bare} null. ENG-SIDE: an S4 snapshot may end (after the bare cells, if any) with each man's
 * contact-injury factor (TR-3a fatigue knock, {@code AthleteInputs#knock}) in 1/100, home slots then away
 * ({@link #KNOCK_BYTES} bytes); written only when a man's factor is not 1, so a settled match's snapshot is as before.
 */
final class EngineSnapshot {

    static final String PREFIX = "S4:";
    /** The B-14 format (nineteen traits, no Football sense: derived). */
    static final String PREFIX_V3 = "S3:";
    /** The B-04 format (no B-14 traits: read as average). */
    static final String PREFIX_V2 = "S2:";
    /** The F-07b format before B-04 (no tackling, no concentration, no traits: read as average). */
    static final String PREFIX_V1 = "S1:";
    private static final int RATINGS_V2 = 13;
    private static final int RATINGS = RATINGS_V2 + Traits.COUNT;
    private static final int RATINGS_V3 = RATINGS - 1;
    /** Index of Football sense in the ratings (the last trait). */
    private static final int IQ = RATINGS - 1;
    private static final int RATINGS_V1 = 11;

    /** The decoded snapshot. */
    record Decoded(int attendance, TeamSheet homeSheet, TeamStyle homeStyle, TeamSheet awaySheet, TeamStyle awayStyle,
            boolean[] bare) {
    }

    /** PITCH-01b: cells of the ground's wear grid, and the bytes their bits take. */
    static final int CELLS = com.rndmodgames.futtoboru.match.ecs.PatchPitch.COLS
            * com.rndmodgames.futtoboru.match.ecs.PatchPitch.ROWS;
    static final int BARE_BYTES = (CELLS + 7) / 8;
    /** ENG-SIDE: one byte a man (knock factor in 1/100), both sides. */
    static final int KNOCK_BYTES = 22;

    private EngineSnapshot() {
    }

    static String encode(int attendance, TeamSheet homeSheet, TeamStyle homeStyle, TeamSheet awaySheet,
            TeamStyle awayStyle) {
        return encode(attendance, homeSheet, homeStyle, awaySheet, awayStyle, null);
    }

    /** PITCH-01b: with the ground's bare cells at kick-off (null: none recorded). */
    static String encode(int attendance, TeamSheet homeSheet, TeamStyle homeStyle, TeamSheet awaySheet,
            TeamStyle awayStyle, boolean[] bare) {
        if (bare != null && bare.length != CELLS) {
            throw new IllegalArgumentException("bare cells " + bare.length);
        }
        byte[] knocks = knocks(homeSheet, awaySheet);
        ByteBuffer b = ByteBuffer.allocate(4 + 2 * sideBytes(RATINGS) + (bare == null ? 0 : BARE_BYTES)
                + (knocks == null ? 0 : KNOCK_BYTES));
        b.putInt(attendance);
        side(b, homeSheet, homeStyle);
        side(b, awaySheet, awayStyle);
        if (bare != null) {
            byte[] bits = new byte[BARE_BYTES];
            for (int k = 0; k < CELLS; k++) {
                if (bare[k]) {
                    bits[k >> 3] |= (byte) (1 << (k & 7));
                }
            }
            b.put(bits);
        }
        if (knocks != null) {
            b.put(knocks);
        }
        return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(b.array());
    }

    /** The snapshot, or null when the text is not a snapshot this version reads. */
    static Decoded decode(String text) {
        if (text == null || !(text.startsWith(PREFIX) || text.startsWith(PREFIX_V3) || text.startsWith(PREFIX_V2)
                || text.startsWith(PREFIX_V1))) {
            return null;
        }
        int ratings = text.startsWith(PREFIX) ? RATINGS : text.startsWith(PREFIX_V3) ? RATINGS_V3
                : text.startsWith(PREFIX_V2) ? RATINGS_V2 : RATINGS_V1;
        try {
            ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(text.substring(PREFIX.length())));
            int base = 4 + 2 * sideBytes(ratings);
            int extra = b.remaining() - base;
            boolean withBare = ratings == RATINGS && (extra == BARE_BYTES || extra == BARE_BYTES + KNOCK_BYTES);
            boolean withKnocks = ratings == RATINGS && (extra == KNOCK_BYTES || extra == BARE_BYTES + KNOCK_BYTES);
            if (extra != 0 && !withBare && !withKnocks) {
                return null;
            }
            int knockAt = base + (withBare ? BARE_BYTES : 0);
            int attendance = b.getInt();
            TeamSheet[] sheets = new TeamSheet[2];
            TeamStyle[] styles = new TeamStyle[2];
            for (int i = 0; i < 2; i++) {
                Shape shape = Shape.values()[b.get()];
                styles[i] = TeamStyle.values()[b.get()];
                List<AthleteInputs> players = new ArrayList<>(11);
                for (int s = 0; s < 11; s++) {
                    Position pos = Position.values()[b.get()];
                    double[] r = new double[RATINGS];
                    java.util.Arrays.fill(r, AthleteInputs.AVERAGE);
                    for (int k = 0; k < ratings; k++) {
                        r[k] = (b.get() & 0xFF) / 8.0;
                    }
                    if (ratings == RATINGS_V3) {
                        r[IQ] = derivedIq(r);
                    }
                    double age = b.get() & 0xFF;
                    double condition = (b.get() & 0xFF) / 100.0;
                    int pads = b.get();
                    int k = withKnocks ? b.get(knockAt + 11 * i + s) & 0xFF : 100;
                    players.add(new AthleteInputs(pos, r[0], r[1], r[2], r[3], r[4], r[5], age, condition,
                            pads == 0 ? null : Boolean.valueOf(pads == 2), r[6], r[7], r[8], r[9], r[10], r[11],
                            r[12], Traits.of(java.util.Arrays.copyOfRange(r, RATINGS_V2, RATINGS)),
                            k == 100 ? 1.0 : Math.max(1, k) / 100.0));
                }
                sheets[i] = new TeamSheet(shape, players);
            }
            boolean[] bare = null;
            if (withBare) {
                bare = new boolean[CELLS];
                for (int k = 0; k < CELLS; k++) {
                    bare[k] = (b.get(base + (k >> 3)) & (1 << (k & 7))) != 0;
                }
            }
            return new Decoded(attendance, sheets[0], styles[0], sheets[1], styles[1], bare);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Football sense of an S3 snapshot's athlete from his saved perception, positioning, teamwork and concentration
     * ({@code PlayerAttributeGenerator.deriveFootballIq}, whole numbers).
     */
    static double derivedIq(double[] r) {
        int t = RATINGS_V2;
        return com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator.deriveFootballIq(
                (float) r[t + 4], (float) r[t + 5], (float) r[t + 6], (float) r[12]);
    }

    /** ENG-SIDE: the men's knock factors in 1/100 (home then away), or null when every one rounds to 1. */
    private static byte[] knocks(TeamSheet home, TeamSheet away) {
        byte[] out = new byte[KNOCK_BYTES];
        boolean any = false;
        int n = 0;
        for (TeamSheet sheet : new TeamSheet[] { home, away }) {
            for (AthleteInputs a : sheet.players()) {
                long k = Math.max(1, Math.min(255, Math.round(a.knock() * 100)));
                any |= k != 100;
                if (n < KNOCK_BYTES) {
                    out[n++] = (byte) k;
                }
            }
        }
        return any && n == KNOCK_BYTES ? out : null;
    }

    /** Bytes of one side: shape, style and eleven athletes (position, the ratings, age, condition, pads). */
    private static int sideBytes(int ratings) {
        return 2 + 11 * (ratings + 4);
    }

    private static void side(ByteBuffer b, TeamSheet sheet, TeamStyle style) {
        b.put((byte) sheet.shape().ordinal());
        b.put((byte) style.ordinal());
        for (AthleteInputs a : sheet.players()) {
            b.put((byte) a.position().ordinal());
            for (double r : new double[] { a.speed(), a.acceleration(), a.dexterity(), a.stamina(), a.endurance(),
                    a.strength(), a.kicking(), a.technique(), a.heading(), a.handling(), a.dribbling(), a.tackling(),
                    a.concentration() }) {
                b.put((byte) Math.max(0, Math.min(255, Math.round(r * 8))));
            }
            for (double r : a.traits().toArray()) {
                b.put((byte) Math.max(0, Math.min(255, Math.round(r * 8))));
            }
            b.put((byte) Math.max(1, Math.min(255, Math.round(a.age()))));
            b.put((byte) Math.round(a.condition() * 100));
            b.put((byte) (a.shinPads() == null ? 0 : a.shinPads() ? 2 : 1));
        }
    }
}

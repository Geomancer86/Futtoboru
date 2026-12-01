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

/**
 * F-07b: the exact inputs the ECS engine was built from for one match, compact, so "watch again" does not depend on
 * the players' ratings of today. Saved on the match as {@code "S1:" + Base64} (about 350 bytes of data): the crowd
 * size, then per side the shape, the style and eleven athletes (position, eleven ratings in 1/8 steps, age, condition,
 * shin pads). The ratings are quantised to 1/8 BEFORE the match is played, so the played match and its replay read
 * the same numbers.
 */
final class EngineSnapshot {

    static final String PREFIX = "S1:";
    private static final int ATHLETE_BYTES = 15;
    private static final int SIDE_BYTES = 2 + 11 * ATHLETE_BYTES;

    /** The decoded snapshot. */
    record Decoded(int attendance, TeamSheet homeSheet, TeamStyle homeStyle, TeamSheet awaySheet, TeamStyle awayStyle) {
    }

    private EngineSnapshot() {
    }

    static String encode(int attendance, TeamSheet homeSheet, TeamStyle homeStyle, TeamSheet awaySheet,
            TeamStyle awayStyle) {
        ByteBuffer b = ByteBuffer.allocate(4 + 2 * SIDE_BYTES);
        b.putInt(attendance);
        side(b, homeSheet, homeStyle);
        side(b, awaySheet, awayStyle);
        return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(b.array());
    }

    /** The snapshot, or null when the text is not a snapshot this version reads. */
    static Decoded decode(String text) {
        if (text == null || !text.startsWith(PREFIX)) {
            return null;
        }
        try {
            ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(text.substring(PREFIX.length())));
            if (b.remaining() != 4 + 2 * SIDE_BYTES) {
                return null;
            }
            int attendance = b.getInt();
            TeamSheet[] sheets = new TeamSheet[2];
            TeamStyle[] styles = new TeamStyle[2];
            for (int i = 0; i < 2; i++) {
                Shape shape = Shape.values()[b.get()];
                styles[i] = TeamStyle.values()[b.get()];
                List<AthleteInputs> players = new ArrayList<>(11);
                for (int s = 0; s < 11; s++) {
                    Position pos = Position.values()[b.get()];
                    double[] r = new double[11];
                    for (int k = 0; k < 11; k++) {
                        r[k] = (b.get() & 0xFF) / 8.0;
                    }
                    double age = b.get() & 0xFF;
                    double condition = (b.get() & 0xFF) / 100.0;
                    int pads = b.get();
                    players.add(new AthleteInputs(pos, r[0], r[1], r[2], r[3], r[4], r[5], age, condition,
                            pads == 0 ? null : Boolean.valueOf(pads == 2), r[6], r[7], r[8], r[9], r[10]));
                }
                sheets[i] = new TeamSheet(shape, players);
            }
            return new Decoded(attendance, sheets[0], styles[0], sheets[1], styles[1]);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void side(ByteBuffer b, TeamSheet sheet, TeamStyle style) {
        b.put((byte) sheet.shape().ordinal());
        b.put((byte) style.ordinal());
        for (AthleteInputs a : sheet.players()) {
            b.put((byte) a.position().ordinal());
            for (double r : new double[] { a.speed(), a.acceleration(), a.dexterity(), a.stamina(), a.endurance(),
                    a.strength(), a.kicking(), a.technique(), a.heading(), a.handling(), a.dribbling() }) {
                b.put((byte) Math.max(0, Math.min(255, Math.round(r * 8))));
            }
            b.put((byte) Math.max(1, Math.min(255, Math.round(a.age()))));
            b.put((byte) Math.round(a.condition() * 100));
            b.put((byte) (a.shinPads() == null ? 0 : a.shinPads() ? 2 : 1));
        }
    }
}

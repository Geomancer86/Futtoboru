package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;

/**
 * ANIM-07: what the watch view shows of a shoulder charge, read from the simulation's {@link ContactRecord}s (never
 * written back). The man who put his shoulder in plays {@link Cue#BRACE}; the man charged plays {@link Cue#STAGGER}
 * (off balance, arms out) and is shifted back a little ({@link KnockBack}); both for 0.4 to 0.6 s by the strength of
 * the contact. A man the simulation puts down is left to the fall. Two men charging each other brace and nothing more.
 */
public final class ChargeImpact {

    /** A closing speed of this much (m/s) or more is the strongest charge shown. */
    public static final double FULL_CLOSING_MPS = 6.0;
    /** Shortest and longest pose, s. */
    public static final double MIN_SECONDS = 0.4, MAX_SECONDS = 0.6;
    /** Smallest and largest knock-back, m. */
    public static final double MIN_KNOCK_M = 0.1, MAX_KNOCK_M = 0.45;

    private ChargeImpact() {
    }

    /** Strength 0..1 of a contact from its closing speed (m/s). */
    public static double strength(double closingSpeed) {
        return Math.max(0, Math.min(1, closingSpeed / FULL_CLOSING_MPS));
    }

    /** How long the poses last at {@code strength}. */
    public static double seconds(double strength) {
        return MIN_SECONDS + (MAX_SECONDS - MIN_SECONDS) * Math.max(0, Math.min(1, strength));
    }

    /** How far the man charged is pushed back at {@code strength}, m. */
    public static double knockMetres(double strength) {
        return MIN_KNOCK_M + (MAX_KNOCK_M - MIN_KNOCK_M) * Math.max(0, Math.min(1, strength));
    }

    /** Reads one contact: brace for the charger, stagger and knock-back for the man charged. */
    public static void onContact(ContactRecord c, PoseCues cues, KnockBack knock, double now) {
        if (!c.aCharged && !c.bCharged) {
            return;
        }
        double s = strength(c.closingSpeed);
        double span = seconds(s);
        if (c.aCharged) {
            hit(c.a, c.b, c.bCharged, c.bFall, c.nx, c.ny, s, span, cues, knock, now);
        }
        if (c.bCharged) {
            hit(c.b, c.a, c.aCharged, c.aFall, -c.nx, -c.ny, s, span, cues, knock, now);
        }
    }

    private static void hit(int charger, int charged, boolean chargedToo, int fall, double nx, double ny, double s,
            double span, PoseCues cues, KnockBack knock, double now) {
        if (cues.cue(charger, now) != Cue.BRACE) {
            cues.startSpan(charger, Cue.BRACE, now, span);
        }
        if (chargedToo) {
            return;
        }
        if (fall != ContactRecord.DOWN && cues.cue(charged, now) != Cue.STAGGER) {
            cues.startSpan(charged, Cue.STAGGER, now, span);
        }
        knock.start(charged, nx, ny, s, now);
    }
}

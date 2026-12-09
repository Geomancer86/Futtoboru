package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * VIEW-DARKCUE: the "light is going" cue of a match played into the dusk (era row {@code darkness-cue}, from the
 * 1889 IFAB rule that the referee may stop a match for darkness). View only: the simulation is untouched, a later
 * wire-up shows the real stop. Asked of the era table through the match's {@link AtmosphereContext} (default deny:
 * before 1889-06-01, or with no context, there is only the gloom), and live only when {@link LightGrade#darkness}
 * of the match's moment has passed {@link #MIN_DARK}. Then, on a rhythm fixed by {@link ViewFrame#vfxSeed()} and the
 * view clock (nothing random per frame, so a replay agrees): the referee now and then stops to look at his watch and
 * up at the sky ({@link #glance(double)}), the match flares of {@link AtmosphereEmitters} come thicker ({@link
 * #FLARE_BOOST}), and the caption {@link #CAPTION_KEY} shows once ({@link #captionAlpha(double)}).
 */
public final class DarknessCue {

    /** The caption's bundle key (mods/language/fragments/en_uk/VIEW-DARKCUE.properties). */
    public static final String CAPTION_KEY = "view_darkcue_caption";
    /** VIEW-DARKSTOP: the caption of a match the referee stopped for bad light (VIEW-DARKSTOP.properties). */
    public static final String STOP_CAPTION_KEY = "view_darkstop_caption";
    /** ENG-FOGSTOP: the caption of a match the referee stopped for fog (ENG-FOGSTOP.properties). */
    public static final String FOG_STOP_CAPTION_KEY = "view_fogstop_caption";
    /** Seconds the stop caption takes to fade in after the whistle. placeholder (D30) */
    static final double STOP_FADE_S = 0.8;
    /** The era effect that gates the whole cue. */
    public static final String EFFECT = "darkness-cue";
    /** Darkness (LightGrade.darkness) from which the cue is live. placeholder (D30) */
    static final double MIN_DARK = 0.45;
    /** Seconds between two glances of the referee, shortest and longest. placeholder (D30) */
    static final double GLANCE_PERIOD_MIN = 25, GLANCE_PERIOD_MAX = 45;
    /** How many times more flare sources and chance the cue brings. placeholder (D30) */
    static final double FLARE_BOOST = 2.0;
    /** Seconds the caption stays, with the fade at each end. placeholder (D30) */
    static final double CAPTION_S = 6, CAPTION_FADE_S = 0.8;

    private static final long SALT = 0x4441_524BL;

    private final ViewFrame view;
    private long lastBeat = Long.MIN_VALUE;
    /** View seconds at which the caption first showed; NaN = not yet (it never shows twice). */
    private double captionAt = Double.NaN;

    public DarknessCue(ViewFrame view) {
        this.view = view;
    }

    /** Is the cue live now: era allows it and the light has passed the threshold. */
    public boolean active() {
        return AtmosphereEmitters.allowed(view, EFFECT) && darkness() >= MIN_DARK;
    }

    /** 0 (full light) .. 1 (dusk) for the match's moment; 0 with no date. */
    double darkness() {
        if (view.kickOff() == null) {
            return 0;
        }
        double elevation = LightGrade.elevationAt(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                view.longitude());
        return LightGrade.darkness(elevation);
    }

    /** The factor of the match flares: {@link #FLARE_BOOST} while the cue is live, else 1. */
    public double flareBoost() {
        return active() ? FLARE_BOOST : 1.0;
    }

    /**
     * Call once per live frame. Starts the caption the first time the cue is live, and returns true on the frame the
     * referee begins a glance at his watch (the beats are fixed by the seed and the view clock).
     */
    public boolean glance(double now) {
        if (!active()) {
            return false;
        }
        if (Double.isNaN(captionAt)) {
            captionAt = now;
        }
        long h = VfxEvents.mix(view.vfxSeed() * 31 + SALT);
        double period = GLANCE_PERIOD_MIN + unit(h) * (GLANCE_PERIOD_MAX - GLANCE_PERIOD_MIN);
        double phase = unit(VfxEvents.mix(h)) * period;
        long beat = (long) Math.floor((now + phase) / period);
        long was = lastBeat;
        lastBeat = beat;
        return was != Long.MIN_VALUE && beat != was;
    }

    /** The caption's opacity 0..1 at view time {@code now}: 0 before it first shows and after it has shown. */
    public float captionAlpha(double now) {
        if (Double.isNaN(captionAt) || now < captionAt || now > captionAt + CAPTION_S) {
            return 0f;
        }
        double in = Math.min(1, (now - captionAt) / CAPTION_FADE_S);
        double out = Math.min(1, (captionAt + CAPTION_S - now) / CAPTION_FADE_S);
        return (float) Math.max(0, Math.min(in, out));
    }

    /**
     * VIEW-DARKSTOP: opacity 0..1 of the "Stopped for bad light" caption {@code sinceWhistle} seconds after the
     * referee's whistle (NaN: not yet). It stays up for the rest of the scene, in place of the usual caption.
     */
    public static float stopAlpha(double sinceWhistle) {
        if (Double.isNaN(sinceWhistle) || sinceWhistle < 0) {
            return 0f;
        }
        return (float) Math.min(1, sinceWhistle / STOP_FADE_S);
    }

    /** Whether the caption has shown (or is showing): it is a one-time line. */
    public boolean captionStarted() {
        return !Double.isNaN(captionAt);
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }
}

package com.rndmodgames.futtoboru.audio.crowd;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.CrowdEras;

/**
 * SND-06 (MATCH_SOUND §2): the dynamic crowd as a pure model. It turns the match the viewer shows (gate, ground,
 * score, minute, ball danger, crowd mood, events) into {@link Layers layer gains} for the looping beds and
 * {@link CueRequest one-shot requests} for the crowd bus; SND-07 / SND-05 play them. No libGDX, no simulation
 * import and no simulation RNG: the clock is passed in and the only randomness is the reaction delay, hashed from
 * the view seed. Every number here is {@code placeholder} (D30) unless MATCH_SOUND sources it.
 *
 * <p>The crowd is two supporter groups: the home end (share {@code H}) and the away end ({@code 1 - H}); a
 * neutral ground makes them 50/50. Each group reacts from its own side's point of view, scaled by its share, so a
 * neutral ground splits every reaction in half.
 */
public final class CrowdSoundModel {

    /** A side of the match, also the end of the ground a cue sounds from. */
    public enum Side {
        HOME, AWAY;

        public Side other() {
            return this == HOME ? AWAY : HOME;
        }
    }

    /**
     * Crowd triggers (MATCH_SOUND §2.3). The {@code side} passed with each: {@code GOAL} the scorers;
     * {@code NEAR_MISS}/{@code WOODWORK}/{@code BIG_SAVE} the attackers; {@code FOUL}/{@code CHARGE_FORBIDDEN}/
     * {@code APPEAL_REFUSED} the side the decision goes against; {@code SENDING_OFF}/{@code SUBSTITUTION}/
     * {@code CARRIED_OFF}/{@code INJURY} the man's side; {@code DISPUTED_GOAL} the side that claims it;
     * {@code HALF_TIME}/{@code FULL_TIME} ignore it.
     */
    public enum Trigger {
        GOAL, DISPUTED_GOAL, NEAR_MISS, WOODWORK, BIG_SAVE, FOUL, CHARGE_FORBIDDEN, APPEAL_REFUSED, SENDING_OFF,
        SUBSTITUTION, CARRIED_OFF, INJURY, HALF_TIME, FULL_TIME
    }

    /** One crowd one-shot to play at {@code atMs} (model clock) from {@code end} of the ground. */
    public record CueRequest(String cueId, float gain, Side end, long atMs) {
    }

    /** Loop gains, 0..1, already scaled by the gate gain; a layer the era lacks is 0. */
    public record Layers(float murmur, float excite, float jeer, float chant) {
    }

    /** Reaction delay window (MATCH_SOUND §2.3): a crowd reacts, it does not predict. */
    public static final int DELAY_MIN_MS = 150;
    public static final int DELAY_MAX_MS = 400;

    // placeholder (D30) numbers below
    static final float GATE_GAIN_MIN = 0.15f;
    static final float RAIN_THIN = 0.85f;
    static final float ATTACK_S = 0.4f;
    static final float RELEASE_S = 2.5f;
    static final float DANGER_ZONE_M = 30f;
    static final float SWING_OUTCOME = 1.3f;
    static final float SWING_LATE = 1.2f;
    static final float SWING_CUP = 1.2f;
    static final float SWING_CAP = 1.6f;
    static final int SWING_LATE_AFTER_MIN = 80;
    static final int TENSION_AFTER_MIN = 70;
    static final long GOAL_HOLD_MS = 6000;
    static final long CHANCE_HOLD_MS = 1500;
    static final long DISPUTE_HOLD_MS = 3000;
    static final long HUSH_MS = 4000;
    static final long CHANT_AFTER_GOAL_MS = 20000;
    static final long APPLAUSE_AFTER_ROAR_MS = 1500;
    static final long FULL_TIME_FADE_MS = 6000;
    static final float IDLE_EXCITEMENT = 0.2f;

    private final CrowdEras.Era era;
    private final long viewSeed;
    private long cueCounter;

    private int gate;
    private int capacity;
    private boolean neutral;
    private boolean cupTie;
    private boolean rain;
    private int minute;
    private int homeGoals;
    private int awayGoals;
    private float mood;
    private float danger;
    private Side attacking = Side.HOME;

    private float excitement;
    private long lastUpdateMs = Long.MIN_VALUE;
    private long holdUntilMs = Long.MIN_VALUE;
    private float holdLevel;
    private Side holdSide = Side.HOME;
    private long hushUntilMs = Long.MIN_VALUE;
    private long homeGoalAtMs = Long.MIN_VALUE;
    private long fullTimeAtMs = Long.MIN_VALUE;
    private long nowMs;

    public CrowdSoundModel(CrowdEras.Era era, long viewSeed) {
        this.era = era;
        this.viewSeed = viewSeed;
    }

    // ---- inputs ----

    /** Gate and ground: the gate against the ground's capacity, a neutral ground, a cup tie. */
    public void setGround(int gate, int capacity, boolean neutral, boolean cupTie) {
        this.gate = Math.max(0, gate);
        this.capacity = capacity;
        this.neutral = neutral;
        this.cupTie = cupTie;
    }

    public void setRain(boolean rain) {
        this.rain = rain;
    }

    /** Minute and score as shown; at a {@code GOAL} event the score must still be the one before the goal. */
    public void setMatchState(int minute, int homeGoals, int awayGoals) {
        this.minute = minute;
        this.homeGoals = homeGoals;
        this.awayGoals = awayGoals;
    }

    /** Crowd mood, -1 angry .. 1 cheering (weighted mean of the crowd's mood). */
    public void setMood(float mood) {
        this.mood = clamp(mood, -1f, 1f);
    }

    /**
     * Ball zone: distance to the goal the {@code attacking} side attacks and the ball speed toward it (m/s). Danger
     * rises inside {@value #DANGER_ZONE_M} m and with speed toward goal.
     */
    public void setBall(float metresToGoal, float speedTowardGoal, Side attacking) {
        this.attacking = attacking;
        float near = clamp(1f - metresToGoal / DANGER_ZONE_M, 0f, 1f);
        float pace = clamp(speedTowardGoal / 20f, 0f, 1f);
        this.danger = near * (0.7f + 0.3f * pace);
    }

    /** Advances the excitement envelope to {@code nowMs} (attack {@value #ATTACK_S} s, release {@value #RELEASE_S} s). */
    public void update(long nowMs) {
        if (lastUpdateMs == Long.MIN_VALUE) {
            lastUpdateMs = nowMs;
        }
        float dt = Math.max(0, nowMs - lastUpdateMs) / 1000f;
        lastUpdateMs = nowMs;
        this.nowMs = nowMs;
        float target = excitementTarget(nowMs);
        if (target > excitement) {
            excitement = Math.min(target, excitement + dt / ATTACK_S);
        } else {
            excitement = Math.max(target, excitement - dt / RELEASE_S);
        }
    }

    // ---- derived state ----

    /** {@code g}: {@code clamp(sqrt(gate / ref), 0.15, 1)}, rain thins it. */
    public float gateGain() {
        float g = clamp((float) Math.sqrt(gate / (double) era.refGate()), GATE_GAIN_MIN, 1f);
        return rain ? g * RAIN_THIN : g;
    }

    /** {@code fill}: gate / capacity; an unknown capacity counts as full. */
    public float fill() {
        return capacity <= 0 ? 1f : clamp(gate / (float) capacity, 0f, 1f);
    }

    /** {@code H}: 0.5 on a neutral ground, else the era's home share. */
    public float homeShare() {
        return neutral ? 0.5f : era.homeShare();
    }

    public float share(Side side) {
        return side == Side.HOME ? homeShare() : 1f - homeShare();
    }

    /** {@code T}: close and late raises it, a cup tie adds 0.2. */
    public float tension() {
        float t = Math.abs(homeGoals - awayGoals) <= 1 && minute > TENSION_AFTER_MIN ? 0.5f : 0f;
        return clamp(t + (cupTie ? 0.2f : 0f), 0f, 1f);
    }

    public float danger() {
        return danger;
    }

    public float excitement() {
        return excitement;
    }

    /** Score swing of a goal by {@code scorer} on the current (pre-goal) score and minute. */
    public float swing(Side scorer) {
        int mine = scorer == Side.HOME ? homeGoals : awayGoals;
        int theirs = scorer == Side.HOME ? awayGoals : homeGoals;
        float s = 1f;
        if (mine <= theirs) { // loss to draw or draw to win
            if (mine + 1 >= theirs) {
                s *= SWING_OUTCOME;
            }
        }
        if (minute >= SWING_LATE_AFTER_MIN) {
            s *= SWING_LATE;
        }
        if (cupTie) {
            s *= SWING_CUP;
        }
        return Math.min(s, SWING_CAP);
    }

    /** The loop gains now (call {@link #update} first). */
    public Layers layers() {
        float g = gateGain();
        float fade = fullTimeAtMs == Long.MIN_VALUE ? 1f
                : clamp(1f - (nowMs - fullTimeAtMs) / (float) FULL_TIME_FADE_MS, 0f, 1f);
        float hush = nowMs < hushUntilMs ? 0.5f : 1f;
        float murmur = has(AudioCues.BED_MURMUR) ? g * (0.55f + 0.15f * fill()) * hush : 0f;
        Side exciteSide = nowMs < holdUntilMs ? holdSide : attacking;
        float excite = has(AudioCues.BED_EXCITE) ? g * excitement * share(exciteSide) : 0f;
        float jeer = has(AudioCues.BED_JEER) ? g * Math.max(0f, -mood) * 0.7f : 0f;
        boolean chantTime = excitement < IDLE_EXCITEMENT
                || (homeGoalAtMs != Long.MIN_VALUE && nowMs - homeGoalAtMs < CHANT_AFTER_GOAL_MS);
        float chant = has(AudioCues.CHANT) && chantTime ? g * homeShare() * (0.3f + Math.max(0f, mood)) : 0f;
        return new Layers(clamp01(murmur * fade), clamp01(excite * fade), clamp01(jeer * fade),
                clamp01(chant * fade));
    }

    // ---- events ----

    /**
     * A crowd trigger at {@code nowMs}: updates the envelope state and returns the one-shots to play, each delayed
     * {@value #DELAY_MIN_MS}-{@value #DELAY_MAX_MS} ms by the view seed. A {@code GOAL} also adds it to the score.
     */
    public List<CueRequest> onEvent(Trigger trigger, Side side, long nowMs) {
        this.nowMs = nowMs;
        float g = gateGain();
        List<CueRequest> out = new ArrayList<>();
        long at = nowMs + reactionDelayMs();
        switch (trigger) {
            case GOAL -> {
                float swing = swing(side);
                out.add(new CueRequest(cheerCue(side), clamp01(g * share(side) * swing), side, at));
                if (side == Side.HOME) {
                    out.add(new CueRequest(AudioCues.APPLAUSE, clamp01(g * share(side) * 0.6f), side,
                            at + APPLAUSE_AFTER_ROAR_MS));
                    homeGoalAtMs = nowMs;
                }
                out.add(new CueRequest(AudioCues.GROAN, clamp01(g * share(side.other())), side.other(), at));
                hold(nowMs, GOAL_HOLD_MS, 1f, side);
                if (side == Side.HOME) {
                    homeGoals++;
                } else {
                    awayGoals++;
                }
            }
            case DISPUTED_GOAL -> hold(nowMs, DISPUTE_HOLD_MS, 0.8f, side);
            case NEAR_MISS, WOODWORK, BIG_SAVE -> {
                out.add(new CueRequest(AudioCues.OOH, clamp01(g * share(side) * (0.6f + 0.4f * danger)), side, at));
                if (trigger == Trigger.BIG_SAVE) {
                    Side keeper = side.other();
                    out.add(new CueRequest(AudioCues.APPLAUSE, clamp01(g * share(keeper) * 0.6f), keeper,
                            at + APPLAUSE_AFTER_ROAR_MS));
                }
                hold(nowMs, CHANCE_HOLD_MS, 0.7f, side);
            }
            case FOUL, CHARGE_FORBIDDEN, APPEAL_REFUSED ->
                out.add(new CueRequest(AudioCues.BOO, clamp01(g * share(side) * 0.8f), side, at));
            case SENDING_OFF -> {
                out.add(new CueRequest(AudioCues.BOO, clamp01(g * share(side)), side, at));
                Side other = side.other();
                out.add(new CueRequest(cheerCue(other), clamp01(g * share(other)), other, at));
            }
            case SUBSTITUTION ->
                out.add(new CueRequest(AudioCues.APPLAUSE, clamp01(g * share(side) * 0.6f), side, at));
            case CARRIED_OFF -> {
                out.add(new CueRequest(AudioCues.APPLAUSE, clamp01(g * 0.6f), side, at));
                hushUntilMs = nowMs + HUSH_MS;
            }
            case INJURY -> hushUntilMs = nowMs + HUSH_MS;
            case HALF_TIME -> {
                for (Side end : Side.values()) {
                    int lead = lead(end);
                    float size = clamp01(g * share(end) * 0.7f);
                    if (lead > 0) {
                        out.add(new CueRequest(AudioCues.APPLAUSE, size, end, at));
                    } else if (lead <= -2) {
                        out.add(new CueRequest(AudioCues.BOO, size, end, at));
                    }
                }
            }
            case FULL_TIME -> {
                for (Side end : Side.values()) {
                    int lead = lead(end);
                    float size = clamp01(g * share(end));
                    if (lead > 0) {
                        out.add(new CueRequest(cheerCue(end), size, end, at));
                        out.add(new CueRequest(AudioCues.APPLAUSE, size, end, at + APPLAUSE_AFTER_ROAR_MS));
                    } else if (lead == 0) {
                        out.add(new CueRequest(AudioCues.APPLAUSE, size, end, at));
                    } else {
                        out.add(new CueRequest(AudioCues.BOO, size, end, at));
                        out.add(new CueRequest(AudioCues.GROAN, size, end, at));
                    }
                }
                fullTimeAtMs = nowMs;
            }
            default -> {
            }
        }
        return Collections.unmodifiableList(out);
    }

    /** Next reaction delay, {@value #DELAY_MIN_MS}..{@value #DELAY_MAX_MS} ms, a pure hash of view seed and count. */
    long reactionDelayMs() {
        long z = viewSeed + 0x9E3779B97F4A7C15L * (++cueCounter);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return DELAY_MIN_MS + Math.floorMod(z, DELAY_MAX_MS - DELAY_MIN_MS + 1);
    }

    public CrowdEras.Era era() {
        return era;
    }

    private String cheerCue(Side end) {
        return end == Side.HOME ? AudioCues.ROAR : AudioCues.AWAY_CHEER;
    }

    private int lead(Side side) {
        return side == Side.HOME ? homeGoals - awayGoals : awayGoals - homeGoals;
    }

    private void hold(long nowMs, long forMs, float level, Side side) {
        if (nowMs >= holdUntilMs || level >= holdLevel) {
            holdUntilMs = nowMs + forMs;
            holdLevel = level;
            holdSide = side;
        }
    }

    private float excitementTarget(long nowMs) {
        float base = clamp(0.8f * danger + 0.3f * tension(), 0f, 1f);
        return nowMs < holdUntilMs ? Math.max(base, holdLevel) : base;
    }

    private boolean has(String layer) {
        return era.hasLayer(layer);
    }

    private static float clamp01(float v) {
        return clamp(v, 0f, 1f);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}

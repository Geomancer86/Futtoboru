package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * SND-04b (D77, docs/design/MATCH_SOUND.md §1 "Replay"): every cue heard live, kept with its tick beside the
 * {@link ReplayBuffer}, so a replay of tick N plays the cues of tick N again (flagged {@link SoundCues#REPLAY}).
 * A fixed ring of {@link #CAPACITY} cues, oldest dropped, nothing allocated after construction; more than the
 * replay buffer's ~20 s of ticks ever needs at match pace. Pure data: no audio here.
 */
public final class SoundCueRing {

    /** Cues kept (a busy 20 s is well under a hundred). */
    public static final int CAPACITY = 1024;

    private final SoundCues cues = new SoundCues(CAPACITY);

    /** Keeps a copy of {@code live}'s {@code i}-th cue. */
    public void record(SoundCues live, int i) {
        cues.copyFrom(live, i, 0);
    }

    /**
     * Pushes into {@code out} every kept cue whose tick is in {@code (afterTick, toTick]}, oldest first, flagged
     * {@link SoundCues#REPLAY}.
     *
     * @return cues re-emitted
     */
    public int replay(long afterTick, long toTick, SoundCues out) {
        int n = 0;
        for (int i = 0; i < cues.size(); i++) {
            long t = cues.tick(i);
            if (t > afterTick && t <= toTick) {
                out.copyFrom(cues, i, SoundCues.REPLAY);
                n++;
            }
        }
        return n;
    }

    /** Cues kept. */
    public int size() {
        return cues.size();
    }

    /** The kept cues (tests). */
    public SoundCues cues() {
        return cues;
    }

    /** Forgets every cue. */
    public void clear() {
        cues.clear();
    }
}

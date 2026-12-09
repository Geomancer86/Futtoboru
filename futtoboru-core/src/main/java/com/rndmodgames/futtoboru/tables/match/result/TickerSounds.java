package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.AudioManifest;
import com.rndmodgames.futtoboru.audio.Mixer;

/**
 * SND-11 (MATCH_SOUND §5, D77 Q5 A): the sounds of the minute ticker. A pure mapping on {@link MinuteTicker}: it may
 * never play a sound the instant result did not produce. Each {@link #poll()} returns the cue ids ({@link AudioCues})
 * the ticker passed since the last poll:
 * <ul>
 * <li>the first poll of a running ticker: the kick-off whistle ({@code whistle_short}; also the restart when a ticker
 * is rebuilt at the change of ends);</li>
 * <li>a stored goal reached: {@code roar} for a home goal, {@code groan} + {@code away_cheer} for an away goal (the
 * crowd is the home crowd);</li>
 * <li>half time (the {@code holdAt} minute, or minute 45): the long whistle ({@code whistle_half});</li>
 * <li>the end or {@link #skip()}: the full-time whistle ({@code whistle_full}); a skip drops the goals it jumps
 * over.</li>
 * </ul>
 * The era's whistle pattern (1888: one touchline whistle; 1965: three blasts) is the file the manifest holds for
 * that cue in that season ({@link #play}). "Result only" (no ticker) plays nothing. No libGDX here.
 */
public final class TickerSounds {

    private final MinuteTicker ticker;
    private boolean started;
    private boolean halfBlown;
    private boolean fullBlown;
    private int goalsHeard;

    public TickerSounds(MinuteTicker ticker) {
        if (ticker == null) {
            throw new IllegalArgumentException("ticker sounds need a ticker");
        }
        this.ticker = ticker;
        // a ticker rebuilt at the change of ends: what it already told was heard
        this.goalsHeard = ticker.shown().size();
        this.halfBlown = ticker.minute() >= MinuteTicker.HALF && !ticker.held();
    }

    /** The cues the ticker passed since the last poll, in order. */
    public List<String> poll() {
        List<String> out = new ArrayList<>();
        if (fullBlown) {
            return out;
        }
        if (!started) {
            started = true;
            if (!ticker.finished()) {
                out.add(AudioCues.WHISTLE_SHORT);
            }
        }
        List<MinuteTicker.Goal> shown = ticker.shown();
        for (int i = goalsHeard; i < shown.size(); i++) {
            if (shown.get(i).home()) {
                out.add(AudioCues.ROAR);
            } else {
                out.add(AudioCues.GROAN);
                out.add(AudioCues.AWAY_CHEER);
            }
        }
        goalsHeard = Math.max(goalsHeard, shown.size());
        if (!halfBlown && !ticker.finished() && (ticker.held() || ticker.minute() >= MinuteTicker.HALF)) {
            halfBlown = true;
            out.add(AudioCues.WHISTLE_HALF);
        }
        if (ticker.finished()) {
            fullBlown = true;
            out.add(AudioCues.WHISTLE_FULL);
        }
        return out;
    }

    /** One press: the ticker goes to the final score; the goals jumped over make no sound, the full-time whistle does. */
    public List<String> skip() {
        ticker.skip();
        started = true;
        halfBlown = true;
        goalsHeard = ticker.shown().size();
        return poll();
    }

    /**
     * Plays {@code cues} on {@code mixer}, each through its manifest entry for the season starting in {@code year}
     * (first file, mid pitch, the entry's gain). A cue without an entry or a file that season stays silent.
     *
     * @return how many voices started
     */
    public static int play(List<String> cues, Mixer mixer, AudioManifest manifest, int year) {
        int started = 0;
        if (mixer == null || manifest == null) {
            return 0;
        }
        for (String id : cues) {
            AudioManifest.Entry e = manifest.entry(id, year);
            if (e == null || e.files().isEmpty() || e.loop()) {
                continue;
            }
            AudioManifest.Variant v = e.files().get(0);
            int handle = mixer.load(AudioManifest.ROOT + v.file());
            float pitch = (e.pitchMin() + e.pitchMax()) / 2f;
            if (mixer.play(e.spec(), handle, e.gain(), pitch, 0f, v.durationMs()) >= 0) {
                started++;
            }
        }
        return started;
    }
}

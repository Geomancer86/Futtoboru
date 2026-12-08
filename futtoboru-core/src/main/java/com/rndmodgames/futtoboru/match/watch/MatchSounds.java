package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.AudioManifest;
import com.rndmodgames.futtoboru.audio.CrowdEras;
import com.rndmodgames.futtoboru.audio.GameAudio;
import com.rndmodgames.futtoboru.audio.Mixer;
import com.rndmodgames.futtoboru.audio.crowd.CrowdSoundModel;
import com.rndmodgames.futtoboru.match.ecs.view.CrowdLayout;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCue;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCues;
import com.rndmodgames.futtoboru.match.ecs.view.ViewCamera;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.system.Log;

/**
 * SND-05 (D77, docs/design/MATCH_SOUND.md §1-§3): the watched match's sound. Each frame it drains the view's
 * {@link SoundCues}, resolves each cue to its {@code audio/sounds.json} entry for the match's season (era variant,
 * by-strength layer or a variant from the cue's own seed, pitch from that seed, pan, strength to gain, the cue's delay)
 * and plays it through the game's {@link Mixer}; crowd-trigger cues go to the {@link CrowdSoundModel}, whose one-shot
 * requests are played the same way.
 * <p>SND-07 (MATCH_SOUND §2.2-§2.3): the crowd beds ({@code bed_murmur}, {@code bed_excite}, {@code bed_jeer}, and
 * from 1965 the wordless {@code chant}) loop from the first frame, each at its {@link CrowdSoundModel#layers() layer
 * gain}, eased frame to frame ({@link #BED_SLEW_PER_S}) so the layers crossfade rather than step. The ball's zone and
 * speed toward goal feed the model's danger. Crowd one-shots sound from the end their supporters stand at
 * ({@link CrowdLayout#supportersEndX}, panned against the camera); a home crowd all round the ground is centred. An
 * injury hushes the murmur; half and full time get their reactions, and full time fades the beds (the model's 6 s).
 * <ul>
 * <li><b>Pause</b> stops every one-shot and holds the delayed ones until play goes on; the beds hold at
 * {@link #PAUSE_BED_GAIN} of their level.</li>
 * <li><b>Speed</b> thinning is already in the cues ({@code SoundCue.heardAt}).</li>
 * <li><b>Skip to the end</b>: what is sounding stops and exactly one full-time whistle plays (none if full time has
 * already been whistled); every cue after that is dropped; the beds fade out over {@link #SKIP_FADE_MS} ms.</li>
 * <li><b>Replay</b> cues play at {@link #REPLAY_GAIN}; the crowd does not react to a replay again.</li>
 * <li><b>Dispose</b> stops every voice ({@link Mixer#stopAll}).</li>
 * </ul>
 * Output only: nothing here is read by the simulation, and every pick is a hash of the cue's seed (no RNG).
 */
public final class MatchSounds {

    /** Replayed cues play at this share of their live gain (placeholder, D30). */
    public static final float REPLAY_GAIN = 0.6f;
    /** A cue far from the camera centre ({@link SoundCues#FAR}) loses this many dB (MATCH_SOUND §1). */
    public static final float FAR_DB = -4f;
    /** Pan limit (MATCH_SOUND §1). */
    public static final float PAN_LIMIT = 0.8f;
    /** SND-07: the crowd beds, in {@link CrowdSoundModel.Layers} order. */
    static final String[] BEDS = { AudioCues.BED_MURMUR, AudioCues.BED_EXCITE, AudioCues.BED_JEER, AudioCues.CHANT };
    /** SND-07: paused, the beds hold at this share of their level (MATCH_SOUND §3: 20 %). */
    public static final float PAUSE_BED_GAIN = 0.2f;
    /** SND-07: skip to the end fades the beds out over this long (MATCH_SOUND §3). */
    public static final long SKIP_FADE_MS = 500;
    /** SND-07: a bed's gain moves at most this much per second (the crossfade between layers; placeholder, D30). */
    static final float BED_SLEW_PER_S = 4f;
    /** SND-07: half the view width (m) before the camera knows its size. */
    static final double DEFAULT_HALF_VIEW_M = 30.0;
    /** Strength 0 still plays at this share of the entry's gain (placeholder, D30). */
    static final float STRENGTH_FLOOR = 0.4f;
    /** Played sounds kept for the log (tests, the sound panel). */
    static final int LOG_SIZE = 256;

    /** One sound sent to the mixer (or refused by it: {@code voice < 0}). */
    public record Played(String cueId, String file, float volume, float pitch, float pan, long atMs, boolean replay,
            long voice) {
    }

    private record Pending(AudioManifest.Entry entry, AudioManifest.Variant file, float volume, float pitch, float pan,
            long dueMs, boolean replay) {
    }

    private final Mixer mixer;
    private final AudioManifest manifest;
    private final int season;
    private final boolean cupTie;
    private final LongSupplier clock;
    private final CrowdSoundModel crowd;

    private final List<Pending> pending = new ArrayList<>();
    private final List<Long> oneShots = new ArrayList<>();
    private final ArrayDeque<Played> log = new ArrayDeque<>();
    private final Set<String> silentLogged = new HashSet<>();
    private boolean paused;
    private long pausedAtMs;
    private boolean skipped;
    private boolean fullTimeHeard;
    private boolean halfTimeHeard;
    private boolean disposed;

    // SND-07: the beds
    private final long[] bedVoice = { -1, -1, -1, -1 };
    private final float[] bedEntryGain = new float[BEDS.length];
    private final float[] bedGain = new float[BEDS.length];
    private boolean bedsStarted;
    private long lastBedMs = Long.MIN_VALUE;
    private CrowdSoundModel.Layers lastLayers = new CrowdSoundModel.Layers(0f, 0f, 0f, 0f);
    private long skippedAtMs;
    private final long viewSeed;
    // SND-07: where the camera and the ends are this frame (one-shot pan), the ball last frame (speed to goal)
    private double camX;
    private double halfView = DEFAULT_HALF_VIEW_M;
    private double halfLength;
    private boolean neutral;
    private double lastBallX = Double.NaN;
    private long lastBallMs;

    /**
     * @param season start year of the match's season (picks the era entries: 1888 the touchline whistle, 1965 the
     *               referee's)
     * @param viewSeed the view's seed ({@link ViewFrame#vfxSeed()}): the crowd's reaction delays
     */
    public MatchSounds(Mixer mixer, AudioManifest manifest, CrowdEras eras, int season, long viewSeed, boolean cupTie,
            LongSupplier clock) {
        this.mixer = mixer;
        this.manifest = manifest;
        this.season = season;
        this.cupTie = cupTie;
        this.clock = clock;
        this.viewSeed = viewSeed;
        this.crowd = new CrowdSoundModel(eras.forSeason(season), viewSeed);
    }

    /** The game's sound for one watched match: the game mixer, the shipped manifests, the wall clock. */
    public static MatchSounds forMatch(int season, long viewSeed, boolean cupTie) {
        MatchSounds s = new MatchSounds(GameAudio.mixer(), AudioManifest.loadShipped(), CrowdEras.loadShipped(),
                season, viewSeed, cupTie, System::currentTimeMillis);
        Log.info(Log.UI_MATCH, "MatchSounds", startLine(s.mixer.isMuted(), season, s.crowd.era().id()));
        return s;
    }

    /** FIX-POSTMATCH-SND-KITS: the start log says muted when the player's sound is off (it said "on" regardless). */
    static String startLine(boolean muted, int season, String eraId) {
        return "match sound " + (muted ? "muted (sound off in Settings)" : "on") + ", season " + season
                + ", crowd era " + eraId;
    }

    /**
     * Per frame, after the viewer drew: feeds the crowd model, drains the view's cues, plays what is due.
     *
     * @param paused the viewer is paused (menu, stats, the pause button)
     */
    public void update(ViewFrame view, boolean paused) {
        if (disposed) {
            return;
        }
        long now = clock.getAsLong();
        SoundCues cues = view.soundCues();
        if (paused != this.paused) {
            setPaused(paused, now);
        }
        if (skipped) {
            cues.clear(); // nothing is heard after the skip; the beds fade out
            float fade = 1f - Math.max(0, now - skippedAtMs) / (float) SKIP_FADE_MS;
            if (fade <= 0f) {
                stopBeds();
            } else {
                applyBeds(lastLayers, fade, now, false);
            }
            mixer.tick();
            return;
        }
        if (paused) {
            cues.clear(); // nothing is heard while paused; the beds hold, lowered
            applyBeds(lastLayers, PAUSE_BED_GAIN, now, true);
            mixer.tick();
            return;
        }
        readView(view, now);
        crowd.setGround(view.crowdSize(), view.crowdCapacity(), view.crowdNeutral(), cupTie);
        crowd.setMood((float) view.crowdMood());
        crowd.setMatchState(minuteOf(view), view.homeGoals(), view.awayGoals());
        crowd.update(now);
        for (int i = 0; i < cues.size(); i++) {
            drain(cues, i, now);
        }
        cues.clear();
        playDue(now);
        if (!bedsStarted) {
            startBeds();
        }
        lastLayers = crowd.layers();
        applyBeds(lastLayers, 1f, now, true);
        mixer.tick();
    }

    /** SND-07: camera and ends for the one-shot pan; the ball's zone and speed toward goal for the danger. */
    private void readView(ViewFrame view, long now) {
        ViewCamera cam = view.viewCamera();
        camX = cam.x();
        double half = cam.worldX(cam.orthoWidth(), 0) - camX;
        halfView = half > 1 ? half : DEFAULT_HALF_VIEW_M;
        halfLength = view.pitch().halfLength();
        neutral = view.crowdNeutral();
        double bx = view.ballViewX();
        if (Double.isNaN(bx)) {
            return;
        }
        int end = bx >= 0 ? 1 : -1;
        int homeSign = view.homeAttackSign() == 0 ? 1 : view.homeAttackSign();
        CrowdSoundModel.Side attacking = end == homeSign ? CrowdSoundModel.Side.HOME : CrowdSoundModel.Side.AWAY;
        double speed = 0;
        if (!Double.isNaN(lastBallX) && now > lastBallMs) {
            speed = (bx - lastBallX) / ((now - lastBallMs) / 1000.0) * end;
        }
        lastBallX = bx;
        lastBallMs = now;
        crowd.setBall((float) Math.max(0, halfLength - Math.abs(bx)), (float) speed, attacking);
    }

    /** SND-07: starts each bed the era and the manifest have, silent; {@link #applyBeds} raises it. */
    private void startBeds() {
        bedsStarted = true;
        for (int i = 0; i < BEDS.length; i++) {
            if (!crowd.era().hasLayer(BEDS[i])) {
                continue; // no chant before the 1960s
            }
            AudioManifest.Entry entry = entryOf(BEDS[i]);
            if (entry == null || !entry.loop() || entry.files().isEmpty()) {
                continue;
            }
            List<AudioManifest.Variant> files = entry.files();
            AudioManifest.Variant file = files.get((int) Long.remainderUnsigned(mix(viewSeed + i), files.size()));
            int handle = mixer.openStream(AudioManifest.ROOT + file.file());
            long voice = mixer.loop(entry.spec(), handle, 0f, 1f, 0f);
            if (voice >= 0) {
                bedVoice[i] = voice;
                bedEntryGain[i] = entry.gain();
                bedGain[i] = 0f;
            }
        }
    }

    /** SND-07: each bed toward its layer gain x {@code factor}, eased ({@code slew}) or set at once. */
    private void applyBeds(CrowdSoundModel.Layers layers, float factor, long now, boolean slew) {
        float dt = lastBedMs == Long.MIN_VALUE ? 0f : Math.max(0, now - lastBedMs) / 1000f;
        lastBedMs = now;
        float[] target = { layers.murmur(), layers.excite(), layers.jeer(), layers.chant() };
        for (int i = 0; i < BEDS.length; i++) {
            if (bedVoice[i] < 0) {
                continue;
            }
            float want = target[i] * bedEntryGain[i] * factor;
            float g = want;
            if (slew) {
                float step = BED_SLEW_PER_S * dt;
                g = want > bedGain[i] ? Math.min(want, bedGain[i] + step) : Math.max(want, bedGain[i] - step);
            }
            bedGain[i] = g;
            mixer.setVolume(bedVoice[i], g);
        }
    }

    private void stopBeds() {
        for (int i = 0; i < BEDS.length; i++) {
            if (bedVoice[i] >= 0) {
                mixer.stop(bedVoice[i]);
                bedVoice[i] = -1;
                bedGain[i] = 0f;
            }
        }
    }

    private void setPaused(boolean on, long now) {
        this.paused = on;
        if (on) {
            pausedAtMs = now;
            stopOneShots();
        } else {
            long held = Math.max(0, now - pausedAtMs);
            for (int i = 0; i < pending.size(); i++) {
                Pending p = pending.get(i);
                pending.set(i, new Pending(p.entry(), p.file(), p.volume(), p.pitch(), p.pan(), p.dueMs() + held,
                        p.replay()));
            }
        }
    }

    private void drain(SoundCues cues, int i, long now) {
        SoundCue cue = cues.cue(i);
        boolean replay = cues.replayed(i);
        if (cue.bus() == SoundCue.Bus.CROWD) {
            if (!replay) {
                crowdTrigger(cue, cues.home(i), cues.strength(i), now);
            }
            return;
        }
        if (cue == SoundCue.WHISTLE_FULL && !replay) {
            if (!fullTimeHeard) {
                crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.FULL_TIME, null, now));
            }
            fullTimeHeard = true;
        } else if (cue == SoundCue.WHISTLE_HALF && !replay && !halfTimeHeard) {
            halfTimeHeard = true;
            crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.HALF_TIME, null, now));
        }
        AudioManifest.Entry entry = entryOf(cue.id());
        if (entry == null || entry.loop() || entry.files().isEmpty()) {
            return;
        }
        boolean wet = cues.wet(i) && !entry.wetFiles().isEmpty();
        List<AudioManifest.Variant> files = wet ? entry.wetFiles() : entry.files();
        int n = files.size();
        int pick = "by-strength".equals(entry.layers())
                ? Math.min(n - 1, (int) (cues.strength(i) * n))
                : cues.variant(i, n);
        float pitch = pitchOf(entry, cues.seed(i)) * (cues.wet(i) ? entry.wetPitchFactor() : 1f);
        float volume = entry.gain() * (STRENGTH_FLOOR + (1f - STRENGTH_FLOOR) * (float) cues.strength(i));
        if (cues.far(i)) {
            volume *= Mixer.dbToGain(FAR_DB);
        }
        if (replay) {
            volume *= REPLAY_GAIN;
        }
        float pan = clamp((float) cues.pan(i), -PAN_LIMIT, PAN_LIMIT);
        pending.add(new Pending(entry, files.get(pick), volume, pitch, pan,
                now + Math.round(cues.delay(i) * 1000.0), replay));
    }

    /** What happened, as the crowd model's trigger (MATCH_SOUND §2.3). */
    private void crowdTrigger(SoundCue cue, boolean home, double strength, long now) {
        CrowdSoundModel.Side side = home ? CrowdSoundModel.Side.HOME : CrowdSoundModel.Side.AWAY;
        switch (cue) {
            case CROWD_GOAL_HOME -> crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.GOAL, CrowdSoundModel.Side.HOME, now));
            case CROWD_GOAL_AWAY -> crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.GOAL, CrowdSoundModel.Side.AWAY, now));
            case CROWD_NEAR_MISS -> crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.NEAR_MISS, side, now));
            case CROWD_FOUL_HOME -> crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.FOUL, CrowdSoundModel.Side.HOME, now));
            case CROWD_INJURY -> crowdPlay(crowd.onEvent(strength >= 1.0 ? CrowdSoundModel.Trigger.CARRIED_OFF
                    : CrowdSoundModel.Trigger.INJURY, side, now));
            case CROWD_SAVE -> {
                if (strength >= 1.0) { // a big save: the attackers' "ooh", the keeper's end applauds
                    crowdPlay(crowd.onEvent(CrowdSoundModel.Trigger.BIG_SAVE, side.other(), now));
                }
            }
            default -> {
            }
        }
    }

    private void crowdPlay(List<CrowdSoundModel.CueRequest> requests) {
        for (CrowdSoundModel.CueRequest r : requests) {
            AudioManifest.Entry entry = entryOf(r.cueId());
            if (entry == null || entry.loop() || entry.files().isEmpty() || r.gain() <= 0f) {
                continue;
            }
            long seed = mix(r.atMs() * 31 + r.cueId().hashCode());
            AudioManifest.Variant file = entry.files().get((int) Long.remainderUnsigned(seed, entry.files().size()));
            float pan = endPan(r.end() == CrowdSoundModel.Side.HOME, halfLength, neutral, camX, halfView);
            pending.add(new Pending(entry, file, entry.gain() * r.gain(), pitchOf(entry, seed), pan, r.atMs(), false));
        }
    }

    private void playDue(long now) {
        oneShots.removeIf(id -> !mixer.isPlaying(id));
        Iterator<Pending> it = pending.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (p.dueMs() <= now) {
                it.remove();
                play(p.entry(), p.file(), p.volume(), p.pitch(), p.pan(), now, p.replay());
            }
        }
    }

    private void play(AudioManifest.Entry entry, AudioManifest.Variant file, float volume, float pitch, float pan,
            long now, boolean replay) {
        int handle = mixer.load(AudioManifest.ROOT + file.file());
        long voice = mixer.play(entry.spec(), handle, volume, pitch, pan, file.durationMs());
        if (voice >= 0) {
            oneShots.add(voice);
        }
        if (log.size() >= LOG_SIZE) {
            log.removeFirst();
        }
        log.addLast(new Played(entry.id(), file.file(), volume, pitch, pan, now, replay, voice));
    }

    /**
     * "Skip to result": stops what is sounding and drops what waits, then one full-time whistle (none if full time
     * was already whistled); every cue after this is dropped.
     */
    public void skipToEnd() {
        if (disposed || skipped) {
            return;
        }
        skipped = true;
        skippedAtMs = clock.getAsLong();
        stopOneShots();
        pending.clear();
        if (fullTimeHeard) {
            return;
        }
        fullTimeHeard = true;
        AudioManifest.Entry entry = entryOf(AudioCues.WHISTLE_FULL);
        if (entry != null && !entry.files().isEmpty()) {
            play(entry, entry.files().get(0), entry.gain(), 1f, 0f, clock.getAsLong(), false);
        }
    }

    /** Leaving the screen: every voice stops. */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        pending.clear();
        oneShots.clear();
        java.util.Arrays.fill(bedVoice, -1);
        mixer.stopAll();
    }

    private void stopOneShots() {
        for (Long id : oneShots) {
            mixer.stop(id);
        }
        oneShots.clear();
    }

    private AudioManifest.Entry entryOf(String cueId) {
        AudioManifest.Entry e = manifest.entry(cueId, season);
        if (e == null && silentLogged.add(cueId)) {
            Log.debug(Log.UI_MATCH, "MatchSounds", "no sound for cue " + cueId + " in " + season + ": silent");
        }
        return e;
    }

    // ---- views for tests and the sound panel ----

    /** The sounds sent to the mixer, oldest first (the last {@value #LOG_SIZE}). */
    public List<Played> played() {
        return List.copyOf(log);
    }

    /** How many played sounds were of {@code cueId}. */
    public int playedCount(String cueId) {
        int n = 0;
        for (Played p : log) {
            if (p.cueId().equals(cueId)) {
                n++;
            }
        }
        return n;
    }

    /** One-shots started and not yet stopped or finished. */
    public int sounding() {
        oneShots.removeIf(id -> !mixer.isPlaying(id));
        return oneShots.size();
    }

    /** Sounds waiting for their delay. */
    public int waiting() {
        return pending.size();
    }

    /** SND-07: the gain a bed was last set to (0 when it is not playing). */
    public float bedGain(String bedCue) {
        int i = bedIndex(bedCue);
        return i < 0 || bedVoice[i] < 0 ? 0f : bedGain[i];
    }

    /** SND-07: the voice of a bed, -1 when it is not playing. */
    public long bedVoice(String bedCue) {
        int i = bedIndex(bedCue);
        return i < 0 ? -1 : bedVoice[i];
    }

    private static int bedIndex(String bedCue) {
        for (int i = 0; i < BEDS.length; i++) {
            if (BEDS[i].equals(bedCue)) {
                return i;
            }
        }
        return -1;
    }

    public CrowdSoundModel crowd() {
        return crowd;
    }

    public int season() {
        return season;
    }

    // ---- helpers ----

    /**
     * SND-07: the pan of a crowd one-shot from the end its supporters stand at ({@link CrowdLayout#supportersEndX})
     * against the camera centre; a home crowd all round the ground is centred.
     */
    static float endPan(boolean home, double halfLength, boolean neutral, double camX, double halfView) {
        double x = CrowdLayout.supportersEndX(home, halfLength, neutral);
        if (Double.isNaN(x) || !(halfView > 0)) {
            return 0f;
        }
        return clamp((float) ((x - camX) / halfView), -PAN_LIMIT, PAN_LIMIT);
    }

    static int minuteOf(ViewFrame view) {
        return (int) Math.round(view.matchProgress() * 90.0);
    }

    /** A pitch inside the entry's range, from the seed (SplitMix; never the simulation's randomness). */
    static float pitchOf(AudioManifest.Entry entry, long seed) {
        if (entry.pitchMax() <= entry.pitchMin()) {
            return entry.pitchMin();
        }
        double u = (mix(seed ^ 0x5851F42D4C957F2DL) >>> 11) * 0x1.0p-53;
        return (float) (entry.pitchMin() + (entry.pitchMax() - entry.pitchMin()) * u);
    }

    static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}

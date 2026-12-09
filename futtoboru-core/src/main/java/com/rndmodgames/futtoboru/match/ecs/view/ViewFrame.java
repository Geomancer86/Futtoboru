package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;
import java.util.Random;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * The viewer's per-frame context (docs/design/MATCH_VIEWER_PLAN.md §2.1): {@link MatchViewer} fills it before
 * {@code MatchWorld.draw}; every draw pass reads it instead of statics. Besides the {@link FrameContext} values it
 * carries the quality knobs, the camera and batch (null in headless tests) and the viewer's own cosmetic random source,
 * which is never the match fork and may be reseeded by tests. It also holds what the passes share: the pitch being
 * shown, the side-on {@link ViewCamera} (pure maths, also headless) and the {@link ViewArt} (built on the render
 * thread at the first draw with a batch; never in headless runs).
 */
public final class ViewFrame implements FrameContext {

    /** Seed of the cosmetic random source unless reseeded (fixed, so screenshots repeat). */
    public static final long DEFAULT_COSMETIC_SEED = 1888L;
    /** Attendance drawn until the match input gives one (a fair 1888-89 league gate). */
    public static final int DEFAULT_CROWD = 6000;

    private final GraphicsQuality quality;
    private final Random cosmetic = new Random(DEFAULT_COSMETIC_SEED);
    private Camera camera;
    private Batch batch;
    private PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
    private PitchGeometry simPitch;
    private PitchMap pitchMap = PitchMap.IDENTITY;
    private PitchArt.Style pitchStyle = PitchArt.Style.of1888();
    private long groundSeed = DEFAULT_COSMETIC_SEED;
    private com.rndmodgames.futtoboru.match.ecs.PatchPitch patches;
    private float[] turf; // WEAR-01
    private ActorSprites sprites = ActorSprites.NONE;
    private ViewCamera viewCamera = new ViewCamera(pitch);
    private ViewArt art;

    private double alpha;
    private double frameSeconds;
    private double viewSeconds;
    private long tick;
    private double matchSpeed = 1;
    private boolean paused;
    private boolean replaying;
    private boolean plate;
    private double wetness;
    private double windX = Double.NaN;
    private double windY = Double.NaN;
    private Surface surface = Surface.DRY;
    private double tickSeconds = 1.0 / 30;
    private LocalDateTime kickOff;
    private boolean floodlit;
    private double latitude = Double.NaN;
    private double longitude = Double.NaN;
    private String place;
    private double groundBearing = Double.NaN;
    private int crowdSize = DEFAULT_CROWD;
    private int crowdCapacity;
    private GroundStands.Layout stands;
    private boolean crowdNeutral;
    private double crowdMood;
    private CrowdSystem crowd;
    private long crowdSeed = DEFAULT_COSMETIC_SEED;
    private double matchProgress;
    private int period = 1;
    private int homeGoals;
    private int awayGoals;
    private boolean fullTime;
    private boolean abandoned;
    /** ENG-FOGSTOP: why the referee stops it ("darkness", "fog"), null: a lamp failure, played out or unknown. */
    private String abandonWhy;
    private double whistleAt = Double.NaN;
    private boolean cupClimax;
    private final double[] tossEra = { 1, 0, 0 };
    private AtmosphereContext atmosphere;
    private AtmosphereEra atmosphereEra = AtmosphereEra.EMPTY;
    private String groundCountry;
    private EraLook eraLook = EraLook.VICTORIAN;
    /** FUT-03 D-15: goal nets fitted (from the era table), drawn behind the frames. */
    private boolean nets;
    private final GoalMoment moment = new GoalMoment();
    private final PoseCues cues = new PoseCues();
    private final CapWind capWind = new CapWind();
    private final KnockBack knock = new KnockBack();
    private final SetPieceRunUp runUp = new SetPieceRunUp();
    private final BallAids ballAids = new BallAids();
    private final TrainerLife trainers = new TrainerLife();
    private final SubstitutionLife subs = new SubstitutionLife();
    private final CameraShake shake = new CameraShake(DEFAULT_COSMETIC_SEED);
    private final ViewJuice juice = new ViewJuice();
    private final VfxEvents vfx = new VfxEvents();
    private final SoundCues soundCues = new SoundCues();
    private long vfxSeed = DEFAULT_COSMETIC_SEED;
    private ActorLabels.Names names;
    private LabelPass.Mode labelMode = LabelPass.Mode.BALL;
    /** side colours when the sprites know no shirt (placeholders, the debug viewer) */
    static final int FALLBACK_HOME = KitColours.NEUTRAL_LIGHT;
    static final int FALLBACK_AWAY = 0x963430;
    private PreMatchScene intro;
    private PostMatchScene outro;
    private ShootoutScene shootout;
    private HalfTimeScene halfTime;
    private final GoalCelebration celebration;
    private boolean exhibition;
    private com.rndmodgames.futtoboru.data.ExhibitionPlan plan;
    private double pointerX = Double.NaN;
    private double pointerY = Double.NaN;

    public ViewFrame(GraphicsQuality quality) {
        if (quality == null) {
            throw new IllegalArgumentException("quality is required");
        }
        this.quality = quality;
        this.celebration = new GoalCelebration(moment);
    }

    /** Starts a frame: real frame time (not counted while paused), interpolation share, current tick. */
    public void begin(double frameSeconds, double alpha, long tick) {
        this.frameSeconds = frameSeconds > 0 ? frameSeconds : 0;
        if (!paused) {
            this.viewSeconds += this.frameSeconds;
        }
        this.alpha = alpha;
        this.tick = tick;
    }

    @Override
    public double alpha() {
        return alpha;
    }

    @Override
    public double frameSeconds() {
        return frameSeconds;
    }

    /** FUT-03 D-06: the ball trail and squash state (view only). */
    public BallAids ballAids() {
        return ballAids;
    }

    @Override
    public double viewSeconds() {
        return viewSeconds;
    }

    @Override
    public long tick() {
        return tick;
    }

    public double matchSpeed() {
        return matchSpeed;
    }

    void setMatchSpeed(double matchSpeed) {
        this.matchSpeed = matchSpeed;
    }

    /** F-21: the pre-match scene being drawn, or null. */
    public PreMatchScene intro() {
        return intro;
    }

    void setIntro(PreMatchScene intro) {
        this.intro = intro;
    }

    /** ANIM-04: the full-time scene being drawn, or null. */
    public PostMatchScene outro() {
        return outro;
    }

    void setOutro(PostMatchScene outro) {
        this.outro = outro;
    }

    /** ER66-09b: the shoot-out scene being drawn, or null. */
    public ShootoutScene shootout() {
        return shootout;
    }

    void setShootout(ShootoutScene shootout) {
        this.shootout = shootout;
    }

    /** ANIM-05: the half-time scene being drawn, or null. */
    public HalfTimeScene halfTime() {
        return halfTime;
    }

    void setHalfTime(HalfTimeScene halfTime) {
        this.halfTime = halfTime;
    }

    /** ANIM-05: the scorer's hand-shaking team-mates (view state read from the goal moment). */
    public GoalCelebration celebration() {
        return celebration;
    }

    public boolean paused() {
        return paused;
    }

    /** Whether a goal replay is on screen (ANIM-01: the sprite chooser keeps its facing state apart meanwhile). */
    public boolean replaying() {
        return replaying;
    }

    void setReplaying(boolean replaying) {
        this.replaying = replaying;
    }

    /** D-10: whether the goal replay's plate (sepia, newsprint frame) is on; false for live play and lead-in clips. */
    public boolean plate() {
        return plate;
    }

    void setPlate(boolean plate) {
        this.plate = plate;
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }

    /** Pitch wetness 0..1 this frame (the match's {@code PitchConditions}; {@link MatchViewer} copies it). */
    public double wetness() {
        return wetness;
    }

    public void setWetness(double wetness) {
        this.wetness = wetness;
    }

    /** FUT-03 C-12: the air over the ground this frame, m/s (the sim's ball wind, read only); NaN until set. */
    public double windX() {
        return windX;
    }

    public double windY() {
        return windY;
    }

    public void setWind(double windX, double windY) {
        this.windX = windX;
        this.windY = windY;
    }

    /** Ground surface this frame (the match's {@code PitchConditions} at the centre spot; picks snow vs rain). */
    public Surface surface() {
        return surface;
    }

    public void setSurface(Surface surface) {
        this.surface = surface == null ? Surface.DRY : surface;
    }

    /** E-21i: kick-off date and time for the daylight grade; null (scenes with no date) keeps full light. */
    public LocalDateTime kickOff() {
        return kickOff;
    }

    /** Degrees north of the ground; NaN when its place has none stored ({@link LightGrade#DEFAULT_LATITUDE}). */
    public double latitude() {
        return latitude;
    }

    /** Degrees east of the ground; NaN when unknown ({@link LightGrade#DEFAULT_LONGITUDE}). */
    public double longitude() {
        return longitude;
    }

    /** Sets when and where the match is played (the daylight grade); NaN coordinates mean northern England. */
    public void setDaylight(LocalDateTime kickOff, double latitude, double longitude) {
        this.kickOff = kickOff;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** VIEW-NIGHT: the ground has floodlight pylons (the flag); false keeps the plain daylight view. */
    public boolean floodlit() {
        return floodlit;
    }

    public void setFloodlit(boolean floodlit) {
        this.floodlit = floodlit;
    }

    /** C-11 / E-07: the home club's data id, the key of the town's smoke level ({@link FogClimate}); null when unknown. */
    public String place() {
        return place;
    }

    public void setPlace(String clubDataId) {
        this.place = clubDataId;
    }

    /** Length of one simulation tick (velocities from two captured positions). */
    public double tickSeconds() {
        return tickSeconds;
    }

    void setTickSeconds(double tickSeconds) {
        this.tickSeconds = tickSeconds;
    }

    /** Spectators in the ground (crowd density). */
    public int crowdSize() {
        return crowdSize;
    }

    public void setCrowdSize(int crowdSize) {
        this.crowdSize = Math.max(0, crowdSize);
    }

    /** The ground's capacity (E-21-CROWD): the crowd fills as {@link #crowdSize()} over it; 0 = unknown. */
    public int crowdCapacity() {
        return crowdCapacity;
    }

    /** A neutral ground (cup semi-final or final): the crowd is split about 0.8 / 0.2 by half, not home everywhere. */
    public boolean crowdNeutral() {
        return crowdNeutral;
    }

    public void setCrowdNeutral(boolean neutral) {
        this.crowdNeutral = neutral;
    }

    public void setCrowdCapacity(int crowdCapacity) {
        this.crowdCapacity = Math.max(0, crowdCapacity);
    }

    /**
     * STANDS-01: the stands of the ground being drawn ({@link GroundStands}); null keeps the generic crowd (far bank,
     * near line, banks behind both goals) and the fixed touchline props.
     */
    public GroundStands.Layout stands() {
        return stands;
    }

    public void setStands(GroundStands.Layout stands) {
        this.stands = stands;
    }

    /**
     * The crowd's mood, -1 (angry, encroaching) .. 0 (calm) .. 1 (cheering). A view-side value for now; the crowd
     * section simulation (E-18) will drive it.
     */
    public double crowdMood() {
        return crowdMood;
    }

    /**
     * The simulation's crowd (E-18): when set and the world has crowd sections, {@link CrowdPass} takes each figure's
     * mood from the section nearest to him and {@link #crowdMood()} is only the fallback.
     */
    public CrowdSystem crowd() {
        return crowd;
    }

    public void setCrowd(CrowdSystem crowd) {
        this.crowd = crowd;
    }

    public void setCrowdMood(double mood) {
        this.crowdMood = mood < -1 ? -1 : (mood > 1 ? 1 : mood);
    }

    /**
     * CROWD-MOMENTS: seed of the crowd's places and moments, fixed per match (the watch screen sets it from the match
     * key) so the same match always draws the same crowd; separate from {@link #cosmetic()}, whose draws other passes
     * share.
     */
    public long crowdSeed() {
        return crowdSeed;
    }

    public void setCrowdSeed(long seed) {
        this.crowdSeed = seed;
    }

    /**
     * CROWD-MOMENTS: the match clock and score as the screen shows them (the crowd slumps and thins when its side is
     * behind late on). {@code progress} is the share of the match played 0..1, {@code period} 1 or 2.
     */
    public void setMatchState(double progress, int period, int homeGoals, int awayGoals, boolean fullTime) {
        this.matchProgress = Math.max(0, Math.min(1, progress));
        this.period = period;
        this.homeGoals = homeGoals;
        this.awayGoals = awayGoals;
        if (fullTime && !this.fullTime) {
            whistleAt = viewSeconds;
        } else if (!fullTime) {
            whistleAt = Double.NaN;
        }
        this.fullTime = fullTime;
    }

    public double matchProgress() {
        return matchProgress;
    }

    public int period() {
        return period;
    }

    public int homeGoals() {
        return homeGoals;
    }

    public int awayGoals() {
        return awayGoals;
    }

    public boolean fullTime() {
        return fullTime;
    }

    /** VIEW-DARKSTOP: the simulation abandons this match at a set minute (set once by the viewer from the sim). */
    public void setAbandoned(boolean abandoned) {
        this.abandoned = abandoned;
    }

    public boolean abandoned() {
        return abandoned;
    }

    /** ENG-FOGSTOP: why the simulation abandons this match (set once by the viewer from the sim; null: unknown). */
    public void setAbandonWhy(String why) {
        this.abandonWhy = why;
    }

    /** ENG-FOGSTOP: the referee stops this match for fog (a {@link #darkStop()} whose why is fog). */
    public boolean fogStop() {
        return darkStop() && "fog".equals(abandonWhy);
    }

    /**
     * ENG-FOGSTOP: the bundle key of the caption and scoreboard line of a referee's stop: "Stopped for fog" for a fog
     * stop, else "Stopped for bad light" ({@link DarknessCue#STOP_CAPTION_KEY}).
     */
    public String stopCaptionKey() {
        return fogStop() ? DarknessCue.FOG_STOP_CAPTION_KEY : DarknessCue.STOP_CAPTION_KEY;
    }

    /**
     * VIEW-DARKSTOP: the referee stops this match for bad light: it is abandoned and there is no lamp plan (a lamp
     * failure is an exhibition's, and keeps its own wording).
     */
    public boolean darkStop() {
        return abandoned && !exhibition;
    }

    /** View seconds since the final whistle; NaN before it. */
    public double sinceWhistle() {
        return Double.isNaN(whistleAt) ? Double.NaN : viewSeconds - whistleAt;
    }

    /**
     * C-09: the era's gate of what the crowd throws at a goal, 0..1 (AtmosphereEra rows goal-toss-hats, -sticks,
     * -handkerchiefs for the match's day). {@code kind}: 0 hats, 1 sticks and umbrellas, 2 handkerchiefs. Hats only,
     * until a match feeds {@link #setTossEra}.
     */
    public double tossShare(int kind) {
        return tossEra[kind];
    }

    /** FUT-03 D-15: whether the goals have nets on the match's day (none before 1891-92). */
    public boolean nets() {
        return nets;
    }

    public void setNets(boolean nets) {
        this.nets = nets;
    }

    public void setTossEra(double hats, double sticks, double handkerchiefs) {
        tossEra[0] = hats;
        tossEra[1] = sticks;
        tossEra[2] = handkerchiefs;
    }

    /**
     * E-02/E-03: what the era gate needs to know about this match and the table to ask; null until the match screen
     * feeds them (every era-gated atmosphere look then stays off, default deny).
     */
    public AtmosphereContext atmosphere() {
        return atmosphere;
    }

    /** VIEW-65: the look of the match's day (white ball, numbers, kit cut, stands); the 1888 look until set. */
    public EraLook eraLook() {
        return eraLook;
    }

    public void setEraLook(EraLook look) {
        this.eraLook = look == null ? EraLook.VICTORIAN : look;
    }

    public AtmosphereEra atmosphereEra() {
        return atmosphereEra;
    }

    /**
     * VIEW-PAPELITOS: the home ground's country id ("argentina"), or null when unknown (the context's region then
     * stands). The watch screen still feeds "england" as the context region for the older looks, so a look that needs
     * the real country asks here.
     */
    public String groundCountry() {
        return groundCountry;
    }

    public void setGroundCountry(String country) {
        this.groundCountry = country;
    }

    public void setAtmosphere(AtmosphereContext atmosphere, AtmosphereEra era) {
        this.atmosphere = atmosphere;
        this.atmosphereEra = era == null ? AtmosphereEra.EMPTY : era;
    }

    /** CROWD-MOMENTS: a cup final or semi-final (the winners' crowd runs on at the final whistle). */
    public boolean cupClimax() {
        return cupClimax;
    }

    public void setCupClimax(boolean cupClimax) {
        this.cupClimax = cupClimax;
    }

    /** C-04 / E-05: the match is a lamp-lit exhibition night; only then do lamps stand on the pitch. */
    public boolean exhibition() {
        return exhibition;
    }

    public void setExhibition(boolean exhibition) {
        this.exhibition = exhibition;
        if (!exhibition) {
            plan = null;
        }
    }

    /** C-05: the lamp plan of the night (null on a normal match, or an exhibition with no plan: the default lamps). */
    public com.rndmodgames.futtoboru.data.ExhibitionPlan exhibitionPlan() {
        return plan;
    }

    /** Sets the plan and so the exhibition flag (a null plan clears both). */
    public void setExhibitionPlan(com.rndmodgames.futtoboru.data.ExhibitionPlan plan) {
        this.plan = plan;
        this.exhibition = plan != null;
    }

    /** The last goal's look: celebration, crowd cheer, banner (view state fed from the match's events). */
    public GoalMoment moment() {
        return moment;
    }

    /** ANIM-06: the goal-kick / throw-in taker's drawn step back and run-up (view only). */
    public SetPieceRunUp runUp() {
        return runUp;
    }

    /** VIEW-DARKCUE: the "light is going" cue of this view; null until the atmosphere emitters exist. */
    public DarknessCue darknessCue() {
        return darknessCue;
    }

    /** VIEW-DARKCUE: set by the atmosphere emitters, which own the cue. */
    public void setDarknessCue(DarknessCue cue) {
        this.darknessCue = cue;
    }

    private DarknessCue darknessCue;

    /** Action poses (kick, header, throw-in, keeper dive ...): view state fed from the tick's records (F-20). */
    public PoseCues cues() {
        return cues;
    }

    /** ANIM-09: caps blown off by strong gusts (view state kept for the rest of the match). */
    public CapWind capWind() {
        return capWind;
    }

    /** ANIM-07: the view-only knock-back of men shouldered in a charge. */
    public KnockBack knock() {
        return knock;
    }

    /** VFX-01: the view events waiting for the particle pass, and the last woodwork strike (the frame's shudder). */
    public VfxEvents vfx() {
        return vfx;
    }

    /** SND-04a: the sound cues waiting for the match screen's player (pure data; nothing plays here). */
    public SoundCues soundCues() {
        return soundCues;
    }

    /**
     * VFX-01: seed of the match's particles, fixed per match (the watch screen sets it from the match key) so the same
     * match always throws up the same mud and breath; separate from {@link #cosmetic()} and {@link #crowdSeed()}.
     */
    public long vfxSeed() {
        return vfxSeed;
    }

    public void setVfxSeed(long seed) {
        this.vfxSeed = seed;
    }

    /** VIEW-SUBS: the benches, the walks on and off at a substitution and their caption (view state). */
    public SubstitutionLife subs() {
        return subs;
    }

    /** ANIM-02: the two trainers (view state; walk on to a man who is down and help him off). */
    public TrainerLife trainers() {
        return trainers;
    }

    /** C-14: the juice of a goal, woodwork and a save (hold, kick, flash); all view state. */
    public ViewJuice juice() {
        return juice;
    }

    /** The camera shake of goals and big charges. */
    public CameraShake shake() {
        return shake;
    }

    /** Where the name labels get their words; null (the default) draws none. */
    public ActorLabels.Names names() {
        return names;
    }

    /** B-19 V5: the simulation's voices (what was said), null when none. */
    private com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem voices;
    /** B-19 V5: bundle lookup for the speech lines ({@code voice_<kind>_<n>}), null (the default) draws none. */
    private java.util.function.UnaryOperator<String> voiceWords;

    public com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem voices() {
        return voices;
    }

    public void setVoices(com.rndmodgames.futtoboru.match.ecs.voice.VoiceSystem voices) {
        this.voices = voices;
    }

    public java.util.function.UnaryOperator<String> voiceWords() {
        return voiceWords;
    }

    public void setVoiceWords(java.util.function.UnaryOperator<String> voiceWords) {
        this.voiceWords = voiceWords;
    }

    public void setNames(ActorLabels.Names names) {
        this.names = names;
    }

    /** R-06c: a scene's camera preset: the x the camera frames instead of the ball (null or NaN: the ball). */
    private java.util.function.DoubleSupplier cameraFocus;

    public void setCameraFocus(java.util.function.DoubleSupplier focus) {
        this.cameraFocus = focus;
    }

    /** R-06c: the preset's x now, or NaN to follow the ball. View only. */
    public double cameraFocusX() {
        return cameraFocus == null ? Double.NaN : cameraFocus.getAsDouble();
    }

    /** CROWD-ROW: the interpolated ball this frame, as the camera saw it (NaN until it has). View only. */
    private double ballViewX = Double.NaN;
    private double ballViewY = Double.NaN;

    public double ballViewX() {
        return ballViewX;
    }

    public double ballViewY() {
        return ballViewY;
    }

    /** CROWD-ROW: set by {@link CameraPass} each frame, read by the near crowd row to thin out around the ball. */
    public void setBallView(double x, double y) {
        this.ballViewX = x;
        this.ballViewY = y;
    }

    /** SND-07: the sign of x the home side attacks now (+1 or -1; 0 until a pass has read it). View only. */
    private int homeAttackSign;

    public int homeAttackSign() {
        return homeAttackSign;
    }

    /** SND-07: set by {@link SoundCuePass} each frame from the home side's tactics (the crowd's danger reads it). */
    public void setHomeAttackSign(int sign) {
        this.homeAttackSign = Integer.signum(sign);
    }

    /** MD-02b: which surname labels show (the ball carrier by default). */
    public LabelPass.Mode labelMode() {
        return labelMode;
    }

    public void setLabelMode(LabelPass.Mode mode) {
        this.labelMode = mode == null ? LabelPass.Mode.BALL : mode;
    }

    /**
     * MD-02b: the colour (0xRRGGBB) of a side on the pitch, team 0 home and 1 away: the shirt the sprites draw after
     * the clash rule, or a fixed pair of fallbacks (cream and red) when the sprites do not know it.
     */
    public int sideColour(int team) {
        int c = sprites.shirtColour(team);
        return c >= 0 ? c : (team == 0 ? FALLBACK_HOME : FALLBACK_AWAY);
    }

    /** The pointer over the view, art pixels (origin bottom left); NaN when it is not over it. */
    public double pointerX() {
        return pointerX;
    }

    public double pointerY() {
        return pointerY;
    }

    public void setPointer(double artX, double artY) {
        pointerX = artX;
        pointerY = artY;
    }

    public void clearPointer() {
        pointerX = Double.NaN;
        pointerY = Double.NaN;
    }

    public GraphicsQuality quality() {
        return quality;
    }

    /** Cosmetic randomness for draw passes (particles, flicker). Never used by the simulation. */
    public Random cosmetic() {
        return cosmetic;
    }

    public void reseedCosmetic(long seed) {
        cosmetic.setSeed(seed);
    }

    /** The match camera; null in headless tests. */
    public Camera camera() {
        return camera;
    }

    public void setCamera(Camera camera) {
        this.camera = camera;
    }

    /** The batch the passes draw into; null in headless tests. */
    public Batch batch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }

    /** The pitch the viewer shows (1888-89 default ground unless set). */
    public PitchGeometry pitch() {
        return pitch;
    }

    /** Shows another pitch and look; rebuilds the camera rig and drops art built for the old one. */
    public void setPitch(PitchGeometry pitch, PitchArt.Style style, long groundSeed) {
        if (pitch == null || style == null) {
            throw new IllegalArgumentException("pitch and style are required");
        }
        int w = viewCamera.viewWidth();
        int h = viewCamera.viewHeight();
        this.pitch = pitch;
        this.pitchMap = PitchMap.of(simPitch, pitch);
        this.pitchStyle = style;
        this.groundSeed = groundSeed;
        this.viewCamera = new ViewCamera(pitch);
        viewCamera.resizeView(w, h);
        disposeArt();
    }

    /**
     * PITCH-01a: the pitch the engine plays on, when it differs from the drawn one; the men are scaled from it into
     * the drawn pitch ({@link #pitchMap()}). Null (the default): the engine's pitch is the drawn one.
     */
    public void setSimPitch(PitchGeometry simulated) {
        this.simPitch = simulated;
        this.pitchMap = PitchMap.of(simulated, pitch);
    }

    /** PITCH-01a: the map from simulated to drawn positions ({@link PitchMap#IDENTITY} unless a sim pitch was set). */
    public PitchMap pitchMap() {
        return pitchMap;
    }

    /**
     * A-10: the sim's patched ground for this match (read only; {@code null} on a firm day or a bare world), set each
     * frame by {@link MatchViewer}. The patch cells are drawn from it and the viewer's own mud is seeded from the same
     * ground ({@link #mudSeed()}).
     */
    public com.rndmodgames.futtoboru.match.ecs.PatchPitch patches() {
        return patches;
    }

    public void setPatches(com.rndmodgames.futtoboru.match.ecs.PatchPitch patches) {
        this.patches = patches;
    }

    /**
     * WEAR-01: the ground's turf wear at kick-off, one value 0..1 per cell of the patch grid (row by row, column 0 at
     * the WEST goal), or null for fresh turf. View only: the surface marks start from it ({@link MarksPass}); the sim
     * never reads it.
     */
    public float[] turf() {
        return turf;
    }

    public void setTurf(float[] turf) {
        this.turf = turf;
    }

    /** The seed of the mud and puddles: the sim's ground seed when the match has patches, else {@link #groundSeed()}. */
    public long mudSeed() {
        return patches != null ? patches.groundSeed() : groundSeed;
    }

    /** Seed of the ground's look (mud patches repeat from it). */
    public long groundSeed() {
        return groundSeed;
    }

    /**
     * FUT-03 C-02: compass bearing (degrees clockwise from north) of the pitch's +x axis, for the sun's shadows. No
     * ground stores one yet, so it is hashed from {@link #groundSeed()} ({@link CastShadow#groundBearing}, placeholder).
     */
    public double groundBearing() {
        return Double.isNaN(groundBearing) ? CastShadow.groundBearing(groundSeed) : groundBearing;
    }

    /** Sets the ground's bearing from data; NaN goes back to the hashed placeholder. */
    public void setGroundBearing(double degrees) {
        this.groundBearing = degrees;
    }

    public PitchArt.Style pitchStyle() {
        return pitchStyle;
    }

    /** Actor pictures ({@link ActorSprites#NONE} until the sprite sheets land: placeholders). */
    public void setSprites(ActorSprites sprites) {
        this.sprites = sprites == null ? ActorSprites.NONE : sprites;
        disposeArt();
    }

    /** The side-on camera V3. */
    public ViewCamera viewCamera() {
        return viewCamera;
    }

    /** The viewer art, built on first use (render thread only; throws inside a tick or when art is forbidden). */
    public ViewArt art() {
        if (art == null) {
            art = new ViewArt(pitch, pitchStyle, groundSeed, sprites);
        }
        art.load();
        return art;
    }

    /** Whether a pass should draw this frame: a batch is set (never in headless runs). */
    public boolean draws() {
        return batch != null;
    }

    /** Frees the GPU art (the viewer's screen calls it on dispose). */
    public void disposeArt() {
        if (art != null) {
            art.dispose();
            art = null;
        }
    }
}

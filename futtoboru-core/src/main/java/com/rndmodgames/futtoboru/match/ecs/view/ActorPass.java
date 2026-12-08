package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BenchComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.DepthSort;

/**
 * Everything standing on the pitch, depth-sorted together ({@link DepthSort}): players, officials and the ball (each
 * from its interpolated {@link ViewTransform}), the goal frames (posts and crossbar, no nets in 1888-89) and the corner
 * flags. The side-on camera sees the far side of the pitch first, so the depth is {@code -y}; the ball sorts at its
 * shadow point (its ground {@code y}) and is drawn lifted by its height.
 *
 * <p>Pictures come from {@link ActorSprites} ({@link IndexActorSprites}: the baked sheets of D26): the pass fills an
 * {@link ActorSprites.Pose} per actor from its view transform and, read only, its body (team slot, facing, velocity,
 * down, injury, charge) or ball (velocity, spin, water), and draws the chosen frame with its feet pivot on the
 * projected ground point (the ball lifted by its height), at the sheet scale {@link SpriteScale} picked and the texel
 * size of the perspective scale at its depth ({@link SpriteScale#size}: the same for every man at one depth), then the mud overlay. Without a sprite an actor is a
 * placeholder figure in the team's colours (shirt, knickers, socks, head; the keeper with a cap), sized by its depth.
 * {@link #collect()} sorts also headless (tests read the order).
 */
public final class ActorPass extends EntitySystem implements DrawPass {

    /** What an entry is. */
    public static final int ACTOR = 0;
    public static final int BALL = 1;
    public static final int POST = 2;
    public static final int FLAG = 3;
    /** ANIM-02: a trainer ({@code ref} = team, 0 home, 1 away). */
    public static final int TRAINER = 4;
    /** VIEW-SUBS: a man on or beside a bench: a walker off or on at a substitution, or a man sitting on the bench. */
    public static final int SUB = 5;
    /** VIEW-SUBS: a side's bench: {@code ref} = team * 2 + part (0 the board behind the men, 1 the rail in front). */
    public static final int BENCH = 6;

    /** Placeholder kits: shirt, knickers, socks per role (home, away, official). */
    private static final int[][] KITS = { { ArtMath.RED, ArtMath.WHITE, ArtMath.NAVY },
            { ArtMath.WHITE, ArtMath.NAVY, ArtMath.BLACK }, { ArtMath.BLACK, ArtMath.SOOT, ArtMath.BLACK } };
    private static final int FRAME_PAINT = 0xF0ECE0;
    private static final double PERSON_HEIGHT_M = 1.75;
    private static final double PERSON_WIDTH_M = 0.45;
    private static final double FLAG_POLE_M = 1.6;
    /** The thrower of a throw-in is the nearest man of the side, within this distance of the spot. */
    private static final double THROW_TAKER_REACH_M = 4.0;
    /** BA2: the ball drawn at almost three times its size so it reads at 5 px/m. */
    static final double BALL_DRAWN_M = 0.6;
    /**
     * VIEW-OVERHEAD: a ball higher than this (metres) leaves the depth sort and is drawn by {@link OverheadPass} after
     * every actor, so a high ball is never hidden behind a head. Placeholder (D30): about head height.
     */
    public static final double OVERHEAD_Z_M = 2.0;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<InjuryComponent> injuries = ComponentMapper.getFor(InjuryComponent.class);
    private final ComponentMapper<MoveCommand> commands = ComponentMapper.getFor(MoveCommand.class);
    private final ComponentMapper<BallComponent> balls = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<ActionCommand> actionCommands = ComponentMapper.getFor(ActionCommand.class);
    private final ComponentMapper<PossessionComponent> possessions = ComponentMapper.getFor(PossessionComponent.class);
    private final ComponentMapper<OfficialComponent> officials = ComponentMapper.getFor(OfficialComponent.class);
    private final ComponentMapper<PlayStateComponent> playStates = ComponentMapper.getFor(PlayStateComponent.class);
    private final ComponentMapper<AthleteComponent> athletes = ComponentMapper.getFor(AthleteComponent.class);
    private final ActorSprites.Pose pose = new ActorSprites.Pose();
    private ViewTransform ballView;
    private final AerialDuel duel = new AerialDuel();
    private ViewTransform overheadBall;
    /** VIEW-NOKEEPER: original slot of each side's keeper this frame, -1 none (0 until read: slot 0, as before). */
    private final int[] keeperSlots = { 0, 0 };
    private final TrainerFigures trainers = new TrainerFigures();
    private final PostMatchScene.Placement trainerPlace = new PostMatchScene.Placement();
    private final DepthSort sort = new DepthSort();
    private int[] kinds = new int[64];
    private int[] refs = new int[64];
    private int[] kits = new int[64];
    /** FUT-03 C-01: the frame chosen for each ACTOR entry this frame (a copy; null = placeholder), and its direction. */
    private ActorSprites.Frame[] frames = new ActorSprites.Frame[64];
    private boolean[] hasFrame = new boolean[64];
    private int[] directions = new int[64];
    private int count;
    private boolean prepared;
    private double takerDist;

    public ActorPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_ACTORS);
        this.view = view;
        this.interpolation = interpolation;
        interpolation.setTrainers(view.trainers());
        interpolation.setRunUp(view.runUp());
        interpolation.setKnock(view.knock());
    }

    @Override
    public void draw(FrameContext frame) {
        prepare();
        prepared = false; // the next frame sorts and chooses again
        if (!view.draws()) {
            return;
        }
        ViewArt art = view.art();
        Batch batch = view.batch();
        batch.begin();
        for (int i = 0; i < sort.size(); i++) {
            int e = sort.order(i);
            switch (kinds[e]) {
                case ACTOR -> actor(batch, art, e);
                case BALL -> ball(batch, art, interpolation.get(refs[e]));
                case POST -> post(batch, art.white(), refs[e]);
                case TRAINER -> trainer(batch, art, refs[e]);
                case SUB -> subMan(batch, art, e);
                case BENCH -> benchPart(batch, art, refs[e]);
                default -> flag(batch, art.white(), refs[e], frame.viewSeconds());
            }
        }
        lostCaps(batch, art);
        ViewColors.white(batch);
        batch.end();
    }

    /** ANIM-09: caps blown off by a gust, tumbling and then lying where they stopped (live play; a replay shows the bare heads). */
    private void lostCaps(Batch batch, ViewArt art) {
        CapWind caps = view.capWind();
        if (caps.lostCount() == 0 || interpolation.replay() != null) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        double now = view.viewSeconds();
        TextureRegion white = art.white();
        for (int i = 0; i < caps.indices(); i++) {
            if (!caps.isLost(i)) {
                continue;
            }
            double cx = caps.tumbleX(i, now);
            double cy = caps.tumbleY(i, now);
            double scale = cam.scale(cy);
            float w = Math.max(2, Math.round((float) (0.3 * scale)));
            float h = Math.max(1, Math.round((float) (0.14 * scale)));
            float sx = (float) cam.screenX(cx, cy);
            float sy = (float) cam.screenY(cy, caps.tumbleZ(i, now));
            ViewColors.set(batch, caps.tumbleRgb(i), 1f);
            batch.draw(white, sx - w / 2, sy, w / 2, h / 2, w, h, 1, 1, caps.tumbleDegrees(i, now));
        }
    }

    /**
     * FUT-03 C-01 (the pose hoist): sorts this frame's entries and chooses each man's frame once, before any pass of
     * the frame needs it. {@link ShadowPass} calls it to throw the same silhouette that {@link #draw} then draws (the
     * chooser keeps facing state, so it must not run twice a frame). Idempotent until this pass draws. Headless (no
     * batch) it only sorts: frames need the art.
     */
    public void prepare() {
        if (prepared) {
            return;
        }
        collect();
        prepared = true;
        if (!view.draws()) {
            return;
        }
        ViewArt art = view.art();
        art.sprites().begin(view);
        ViewCamera cam = view.viewCamera();
        if (interpolation.replay() == null) { // ANIM-09: a strong gust may take a cap (live play only)
            view.capWind().update(view.viewSeconds(), view.windX(), view.windY(), view.crowdSeed());
        }
        for (int e = 0; e < count; e++) {
            hasFrame[e] = false;
            if (kinds[e] == SUB) {
                prepareSub(e, art, cam);
                continue;
            }
            if (kinds[e] != ACTOR) {
                continue;
            }
            ViewTransform t = interpolation.get(refs[e]);
            ActorSprites.Pose p = pose(t, ids.get(t.entity), kits[e], cam.scale(t.y));
            ActorSprites.Frame chosen = art.sprites().actor(p);
            if (chosen != null && chosen.capped && interpolation.replay() == null && p.role != SpawnRole.OFFICIAL) {
                view.capWind().note(p.role == SpawnRole.HOME_PLAYER ? 0 : 1, p.index, p.x, p.y, p.vx, p.vy, chosen.capRgb);
            }
            if (chosen != null) {
                if (frames[e] == null) {
                    frames[e] = new ActorSprites.Frame();
                }
                frames[e].copyFrom(chosen);
                hasFrame[e] = true;
            } else {
                directions[e] = IndexActorSprites.direction(p);
            }
        }
    }

    /** Sorts this frame's entries back to front. */
    public void collect() {
        sort.clear();
        count = 0;
        int home = 0;
        int away = 0;
        int officials = 0;
        ballView = null;
        overheadBall = null;
        readKeepers();
        feedTrainers();
        feedRunUp();
        interpolation.placeHelped();
        interpolation.placeRunUp();
        boolean live = interpolation.replay() == null;
        feedSubs(live);
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null || id.role == SpawnRole.CROWD_SECTION) {
                continue;
            }
            BodyComponent man = live ? bodies.get(t.entity) : null;
            if (man != null && (id.role == SpawnRole.HOME_PLAYER || id.role == SpawnRole.AWAY_PLAYER)) {
                // VIEW-SUBS: where he stands now; a substitute still walking on is drawn by his own entry, not here
                view.subs().note(man.team.ordinal(), man.slot, t.x, t.y);
                if (view.subs().hides(man.team.ordinal(), man.slot, view.viewSeconds())) {
                    continue;
                }
            }
            if (id.role == SpawnRole.BALL && ballView == null) {
                ballView = t;
            }
            if (id.role == SpawnRole.BALL && overhead(t.z)) {
                if (overheadBall == null) {
                    overheadBall = t; // VIEW-OVERHEAD: drawn above the actors; its shadow stays in ShadowPass
                }
                continue;
            }
            BodyComponent body = bodies.get(t.entity);
            int kit = body != null ? body.slot : switch (id.role) {
                case HOME_PLAYER -> home++;
                case AWAY_PLAYER -> away++;
                case OFFICIAL -> officials++;
                default -> 0;
            };
            entry(id.role == SpawnRole.BALL ? BALL : ACTOR, i, kit, -t.y, id.index);
        }
        feedCues();
        PitchGeometry pitch = view.pitch();
        for (int k = 0; k < 4; k++) {
            entry(POST, k, 0, -postY(pitch, k), 100_000 + k);
            entry(FLAG, k, 0, -flagY(pitch, k), 200_000 + k);
        }
        for (int team = 0; team < 2; team++) {
            entry(TRAINER, team, 0, -trainerY(team), 300_000 + team);
        }
        subEntries(live);
        sort.sort();
    }

    // ---- substitutes (VIEW-SUBS) -------------------------------------------------------------------------------------

    private ImmutableArray<Entity> benchMen;
    private java.util.List<SubstitutionLife.Figure> subFigures = java.util.List.of();

    /** The sides' benches this frame (from the {@link BenchComponent} entities), and any substitution newly logged. */
    private void feedSubs(boolean live) {
        SubstitutionLife subs = view.subs();
        subs.setPitch(view.pitch().halfLength(), view.pitch().halfWidth());
        if (benchMen == null && getEngine() != null) {
            benchMen = getEngine().getEntitiesFor(Families.all(BenchComponent.class, IdentityComponent.class));
        }
        subs.clearBench();
        if (benchMen != null) {
            for (int i = 0; i < benchMen.size(); i++) {
                BenchComponent b = benchMen.get(i).getComponent(BenchComponent.class);
                subs.addBench(b.team.ordinal(), b.benchIndex, benchMen.get(i).getComponent(IdentityComponent.class).index,
                        b.active);
            }
        }
        if (live) { // a replay shows the men as they were: no walks on the live clock
            subs.read(view.tick(), view.viewSeconds(), view.names());
        }
    }

    /** Sort entries for the benches and the men on them; none before the era allows substitutes. */
    private void subEntries(boolean live) {
        SubstitutionLife subs = view.subs();
        subFigures = live ? subs.figures(view.viewSeconds()) : java.util.List.of();
        if (!live || !subs.hasBench()) {
            return;
        }
        double hw = view.pitch().halfWidth();
        for (int team = 0; team < 2; team++) {
            if (subs.places(team) > 0) {
                entry(BENCH, team * 2, 0, hw + SubstitutionLife.BOARD_M, 400_000 + team * 2);
                entry(BENCH, team * 2 + 1, 0, hw + SubstitutionLife.RAIL_M, 400_001 + team * 2);
            }
        }
        for (int k = 0; k < subFigures.size(); k++) {
            entry(SUB, k, 0, -subFigures.get(k).y, 410_000 + k);
        }
    }

    /** VIEW-NOKEEPER: each side's keeper (original slot, -1 none) this frame, from the sides' tactics. */
    private void readKeepers() {
        for (int team = 0; team < 2; team++) {
            keeperSlots[team] = ViewKeepers.keeperSlot(getEngine(), Team.values()[team]);
        }
    }

    /** VIEW-NOKEEPER: whether {@code b} keeps goal for his side now (no man does on a side without a keeper). */
    private boolean keeper(BodyComponent b) {
        if (b == null) {
            return false;
        }
        int k = keeperSlots[b.team.ordinal()];
        return k != ViewKeepers.NONE && b.slot == k;
    }

    /**
     * F-20: hands this tick's action and law records to {@link PoseCues} (read only; each tick once) and names the man
     * waiting to throw in. The simulation keeps a tick's records until the next tick, so a frame without a tick sees
     * the same ones (skipped by tick number); ticks run inside one frame (fast-forward) show only the last one.
     */
    private void feedCues() {
        if (getEngine() == null) {
            return;
        }
        PoseCues cues = view.cues();
        double now = view.viewSeconds();
        ActionSystem actions = getEngine().getSystem(ActionSystem.class);
        if (actions != null && cues.newActions(view.tick())) {
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                BodyComponent b = bodyOf(r.actor);
                boolean keeper = keeper(b);
                double lateral = 0;
                if (keeper) {
                    lateral = -Math.sin(b.facing()) * (r.beforeX - b.x) + Math.cos(b.facing()) * (r.beforeY - b.y);
                }
                cues.onAction(r, keeper, lateral, b == null ? 0 : b.facing(), now);
            }
        }
        ContactSystem contacts = getEngine().getSystem(ContactSystem.class);
        if (contacts != null && cues.newContacts(view.tick())) {
            for (int k = 0; k < contacts.contactCount(); k++) {
                ChargeImpact.onContact(contacts.contact(k), cues, view.knock(), now); // ANIM-07
            }
        }
        LawsSystem laws = getEngine().getSystem(LawsSystem.class);
        if (laws != null && cues.newLaws(view.tick())) {
            for (int k = 0; k < laws.recordCount(); k++) {
                LawRecord law = laws.record(k);
                cues.onLaw(law, now);
                if (PoseCues.claim(law)) {
                    appeal(cues, law, now);
                }
                officials(cues, law, now);
            }
        }
        feedDuel(cues, now);
        int taker = throwTaker(RestartType.THROW_IN);
        cues.setThrowReady(view.runUp().holdsReady(taker) ? -1 : taker);
    }

    /**
     * ANIM-08: a high ball about to meet heads with men of both sides under it makes them all jump (read only, once per
     * tick, live play only: a replay shows the cues it recorded).
     */
    private void feedDuel(PoseCues cues, double now) {
        if (ballView == null || interpolation.replay() != null || !duel.newTick(view.tick())) {
            return;
        }
        BallComponent flight = balls.get(ballView.entity);
        PossessionComponent own = possessions.get(ballView.entity);
        if (flight == null || !duel.begin(ballView.x, ballView.y, ballView.z, flight.vx, flight.vy, flight.vz,
                own != null && own.held)) {
            return;
        }
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            BodyComponent b = bodies.get(t.entity);
            IdentityComponent id = ids.get(t.entity);
            if (b != null && id != null && b.slot > 0 && !b.isDown()) {
                duel.offer(id.index, b.team.ordinal(), t.x, t.y);
            }
        }
        duel.resolve(cues, now);
    }

    /** ANIM-01: the {@link PoseCues#APPEALERS} outfield men of the claiming side nearest the spot raise an arm. */
    private void appeal(PoseCues cues, LawRecord law, double now) {
        int[] best = new int[PoseCues.APPEALERS];
        double[] bestD = new double[PoseCues.APPEALERS];
        java.util.Arrays.fill(best, -1);
        java.util.Arrays.fill(bestD, Double.MAX_VALUE);
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b == null || b.team.ordinal() != law.appealingTeam) {
                continue;
            }
            double d = (b.x - law.x) * (b.x - law.x) + (b.y - law.y) * (b.y - law.y);
            for (int k = 0; k < best.length; k++) {
                if (d < bestD[k]) {
                    for (int m = best.length - 1; m > k; m--) {
                        best[m] = best[m - 1];
                        bestD[m] = bestD[m - 1];
                    }
                    best[k] = ids.get(t.entity).index;
                    bestD[k] = d;
                    break;
                }
            }
        }
        for (int a : best) {
            cues.start(a, PoseCues.Cue.APPEAL, Double.NaN, now);
        }
    }

    /**
     * ANIM-02: the umpire of the half where a claim was made raises his flag at once; the referee signals
     * {@link PoseCues#SIGNAL_DELAY_S} after any decision with a restart. Read only, from the view transforms.
     */
    private void officials(PoseCues cues, LawRecord law, double now) {
        boolean flag = PoseCues.claim(law) || (law.type == LawRecord.OFFSIDE && law.given);
        boolean signal = PoseCues.decision(law);
        if (!flag && !signal) {
            return;
        }
        int umpire = -1;
        double umpireD = Double.MAX_VALUE;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            OfficialComponent o = officials.get(t.entity);
            if (o == null) {
                continue;
            }
            int key = ids.get(t.entity).index;
            if (signal && o.isReferee()) {
                cues.startLater(key, PoseCues.Cue.SIGNAL, now, PoseCues.SIGNAL_DELAY_S);
            } else if (flag && !o.isReferee() && Math.abs(t.x - law.x) < umpireD) {
                umpireD = Math.abs(t.x - law.x);
                umpire = key;
            }
        }
        if (umpire >= 0) {
            cues.start(umpire, PoseCues.Cue.FLAG, Double.NaN, now);
        }
    }

    // ---- trainers (ANIM-02) ------------------------------------------------------------------------------------------

    /** Y of a trainer at rest: just behind the touchline on the far side, as the touchline people stand. */
    private double trainerY(int team) {
        return view.trainers().y(team);
    }

    /**
     * Steps both trainers by this frame's time (zero while paused), after naming the man each should attend: the
     * first man of the side lying off ({@code InjuryComponent.OFF}) that has not been seen to yet. Read only.
     */
    private void feedTrainers() {
        TrainerLife life = view.trainers();
        life.setPitch(view.pitch().halfLength(), view.pitch().halfWidth());
        if (interpolation.replay() != null) {
            return;
        }
        double dt = view.paused() ? 0 : view.frameSeconds();
        int[] key = { -1, -1 };
        double[] x = new double[2];
        double[] y = new double[2];
        boolean[] carried = new boolean[2];
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            InjuryComponent inj = injuries.get(t.entity);
            BodyComponent b = bodies.get(t.entity);
            if (inj == null || b == null || !inj.isOff()) {
                continue;
            }
            int team = b.team.ordinal();
            int k = ids.get(t.entity).index;
            if (team > 1 || life.seen(k) || (key[team] >= 0 && (key[team] == life.current(team)
                    || (k != life.current(team) && key[team] < k)))) {
                continue;
            }
            key[team] = k;
            x[team] = t.currX();
            y[team] = t.currY();
            carried[team] = inj.carriedOff;
        }
        for (int team = 0; team < 2; team++) {
            life.update(dt, team, key[team], x[team], y[team], carried[team]);
        }
    }

    private void trainer(Batch batch, ViewArt art, int team) {
        TrainerLife life = view.trainers();
        ReplayBuffer clip = interpolation.replay();
        double x;
        double y;
        int anim;
        int dir;
        if (clip != null && clip.hasTrainers()) {
            x = clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_X);
            y = clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_Y);
            anim = (int) clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_ANIM);
            dir = (int) clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_DIR);
        } else {
            x = life.x(team);
            y = life.y(team);
            anim = life.anim(team);
            dir = life.dir(team);
        }
        PostMatchScene outro = view.outro();
        if (outro != null && clip == null && outro.trainer(team, x, y, trainerPlace)) {
            // ANIM-04: the trainers follow the sides off after full time
            x = trainerPlace.x;
            y = trainerPlace.y;
            if (trainerPlace.vx != 0 || trainerPlace.vy != 0) {
                anim = TrainerLife.WALK;
                dir = IndexActorSprites.direction(trainerPlace.heading);
            }
        }
        HalfTimeScene half = view.halfTime();
        if (half != null && clip == null && half.trainer(team, x, y, trainerPlace)) {
            // ANIM-05: the trainers come on to their side at half time
            x = trainerPlace.x;
            y = trainerPlace.y;
            if (trainerPlace.vx != 0 || trainerPlace.vy != 0) {
                anim = TrainerLife.WALK;
                dir = IndexActorSprites.direction(trainerPlace.heading);
            }
        }
        trainers.draw(batch, art, view, x, y, anim, dir);
    }

    private BodyComponent bodyOf(int index) {
        for (int i = 0; i < interpolation.size(); i++) {
            IdentityComponent id = ids.get(interpolation.get(i).entity);
            if (id != null && id.index == index) {
                return bodies.get(interpolation.get(i).entity);
            }
        }
        return null;
    }

    /**
     * ANIM-06: while a goal kick or throw-in awaits, tells {@link SetPieceRunUp} the seconds to its ready tick and the
     * man who will take it (the nearest of the side), so he is drawn stepping back and running up to the ball.
     */
    private void feedRunUp() {
        SetPieceRunUp ru = view.runUp();
        PlayStateComponent state = ballView == null ? null : playStates.get(ballView.entity);
        if (state == null || !state.stopped() || state.restartType() == null) {
            ru.clear();
            return;
        }
        RestartType type = state.restartType();
        int taker = type == RestartType.GOAL_KICK || type == RestartType.THROW_IN ? throwTaker(type) : -1;
        double ttr = (state.readyTick - (view.tick() - 1 + view.alpha())) * view.tickSeconds();
        ru.update(type, state.restartX, state.restartY, state.readyTick, ttr, taker, takerDist);
    }

    /** The man of the restart side nearest the spot while {@code type} awaits, else -1; his distance in takerDist. */
    private int throwTaker(RestartType type) {
        PlayStateComponent state = ballView == null ? null : playStates.get(ballView.entity);
        takerDist = Double.MAX_VALUE;
        if (state == null || !state.stopped() || state.restartType() != type) {
            return -1;
        }
        int best = -1;
        double bestD = THROW_TAKER_REACH_M * THROW_TAKER_REACH_M;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b == null || b.team != state.restartTeam() || keeper(b)) {
                continue;
            }
            double d = (b.x - state.restartX) * (b.x - state.restartX) + (b.y - state.restartY) * (b.y - state.restartY);
            if (d < bestD) {
                bestD = d;
                best = ids.get(t.entity).index;
                takerDist = Math.sqrt(d);
            }
        }
        return best;
    }

    private void entry(int kind, int ref, int kit, double depth, int tie) {
        if (count == kinds.length) {
            kinds = java.util.Arrays.copyOf(kinds, count * 2);
            refs = java.util.Arrays.copyOf(refs, count * 2);
            kits = java.util.Arrays.copyOf(kits, count * 2);
            frames = java.util.Arrays.copyOf(frames, count * 2);
            hasFrame = java.util.Arrays.copyOf(hasFrame, count * 2);
            directions = java.util.Arrays.copyOf(directions, count * 2);
        }
        kinds[count] = kind;
        refs[count] = ref;
        kits[count] = kit;
        count++;
        sort.add((float) depth, tie);
    }

    // posts and flags: k = end * 2 + flank (end 0 = left goal, flank 0 = near side)
    private static double postX(PitchGeometry p, int k) {
        return (k < 2 ? -1 : 1) * p.halfLength();
    }

    private static double postY(PitchGeometry p, int k) {
        return (k % 2 == 0 ? -1 : 1) * p.postCentreY();
    }

    private static double flagY(PitchGeometry p, int k) {
        return (k % 2 == 0 ? -1 : 1) * p.halfWidth();
    }

    // ---- drawing --------------------------------------------------------------------------------------------------

    /** VIEW-SUBS: chooses the frame of a man on or beside a bench (the pose of a walker or of a man sitting still). */
    private void prepareSub(int e, ViewArt art, ViewCamera cam) {
        SubstitutionLife.Figure f = subFigures.get(refs[e]);
        ActorSprites.Pose p = pose.clear();
        p.key = f.key;
        p.role = f.team == 0 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER;
        p.index = f.sitter ? 11 + f.place : f.slot;
        p.x = f.x;
        p.y = f.y;
        p.pixelsPerMetre = cam.scale(f.y);
        p.magnification = cam.magnification();
        p.viewPixelsPerMetre = cam.pixelsPerMetre();
        p.windX = view.windX();
        p.windY = view.windY();
        p.vx = f.vx;
        p.vy = f.vy;
        boolean walks = f.vx != 0 || f.vy != 0;
        p.facing = walks ? Math.atan2(f.vy, f.vx) : Math.PI / 2; // sitting men face the pitch
        p.hasFacing = true;
        p.facingLocked = !walks;
        p.stopped = !walks;
        p.keeper = 0;
        ActorSprites.Frame chosen = art.sprites().actor(p);
        if (chosen != null) {
            if (frames[e] == null) {
                frames[e] = new ActorSprites.Frame();
            }
            frames[e].copyFrom(chosen);
            hasFrame[e] = true;
        } else {
            directions[e] = IndexActorSprites.direction(p);
        }
    }

    /** VIEW-SUBS: draws a man on or beside a bench. */
    private void subMan(Batch batch, ViewArt art, int e) {
        SubstitutionLife.Figure f = subFigures.get(refs[e]);
        ViewCamera cam = view.viewCamera();
        double sx = cam.screenX(f.x, f.y);
        double sy = cam.screenY(f.y, 0);
        if (hasFrame[e]) {
            drawFrame(batch, frames[e], sx, sy, cam.magnification());
            return;
        }
        placeholder(batch, art.white(), f.team == 0 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER, false,
                Math.round(sx), Math.round(sy), cam.scale(f.y), directions[e], (int) Math.floor((f.x + f.y) * 2.5));
    }

    private static final int BENCH_WOOD = 0x6B4E32;
    private static final int BENCH_EDGE = 0x8A6A44;

    /**
     * VIEW-SUBS: a side's bench: the low board behind the men (part 0) and the plank front they sit behind (part 1),
     * on the near touchline; in wood, the length of the places the side names.
     */
    private void benchPart(Batch batch, ViewArt art, int ref) {
        int team = ref / 2;
        SubstitutionLife subs = view.subs();
        PitchGeometry pitch = view.pitch();
        double len = SubstitutionLife.benchLength(subs.places(team));
        double cx = SubstitutionLife.benchCentre(team, pitch.halfLength());
        boolean front = ref % 2 == 1;
        double y = -(pitch.halfWidth() + (front ? SubstitutionLife.RAIL_M : SubstitutionLife.BOARD_M));
        ViewCamera cam = view.viewCamera();
        TextureRegion white = art.white();
        double x0 = cam.screenX(cx - len / 2, y);
        double x1 = cam.screenX(cx + len / 2, y);
        double zLow = front ? 0.0 : 0.35;
        double zHigh = front ? 0.55 : 1.2;
        float bx = Math.round(x0);
        float by = Math.round(cam.screenY(y, zLow));
        float bw = Math.max(1, Math.round(x1 - x0));
        float bh = Math.max(1, Math.round(cam.screenY(y, zHigh) - by));
        ViewColors.set(batch, BENCH_WOOD, 1f);
        batch.draw(white, bx, by, bw, bh);
        ViewColors.set(batch, BENCH_EDGE, 1f); // the lit top edge
        batch.draw(white, bx, by + bh - 1, bw, 1);
        ViewColors.white(batch);
    }

    private void actor(Batch batch, ViewArt art, int e) {
        ViewTransform t = interpolation.get(refs[e]);
        int kit = kits[e];
        IdentityComponent id = ids.get(t.entity);
        ViewCamera cam = view.viewCamera();
        double scale = cam.scale(t.y);
        double sx = cam.screenX(t.x, t.y);
        double sy = cam.screenY(t.y, Math.max(0, t.z));
        if (hasFrame[e]) {
            if (frames[e].lift != 0) {
                sy = cam.screenY(t.y, Math.max(0, t.z) + frames[e].lift); // ANIM-08: the hop; the shadow stays
            }
            drawFrame(batch, frames[e], sx, sy, cam.magnification());
            eraMarks(batch, art, frames[e], id, kit, sx, sy, cam.magnification());
            return;
        }
        int direction = directions[e];
        int step = (int) Math.floor((t.x + t.y) * 2.5);
        BodyComponent body = bodies.get(t.entity);
        boolean keeper = body != null ? keeper(body) : kit == 0; // VIEW-NOKEEPER: no body (stand-ins): slot 0
        placeholder(batch, art.white(), id.role, keeper, Math.round(sx), Math.round(sy), scale, direction, step);
    }

    /**
     * VIEW-65: the era's marks on a player's shirt, drawn over the kit sheet: the collar cut ({@link EraLook.Kit}) and,
     * where the era rule {@code kit.numbers} holds, the number on his back (slot + 1: the keeper 1; placeholder, D30,
     * until the team sheet gives the real numbers). Players only; skipped when the figure is too small to hold them.
     */
    private void eraMarks(Batch batch, ViewArt art, ActorSprites.Frame f, IdentityComponent id, int slot, double sx,
            double sy, int magnification) {
        if (id.role != SpawnRole.HOME_PLAYER && id.role != SpawnRole.AWAY_PLAYER || f.sprite == null) {
            return;
        }
        EraLook look = view.eraLook();
        float k = f.texel / Math.max(1, magnification);
        double bodyH = (f.sprite.height - f.sprite.footY) * (double) k;
        if (bodyH < ERA_MARK_MIN_H) {
            return;
        }
        int shirt = view.sideColour(id.role == SpawnRole.HOME_PLAYER ? 0 : 1);
        boolean darkShirt = ArtMath.luma(shirt) < 120;
        int ink = darkShirt ? ArtMath.WHITE : ArtMath.INK;
        TextureRegion white = art.white();
        float cx = (float) Math.round(sx);
        float neck = (float) Math.round(sy + bodyH * 0.80);
        int dir = f.direction;
        boolean back = dir >= 3 && dir <= 5;
        // the collar: laced at the throat in cream, a turned-down collar in white, a V-neck trimmed in contrast
        switch (look.kit()) {
            case LACED -> {
                if (!back) {
                    ViewColors.set(batch, ArtMath.CREAM, 1f);
                    batch.draw(white, cx, neck - 2, 1, 3);
                }
            }
            case BUTTON_COLLAR -> {
                ViewColors.set(batch, ArtMath.WHITE, 1f);
                batch.draw(white, cx - 2, neck, 4, 1);
            }
            case VNECK -> {
                ViewColors.set(batch, darkShirt ? ArtMath.WHITE : ArtMath.NAVY, 1f);
                batch.draw(white, cx - 1, neck, 2, 1);
                if (!back) {
                    batch.draw(white, cx, neck - 1, 1, 1);
                }
            }
            default -> {
            }
        }
        if (look.shirtNumbers() && back) {
            String n = Integer.toString(slot + 1);
            int w = PixelFont.width(n);
            if (w * 4 <= bodyH) { // the shirt is about a third of the figure wide: a two-digit number needs a big man
                ViewColors.set(batch, ink, 1f);
                PixelFont.draw(batch, white, n, cx - w / 2f, (float) Math.round(sy + bodyH * 0.52));
            }
        }
        ViewColors.white(batch);
    }

    /** VIEW-65: figures shorter than this (art pixels) carry no collar or number. */
    static final double ERA_MARK_MIN_H = 14;

    /** ANIM-03: the man a trainer helps off walks (the walk frames, slowly) instead of lying where the sim left him. */
    private static void helped(ActorSprites.Pose p, double vx, double vy) {
        p.down = false;
        p.injury = 0;
        p.vx = vx;
        p.vy = vy;
        if (vx != 0 || vy != 0) {
            p.facing = Math.atan2(vy, vx);
            p.hasFacing = true;
        }
    }

    /** Fills the reused pose of one actor: view position, and read-only copies of its body or ball state. */
    ActorSprites.Pose pose(ViewTransform t, IdentityComponent id, int kit, double scale) {
        ActorSprites.Pose p = pose.clear();
        p.key = id.index;
        p.role = id.role;
        p.index = kit;
        p.x = t.x;
        p.y = t.y;
        p.z = t.z;
        p.pixelsPerMetre = scale;
        p.magnification = view.viewCamera().magnification();
        p.viewPixelsPerMetre = view.viewCamera().pixelsPerMetre();
        if (ballView != null) {
            p.ballX = ballView.x;
            p.ballY = ballView.y;
            p.ballZ = ballView.z;
            p.ballKnown = true;
        }
        p.windX = view.windX(); // ANIM-09: hair and caps follow the air (NaN: unknown, no sway)
        p.windY = view.windY();
        BodyComponent body = bodies.get(t.entity);
        if (body != null) {
            p.keeper = keeper(body) ? 1 : 0; // VIEW-NOKEEPER
        }
        ReplayBuffer clip = interpolation.replay();
        if (clip != null && t.liveIndex < clip.entities()) {
            // E-21j-FIX: a replay draws each man from what was recorded with the frame, not from his live body
            clip.fillPose(interpolation.replayAt(), t.liveIndex, p, view.tickSeconds());
            if (clip.hasTrainers()) {
                for (int team = 0; team < 2; team++) {
                    if ((int) clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_MAN) == id.index) {
                        helped(p, clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_MVX),
                                clip.trainerAt(interpolation.replayAt(), team, ReplayBuffer.T_MVY));
                    }
                }
            }
            if (view.intro() != null) {
                view.intro().override(id.index, p);
            }
            if (view.shootout() != null) {
                view.shootout().override(id.index, p); // ER66-09b
            }
            if (view.outro() != null) {
                view.outro().override(id.index, p);
            }
            if (view.halfTime() != null) {
                view.halfTime().override(id.index, p);
            }
            return p;
        }
        BallComponent ball = balls.get(t.entity);
        if (body != null) {
            p.vx = body.vx;
            p.vy = body.vy;
            p.facing = body.facing();
            p.hasFacing = true;
            p.down = body.isDown();
            InjuryComponent injury = injuries.get(t.entity);
            p.injury = injury == null ? 0 : injury.state;
            MoveCommand cmd = commands.get(t.entity);
            p.charge = cmd != null && cmd.charge;
            for (int team = 0; team < 2; team++) {
                if (view.trainers().helpKey(team) == id.index) {
                    helped(p, view.trainers().helpVx(team), view.trainers().helpVy(team));
                }
            }
            PoseCues cues = view.cues();
            p.cue = cues.cue(id.index, view.viewSeconds());
            p.cueAge = cues.age(id.index, view.viewSeconds());
            p.cueHeading = cues.heading(id.index);
            p.stumble = !p.down && body.stumbleTicks > 0;
            p.diving = body.diveTicks > 0;
            p.dived = body.diveTicks <= 0 && body.diveRecoverTicks > 0;
            ActionCommand armed = actionCommands.get(t.entity);
            if (armed != null && ballView != null) {
                double dx = ballView.x - t.x;
                double dy = ballView.y - t.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                boolean pending = armed.result == ActionCommand.RESULT_PENDING;
                p.windup = PoseCues.windup(armed.intent, pending, dist);
                p.anticipation = PoseCues.anticipation(armed.intent, pending, dist);
            }
            if (p.keeper == 1 && ballView != null && p.anticipation == PoseCues.Anticipation.NONE) {
                BallComponent flight = balls.get(ballView.entity);
                PossessionComponent own = possessions.get(ballView.entity);
                if (flight != null && PoseCues.keeperSet(t.x, t.y, ballView.x, ballView.y, flight.vx, flight.vy,
                        own != null && own.held)) {
                    p.anticipation = PoseCues.Anticipation.KEEPER_SET;
                }
            }
            p.arms = view.celebration().celebrating(body.team, body.slot, view.viewSeconds());
            p.dejected = view.moment().dejected(body.team, body.slot, p.keeper == 1, view.viewSeconds());
            AthleteComponent athlete = athletes.get(t.entity); // ANIM-09: read only
            p.tired = athlete != null && IndexActorSprites.tired(athlete.reserve);
            PlayStateComponent play = ballView == null ? null : playStates.get(ballView.entity);
            p.stopped = play != null && play.stopped();
            p.bare = view.capWind().bare(body.team.ordinal(), body.slot);
            PossessionComponent poss = ballView == null ? null : possessions.get(ballView.entity);
            p.holding = poss != null && poss.held && poss.holderIndex == id.index;
            SetPieceRunUp runUp = view.runUp();
            if (runUp.drives(id.index)) { // ANIM-06: drawn stepping back / running up: his own speed and facing, no wind-up
                p.vx = runUp.velocityX();
                p.vy = runUp.velocityY();
                p.facing = runUp.facing();
                p.hasFacing = true;
                p.facingLocked = true;
                p.windup = false;
                p.anticipation = PoseCues.Anticipation.NONE;
            }
            if (view.intro() != null) {
                view.intro().override(id.index, p);
            }
            view.celebration().override(id.index, p);
            if (view.shootout() != null) {
                view.shootout().override(id.index, p); // ER66-09b
            }
            if (view.outro() != null) {
                view.outro().override(id.index, p);
            }
            if (view.halfTime() != null) {
                view.halfTime().override(id.index, p);
            }
        } else if (ball != null) {
            p.vx = ball.vx;
            p.vy = ball.vy;
            p.vz = ball.vz;
            p.spin = ball.spin;
            p.saturation = ball.saturation;
        } else {
            double dt = view.tickSeconds();
            p.vx = (t.currX() - t.prevX()) / dt;
            p.vy = (t.currY() - t.prevY()) / dt;
            if (officials.get(t.entity) != null) {
                PoseCues cues = view.cues();
                p.cue = cues.cue(id.index, view.viewSeconds());
                p.cueAge = cues.age(id.index, view.viewSeconds());
            }
            if (view.intro() != null) {
                view.intro().override(id.index, p);
            }
            if (view.shootout() != null) {
                view.shootout().override(id.index, p); // ER66-09b
            }
            if (view.outro() != null) {
                view.outro().override(id.index, p);
            }
            if (view.halfTime() != null) {
                view.halfTime().override(id.index, p);
            }
        }
        return p;
    }

    /** A chosen frame (and its overlay) with the feet pivot at (sx, sy), texels on whole screen pixels. */
    static void drawFrame(Batch batch, ActorSprites.Frame f, double sx, double sy, int magnification) {
        ViewColors.white(batch);
        SpriteScale.draw(batch, f.sprite, sx, sy, f.texel, f.widthScale, magnification);
        if (f.overlay != null && f.overlayAlpha > 0) {
            ViewColors.white(batch, f.overlayAlpha);
            SpriteScale.draw(batch, f.overlay, sx, sy, f.texel, f.widthScale, magnification);
            ViewColors.white(batch);
        }
        // SPR-01: this man's own hair, moustache or beard and cap, grey masks tinted over the bare head
        double k = f.texel / Math.max(1, magnification); // ANIM-09: wind sway, art pixels to screen
        if (f.hair != null) {
            ViewColors.set(batch, f.hairRgb, 1f);
            SpriteScale.draw(batch, f.hair, sx + f.hairDx * k, sy, f.texel, f.widthScale, magnification);
        }
        if (f.facial != null) {
            ViewColors.set(batch, f.hairRgb, 1f);
            SpriteScale.draw(batch, f.facial, sx, sy, f.texel, f.widthScale, magnification);
        }
        if (f.cap != null) {
            ViewColors.set(batch, f.capRgb, 1f);
            SpriteScale.draw(batch, f.cap, sx + f.capDx * k, sy, f.texel, f.widthScale, magnification);
        }
        if (f.hair != null || f.facial != null || f.cap != null) {
            ViewColors.white(batch);
        }
    }

    /** A blocky figure in the role's colours, feet at (fx, fy). */
    private static void placeholder(Batch batch, TextureRegion white, SpawnRole role, boolean keeps, float fx, float fy,
            double scale, int direction, int step) {
        int[] colours = KITS[role == SpawnRole.HOME_PLAYER ? 0 : (role == SpawnRole.AWAY_PLAYER ? 1 : 2)];
        int h = (int) Math.max(6, Math.round(PERSON_HEIGHT_M * scale));
        int w = (int) Math.max(2, Math.round(PERSON_WIDTH_M * scale));
        float x0 = fx - w / 2;
        int legs = Math.round(h * 0.42f);
        int knickers = Math.max(1, Math.round(h * 0.14f));
        int head = Math.max(2, Math.round(h * 0.15f));
        int shirt = h - legs - knickers - head;
        // legs: two socks, apart on alternate steps when running sideways
        boolean apart = (step & 1) == 1 && direction % 4 != 0;
        int leg = Math.max(1, w / 3);
        ViewColors.set(batch, colours[2], 1f);
        batch.draw(white, x0 - (apart ? 1 : 0), fy, leg, legs);
        batch.draw(white, x0 + w - leg + (apart ? 1 : 0), fy, leg, legs);
        ViewColors.set(batch, colours[1], 1f);
        batch.draw(white, x0, fy + legs, w, knickers);
        ViewColors.set(batch, colours[0], 1f);
        batch.draw(white, x0, fy + legs + knickers, w, shirt);
        // arms one pixel outside the shirt when the figure is big enough
        if (w >= 3) {
            batch.draw(white, x0 - 1, fy + legs + knickers + 1, 1, shirt - 1);
            batch.draw(white, x0 + w, fy + legs + knickers + 1, 1, shirt - 1);
        }
        float headW = Math.max(1, w - 2);
        float hx = fx - headW / 2;
        ViewColors.set(batch, ArtMath.SKIN, 1f);
        batch.draw(white, hx, fy + legs + knickers + shirt, headW, head);
        boolean keeper = keeps && role != SpawnRole.OFFICIAL;
        if (keeper || role == SpawnRole.OFFICIAL) {
            ViewColors.set(batch, keeper ? ArtMath.mul(colours[0], 0.6) : ArtMath.INK, 1f);
            batch.draw(white, hx - 1, fy + h - 1, headW + 2, 1);
        }
    }

    /** VIEW-OVERHEAD: true when a ball at height {@code z} (metres) is drawn in the overhead pass. */
    public static boolean overhead(double z) {
        return z > OVERHEAD_Z_M;
    }

    /** The ball above head height in the last frame (drawn by {@link OverheadPass}), or null when it is in the sort. */
    public ViewTransform overheadBall() {
        return overheadBall;
    }

    /** Draws the overhead ball, if any, inside the caller's batch (sprites already begun this frame). */
    void drawOverheadBall(Batch batch, ViewArt art) {
        if (overheadBall != null) {
            ball(batch, art, overheadBall);
        }
    }

    private void ball(Batch batch, ViewArt art, ViewTransform t) {
        ViewCamera cam = view.viewCamera();
        ActorSprites.Pose p = pose(t, ids.get(t.entity), 0, cam.scale(t.y));
        boolean white = view.eraLook().whiteBall(); // VIEW-65: the era rule allows a white ball
        // FIX-VIEW-BALL-LINES: the white ball draws its repainted sheet too (it fell to the code-drawn piece, a square
        // at small sizes); the code-drawn piece is the last resort when no sheet is loaded
        ActorSprites.Frame sprite = white ? art.sprites().whiteBall(p) : art.sprites().ball(p);
        boolean large = AccessOptions.largeBall();
        boolean aids = view.quality().on(ShadowPass.BALL_AIDS_MODULE);
        double squash = aids ? view.ballAids().squash() : 0;
        double sx = cam.screenX(t.x, t.y);
        double sy = cam.screenY(t.y, Math.max(0, t.z));
        double drawn = BALL_DRAWN_M * cam.scale(t.y) * (large ? BallAids.LARGE_FACTOR : 1);
        if (aids || large) {
            rim(batch, art, sx, sy, drawn, squash, large);
        }
        if (sprite != null) {
            drawFrame(batch, sprite, sx, sy, p.magnification);
            return;
        }
        TextureRegion ball = white ? art.whiteBall(drawn) : art.ball(drawn);
        int size = ball.getRegionWidth();
        float w = (float) (size * (1 + squash));
        float h = (float) (size * (1 - squash * 0.6));
        float x = (float) Math.round(sx - w / 2.0);
        float y = (float) Math.round(sy);
        ViewColors.white(batch);
        batch.draw(ball, x, y, w, h);
    }

    /**
     * FUT-03 D-06: the pale rim round the ball (a pale ellipse a pixel or two wider behind it, so a dark ball on dark
     * ground still has an edge); the Large ball option makes it a halo. Squashes on the bounce with the ball.
     */
    private void rim(Batch batch, ViewArt art, double sx, double sy, double drawn, double squash, boolean large) {
        double d = Math.max(3, drawn) + (large ? 4 : 2);
        float w = (float) Math.round(d * (1 + squash));
        float h = (float) Math.round(d * (1 - squash * 0.6));
        ViewColors.set(batch, ShadowPass.PALE, large ? 0.85f : 0.7f);
        batch.draw(art.ellipse(), (float) Math.round(sx - w / 2.0), (float) Math.round(sy - 1), w, h);
        ViewColors.white(batch);
    }

    private void post(Batch batch, TextureRegion white, int k) {
        PitchGeometry p = view.pitch();
        ViewCamera cam = view.viewCamera();
        float[] post = postRect(cam, p, k);
        // VFX-01: the struck frame shudders for a moment (view only, with the particles module)
        int shudder = view.quality().on(ParticlePass.MODULE) ? view.vfx().shudder(postX(p, k), view.viewSeconds()) : 0;
        float x = post[0] + shudder;
        float bottom = post[1];
        float w = post[2];
        float top = post[3];
        ViewColors.set(batch, FRAME_PAINT, 1f);
        if (k % 2 == 1 && view.nets()) {
            net(batch, white, k);
        }
        ViewColors.set(batch, FRAME_PAINT, 1f);
        batch.draw(white, x, bottom, w, top - bottom);
        if (k % 2 == 0) {
            // the near post carries the crossbar back to the far post's top
            float[] far = postRect(cam, p, k + 1);
            line(batch, white, far[0] + shudder, far[3] - 1, x, top - 1, w);
        }
    }

    /**
     * Screen rectangle of post {@code k} (headless, TOP-3): {@code {left x, bottom row, width, top row}} in art pixels;
     * the post stands on the goal line at its own depth, up to the top of the crossbar. The foot row is the row that
     * holds the foot point (floor, like the touchlines) and the post's column is the goal line's column at that row's
     * depth, exactly as {@link PitchPass} draws the line there: rounding the foot to the nearest row put it up to one
     * row deeper than the column it was drawn at, so on the slanted goal line both posts (and the bar) stood beside
     * the chalk, behind the line (2 px in the wide view).
     */
    static float[] postRect(ViewCamera cam, PitchGeometry p, int k) {
        double gx = postX(p, k);
        double gy = postY(p, k);
        double barTop = p.crossbarUndersideZ() + 2 * p.params().crossbarRadiusM();
        float w = (float) Math.max(1, Math.round(2 * p.params().postRadiusM() * cam.scale(gy) * 1.5));
        float bottom = (float) Math.floor(cam.screenY(gy, 0));
        double footY = cam.groundYAtRow(bottom + 0.5);
        float x = (float) Math.floor(cam.screenX(gx, footY) - w / 2f + 0.5f);
        float top = (float) Math.round(cam.screenY(gy, barTop));
        return new float[] { x, bottom, w, top };
    }

    private static final int NET_PAINT = 0xD8D4C4;
    private static final int NET_COLS = 8;
    private static final int NET_ROWS = 5;
    private static final int NET_STEPS = 6;

    /**
     * FUT-03 D-15: the net of the goal at the end {@code k} belongs to, drawn once (with its far post, so the men in the
     * goalmouth and the near post and bar come over it): a slack mesh behind the frame, ripple and all.
     */
    private void net(Batch batch, TextureRegion white, int k) {
        PitchGeometry p = view.pitch();
        ViewCamera cam = view.viewCamera();
        double sign = k < 2 ? -1 : 1;
        double gx = sign * p.halfLength();
        double hw = p.postCentreY();
        double bar = p.crossbarUndersideZ();
        GoalMoment gm = view.moment();
        double age = Math.signum(gm.goalX()) == sign ? gm.secondsSince(view.viewSeconds()) : Double.NaN;
        double y0 = Math.max(-hw, Math.min(hw, gm.goalY()));
        ViewColors.set(batch, NET_PAINT, 0.55f);
        for (int c = 0; c <= NET_COLS; c++) {
            double y = -hw + 2 * hw * c / NET_COLS;
            strand(batch, white, cam, gx, sign, new double[] { 1, y, 0, 1, y, 1 }, bar, age, y0); // up the back
            strand(batch, white, cam, gx, sign, new double[] { 0, y, 1, 1, y, 1 }, bar, age, y0); // over the top
        }
        for (int r = 0; r <= NET_ROWS; r++) {
            double zf = (double) r / NET_ROWS;
            strand(batch, white, cam, gx, sign, new double[] { 1, -hw, zf, 1, hw, zf }, bar, age, y0); // across the back
            strand(batch, white, cam, gx, sign, new double[] { 0, -hw, zf, 1, -hw, zf }, bar, age, y0); // near side
            strand(batch, white, cam, gx, sign, new double[] { 0, hw, zf, 1, hw, zf }, bar, age, y0); // far side
        }
        ViewColors.white(batch);
    }

    /**
     * One strand of the net, {@code {frac, y, zFrac}} at each end, sampled so the bulge bends it ({@link GoalNet}).
     */
    private void strand(Batch batch, TextureRegion white, ViewCamera cam, double gx, double sign, double[] ends,
            double bar, double age, double y0) {
        double px = 0;
        double py = 0;
        for (int s = 0; s <= NET_STEPS; s++) {
            double t = (double) s / NET_STEPS;
            double frac = ends[0] + (ends[3] - ends[0]) * t;
            double y = ends[1] + (ends[4] - ends[1]) * t;
            double zf = ends[2] + (ends[5] - ends[2]) * t;
            double z = GoalNet.heightAt(frac, zf, bar);
            double x = gx + sign * GoalNet.depthAt(frac, age, y, z, y0);
            double sx = cam.screenX(x, y);
            double sy = cam.screenY(y, z);
            if (s > 0) {
                line(batch, white, (float) px, (float) py, (float) sx, (float) sy, 1);
            }
            px = sx;
            py = sy;
        }
    }

    /** A pixel line (Bresenham) of square dots {@code size} wide. */
    private static void line(Batch batch, TextureRegion white, float x0f, float y0f, float x1f, float y1f,
            float size) {
        int x0 = Math.round(x0f);
        int y0 = Math.round(y0f);
        int x1 = Math.round(x1f);
        int y1 = Math.round(y1f);
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        for (int guard = 0; guard < 4096; guard++) {
            batch.draw(white, x0, y0, size, size);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    private void flag(Batch batch, TextureRegion white, int k, double seconds) {
        PitchGeometry p = view.pitch();
        ViewCamera cam = view.viewCamera();
        double fxw = postX(p, k);
        double fyw = flagY(p, k);
        double scale = cam.scale(fyw);
        float x = (float) Math.round(cam.screenX(fxw, fyw));
        float bottom = (float) Math.round(cam.screenY(fyw, 0));
        float top = (float) Math.round(cam.screenY(fyw, FLAG_POLE_M));
        ViewColors.set(batch, ArtMath.WOOD_DK, 1f);
        batch.draw(white, x, bottom, 1, top - bottom);
        int size = (int) Math.max(2, Math.round(0.35 * scale));
        boolean flap = ((int) Math.floor(seconds * 4 + k)) % 2 == 0;
        ViewColors.set(batch, ArtMath.RED, 1f);
        batch.draw(white, x + 1, top - size, size + (flap ? 1 : 0), size);
    }

    // ---- inspection -------------------------------------------------------------------------------------------------

    /** Entries sorted in the last frame. */
    /** FUT-03 C-01: the frame {@link #prepare} chose for the entry drawn in place {@code i} (null: placeholder or not an actor). */
    public ActorSprites.Frame frameAt(int i) {
        int e = sort.order(i);
        return kinds[e] == ACTOR && hasFrame[e] ? frames[e] : null;
    }

    public int size() {
        return sort.size();
    }

    /** Kind of the entry drawn in place {@code i} ({@link #ACTOR}, {@link #BALL}, {@link #POST}, {@link #FLAG}). */
    public int kindAt(int i) {
        return kinds[sort.order(i)];
    }

    /** The view transform drawn in place {@code i}, or null for a post or flag. */
    public ViewTransform transformAt(int i) {
        int e = sort.order(i);
        return kinds[e] == ACTOR || kinds[e] == BALL ? interpolation.get(refs[e]) : null;
    }
}

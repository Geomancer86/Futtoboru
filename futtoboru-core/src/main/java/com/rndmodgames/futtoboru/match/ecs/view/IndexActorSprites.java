package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/**
 * The baked match sprites of D26 (E-21s) behind {@link ActorSprites}: reads {@code art/match/index.json}
 * ({@link SpriteIndex}), uploads the sheets this match needs into the viewer's {@link RuntimeAtlas} (both clubs' kits,
 * mud overlay, officials, touchline people, ball, crowd, props; 1x and 2x where baked) and picks every frame:
 *
 * <ul>
 * <li><b>Scale</b>: {@link SpriteScale#choose} from the perspective scale, magnification and the view's scale: 2x
 * everywhere in the default 10 px/m view (D28), the closest of 1x/2x in the wide view; drawn at {@link SpriteScale#size} (E-21n:
 * continuous in depth, so every man at one depth is the same size).</li>
 * <li><b>Animation</b> ({@link #motion}): down -> {@code fall} (once, from the moment he went down), then
 * {@code injured} (lying, looped) if he is hurt; injury "off" -> {@code injured}; moving -> {@code run} (or
 * {@code charge} while charging), its frame rate from the speed ({@link #RUN_REFERENCE_MPS} = the baked rate);
 * otherwise {@code idle}. The keeper (his side's keeper slot, VIEW-NOKEEPER) uses the keeper set (G2; no charge or injured frames there: run, and the last fall
 * frame). Officials walk (rate from speed) or stand.</li>
 * <li><b>Direction</b> ({@link #direction(ActorSprites.Pose, int, boolean)}): a scene's locked facing (pre-match), else
 * his running direction (the velocity, not the body's lagging facing), else toward the ball when standing, else the
 * last one kept; 8 directions, 0 = S (camera). Hysteresis: running starts above {@link #FACE_MOVE_MPS} and lasts
 * while above {@link #IDLE_SPEED_MPS}, and a sector is only left {@link #TURN_HYSTERESIS_RAD} past its edge, so a man
 * at a boundary does not flicker.</li>
 * <li><b>Kits</b>: one sheet per side from the match's clubs (ERA-KIT, {@link SpriteIndex#kitSeason}: the match's season
 * or the nearest earlier one; a club with no kit at all wears the plain neutral kit, never another club's). MD-02b: when the two shirts clash ({@link KitColours}) the
 * visitors wear their change sheet, or their own with the shirt recoloured to a neutral at load.</li>
 * <li><b>Mud</b>: the overlay over every player frame, alpha from the pitch wetness ({@link #mudAlpha}).</li>
 * <li><b>Ball</b> (BA2): {@code high} above {@link #HIGH_BALL_M}, wetness variant from the ball's water share
 * ({@link #ballWetness}), lace spin phase advanced by roll distance and spin; drawn from the small 1x frames in the
 * default view so it keeps its size next to the players ({@link SpriteScale#chooseBall}).</li>
 * </ul>
 * Animation state (run phase, when a player went down) is view-only, per entity key; time comes from the
 * {@link ViewFrame} (stops while paused). Every entry that touches art passes {@link ArtGuard#check(String)}.
 */
public final class IndexActorSprites implements ActorSprites {

    public static final String DEFAULT_SEASON = "1888-89";
    public static final String ART_ROOT = "art/match/";
    /** Below this speed an actor stands (idle). */
    public static final double IDLE_SPEED_MPS = 0.3;
    /** A standing man starts facing his running direction from this speed (hysteresis; he keeps it down to {@link #IDLE_SPEED_MPS}). */
    public static final double FACE_MOVE_MPS = 0.8;
    /** A direction sector is left only this far (rad) past its edge. */
    public static final double TURN_HYSTERESIS_RAD = Math.toRadians(10);
    /** Speed at which the run cycle plays at its baked rate. */
    public static final double RUN_REFERENCE_MPS = 6.0;
    /** Speed at which officials' walk cycle plays at its baked rate. */
    public static final double WALK_REFERENCE_MPS = 1.6;
    /** The ball uses its larger "high" frames above this height. */
    public static final double HIGH_BALL_M = 1.0;
    /** Ball circumference, m (lace spin from roll distance). */
    public static final double BALL_CIRCUMFERENCE_M = 0.69;
    /** Mud overlay at full strength from this wetness on (rain / wet pitch). */
    public static final double MUD_FULL_WETNESS = PitchConditions.RAIN;
    public static final float MUD_MAX_ALPHA = 0.85f;

    /** What an actor is doing, as far as the pictures go. */
    public enum Motion {
        IDLE, RUN, CHARGE, WALK, DRIBBLE, FALL, INJURED, CELEBRATE,
        /** FUT-03 D-08: a hurt man (injury 1-2) still playing; a flat-out run; the scorer's arms up; a team-mate's handshake. */
        LIMP, SPRINT, ARMS, HANDSHAKE
    }

    /** ANIM-01: a man walks below this speed ({@link #WALK_MAX_MPS}), and keeps walking until {@link #WALK_LEAVE_MPS}. */
    public static final double WALK_MAX_MPS = 1.8;
    public static final double WALK_LEAVE_MPS = 2.4;
    /** D-08: a man sprints from this speed, and keeps sprinting down to {@link #SPRINT_LEAVE_MPS}. */
    public static final double SPRINT_MIN_MPS = 7.0;
    public static final double SPRINT_LEAVE_MPS = 6.4;
    /** Speed at which the sprint cycle plays at its baked rate. */
    public static final double SPRINT_REFERENCE_MPS = 8.0;
    /** ANIM-01: a runner with the ball this close (m) and no higher than {@link #DRIBBLE_MAX_Z_M} is dribbling. */
    public static final double DRIBBLE_REACH_M = 1.0;
    public static final double DRIBBLE_MAX_Z_M = 0.6;

    static final String[] OFFICIALS = { "referee", "umpire-a", "umpire-b" };
    static final String[] BALL_WETNESS = { "dry", "damp", "soaked", "muddy" };

    static final String[] LOOK_PARTS = { "hair", "tache", "beard", "cap" };
    private static final int LOOK_SLOTS = 32;
    private static final int NO_LOOK = -1;
    /** The keeper's dark cap (SPR-01); public so the desk portrait (DESK-ART) wears the same one. */
    public static final int KEEPER_CAP_RGB = 0x28282E;
    private static final int FALLBACK_CAP_RGB = 0x303030;

    private final SpriteIndex index;
    /** ERA-KIT: the season of each side's kit sheet (the match's or the nearest earlier one). */
    private final String homeSeason;
    private final String awaySeason;
    private final String homeClub;
    private final String awayClub;
    /** MD-02b: the resolved kits (clash rule), shared with the scoreboard chips and the ground marks */
    private final KitColours.Resolution kits;

    /** Loaded sheets by scale (index 1 and 2). */
    private final Loaded[] home = new Loaded[3];
    private final Loaded[] away = new Loaded[3];
    private final Loaded[] mud = new Loaded[3];
    /** SPR-01: head overlays by part (hair, tache, beard, cap) and scale (index 1 and 2). */
    private final Loaded[][][] looks = new Loaded[2][LOOK_PARTS.length][3];
    /** Packed {@link ManLook} per team * LOOK_SLOTS + slot; {@link #NO_LOOK} until first needed. */
    private final int[] lookOf = filled(2 * LOOK_SLOTS, NO_LOOK);
    private final boolean[] lookKeeper = new boolean[2 * LOOK_SLOTS];
    private ActorSprites.Roster roster;
    /** Cap colour of a whole outfield side (club caps), -1 when none. */
    private final int[] sideCap = { -1, -1 };
    private final Map<String, Loaded[]> byKind = new LinkedHashMap<>();
    private boolean loaded;

    private final Frame frame = new Frame();
    private double viewSeconds;
    private double frameSeconds;
    private boolean paused;
    private double wetness;
    private double[] phase = new double[64];
    private double[] turnRef = new double[64];
    private double[] turnRefAt = negativeInfinity(64);
    private double[] plantUntil = negativeInfinity(64);
    private double[] downSince = new double[64];
    private boolean[] wasDown = new boolean[64];
    /** VIEW-DIVE: per man, view time his dive started / its ground phase started, and the heading he dived in. */
    private double[] diveSince = new double[64], diveDownSince = new double[64], diveHeading = new double[64];
    private int[] diveState = new int[64];
    /** ANIM-08: view time a keeper stood up from his dive's landing (never: no get-up pose at kick-off). */
    private double[] diveUpSince = negativeInfinity(64);
    private int[] lastDir = filled(64, -1);
    private boolean[] facingMove = new boolean[64];
    private boolean[] walking = new boolean[64];
    private boolean[] sprinting = new boolean[64];
    /** ANIM-01 (E-21j-FIX leftover): the facing state kept apart while a replay plays, restored when it ends. */
    private boolean inReplay;
    private int[] savedDir;
    private boolean[] savedFacing;
    private boolean[] savedWalking;
    private double[] savedPhase;
    private double[] upSince = negativeInfinity(64); // never stood up yet: no get-up pose at kick-off
    private double ballPhase;

    /** Default season, Preston North End against Accrington. */
    public IndexActorSprites() {
        this(DEFAULT_SEASON, "preston-north-end", "accrington");
    }

    public IndexActorSprites(String season, String homeClub, String awayClub) {
        this(SpriteIndex.load(), season, homeClub, awayClub);
    }

    public IndexActorSprites(SpriteIndex index, String season, String homeClub, String awayClub) {
        this.index = index;
        this.kits = KitColours.resolve(index, season, homeClub, awayClub);
        this.homeClub = kits.homeClub();
        this.awayClub = kits.awayClub();
        if (this.homeClub == null || this.awayClub == null) {
            throw new IllegalArgumentException("no kit sheets for season " + season + " in " + SpriteIndex.PATH);
        }
        this.homeSeason = kits.homeSeason();
        this.awaySeason = kits.awaySeason();
    }

    // ---- loading -------------------------------------------------------------------------------------------------

    @Override
    public void load(RuntimeAtlas atlas) {
        ArtGuard.check("match sprites");
        if (loaded) {
            return;
        }
        for (int s = 1; s <= 2; s++) {
            // SPR-01: each side's head overlays go right after its own bodies, onto the same atlas page, so a man and
            // his hair, beard and cap draw without a texture switch
            home[s] = load(atlas, index.kit(homeSeason, homeClub, s), kits.homeRecolour());
            loadLooks(atlas, 0, s);
            away[s] = load(atlas, awaySheet(s),
                    kits.awayChange() == KitColours.Change.NEUTRAL ? kits.neutral() : -1);
            loadLooks(atlas, 1, s);
            mud[s] = load(atlas, index.ofKind("overlay", s));
            for (String kind : new String[] { "officials", "people", "ball", "crowd", "touchline", HawkerArt.KIND }) {
                byKind.computeIfAbsent(kind, k -> new Loaded[3])[s] = load(atlas, index.ofKind(kind, s));
            }
            // FIX-VIEW-BALL-LINES: the white ball of the era rule is the ball sheet repainted white, so it keeps the
            // sheet's round frames and roll instead of the code-drawn piece (a filled square at the small sizes)
            byKind.computeIfAbsent(WHITE_BALL_KIND, k -> new Loaded[3])[s] = load(atlas, index.ofKind("ball", s), -1,
                    true);
        }
        SpriteIndex.Sheet homeKit = index.kit(homeSeason, homeClub, 1);
        SpriteIndex.Sheet awayKit = awaySheet(1);
        sideCap[0] = homeKit == null || kits.homePlain() ? -1 : homeKit.cap();
        sideCap[1] = awayKit == null || kits.awayChange() == KitColours.Change.NEUTRAL ? -1 : awayKit.cap();
        loaded = true;
    }

    private void loadLooks(RuntimeAtlas atlas, int team, int s) {
        for (int part = 0; part < LOOK_PARTS.length; part++) {
            looks[team][part][s] = load(atlas, index.sheet("look_" + LOOK_PARTS[part] + "_" + s + "x"));
        }
    }

    /** SPR-01: who is who (player id, age) so each man keeps his own look; without it the look follows team and slot. */
    public void setRoster(ActorSprites.Roster roster) {
        this.roster = roster;
        Arrays.fill(lookOf, NO_LOOK);
    }

    /** The packed {@link ManLook} of a man, computed once per man (no allocation per frame). */
    int lookOf(int team, int slot, boolean keeper) {
        int i = team * LOOK_SLOTS + Math.floorMod(slot, LOOK_SLOTS);
        if (lookOf[i] == NO_LOOK || lookKeeper[i] != keeper) {
            long id = roster == null ? 0 : roster.id(team, slot);
            int age = roster == null ? 0 : roster.age(team, slot);
            if (id == 0) {
                String club = team == 0 ? homeClub : awayClub;
                id = ((long) club.hashCode() << 8) + slot + 1;
            }
            lookOf[i] = ManLook.of(id, age, keeper);
            lookKeeper[i] = keeper;
        }
        return lookOf[i];
    }

    /** Fills the frame's head details and build for a player or keeper (SPR-01). */
    private void applyLook(Pose p, boolean keeper, int scaleIndex, String name, int dir, int f) {
        int team = p.role == SpawnRole.HOME_PLAYER ? 0 : 1;
        int look = lookOf(team, p.index, keeper);
        frame.look = look;
        frame.texel *= ManLook.heightScale(look);
        frame.widthScale = ManLook.widthScale(look);
        frame.hairRgb = ManLook.hairRgb(look);
        frame.hair = lookFrame(team, 0, scaleIndex, name, dir, f);
        int facial = ManLook.facial(look);
        frame.facial = facial == ManLook.CLEAN ? null : lookFrame(team, facial == ManLook.MOUSTACHE ? 1 : 2, scaleIndex, name, dir, f);
        boolean capped = ManLook.cap(look) || (!keeper && sideCap[team] >= 0);
        frame.capped = capped;
        frame.cap = capped && !p.bare ? lookFrame(team, 3, scaleIndex, name, dir, f) : null; // ANIM-09: blown off
        frame.hairDx = HairSway.hair(p.windX, p.windY, viewSeconds, p.key); // ANIM-09: sways with the air
        frame.capDx = HairSway.cap(frame.hairDx);
        if (keeper) {
            frame.capRgb = KEEPER_CAP_RGB;
        } else if (sideCap[team] >= 0) {
            frame.capRgb = sideCap[team];
        } else {
            int shirt = shirtColour(team);
            frame.capRgb = shirt >= 0 ? shirt : FALLBACK_CAP_RGB;
        }
    }

    private Sprite lookFrame(int team, int part, int scaleIndex, String name, int dir, int f) {
        Loaded sheet = looks[team][part][scaleIndex];
        Anim anim = sheet == null ? null : sheet.animations.get(name);
        return anim == null ? null : anim.frames[anim.frames.length == 1 ? 0 : dir][Math.max(0, f)];
    }

    public boolean loaded() {
        return loaded;
    }

    private Loaded load(RuntimeAtlas atlas, SpriteIndex.Sheet sheet) {
        return load(atlas, sheet, -1);
    }

    private Loaded load(RuntimeAtlas atlas, SpriteIndex.Sheet sheet, int neutral) {
        return load(atlas, sheet, neutral, false);
    }

    /** Sheet kind of the white ball (the ball sheet repainted by {@link #whiteLeather}). */
    public static final String WHITE_BALL_KIND = "ball-white";

    /**
     * FIX-VIEW-BALL-LINES: one ball-sheet pixel (RGBA8888) repainted for the white ball: the leather's light and shade
     * become a white ramp (the darker wet frames a greyer white), transparency kept. placeholder look (D30)
     */
    static int whiteLeather(int rgba) {
        int a = rgba & 0xFF;
        if (a == 0) {
            return rgba;
        }
        int r = rgba >>> 24;
        int g = rgba >>> 16 & 0xFF;
        int b = rgba >>> 8 & 0xFF;
        double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        double k = 0.42 + 0.58 * Math.min(1, lum / 0.55);
        int wr = (int) Math.round(248 * k);
        int wg = (int) Math.round(246 * k);
        int wb = (int) Math.round(238 * k);
        return wr << 24 | wg << 16 | wb << 8 | a;
    }

    private static void paintWhite(Pixmap pixmap) {
        pixmap.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                int px = pixmap.getPixel(x, y);
                int out = whiteLeather(px);
                if (out != px) {
                    pixmap.drawPixel(x, y, out);
                }
            }
        }
    }

    /** The away side's sheet at a scale: its change kit when the clash rule chose it, else its own. */
    SpriteIndex.Sheet awaySheet(int scale) {
        if (kits.awayChange() == KitColours.Change.CHANGE_KIT) {
            SpriteIndex.Sheet change = index.changeKit(awaySeason, awayClub, scale);
            if (change != null) {
                return change;
            }
        }
        return index.kit(awaySeason, awayClub, scale);
    }

    /** Every pixel of an uploaded sheet through {@link KitColours#recolour} (MD-02b neutral change). */
    private static void recolour(Pixmap pixmap, java.util.List<Integer> from, int to) {
        pixmap.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                int px = pixmap.getPixel(x, y);
                int out = KitColours.recolour(px, from, to);
                if (out != px) {
                    pixmap.drawPixel(x, y, out);
                }
            }
        }
    }

    /**
     * @param neutral the shirt colour to recolour the sheet's shirt to, -1 to keep it
     * @param white   repaint the sheet as the white ball ({@link #whiteLeather})
     */
    private Loaded load(RuntimeAtlas atlas, SpriteIndex.Sheet sheet, int neutral, boolean white) {
        if (sheet == null) {
            return null;
        }
        byte[] png = SpriteIndex.resource(ART_ROOT + sheet.file());
        Pixmap pixmap = new Pixmap(png, 0, png.length);
        try {
            if (neutral >= 0) {
                recolour(pixmap, sheet.colours(), neutral);
            }
            if (white) {
                paintWhite(pixmap);
            }
            SpriteIndex.Layout layout = index.layout(sheet.layout());
            Loaded out = new Loaded(sheet.scale());
            for (Map.Entry<String, int[]> e : layout.regions().entrySet()) {
                int[] r = e.getValue();
                if ("look".equals(sheet.kind()) && r[2] == 1 && r[3] == 1 && pixmap.getPixel(r[0], r[1]) == 0) {
                    continue; // SPR-01: a frame with nothing of this part (no beard seen from behind) takes no atlas space
                }
                TextureRegion region = atlas.add(pixmap, r[0], r[1], r[2], r[3]);
                if (region == null) {
                    throw new IllegalStateException(sheet.id() + ":" + e.getKey() + " bigger than an atlas page");
                }
                out.regions.put(e.getKey(), new Sprite(region, r[2], r[3], r[4], r[3] - 1 - r[5], sheet.scale()));
            }
            for (SpriteIndex.Animation a : layout.animations().values()) {
                int dirs = a.dirs() > 0 ? ActorSprites.DIRECTIONS : 1;
                Sprite[][] frames = new Sprite[dirs][a.frames()];
                for (int d = 0; d < dirs; d++) {
                    for (int f = 0; f < a.frames(); f++) {
                        frames[d][f] = out.regions.get(index.regionName(a, d, f));
                    }
                }
                out.animations.put(a.name(), new Anim(a, frames));
            }
            return out;
        } finally {
            pixmap.dispose();
        }
    }

    // ---- per frame -----------------------------------------------------------------------------------------------

    @Override
    public void begin(ViewFrame view) {
        viewSeconds = view.viewSeconds();
        frameSeconds = view.paused() ? 0 : view.frameSeconds();
        paused = view.paused();
        wetness = view.wetness();
        replay(view.replaying());
    }

    /**
     * A replay draws recorded poses through the same chooser: its hysteresis state (last direction, facing run, phase)
     * is saved on entering and put back on leaving, so a man keeps his live facing after the replay.
     */
    void replay(boolean on) {
        if (on && !inReplay) {
            savedDir = lastDir.clone();
            savedFacing = facingMove.clone();
            savedWalking = walking.clone();
            savedPhase = phase.clone();
        } else if (!on && inReplay && savedDir != null) {
            ensure(savedDir.length - 1);
            Arrays.fill(lastDir, -1);
            Arrays.fill(facingMove, false);
            Arrays.fill(walking, false);
            Arrays.fill(sprinting, false);
            Arrays.fill(phase, 0);
            System.arraycopy(savedDir, 0, lastDir, 0, savedDir.length);
            System.arraycopy(savedFacing, 0, facingMove, 0, savedFacing.length);
            System.arraycopy(savedWalking, 0, walking, 0, savedWalking.length);
            System.arraycopy(savedPhase, 0, phase, 0, savedPhase.length);
            savedDir = null;
        }
        inReplay = on;
    }

    @Override
    public Frame actor(Pose p) {
        if (!loaded || p.role == null) {
            return null;
        }
        boolean official = p.role == SpawnRole.OFFICIAL;
        Loaded[] set = official ? byKind.get("officials")
                : p.role == SpawnRole.HOME_PLAYER ? home : p.role == SpawnRole.AWAY_PLAYER ? away : null;
        if (set == null || set[1] == null) {
            return null;
        }
        int choice = SpriteScale.choose(p.pixelsPerMetre, p.magnification, set[2] != null ? 2 : 1,
                p.viewPixelsPerMetre);
        Loaded sheet = set[SpriteScale.sheet(choice)];
        ensure(p.key);
        boolean diveKeeper = !official && p.keeps() && (p.diving || p.dived);
        int diveNow = !diveKeeper ? 0 : p.diving ? 1 : 2;
        if (diveNow != diveState[p.key]) {
            if (diveNow == 1) {
                diveSince[p.key] = viewSeconds;
                diveHeading[p.key] = p.facing;
            } else if (diveNow == 2) {
                diveDownSince[p.key] = viewSeconds;
            } else if (diveState[p.key] == 2) {
                diveUpSince[p.key] = viewSeconds; // ANIM-08: the sim stood him up: he gets up from the landing
            }
            diveState[p.key] = diveNow;
        }
        if (diveNow == 1 && p.speed() > 0.3) {
            diveHeading[p.key] = Math.atan2(p.vy, p.vx); // the committed launch direction
        }
        // the sim's "down" covers the getting up after a dive: that has its own frames, not the fall
        boolean down = !official && (p.down || p.injury == 3) && diveNow != 2;
        if (down && !wasDown[p.key]) {
            downSince[p.key] = viewSeconds;
        }
        if (wasDown[p.key] && !down) {
            upSince[p.key] = viewSeconds;
        }
        wasDown[p.key] = down;
        double speed = p.speed();
        boolean keeper = !official && p.keeps();
        Motion m = p.handshake && !official && !down ? Motion.HANDSHAKE
                : p.arms && !official && !down ? Motion.ARMS
                : p.celebrate && !official && !down ? Motion.CELEBRATE
                : motion(official, speed, down, p.injury, p.charge, viewSeconds - downSince[p.key],
                        fallSeconds(sheet, keeper), !keeper && dribbling(p), walking[p.key], sprinting[p.key]);
        walking[p.key] = !official && walking(speed, walking[p.key]);
        sprinting[p.key] = !official && sprinting(speed, sprinting[p.key]);
        String name = animationName(m, official, keeper, p.index);
        Anim anim = sheet.animations.get(name);
        if (anim == null) {
            return null;
        }
        int frames = anim.info.frames();
        int f;
        switch (m) {
            case RUN, CHARGE, WALK, DRIBBLE, LIMP, SPRINT -> {
                double ref = m == Motion.WALK || m == Motion.LIMP ? WALK_REFERENCE_MPS
                        : m == Motion.SPRINT ? SPRINT_REFERENCE_MPS : RUN_REFERENCE_MPS;
                phase[p.key] += stride(speed, frameSeconds, anim.info.fps(), ref) * cadence(p.tired);
                f = (int) Math.floor(phase[p.key]) % frames;
            }
            case FALL -> f = (int) Math.min(frames - 1, Math.floor((viewSeconds - downSince[p.key]) * anim.info.fps()));
            case INJURED -> f = loopFrame(viewSeconds, anim.info.fps(), frames, 0);
            default -> f = loopFrame(viewSeconds, anim.info.fps(), frames, offset(p.key));
        }
        int dir = direction(p, lastDir[p.key], facingMove[p.key]);
        lastDir[p.key] = dir;
        facingMove[p.key] = speed > (facingMove[p.key] ? IDLE_SPEED_MPS : FACE_MOVE_MPS);
        boolean plant = !official && !down && p.cue == PoseCues.Cue.NONE && turnPlant(p.key, p, speed);
        if (official && p.cue != PoseCues.Cue.NONE) {
            // ANIM-02: an umpire's flag, the referee's signal (a missing frame set, e.g. a flag for the referee, is ignored)
            String overName = OFFICIALS[Math.floorMod(p.index, OFFICIALS.length)] + "/" + p.cue.anim;
            Anim over = sheet.animations.get(overName);
            if (over != null) {
                anim = over;
                name = overName;
                f = cueFrame(p.cue, p.cueAge, over.info.fps(), over.info.frames());
            }
        }
        if (!official && !down) {
            // F-20: action poses over run / idle, from view-side cues only
            Anim over = null;
            String overName = null;
            int of = 0;
            String who = keeper ? "keeper/" : "player/";
            if (diveNow != 0) {
                dir = direction(diveHeading[p.key]);
                if (diveNow == 1 && p.cue == PoseCues.Cue.PARRY) {
                    overName = "keeper/parry";
                    over = sheet.animations.get(overName);
                    of = over == null ? 0 : cueFrame(p.cue, p.cueAge, over.info.fps(), over.info.frames());
                } else if (diveNow == 1) {
                    overName = "keeper/dive";
                    over = sheet.animations.get(overName);
                    of = over == null ? 0 : cueFrame(PoseCues.Cue.DIVE, viewSeconds - diveSince[p.key], over.info.fps(),
                            over.info.frames());
                } else {
                    // ANIM-08: lands on his side (the frames once, then lying) while the sim has him recovering
                    overName = "keeper/dive_land";
                    over = sheet.animations.get(overName);
                    of = over == null ? 0 : (int) Math.min(over.info.frames() - 1,
                            Math.floor(Math.max(0, viewSeconds - diveDownSince[p.key]) * over.info.fps()));
                }
            } else if (keeper && viewSeconds - diveUpSince[p.key] < PoseCues.GET_UP_S) {
                overName = "keeper/dive_land"; // ANIM-08: the landing played backwards, as every get-up
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = gettingUpFrame(viewSeconds - diveUpSince[p.key], over.info.frames());
                    dir = direction(diveHeading[p.key]);
                }
            } else if (p.cue != PoseCues.Cue.NONE) {
                overName = who + p.cue.anim;
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = cueFrame(p.cue, p.cueAge, over.info.fps(), over.info.frames());
                    if (p.cue == PoseCues.Cue.DIVE && !Double.isNaN(p.cueHeading)) {
                        dir = direction(p.cueHeading); // the pose's own facing; the walking direction is kept
                    }
                }
            } else if (p.dejected && !keeper && (m == Motion.IDLE || m == Motion.WALK)) {
                overName = who + "dejected";
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = loopFrame(viewSeconds, over.info.fps(), over.info.frames(), offset(p.key));
                }
            } else if (p.tired && p.stopped && !keeper && m == Motion.IDLE && p.cue == PoseCues.Cue.NONE && !p.windup
                    && p.anticipation == PoseCues.Anticipation.NONE) {
                overName = "player/tired"; // ANIM-09: hands on the knees in a stoppage
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = loopFrame(viewSeconds, over.info.fps(), over.info.frames(), offset(p.key));
                }
            } else if (p.windup) {
                overName = who + "kick";
                over = sheet.animations.get(overName);
            } else if (anticipate(p.anticipation, keeper) != null) {
                String[] a = anticipate(p.anticipation, keeper);
                overName = who + a[0];
                over = sheet.animations.get(overName);
                of = over == null ? 0 : Math.min(Integer.parseInt(a[1]), over.info.frames() - 1);
            } else if (plant && !keeper) {
                overName = who + "trap"; // placeholder plant frame: the trap's braced first frame
                over = sheet.animations.get(overName);
                of = 0;
            } else if (p.stumble) {
                overName = who + "fall";
                over = sheet.animations.get(overName);
            } else if (p.holding && keeper && (m == Motion.IDLE || m == Motion.WALK)) {
                overName = "keeper/bounce";
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = loopFrame(viewSeconds, over.info.fps(), over.info.frames(), offset(p.key));
                }
            } else if (viewSeconds - upSince[p.key] < PoseCues.GET_UP_S) {
                overName = who + "fall";
                over = sheet.animations.get(overName);
                if (over != null) {
                    of = gettingUpFrame(viewSeconds - upSince[p.key], over.info.frames());
                }
            }
            if (over != null) {
                anim = over;
                name = overName;
                f = of;
            }
        }
        frame.sprite = anim.frames[anim.frames.length == 1 ? 0 : dir][Math.max(0, f)];
        frame.texel = SpriteScale.figureSize(p.pixelsPerMetre, p.magnification, set[2] != null ? 2 : 1,
                p.viewPixelsPerMetre); // VIEW-SCALE: one size for every figure at a depth
        frame.animation = name;
        frame.direction = dir;
        frame.frame = f;
        frame.lift = official || down ? 0 : (float) PoseCues.hop(p.cue, p.cueAge); // ANIM-08: view-only hop
        frame.overlay = null;
        frame.overlayAlpha = 0;
        frame.hair = frame.facial = frame.cap = null;
        frame.capped = false;
        frame.hairDx = frame.capDx = 0;
        frame.widthScale = 1;
        frame.look = 0;
        if (!official) {
            applyLook(p, keeper, SpriteScale.sheet(choice), name, dir, f);
        }
        float mudAlpha = official ? 0 : mudAlpha(wetness);
        Loaded overlay = mud[SpriteScale.sheet(choice)];
        if (mudAlpha > 0.02f && overlay != null) {
            Anim mudAnim = overlay.animations.get(name);
            if (mudAnim != null) {
                frame.overlay = mudAnim.frames[mudAnim.frames.length == 1 ? 0 : dir][Math.max(0, f)];
                frame.overlayAlpha = mudAlpha;
            }
        }
        return frame.sprite == null ? null : frame;
    }

    @Override
    public Frame ball(Pose p) {
        return ball(p, "ball");
    }

    @Override
    public Frame whiteBall(Pose p) {
        return ball(p, WHITE_BALL_KIND);
    }

    private Frame ball(Pose p, String kind) {
        Loaded[] set = byKind.get(kind);
        if (!loaded || set == null || set[1] == null) {
            return null;
        }
        int choice = SpriteScale.chooseBall(p.pixelsPerMetre, p.magnification, p.viewPixelsPerMetre);
        Loaded sheet = set[SpriteScale.sheet(choice)];
        String name = ballAnimation(p.z, p.saturation);
        Anim anim = sheet.animations.get(name);
        if (anim == null) {
            return null;
        }
        double roll = Math.sqrt(p.vx * p.vx + p.vy * p.vy) / BALL_CIRCUMFERENCE_M;
        ballPhase += frameSeconds * (roll + Math.abs(p.spin) / (2 * Math.PI)) * anim.info.frames();
        int frames = anim.info.frames();
        int f = Math.floorMod((int) Math.floor(ballPhase), frames);
        frame.sprite = anim.frames[0][f];
        frame.texel = SpriteScale.ballSize(p.pixelsPerMetre, p.magnification, p.viewPixelsPerMetre);
        frame.overlay = null;
        frame.overlayAlpha = 0;
        frame.hair = frame.facial = frame.cap = null;
        frame.capped = false;
        frame.hairDx = frame.capDx = 0;
        frame.widthScale = 1;
        frame.look = 0;
        frame.animation = name;
        frame.direction = 0;
        frame.frame = f;
        return frame.sprite == null ? null : frame;
    }

    @Override
    public Sprite sprite(String kind, String name, int scale) {
        Loaded[] set = byKind.get(kind);
        if (set == null) {
            return null;
        }
        Loaded sheet = scale >= 2 && set[2] != null ? set[2] : set[1];
        return sheet == null ? null : sheet.regions.get(name);
    }

    // ---- rules (pure, tested) ------------------------------------------------------------------------------------

    /** What an actor is doing. */
    public static Motion motion(boolean official, double speed, boolean down, int injury, boolean charge,
            double downSeconds, double fallSeconds) {
        return motion(official, speed, down, injury, charge, downSeconds, fallSeconds, false, false);
    }

    /** Whether a man at {@code speed} walks: slow enough, with hysteresis ({@code was} = he walked last frame). */
    public static boolean walking(double speed, boolean was) {
        return speed > IDLE_SPEED_MPS && speed < (was ? WALK_LEAVE_MPS : WALK_MAX_MPS);
    }

    /** D-08: whether a man at {@code speed} sprints, with hysteresis ({@code was} = he sprinted last frame). */
    public static boolean sprinting(double speed, boolean was) {
        return speed >= (was ? SPRINT_LEAVE_MPS : SPRINT_MIN_MPS);
    }

    /** Whether an outfield man has the ball at his feet (the ball close to him and on the ground). */
    public static boolean dribbling(ActorSprites.Pose p) {
        double dx = p.ballX - p.x;
        double dy = p.ballY - p.y;
        return p.ballKnown && dx * dx + dy * dy <= DRIBBLE_REACH_M * DRIBBLE_REACH_M && p.ballZ <= DRIBBLE_MAX_Z_M;
    }

    /** As above with ANIM-01's walking pace and the man in possession ({@code dribbling}, running with the ball). */
    public static Motion motion(boolean official, double speed, boolean down, int injury, boolean charge,
            double downSeconds, double fallSeconds, boolean dribbling, boolean wasWalking) {
        return motion(official, speed, down, injury, charge, downSeconds, fallSeconds, dribbling, wasWalking, false);
    }

    /** As above with D-08: a hurt man (injury 1-2) limps, a fast one sprints ({@code wasSprinting}: hysteresis). */
    public static Motion motion(boolean official, double speed, boolean down, int injury, boolean charge,
            double downSeconds, double fallSeconds, boolean dribbling, boolean wasWalking, boolean wasSprinting) {
        if (official) {
            return speed > IDLE_SPEED_MPS ? Motion.WALK : Motion.IDLE;
        }
        if (down) {
            return downSeconds < fallSeconds || injury == 0 ? Motion.FALL : Motion.INJURED;
        }
        if (speed > IDLE_SPEED_MPS) {
            if (charge) {
                return Motion.CHARGE;
            }
            if (walking(speed, wasWalking)) {
                return injury == 1 || injury == 2 ? Motion.LIMP : Motion.WALK;
            }
            if (injury == 1 || injury == 2) {
                return Motion.LIMP;
            }
            return dribbling ? Motion.DRIBBLE : sprinting(speed, wasSprinting) ? Motion.SPRINT : Motion.RUN;
        }
        return Motion.IDLE;
    }

    /** The animation name in the index ({@code player/run}, {@code keeper/fall}, {@code referee/walk} ...). */
    public static String animationName(Motion m, boolean official, boolean keeper, int index) {
        if (official) {
            String who = OFFICIALS[Math.floorMod(index, OFFICIALS.length)];
            return m == Motion.WALK ? who + "/walk" : who + "/idle";
        }
        if (keeper) {
            return switch (m) {
                case RUN, CHARGE, DRIBBLE, SPRINT -> "keeper/run";
                case WALK, LIMP -> "keeper/walk";
                case FALL -> "keeper/fall";
                case INJURED -> "keeper/injured";
                case CELEBRATE, ARMS, HANDSHAKE -> "keeper/celebrate";
                default -> "keeper/idle";
            };
        }
        return switch (m) {
            case RUN -> "player/run";
            case WALK -> "player/walk";
            case DRIBBLE -> "player/dribble";
            case CHARGE -> "player/charge";
            case FALL -> "player/fall";
            case INJURED -> "player/injured";
            case CELEBRATE -> "player/celebrate";
            case LIMP -> "player/limp";
            case SPRINT -> "player/sprint";
            case ARMS -> "player/arms";
            case HANDSHAKE -> "player/handshake";
            default -> "player/idle";
        };
    }

    /** ANIM-09: a man whose match reserve (0..1) is below this is worn out (placeholder, D30). */
    public static final double TIRED_RESERVE = 0.35;
    /** ANIM-09: a tired man's cycle plays at this share of the normal rate (positions unchanged). */
    public static final double TIRED_CADENCE = 0.85;

    /** ANIM-09: whether a man with this match reserve looks tired. */
    public static boolean tired(double reserve) {
        return reserve < TIRED_RESERVE;
    }

    /** ANIM-09: the run/walk cycle's rate factor. */
    public static double cadence(boolean tired) {
        return tired ? TIRED_CADENCE : 1.0;
    }

    /** D-09: run-cycle frames advanced by {@code seconds} at {@code speed}: by distance travelled, so the feet hold the ground. */
    public static double stride(double speed, double seconds, double fps, double referenceMps) {
        return speed * seconds * fps / referenceMps;
    }

    /** D-02: baked animation and frame of an anticipation (placeholders from existing poses); null for none. */
    static String[] anticipate(PoseCues.Anticipation a, boolean keeper) {
        return switch (a) {
            case PLANT -> keeper ? null : new String[] { "pass", "0" };
            case CROUCH -> keeper ? null : new String[] { "header", "0" };
            case KEEPER_SET -> keeper ? new String[] { "catch", "0" } : null;
            default -> null;
        };
    }

    /** D-09: a heading change of at least this many rad inside {@link #TURN_WINDOW_S} while running plants a foot. */
    public static final double SHARP_TURN_RAD = Math.toRadians(100);
    public static final double TURN_WINDOW_S = 0.3;
    public static final double PLANT_S = 0.18;
    public static final double PLANT_MIN_MPS = 2.5;

    /** D-09: updates the turn tracker of {@code key}; true while a sharp turn's plant frame shows. */
    private boolean turnPlant(int key, Pose p, double speed) {
        if (paused || inReplay) {
            return viewSeconds < plantUntil[key];
        }
        if (speed >= PLANT_MIN_MPS) {
            double h = Math.atan2(p.vy, p.vx);
            if (viewSeconds - turnRefAt[key] > TURN_WINDOW_S || turnRefAt[key] > viewSeconds) {
                turnRef[key] = h;
                turnRefAt[key] = viewSeconds;
            } else if (sharpTurn(turnRef[key], h)) {
                plantUntil[key] = viewSeconds + PLANT_S;
                turnRef[key] = h;
                turnRefAt[key] = viewSeconds;
            }
        } else {
            turnRefAt[key] = Double.NEGATIVE_INFINITY;
        }
        return viewSeconds < plantUntil[key];
    }

    /** D-09: whether the heading change from {@code before} to {@code after} (rad) is a sharp turn. */
    public static boolean sharpTurn(double before, double after) {
        return Math.abs(Math.IEEEremainder(after - before, 2 * Math.PI)) >= SHARP_TURN_RAD;
    }

    /** Frame of an action cue {@code age} seconds in: frames at the baked rate, the last held. */
    public static int cueFrame(PoseCues.Cue cue, double age, double fps, int frames) {
        if (cue == PoseCues.Cue.THROW_READY) {
            return 0;
        }
        return (int) Math.max(0, Math.min(frames - 1, Math.floor(age * fps)));
    }

    /** Frame while standing up {@code seconds} after leaving the ground: the fall played backwards in GET_UP_S. */
    public static int gettingUpFrame(double seconds, int frames) {
        return (int) Math.max(0, Math.min(frames - 1, frames - 1 - Math.floor(seconds / PoseCues.GET_UP_S * frames)));
    }

    /** Direction 0..7 (0 = S, 2 = E, 4 = N, 6 = W) for a heading in rad (0 = +x, counter-clockwise, +y away). */
    public static int direction(double headingRad) {
        int d = (int) Math.round(headingRad / (Math.PI / 4));
        return Math.floorMod(d + 2, ActorSprites.DIRECTIONS);
    }

    /** Direction of an actor with no history (placeholder figures, tests): see {@link #direction(ActorSprites.Pose, int, boolean)}. */
    public static int direction(Pose p) {
        return direction(p, -1, false);
    }

    /**
     * Direction of an actor: a locked facing (pre-match scene), else his running direction, else toward the ball
     * (unless he is on it), else {@code last} kept, else his body's facing, else S.
     *
     * @param last      the direction drawn last frame, -1 for none (hysteresis, and what a standing man keeps)
     * @param wasMoving whether he was facing his run last frame (hysteresis of the speed threshold)
     */
    public static int direction(Pose p, int last, boolean wasMoving) {
        if (p.facingLocked) {
            return direction(p.facing, last);
        }
        if (p.speed() > (wasMoving ? IDLE_SPEED_MPS : FACE_MOVE_MPS)) {
            return direction(Math.atan2(p.vy, p.vx), last);
        }
        double dx = p.ballX - p.x;
        double dy = p.ballY - p.y;
        if (dx * dx + dy * dy >= 0.25) {
            return direction(Math.atan2(dy, dx), last);
        }
        if (last >= 0) {
            return last;
        }
        return p.hasFacing ? direction(p.facing) : 0;
    }

    /** Direction 0..7 for a heading, but {@code last} while the heading is within {@link #TURN_HYSTERESIS_RAD} of its sector. */
    public static int direction(double headingRad, int last) {
        int d = direction(headingRad);
        if (last < 0 || d == last) {
            return d;
        }
        double centre = (last - 2) * (Math.PI / 4); // inverse of direction(double)
        double diff = Math.abs(Math.IEEEremainder(headingRad - centre, 2 * Math.PI));
        return diff <= Math.PI / 8 + TURN_HYSTERESIS_RAD ? last : d;
    }

    /** Frame-rate multiplier from speed: the baked rate at the reference speed, clamped to 0.4..1.6. */
    public static double rate(double speed, double reference) {
        double r = speed / reference;
        return r < 0.4 ? 0.4 : (r > 1.6 ? 1.6 : r);
    }

    /** Mud overlay alpha for a pitch wetness (0 dry, {@link #MUD_MAX_ALPHA} from {@link #MUD_FULL_WETNESS}). */
    public static float mudAlpha(double wetness) {
        double k = wetness / MUD_FULL_WETNESS;
        k = k < 0 ? 0 : (k > 1 ? 1 : k);
        return (float) (k * MUD_MAX_ALPHA);
    }

    /** Ball wetness variant 0..3 (dry, damp, soaked, muddy) from its water share 0..1. */
    public static int ballWetness(double saturation) {
        return saturation < 0.1 ? 0 : saturation < 0.35 ? 1 : saturation < 0.7 ? 2 : 3;
    }

    /** {@code ball/<ground|high>/<wetness>}. */
    public static String ballAnimation(double z, double saturation) {
        return (z > HIGH_BALL_M ? "ball/high/" : "ball/ground/") + BALL_WETNESS[ballWetness(saturation)];
    }

    private static int loopFrame(double seconds, double fps, int frames, double offset) {
        return Math.floorMod((int) Math.floor((seconds + offset) * fps), frames);
    }

    /** A per-actor idle offset so a team does not breathe in step. */
    private static double offset(int key) {
        return ((key * 0.6180339887) % 1.0) * 2.0;
    }

    private static int[] filled(int n, int v) {
        int[] a = new int[n];
        Arrays.fill(a, v);
        return a;
    }

    private static double[] negativeInfinity(int n) {
        double[] a = new double[n];
        Arrays.fill(a, Double.NEGATIVE_INFINITY);
        return a;
    }

    private static double fallSeconds(Loaded sheet, boolean keeper) {
        Anim a = sheet.animations.get(keeper ? "keeper/fall" : "player/fall");
        return a == null ? 0.5 : a.info.frames() / a.info.fps();
    }

    private void ensure(int key) {
        if (key >= phase.length) {
            int n = Math.max(key + 1, phase.length * 2);
            phase = Arrays.copyOf(phase, n);
            downSince = Arrays.copyOf(downSince, n);
            wasDown = Arrays.copyOf(wasDown, n);
            diveSince = Arrays.copyOf(diveSince, n);
            diveDownSince = Arrays.copyOf(diveDownSince, n);
            diveHeading = Arrays.copyOf(diveHeading, n);
            diveState = Arrays.copyOf(diveState, n);
            int oldUp = diveUpSince.length;
            diveUpSince = Arrays.copyOf(diveUpSince, n);
            Arrays.fill(diveUpSince, oldUp, n, Double.NEGATIVE_INFINITY);
            int oldDirs = lastDir.length;
            lastDir = Arrays.copyOf(lastDir, n);
            Arrays.fill(lastDir, oldDirs, n, -1);
            facingMove = Arrays.copyOf(facingMove, n);
            walking = Arrays.copyOf(walking, n);
            sprinting = Arrays.copyOf(sprinting, n);
            int old = upSince.length;
            upSince = Arrays.copyOf(upSince, n);
            Arrays.fill(upSince, old, n, Double.NEGATIVE_INFINITY);
            turnRef = Arrays.copyOf(turnRef, n);
            turnRefAt = Arrays.copyOf(turnRefAt, n);
            Arrays.fill(turnRefAt, old, n, Double.NEGATIVE_INFINITY);
            plantUntil = Arrays.copyOf(plantUntil, n);
            Arrays.fill(plantUntil, old, n, Double.NEGATIVE_INFINITY);
        }
    }

    public String homeClub() {
        return homeClub;
    }

    /** MD-02b: the resolved kits of the match (clash rule). */
    public KitColours.Resolution kits() {
        return kits;
    }

    @Override
    public int shirtColour(int team) {
        return team == 0 ? kits.homeShirt() : kits.awayShirt();
    }

    public String awayClub() {
        return awayClub;
    }

    public SpriteIndex index() {
        return index;
    }

    /** Whether frames are paused (tests). */
    boolean paused() {
        return paused;
    }

    private static final class Loaded {
        final int scale;
        final Map<String, Sprite> regions = new LinkedHashMap<>();
        final Map<String, Anim> animations = new LinkedHashMap<>();

        Loaded(int scale) {
            this.scale = scale;
        }
    }

    private record Anim(SpriteIndex.Animation info, Sprite[][] frames) {
    }
}

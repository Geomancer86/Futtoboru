package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/**
 * Where the draw passes get their pictures: players, keepers and officials ({@link #actor(Pose)}), the ball
 * ({@link #ball(Pose)}) and named pieces of the crowd, touchline and people sheets ({@link #sprite(String, String, int)}).
 * {@link IndexActorSprites} serves the baked sheets of D26 ({@code resources/art/match/index.json}); {@link #NONE}
 * answers null for everything and the passes draw placeholders.
 *
 * <p>Directions follow the index (README): 0 = S (faces the camera), 1 = SE, 2 = E (screen right), 3 = NE, 4 = N
 * (away), 5 = NW, 6 = W, 7 = SW.
 */
public interface ActorSprites {

    /** No sprites: the passes draw placeholders. */
    ActorSprites NONE = new ActorSprites() {
        @Override
        public void load(RuntimeAtlas atlas) {
        }

        @Override
        public Frame actor(Pose pose) {
            return null;
        }

        @Override
        public Frame ball(Pose pose) {
            return null;
        }

        @Override
        public Sprite sprite(String kind, String name, int scale) {
            return null;
        }
    };

    int DIRECTIONS = 8;

    /** Packs every frame into the viewer's atlas (render thread, once, before the first draw; never in a tick). */
    void load(RuntimeAtlas atlas);

    /** Once per frame before any lookup: view clock, frame time, pitch wetness. */
    default void begin(ViewFrame frame) {
    }

    /**
     * MD-02b: the main shirt colour (0xRRGGBB) a side wears on the pitch after the clash rule, team 0 home and 1 away;
     * -1 when unknown (the viewer's fallback colours then).
     */
    default int shirtColour(int team) {
        return -1;
    }

    /** The picture of a player, keeper or official this frame, or null for the placeholder. */
    Frame actor(Pose pose);

    /** The picture of the ball this frame, or null for the code-drawn ball. */
    Frame ball(Pose pose);

    /** VIEW-65 / FIX-VIEW-BALL-LINES: the white ball of the era rule this frame, or null for the code-drawn one. */
    default Frame whiteBall(Pose pose) {
        return null;
    }

    /**
     * A named piece of a non-kit sheet, or null.
     *
     * @param kind  sheet kind ({@code crowd}, {@code touchline}, {@code people}, {@code officials}, {@code ball})
     * @param name  region name ({@code prop/rope/0}, {@code trainer/idle/S/1} ...)
     * @param scale sheet scale (1 or 2); a missing 2x falls back to 1x
     */
    Sprite sprite(String kind, String name, int scale);

    /** One region with its feet pivot: {@code pivotX} from the left, {@code footY} from the bottom, in texels. */
    final class Sprite {
        public final TextureRegion region;
        public final int width;
        public final int height;
        public final int pivotX;
        public final int footY;
        /** Sheet scale (1 or 2). */
        public final int scale;

        public Sprite(TextureRegion region, int width, int height, int pivotX, int footY, int scale) {
            this.region = region;
            this.width = width;
            this.height = height;
            this.pivotX = pivotX;
            this.footY = footY;
            this.scale = scale;
        }
    }

    /**
     * What a pass knows about one drawn actor this frame (filled by the pass, reused: no allocation). Sim values are
     * copies; a sprite source never sees a component.
     */
    final class Pose {
        /** Stable per-entity key (creation index) for view-side animation state. */
        public int key;
        public SpawnRole role;
        /** Slot (0 = keeper) for players; order among officials (0 = referee, 1 and 2 umpires). */
        public int index;
        /**
         * VIEW-NOKEEPER: 1 when he keeps goal now (his side's keeper slot), 0 when not, -1 unknown (a pose built
         * without a world: slot 0 keeps goal, as before). See {@link #keeps()}.
         */
        public int keeper = -1;
        /** Interpolated position, metres. */
        public double x, y, z;
        /** Velocity, m/s (ground plane; the ball's {@code vz} too). */
        public double vx, vy, vz;
        /** Facing, rad (0 = +x, counter-clockwise), when {@link #hasFacing}; otherwise from motion or the ball. */
        public double facing;
        public boolean hasFacing;
        /** A scene sets the facing (pre-match line-up): it wins over the running direction and the ball. */
        public boolean facingLocked;
        /** On the ground after a knock-down. */
        public boolean down;
        /** Injury state (0 none, 1 knock, 2 passenger, 3 off: {@code InjuryComponent}). */
        public int injury;
        /** Putting his shoulder into a charge. */
        public boolean charge;
        /** Celebrating a goal (a view-side moment, never the simulation). */
        public boolean celebrate;
        /** The scorer's arms are up (ANIM-05), and a team-mate shakes his hand: view moments, replayed from flags. */
        public boolean arms, handshake;
        /** F-20: the short action pose being played (or NONE), its age in s, and the keeper's dive heading (NaN = none). */
        public PoseCues.Cue cue = PoseCues.Cue.NONE;
        public double cueAge;
        public double cueHeading = Double.NaN;
        /** A kick is armed with the ball at his feet (wind-up), and he is stumbling (not yet down). */
        public boolean windup, stumble;
        /** VIEW-DIVE: the keeper is in the air of a dive / on the ground after it (the sim's dive state, read only). */
        public boolean diving, dived;
        /** D-02: anticipation frame from an armed intent or the ball's flight (view-side). */
        public PoseCues.Anticipation anticipation = PoseCues.Anticipation.NONE;
        /** ANIM-01: his side just conceded (view moment); the keeper is holding the ball in his hands. */
        public boolean dejected, holding;
        /** ANIM-09: worn out (the sim's match reserve, read only), and bare-headed after a gust took his cap (view state). */
        public boolean tired, bare;
        /** ANIM-09: play is stopped (a restart awaits): a tired man bends over his knees then, not while play runs. */
        public boolean stopped;
        /** ANIM-09: the air over the ground, m/s (the ball's wind, read only); NaN when unknown. */
        public double windX = Double.NaN, windY = Double.NaN;
        /** The ball's position is known ({@link #ballX} ...): a pose without it never has the ball at his feet. */
        public boolean ballKnown;
        /** Ball: spin about the vertical, rad/s; water share 0..1. */
        public double spin, saturation;
        /** Where the ball is (idle actors face it). */
        public double ballX, ballY, ballZ;
        /** Perspective scale at the actor's depth, art px/m, and the screen magnification. */
        public double pixelsPerMetre;
        public int magnification = 1;
        /** The view's halfway scale ({@link ViewCamera#pixelsPerMetre()}): default 10 px/m or the wide 5 px/m. */
        public double viewPixelsPerMetre = ViewCamera.PIXELS_PER_METRE;

        public double speed() {
            return Math.sqrt(vx * vx + vy * vy);
        }

        /** VIEW-NOKEEPER: whether this player keeps goal (keeper poses, cap); never an official. */
        public boolean keeps() {
            return role != SpawnRole.OFFICIAL && (keeper < 0 ? index == 0 : keeper == 1);
        }

        public Pose clear() {
            key = 0;
            role = null;
            index = 0;
            keeper = -1;
            x = y = z = vx = vy = vz = facing = spin = saturation = ballX = ballY = ballZ = 0;
            hasFacing = facingLocked = down = charge = celebrate = arms = handshake = windup = stumble = dejected = holding = ballKnown = tired = bare = stopped = false;
            windX = windY = Double.NaN;
            cue = PoseCues.Cue.NONE;
            anticipation = PoseCues.Anticipation.NONE;
            cueAge = 0;
            cueHeading = Double.NaN;
            injury = 0;
            pixelsPerMetre = ViewCamera.PIXELS_PER_METRE;
            magnification = 1;
            viewPixelsPerMetre = ViewCamera.PIXELS_PER_METRE;
            return this;
        }
    }

    /** SPR-01: who stands where, so a man's look follows his player id and age (null roster: the look follows team and slot). */
    interface Roster {
        /** A stable number for the man (his player id), or 0 when unknown. */
        long id(int team, int slot);

        /** His age in years, or 0 when unknown. */
        int age(int team, int slot);
    }

    /** A chosen picture: the sprite, its texel size in screen pixels and an optional overlay (mud) with its alpha. */
    final class Frame {
        public Sprite sprite;
        /** Screen pixels per texel ({@link SpriteScale#size}: continuous in depth, may be fractional). */
        public float texel = 1;
        public Sprite overlay;
        public float overlayAlpha;
        /**
         * SPR-01: the man's own head details, drawn over the body in this order, each a grey mask tinted by its colour
         * (0xRRGGBB); null when he has none. {@link #widthScale} stretches the whole figure across (his build); the
         * height is already in {@link #texel}.
         */
        public Sprite hair, facial, cap;
        /** ANIM-09: the man owns a cap (drawn, or blown off: {@link #cap} is null while he is bare-headed). */
        public boolean capped;
        /** ANIM-09: wind sway of the hair and the cap, art pixels sideways (+ = screen right). */
        public float hairDx, capDx;
        public int hairRgb, capRgb;
        public float widthScale = 1;
        /** The packed {@link ManLook} (tests, debug), 0 for officials. */
        public int look;
        /** What was chosen (tests, debug): animation name, direction 0..7, frame. */
        public String animation;
        public int direction;
        public int frame;
        /** ANIM-08: view-only lift of the drawn man above his feet spot (a jump's hop), m; the shadow stays down. */
        public float lift;

        /** Copies every field of {@code o} into this frame (FUT-03 C-01: the chooser reuses its one frame). */
        public Frame copyFrom(Frame o) {
            sprite = o.sprite;
            texel = o.texel;
            overlay = o.overlay;
            overlayAlpha = o.overlayAlpha;
            hair = o.hair;
            facial = o.facial;
            cap = o.cap;
            capped = o.capped;
            hairDx = o.hairDx;
            capDx = o.capDx;
            hairRgb = o.hairRgb;
            capRgb = o.capRgb;
            widthScale = o.widthScale;
            look = o.look;
            animation = o.animation;
            direction = o.direction;
            frame = o.frame;
            lift = o.lift;
            return this;
        }
    }
}

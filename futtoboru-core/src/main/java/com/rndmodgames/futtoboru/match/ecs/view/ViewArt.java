package com.rndmodgames.futtoboru.match.ecs.view;

import java.nio.ByteBuffer;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Pixmap.Format;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/**
 * The match viewer's art on one {@link RuntimeAtlas} page: the generated pitch (P1/A1/SL1), the skyline strip (K1),
 * the white piece every flat shape tints, a soft ellipse for shadows, the ball in a few sizes (BA2), and whatever the
 * {@link ActorSprites} pack. Built once, on the render thread, the first time a pass draws with a batch
 * ({@link #load()}); headless runs never build it. Every entry point passes {@link ArtGuard#check(String)}.
 */
public final class ViewArt implements Disposable {

    /** Ball sprite diameters, art pixels (index = diameter - {@link #BALL_MIN}). */
    public static final int BALL_MIN = 2;
    public static final int BALL_MAX = 8;
    public static final int ELLIPSE_W = 16;
    public static final int ELLIPSE_H = 8;
    /** C-13: size of the pre-baked vignette piece, stretched over the view. */
    public static final int VIGNETTE_W = 64;
    public static final int VIGNETTE_H = 40;

    private final PitchGeometry pitch;
    private final PitchArt.Style style;
    private final long groundSeed;
    private final ActorSprites sprites;

    private RuntimeAtlas atlas;
    private PitchArt pitchArt;
    private SkylineArt skylineArt;
    private TextureRegion white;
    private TextureRegion pitchRegion;
    private TextureRegion skylineRegion;
    private TextureRegion ellipse;
    private TextureRegion vignette;
    private final TextureRegion[] looks = new TextureRegion[VfxCatalog.Look.values().length];
    private final TextureRegion[] balls = new TextureRegion[BALL_MAX - BALL_MIN + 1];
    private final TextureRegion[] whiteBalls = new TextureRegion[BALL_MAX - BALL_MIN + 1];

    public ViewArt(PitchGeometry pitch, PitchArt.Style style, long groundSeed, ActorSprites sprites) {
        if (pitch == null || style == null || sprites == null) {
            throw new IllegalArgumentException("pitch, style and sprites are required");
        }
        this.pitch = pitch;
        this.style = style;
        this.groundSeed = groundSeed;
        this.sprites = sprites;
    }

    /** VIEW-DRAWCALLS: one big page keeps the actors' sheets together (few draw calls); 2048 where 4096 is not supported. */
    static final int WIDE_PAGE = 4096;

    /** The atlas page size for a GPU texture limit; a limit of 0 or less (unknown, no GL context) keeps the wide page. */
    static int atlasPage(int maxTextureSize) {
        return maxTextureSize > 0 && maxTextureSize < WIDE_PAGE ? RuntimeAtlas.PAGE : WIDE_PAGE;
    }

    private static int glMaxTextureSize() {
        try {
            if (com.badlogic.gdx.Gdx.gl == null) {
                return 0;
            }
            java.nio.IntBuffer size = com.badlogic.gdx.utils.BufferUtils.newIntBuffer(16);
            com.badlogic.gdx.Gdx.gl.glGetIntegerv(com.badlogic.gdx.graphics.GL20.GL_MAX_TEXTURE_SIZE, size);
            return size.get(0);
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            return 0;
        }
    }

    /** Generates and uploads everything (once; later calls are free). */
    public void load() {
        ArtGuard.check("match viewer art");
        if (atlas != null) {
            return;
        }
        int page = atlasPage(glMaxTextureSize());
        com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH, "ViewArt",
                "match atlas page " + page + "x" + page);
        atlas = new RuntimeAtlas(com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest, page, page);
        white = atlas.white();
        pitchArt = new PitchArt(pitch, style);
        pitchRegion = upload(pitchArt.rgb, pitchArt.width, pitchArt.height);
        skylineArt = new SkylineArt(groundSeed);
        skylineRegion = upload(skylineArt.rgb, skylineArt.width, skylineArt.height);
        ellipse = upload(ellipsePixels(ELLIPSE_W, ELLIPSE_H), ELLIPSE_W, ELLIPSE_H, true);
        vignette = upload(vignettePixels(VIGNETTE_W, VIGNETTE_H), VIGNETTE_W, VIGNETTE_H, true);
        for (int d = BALL_MIN; d <= BALL_MAX; d++) {
            balls[d - BALL_MIN] = upload(ballPixels(d), d, d, true);
            whiteBalls[d - BALL_MIN] = upload(whiteBallPixels(d), d, d, true); // VIEW-65
        }
        int[] size = new int[2];
        for (VfxCatalog.Look look : VfxCatalog.Look.values()) {
            int[] px = lookPixels(look, size);
            if (px != null) {
                looks[look.ordinal()] = upload(px, size[0], size[1], true);
            }
        }
        sprites.load(atlas);
    }

    public boolean loaded() {
        return atlas != null;
    }

    private TextureRegion upload(int[] rgb, int w, int h) {
        return upload(rgb, w, h, false);
    }

    /** {@code withAlpha}: values are 0xAARRGGBB (alpha 0 = transparent); otherwise opaque 0xRRGGBB. */
    private TextureRegion upload(int[] pixels, int w, int h, boolean withAlpha) {
        Pixmap pixmap = new Pixmap(w, h, Format.RGBA8888);
        try {
            ByteBuffer buffer = pixmap.getPixels();
            buffer.clear();
            for (int i = 0; i < w * h; i++) {
                int c = pixels[i];
                buffer.put((byte) (c >> 16));
                buffer.put((byte) (c >> 8));
                buffer.put((byte) c);
                buffer.put(withAlpha ? (byte) (c >>> 24) : (byte) 0xFF);
            }
            buffer.flip();
            TextureRegion region = atlas.add(pixmap);
            if (region == null) {
                throw new IllegalStateException("art piece " + w + "x" + h + " is bigger than an atlas page");
            }
            return region;
        } finally {
            pixmap.dispose();
        }
    }

    /** A white ellipse, opaque inside (0xAARRGGBB). */
    static int[] ellipsePixels(int w, int h) {
        int[] px = new int[w * h];
        double rx = w / 2.0;
        double ry = h / 2.0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = (x + 0.5 - rx) / rx;
                double dy = (y + 0.5 - ry) / ry;
                px[y * w + x] = dx * dx + dy * dy <= 1 ? 0xFFFFFFFF : 0;
            }
        }
        return px;
    }

    /** C-13: a black radial piece, clear in the middle and opaque at the corners (0xAARRGGBB; tinted by its alpha). */
    static int[] vignettePixels(int w, int h) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = (x + 0.5 - w / 2.0) / (w / 2.0);
                double dy = (y + 0.5 - h / 2.0) / (h / 2.0);
                double d = Math.sqrt(dx * dx + dy * dy) / Math.sqrt(2);
                double t = Math.max(0, Math.min(1, (d - 0.4) / 0.6));
                double a = t * t * (3 - 2 * t);
                px[y * w + x] = (int) Math.round(a * 255) << 24;
            }
        }
        return px;
    }

    /** BA2 ball: a leather circle lit from the top left with a cream lace (0xAARRGGBB). */
    static int[] ballPixels(int d) {
        int[] px = new int[d * d];
        double r = d / 2.0;
        int dark = ArtMath.mix(ArtMath.mul(ArtMath.LEATHER, 0.64), 0x262A50, 0.2);
        int light = ArtMath.mix(ArtMath.LEATHER, 0xFFF6DE, 0.24);
        for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
                double dx = x + 0.5 - r;
                double dy = y + 0.5 - r;
                boolean corner = d >= 3 && (x == 0 || x == d - 1) && (y == 0 || y == d - 1);
                if (corner || dx * dx + dy * dy > r * r + r * 0.3) {
                    continue; // FIX-VIEW-BALL-LINES: the corners stay clear, so a 3 or 4 px ball is not a square
                }
                double l = -(dx + dy) / (r * 1.6);
                int c = l > 0.35 ? light : (l > -0.3 ? ArtMath.LEATHER : dark);
                px[y * d + x] = 0xFF000000 | c;
            }
        }
        if (d >= 4) {
            int cx = d / 2;
            px[(d / 2 - 1) * d + cx] = 0xFF000000 | ArtMath.CREAM;
        }
        return px;
    }

    /** C-06: the white particle looks (0xAARRGGBB), tinted by the emitter: soft dot, flake, scrap, spark. */
    static int[] lookPixels(VfxCatalog.Look look, int[] size) {
        int w;
        int h;
        switch (look) {
            case DOT -> {
                w = 8;
                h = 8;
            }
            case FLAKE -> {
                w = 5;
                h = 5;
            }
            case SCRAP -> {
                w = 4;
                h = 2;
            }
            case SPARK -> {
                w = 6;
                h = 2;
            }
            default -> {
                return null; // SQUARE is the white piece
            }
        }
        size[0] = w;
        size[1] = h;
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = (x + 0.5 - w / 2.0) / (w / 2.0);
                double dy = (y + 0.5 - h / 2.0) / (h / 2.0);
                double a;
                switch (look) {
                    case DOT -> a = Math.max(0, 1 - Math.sqrt(dx * dx + dy * dy));
                    case FLAKE -> a = Math.abs(dx) + Math.abs(dy) <= 1.0 ? 1 : 0;
                    case SPARK -> a = Math.max(0, 1 - Math.abs(dx) * 0.9) * 0.9;
                    default -> a = 1;
                }
                px[y * w + x] = ((int) Math.round(Math.min(1, a) * 255) << 24) | 0xFFFFFF;
            }
        }
        return px;
    }

    /** The vignette piece (C-13); after {@link #load()}. */
    public TextureRegion vignette() {
        return vignette;
    }

    /** The atlas piece of a particle look (the white square for {@code SQUARE}); after {@link #load()}. */
    public TextureRegion look(VfxCatalog.Look look) {
        TextureRegion r = looks[look.ordinal()];
        return r != null ? r : white;
    }

    // ---- pieces --------------------------------------------------------------------------------------------------

    public RuntimeAtlas atlas() {
        return atlas;
    }

    public TextureRegion white() {
        return white;
    }

    public PitchArt pitchArt() {
        return pitchArt;
    }

    public TextureRegion pitch() {
        return pitchRegion;
    }

    public SkylineArt skylineArt() {
        return skylineArt;
    }

    public TextureRegion skyline() {
        return skylineRegion;
    }

    public TextureRegion ellipse() {
        return ellipse;
    }

    /** The ball sprite nearest to a diameter in art pixels. */
    public TextureRegion ball(double diameter) {
        int d = (int) Math.round(diameter);
        d = d < BALL_MIN ? BALL_MIN : (d > BALL_MAX ? BALL_MAX : d);
        return balls[d - BALL_MIN];
    }

    /** VIEW-65: the white ball of the era rule {@code ball.white}, nearest to a diameter in art pixels. */
    public TextureRegion whiteBall(double diameter) {
        int d = (int) Math.round(diameter);
        d = d < BALL_MIN ? BALL_MIN : (d > BALL_MAX ? BALL_MAX : d);
        return whiteBalls[d - BALL_MIN];
    }

    /** VIEW-65: the ball painted white (shaded like the leather one, with its dark panel dot). */
    static int[] whiteBallPixels(int d) {
        int[] px = ballPixels(d);
        int dark = ArtMath.mix(ArtMath.WHITE, 0x262A50, 0.35);
        int light = 0xF8F6EE;
        for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
                int c = px[y * d + x];
                if (c == 0) {
                    continue;
                }
                int rgb = c & 0xFFFFFF;
                int out = rgb == ArtMath.CREAM ? ArtMath.INK
                        : rgb == ArtMath.LEATHER ? ArtMath.WHITE
                        : rgb == (ArtMath.mix(ArtMath.LEATHER, 0xFFF6DE, 0.24)) ? light : dark;
                px[y * d + x] = 0xFF000000 | out;
            }
        }
        return px;
    }

    public ActorSprites sprites() {
        return sprites;
    }

    @Override
    public void dispose() {
        if (atlas != null) {
            atlas.dispose();
            atlas = null;
        }
    }
}

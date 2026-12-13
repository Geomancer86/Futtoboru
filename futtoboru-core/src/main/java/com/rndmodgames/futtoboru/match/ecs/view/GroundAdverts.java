package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * VIEW-ADVERTS: the painted advertisements of a ground. The brands are all made up (the repo is public: never a real
 * company name or logo) and listed in {@link #PATH} with an era window, a product, colours, a style (painted before the
 * 1930s, bright enamel after) and the places they may hang (stand roof, fascia, hoarding). Which brand hangs in which
 * place is a pure hash of the ground and the season ({@link #seed}), so a ground keeps its signs through a season and
 * changes some of them in the next. The era table ({@code adverts} row of {@code era/atmosphere.json}) says whether a
 * match day has any and how many places are filled; 1888 has none. No JDK random; the match never reads any of it (D17).
 * All sizes are placeholder (D30).
 */
public final class GroundAdverts {

    public static final String PATH = "gfx/adverts.json";
    public static final String EFFECT = "adverts";
    public static final int SCHEMA_VERSION = 1;

    /** Where a sign hangs. */
    public enum Site {
        /** A lettered board standing on the ridge of a covered stand. */
        ROOF,
        /** A band under the eave of a covered stand or pavilion. */
        FASCIA,
        /** A big board on a terrace back, a stand back or an end wall. */
        HOARDING
    }

    /** Hand-painted (muted, shadowed letters) or enamel (bright, a trim border and a gloss line). */
    public enum Style {
        PAINTED, ENAMEL
    }

    /** One made-up brand. {@code to} is the last year (inclusive), 0 = open. */
    public record Brand(String id, String name, String product, int from, int to, int bg, int fg, int trim, Style style,
            Set<Site> sites, List<String> slogans) {

        /** True when the brand hangs through the whole season that starts in July of {@code seasonYear}. */
        boolean fitsSeason(int seasonYear) {
            return from <= seasonYear && (to == 0 || to >= seasonYear + 1);
        }

        /** True when the brand's window covers the calendar year {@code year}. */
        public boolean coversYear(int year) {
            return from <= year && (to == 0 || to >= year);
        }
    }

    /** A sign to draw: the brand and the slogan chosen for this place. */
    public record Sign(Brand brand, String slogan, Site site) {
    }

    private static final GroundAdverts NONE = new GroundAdverts(List.of(), 0);
    private static volatile GroundAdverts shared;

    private final List<Brand> brands;
    private final int firstYear;

    private GroundAdverts(List<Brand> brands, int firstYear) {
        this.brands = Collections.unmodifiableList(brands);
        this.firstYear = firstYear;
    }

    public List<Brand> brands() {
        return brands;
    }

    /** The first year any brand may hang (no adverts before it). */
    public int firstYear() {
        return firstYear;
    }

    /** The shipped file, loaded once; empty (no signs) when it cannot be read. */
    public static GroundAdverts shared() {
        GroundAdverts g = shared;
        if (g == null) {
            synchronized (GroundAdverts.class) {
                g = shared;
                if (g == null) {
                    try {
                        g = load();
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundAdverts", "cannot load " + PATH + ": " + broken.getMessage());
                        g = NONE;
                    }
                    shared = g;
                }
            }
        }
        return g;
    }

    public static GroundAdverts load() {
        try (InputStream in = GroundAdverts.class.getClassLoader().getResourceAsStream(PATH)) {
            if (in == null) {
                throw new IllegalStateException(PATH + " is missing from the classpath");
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + PATH, e);
        }
    }

    /** @throws IllegalArgumentException a file that fails the checks of {@code tools/data/validate.py} */
    public static GroundAdverts parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + SCHEMA_VERSION);
        }
        int first = root.getInt("firstYear", 0);
        if (first <= 0) {
            throw new IllegalArgumentException(PATH + ": firstYear is missing");
        }
        JsonValue products = root.get("products");
        JsonValue list = root.get("brands");
        if (products == null || list == null) {
            throw new IllegalArgumentException(PATH + ": products and brands are required");
        }
        List<Brand> out = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (JsonValue j = list.child; j != null; j = j.next) {
            String id = j.getString("id", "");
            if (id.isEmpty() || !ids.add(id)) {
                throw new IllegalArgumentException(PATH + ": a brand without an id, or a duplicate: " + id);
            }
            int from = j.getInt("from", 0);
            JsonValue toV = j.get("to");
            int to = toV == null || toV.isNull() ? 0 : toV.asInt();
            String product = j.getString("product", "");
            JsonValue prod = products.get(product);
            if (prod == null) {
                throw new IllegalArgumentException(PATH + ": " + id + ": unknown product " + product);
            }
            int pFrom = prod.getInt("from", 0);
            JsonValue pTo = prod.get("to");
            if (from < first || from < pFrom || (to != 0 && to < from)
                    || (pTo != null && !pTo.isNull() && (to == 0 || to > pTo.asInt()))) {
                throw new IllegalArgumentException(PATH + ": " + id + ": outside its era window");
            }
            Style style = Style.valueOf(j.getString("style", "").toUpperCase(java.util.Locale.ROOT));
            Set<Site> sites = EnumSet.noneOf(Site.class);
            for (JsonValue s = j.get("sites").child; s != null; s = s.next) {
                sites.add(Site.valueOf(s.asString().toUpperCase(java.util.Locale.ROOT)));
            }
            List<String> slogans = new ArrayList<>();
            for (JsonValue s = j.get("slogans").child; s != null; s = s.next) {
                slogans.add(s.asString());
            }
            if (sites.isEmpty() || slogans.isEmpty()) {
                throw new IllegalArgumentException(PATH + ": " + id + ": sites and slogans are required");
            }
            out.add(new Brand(id, j.getString("name"), product, from, to, rgb(j, "bg"), rgb(j, "fg"), rgb(j, "trim"), style,
                    sites, slogans));
        }
        return new GroundAdverts(out, first);
    }

    private static int rgb(JsonValue j, String key) {
        return Integer.parseInt(j.getString(key), 16);
    }

    // ---- choosing -----------------------------------------------------------------------------------------------

    /** The season a day belongs to, named by the year it starts in (July to June; the calendar year on a calendar-year career, D80). */
    public static int season(LocalDate day) {
        return com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.yearOf(day, java.time.Month.JULY);
    }

    /** The seed of one ground's signs in one season: the ground key and the season, mixed. */
    public static long seed(long groundKey, int season) {
        return VfxEvents.mix(groundKey * 0x9E3779B97F4A7C15L + season * 0xBF58476D1CE4E5B9L + SALT);
    }

    private static final long SALT = 0x4144_5645L;

    /** Brands that may hang at {@code site} through the whole season {@code season} (never an anachronism). */
    public List<Brand> pool(int season, Site site) {
        List<Brand> out = new ArrayList<>();
        if (season + 1 < firstYear) {
            return out;
        }
        for (Brand b : brands) {
            if (b.fitsSeason(season) && b.sites().contains(site)) {
                out.add(b);
            }
        }
        return out;
    }

    /**
     * The sign at place {@code slot} of {@code site} on a ground in a season, or null when the place stays bare.
     * {@code fill} is the era's share of places that are filled (0..1). Same inputs, same sign, always.
     */
    public Sign pick(long groundKey, int season, Site site, int slot, double fill) {
        List<Brand> pool = pool(season, site);
        if (pool.isEmpty() || fill <= 0) {
            return null;
        }
        long h = VfxEvents.mix(seed(groundKey, season) + site.ordinal() * 0x632BE59BD9B4E019L + slot * 0x9E3779B1L);
        if (unit(h) >= fill) {
            return null;
        }
        long h2 = VfxEvents.mix(h + 1);
        Brand b = pool.get((int) Math.floorMod(h2, (long) pool.size()));
        // a neighbour never repeats its brand while the pool has another
        if (slot > 0 && pool.size() > 1) {
            Sign prev = pickRaw(pool, groundKey, season, site, slot - 1, fill);
            if (prev != null && prev.brand() == b) {
                b = pool.get((pool.indexOf(b) + 1) % pool.size());
            }
        }
        long h3 = VfxEvents.mix(h + 2);
        String slogan = b.slogans().get((int) Math.floorMod(h3, (long) b.slogans().size()));
        return new Sign(b, slogan, site);
    }

    private Sign pickRaw(List<Brand> pool, long groundKey, int season, Site site, int slot, double fill) {
        long h = VfxEvents.mix(seed(groundKey, season) + site.ordinal() * 0x632BE59BD9B4E019L + slot * 0x9E3779B1L);
        if (unit(h) >= fill) {
            return null;
        }
        Brand b = pool.get((int) Math.floorMod(VfxEvents.mix(h + 1), (long) pool.size()));
        return new Sign(b, "", site);
    }

    private static double unit(long h) {
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    /**
     * A flat sign facing the camera across {@code x0..x1} at ground line {@code y}, from height {@code z0} to {@code z1}.
     * The name is drawn in the biggest whole pixel size that fits, centred; a hoarding with room also carries its
     * slogan one size smaller. Painted signs get a shadowed letter and a dark foot line; enamel signs a trim border
     * and a gloss line. Returns true when it was drawn.
     */
    static boolean panel(Batch batch, TextureRegion white, ViewCamera cam, Sign sign, double x0, double x1, double y,
            double z0, double z1) {
        double l = cam.screenX(x0, y);
        double r = cam.screenX(x1, y);
        double b = cam.screenY(y, z0);
        double t = cam.screenY(y, z1);
        if (r < 0 || l > cam.orthoWidth() || r - l < 1) {
            return false;
        }
        int w = (int) Math.round(r - l);
        int h = Math.max(1, (int) Math.round(t - b));
        float fx = (float) Math.round(l);
        float fy = (float) Math.round(b);
        Brand br = sign.brand();
        ViewColors.set(batch, br.bg(), 1f);
        batch.draw(white, fx, fy, w, h);
        if (br.style() == Style.ENAMEL) {
            ViewColors.set(batch, br.trim(), 1f);
            batch.draw(white, fx, fy, w, 1);
            batch.draw(white, fx, fy + h - 1, w, 1);
            if (h >= 6) {
                batch.draw(white, fx, fy + 1, 1, h - 2);
                batch.draw(white, fx + w - 1, fy + 1, 1, h - 2);
            }
            ViewColors.set(batch, 0xFFFFFF, 0.35f);
            if (h >= 4) {
                batch.draw(white, fx + 1, fy + h - 2, Math.max(0, w - 2), 1);
            }
        } else {
            ViewColors.set(batch, br.trim(), 1f);
            batch.draw(white, fx, fy, w, 1);
        }
        int k = fitScale(PixelFont.width(br.name()), w, h);
        if (k > 0) {
            int lineH = PixelFont.GLYPH_H * k;
            boolean second = h >= lineH + PixelFont.GLYPH_H + 4 && PixelFont.width(sign.slogan()) + 2 <= w
                    && sign.site() == Site.HOARDING;
            int total = second ? lineH + 2 + PixelFont.GLYPH_H : lineH;
            int ty = (int) fy + (h - total) / 2 + (second ? PixelFont.GLYPH_H + 2 : 0);
            text(batch, white, br, br.name(), fx + (w - PixelFont.width(br.name()) * k) / 2f, ty, k);
            if (second) {
                text(batch, white, br, sign.slogan(), fx + (w - PixelFont.width(sign.slogan())) / 2f,
                        (int) fy + (h - total) / 2, 1);
            }
        }
        ViewColors.white(batch);
        return true;
    }

    /** The biggest whole size at which a text {@code textW} art pixels wide fits a {@code w} x {@code h} panel, 0 = none. */
    static int fitScale(int textW, int w, int h) {
        int byW = (w - 2) / Math.max(1, textW);
        int byH = (h - 2) / PixelFont.GLYPH_H;
        return Math.max(0, Math.min(3, Math.min(byW, byH)));
    }

    private static void text(Batch batch, TextureRegion white, Brand br, String text, float x, float y, int k) {
        if (br.style() == Style.PAINTED) {
            ViewColors.set(batch, 0x000000, 0.45f);
            glyphs(batch, white, text, x + k, y - 1, k);
        }
        ViewColors.set(batch, br.fg(), 1f);
        glyphs(batch, white, text, x, y, k);
    }

    private static void glyphs(Batch batch, TextureRegion white, String text, float x, float y, int k) {
        if (k == 1) {
            PixelFont.draw(batch, white, text, x, y);
            return;
        }
        String s = PixelFont.normalise(text);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            for (int row = 0; row < PixelFont.GLYPH_H; row++) {
                for (int col = 0; col < PixelFont.GLYPH_W; col++) {
                    if (PixelFont.pixel(c, col, row)) {
                        batch.draw(white, x + (i * PixelFont.ADVANCE + col) * k,
                                y + (PixelFont.GLYPH_H - 1 - row) * k, k, k);
                    }
                }
            }
        }
    }

    /**
     * A sign on an end wall at x {@code x}, along {@code y0..y1}, from height z0 to z1: seen edge-on, so it is a plain
     * colour board with a trim line, no lettering.
     */
    static boolean endBoard(Batch batch, TextureRegion white, ViewCamera cam, Sign sign, double x, double y0, double y1,
            double z0, double z1) {
        Brand br = sign.brand();
        boolean drawn = false;
        for (double y = y1; y > y0; y -= 1.0) {
            double ya = Math.max(y0, y - 1.0);
            double l = Math.min(cam.screenX(x, ya), cam.screenX(x, y));
            double r = Math.max(cam.screenX(x, ya), cam.screenX(x, y));
            if (r < 0 || l > cam.orthoWidth()) {
                continue;
            }
            double b = cam.screenY(ya, z0);
            double t = cam.screenY(y, z1);
            ViewColors.set(batch, br.bg(), 1f);
            batch.draw(white, (float) l, (float) b, (float) Math.max(1, r - l), (float) Math.max(1, t - b));
            ViewColors.set(batch, br.trim(), 1f);
            batch.draw(white, (float) l, (float) b, (float) Math.max(1, r - l), 1f);
            drawn = true;
        }
        ViewColors.white(batch);
        return drawn;
    }
}

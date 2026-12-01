package com.rndmodgames.futtoboru.ui.shell;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.Log;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/screens/tables/UiTheme.java (U-20a)
/**
 * U-20a: the tokens of one front-end theme, read from {@code ui/themes/<id>.json}. {@link ShellSkin} draws every
 * widget of the front end from these (one engine, the themes are data).
 *
 * <ul>
 * <li>frame: {@code FLAT} (hairline borders and the accent, drawn in code) or {@code STOCK} (the VisUI/tixel skin as
 * it is: the classic look).</li>
 * <li>palette: background and its edge (the backdrop), glow (a soft light on it) and its alpha, panel and its alpha,
 * border and its alpha, text, dim text, accent, text on the accent, danger. Colours are {@code #rrggbb}.</li>
 * <li>fonts: body and heading files (a .ttf under resources, or {@code default} for the bitmap font of the skin) and
 * the sizes in pixels at 1x: body, small, heading, title, display (the wordmark).</li>
 * <li>radius, border width, shadow in pixels; scrim (the dim behind a dialog); motion fast/normal in seconds.</li>
 * </ul>
 *
 * <p>Strict like {@code ui/UiTheme}: unknown or missing fields, bad colours and wrong types throw
 * {@link IllegalArgumentException}. Parsing needs no GL context.
 */
public final class ShellTheme {

    /** how panels and widgets are drawn */
    public enum Frame {
        FLAT, STOCK
    }

    public static final String DIR = "ui/themes/";

    /** the bitmap font of the VisUI skin */
    public static final String DEFAULT_FONT = "default";

    /** the shipped themes, in the order Settings offers them */
    public static final List<String> IDS = List.of("pavilion", "broadsheet", "ledger", "classic");

    /** U-20: the default front-end theme (the producer has not picked one yet: change it here only) */
    public static final String DEFAULT_ID = "pavilion";

    /** the classic theme: the stock skin, the safety net when a theme file cannot be read */
    public static final String CLASSIC_ID = "classic";

    private static final Set<String> TOP = Set.of("id", "frame", "palette", "fonts", "radius", "border", "shadow",
            "scrim", "motion");
    private static final Set<String> PALETTE = Set.of("background", "backgroundEdge", "glow", "glowAlpha", "panel",
            "panelAlpha", "border", "borderAlpha", "text", "textDim", "accent", "onAccent", "danger");
    private static final Set<String> FONTS = Set.of("body", "bodySize", "smallSize", "heading", "headingSize",
            "titleSize", "displaySize");
    private static final Set<String> MOTION = Set.of("fast", "normal");

    private static final Map<String, ShellTheme> LOADED = new HashMap<>();

    public final String id;
    public final Frame frame;

    public final Color background;
    public final Color backgroundEdge;
    public final Color glow;
    public final Color panel;
    public final float panelAlpha;
    public final Color border;
    public final float borderAlpha;
    public final Color text;
    public final Color textDim;
    public final Color accent;
    public final Color onAccent;
    public final Color danger;

    public final String bodyFont;
    public final int bodySize;
    public final int smallSize;
    public final String headingFont;
    public final int headingSize;
    public final int titleSize;
    public final int displaySize;

    public final float radius;
    public final float borderWidth;
    public final float shadow;
    public final float scrim;
    public final float motionFast;
    public final float motionNormal;

    private ShellTheme(JsonValue root) {
        checkFields(root, TOP, "root");
        id = string(root, "id");
        try {
            frame = Frame.valueOf(string(root, "frame"));
        } catch (IllegalArgumentException e) {
            throw fail("frame must be FLAT or STOCK, got " + root.get("frame"));
        }

        JsonValue palette = object(root, "palette");
        checkFields(palette, PALETTE, "palette");
        background = color(palette, "background", 1f);
        backgroundEdge = color(palette, "backgroundEdge", 1f);
        glow = color(palette, "glow", number(palette, "glowAlpha", 0f, 1f));
        panelAlpha = number(palette, "panelAlpha", 0f, 1f);
        panel = color(palette, "panel", 1f);
        borderAlpha = number(palette, "borderAlpha", 0f, 1f);
        border = color(palette, "border", 1f);
        text = color(palette, "text", 1f);
        textDim = color(palette, "textDim", 1f);
        accent = color(palette, "accent", 1f);
        onAccent = color(palette, "onAccent", 1f);
        danger = color(palette, "danger", 1f);

        JsonValue fonts = object(root, "fonts");
        checkFields(fonts, FONTS, "fonts");
        bodyFont = string(fonts, "body");
        headingFont = string(fonts, "heading");
        bodySize = size(fonts, "bodySize");
        smallSize = size(fonts, "smallSize");
        headingSize = size(fonts, "headingSize");
        titleSize = size(fonts, "titleSize");
        displaySize = size(fonts, "displaySize");

        radius = number(root, "radius", 0f, 32f);
        borderWidth = number(root, "border", 0f, 8f);
        shadow = number(root, "shadow", 0f, 32f);
        scrim = number(root, "scrim", 0f, 1f);

        JsonValue motion = object(root, "motion");
        checkFields(motion, MOTION, "motion");
        motionFast = number(motion, "fast", 0f, 2f);
        motionNormal = number(motion, "normal", 0f, 2f);
    }

    /** Parses theme JSON text; throws {@link IllegalArgumentException} on any schema error. */
    public static ShellTheme parse(String json) {
        JsonValue root;
        try {
            root = json == null ? null : new JsonReader().parse(json);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Malformed shell theme JSON: " + e.getMessage(), e);
        }
        if (root == null || !root.isObject()) {
            throw fail("top level must be a JSON object");
        }
        return new ShellTheme(root);
    }

    /** whether the theme draws its own fonts (FreeType) instead of the bitmap font of the skin */
    public boolean ownFonts() {
        return !DEFAULT_FONT.equals(bodyFont) || !DEFAULT_FONT.equals(headingFont);
    }

    public boolean isStock() {
        return frame == Frame.STOCK;
    }

    /** the theme of {@link ShellOptions#themeId()}, read once */
    public static ShellTheme current() {
        return byId(ShellOptions.themeId());
    }

    /** a theme by id, read once; classic when the file is missing or broken (logged) */
    public static synchronized ShellTheme byId(String id) {
        String key = IDS.contains(id) ? id : DEFAULT_ID;
        ShellTheme theme = LOADED.get(key);
        if (theme == null) {
            try {
                theme = parse(read(DIR + key + ".json"));
                if (!theme.id.equals(key)) {
                    throw fail("id '" + theme.id + "' must match the file name " + key);
                }
            } catch (RuntimeException broken) {
                Log.error(Log.SYSTEM_INIT, "ShellTheme", "theme " + key + " cannot be read, classic instead", broken);
                if (CLASSIC_ID.equals(key)) {
                    throw broken;
                }
                theme = byId(CLASSIC_ID);
            }
            LOADED.put(key, theme);
        }
        return theme;
    }

    /** the text of a resource: through libGDX when it runs, else from the classpath (tests) */
    static String read(String path) {
        if (Gdx.files != null) {
            FileHandle file = Gdx.files.internal(path);
            if (file.exists()) {
                return file.readString("UTF-8");
            }
        }
        try (InputStream in = ShellTheme.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw fail("missing resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalArgumentException("cannot read " + path, e);
        }
    }

    /** #rrggbb (or #rrggbbaa) as a colour; the alpha argument replaces the colour's alpha */
    public static Color hex(String value, float alpha) {
        String hex = value != null && value.startsWith("#") ? value.substring(1) : value;
        if (hex == null || !hex.matches("[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
            throw fail("'" + value + "' is not a colour #rrggbb");
        }
        Color color = Color.valueOf(hex);
        color.a = alpha;
        return color;
    }

    // ------------------------------------------------------------------ helpers

    private static void checkFields(JsonValue object, Set<String> allowed, String where) {
        Set<String> seen = new HashSet<>();
        for (JsonValue entry = object.child; entry != null; entry = entry.next) {
            if (!allowed.contains(entry.name)) {
                throw fail(where + ": unknown field '" + entry.name + "' (allowed: " + new TreeSet<>(allowed) + ")");
            }
            if (!seen.add(entry.name)) {
                throw fail(where + ": duplicate field '" + entry.name + "'");
            }
        }
        if (!seen.containsAll(allowed)) {
            Set<String> missing = new TreeSet<>(allowed);
            missing.removeAll(seen);
            throw fail(where + ": missing field(s) " + missing);
        }
    }

    private static JsonValue object(JsonValue parent, String name) {
        JsonValue value = parent.get(name);
        if (value == null || !value.isObject()) {
            throw fail(name + " must be a JSON object");
        }
        return value;
    }

    private static String string(JsonValue parent, String name) {
        JsonValue value = parent.get(name);
        if (value == null || !value.isString() || value.asString().isEmpty()) {
            throw fail(name + " must be a non-empty string, got " + value);
        }
        return value.asString();
    }

    private static Color color(JsonValue parent, String name, float alpha) {
        return hex(string(parent, name), alpha);
    }

    private static float number(JsonValue parent, String name, float min, float max) {
        JsonValue value = parent.get(name);
        if (value == null || !value.isNumber()) {
            throw fail(name + " must be a number, got " + value);
        }
        float f = value.asFloat();
        if (f < min || f > max) {
            throw fail(name + " must be between " + min + " and " + max + ", got " + f);
        }
        return f;
    }

    private static int size(JsonValue parent, String name) {
        return Math.round(number(parent, name, 6f, 200f));
    }

    private static IllegalArgumentException fail(String message) {
        return new IllegalArgumentException("Invalid shell theme: " + message);
    }
}

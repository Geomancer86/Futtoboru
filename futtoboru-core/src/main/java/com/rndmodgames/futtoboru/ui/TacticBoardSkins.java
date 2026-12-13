package com.rndmodgames.futtoboru.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.PreferencesManager;

/**
 * TB-11 (D90): the looks of the tactics board, read from {@code gamedata/core/ui/board_skins.json} (data, not Java
 * constants) plus the dated rule which skin an era uses. The colours are {@code #RRGGBB} or {@code token:<theme token>}
 * (the theme stays the fallback). The player's pick is kept in the preferences ({@link #PREF}); no pick (or an unknown
 * one) shows the skin the era names on the game day.
 */
public final class TacticBoardSkins {

    public static final String FILE = "gamedata/core/ui/board_skins.json";
    public static final String PREF = "tacticBoardSkin";
    /** the skin every era and every failure falls back to */
    public static final String FALLBACK = "pitch";

    /** a colour of a skin: a theme token, or a fixed colour */
    public record Tone(String token, Color fixed) {
        public Color color() {
            return token != null ? UiTheme.color(token) : fixed.cpy();
        }
    }

    public record Stripes(int count, Tone color, float alpha) {
    }

    public record Skin(String id, String nameKey, Tone ground, float groundScale, Tone line, float lineAlpha,
            float lineWidth, Stripes stripes, Tone discFill, Tone discRim, boolean discRounded, Tone labelPlace,
            Tone labelMan, Tone labelRole, Tone runoff, float netAlpha, boolean chalk, boolean frame, Tone plate,
            Tone plateInk, boolean glowAdditive, float shirtFade) {
    }

    private record EraRow(LocalDate from, String skin) {
    }

    private final Map<String, Skin> skins;
    private final List<EraRow> eras;

    private TacticBoardSkins(Map<String, Skin> skins, List<EraRow> eras) {
        this.skins = skins;
        this.eras = eras;
    }

    private static final class Default {
        static final TacticBoardSkins CORE = load();

        private static TacticBoardSkins load() {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl == null) {
                cl = TacticBoardSkins.class.getClassLoader();
            }
            try (InputStream in = cl.getResourceAsStream(FILE)) {
                if (in != null) {
                    return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            } catch (IOException | RuntimeException e) {
                // fall through to the built-in look
            }
            return parse(null);
        }
    }

    /** the shipped skins */
    public static TacticBoardSkins shipped() {
        return Default.CORE;
    }

    /** Parses the file text; null or no pitch skin gives a table holding the theme-token pitch only. Throws on a bad row. */
    public static TacticBoardSkins parse(String json) {
        Map<String, Skin> out = new LinkedHashMap<>();
        List<EraRow> eras = new ArrayList<>();
        if (json != null) {
            JsonValue root = new JsonReader().parse(json);
            JsonValue list = root.get("skins");
            for (JsonValue j = list == null ? null : list.child; j != null; j = j.next) {
                Skin s = readSkin(j);
                out.put(s.id(), s);
            }
            JsonValue rows = root.get("eras");
            for (JsonValue j = rows == null ? null : rows.child; j != null; j = j.next) {
                eras.add(new EraRow(LocalDate.parse(j.getString("from")), j.getString("skin")));
            }
            eras.sort((a, b) -> a.from().compareTo(b.from()));
        }
        if (!out.containsKey(FALLBACK)) {
            Skin pitch = new Skin(FALLBACK, "tb_skin_pitch", token("pitch.grass"), 0.55f, token("pitch.line"), 0.6f,
                    1f, null, null, token("pitch.line"), false, token("text.muted"), token("text.primary"),
                    token("text.secondary"), null, 0.14f, false, false, token("token.ink.dark"),
                    token("token.ink.light"), true, 0f);
            out.put(FALLBACK, pitch);
        }
        return new TacticBoardSkins(out, eras);
    }

    private static Skin readSkin(JsonValue j) {
        String id = j.getString("id");
        Stripes stripes = null;
        JsonValue st = j.get("stripes");
        if (st != null) {
            stripes = new Stripes(st.getInt("count"), tone(st.getString("color")), st.getFloat("alpha"));
        }
        return new Skin(id, j.getString("nameKey"), tone(j.getString("ground")), j.getFloat("groundScale", 1f),
                tone(j.getString("line")), j.getFloat("lineAlpha", 1f), j.getFloat("lineWidth", 1f), stripes,
                j.has("discFill") ? tone(j.getString("discFill")) : null, tone(j.getString("discRim")),
                j.getBoolean("discRounded", false), tone(j.getString("labelPlace")), tone(j.getString("labelMan")),
                tone(j.getString("labelRole")), j.has("runoff") ? tone(j.getString("runoff")) : null,
                j.getFloat("netAlpha", 0.12f), j.getBoolean("chalk", false), j.getBoolean("frame", false),
                tone(j.getString("plate", "token:token.ink.dark")), tone(j.getString("plateInk", "token:token.ink.light")),
                j.getBoolean("glowAdditive", true), j.getFloat("shirtFade", 0f));
    }

    private static Tone token(String t) {
        return new Tone(t, null);
    }

    private static Tone tone(String text) {
        if (text.startsWith("token:")) {
            return new Tone(text.substring("token:".length()), null);
        }
        int rgb = Integer.parseInt(text.startsWith("#") ? text.substring(1) : text, 16);
        return new Tone(null, new Color(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f));
    }

    /** the skins in file order */
    public List<Skin> all() {
        return List.copyOf(skins.values());
    }

    /** the skin of an id, or null */
    public Skin byId(String id) {
        return id == null ? null : skins.get(id);
    }

    /** the skin the era names on {@code day} (the latest row on or before it); the pitch without a day or a row */
    public Skin forEra(LocalDate day) {
        Skin pick = null;
        for (EraRow r : eras) {
            if (day != null && !r.from().isAfter(day) && skins.containsKey(r.skin())) {
                pick = skins.get(r.skin());
            }
        }
        return pick != null ? pick : skins.get(FALLBACK);
    }

    /** the skin to show: the player's saved pick when it exists, else the era's */
    public Skin choose(String picked, LocalDate day) {
        Skin s = byId(picked);
        return s != null ? s : forEra(day);
    }

    /** the saved pick (null: none) */
    public static String savedPick() {
        try {
            Preferences p = PreferencesManager.open();
            String v = p == null ? null : p.getString(PREF, null);
            return v == null || v.isEmpty() ? null : v;
        } catch (RuntimeException noApp) {
            return null;
        }
    }

    /** keeps the player's pick (null clears it: the era's skin again) */
    public static void savePick(String id) {
        try {
            Preferences p = PreferencesManager.open();
            if (p != null) {
                p.putString(PREF, id == null ? "" : id);
                p.flush();
            }
        } catch (RuntimeException noApp) {
            // nothing to keep it in
        }
    }
}

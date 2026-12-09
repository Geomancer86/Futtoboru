package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-09 (Tactics Core §10): the sourced period presets, {@code gamedata/core/tactics/presets.json} ("The Preston
 * passing game", "Olympic long passing and rushes"...). Each names catalogue steps (a setting left out plays its
 * default) and cites its sources. A preset goes into a club's library as a copy ({@link #addTo}); the library tactic
 * is the club's own from then on. {@code tools/data/validate.py} checks the file ({@code check_tactics_presets}).
 */
public final class TacticPresets {

    public static final String RESOURCE = "gamedata/core/tactics/presets.json";

    /** One preset: id, text keys, the catalogue shape step, setting -> step, position name -> note, sources. */
    public record Preset(String id, String nameKey, String descKey, String shape, Map<String, String> steps,
            Map<String, String> notes, List<TacticCatalogue.Source> sources) {
        public Preset {
            steps = Collections.unmodifiableMap(new TreeMap<>(steps));
            notes = Collections.unmodifiableMap(new TreeMap<>(notes));
            sources = List.copyOf(sources);
        }
    }

    private final List<Preset> presets;

    private TacticPresets(List<Preset> presets) {
        this.presets = List.copyOf(presets);
    }

    private static final class Default {
        static final TacticPresets PRESETS = load();

        private static TacticPresets load() {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl == null) {
                cl = TacticPresets.class.getClassLoader();
            }
            try (InputStream in = cl.getResourceAsStream(RESOURCE)) {
                return in == null ? new TacticPresets(List.of())
                        : parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                return new TacticPresets(List.of());
            }
        }
    }

    /** The core pack's presets (read once; none when the file is missing). */
    public static TacticPresets loadDefault() {
        return Default.PRESETS;
    }

    public List<Preset> presets() {
        return presets;
    }

    /** @return the preset with this id, or null */
    public Preset preset(String id) {
        for (Preset p : presets) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** Presets from the text of a {@code presets.json}. */
    public static TacticPresets parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/presets.json: version must be 1");
        }
        List<Preset> out = new ArrayList<>();
        JsonValue list = root.get("presets");
        for (JsonValue p = list == null ? null : list.child; p != null; p = p.next) {
            Map<String, String> steps = new TreeMap<>();
            JsonValue st = p.get("steps");
            for (JsonValue s = st == null ? null : st.child; s != null; s = s.next) {
                steps.put(s.name, s.asString());
            }
            Map<String, String> notes = new TreeMap<>();
            JsonValue nt = p.get("notes");
            for (JsonValue n = nt == null ? null : nt.child; n != null; n = n.next) {
                notes.put(n.name, n.asString());
            }
            List<TacticCatalogue.Source> sources = new ArrayList<>();
            JsonValue src = p.get("sources");
            for (JsonValue s = src == null ? null : src.child; s != null; s = s.next) {
                sources.add(new TacticCatalogue.Source(s.getString("tag", null), s.getString("ref", null)));
            }
            out.add(new Preset(p.getString("id"), p.getString("nameKey"), p.getString("descKey"),
                    p.getString("shape", null), steps, notes, sources));
        }
        return new TacticPresets(out);
    }

    /**
     * The preset as a tactic (no id yet; named in the current language): its shape, each step that is not the
     * default (the tactic stays sparse) and its notes. Names the catalogue does not know are left out.
     */
    public static Tactic toTactic(Preset preset, TacticCatalogue catalogue, LocalDateTime today) {
        Tactic t = new Tactic(null, LanguageModLoader.getValue(preset.nameKey()), null, today);
        Setting shapes = catalogue.setting(TacticCatalogue.SHAPE);
        Step shape = shapes != null ? shapes.step(preset.shape()) : null;
        if (shape != null && shape.shape() != null) {
            t.setShape(shape.shape());
        }
        for (Map.Entry<String, String> e : preset.steps().entrySet()) {
            Step step = catalogue.step(e.getKey(), e.getValue());
            if (step != null) {
                TacticSheetView.choose(t, step, catalogue);
            }
        }
        for (Map.Entry<String, String> e : preset.notes().entrySet()) {
            TacticCatalogue.PlaceNote note = catalogue.placeNote(e.getValue());
            Position pos = position(e.getKey());
            if (note != null && pos != null && note.positions().contains(pos)) {
                t.setNote(pos, note.id());
            }
        }
        return t;
    }

    /** Loads a copy of the preset into the club's library (a new id). @return the library's copy */
    public static Tactic addTo(Club club, Preset preset, TacticCatalogue catalogue, LocalDateTime today) {
        TacticLibrary.ensure(club, today);
        return TacticLibrary.add(club, toTactic(preset, catalogue, today));
    }

    private static Position position(String name) {
        for (Position p : Position.values()) {
            if (p.name().equals(name)) {
                return p;
            }
        }
        return null;
    }
}

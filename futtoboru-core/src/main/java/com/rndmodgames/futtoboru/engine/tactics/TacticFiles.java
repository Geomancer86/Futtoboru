package com.rndmodgames.futtoboru.engine.tactics;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * TAC-09 (Tactics Core §10): a tactic as a {@code *.tactic.json} file, to keep or to share between careers. The file
 * holds the name, the shape and each chosen step by its catalogue id, the place notes and the catalogue version:
 * <pre>{ "format": "futtoboru-tactic", "version": 1, "catalogue": 1, "name": "Cup tie, heavy ground",
 *   "shape": "twoThreeFive", "steps": { "passing": "longShort" }, "notes": { "RIGHT_WING": "middleEarly" } }</pre>
 * TAC66-10: a tactic with roles also writes {@code "roles": { "1": "overlap" }} (slot index -> role id of
 * {@code tactics/roles.json}); a file without it loads with no roles.
 * Files live in {@code <game folder>/tactics/} (the save folder's sibling, {@link SaveLoadSystem#getGameFolder}); the
 * desktop has no file dialog, so the sheet lists that folder.
 *
 * <p><b>Import checks</b> against the catalogue and the laws of the current season: a file naming a setting, step, note
 * or shape the catalogue does not know is <b>refused</b> (nothing is imported); a step the season's laws do not allow is
 * <b>flagged</b> and set back to the default, with a note per step ({@link Imported#defaulted}).
 */
public final class TacticFiles {

    public static final String FORMAT = "futtoboru-tactic";
    public static final int VERSION = 1;
    /** The {@code version} of {@code tactics/options.json} the files are written against. */
    public static final int CATALOGUE_VERSION = 1;
    public static final String EXTENSION = ".tactic.json";
    public static final String FOLDER = "tactics";

    /** Refusal reason keys ({0}: the unknown name). */
    public static final String REFUSE_FORMAT = "tac_file_refuse_format", REFUSE_SETTING = "tac_file_refuse_setting",
            REFUSE_STEP = "tac_file_refuse_step", REFUSE_SHAPE = "tac_file_refuse_shape",
            REFUSE_NOTE = "tac_file_refuse_note", REFUSE_CATALOGUE = "tac_file_refuse_catalogue",
            REFUSE_READ = "tac_file_refuse_read", REFUSE_ROLE = "tac_file_refuse_role";

    private TacticFiles() {
    }

    /**
     * What an import gave.
     *
     * @param tactic       the tactic read (no id), or null when refused
     * @param refusedKey   why it was refused (a {@code REFUSE_*} key), or null
     * @param refusedArg   the name the refusal is about
     * @param defaulted    the steps the season's laws deny ({@link TacticEra}, with the reason), set back to the default
     */
    public record Imported(Tactic tactic, String refusedKey, String refusedArg, List<TacticEra.Check> defaulted) {
        public boolean refused() {
            return tactic == null;
        }
    }

    /** @return the folder the tactic files go in (made on the first export) */
    public static File folder() {
        return new File(SaveLoadSystem.getGameFolder(), FOLDER);
    }

    /** @return the {@code *.tactic.json} files in {@code dir}, by name (none when the folder is missing) */
    public static List<File> list(File dir) {
        List<File> out = new ArrayList<>();
        File[] files = dir != null ? dir.listFiles() : null;
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
                    out.add(f);
                }
            }
        }
        out.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return out;
    }

    /** A file name for a tactic's name: letters, digits, dashes; "tactic" when nothing is left. */
    public static String fileNameFor(String name) {
        StringBuilder sb = new StringBuilder();
        String n = name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            } else if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '-') {
                sb.append('-');
            }
        }
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '-') {
            sb.setLength(sb.length() - 1);
        }
        return (sb.length() == 0 ? "tactic" : sb.toString()) + EXTENSION;
    }

    /** The file text of a tactic ({@code displayName}: the name written, the default name for an unnamed one). */
    public static String toJson(Tactic tactic, String displayName, TacticCatalogue catalogue) {
        JsonValue root = new JsonValue(JsonValue.ValueType.object);
        root.addChild("format", new JsonValue(FORMAT));
        root.addChild("version", new JsonValue(VERSION));
        root.addChild("catalogue", new JsonValue(CATALOGUE_VERSION));
        root.addChild("name", new JsonValue(displayName != null ? displayName : ""));
        Step shape = catalogue.shapeStep(tactic.getShape());
        root.addChild("shape", new JsonValue(shape != null ? shape.id() : tactic.getShape().name()));
        JsonValue steps = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, String> e : tactic.getSettings().entrySet()) {
            steps.addChild(e.getKey(), new JsonValue(e.getValue()));
        }
        root.addChild("steps", steps);
        JsonValue notes = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, String> e : tactic.getNotes().entrySet()) {
            notes.addChild(e.getKey(), new JsonValue(e.getValue()));
        }
        root.addChild("notes", notes);
        if (!tactic.getRoles().isEmpty()) { // TAC66-10 (D31): a tactic without roles writes the file as before
            JsonValue roles = new JsonValue(JsonValue.ValueType.object);
            for (Map.Entry<String, String> e : tactic.getRoles().entrySet()) {
                roles.addChild(e.getKey(), new JsonValue(e.getValue()));
            }
            root.addChild("roles", roles);
        }
        if (tactic.hasOffsets()) { // TACUI-AUDIT-2: the board's dragged discs travel with the file (optional)
            JsonValue offsets = new JsonValue(JsonValue.ValueType.object);
            for (Map.Entry<String, String> e : tactic.getOffsets().entrySet()) {
                offsets.addChild(e.getKey(), new JsonValue(e.getValue()));
            }
            root.addChild("offsets", offsets);
        }
        return root.prettyPrint(JsonWriter.OutputType.json, 0) + "\n";
    }

    /** Writes the tactic to {@code dir} under its name (an existing file of that name is replaced). @return the file */
    public static File export(Tactic tactic, String displayName, TacticCatalogue catalogue, File dir)
            throws IOException {
        Files.createDirectories(dir.toPath());
        File f = new File(dir, fileNameFor(displayName));
        Files.writeString(f.toPath(), toJson(tactic, displayName, catalogue), StandardCharsets.UTF_8);
        return f;
    }

    /** Reads a file and checks it ({@link #fromJson}); an unreadable file is refused. */
    public static Imported read(File file, TacticCatalogue catalogue, int season, boolean anachronism,
            LocalDateTime today) {
        try {
            return fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), catalogue, season, anachronism,
                    today);
        } catch (IOException e) {
            return refuse(REFUSE_READ, file.getName());
        }
    }

    /**
     * A tactic from file text, checked against the catalogue (unknown names: refused) and the laws of the season
     * starting in {@code season} (a step they do not allow: set back to the default and listed).
     */
    public static Imported fromJson(String text, TacticCatalogue catalogue, int season, LocalDateTime today) {
        return fromJson(text, catalogue, season, false, today);
    }

    /**
     * As {@link #fromJson(String, TacticCatalogue, int, LocalDateTime)}, the era judged by {@link TacticEra#checkStep}
     * ({@code anachronism}: the game's option that lifts the windows).
     */
    public static Imported fromJson(String text, TacticCatalogue catalogue, int season, boolean anachronism,
            LocalDateTime today) {
        JsonValue root;
        try {
            root = new JsonReader().parse(text);
        } catch (RuntimeException e) {
            return refuse(REFUSE_READ, "");
        }
        if (root == null || !root.isObject() || !FORMAT.equals(root.getString("format", null))
                || root.getInt("version", 0) != VERSION) {
            return refuse(REFUSE_FORMAT, "");
        }
        if (root.getInt("catalogue", 0) > CATALOGUE_VERSION) {
            return refuse(REFUSE_CATALOGUE, String.valueOf(root.getInt("catalogue", 0)));
        }
        String name = root.getString("name", "");
        Tactic t = new Tactic(null, name == null || name.isBlank() ? null : name.strip(), null, today);
        Setting shapes = catalogue.setting(TacticCatalogue.SHAPE);
        String shapeId = root.getString("shape", null);
        Step shape = shapeId != null && shapes != null ? shapes.step(shapeId) : null;
        if (shapeId != null && (shape == null || shape.shape() == null)) {
            return refuse(REFUSE_SHAPE, shapeId);
        }
        List<TacticEra.Check> defaulted = new ArrayList<>();
        if (shape != null) {
            TacticEra.Check c = TacticEra.checkStep(shapes, shape.id(), shape, season, anachronism);
            if (c.allowed()) {
                t.setShape(shape.shape());
            } else {
                defaulted.add(c);
            }
        }
        JsonValue steps = root.get("steps");
        for (JsonValue s = steps == null ? null : steps.child; s != null; s = s.next) {
            Setting setting = catalogue.setting(s.name);
            if (setting == null || TacticCatalogue.SHAPE.equals(s.name)) {
                return refuse(REFUSE_SETTING, s.name);
            }
            Step step = setting.step(s.asString());
            if (step == null) {
                return refuse(REFUSE_STEP, s.name + ":" + s.asString());
            }
            TacticEra.Check c = TacticEra.checkStep(setting, step.id(), step, season, anachronism);
            if (c.allowed()) {
                TacticSheetView.choose(t, step, catalogue);
            } else {
                defaulted.add(c);
            }
        }
        JsonValue notes = root.get("notes");
        for (JsonValue n = notes == null ? null : notes.child; n != null; n = n.next) {
            Position pos = position(n.name);
            TacticCatalogue.PlaceNote note = catalogue.placeNote(n.asString());
            if (pos == null || note == null || !note.positions().contains(pos)) {
                return refuse(REFUSE_NOTE, n.name + ":" + n.asString());
            }
            t.setNote(pos, note.id());
        }
        // TAC66-10 (D31): the roles per slot (optional: an older file has none). An unknown role or slot is refused;
        // a role the slot of the shape read does not take (the shape set back to the default) is left out. The
        // season's gate is the compiler's, as for a role set on the sheet.
        JsonValue roles = root.get("roles");
        RoleCatalogue catalogueRoles = roles == null ? null : RoleCatalogue.loadDefault();
        for (JsonValue r = roles == null ? null : roles.child; r != null; r = r.next) {
            int slot = slotIndex(r.name);
            RoleCatalogue.Role role = r.isString() ? catalogueRoles.role(r.asString()) : null;
            if (slot < 0 || role == null) {
                return refuse(REFUSE_ROLE, r.name + ":" + (r.isString() ? r.asString() : ""));
            }
            if (role.fits(t.getShape().slot(slot))) {
                t.setRole(slot, role.id());
            }
        }
        // TACUI-AUDIT-2: the board's offsets ("depth,lateral" in hundredths per slot; optional); a damaged entry is skipped
        JsonValue offsets = root.get("offsets");
        for (JsonValue o = offsets == null ? null : offsets.child; o != null; o = o.next) {
            int slot = slotIndex(o.name);
            String[] parts = o.isString() ? o.asString().split(",") : new String[0];
            if (slot < 0 || parts.length != 2) {
                continue;
            }
            try {
                t.setOffset(slot, Integer.parseInt(parts[0].trim()) / 100.0, Integer.parseInt(parts[1].trim()) / 100.0);
            } catch (NumberFormatException e) {
                // a damaged entry: he stands on his spot
            }
        }
        return new Imported(t, null, null, defaulted);
    }

    private static Imported refuse(String key, String arg) {
        return new Imported(null, key, arg, List.of());
    }

    /** TAC66-10: a slot index of a shape from its text ("3"), or -1. */
    private static int slotIndex(String name) {
        if (name == null || name.isEmpty() || name.length() > 2) {
            return -1;
        }
        for (int i = 0; i < name.length(); i++) {
            if (name.charAt(i) < '0' || name.charAt(i) > '9') {
                return -1;
            }
        }
        int s = Integer.parseInt(name);
        return s < com.rndmodgames.futtoboru.data.TeamShape.SLOTS ? s : -1;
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

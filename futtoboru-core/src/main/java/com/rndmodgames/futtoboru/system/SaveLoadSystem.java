package com.rndmodgames.futtoboru.system;

import java.io.ByteArrayInputStream;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Base64Coder;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.system.serializers.BigDecimalSerializer;
import com.rndmodgames.futtoboru.system.serializers.JsonDateSerializer;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Saving & Loading Game Systems
 *
 * Saves v1 (P2-5): one file per save slot, {@code <name>.json} in {@code ~/Documents/RndModGames/Futtoboru/savegames/},
 * written by {@link SaveCodec} (versioned, data by id, game objects once). The folder is made on the first save; an
 * old {@code Futtuboru} folder (the earlier spelling) is moved over once, never overwriting.
 * <p>
 * SAVE-DIET: the file holds the save's JSON text gzipped ({@link #saveBytes}); a file of plain JSON text (every save
 * written before SAVE-DIET) still loads, as reading sniffs the gzip magic ({@link #readSaveText}).
 *
 * @author Geomancer86
 */
public class SaveLoadSystem {

    private static final String USER_HOME = "user.home";
    private static final String RNDMOD_FOLDER = "Documents/RndModGames";
    private static final String GAME_FOLDER_NAME = "Futtoboru";
    /** The folder's earlier, misspelt name: its contents are moved to {@link #GAME_FOLDER_NAME} once. */
    static final String OLD_GAME_FOLDER_NAME = "Futtuboru";
    /** system property: the game folder to use instead of Documents (surefire sets it to a folder under target/) */
    public static final String GAME_FOLDER_PROPERTY = "futtoboru.gamefolder";
    private static final String MANAGERS_FOLDER = "managers";
    private static final String SAVEGAMES_FOLDER = "savegames";

    public static final String SAVE_EXTENSION = ".json";

    /** U-06 / D18: the one rotating autosave slot's file in the saves folder (player names never map to it). */
    public static final String AUTOSAVE_FILE_NAME = "autosave" + SAVE_EXTENSION;
    /** The name written into the autosave's summary; the load list shows {@link #AUTOSAVE_LABEL_KEY} instead. */
    public static final String AUTOSAVE_NAME = "Autosave";
    /** Language-file key of the autosave's label in the load list. */
    public static final String AUTOSAVE_LABEL_KEY = "autosave";
    /** SET-QOL: the autosave before the newest (the last two are kept; player names never map to it either) */
    public static final String PREVIOUS_AUTOSAVE_FILE_NAME = "autosave_2" + SAVE_EXTENSION;
    /** Language-file key of the older autosave's label in the load list. */
    public static final String PREVIOUS_AUTOSAVE_LABEL_KEY = "autosave_previous";

    private static final boolean PRODUCTION_MODE_ENCRYPT = false;

    /** Set by tests (a temporary folder); null = the player's Documents folder. */
    private static File gameFolderOverride;
    private static boolean oldFolderChecked;

    /** Tests only: where the game folder is (null restores the default). Tests never touch the real Documents. */
    public static synchronized void setGameFolder(File folder) {
        gameFolderOverride = folder;
    }

    /** @return the game folder; the first time, moves the old misspelt folder's contents into it */
    public static synchronized File getGameFolder() {
        if (gameFolderOverride != null) {
            return gameFolderOverride;
        }
        String forced = System.getProperty(GAME_FOLDER_PROPERTY); // the test run: never the player's real saves
        if (forced != null && !forced.isEmpty()) {
            return new File(forced);
        }
        File parent = new File(System.getProperty(USER_HOME), RNDMOD_FOLDER);
        File folder = new File(parent, GAME_FOLDER_NAME);
        if (!oldFolderChecked) {
            oldFolderChecked = true;
            moveOldFolder(new File(parent, OLD_GAME_FOLDER_NAME), folder);
        }
        return folder;
    }

    public static File getSavesFolder() {
        return new File(getGameFolder(), SAVEGAMES_FOLDER);
    }

    private static File getManagersFolder() {
        return new File(getGameFolder(), MANAGERS_FOLDER);
    }

    /**
     * Moves every file of {@code old} into {@code target} (same relative path) unless one is already there; files
     * that would be overwritten stay where they are. Folders left empty are removed.
     *
     * @return how many files were moved
     */
    public static int moveOldFolder(File old, File target) {
        if (!old.isDirectory()) {
            return 0;
        }
        int moved = 0;
        Path from = old.toPath();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(from)) {
            walk.filter(Files::isRegularFile).forEach(files::add);
        } catch (IOException e) {
            log("could not list " + old + ": " + e.getMessage());
            return 0;
        }
        for (Path f : files) {
            Path to = target.toPath().resolve(from.relativize(f).toString());
            if (Files.exists(to)) {
                log("kept " + f + ": " + to + " already exists");
                continue;
            }
            try {
                Files.createDirectories(to.getParent());
                Files.move(f, to);
                moved++;
            } catch (IOException e) {
                log("could not move " + f + ": " + e.getMessage());
            }
        }
        // remove the folders that are now empty (deepest first)
        try (Stream<Path> walk = Files.walk(from)) {
            walk.sorted(Comparator.reverseOrder()).map(Path::toFile).filter(File::isDirectory).forEach(d -> {
                String[] left = d.list();
                if (left != null && left.length == 0 && !d.delete()) {
                    log("could not remove " + d);
                }
            });
        } catch (IOException e) {
            log("could not clean " + old + ": " + e.getMessage());
        }
        if (moved > 0) {
            log("moved " + moved + " files from " + old + " to " + target);
        }
        return moved;
    }

    // ------------------------------------------------------------------------------------------------- saves

    /** @return a file name for a save name: letters, digits, dot, dash and underscore only, never empty */
    public static String fileNameFor(String saveName) {
        String base = saveName == null ? "" : saveName.trim().replaceAll("[^A-Za-z0-9._-]+", "_");
        base = base.replaceAll("^[._]+", "").replaceAll("[._]+$", "");
        if (base.length() > 60) {
            base = base.substring(0, 60);
        }
        if (base.isEmpty()) {
            base = "save";
        }
        if (base.toUpperCase(Locale.ROOT).matches("(CON|PRN|AUX|NUL|COM\\d|LPT\\d)(\\..*)?")
                || (base + SAVE_EXTENSION).equalsIgnoreCase(AUTOSAVE_FILE_NAME)
                || (base + SAVE_EXTENSION).equalsIgnoreCase(PREVIOUS_AUTOSAVE_FILE_NAME)) {
            base = "save_" + base; // a device name, or an autosave slot (U-06, SET-QOL)
        }
        return base + SAVE_EXTENSION;
    }

    /** @return the file a save name goes to (it may exist: saving overwrites it) */
    public static File saveFileFor(String saveName) {
        return new File(getSavesFolder(), fileNameFor(saveName));
    }

    /**
     * Saves the game to the slot {@code saveName}: a new file, or the slot's file overwritten. The folder is made
     * when missing.
     *
     * @return the file written
     */
    public static File saveGame(SaveGame saveGame, String saveName) throws IOException {
        File file = saveFileFor(saveName);
        Files.createDirectories(file.getParentFile().toPath());
        String name = saveName == null || saveName.trim().isEmpty() ? file.getName() : saveName.trim();
        // SAVE-ENCODE: the compact JSON streams straight into the file's gzip, no text or tree of it held
        LocalDateTime now = LocalDateTime.now();
        writeSaveFile(file, out -> SaveCodec.encodeTo(saveGame, name, now, out));
        saveGame.setIsSaved(true);
        saveGame.setSaveName(name);
        log("game saved to " + file);
        return file;
    }

    /** FIX-SAVE-HANG-a: the overlay title of a named save and of an autosave */
    public static final String SAVE_TITLE_KEY = "save_writing_title";
    public static final String AUTOSAVE_TITLE_KEY = "autosave_writing_title";
    /** FIX-SAVE-HANG-a: the last step of a save: the gzip finished and the file moved into place */
    public static final String STEP_COMPRESSING = "save_step_compressing";

    /** FIX-SAVE-HANG-a: the steps of a save job, in order */
    public static List<String> saveStepKeys() {
        List<String> keys = SaveCodec.encodeStepKeys();
        keys.add(STEP_COMPRESSING);
        return keys;
    }

    /**
     * FIX-SAVE-HANG-a: {@link #saveGame} on the save worker. The part that changes the game ({@link SaveCodec#prepare})
     * runs here, on the caller's (render) thread; the encode, the gzip and the move into place on the worker, the
     * world frozen ({@link SaveJob#worldFrozen()}) until it ends. The file is written next to the slot first and moved
     * over it, so a failed save leaves the slot's previous save as it was.
     */
    public static SaveJob startSave(SaveGame saveGame, String saveName) {
        File file = saveFileFor(saveName);
        String name = saveName == null || saveName.trim().isEmpty() ? file.getName() : saveName.trim();
        LocalDateTime now = LocalDateTime.now();
        SaveCodec.prepare(saveGame);
        return SaveJob.start(SAVE_TITLE_KEY, saveStepKeys(), job -> {
            writeSaveFile(file, out -> {
                SaveCodec.encodePreparedTo(saveGame, name, now, out, job::begin);
                job.begin(STEP_COMPRESSING);
            });
            saveGame.setIsSaved(true);
            saveGame.setSaveName(name);
            log("game saved to " + file);
            return file;
        });
    }

    /**
     * Writes a save's text to {@code file}: next to it first, then moved over it, so a failed write never destroys
     * the slot's previous save. The folder is made when missing.
     */
    public static void writeSaveFile(File file, String text) throws IOException {
        Files.createDirectories(file.getParentFile().toPath());
        File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
        Files.write(tmp.toPath(), saveBytes(text));
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** SAVE-ENCODE: writes a save's text into a writer (the file's, see {@link #writeSaveFile(File, SaveWriting)}). */
    @FunctionalInterface
    public interface SaveWriting {
        void writeTo(Writer out) throws IOException;
    }

    /**
     * SAVE-ENCODE: writes a save to {@code file} as {@code body} streams it, UTF-8 and gzipped (the form
     * {@link #saveBytes} gives), next to it first and then moved over it, so a failed write never destroys the slot's
     * previous save. The folder is made when missing.
     */
    public static void writeSaveFile(File file, SaveWriting body) throws IOException {
        Files.createDirectories(file.getParentFile().toPath());
        File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (Writer out = new BufferedWriter(new OutputStreamWriter(
                new GZIPOutputStream(Files.newOutputStream(tmp.toPath()), 64 * 1024), StandardCharsets.UTF_8), 64 * 1024)) {
            body.writeTo(out);
        } catch (UncheckedIOException e) {
            Files.deleteIfExists(tmp.toPath());
            throw e.getCause();
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(tmp.toPath());
            if (e instanceof SerializationException && e.getCause() instanceof IOException io) {
                throw io; // the Json writer wraps a failed write
            }
            throw e;
        }
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** SAVE-DIET: @return a save's text as the bytes of its file (UTF-8, gzipped) */
    public static byte[] saveBytes(String text) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(1024, text.length() / 8));
        try (GZIPOutputStream gz = new GZIPOutputStream(out, 64 * 1024)) {
            gz.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e); // never for an in-memory stream
        }
        return out.toByteArray();
    }

    /**
     * SAVE-DIET: @return the text of a save file's bytes: gunzipped when they start with the gzip magic, else read
     *         as plain UTF-8 JSON (a save written before SAVE-DIET)
     */
    public static String saveText(byte[] bytes) throws IOException {
        if (bytes.length >= 2 && (bytes[0] & 0xff) == 0x1f && (bytes[1] & 0xff) == 0x8b) {
            try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(bytes), 64 * 1024)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** SAVE-DIET: @return the text of a save file, gzipped or plain (see {@link #saveText}) */
    public static String readSaveText(File file) throws IOException {
        return saveText(Files.readAllBytes(file.toPath()));
    }

    /** @return the autosave slot's file (U-06; it may not exist yet) */
    public static File autosaveFile() {
        return new File(getSavesFolder(), AUTOSAVE_FILE_NAME);
    }

    /** @return the older autosave slot's file (SET-QOL; it may not exist yet) */
    public static File previousAutosaveFile() {
        return new File(getSavesFolder(), PREVIOUS_AUTOSAVE_FILE_NAME);
    }

    /** @return true when {@code file} is one of the two autosave slots (the newest or the one before) */
    public static boolean isAutosave(File file) {
        return file != null && (AUTOSAVE_FILE_NAME.equalsIgnoreCase(file.getName())
                || PREVIOUS_AUTOSAVE_FILE_NAME.equalsIgnoreCase(file.getName()));
    }

    /**
     * SET-QOL: writes a new autosave, keeping the last two: the text goes next to the newest slot first, then the
     * newest becomes the older slot and the new text the newest. Only the two autosave files are ever touched.
     */
    public static void writeRotatingAutosave(String text) throws IOException {
        File newest = autosaveFile();
        File older = previousAutosaveFile();
        Files.createDirectories(newest.getParentFile().toPath());
        File tmp = new File(newest.getParentFile(), newest.getName() + ".tmp");
        Files.write(tmp.toPath(), saveBytes(text));
        if (newest.isFile()) {
            Files.move(newest.toPath(), older.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp.toPath(), newest.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * FIX-SAVE-HANG-a: {@link #writeRotatingAutosave(String)} as {@code body} streams it (gzipped, never the whole text
     * held): written to a staging file first, then the newest becomes the older slot and the staged file the newest.
     */
    public static void writeRotatingAutosave(SaveWriting body) throws IOException {
        File newest = autosaveFile();
        File older = previousAutosaveFile();
        File staged = new File(newest.getParentFile(), newest.getName() + ".new");
        writeSaveFile(staged, body);
        if (newest.isFile()) {
            Files.move(newest.toPath(), older.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(staged.toPath(), newest.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** @return true when saving under {@code saveName} would overwrite an existing save (ask the player first) */
    public static boolean saveExists(String saveName) {
        return saveFileFor(saveName).isFile();
    }

    /**
     * Deletes a save file of the saves folder (a row of {@link #listSaves()}, the autosave included). Files outside
     * the saves folder or not ending in {@value #SAVE_EXTENSION} are never deleted.
     *
     * @return true when the file is gone
     */
    public static boolean deleteSave(File file) {
        if (file == null) {
            return false;
        }
        File folder = getSavesFolder().getAbsoluteFile();
        File target = file.getAbsoluteFile();
        if (!folder.equals(target.getParentFile())
                || !target.getName().toLowerCase(Locale.ROOT).endsWith(SAVE_EXTENSION)) {
            Log.warn(Log.SYSTEM_INIT, "SaveLoadSystem", "not a save of " + folder + ", not deleted: " + file);
            return false;
        }
        try {
            boolean deleted = Files.deleteIfExists(target.toPath());
            log((deleted ? "deleted " : "nothing to delete at ") + target);
            return true;
        } catch (IOException e) {
            Log.error(Log.SYSTEM_INIT, "SaveLoadSystem", "could not delete " + target, e);
            return false;
        }
    }

    /** Loads a save file; never throws (see {@link LoadResult}). */
    public static LoadResult loadGame(File file) {
        return finishLoad(readSave(file));
    }

    /** PT1-13b: a save read and parsed, waiting for {@link #finishLoad} on the render thread. */
    public static final class PendingLoad {
        private final File file;
        private final SaveCodec.Parsed parsed;
        private final String name;

        private PendingLoad(File file, SaveCodec.Parsed parsed, String name) {
            this.file = file;
            this.parsed = parsed;
            this.name = name;
        }
    }

    /**
     * PT1-13b: the slow first part of {@link #loadGame}: the file read, the JSON parsed and migrated, the slot name.
     * Any thread: the database is not touched beyond reading the game data.
     */
    public static PendingLoad readSave(File file) {
        String text;
        try {
            text = readSaveText(file);
        } catch (IOException e) {
            log("could not read " + file + ": " + e.getMessage());
            text = "";
        }
        SaveCodec.Parsed parsed = SaveCodec.parse(text);
        // a loaded autosave has no player slot: the next Save asks for a name (U-06)
        String name = parsed.failed() || isAutosave(file) ? null : readSummary(file, text).getName();
        return new PendingLoad(file, parsed, name);
    }

    /** PT1-13b: the second part of {@link #loadGame}: the database rebuilt, the game built (LOAD-H1: on the load worker). */
    public static LoadResult finishLoad(PendingLoad pending) {
        File file = pending.file;
        LoadResult result = SaveCodec.build(pending.parsed);
        if (result.isLoaded()) {
            result.getGame().setSaveName(pending.name);
            result.getGame().setIsSaved(true);
            OwnerAge.repairOnLoad(result.getGame()); // FIX-OWNER-AGE: saves made with an out-of-era profile
        }
        for (String problem : result.getProblems()) {
            Log.warn(Log.SYSTEM_INIT, "SaveLoadSystem",
                    file.getName() + ": " + problem);
        }
        log("loaded " + file + ": " + result.getStatus() + ", " + result.getProblems().size() + " problems");
        return result;
    }

    /** @return the saves in the saves folder, newest first (old and unreadable files too, marked not loadable) */
    public static List<SaveSummary> listSaves() {
        List<SaveSummary> out = new ArrayList<>();
        File[] files = getSavesFolder().listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(SAVE_EXTENSION));
        if (files == null) {
            return out;
        }
        for (File f : files) {
            try {
                out.add(readSummary(f, readSaveText(f)));
            } catch (IOException e) {
                out.add(new SaveSummary(f, null, f.getName(), null, null, null, fileTime(f), LoadResult.Status.UNREADABLE));
            }
        }
        return com.rndmodgames.futtoboru.system.save.SaveList.newestFirst(out);
    }

    /** @return the summary fields of a save's text (a row that can't be loaded says why) */
    public static SaveSummary readSummary(File file, String text) {
        JsonValue root;
        try {
            root = new JsonReader().parse(text);
        } catch (SerializationException | IllegalArgumentException e) {
            root = null;
        }
        String fallbackName = file.getName().replaceAll("\\.json$", "");
        if (root == null || !root.isObject()) {
            return new SaveSummary(file, null, fallbackName, null, null, null, fileTime(file), LoadResult.Status.UNREADABLE);
        }
        JsonValue sv = root.get("saveVersion");
        if (sv == null || !sv.isLong()) {
            return new SaveSummary(file, null, fallbackName, null, null, null, fileTime(file), LoadResult.Status.OLDER_VERSION);
        }
        Integer version = sv.asInt();
        LoadResult.Status status = version > SaveCodec.SAVE_VERSION ? LoadResult.Status.NEWER_VERSION : LoadResult.Status.OK;
        JsonValue s = root.get("summary");
        String name = s != null ? s.getString("name", fallbackName) : fallbackName;
        if (isAutosave(file)) {
            // shown in the player's language (U-06); the older of the two says so (SET-QOL)
            name = LanguageModLoader.getValue(PREVIOUS_AUTOSAVE_FILE_NAME.equalsIgnoreCase(file.getName())
                    ? PREVIOUS_AUTOSAVE_LABEL_KEY : AUTOSAVE_LABEL_KEY);
        }
        String manager = s != null ? s.getString("manager", null) : null;
        String club = s != null ? s.getString("club", null) : null;
        LocalDateTime gameDate = s != null ? parse(s.getString("gameDate", null)) : null;
        LocalDateTime savedAt = parse(root.getString("savedAt", null));
        Long managerId = s != null && s.has("managerId") && s.get("managerId").isNumber() ? s.getLong("managerId") : null;
        Integer position = s != null && s.has("position") && s.get("position").isNumber() ? s.getInt("position") : null;
        Integer leagueSize = s != null && s.has("leagueSize") && s.get("leagueSize").isNumber() ? s.getInt("leagueSize")
                : null;
        return new SaveSummary(file, version, name, manager, club, gameDate, savedAt != null ? savedAt : fileTime(file),
                status, managerId, s != null ? s.getString("managerDataId", null) : null,
                s != null ? s.getString("clubDataId", null) : null, position, leagueSize,
                s != null ? s.getString("season", null) : null, root.getString("gameVersion", null))
                .withSeed(headerSeed(root, s), headerSeedTyped(root, s))
                .withDifficulty(headerWorld(root, "difficulty"), headerWorld(root, "difficultyStart") != null)
                .withRpgPicks("custom".equals(headerWorld(root, "difficulty")) ? headerWorld(root, "rpgPicks") : null)
                .withSandboxTag(headerSandboxTag(root))
                .withFinished(headerFinished(root))
                .withRole(s != null ? s.getString("role", null) : null)
                .withPlayed(s != null && s.has("played") && s.get("played").isNumber() ? s.getInt("played") : null);
    }

    /** POLISH-01: the world seed from the header, else from the game's own fields (saves written before it). */
    private static Long headerSeed(JsonValue root, JsonValue summary) {
        if (summary != null && summary.has("seed") && summary.get("seed").isNumber()) {
            return summary.getLong("seed");
        }
        JsonValue g = root.get("game");
        return g != null && g.has("seed") && g.get("seed").isNumber() ? g.getLong("seed") : null;
    }

    /** SUCC-09: whether the player ended the career in this save (its succession offer is marked ended) */
    static boolean headerFinished(JsonValue root) {
        JsonValue g = root.get("game");
        JsonValue offer = g != null ? g.get("succession") : null;
        return offer != null && offer.isObject() && offer.getBoolean("ended", false);
    }

    /** W-11: the Sandbox label from the game's world options, or null */
    private static String headerSandboxTag(JsonValue root) {
        JsonValue g = root.get("game");
        JsonValue world = g != null ? g.get("world") : null;
        if (world == null || !world.isObject() || !"sandbox".equals(world.getString("worldMode", null))) {
            return null;
        }
        java.util.Map<String, String> map = new java.util.TreeMap<>();
        for (JsonValue v = world.child; v != null; v = v.next) {
            if (v.isString()) {
                map.put(v.name, v.asString());
            }
        }
        return com.rndmodgames.futtoboru.engine.era.SandboxRules.tag(map);
    }

    /** DIFF-03: one text key of the game's world options (the difficulty ones), or null */
    private static String headerWorld(JsonValue root, String key) {
        JsonValue g = root.get("game");
        JsonValue world = g != null ? g.get("world") : null;
        return world != null && world.isObject() ? world.getString(key, null) : null;
    }

    /** POLISH-01: whether the seed was typed at New Career (header flag, else the game's world options). */
    private static boolean headerSeedTyped(JsonValue root, JsonValue summary) {
        if (summary != null && summary.has("seedTyped")) {
            return summary.getBoolean("seedTyped", false);
        }
        JsonValue g = root.get("game");
        JsonValue world = g != null ? g.get("world") : null;
        return world != null && world.isObject()
                && "true".equals(world.getString(com.rndmodgames.futtoboru.system.newgame.WorldOptions.SEED_TYPED, null));
    }

    private static LocalDateTime parse(String s) {
        try {
            return s == null ? null : LocalDateTime.parse(s);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static LocalDateTime fileTime(File f) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(f.lastModified()), ZoneId.systemDefault());
    }

    private static void log(String message) {
        Log.info(Log.SYSTEM_INIT, "SaveLoadSystem", message);
    }

    // ---------------------------------------------------------------------------------------------- managers

    /**
     * This will create a Manager Save File
     */
    public static void saveManagerDataFile(Person manager, String filename) {

        Json json = new Json();
        json.setSerializer(LocalDateTime.class, new JsonDateSerializer());
        json.setSerializer(BigDecimal.class, new BigDecimalSerializer());

        File folder = getManagersFolder();
        if (!folder.isDirectory() && !folder.mkdirs()) {
            log("could not make " + folder);
        }
        FileHandle fileHandle = Gdx.files.absolute(new File(folder, filename + SAVE_EXTENSION).getAbsolutePath());

        // Encode only for Releases
        if (PRODUCTION_MODE_ENCRYPT) {
            fileHandle.writeString(Base64Coder.encodeString(json.prettyPrint(manager)), false);
        } else {
            // Save as Plain Text JSON
            fileHandle.writeString(json.prettyPrint(manager), false);
        }

        log("new manager saved: " + fileHandle.path());
    }

    /**
     * This will return a list of the save files for existing Managers (absolute paths)
     */
    public static List<String> listSavedManagers() {

        List<String> managers = new ArrayList<>();

        File[] files = getManagersFolder().listFiles((dir, name) -> name.endsWith(SAVE_EXTENSION));
        if (files == null) {
            return managers;
        }
        Arrays.sort(files);
        for (File entry : files) {
            managers.add(entry.getAbsolutePath().replace('\\', '/'));
        }
        return managers;
    }

    /**
     * Loads a Person from existing JSON file
     */
    public static Person loadPersonFromFile(String filename) {

        Json json = new Json();
        json.setSerializer(LocalDateTime.class, new JsonDateSerializer());
        json.setSerializer(BigDecimal.class, new BigDecimalSerializer());

        FileHandle fileHandle = Gdx.files.absolute(filename);

        Person person = null;

        // Decode only for Releases
        if (PRODUCTION_MODE_ENCRYPT) {
            person = json.fromJson(Person.class, Base64Coder.decodeString(fileHandle.readString()));
        } else {
            person = json.fromJson(Person.class, fileHandle.readString());
        }

        return person;
    }
}

package com.rndmodgames.futtoboru.engine.career;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * SUCC-16 (D83 Q-7): the Hall of the game, a small per-profile file beside the settings (not in any save) that keeps one
 * record for every career that ended, across saves. A missing or corrupt file reads as an empty Hall; a write goes to a
 * temporary file and is moved over the old one, so a crash never leaves half a file. In the test run (memory
 * preferences) nothing touches the machine's profile unless a test sets its own folder with {@link #setFolder}.
 */
public final class Hall {

    public static final String FILE_NAME = "futtoboru-hall.json";
    public static final int VERSION = 1;

    /** One ended career. Plain fields: the file format. */
    public static final class Entry {
        public String name = "";
        public List<String> clubs = new ArrayList<>();
        public int seasons;
        public int cups;
        public int honours;
        public int fame;
        /** men in the line of this save, first to last */
        public int dynastyMen;
        /** the first man's first year and the year the career ended */
        public int dynastyFrom;
        public int endedYear;
        public String endedOn = "";
        /** why it ended (a succession reason id) */
        public String reason = "";
        public int startYear;
        public String startCountry = "";
        /** a {@link com.rndmodgames.futtoboru.system.newgame.WorldMode} id */
        public String mode = "historical";

        /** @return years the dynasty lasted, at least 1 */
        public int dynastyYears() {
            return Math.max(1, endedYear - dynastyFrom);
        }
    }

    /** The file. */
    public static final class Book {
        public int version = VERSION;
        public List<Entry> entries = new ArrayList<>();
    }

    private static File folderOverride;

    private Hall() {
    }

    /** Tests only: where the file is kept (null restores the default). */
    public static synchronized void setFolder(File folder) {
        folderOverride = folder;
    }

    private static synchronized File file() {
        if (folderOverride != null) {
            return new File(folderOverride, FILE_NAME);
        }
        if (Boolean.getBoolean(PreferencesManager.MEMORY_PROPERTY)) {
            return null; // the test run never touches the machine's profile
        }
        return new File(new File(System.getProperty("user.home"), ".prefs"), FILE_NAME);
    }

    private static Json json() {
        Json json = new Json(OutputType.json);
        json.setIgnoreUnknownFields(true);
        return json;
    }

    /** @return every record, newest first; empty when the file is missing, unreadable or corrupt */
    public static synchronized List<Entry> read() {
        List<Entry> list = readOldestFirst();
        Collections.reverse(list);
        return list;
    }

    private static List<Entry> readOldestFirst() {
        List<Entry> out = new ArrayList<>();
        File file = file();
        if (file == null || !file.isFile()) {
            return out;
        }
        try {
            Book book = json().fromJson(Book.class,
                    new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            if (book != null && book.entries != null) {
                for (Entry e : book.entries) {
                    if (e != null) {
                        out.add(clean(e));
                    }
                }
            }
        } catch (RuntimeException | IOException ex) {
            Log.warn(Log.ENGINE_JOBS, "Hall", "the Hall file is unreadable, shown empty: " + ex.getMessage());
            out.clear();
        }
        return out;
    }

    private static Entry clean(Entry e) {
        if (e.name == null) {
            e.name = "";
        }
        if (e.clubs == null) {
            e.clubs = new ArrayList<>();
        }
        if (e.mode == null) {
            e.mode = "historical";
        }
        if (e.reason == null) {
            e.reason = "";
        }
        if (e.endedOn == null) {
            e.endedOn = "";
        }
        if (e.startCountry == null) {
            e.startCountry = "";
        }
        return e;
    }

    /**
     * Appends the record of the career that has just ended in {@code save} (once: the same ended career is not added
     * twice). Never throws.
     *
     * @return true when a record was written
     */
    public static synchronized boolean record(SaveGame save) {
        try {
            Entry entry = entryOf(save);
            File file = file();
            if (entry == null || file == null) {
                return false;
            }
            List<Entry> old = readOldestFirst();
            for (Entry e : old) {
                if (e.name.equals(entry.name) && e.endedOn.equals(entry.endedOn) && e.startYear == entry.startYear
                        && e.seasons == entry.seasons) {
                    return false;
                }
            }
            old.add(entry);
            Book book = new Book();
            book.entries = old;
            write(file, json().prettyPrint(book));
            return true;
        } catch (RuntimeException | IOException ex) {
            Log.warn(Log.ENGINE_JOBS, "Hall", "the Hall record could not be written: " + ex.getMessage());
            return false;
        }
    }

    /** @return the record of the save's last man, or null for a null save or one with no man */
    public static Entry entryOf(SaveGame save) {
        List<Dynasty.Man> line = Dynasty.line(save);
        if (line.isEmpty()) {
            return null;
        }
        Dynasty.Man last = line.get(line.size() - 1);
        Entry e = new Entry();
        e.name = last.name() == null ? "" : last.name();
        e.clubs = new ArrayList<>(last.clubs());
        e.seasons = last.seasons();
        e.cups = last.cups();
        e.honours = last.honours();
        e.fame = last.fame();
        e.dynastyMen = line.size();
        e.dynastyFrom = line.get(0).fromYear();
        e.endedYear = save.getGameDate() == null ? 0 : save.getGameDate().getYear();
        e.endedOn = save.getGameDate() == null ? "" : save.getGameDate().toLocalDate().toString();
        e.reason = save.getSuccession() == null || save.getSuccession().getReason() == null ? ""
                : save.getSuccession().getReason();
        String year = save.getWorld().get(WorldOptions.START_SEASON);
        try {
            e.startYear = year == null ? WorldOptions.DEFAULT_START_YEAR : Integer.parseInt(year.trim());
        } catch (NumberFormatException ex) {
            e.startYear = WorldOptions.DEFAULT_START_YEAR;
        }
        String country = WorldOptions.startCountry(save);
        e.startCountry = country == null ? "" : country;
        e.mode = WorldOptions.worldMode(save).id();
        return e;
    }

    private static void write(File file, String text) throws IOException {
        File dir = file.getAbsoluteFile().getParentFile();
        Files.createDirectories(dir.toPath());
        Path tmp = Files.createTempFile(dir.toPath(), "hall", ".tmp");
        try {
            Files.write(tmp, text.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}

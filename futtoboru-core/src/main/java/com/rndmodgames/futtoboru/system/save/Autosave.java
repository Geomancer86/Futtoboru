package com.rndmodgames.futtoboru.system.save;

import java.io.File;
import java.lang.ref.WeakReference;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * U-06 / D18: the rotating autosave ({@link SaveLoadSystem#AUTOSAVE_FILE_NAME}, the one before kept as
 * {@link SaveLoadSystem#PREVIOUS_AUTOSAVE_FILE_NAME}, SET-QOL), written at the start of the period the player chose in
 * Settings ({@link GameOptions#autosaveMode()}: the 1st of a month by default, each Monday, or never) and on the day
 * of a season rollover. The engine calls {@link #afterDay} once per
 * advanced day. At most one write per game and date; the game is encoded and written on the save worker
 * ({@link SaveJob}, FIX-SAVE-HANG-a) with the world frozen until the file is in place (a consistent snapshot; the
 * window keeps drawing the save overlay). A failure is logged
 * with {@link Log#error} and the game goes on.
 *
 * <p>Off by default when there is no window ({@code Gdx.gl == null}: headless tests), so tests never write to the
 * player's Documents; a test turns it on with {@link #setEnabled} after pointing {@link SaveLoadSystem#setGameFolder}
 * at a temporary folder.
 */
public class Autosave {

    private static final String TAG = "Autosave";

    /** One writer for every autosave: writes happen in order, never two at once. */
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "futtoboru-autosave");
        t.setDaemon(true);
        return t;
    });

    private boolean enabled = Gdx.gl != null;
    private boolean rolloverPending;
    private int seenRollovers;
    private WeakReference<SaveGame> lastGame = new WeakReference<>(null);
    private LocalDate lastDate;
    private int writes;
    private Future<?> lastWrite;
    /** FIX-SAVE-HANG-a: the last autosave written on the save worker (null when a test's encoder wrote it) */
    private volatile SaveJob lastJob;

    /**
     * A test's cheap save text (T-01: tests that only count autosave days); null, the game: streamed on the save
     * worker ({@link SaveJob}, FIX-SAVE-HANG-a).
     */
    private java.util.function.Function<SaveGame, String> encoder;

    /** @return true when an autosave is due on {@code date}: the 1st of a month, or a season rolled over that day */
    public static boolean isDue(LocalDate date, boolean seasonRolledOver) {
        return isDue(date, seasonRolledOver, GameOptions.AutosaveMode.MONTHLY);
    }

    /**
     * SET-QOL: @return true when an autosave is due on {@code date} in {@code mode}: never when Off; on the 1st of a
     * month (Monthly) or on a Monday (Weekly), and on a season rollover day either way
     */
    public static boolean isDue(LocalDate date, boolean seasonRolledOver, GameOptions.AutosaveMode mode) {
        if (date == null || mode == null || mode == GameOptions.AutosaveMode.OFF) {
            return false;
        }
        if (seasonRolledOver) {
            return true;
        }
        return mode == GameOptions.AutosaveMode.WEEKLY ? date.getDayOfWeek() == DayOfWeek.MONDAY
                : date.getDayOfMonth() == 1;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Called after each advanced day with the authority's season-rollover count so far
     * ({@code AuthorityManager#getSeasonRollovers}); writes the autosave when due.
     *
     * @return true when an autosave was started for this day
     */
    public boolean afterDay(SaveGame game, int seasonRollovers) {
        if (seasonRollovers > seenRollovers) {
            rolloverPending = true;
        }
        seenRollovers = seasonRollovers;
        if (!enabled || game == null || game.getGameDate() == null) {
            return false;
        }
        LocalDate date = game.getGameDate().toLocalDate();
        GameOptions.AutosaveMode mode = GameOptions.autosaveMode();
        if (mode == GameOptions.AutosaveMode.OFF) {
            rolloverPending = false; // a rollover passed while off is not saved later
            return false;
        }
        if (!isDue(date, rolloverPending, mode)) {
            return false;
        }
        if (lastGame.get() == game && date.equals(lastDate)) {
            return false; // already written for this game and date (a rollover later the same day waits a day)
        }
        rolloverPending = false;
        return write(game, date);
    }

    /**
     * S2-HOLIDAY: an autosave now, whatever the period (the end of a committee holiday); nothing when autosaves are
     * off (Settings or headless tests).
     *
     * @return true when the autosave was started
     */
    public boolean saveNow(SaveGame game) {
        if (!enabled || game == null || game.getGameDate() == null
                || GameOptions.autosaveMode() == GameOptions.AutosaveMode.OFF) {
            return false;
        }
        return write(game, game.getGameDate().toLocalDate());
    }

    private boolean write(SaveGame game, LocalDate date) {
        lastGame = new WeakReference<>(game);
        lastDate = date;
        File file = SaveLoadSystem.autosaveFile();
        if (encoder != null) { // T-01: a test's cheap text, written on the writer as before
            String text;
            try {
                text = encoder.apply(game);
            } catch (RuntimeException e) {
                Log.error(Log.SYSTEM_INIT, TAG, "autosave for " + date + " could not be encoded", e);
                return false;
            }
            writes++;
            lastJob = null;
            lastWrite = WRITER.submit(() -> {
                try {
                    SaveLoadSystem.writeRotatingAutosave(text); // SET-QOL: the last two kept, named saves untouched
                    Log.info(Log.SYSTEM_INIT, TAG, "autosaved " + date + " to " + file);
                } catch (Exception e) {
                    Log.error(Log.SYSTEM_INIT, TAG, "autosave for " + date + " could not be written to " + file, e);
                }
            });
            return true;
        }
        // FIX-SAVE-HANG-a: the game's own changes here (render thread), the encode and the write on the save worker,
        // the world frozen until the file is in place (the overlay shows the steps; the next day waits)
        LocalDateTime now = LocalDateTime.now();
        try {
            SaveCodec.prepare(game);
        } catch (RuntimeException e) {
            Log.error(Log.SYSTEM_INIT, TAG, "autosave for " + date + " could not be prepared", e);
            return false;
        }
        writes++;
        SaveJob job = SaveJob.start(SaveLoadSystem.AUTOSAVE_TITLE_KEY, SaveLoadSystem.saveStepKeys(), j -> {
            try {
                SaveLoadSystem.writeRotatingAutosave(out -> { // SET-QOL: the last two kept, named saves untouched
                    SaveCodec.encodePreparedTo(game, SaveLoadSystem.AUTOSAVE_NAME, now, out, j::begin);
                    j.begin(SaveLoadSystem.STEP_COMPRESSING);
                });
                Log.info(Log.SYSTEM_INIT, TAG, "autosaved " + date + " to " + file);
                return file;
            } catch (Exception e) {
                Log.error(Log.SYSTEM_INIT, TAG, "autosave for " + date + " could not be written to " + file, e);
                throw e;
            }
        });
        lastWrite = null;
        lastJob = job;
        return true;
    }

    /** Tests only (T-01): replaces the encoder, e.g. to count autosave days without writing 24 MB each time. */
    void setEncoderForTests(java.util.function.Function<SaveGame, String> encoder) {
        this.encoder = encoder;
    }

    /** the last autosave started on the save worker, or null (tests) */
    SaveJob getLastJob() {
        return lastJob;
    }

    /** @return the game date of the last autosave started, or null */
    public LocalDate getLastDate() {
        return lastDate;
    }

    /** @return how many autosaves were started */
    public int getWrites() {
        return writes;
    }

    /** Waits (tests, quitting) until the last autosave started is on disk. @return false on timeout */
    public boolean awaitWrite(long timeoutMillis) {
        SaveJob job = lastJob;
        if (job != null) {
            return job.await(timeoutMillis);
        }
        Future<?> f = lastWrite;
        if (f == null) {
            return true;
        }
        try {
            f.get(timeoutMillis, TimeUnit.MILLISECONDS);
            return true;
        } catch (Exception e) {
            return f.isDone();
        }
    }
}

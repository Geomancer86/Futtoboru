package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * W-03 (WORLD_SETTINGS section 8): one game's era schedule and ledger, kept in the save as text maps
 * ({@link SaveGame#getEraSchedule()}, {@link SaveGame#getEraLedger()}). The schedule says when each event is in force
 * in this game (or that it is pending, held out); the ledger says how it got there. Both stay empty in Historical, so
 * a Historical save writes nothing new and {@link EraRules} goes down the shipped profile's path.
 * <p>
 * Nothing fills them yet: meetings (W-05) and Sandbox picks (W-11) will, through {@link #schedule} and {@link #record}.
 */
public final class EraSchedule {

    /** The schedule's word for an event held out (a V law not passed yet). */
    public static final String PENDING = "pending";

    /** How an event came into force in this game (the ledger's "how"). */
    public enum How {
        /** on its sourced date */
        HISTORICAL,
        /** passed by a meeting's vote (Living History) */
        VOTE,
        /** W-05: carried by custom at the long stop, anchor plus the bound (Living History) */
        CUSTOM,
        /** picked by the player (Sandbox) */
        SANDBOX;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** the ledger word as a How; null when unknown */
        public static How parse(String word) {
            for (How h : values()) {
                if (h.id().equalsIgnoreCase(word == null ? "" : word.trim())) {
                    return h;
                }
            }
            return null;
        }
    }

    /** One ledger line: the date the event came into force and how. */
    public record Entry(LocalDate date, How how) {
    }

    private EraSchedule() {
    }

    /** The game's schedule: event id to its date in force, or to null when pending. Unreadable entries are skipped. */
    public static Map<String, LocalDate> dates(SaveGame game) {
        Map<String, LocalDate> out = new LinkedHashMap<>();
        if (game == null) {
            return out;
        }
        for (Map.Entry<String, String> e : game.getEraSchedule().entrySet()) {
            String v = e.getValue();
            if (v == null || PENDING.equals(v.trim())) {
                out.put(e.getKey(), null);
                continue;
            }
            LocalDate d = date(v);
            if (d != null) {
                out.put(e.getKey(), d);
            }
        }
        return Collections.unmodifiableMap(out);
    }

    /** The game's ledger: event id to the date and how it came into force. Unreadable lines are skipped. */
    public static Map<String, Entry> ledger(SaveGame game) {
        Map<String, Entry> out = new LinkedHashMap<>();
        if (game == null) {
            return out;
        }
        for (Map.Entry<String, String> e : game.getEraLedger().entrySet()) {
            String[] parts = e.getValue() == null ? new String[0] : e.getValue().trim().split("\\s+");
            if (parts.length == 2) {
                LocalDate d = date(parts[0]);
                How how = How.parse(parts[1]);
                if (d != null && how != null) {
                    out.put(e.getKey(), new Entry(d, how));
                }
            }
        }
        return Collections.unmodifiableMap(out);
    }

    /** Puts one event in the schedule: in force on {@code date}, or pending (held out) when {@code date} is null. */
    public static void schedule(SaveGame game, String eventId, LocalDate date) {
        if (isDated(eventId)) {
            return; // W-08: an E event (a war) is never in the schedule
        }
        game.getEraSchedule().put(eventId, date == null ? PENDING : date.toString());
    }

    /** W-08: true when the event is class E in the loaded era data (it happens on its day, never scheduled). */
    public static boolean isDated(String eventId) {
        for (com.rndmodgames.futtoboru.system.data.EraProfile.Event e : EraRules.loadedProfile().events()) {
            if (e.id().equals(eventId)) {
                return "E".equals(e.activation());
            }
        }
        return false;
    }

    /** Writes one ledger line: {@code eventId} came into force on {@code date}, {@code how}. */
    public static void record(SaveGame game, String eventId, LocalDate date, How how) {
        game.getEraLedger().put(eventId, date + " " + how.id());
    }

    /** Test hook: replaces the game's whole schedule (event id to date, null for pending). */
    static void setForTest(SaveGame game, Map<String, LocalDate> schedule) {
        game.getEraSchedule().clear();
        schedule.forEach((id, d) -> schedule(game, id, d));
    }

    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}

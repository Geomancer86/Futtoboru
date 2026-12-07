package com.rndmodgames.futtoboru.system.data;

import java.io.Serializable;

/**
 * Hands out runtime ids (P2-4, decision D11).
 *
 * <ul>
 *   <li>Data records get their number in the pack's {@code ids.json} registry (from {@link #DATA_START} up to
 *       {@link #REGISTRY_MAX}): it never changes when the data is corrected. Objects built at load from the data
 *       get theirs from {@link #DERIVED_START}; all of them stay below {@link #GAME_START}.</li>
 *   <li>Every object made during play (generated people, the manager, matches, editions, messages, jobs...) gets
 *       its id from the game's allocator, which lives in the {@code SaveGame}, starts at {@link #GAME_START} and is
 *       saved with the game, so an id is never handed out twice.</li>
 *   <li>Inbox letters get theirs from a second allocator of the {@code SaveGame}, from {@link #LETTER_START}
 *       (POL-03), so the letters written never move another object's id.</li>
 * </ul>
 */
public class IdAllocator implements Serializable {

    private static final long serialVersionUID = 1L;

    /** First runtime id of a data record. */
    public static final long DATA_START = 1L;

    /** Highest number a record can have in an {@code ids.json} registry (P2-5). */
    public static final long REGISTRY_MAX = 899_999L;

    /** ID-SPACE: last number of the core band (1 to this), core's alone. */
    public static final long CORE_LAST = 89_999L;

    /** ID-SPACE: the country band (season-1893), one pack block. */
    public static final long COUNTRY_FIRST = 90_000L;

    /** ID-SPACE: the mod band (third-party mods, blocks of 10 000), {@link #MOD_FIRST} to {@link #MOD_LAST}. */
    public static final long MOD_FIRST = 100_000L;

    /** ID-SPACE: last number of the mod band. */
    public static final long MOD_LAST = 199_999L;

    /** ID-SPACE: first number of the pack band (season packs, blocks of 10 000) up to {@link #REGISTRY_MAX}. */
    public static final long PACK_FIRST = 200_000L;

    /** First runtime id of an object built at load from the data (a copy, a random contract, the IFAB...). */
    public static final long DERIVED_START = 900_000L;

    /**
     * PARITY-IDS: first runtime id of the later clubs' objects (clubs that enter on a league's founding day, their
     * grounds and men). The start world's derived ids stay below it (about 902 000 in December 2026), so adding a
     * start-world record never shifts a later club's id; above every later id older builds handed out, so an old
     * save's stored ids never meet a fresh object of another club.
     */
    public static final long LATER_START = 950_000L;

    /** First runtime id of an object created during play; every data id is below it. */
    public static final long GAME_START = 1_000_000L;

    /**
     * POL-03: first id of an inbox letter ({@code Message}, the press items and digests too). Letters draw from their
     * own allocator ({@code SaveGame.getLetterIdAllocator}) so writing one more or one fewer letter never shifts a
     * match's, a man's or any other game id (it did: an early news letter moved every later match id and reseeded
     * the goldens). The game allocator would need a million million objects to reach this band, so a letter id and
     * a game id never meet; letters of an older save keep their (game-band) ids.
     */
    public static final long LETTER_START = 1_000_000_000_000L;

    /** The next id to hand out (the only state, so it serializes as one number). */
    private long next = GAME_START;

    /**
     * ID-SPACE: the band holding all of an {@code ids.json} range ({@code core}, {@code country}, {@code mod},
     * {@code pack}), or null when the range crosses a band edge or leaves 1 to {@link #REGISTRY_MAX}.
     */
    public static String bandOf(long first, long last) {
        if (first > last || first < DATA_START || last > REGISTRY_MAX) {
            return null;
        }
        long[][] bands = {{DATA_START, CORE_LAST}, {COUNTRY_FIRST, MOD_FIRST - 1}, {MOD_FIRST, MOD_LAST},
                {PACK_FIRST, REGISTRY_MAX}};
        String[] names = {"core", "country", "mod", "pack"};
        for (int i = 0; i < bands.length; i++) {
            if (bands[i][0] <= first && last <= bands[i][1]) {
                return names[i];
            }
        }
        return null;
    }

    /** ID-SPACE: why a pack's range breaks the bands (core band for core only), or null when it is fine. */
    public static String bandProblem(String pack, long first, long last) {
        String band = bandOf(first, last);
        if (band == null) {
            return "ids.json range [" + first + ", " + last + "] crosses a band edge (core 1-" + CORE_LAST
                    + ", country " + COUNTRY_FIRST + "-" + (MOD_FIRST - 1) + ", mod " + MOD_FIRST + "-" + MOD_LAST
                    + ", pack " + PACK_FIRST + "-" + REGISTRY_MAX + ")";
        }
        if (band.equals("core") != "core".equals(pack)) {
            return "ids.json range [" + first + ", " + last + "]: the core band 1-" + CORE_LAST + " is core's alone";
        }
        return null;
    }

    /** Required for de-serializing; starts at {@link #GAME_START}. */
    public IdAllocator() {
    }

    public IdAllocator(long start) {
        this.next = start;
    }

    /** @return a new id, never handed out before by this allocator */
    public long nextId() {
        return next++;
    }

    /** @return the id the next call to {@link #nextId()} will return */
    public long peek() {
        return next;
    }

    /** Makes sure the next id is above {@code id} (used when an object with a known id joins the game). */
    public void reserveUpTo(long id) {
        if (id >= next) {
            next = id + 1;
        }
    }

    @Override
    public String toString() {
        return "IdAllocator[next=" + next + "]";
    }
}

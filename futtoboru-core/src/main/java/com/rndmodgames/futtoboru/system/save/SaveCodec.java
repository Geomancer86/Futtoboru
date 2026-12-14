package com.rndmodgames.futtoboru.system.save;

import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.badlogic.gdx.utils.SerializationException;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Continent;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerProfession;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.BuildInfo;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * Save format v1 (P2-5, decisions D11/D15; the DarkBlade pattern).
 *
 * <pre>
 * { "saveVersion": 2, "gameVersion", "dataVersion", "packs": [{id, version, dataVersion}], "savedAt",
 *   "summary": {name, manager, club, clubDataId, gameDate, seed, seedTyped},  (for the load list)
 *   "game": { the SaveGame's own fields },
 *   "authorities": [...], "competitions": [...], "editions": [...], "leagues": [...],
 *   "clubs": [...], "persons": [...], "players": [...], "matches": [...] }
 * </pre>
 *
 * <ul>
 *   <li><b>Static data</b> (countries, continents, professions, occupations, a ground's facts) is written as its data
 *       id and re-linked on load to the objects of {@link DatabaseLoader} (aliases followed). Never copied.</li>
 *   <li><b>Game objects</b> (the eight tables) are written exactly once, sorted by runtime id; everywhere else a
 *       reference to one is its runtime id. On load every table entry becomes one object first, then the fields are
 *       read, so every reference resolves to that single object.</li>
 *   <li>Everything else (messages, contracts, finances, jobs, scripts, snapshots, the id allocators) is plain state
 *       owned by one object and written inside it.</li>
 *   <li>A reference that doesn't resolve is left out (null, or dropped from its list) and reported in
 *       {@link LoadResult#getProblems()}; loading goes on.</li>
 * </ul>
 * Older versions climb {@link SaveMigrations} first; a file with no {@code saveVersion} (v0.4) is not loaded.
 */
public final class SaveCodec {

    /**
     * The format written by this version of the game (2: players have {@code position} and {@code dribbling}, E-01;
     * 3: persons have {@code languages}, {@code homeLanguage}, {@code birthArea}, {@code parentsOrigin}, R-11a;
     * 4: players have {@code footballIq}, FUT-03 IQ-02;
     * 5: no new field, it marks a save written after the ECS engine became the default (E06-FLIP, D53 C-6), so only a
     * save of version 4 or older is switched to it on load ({@link #ENGINE_SWITCH_BEFORE}); SAVE-RED;
     * 6: clubs have a tactic library ({@code tactics}, {@code activeTacticId}) and team sheets a {@code tactic}, TAC-01;
     * 7: persons have an optional {@code fameLog}, and an older career's secretary has his standing rebuilt from the
     * career record on load ({@link #FAME_BACKFILL_BEFORE}), CAREER-02;
     * 8: the game holds its governing bodies ({@code game.bodies}, the main authority first), C2-04;
     * 9: clubs have a {@code bookCurrency} and their books are written in it (an Argentine club's in pesos m$n), the
     * engine keeps them in it too from ECO-06 ({@link com.rndmodgames.futtoboru.engine.finances.BookMoney}), ECO-05;
     * 10: a club's committee wage band is in its book money, ECO-11;
     * 11: clubs have an optional latched {@code rung} and a top post's person a {@code contractTitle}; an older save's
     * {@code manager} loads as a secretary-manager and every club latches its rung on load
     * ({@link com.rndmodgames.futtoboru.engine.club.TopPost}), MGR-03b;
     * 12: the game holds its regen profile pool ({@code game.regenProfiles}); an older save gets it built from the
     * record (source A) on load ({@link com.rndmodgames.futtoboru.engine.regen.RegenProfiles#ensure}), RG-4;
     * 13: every league, club and domestic competition carries its country ({@code country}, {@code countryId}); an
     * older save's objects without one get England's ({@link SaveMigrations#addCountries}), DC-02;
     * 14: persons have an optional {@code family} (spouse, children, siblings, the marriage letters' state); an older
     * save's owner gets a seeded family backfilled on load ({@link #FAMILY_BACKFILL_BEFORE}), SUCC-05;
     * 15: the game holds the international tournament editions it plays ({@code game.tournaments}); an older save's
     * edition under way on its day keeps the seeded model to its end ({@link #TOURNAMENT_STATE_BEFORE}), NAT-08;
     * 16: the game holds the player's optional national post ({@code game.nationalPost}: side and since day), held with
     * or without a club; an older save has none and loads unchanged, NAT-14a;
     * 17: the game holds its optional authority politics ({@code game.politics}: the player's candidacies and
     * presidencies, the president's agenda, the executive's motions and outcomes); an older save has none and plays on,
     * the state is made the first time the player stands for a presidency, ASM-10);
     * 18: the politics state holds the exposure ledger (temptations offered, exposure per channel, favours waiting to
     * return, what came out, the advisors' moods); an older save has none and its presidents start clean, ASM-22);
     * 19: the game holds its optional {@code cappedHolder} (the holding club of the sourced capped men of no club);
     * an older save has none and the holder is made lazily on the first day a side's sourced pool needs it, NAT-ARG67);
     * 20: the game holds its optional {@code signingBriefs} (the signing briefs filed with a club's transfer-fees
     * holder); an older save has none, BRIEF-01);
     * 21: the game holds its optional {@code bidTalks} (the player's bid forms and fee agreements waiting for terms);
     * an older save has none and its bid forms open fresh, SIGN-FIX-04);
     * 22: the game holds its optional {@code signingSteps} (each Signing view's step and a free man's drafted terms);
     * an older save has none and its views open at the Target step, SIGN-FOLLOW);
     * 23: the politics state holds the consequences (removals, suspensions, strikes, bankruptcy steps, court cases);
     * an older save has none, ASM-23);
     * 24: the politics state holds the clean tools offered and adopted; an older save has none, ASM-24).
     */
    public static final int SAVE_VERSION = Integer.valueOf(24);

    /** NAT-08: a save older than this version has no tournament state; an edition under way on its day stays seeded */
    public static final int TOURNAMENT_STATE_BEFORE = 15;

    /** SUCC-05: a save older than this version gets its owner's family drawn on load (siblings; marriage, children) */
    public static final int FAMILY_BACKFILL_BEFORE = 14;

    /** CAREER-02: a save older than this version gets the player's secretary's fame rebuilt from his career record. */
    public static final int FAME_BACKFILL_BEFORE = 7;
    /** RG-4: a save older than this has no regen profile pool; the load builds it (source A) */
    public static final int REGEN_POOL_BEFORE = 12;

    /** SAVE-RED: a save older than this version is an older career that E06-FLIP switches to the ECS engine on load. */
    public static final int ENGINE_SWITCH_BEFORE = 5;

    /**
     * SAVE-FIX-062: a save older than this version is a career from before live perception tracking (R-04) and gets
     * its observers' knowledge counted from its played matches on load ({@link
     * com.rndmodgames.futtoboru.engine.recruitment.Perception#ensure}). A save written by the current version already
     * tracks knowledge live, so the backfill is skipped: it sets {@code knowledgeCounted}, which would otherwise make a
     * just-saved game differ from itself on its next save (the load would not be idempotent). A fresh career still gets
     * its count on its first match through {@code Perception.afterMatch}.
     */
    public static final int KNOWLEDGE_BACKFILL_BEFORE = 5;

    static final String SAVE_VERSION_FIELD = "saveVersion";

    public static final String OLDER_VERSION_MESSAGE = "This save was made with an older version of Futtoboru and can't be loaded.";
    public static final String NEWER_VERSION_MESSAGE = "This save was made with a newer version of Futtoboru and can't be loaded.";
    public static final String UNREADABLE_MESSAGE = "This file is not a Futtoboru save or it is damaged.";
    /** MOD-01b: followed by the missing pack ids (the screen shows its own bundle text) */
    public static final String MISSING_PACK_MESSAGE = "This save needs data packs that are not installed: ";

    private SaveCodec() {
    }

    // ------------------------------------------------------------------------------------------- game objects

    /** A table of game objects: written once, referenced by runtime id. */
    static final class Kind<T> {
        final String table;
        final Class<T> type;
        final Function<T, Long> getId;
        final BiConsumer<T, Long> setId;
        final Supplier<T> create;

        Kind(String table, Class<T> type, Function<T, Long> getId, BiConsumer<T, Long> setId, Supplier<T> create) {
            this.table = table;
            this.type = type;
            this.getId = getId;
            this.setId = setId;
            this.create = create;
        }

        Long id(Object o) {
            return getId.apply(type.cast(o));
        }
    }

    /** In the order they are written and read. */
    static final List<Kind<?>> KINDS = List.of(
            new Kind<>("authorities", Authority.class, Authority::getId, Authority::setId, Authority::new),
            new Kind<>("competitions", Competition.class, Competition::getId, Competition::setId, Competition::new),
            new Kind<>("editions", CompetitionEdition.class, CompetitionEdition::getId, CompetitionEdition::setId,
                    CompetitionEdition::new),
            new Kind<>("leagues", League.class, League::getId, League::setId, League::new),
            new Kind<>("clubs", Club.class, Club::getId, Club::setId, Club::new),
            new Kind<>("persons", Person.class, Person::getId, Person::setId, Person::new),
            new Kind<>("players", Player.class, Player::getId, Player::setId, Player::new),
            new Kind<>("matches", Match.class, Match::getId, Match::setId, Match::new));

    // ------------------------------------------------------------------------------------------------ writing

    /**
     * The save as pretty-printed standard JSON, for tests and for reading a save by eye; the same text the save wrote
     * before SAVE-ENCODE. The game itself saves through {@link #encodeTo} (compact, straight into the file).
     *
     * @param saveName the name the player gave the save (shown in the load list)
     * @return the save as pretty-printed standard JSON
     */
    public static String encode(SaveGame game, String saveName, LocalDateTime savedAt) {
        StringWriter out = new StringWriter();
        encodeTo(game, saveName, savedAt, new PrettyJsonWriter(out)); // SAVE-ENCODE: printed as it streams, no tree
        return out.toString();
    }

    /** SAVE-ENCODE: @return the save as compact standard JSON (one line; loads as the pretty text does) */
    public static String encodeCompact(SaveGame game, String saveName, LocalDateTime savedAt) {
        StringWriter out = new StringWriter();
        encodeTo(game, saveName, savedAt, out);
        return out.toString();
    }

    /**
     * SAVE-ENCODE: writes the save as compact standard JSON into {@code out} as it goes (the save file streams it
     * straight into its gzip), never holding the whole text or a parsed tree of it. The caller closes {@code out};
     * it is flushed. An I/O failure of {@code out} comes out as an {@link java.io.UncheckedIOException}.
     *
     * @param saveName the name the player gave the save (shown in the load list)
     */
    public static void encodeTo(SaveGame game, String saveName, LocalDateTime savedAt, Writer out) {
        prepare(game);
        encodePreparedTo(game, saveName, savedAt, out, key -> { });
    }

    /** FIX-SAVE-HANG-a: the step keys {@link #encodePreparedTo} reports, in order (the progress bar's steps) */
    public static List<String> encodeStepKeys() {
        List<String> keys = new ArrayList<>();
        keys.add("save_step_gathering");
        keys.add("save_step_game");
        for (Kind<?> kind : KINDS) {
            keys.add("save_step_" + kind.table);
        }
        return keys;
    }

    /**
     * FIX-SAVE-HANG-a: the first part of {@link #encodeTo}, the only one that changes the live game (the fill-ups and
     * the pruning that make save -> load -> save identical). Run on the thread that owns the game (the render thread)
     * before {@link #encodePreparedTo} goes to a worker, so a screen drawn meanwhile never sees a list change.
     */
    public static void prepare(SaveGame game) {
        // FIX-06: the same current-country fill-up the load does (PT-E01), so save -> load -> save is identical
        SaveDefaults.fillCurrentCountry(game.getAllPersons());
        // SAVE-02: old report letters, old replays and thinned attribute snapshots go, on the live game too
        SavePruning.beforeSave(game);
        // ECO-05: every club keeps its books in a money (the player's and the AI's, D31)
        com.rndmodgames.futtoboru.engine.finances.BookMoney.assign(game.getAllClubs(), game.getGameDate());
        // MGR-03b: the same latch and titles the load gives, so save -> load -> save is identical
        com.rndmodgames.futtoboru.engine.club.TopPost.ensure(game);
    }

    /**
     * FIX-SAVE-HANG-a: the second part of {@link #encodeTo}, after {@link #prepare}: it reads the game, so it may run on
     * a save worker while the world is frozen. {@code step} hears each of {@link #encodeStepKeys()} as it begins.
     */
    public static void encodePreparedTo(SaveGame game, String saveName, LocalDateTime savedAt, Writer out,
            java.util.function.Consumer<String> step) {
        step.accept("save_step_gathering");
        Writing w = collect(game);
        Json json = w.json;

        // pass 2: the file
        json.setWriter(out);
        json.writeObjectStart();
        json.writeValue(SAVE_VERSION_FIELD, SAVE_VERSION);
        json.writeValue("gameVersion", BuildInfo.getVersion());
        GameData data = DatabaseLoader.getInstance().getGameData();
        json.writeValue("dataVersion", data != null ? data.getDataVersion() : 0);
        json.writeArrayStart("packs");
        if (data != null) {
            for (Map.Entry<String, int[]> p : data.getPackVersions().entrySet()) {
                json.writeObjectStart();
                json.writeValue("id", p.getKey());
                json.writeValue("version", p.getValue()[0]);
                json.writeValue("dataVersion", p.getValue()[1]);
                json.writeObjectEnd();
            }
        }
        json.writeArrayEnd();
        json.writeValue("savedAt", savedAt.withNano(0).toString());
        writeSummary(json, game, saveName);
        step.accept("save_step_game");
        json.writeObjectStart("game");
        json.writeFields(game);
        json.writeObjectEnd();
        for (Kind<?> kind : KINDS) {
            step.accept("save_step_" + kind.table);
            json.writeArrayStart(kind.table);
            for (Object o : w.tables.get(kind).values()) {
                json.writeObjectStart();
                json.writeFields(o);
                json.writeObjectEnd();
            }
            json.writeArrayEnd();
        }
        json.writeObjectEnd();
        // ECO-06 + ECO-11: the books and the contract terms are in each club's money in memory and in the save alike
        try {
            out.flush();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Pass 1 of {@link #encode}: every game object reachable from the game, found by writing to nowhere. */
    private static Writing collect(SaveGame game) {
        Writing w = new Writing(game);
        Json json = w.json;
        json.setWriter(Writer.nullWriter());
        json.writeObjectStart();
        json.writeFields(game);
        json.writeObjectEnd();
        while (!w.pending.isEmpty()) {
            json.setWriter(Writer.nullWriter());
            json.writeObjectStart();
            json.writeFields(w.pending.poll());
            json.writeObjectEnd();
        }
        return w;
    }

    /**
     * FIX-CLUBREF (D31): every decode rebuilds the one shared database and binds its lookups ({@code getClubByDataId},
     * {@code getClubById}, {@code getPersonByDataId}, the competitions) to the game it decoded. A caller that goes on
     * with another game after a decode (a load that failed half way, a save/load equality check that keeps playing
     * the live game) calls this, so the lookups hand out that game's own objects again, as after its own load: else a
     * founding, a cup draw or a signing that resolves a club through the database stores the decoded copy and the
     * game splits in two (FIX-SOAK175: the Irish League listed a Linfield whose table never moved).
     */
    public static void rebind(SaveGame game) {
        if (game == null) {
            return;
        }
        if (game.getSeed() != null) {
            DatabaseLoader.setRandom(RandomSource.seeded(game.getSeed()).fork("database"));
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        DatabaseLoader.chooseStartSeason(game.getGameStartDate() != null && data != null
                ? DatabaseLoader.startSeasonOf(data, game.getGameStartDate()) : null);
        DatabaseLoader.rebuild();
        Writing w = collect(game);
        DatabaseLoader.getInstance().bindGame(w.all(Club.class), w.all(Person.class), w.all(Competition.class),
                game.getMainAuthority());
    }

    /** UXP-25: the player's post at the club in the era's words, null when it cannot be worked out (never blocks a save) */
    private static String roleWord(SaveGame game, Club club) {
        try {
            String word = com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(game, club);
            return word == null || word.isBlank() ? null : word;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void writeSummary(Json json, SaveGame game, String saveName) {
        json.writeObjectStart("summary");
        json.writeValue("name", saveName);
        Person owner = game.getOwner();
        if (owner != null) {
            json.writeValue("managerId", owner.getId());
            json.writeValue("managerDataId", owner.getDataId());
            json.writeValue("manager", ((owner.getName() == null ? "" : owner.getName()) + " "
                    + (owner.getLastname() == null ? "" : owner.getLastname())).trim());
        }
        Club club = game.getCurrentClub();
        if (club != null) {
            json.writeValue("club", club.getName());
            json.writeValue("clubDataId", club.getDataId());
            String role = roleWord(game, club);
            if (role != null) {
                json.writeValue("role", role); // UXP-25: optional header field, no save version change
            }
        }
        if (game.getGameDate() != null) {
            json.writeValue("gameDate", game.getGameDate().toString());
            LocalDateTime d = game.getGameDate();
            json.writeValue("season", SeasonWindow.label(d.toLocalDate(), java.time.Month.JULY)); // same text, no machine locale
        }
        writePosition(json, game, club);
        // POLISH-01: the world seed for the load list, and whether it was typed at New Career (optional fields)
        if (game.getSeed() != null) {
            json.writeValue("seed", game.getSeed());
            if (com.rndmodgames.futtoboru.system.newgame.WorldOptions.seedTyped(game)) {
                json.writeValue("seedTyped", true);
            }
        }
        json.writeObjectEnd();
    }

    /** F-22: the club's league position for the load list; skipped when it can't be worked out. */
    private static void writePosition(Json json, SaveGame game, Club club) {
        try {
            // QOL2-U3: the league as the committee and the Home table find it (the club's own field can be empty)
            com.rndmodgames.futtoboru.data.League league = club == null ? null
                    : com.rndmodgames.futtoboru.engine.committee.CommitteeManager.leagueOf(game, club);
            if (league == null) {
                return;
            }
            java.util.List<Club> table = new com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager()
                    .calculateStandings(league);
            int at = table.indexOf(club);
            if (at >= 0) {
                json.writeValue("position", at + 1);
                json.writeValue("leagueSize", table.size());
                json.writeValue("played", club.getMatchesPlayed() != null ? club.getMatchesPlayed() : 0);
            }
        } catch (RuntimeException e) {
            com.rndmodgames.futtoboru.system.Log.warn(com.rndmodgames.futtoboru.system.Log.SYSTEM_INIT, "SaveCodec",
                    "no league position for the save header: " + e);
        }
    }

    /** State of one encode: the Json with its serializers and the game objects found, per table, by id. */
    static final class Writing {
        final SaveGame game;
        final Json json = baseJson();
        final Map<Kind<?>, Map<Long, Object>> tables = new LinkedHashMap<>();
        final Map<Object, Boolean> seen = new IdentityHashMap<>();
        final Deque<Object> pending = new ArrayDeque<>();

        Writing(SaveGame game) {
            this.game = game;
            for (Kind<?> kind : KINDS) {
                tables.put(kind, new TreeMap<>());
                register(kind);
            }
            json.setSerializer(Country.class, new StaticRef<>(Country::getDataId, (id -> DatabaseLoader.getInstance().getCountryByDataId(id)), "country"));
            json.setSerializer(Continent.class, new StaticRef<>(Continent::getDataId, (id -> DatabaseLoader.getInstance().getContinentByDataId(id)), "continent"));
            json.setSerializer(Profession.class, new StaticRef<>(Profession::getDataId, (id -> DatabaseLoader.getInstance().getProfessionByDataId(id)), "profession"));
            json.setSerializer(PlayerProfession.class, new StaticRef<>(PlayerProfession::getDataId,
                    (id -> DatabaseLoader.getInstance().getPlayerProfessionByDataId(id)), "occupation"));
            json.setSerializer(Stadium.class, new StadiumSerializer(null));
            json.setSerializer(BasicScript.class, new ScriptSerializer(null));
        }

        private <T> void register(Kind<T> kind) {
            json.setSerializer(kind.type, new Json.Serializer<T>() {
                @Override
                public void write(Json j, T o, @SuppressWarnings("rawtypes") Class knownType) {
                    raw(j, reference(kind, o));
                }

                @Override
                public T read(Json j, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
                    throw new IllegalStateException("write only");
                }
            });
        }

        /** @return the id written for a game object, finding it on the way (an object without id gets one) */
        <T> Long reference(Kind<T> kind, T o) {
            if (seen.put(o, Boolean.TRUE) == null) {
                Long id = kind.getId.apply(o);
                if (id == null) {
                    id = game.getIdAllocator().nextId();
                    kind.setId.accept(o, id);
                }
                Object prev = tables.get(kind).putIfAbsent(id, o);
                if (prev != null) {
                    // two objects with one id would become one on load; keep the first, report the second
                    com.rndmodgames.futtoboru.system.Log.error(
                            com.rndmodgames.futtoboru.system.Log.SYSTEM_INIT, "SaveCodec",
                            "two " + kind.type.getSimpleName() + " objects share id " + id + "; only the first is saved");
                } else {
                    pending.add(o);
                }
            }
            return kind.getId.apply(o);
        }

        @SuppressWarnings("unchecked")
        <T> List<T> all(Class<T> type) {
            for (Kind<?> kind : KINDS) {
                if (kind.type == type) {
                    return new ArrayList<>((java.util.Collection<T>) tables.get(kind).values());
                }
            }
            return Collections.emptyList();
        }
    }

    // ------------------------------------------------------------------------------------------------ reading

    /**
     * Reads a save. Rebuilds the database objects from the game data first (so no object of an earlier game is left
     * in the lookups), then binds the lookups to the loaded game. Never throws.
     */
    public static LoadResult decode(String text) {
        return build(parse(text));
    }

    /**
     * PT1-13b: a save's text parsed, checked and migrated, not yet built into a game. Made by {@link #parse} (any
     * thread: it only reads the game data, never rebuilds the database), built by {@link #build} (render thread).
     */
    public static final class Parsed {
        private final JsonValue root;
        private final LoadResult failure;
        /** SAVE-RED: the version the file was written with (before any migration) */
        private final int fileVersion;

        private Parsed(JsonValue root, LoadResult failure) {
            this(root, failure, SAVE_VERSION);
        }

        private Parsed(JsonValue root, LoadResult failure, int fileVersion) {
            this.root = root;
            this.failure = failure;
            this.fileVersion = fileVersion;
        }

        /** True when the text cannot become a game (unreadable, older or newer version); build says why. */
        public boolean failed() {
            return failure != null;
        }
    }

    /** PT1-13b: the first part of {@link #decode}; safe off the render thread (no database rebuild). */
    public static Parsed parse(String text) {
        JsonValue root;
        try {
            root = new JsonReader().parse(text);
        } catch (SerializationException | IllegalArgumentException e) {
            return new Parsed(null, LoadResult.failed(LoadResult.Status.UNREADABLE, UNREADABLE_MESSAGE));
        }
        if (root == null || !root.isObject()) {
            return new Parsed(null, LoadResult.failed(LoadResult.Status.UNREADABLE, UNREADABLE_MESSAGE));
        }
        JsonValue sv = root.get(SAVE_VERSION_FIELD);
        if (sv == null || !sv.isLong()) {
            return new Parsed(null, LoadResult.failed(LoadResult.Status.OLDER_VERSION, OLDER_VERSION_MESSAGE));
        }
        int version = sv.asInt();
        if (version > SAVE_VERSION) {
            return new Parsed(null, LoadResult.failed(LoadResult.Status.NEWER_VERSION, NEWER_VERSION_MESSAGE));
        }
        if (version < SAVE_VERSION) {
            root = SaveMigrations.migrate(root, version, SAVE_VERSION);
            if (root == null) {
                return new Parsed(null, LoadResult.failed(LoadResult.Status.OLDER_VERSION, OLDER_VERSION_MESSAGE));
            }
        }
        // MOD-01b: a save made with a data pack that is not installed now cannot be built (its clubs, men and
        // seasons would be missing): a clear message instead
        GameData data = DatabaseLoader.getInstance().getGameData();
        List<String> missing = missingPacks(root, data != null ? data.getPacks() : java.util.Collections.emptyList());
        if (!missing.isEmpty()) {
            return new Parsed(null, LoadResult.missingPacks(missing, MISSING_PACK_MESSAGE + String.join(", ", missing)),
                    version);
        }
        return new Parsed(root, null, version);
    }

    /**
     * MOD-01b: the pack ids of the save's header ({@code packs[].id}) that are not in {@code installed} (compared
     * ignoring case), in the header's order. A save without a pack list (or with an unreadable one) misses nothing.
     */
    public static List<String> missingPacks(JsonValue root, java.util.Collection<String> installed) {
        List<String> out = new ArrayList<>();
        JsonValue packs = root == null ? null : root.get("packs");
        if (packs == null || !packs.isArray()) {
            return out;
        }
        java.util.Set<String> have = new java.util.HashSet<>();
        for (String p : installed) {
            have.add(p.toLowerCase(java.util.Locale.ROOT));
        }
        for (JsonValue p = packs.child; p != null; p = p.next) {
            String id = p.isObject() ? p.getString("id", null) : null;
            if (id != null && !have.contains(id.toLowerCase(java.util.Locale.ROOT)) && !out.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /**
     * START-89: the declared start season the saved game started in (its {@code game.gameStartDate}), or null (the
     * default start season: every save made before START-89 started in 1888-89).
     */
    static String startSeasonOf(JsonValue root) {
        JsonValue game = root == null ? null : root.get("game");
        String start = game == null ? null : game.getString("gameStartDate", null);
        if (start == null) {
            return null;
        }
        try {
            GameData data = DatabaseLoader.getInstance().getGameData();
            return DatabaseLoader.startSeasonOf(data, java.time.LocalDateTime.parse(start));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * PT1-13b: the second part of {@link #decode} (render thread): the database rebuilt from the game's seed, the
     * game read and bound to it. Never throws.
     */
    public static LoadResult build(Parsed parsed) {
        if (parsed.failure != null) {
            return parsed.failure;
        }
        JsonValue root = parsed.root;
        try {
            // the database is rebuilt from the game's own seed (P2-0), as it was when the game started
            JsonValue seed = root.has("game") ? root.get("game").get("seed") : null;
            if (seed != null && seed.isLong()) {
                DatabaseLoader.setRandom(RandomSource.seeded(seed.asLong()).fork("database"));
            }
            // START-89: the database is built for the season the game started in (1888-89 when the save says none)
            DatabaseLoader.chooseStartSeason(startSeasonOf(root));
            DatabaseLoader.rebuild();
            // ECO-06 + ECO-11: the books and the contract terms stay in each club's money (no conversion)
            LoadResult result = new Reading(root).read();
            if (result.isLoaded() && result.getGame() != null) {
                // POL-03: letters have their own id counter (optional field, no version bump); an older save starts it
                // above every letter it holds, first, before any load step below writes a letter
                result.getGame().reserveLetterIds();
                // E-01b:a player the save and the data give no position (e.g. moved in the data since) gets the
                // slot his squad is shortest of
                com.rndmodgames.futtoboru.system.generators.PositionAssigner.fillMissing(
                        result.getGame().getAllClubs(), "loaded save");
                // G-04: an engagement saved before G-04 gets its season, its 30 April end and no summer pay (no
                // format change: the new contract fields are optional)
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.deriveOldContracts(result.getGame());
                // R-11a: a person the save gives no languages (no seed to migrate with) gets them as a new game would
                com.rndmodgames.futtoboru.system.generators.LanguageGenerator.fillMissing(
                        result.getGame().getAllPersons(), DatabaseLoader.getInstance().getLanguageData(),
                        DatabaseLoader.getInstance().getGameData(), DatabaseLoader.getRandom());
                // PT-E01: a person an older save gave no country gets his club's (else england)
                SaveDefaults.fillMissingCountry(result.getGame().getAllPersons(),
                        id -> DatabaseLoader.getInstance().getClubById(id),
                        DatabaseLoader.getInstance().getCountryByDataId("england"));
                // PT-B01: a draw message read in the inbox is no longer mandatory
                SaveDefaults.clearReadMandatoryDraws(result.getGame().getAllMessages());
                // STANDS-ALL (D31): a save from before GRD-VIS has finished works but none on the ground; draw them
                com.rndmodgames.futtoboru.engine.grounds.GroundWorks.backfillBuilt(result.getGame());
                // E06-FLIP (D53 C-6): a career from before the ECS default plays on it from its next match, with a letter;
                // SAVE-RED: only a save written before it (version < 5), so a newer save loads and saves back unchanged
                if (parsed.fileVersion < ENGINE_SWITCH_BEFORE) {
                    com.rndmodgames.futtoboru.engine.simulation.EngineSwitch.onLoad(result.getGame());
                }
                // R-09 + R-03: a save made before them gets its trainers, secretaries and pools as on its day
                // (optional fields, no format change), from the game's own root source
                SaveGame loaded = result.getGame();
                // C2-05a: a league saved before League.pyramidId gets the pyramid its data id says (additive)
                com.rndmodgames.futtoboru.engine.season.Leagues.fillPyramids(loaded);
                // R-04 (SAVE-FIX-062): only a save from before live perception tracking is counted from its played
                // matches on load; a current save already tracks knowledge, so counting it here would flip
                // knowledgeCounted and make the next save differ (the load must be idempotent)
                if (parsed.fileVersion < KNOWLEDGE_BACKFILL_BEFORE) {
                    com.rndmodgames.futtoboru.engine.recruitment.Perception.ensure(loaded);
                }
                // TRF-03: an old save's single SFA flag becomes one SFA bar on the man (optional field, no version bump)
                com.rndmodgames.futtoboru.engine.recruitment.Bars.migrate(loaded);
                // RG-3a: a man an older save gives no ceiling gets one from his ability and age (optional field, no
                // dice, no version bump; a current save has them all, so the load stays idempotent)
                com.rndmodgames.futtoboru.engine.season.Ceiling.backfill(loaded);
                // CAREER-02: a career from before the fame log is not stuck at 50
                if (parsed.fileVersion < FAME_BACKFILL_BEFORE) {
                    com.rndmodgames.futtoboru.engine.jobs.SecretaryFame.backfill(loaded);
                }
                // FIX-ECORATE: the pound rate is read on the loaded game's day
                com.rndmodgames.futtoboru.engine.finances.BookMoney.useDay(
                        loaded.getGameDate() == null ? null : loaded.getGameDate().toLocalDate());
                // CLUB-ARRIVALS: a save from before arrivals takes in the clubs formed since its start, one paper item
                // (a save the day loop kept up to date has none: the load stays idempotent)
                if (loaded.getSeed() != null && loaded.getGameDate() != null) {
                    com.rndmodgames.futtoboru.engine.season.ClubArrivals.catchUp(
                            new com.rndmodgames.futtoboru.engine.season.ClubArrivals.Context(loaded,
                                    DatabaseLoader.getInstance(), RandomSource.seeded(loaded.getSeed()),
                                    com.rndmodgames.futtoboru.engine.season.ClubArrivals.intoGame(loaded)));
                    // ARG67-04: a save made before its data had regional pyramids gains their full divisions (their
                    // clubs arrive, a creation script makes each league for its next season); a save that has them,
                    // and every save while the data has no regional pyramid, is left as it was
                    com.rndmodgames.futtoboru.engine.season.RegionalLeagues.joinOnLoad(loaded,
                            DatabaseLoader.getInstance(), RandomSource.seeded(loaded.getSeed()).fork("regional-join"));
                }
                // ECO-05: a club the save gives no book money (none should: the v9 step tags them) gets its country's.
                // FIX-REDDEV: after the arrivals, so a club the catch-up just took in opens its books on the loaded
                // day as the save would (before, it kept pounds until the next save opened them on that day)
                com.rndmodgames.futtoboru.engine.finances.BookMoney.assign(loaded.getAllClubs(), loaded.getGameDate());
                // MGR-03b: an older save's manager becomes a secretary-manager, every club latches its rung and every
                // top post gets his title (a current save has them already: the load stays idempotent); FIX-REDDEV:
                // after the arrivals too, as the save does
                com.rndmodgames.futtoboru.engine.club.TopPost.ensure(loaded);
                if (loaded.getCandidatePoolSeason() == null && loaded.getSeed() != null
                        && loaded.getGameDate() != null) {
                    com.rndmodgames.futtoboru.engine.recruitment.Recruitment.afterDay(loaded, loaded.getGameDate(),
                            RandomSource.seeded(loaded.getSeed()));
                }
                // RG-4 (last, once the world is complete): a save from before the regen pool (v11 or older) gets its source A profiles from the world it
                // holds; a current save has its pool (even an empty one), so the load stays idempotent. RG-6 (D31): a
                // current save without one (a hand-built game) is left as saved, so save-load-save is stable
                if (parsed.fileVersion < REGEN_POOL_BEFORE) {
                    com.rndmodgames.futtoboru.engine.regen.RegenProfiles.ensure(loaded,
                            DatabaseLoader.getInstance().getGameData());
                }
                // SUCC-05 (D83): a save from before families (v13 or older) gets its owner's family, seeded; a current
                // save has its own (or none drawn yet), so the load stays idempotent
                if (parsed.fileVersion < FAMILY_BACKFILL_BEFORE) {
                    com.rndmodgames.futtoboru.engine.career.FamilyLife.backfill(loaded);
                }
                // NAT-08 (Q-8): a save from before saved tournaments (v14 or older) keeps the seeded model for an
                // edition under way on its day; the next editions are played from their fixtures
                if (parsed.fileVersion < TOURNAMENT_STATE_BEFORE) {
                    com.rndmodgames.futtoboru.engine.internationals.TournamentState.legacy(loaded,
                            DatabaseLoader.getInstance().getGameData());
                }
            }
            return result;
        } catch (RuntimeException e) {
            com.rndmodgames.futtoboru.system.Log.error(
                    com.rndmodgames.futtoboru.system.Log.SYSTEM_INIT, "SaveCodec",
                    "save could not be read: " + e);
            return LoadResult.failed(LoadResult.Status.UNREADABLE, UNREADABLE_MESSAGE);
        }
    }

    /** State of one decode: one object per table entry, the problems found. */
    static final class Reading {
        final JsonValue root;
        final Json json = baseJson();
        final Map<Kind<?>, Map<Long, Object>> tables = new LinkedHashMap<>();
        final List<String> problems = new ArrayList<>();

        Reading(JsonValue root) {
            this.root = root;
            for (Kind<?> kind : KINDS) {
                tables.put(kind, new HashMap<>());
                register(kind);
            }
            json.setSerializer(Country.class, new StaticRef<>(Country::getDataId, (id -> DatabaseLoader.getInstance().getCountryByDataId(id)), "country", problems));
            json.setSerializer(Continent.class, new StaticRef<>(Continent::getDataId, (id -> DatabaseLoader.getInstance().getContinentByDataId(id)), "continent", problems));
            json.setSerializer(Profession.class, new StaticRef<>(Profession::getDataId, (id -> DatabaseLoader.getInstance().getProfessionByDataId(id)), "profession", problems));
            json.setSerializer(PlayerProfession.class, new StaticRef<>(PlayerProfession::getDataId,
                    (id -> DatabaseLoader.getInstance().getPlayerProfessionByDataId(id)), "occupation", problems));
            json.setSerializer(Stadium.class, new StadiumSerializer(problems));
            json.setSerializer(BasicScript.class, new ScriptSerializer(problems));
        }

        private <T> void register(Kind<T> kind) {
            json.setSerializer(kind.type, new Json.Serializer<T>() {
                @Override
                public void write(Json j, T o, @SuppressWarnings("rawtypes") Class knownType) {
                    throw new IllegalStateException("read only");
                }

                @Override
                public T read(Json j, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
                    if (v == null || v.isNull()) {
                        return null;
                    }
                    if (!v.isLong()) {
                        problems.add(kind.type.getSimpleName() + " reference `" + v + "` is not an id");
                        return null;
                    }
                    Object o = tables.get(kind).get(v.asLong());
                    if (o == null) {
                        problems.add(kind.type.getSimpleName() + " " + v.asLong() + " is referenced but not saved");
                    }
                    return kind.type.cast(o);
                }
            });
        }

        LoadResult read() {
            // every table entry becomes one object before any field is read: references resolve to it
            for (Kind<?> kind : KINDS) {
                JsonValue list = root.get(kind.table);
                for (JsonValue e = list == null ? null : list.child; e != null; e = e.next) {
                    JsonValue id = e.get("id");
                    if (id == null || !id.isLong()) {
                        problems.add(kind.table + ": an entry has no id, left out");
                        continue;
                    }
                    if (tables.get(kind).containsKey(id.asLong())) {
                        problems.add(kind.table + ": id " + id.asLong() + " is saved twice, the second is left out");
                        continue;
                    }
                    tables.get(kind).put(id.asLong(), create(kind, id.asLong()));
                }
            }
            for (Kind<?> kind : KINDS) {
                JsonValue list = root.get(kind.table);
                for (JsonValue e = list == null ? null : list.child; e != null; e = e.next) {
                    JsonValue id = e.get("id");
                    Object o = id != null && id.isLong() ? tables.get(kind).get(id.asLong()) : null;
                    if (o != null && kind.id(o) == id.asLong()) {
                        json.readFields(o, e);
                    }
                }
            }
            SaveGame game = new SaveGame();
            JsonValue g = root.get("game");
            if (g == null || !g.isObject()) {
                return LoadResult.failed(LoadResult.Status.UNREADABLE, UNREADABLE_MESSAGE);
            }
            json.readFields(game, g);

            SaveLinks.afterLoad(game, this);
            return new LoadResult(LoadResult.Status.OK, game, null, problems);
        }

        private static <T> T create(Kind<T> kind, long id) {
            T o = kind.create.get();
            kind.setId.accept(o, id);
            return o;
        }

        @SuppressWarnings("unchecked")
        <T> List<T> all(Class<T> type) {
            for (Kind<?> kind : KINDS) {
                if (kind.type == type) {
                    return new ArrayList<>((java.util.Collection<T>) tables.get(kind).values());
                }
            }
            return Collections.emptyList();
        }
    }

    // ------------------------------------------------------------------------------------------- serializers

    /** Writes a bare value (a number, a text or null) where the Json expects one. */
    static void raw(Json json, Object value) {
        try {
            json.getWriter().value(value);
        } catch (java.io.IOException e) {
            throw new SerializationException(e);
        }
    }

    /** The Json both directions start from: standard JSON, unknown fields ignored, compact dates and amounts. */
    static Json baseJson() {
        Json json = new Json(OutputType.json);
        json.setIgnoreUnknownFields(true);
        json.setSerializer(LocalDateTime.class, new Json.Serializer<LocalDateTime>() {
            @Override
            public void write(Json j, LocalDateTime d, @SuppressWarnings("rawtypes") Class knownType) {
                raw(j, d.toString());
            }

            @Override
            public LocalDateTime read(Json j, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
                if (v == null || v.isNull()) {
                    return null;
                }
                return LocalDateTime.parse(v.isObject() ? v.getString("value") : v.asString());
            }
        });
        // LD-11: a day (DetailChange, DetailUpgrade, Tour) as "1894-03-01"; it had no serializer, so a save holding one
        // could be written but not read back (LocalDate has no no-arg constructor). An object written before this
        // (its year, month, day fields) still reads.
        json.setSerializer(java.time.LocalDate.class, new Json.Serializer<java.time.LocalDate>() {
            @Override
            public void write(Json j, java.time.LocalDate d, @SuppressWarnings("rawtypes") Class knownType) {
                raw(j, d.toString());
            }

            @Override
            public java.time.LocalDate read(Json j, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
                if (v == null || v.isNull()) {
                    return null;
                }
                if (v.isObject()) {
                    return v.has("value") ? java.time.LocalDate.parse(v.getString("value"))
                            : java.time.LocalDate.of(v.getInt("year"), v.getInt("month"), v.getInt("day"));
                }
                return java.time.LocalDate.parse(v.asString());
            }
        });
        json.setSerializer(BigDecimal.class, new Json.Serializer<BigDecimal>() {
            @Override
            public void write(Json j, BigDecimal n, @SuppressWarnings("rawtypes") Class knownType) {
                raw(j, n.toPlainString());
            }

            @Override
            public BigDecimal read(Json j, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
                if (v == null || v.isNull()) {
                    return null;
                }
                return new BigDecimal(v.isObject() ? v.getString("value") : v.asString());
            }
        });
        return json;
    }

    /** Static data: written as its data id, read back as the database's object (aliases followed). */
    static final class StaticRef<T> implements Json.Serializer<T> {
        private final Function<T, String> dataId;
        private final Function<String, T> lookup;
        private final String what;
        private final List<String> problems;

        StaticRef(Function<T, String> dataId, Function<String, T> lookup, String what) {
            this(dataId, lookup, what, null);
        }

        StaticRef(Function<T, String> dataId, Function<String, T> lookup, String what, List<String> problems) {
            this.dataId = dataId;
            this.lookup = lookup;
            this.what = what;
            this.problems = problems;
        }

        @Override
        public void write(Json json, T o, @SuppressWarnings("rawtypes") Class knownType) {
            raw(json, dataId.apply(o));
        }

        @Override
        public T read(Json json, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
            if (v == null || v.isNull()) {
                return null;
            }
            T o = v.isString() ? lookup.apply(v.asString()) : null;
            if (o == null && problems != null) {
                problems.add("unknown " + what + " `" + v.asString() + "` (not in the game data any more)");
            }
            return o;
        }
    }

    /**
     * A club's ground: its facts (name, opening year, description, source) come from the data by data id; what can
     * change in a game (capacity, value, ownership, rent, owner) is saved.
     */
    static final class StadiumSerializer implements Json.Serializer<Stadium> {
        private final List<String> problems;

        StadiumSerializer(List<String> problems) {
            this.problems = problems;
        }

        @Override
        public void write(Json json, Stadium s, @SuppressWarnings("rawtypes") Class knownType) {
            json.writeObjectStart();
            json.writeValue("id", s.getId());
            json.writeValue("dataId", s.getDataId());
            if (s.getDataId() == null) {
                json.writeValue("name", s.getName());
                json.writeValue("fullname", s.getFullname());
                json.writeValue("nickname", s.getNickname());
                json.writeValue("builtYear", s.getBuiltYear());
                json.writeValue("description", s.getDescription());
                json.writeValue("urlSource", s.getUrlSource());
            }
            json.writeValue("clubOwnerId", s.getClubOwnerId());
            json.writeValue("capacity", s.getCapacity());
            json.writeValue("value", s.getValue(), BigDecimal.class);
            json.writeValue("landValue", s.getLandValue(), BigDecimal.class);
            json.writeValue("owned", s.isOwned());
            json.writeValue("annualRent", s.getAnnualRent(), BigDecimal.class);
            if (!s.getBuilt().isEmpty()) { // GRD-VIS: optional, absent in old saves
                json.writeArrayStart("built");
                for (com.rndmodgames.futtoboru.data.GroundBuilt b : s.getBuilt()) {
                    json.writeObjectStart();
                    json.writeValue("kind", b.getKind());
                    json.writeValue("side", b.getSide());
                    json.writeValue("year", b.getYear());
                    json.writeValue("places", b.getPlaces());
                    json.writeObjectEnd();
                }
                json.writeArrayEnd();
            }
            if (s.getTurf() != null) { // WEAR-01: optional, absent on a fresh ground and in old saves
                json.writeArrayStart("turf");
                for (float w : s.getTurf()) {
                    json.writeValue(Math.round(w * 1000f) / 1000f);
                }
                json.writeArrayEnd();
            }
            json.writeObjectEnd();
        }

        @Override
        public Stadium read(Json json, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
            if (v == null || v.isNull()) {
                return null;
            }
            Stadium s = new Stadium();
            s.setId(v.has("id") && !v.get("id").isNull() ? v.getLong("id") : null);
            String dataId = v.getString("dataId", null);
            s.setDataId(dataId);
            if (dataId != null) {
                GameData data = DatabaseLoader.getInstance().getGameData();
                DataRecord g = data != null ? data.get(GameData.GROUND, dataId) : null;
                if (g != null) {
                    s.setName(g.str("name"));
                    s.setBuiltYear(g.integer("opened"));
                    s.setDescription(g.str("description"));
                    s.setUrlSource(g.first("sources"));
                } else {
                    s.setName(dataId);
                    if (problems != null) {
                        problems.add("unknown ground `" + dataId + "` (not in the game data any more)");
                    }
                }
            } else {
                s.setName(v.getString("name", null));
                s.setFullname(v.getString("fullname", null));
                s.setNickname(v.getString("nickname", null));
                s.setBuiltYear(v.has("builtYear") && !v.get("builtYear").isNull() ? v.getInt("builtYear") : null);
                s.setDescription(v.getString("description", null));
                s.setUrlSource(v.getString("urlSource", null));
            }
            s.setClubOwnerId(v.has("clubOwnerId") && !v.get("clubOwnerId").isNull() ? v.getLong("clubOwnerId") : null);
            s.setCapacity(v.has("capacity") && !v.get("capacity").isNull() ? v.getInt("capacity") : null);
            s.setValue(json.readValue(BigDecimal.class, v.get("value")));
            s.setLandValue(json.readValue(BigDecimal.class, v.get("landValue")));
            s.setOwned(v.getBoolean("owned", false));
            s.setAnnualRent(json.readValue(BigDecimal.class, v.get("annualRent")));
            JsonValue built = v.get("built");
            if (built != null && built.isArray()) {
                for (JsonValue b = built.child; b != null; b = b.next) {
                    s.getBuilt().add(new com.rndmodgames.futtoboru.data.GroundBuilt(b.getString("kind", null),
                            b.getString("side", null), b.getInt("year", 0), b.getInt("places", 0)));
                }
            }
            JsonValue turf = v.get("turf");
            if (turf != null && turf.isArray() && turf.size == com.rndmodgames.futtoboru.engine.grounds.Turf.CELLS) {
                s.setTurf(turf.asFloatArray());
            }
            return s;
        }
    }

    /**
     * A script: its fields plus its values, each with its type (a value of type Object would lose it in JSON: club
     * ids would come back as floats, dates as text).
     */
    static final class ScriptSerializer implements Json.Serializer<BasicScript> {
        private final List<String> problems;

        ScriptSerializer(List<String> problems) {
            this.problems = problems;
        }

        @Override
        public void write(Json json, BasicScript s, @SuppressWarnings("rawtypes") Class knownType) {
            json.writeObjectStart();
            json.writeValue("id", s.getId());
            json.writeValue("name", s.getName());
            json.writeValue("description", s.getDescription());
            json.writeValue("scriptType", s.getScriptType());
            json.writeValue("executionTime", s.getExecutionTime(), LocalDateTime.class);
            json.writeValue("isExecuted", s.getIsExecuted());
            json.writeObjectStart("values");
            for (Map.Entry<String, Object> e : new TreeMap<>(s.getScriptValues()).entrySet()) {
                json.writeObjectStart(e.getKey());
                Object x = e.getValue();
                if (x == null) {
                    json.writeValue("t", "null");
                } else if (x instanceof Long) {
                    json.writeValue("t", "long");
                    json.writeValue("v", x, Long.class);
                } else if (x instanceof Integer) {
                    json.writeValue("t", "int");
                    json.writeValue("v", x, Integer.class);
                } else if (x instanceof Boolean) {
                    json.writeValue("t", "bool");
                    json.writeValue("v", x, Boolean.class);
                } else if (x instanceof LocalDateTime) {
                    json.writeValue("t", "date");
                    json.writeValue("v", x.toString());
                } else if (x instanceof Array) {
                    json.writeValue("t", "longs");
                    json.writeArrayStart("v");
                    for (Object item : (Array<?>) x) {
                        raw(json, item instanceof Number ? ((Number) item).longValue() : null);
                    }
                    json.writeArrayEnd();
                } else {
                    json.writeValue("t", "text");
                    json.writeValue("v", String.valueOf(x));
                }
                json.writeObjectEnd();
            }
            json.writeObjectEnd();
            json.writeObjectEnd();
        }

        @Override
        public BasicScript read(Json json, JsonValue v, @SuppressWarnings("rawtypes") Class type) {
            if (v == null || v.isNull()) {
                return null;
            }
            BasicScript s = new BasicScript();
            s.setId(v.has("id") && !v.get("id").isNull() ? v.getLong("id") : null);
            s.setName(v.getString("name", null));
            s.setDescription(v.getString("description", null));
            s.setScriptType(v.has("scriptType") && !v.get("scriptType").isNull() ? v.getInt("scriptType") : null);
            s.setExecutionTime(json.readValue(LocalDateTime.class, v.get("executionTime")));
            s.setIsExecuted(v.getBoolean("isExecuted", false));
            JsonValue values = v.get("values");
            for (JsonValue e = values == null ? null : values.child; e != null; e = e.next) {
                String t = e.getString("t", "null");
                JsonValue x = e.get("v");
                switch (t) {
                case "long":
                    s.getScriptValues().put(e.name, x.asLong());
                    break;
                case "int":
                    s.getScriptValues().put(e.name, x.asInt());
                    break;
                case "bool":
                    s.getScriptValues().put(e.name, x.asBoolean());
                    break;
                case "date":
                    s.getScriptValues().put(e.name, LocalDateTime.parse(x.asString()));
                    break;
                case "longs":
                    Array<Long> longs = new Array<>();
                    for (JsonValue i = x.child; i != null; i = i.next) {
                        longs.add(i.asLong());
                    }
                    s.getScriptValues().put(e.name, longs);
                    break;
                case "text":
                    s.getScriptValues().put(e.name, x.asString());
                    break;
                default:
                    s.getScriptValues().put(e.name, null);
                    if (!"null".equals(t) && problems != null) {
                        problems.add("script `" + s.getName() + "`: value " + e.name + " has unknown type " + t);
                    }
                    break;
                }
            }
            return s;
        }
    }
}

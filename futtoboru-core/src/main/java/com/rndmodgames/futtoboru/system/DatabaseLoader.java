package com.rndmodgames.futtoboru.system;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Continent;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.NationalityModifier;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.PlayerProfession;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.RegionModifier;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.Place;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.BirthDates;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.DataReport;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.IdAllocator;
import com.rndmodgames.futtoboru.system.data.LanguageData;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.futtoboru.system.generators.LanguageGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerContractGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerProfessionAssigner;
import com.rndmodgames.futtoboru.system.loaders.ScriptsLoader;

/**
 * Database Loader v2 (P2-4)
 *
 *  - Builds every game object from the JSON packs read by {@link GameData} (countries, continents, professions,
 *    occupations, names, competitions and editions, clubs, grounds, people, seasons, squads, modifiers)
 *  - Keeps the data in memory to be accessed later, by runtime id or by data id
 *
 * Runtime ids of data objects come from the data (below {@link IdAllocator#GAME_START}); objects made during play
 * get theirs from the game's allocator in the {@link SaveGame}.
 *
 * @author Geomancer86
 */
public class DatabaseLoader {

    //
    private List<Season> seasons = new ArrayList<>();
    private List<Authority> authorities = new ArrayList<>();
    private List<Competition> competitions = new ArrayList<>();
    private List<Continent> continents = new ArrayList<>();
    private List<Country> countries = new ArrayList<>();
    private List<Club> clubs = new ArrayList<>();
    private List<Person> persons = new ArrayList<>();

    //
    private HashMap<Long, Continent> continentsById = new HashMap<>();
    private HashMap<Long, Country> countriesById = new HashMap<>();
    private HashMap<Long, Club> clubsById = new HashMap<>();
    private HashMap<Long, Profession> professionsById = new HashMap<>();

    private HashMap<Long, List<Country>> countriesByContinent = new HashMap<>();
    private HashMap<Long, List<League>> leaguesByCountry = new HashMap<>();
    private HashMap<Long, List<Club>> clubsByLeague = new HashMap<>();
    private HashMap<Long, List<Club>> clubsByCountry = new HashMap<>();

    // by data id (canonical objects)
    private HashMap<String, Country> countriesByDataId = new HashMap<>();
    private HashMap<String, Club> clubsByDataId = new HashMap<>();
    private HashMap<String, Person> personsByDataId = new HashMap<>();
    private HashMap<String, Profession> professionsByDataId = new HashMap<>();
    private HashMap<String, Competition> competitionsByDataId = new HashMap<>();
    private HashMap<String, Authority> authoritiesByDataId = new HashMap<>();
    private HashMap<String, String> competitionAuthorities = new HashMap<>(); // MC-03: competition data id -> authority id
    /** ARG-PLAY-3 (D71 Q4): authority data id -> the day its strict amateurism ends (authorities.json amateurUntil) */
    private HashMap<String, java.time.LocalDate> authorityAmateurUntil = new HashMap<>();
    /** ARG-PLAY-7: authority data id -> the day it was dissolved (authorities.json dissolved) */
    private HashMap<String, java.time.LocalDate> authorityDissolved = new HashMap<>();
    /** ARG-PLAY-7: founders built from their league's first data season (they enter on its founding day) */
    private Set<String> withTheirLeague = new HashSet<>();
    /** SCO-1890: the leagues founded during the game (competitions.json {@code founded} + {@code founders}) */
    private List<com.rndmodgames.futtoboru.system.data.FoundedLeague> foundedLeagues = new ArrayList<>();
    /** SCO-1890: the founders' squads, built after the start world (their own date, ids after every start id) */
    private List<Season> laterSquadSeasons = new ArrayList<>();
    /**
     * PACK-89: a league-less club of a league founded before the start (Queen's Park in an 1892-93 start) is borrowed
     * only from a squad listed in a season starting at most this many years before the start (placeholder, D30).
     */
    public static final int LEAGUELESS_SQUAD_YEARS = 5;
    /** SCO-1890: data ids of the clubs that enter the world on a later founding day, not at the start */
    private Set<String> laterClubs = new HashSet<>();
    /** People already given to a squad at load (a second listing gets a copy), over both squad passes */
    private Set<String> squadListed = new HashSet<>();
    /** START65-09: each start-season squad's own posts (its {@code manager} and {@code president}), by club data id */
    private Map<String, SquadPosts> squadPosts = new HashMap<>();
    private Set<String> squadGrounds = new HashSet<>();
    /** ARG65-08: the books a pack's squad entries state in their own money, by club data id */
    private Map<String, com.rndmodgames.futtoboru.engine.finances.PackBooks.Row> packBooks = new HashMap<>();
    private HashMap<String, Season> seasonsByDataId = new HashMap<>();
    private HashMap<String, Continent> continentsByDataId = new HashMap<>();
    private HashMap<String, PlayerProfession> playerProfessionsByDataId = new HashMap<>();
    /** P2-14: every ground by data id (a club's season ground object, else one built from grounds.json) */
    private HashMap<String, Stadium> groundsByDataId = new HashMap<>();
    /** PLACE-01: every place by data id (empty until a pack ships places.json) */
    private HashMap<String, Place> placesByDataId = new HashMap<>();

    //
    private List<Profession> professions = new ArrayList<>();
    private List<Profession> selectableProfessions = new ArrayList<>();

    // occupations of amateur players (PlayerProfession), modifiers, generator names
    private Map<Long, PlayerProfession> playerProfessions = new LinkedHashMap<>();
    private Map<Long, NationalityModifier> nationalityModifiers = new HashMap<>();
    private Map<String, RegionModifier> regionModifiers = new LinkedHashMap<>(); // key: REGION_countryId
    private Map<Long, List<String>> firstNamesByCountry = new HashMap<>();
    private Map<Long, List<String>> lastNamesByCountry = new HashMap<>();
    // RG-1b: core/names/<country>.json by country data id
    private Map<String, com.rndmodgames.futtoboru.system.generators.NamePool> namePools = new HashMap<>();

    // number of squad places that are runtime copies of a person already in another squad
    private int personCopies;

    // G-04: the wage bands of each data season, by the year it starts (1888 = 1888-89)
    /** G-12a: each data season's club economies ({@code economy.json}) and League clubs, by its start year */
    private java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ClubEconomy>> economies =
            new java.util.TreeMap<>();
    private java.util.TreeMap<Integer, Set<String>> seasonLeagueClubs = new java.util.TreeMap<>();
    /** LOAD-02: data ids of the start season's editions (the only data editions a career plays) */
    private Set<String> startEditions = new HashSet<>();
    /** FIX-ARG65-WORLD: data ids of the editions a companion season brings (play editions of other countries) */
    private Set<String> companionEditions = new HashSet<>();
    /** FIX-COMPANION-SEASON: each companion edition's own season start (England 1965-66: 1 April 1965) */
    private Map<String, LocalDateTime> companionStarts = new HashMap<>();
    /** FIX-COMPANION-SEASON: the day each companion country joins (its own season's start), by country data id */
    private Map<String, LocalDateTime> companionJoins = new HashMap<>();
    /** FIX-ARG65-WORLD: the creation scripts of those editions, kept apart: a career takes those of ticked countries */
    private List<com.rndmodgames.futtoboru.data.scripts.BasicScript> companionScripts = new ArrayList<>();
    private java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ContractBand>> contractBands =
            new java.util.TreeMap<>();
    /**
     * ARG-PLAY-2b: the wage bands and economies of calendar-year data seasons (Argentina 1893), keyed by their own
     * year ("1893" = 1893) apart from England's ("1893-94" = 1893); a calendar-year career reads these first
     */
    private java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ContractBand>> calendarYearBands =
            new java.util.TreeMap<>();
    private java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ClubEconomy>> calendarYearEconomies =
            new java.util.TreeMap<>();

    // keep track of main/top authority
    private Authority mainAuthority;

    // the data the database was built from
    private GameData gameData;
    private LanguageData languageData;
    private RecruitmentData recruitmentData;
    private com.rndmodgames.futtoboru.engine.messages.Press press;

    /**
     * The random source this database is generated from (P2-0). {@code Futtoboru.create()} injects
     * {@code game.random().fork("database")} before the first {@link #getInstance()}; without a game (tests, tools)
     * it is a freshly seeded source. Every player draws from its own fork ("player:" + id), so the data of one
     * player does not depend on load order.
     */
    private RandomSource random = RandomSource.seeded(RandomSource.newSeed());

    /** FIX-NEWCAREER-LOAD: the mod pack set the held {@link #gameData} was read with; null = unknown (always reused) */
    private String packSignature;

    /** FIX-NEWCAREER-LOAD: how many times the default packs were read from disk/classpath (tests count it) */
    private static final java.util.concurrent.atomic.AtomicInteger packReads = new java.util.concurrent.atomic.AtomicInteger();

    public static int packReadCount() {
        return packReads.get();
    }

    private static GameData readDefault(DatabaseLoader db) {
        packReads.incrementAndGet();
        db.packSignature = packSetSignature();
        return GameData.loadDefault();
    }

    /** the mods folder and the pack folders in it with their time stamps: a change means the packs must be read again */
    static String packSetSignature() {
        java.io.File mods = GameData.getModsFolder();
        StringBuilder sb = new StringBuilder(String.valueOf(mods));
        java.io.File[] folders = mods == null ? null : mods.listFiles(java.io.File::isDirectory);
        if (folders != null) {
            java.util.Arrays.sort(folders);
            for (java.io.File f : folders) {
                java.io.File pack = new java.io.File(f, "pack.json");
                sb.append('|').append(f.getName()).append(':').append(pack.lastModified()).append(':').append(pack.length());
            }
        }
        return sb.toString();
    }

    private boolean packsChanged() {
        return packSignature != null && !packSignature.equals(packSetSignature());
    }

    /** True once built (what the old singleton's "instance != null" meant); {@link #resetDatabaseLoaderInstance()} clears it. */
    private boolean loaded;

    /** True while {@link #reload} runs: the generators it calls look the database up and get it as it is so far. */
    private volatile boolean loading;

    /** PT1-13b: the thread that last built the database (tests check a save load rebuilds it on the render thread). */
    private volatile String builtOn;

    /** PT1-13b: true while the database is being built: a screen reading it now would see it half built. */
    public static boolean isRebuilding() {
        DatabaseLoader db = current;
        return db != null && db.loading;
    }

    /** PT1-13b: the name of the thread that last built the database, or null. */
    public static String builtOnThread() {
        DatabaseLoader db = current;
        return db != null ? db.builtOn : null;
    }

    /** True after {@link #bindGame} until the next build: the lookups hold a game's objects, not fresh data ones (T-06). */
    private boolean bound;

    /**
     * RF-01: the game's database. The only static field of the class: the one place the engine, screens and tools
     * look the database up ({@link #getInstance()}); all data is instance state. It is created once and rebuilt in
     * place ({@link #rebuild()}, {@link #load}), so a reference to it never goes stale.
     */
    private static DatabaseLoader current;

    /** LD-03: the database when it is built, else null (never loads: a pure question may ask without building it). */
    public static synchronized DatabaseLoader loadedOrNull() {
        return current != null && current.loaded ? current : null;
    }

    /** The database object, built or not (never loads). */
    private static synchronized DatabaseLoader holder() {
        if (current == null) {
            current = new DatabaseLoader();
        }
        return current;
    }

    /** The source the next {@link #getInstance()} load uses (and the fallback when code runs without a game). */
    public static synchronized RandomSource getRandom() {
        return holder().random;
    }

    /** Sets the source for the next load; call before {@link #getInstance()} (or after {@link #resetDatabaseLoaderInstance()}). */
    public static synchronized void setRandom(RandomSource source) {
        if (source == null) {
            throw new IllegalArgumentException("random source is required");
        }
        holder().random = source;
    }

    private DatabaseLoader() {

    }

    /** START-89: the start season the next build uses (a declared {@code startSeasons} id); null = the default. */
    private String startSeasonChoice;

    /**
     * START-89: the start season of the next build ({@link #rebuild()}, {@link #load}): a season of {@code pack.json}
     * {@code startSeasons} (New Game's season step, or the season a loaded save started in); null or an unknown id =
     * the first declared one (1888-89). Call before the build, like {@link #setRandom}.
     */
    public static synchronized void chooseStartSeason(String seasonDataId) {
        holder().startSeasonChoice = seasonDataId;
    }

    /**
     * TEST-LEAK-SEASON: drops a start-season choice (and the world built for it) so the next load is the default one;
     * {@link #resetDatabaseLoaderInstance()} alone leaves the choice. Called by the test extension after each class.
     * Returns true when a choice was dropped. No effect when none is set.
     */
    public static synchronized boolean resetStartSeasonChoice() {
        DatabaseLoader db = current;
        if (db == null || db.startSeasonChoice == null) {
            return false;
        }
        db.startSeasonChoice = null;
        resetDatabaseLoaderInstance();
        return true;
    }

    /** START-89: the start season the database was (or will be) built for: its start state's season data id */
    public String getStartSeason() {
        return gameData != null ? gameData.startSeason() : startSeasonChoice;
    }

    /**
     * START-89: the declared start season a game that started on {@code gameStart} was built from: the one with the
     * latest {@code season.json} start on or before it (an August start begins after its season's April start), or
     * null when none (the default then).
     */
    public static String startSeasonOf(GameData data, java.time.LocalDateTime gameStart) {
        if (data == null || gameStart == null) {
            return null;
        }
        String best = null;
        LocalDateTime bestStart = null;
        for (String id : data.startableSeasons()) {
            DataRecord r = data.get(GameData.SEASON, id);
            LocalDateTime start = r == null || r.str("start") == null ? null : LocalDateTime.parse(r.str("start"));
            if (start != null && !start.isAfter(gameStart) && (bestStart == null || start.isAfter(bestStart))) {
                best = id;
                bestStart = start;
            }
        }
        return best;
    }

    /**
     * The game's database, built from the default game data on first use.
     *
     * Synchronized and published only after loading: the headless create() thread and a test thread may both
     * ask for the database, and neither may see it half-loaded.
     */
    public static synchronized DatabaseLoader getInstance() {
        DatabaseLoader db = holder();
        if (!db.loaded && !db.loading) {
            db.reload(readDefault(db), db.random);
            db.loaded = true;
        }
        return db;
    }

    /**
     * Rebuilds every object of the database from the game data already read (fresh, unplayed objects), e.g. before
     * a saved game is loaded so nothing of an earlier game in this session is left in the lookups.
     */
    public static synchronized void rebuild() {
        DatabaseLoader db = holder();
        if (!db.loaded || db.gameData == null) {
            getInstance();
            return;
        }
        db.reload(db.gameData, db.random);
    }

    /**
     * Builds the whole database from {@code data}, drawing from {@code rng} (tests and tools that want a given seed).
     */
    public static synchronized void load(GameData data, RandomSource rng) {
        DatabaseLoader db = holder();
        db.reload(data, rng);
        db.loaded = true;
    }

    /**
     * After a saved game is loaded (P2-5): the lookups the screens and engine use ({@link #getClubById},
     * {@link #getClubByDataId}, {@link #getClubs}, clubs by country, seasons' clubs, people by data id, competitions,
     * the main authority) return the game's objects, so there is one object per club, person and competition.
     * Data objects the save doesn't hold (clubs of countries not played) stay as they are.
     */
    public void bindGame(List<Club> gameClubs, List<Person> gamePersons,
            List<Competition> gameCompetitions, Authority gameAuthority) {
        synchronized (DatabaseLoader.class) {
            bound = true;
            for (Club club : gameClubs) {
                Club byId = clubsById.get(club.getId());
                final Club fresh = byId == null && club.getDataId() != null
                        ? clubsByDataId.get(canonical(GameData.CLUB, club.getDataId())) : byId;
                if (fresh == club) {
                    continue;
                }
                if (fresh != null) {
                    clubsById.remove(fresh.getId());
                    replace(clubs, fresh, club);
                    for (List<Club> byCountry : clubsByCountry.values()) {
                        replace(byCountry, fresh, club);
                    }
                    for (Season season : seasons) {
                        replace(season.getClubs(), fresh, club);
                    }
                    clubsByDataId.values().removeIf(c -> c == fresh);
                } else {
                    clubs.add(club);
                    if (club.getCountry() != null) {
                        clubsByCountry.computeIfAbsent(club.getCountry().getId(), k -> new ArrayList<>()).add(club);
                    }
                }
                clubsById.put(club.getId(), club);
                if (club.getDataId() != null) {
                    clubsByDataId.put(canonical(GameData.CLUB, club.getDataId()), club);
                }
            }
            Map<Long, Person> personsById = new HashMap<>();
            for (Person person : gamePersons) {
                personsById.put(person.getId(), person);
            }
            for (int i = 0; i < persons.size(); i++) {
                Person saved = personsById.get(persons.get(i).getId());
                if (saved != null) {
                    persons.set(i, saved);
                }
            }
            java.util.Set<Long> dataNumbers = new java.util.HashSet<>();
            for (Map.Entry<String, Person> e : personsByDataId.entrySet()) {
                dataNumbers.add(e.getValue().getId());
                Person saved = personsById.get(e.getValue().getId());
                if (saved != null) {
                    e.setValue(saved);
                }
            }
            // SAME-MAN-B (D108): a saved man whose number is no data person's any more (a same-man link dropped his
            // record) binds by his data id, through the alias, to the kept man, when no saved person holds that one
            for (Person saved : gamePersons) {
                if (saved.getDataId() == null || dataNumbers.contains(saved.getId())) {
                    continue;
                }
                String kept = canonical(GameData.PERSON, saved.getDataId());
                Person fresh = personsByDataId.get(kept);
                if (fresh == null || fresh == saved || personsById.containsKey(fresh.getId())) {
                    continue;
                }
                replace(persons, fresh, saved);
                personsByDataId.put(kept, saved);
            }
            for (Competition competition : gameCompetitions) {
                for (int i = 0; i < competitions.size(); i++) {
                    Competition fresh = competitions.get(i);
                    if (fresh.getId() != null && fresh.getId().equals(competition.getId())) {
                        // MC-05: a save from before MC-01 knows no authority or country of its competitions: the data does
                        if (competition.getAuthorityId() == null) {
                            competition.setAuthorityId(fresh.getAuthorityId());
                        }
                        if (competition.getCountryId() == null) {
                            competition.setCountryId(fresh.getCountryId());
                        }
                        competitions.set(i, competition);
                        competitionsByDataId.values().removeIf(c -> c == fresh);
                        if (competition.getDataId() != null) {
                            competitionsByDataId.put(canonical(GameData.COMPETITION, competition.getDataId()), competition);
                        }
                    }
                }
            }
            if (gameAuthority != null) {
                for (int i = 0; i < authorities.size(); i++) {
                    if (authorities.get(i).getId() != null && authorities.get(i).getId().equals(gameAuthority.getId())) {
                        authorities.set(i, gameAuthority);
                    }
                }
                mainAuthority = gameAuthority;
            }
    
        }
    }

    private static <T> void replace(List<T> list, T fresh, T saved) {
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == fresh) {
                list.set(i, saved);
            }
        }
    }

    /**
     * True when a loaded game was bound into the lookups ({@link #bindGame}) since the last build; tests use it to
     * give the next test class a fresh database (T-06).
     */
    public static synchronized boolean isBoundToGame() {
        return current != null && current.bound;
    }

    /**
     * Used between some unit tests to avoid issues with missing data
     */
    public static synchronized void resetDatabaseLoaderInstance() {
        if (current != null) {
            current.loaded = false;
        }
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useEngland(); // ARG-PLAY-1: the next build sets it
    }

    /**
     * Builds the whole database from game data. Missing month/day of birth dates, generated attributes, contracts
     * and occupations are drawn from forks of {@code rng}.
     */
    private void reload(GameData data, RandomSource rng) {
        loading = true;
        builtOn = Thread.currentThread().getName();
        try {
            build(data, rng);
            bound = false;
        } finally {
            loading = false;
        }
    }

    private void build(GameData data, RandomSource rng) {
        LoadProgress steps = buildSteps(data, null, () -> rng, new LoadProgress(), false);
        building = steps;
        try {
            steps.runAll();
        } finally {
            building = null;
        }
    }

    /** LOAD-H1: the steps of a build running at once ({@link #rebuild()}, a save load on its worker), or null */
    private static volatile LoadProgress building;

    /** LOAD-H1: the steps of the build now running at once (a save's loading view reads its step and count), or null */
    public static LoadProgress buildProgress() {
        return building;
    }

    /**
     * FIX-LOADING: the database built in steps for the splash or a loading overlay (a frame budget per call, on the
     * render thread). The first load reads the game data in its own step; a database already built is rebuilt from
     * the data it holds. The same steps as {@link #getInstance()} / {@link #rebuild()}, which run them at once.
     */
    public static synchronized LoadProgress loadSteps() {
        return loadSteps(false);
    }

    /**
     * LOAD-H1: {@link #loadSteps()}; with {@code offRender} every build step is a background step (its own thread, one
     * after the other, the same code and so the same {@code random.fork} order), so a frame never waits on a step. Only
     * where nothing reads the database until the last step is done: the splash (the menu opens after it), and New
     * Career's builds behind a held screen (LOAD-H3, {@link com.rndmodgames.futtoboru.ui.LoadingOverlay#runHeld}).
     */
    public static synchronized LoadProgress loadSteps(boolean offRender) {
        DatabaseLoader db = holder();
        LoadProgress steps = new LoadProgress();
        if (db.loaded && db.gameData != null && !db.packsChanged()) {
            db.buildSteps(db.gameData, null, () -> db.random, steps, offRender);
        } else if (!db.loaded || db.gameData != null) {
            GameData[] read = new GameData[1];
            // FIX-SPLASH-ASYNC: the read (every pack, ~20 s) runs on a background thread so the splash keeps drawing
            // its bar; it only builds a new GameData that nothing else holds until the next (render-thread) step
            steps.addBackground("load_step_read", () -> {
                synchronized (DatabaseLoader.class) {
                    db.loading = true;
                    try {
                        read[0] = readDefault(db);
                    } catch (RuntimeException | Error e) {
                        db.loading = false;
                        throw e;
                    }
                }
            });
            db.buildSteps(null, read, () -> db.random, steps, offRender);
        }
        return steps;
    }

    private static void stepOf(LoadProgress steps, boolean background, String key, Runnable step) {
        if (background) {
            steps.addBackground(key, step);
        } else {
            steps.add(key, step);
        }
    }

    /**
     * the build as steps; {@code given} is the data, or an earlier step reads it into {@code lazy[0]}; {@code background}:
     * each step on its own thread (LOAD-H1)
     */
    private LoadProgress buildSteps(GameData given, GameData[] lazy, java.util.function.Supplier<RandomSource> rngOf,
            LoadProgress steps, boolean background) {
        final Object[] ctx = new Object[2]; // GameData, IdAllocator
        Runnable fail = () -> loading = false;
        stepOf(steps, background, "load_step_world", () -> guarded(fail, () -> {
            loading = true;
            builtOn = Thread.currentThread().getName();
            GameData data = given != null ? given : lazy[0];
            ctx[0] = data;
            clear();
            gameData = data;
            data.useStartSeason(startSeasonChoice); // START-89: the season New Game picked or the save started in
            languageData = LanguageData.from(data);
            recruitmentData = RecruitmentData.from(data);
            press = com.rndmodgames.futtoboru.engine.messages.Press.from(data);
            com.rndmodgames.futtoboru.engine.messages.PressRules.install(
                    com.rndmodgames.futtoboru.engine.messages.PressRules.from(data), press); // PRESS-01: placeholder numbers

            DataReport report = data.getReport();
            if (data.markReportLogged()) { // once per read: a rebuild from the same data does not repeat thousands of lines
            for (String error : report.getErrors()) {
                Log.error(Log.DATA_LOADING, "GameData", error);
            }
            for (String warning : report.getWarnings()) {
                Log.warn(Log.DATA_LOADING, "GameData", warning);
            }
            Log.info(Log.DATA_LOADING, "GameData",
                    "Read packs " + data.getPacks() + ": " + report);
            }
            // a copy: every build (start, rebuild before a load or a new game) hands out the same derived ids (P2-10)
            ctx[1] = new IdAllocator(data.getDataIdAllocator().peek());
        }));
        stepOf(steps, background, "load_step_places", () -> guarded(fail, () -> {
            GameData data = (GameData) ctx[0];
            loadContinents(data);
            for (DataRecord p : data.all(GameData.PLACE)) { // PLACE-01: before the clubs that point at them
                placesByDataId.put(p.id(), Place.of(p));
            }
            loadCountries(data);
            loadNames(data);
        }));
        stepOf(steps, background, "load_step_rules", () -> guarded(fail, () -> {
            GameData data = (GameData) ctx[0];
            IdAllocator dataIds = (IdAllocator) ctx[1];
            loadAuthorities(data, dataIds);
            loadProfessions(data);
            loadOccupations(data);
            loadModifiers(data, dataIds);
            loadCompetitions(data);
        }));
        stepOf(steps, background, "load_step_people", () -> guarded(fail, () -> {
            GameData data = (GameData) ctx[0];
            RandomSource rng = rngOf.get();
            loadPeople(data, rng);
            loadCalendars(data); // P2-14: before the seasons, whose cup scripts run on the calendar's opening day
            foundedLeagues.removeIf(f -> !foundsInThisCareer(data, f)); // ARG-PLAY-7, LD-03: the league's detail decides
        }));
        stepOf(steps, background, "load_step_seasons", () -> guarded(fail, () -> {
            loadSeasons((GameData) ctx[0], (IdAllocator) ctx[1], rngOf.get());
        }));
        stepOf(steps, background, "load_step_clubs", () -> guarded(fail, () -> {
            GameData data = (GameData) ctx[0];
            IdAllocator dataIds = (IdAllocator) ctx[1];
            loadGrounds(data);
            numberAuthorities(data, dataIds);
            // PARITY-IDS: the later clubs (and their grounds and men) number from a band of their own, so a record added
            // to the start world (an authority, a modifier...) never moves their ids or the seeded draws keyed on them
            if (dataIds.peek() > IdAllocator.LATER_START) {
                Log.error(Log.DATA_LOADING, "GameData", "Start world derived ids reached " + dataIds.peek()
                        + ", the band of later clubs starts at " + IdAllocator.LATER_START);
            }
            dataIds.reserveUpTo(IdAllocator.LATER_START - 1);
            loadLaterClubs(data, dataIds, rngOf.get()); // SCO-1890: after every start id, so the start world's ids never move

            if (dataIds.peek() >= IdAllocator.GAME_START) {
                Log.error(Log.DATA_LOADING, "GameData",
                        "Data runtime ids reached " + dataIds.peek() + ", the range of game objects starts at "
                                + IdAllocator.GAME_START);
            }
            bound = false;
            loading = false;
            loaded = true;
        }));
        return steps;
    }

    private static void guarded(Runnable onFail, Runnable body) {
        synchronized (DatabaseLoader.class) {
            try {
                body.run();
            } catch (RuntimeException | Error e) {
                onFail.run();
                throw e;
            }
        }
    }

    private void clear() {
        seasons = new ArrayList<>();
        authorities = new ArrayList<>();
        authoritiesByDataId = new HashMap<>();
        competitionAuthorities = new HashMap<>();
        authorityAmateurUntil = new HashMap<>();
        authorityDissolved = new HashMap<>();
        withTheirLeague = new HashSet<>();
        foundedLeagues = new ArrayList<>();
        laterSquadSeasons = new ArrayList<>();
        laterClubs = new HashSet<>();
        squadListed = new HashSet<>();
        squadPosts = new HashMap<>();
        squadGrounds = new HashSet<>();
        packBooks = new HashMap<>();
        competitions = new ArrayList<>();
        continents = new ArrayList<>();
        countries = new ArrayList<>();
        clubs = new ArrayList<>();
        persons = new ArrayList<>();
        continentsById = new HashMap<>();
        countriesById = new HashMap<>();
        clubsById = new HashMap<>();
        professionsById = new HashMap<>();
        countriesByContinent = new HashMap<>();
        leaguesByCountry = new HashMap<>();
        clubsByLeague = new HashMap<>();
        clubsByCountry = new HashMap<>();
        countriesByDataId = new HashMap<>();
        clubsByDataId = new HashMap<>();
        personsByDataId = new HashMap<>();
        professionsByDataId = new HashMap<>();
        competitionsByDataId = new HashMap<>();
        seasonsByDataId = new HashMap<>();
        continentsByDataId = new HashMap<>();
        playerProfessionsByDataId = new HashMap<>();
        groundsByDataId = new HashMap<>();
        placesByDataId = new HashMap<>();
        professions = new ArrayList<>();
        selectableProfessions = new ArrayList<>();
        playerProfessions = new LinkedHashMap<>();
        nationalityModifiers = new HashMap<>();
        regionModifiers = new LinkedHashMap<>();
        firstNamesByCountry = new HashMap<>();
        lastNamesByCountry = new HashMap<>();
        namePools = new HashMap<>();
        personCopies = 0;
        contractBands = new java.util.TreeMap<>();
        economies = new java.util.TreeMap<>();
        calendarYearBands = new java.util.TreeMap<>();
        calendarYearEconomies = new java.util.TreeMap<>();
        seasonLeagueClubs = new java.util.TreeMap<>();
        startEditions = new HashSet<>();
        companionEditions = new HashSet<>();
        companionStarts = new HashMap<>();
        companionJoins = new HashMap<>();
        companionScripts = new ArrayList<>();
        mainAuthority = null;
    }

    // ------------------------------------------------------------------------------------------------- builders

    private void loadContinents(GameData data) {
        for (DataRecord r : data.all(GameData.CONTINENT)) {
            Continent continent = new Continent();
            continent.setId(r.runtimeId());
            continent.setDataId(r.id());
            continent.setName(r.str("name"));
            continents.add(continent);
            continentsById.put(continent.getId(), continent);
            continentsByDataId.put(continent.getDataId(), continent);
            countriesByContinent.put(continent.getId(), new ArrayList<>());
        }
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + continents.size() + " CONTINENTS");
        LoadProgress.note(continents.size() + " CONTINENTS");
    }

    private void loadCountries(GameData data) {
        Set<String> southern = new HashSet<>(); // ARG-PLAY-2b: the climate's hemisphere
        java.util.Map<String, String> reach = new java.util.HashMap<>(); // FIX-ARG-MATCHDAY: friendly partners
        for (DataRecord r : data.all(GameData.COUNTRY)) {
            if (r.has("friendlyReach")) {
                reach.put(r.id(), r.str("friendlyReach"));
            }
            if (r.bool("southernHemisphere", false)) {
                southern.add(r.id());
            }
            Country country = new Country();
            country.setId(r.runtimeId());
            country.setDataId(r.id());
            country.setCommonName(r.str("name"));
            country.setFormalName(r.str("formalName", ""));
            // W65-01/W65-02: names by date, a dated state and its successors (New Game offers the start day's states)
            com.rndmodgames.futtoboru.system.data.StatesByDate.dateFrom(country, r, data);
            country.setContinent(continentsById.get(data.get(GameData.CONTINENT, r.ref("continent")).runtimeId()));
            country.setDefaultCountry(r.bool("selectableByDefault", false));
            // ARG-PLAY-4 (D71 Q3): the country's own money, when it has one
            if (r.has("currencyCode") && r.has("currencyPerPound")) {
                country.setCurrency(new com.rndmodgames.futtoboru.data.Currency(r.str("currencySymbol", ""),
                        r.str("currencyCode"), r.decimal("currencyPerPound"),
                        r.has("goldPerPound") ? r.decimal("goldPerPound") : null));
            }
            countries.add(country);
            countriesById.put(country.getId(), country);
            countriesByDataId.put(country.getDataId(), country);
            countriesByContinent.get(country.getContinent().getId()).add(country);
            leaguesByCountry.put(country.getId(), new ArrayList<>());
            clubsByCountry.put(country.getId(), new ArrayList<>());
        }
        com.rndmodgames.futtoboru.system.data.StatesByDate.linkPredecessors(countries); // W65-15: a club's state by date
        com.rndmodgames.futtoboru.engine.temporal.Climate.install(southern);
        com.rndmodgames.futtoboru.engine.temporal.FriendlyReach.install(reach);
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + countries.size() + " COUNTRIES");
        LoadProgress.note(countries.size() + " COUNTRIES");
    }

    private void loadNames(GameData data) {
        for (DataRecord r : data.records("names", null)) {
            Country country = countriesByDataId.get(r.ref("country"));
            firstNamesByCountry.computeIfAbsent(country.getId(), k -> new ArrayList<>()).addAll(r.strs("firstNames"));
            lastNamesByCountry.computeIfAbsent(country.getId(), k -> new ArrayList<>()).addAll(r.strs("lastNames"));
        }
        for (DataRecord r : data.records("name_pool", null)) { // RG-1b
            com.rndmodgames.futtoboru.system.generators.NamePool pool = com.rndmodgames.futtoboru.system.generators.NamePool.of(r);
            if (!pool.isEmpty()) {
                namePools.put(pool.getCountry(), pool);
            }
        }
    }

    /**
     * MC-01 (D58): the authorities of authorities.json. The IFAB (the main authority) keeps the first derived id it
     * always had, so saves and the ids after it do not move; the others take theirs at the end of the build
     * ({@link #numberAuthorities}), after everything else has taken its derived ids.
     */
    private void loadAuthorities(GameData data, IdAllocator dataIds) {
        Map<String, String> parents = new HashMap<>();
        for (DataRecord r : data.records("authority", null)) {
            Authority authority = new Authority();
            authority.setDataId(r.str("id"));
            authority.setName(r.str("name"));
            authority.setShortName(r.str("shortName", null));
            authority.setSourceUrl(r.first("sources"));
            authority.setFoundingDate(LocalDateTime.parse(r.str("founded")));
            authority.setCountry(countriesByDataId.get(r.ref("country")));
            authority.setLevel(r.has("level") ? r.integer("level") : 1);
            if (r.str("parent", null) != null) {
                parents.put(r.str("id"), r.str("parent"));
            }
            // ARG-PLAY-3: strict amateurism (no wages, fees, retain). SCOT-PLAY-1: a body marked amateurStartOnly (the
            // SFA) holds it only in a career whose start season plays its country (a Scotland 1890-91 start); where the
            // country enters later as background (the Scots of an English 1888 start) its clubs keep their old rules.
            // SCOT-PLAY-2: ... unless its clubs enter this career later (the Scottish League's founders and the
            // league-less Scots arrive on 30 April 1890 in an 1888 or 1889 start): they come in under their body's rule
            if (r.str("amateurUntil", null) != null && (!r.bool("amateurStartOnly", false)
                    || startPlays(data, r.ref("country")) || entersLater(data, r.ref("country")))) {
                authorityAmateurUntil.put(r.str("id"), LocalDateTime.parse(r.str("amateurUntil")).toLocalDate());
            }
            if (r.str("dissolved", null) != null) { // ARG-PLAY-7: its league lapses (the 1891 Argentine league)
                authorityDissolved.put(r.str("id"), LocalDateTime.parse(r.str("dissolved")).toLocalDate());
            }
            authorities.add(authority);
            authoritiesByDataId.put(authority.getDataId(), authority);
            if (mainAuthority == null) {
                authority.setId(dataIds.nextId());
                mainAuthority = authority; // the first record is the law body on top
            }
        }
        for (Map.Entry<String, String> e : parents.entrySet()) {
            Authority parent = authoritiesByDataId.get(e.getValue());
            if (parent == null) {
                Log.error(Log.DATA_LOADING, "GameData", "authority " + e.getKey() + ": unknown parent " + e.getValue());
            } else {
                authoritiesByDataId.get(e.getKey()).setParent(parent);
            }
        }
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + authorities.size() + " AUTHORITIES");
        LoadProgress.note(authorities.size() + " AUTHORITIES");
    }

    /** MC-01: derived ids for the authorities that have none yet, then the competitions' authority links. */
    private void numberAuthorities(GameData data, IdAllocator dataIds) {
        for (Authority authority : authorities) {
            if (authority.getId() == null) {
                authority.setId(dataIds.nextId());
            }
        }
        for (DataRecord r : data.all(GameData.COMPETITION)) {
            Competition competition = competitionsByDataId.get(r.id());
            Authority authority = r.str("authority", null) == null ? null : authoritiesByDataId.get(r.str("authority"));
            if (competition != null && authority != null) {
                competition.setAuthorityId(authority.getId());
            } else if (competition != null && r.str("authority", null) != null) {
                Log.error(Log.DATA_LOADING, "GameData", "competition " + r.id() + ": unknown authority " + r.str("authority"));
            }
        }
    }

    private Country countriesById(Long id) {
        for (Country c : countriesByDataId.values()) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    /** MC-03: when the authority of a competition (competitions.json `authority`) was founded, or null. */
    private LocalDateTime authorityFounded(Competition competition) {
        String authorityId = competitionAuthorities.get(competition.getDataId());
        Authority authority = authorityId == null ? null : authoritiesByDataId.get(authorityId);
        return authority != null ? authority.getFoundingDate() : null;
    }

    /** FIX-DIV3: the authority id of a competition (competitions.json {@code authority}), or null. */
    public String getCompetitionAuthority(String competitionDataId) {
        return competitionDataId == null ? null : competitionAuthorities.get(competitionDataId);
    }

    /** FIX-REV3-ARG (REV3-12): the day authority {@code dataId} was dissolved (authorities.json), or null while it lives */
    public java.time.LocalDate getAuthorityDissolved(String dataId) {
        return dataId == null ? null : authorityDissolved.get(dataId);
    }

    /**
     * ARG-PLAY-7: the day the authority of a competition (competitions.json {@code authority}) was dissolved
     * (authorities.json {@code dissolved}: the 1891 Argentine league's body, 1892), or null: from then on its league
     * draws no new season.
     */
    public java.time.LocalDate getCompetitionDissolved(String competitionDataId) {
        String authority = getCompetitionAuthority(competitionDataId);
        return authority == null ? null : authorityDissolved.get(authority);
    }

    /**
     * ARG-PLAY-3 (D71 Q4): the first day an authority allows professionals again, when it is a strictly amateur body
     * (authorities.json {@code amateurUntil}); null for a body with no such rule (England's).
     */
    public java.time.LocalDate getAmateurUntil(String authorityDataId) {
        return authorityDataId == null ? null : authorityAmateurUntil.get(authorityDataId);
    }

    /**
     * ARG-PLAY-3: the strictly amateur authorities of a country (data ids, in file order): the bodies that govern a
     * club of that country outside any league (before its league is formed).
     */
    public List<String> getAmateurAuthoritiesOf(String countryDataId) {
        List<String> out = new ArrayList<>();
        for (Authority a : authorities) {
            if (a.getDataId() != null && authorityAmateurUntil.containsKey(a.getDataId()) && a.getCountry() != null
                    && countryDataId != null && countryDataId.equals(a.getCountry().getDataId())) {
                out.add(a.getDataId());
            }
        }
        return out;
    }

    /** ARG-PLAY-3: true when a strictly amateur body of the country allows no professionals on {@code day} */
    private boolean strictAmateurCountry(String countryDataId, java.time.LocalDate day) {
        for (String id : getAmateurAuthoritiesOf(countryDataId)) {
            if (day.isBefore(authorityAmateurUntil.get(id))) {
                return true;
            }
        }
        return false;
    }

    /**
     * SCOT-PLAY-1: true when the career's start season plays football of {@code country}: one of its countries or
     * starting countries ({@code season.json} {@code countries}, {@code startCountries}), or an edition of a
     * competition of it. Argentina 1891/1893 and Scotland 1890-91 do; no English start plays Scotland.
     */
    static boolean startPlays(GameData data, String country) {
        DataRecord start = data == null || data.startSeason() == null ? null : data.get(GameData.SEASON, data.startSeason());
        if (start == null || country == null) {
            return false;
        }
        return start.refs("countries").contains(country)
                || start.has("startCountries") && start.refs("startCountries").contains(country)
                || data.playsCountry(start, country);
    }

    /**
     * SCOT-PLAY-2: true when clubs of {@code country} enter this career after its start ({@link GameData#laterClubs}:
     * the founders of a league founded after the start season begins, the Scots of an 1888-89 or 1889-90 start).
     */
    static boolean entersLater(GameData data, String country) {
        if (data == null || data.startSeason() == null || country == null) {
            return false;
        }
        for (String club : data.laterClubs(data.startSeason())) {
            DataRecord r = data.get(GameData.CLUB, club);
            if (r != null && country.equals(r.ref("country"))) {
                return true;
            }
        }
        return false;
    }

    /** MC-01 (D58): an authority by its id in authorities.json, or null. */
    public Authority getAuthorityByDataId(String dataId) {
        return dataId == null ? null : authoritiesByDataId.get(dataId);
    }

    private void loadProfessions(GameData data) {
        for (DataRecord r : data.all(GameData.PROFESSION)) {
            Profession profession = new Profession();
            profession.setId(r.runtimeId());
            profession.setDataId(r.id());
            profession.setName(r.str("name"));
            profession.setPlayerSelectable(r.bool("playerSelectable", false));
            professions.add(profession);
            professionsById.put(profession.getId(), profession);
            professionsByDataId.put(profession.getDataId(), profession);
        }
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + professions.size() + " PROFESSIONS");
        LoadProgress.note(professions.size() + " PROFESSIONS");
    }

    private void loadOccupations(GameData data) {
        for (DataRecord r : data.all(GameData.OCCUPATION)) {
            PlayerProfession occupation = new PlayerProfession();
            occupation.setId(r.runtimeId());
            occupation.setDataId(r.id());
            occupation.setName(r.str("name"));
            occupation.setCategory(r.str("category"));
            applyAttributes(occupation, r.attrs("bonuses"), "Bonus");
            occupation.setHistoricalNotes(r.str("notes"));
            playerProfessions.put(occupation.getId(), occupation);
            playerProfessionsByDataId.put(occupation.getDataId(), occupation);
        }
        Log.info(Log.DATA_LOADING, "Loaded " + playerProfessions.size() + " player professions");
    }

    private void loadModifiers(GameData data, IdAllocator dataIds) {
        // TODO: modifiers belong to a season; with one season they are global, as before
        for (DataRecord r : data.records("nationality_modifier", null)) {
            Country country = countriesByDataId.get(r.ref("country"));
            NationalityModifier modifier = new NationalityModifier();
            modifier.setId(dataIds.nextId());
            modifier.setDataId(country.getDataId());
            modifier.setCountryId(country.getId());
            modifier.setCountryName(country.getCommonName());
            applyAttributes(modifier, r.attrs("modifiers"), "Modifier");
            modifier.setHistoricalNotes(r.str("notes"));
            if (r.has("footballingStrength")) {
                modifier.setFootbalingStrength(r.decimal("footballingStrength").intValue());
            }
            nationalityModifiers.put(modifier.getCountryId(), modifier);
        }
        for (DataRecord r : data.all(GameData.REGION)) {
            Country country = countriesByDataId.get(r.ref("country"));
            RegionModifier modifier = new RegionModifier();
            modifier.setId(r.runtimeId());
            modifier.setDataId(r.id());
            modifier.setRegionName(r.str("name").toUpperCase(Locale.ROOT));
            modifier.setCountryId(country.getId());
            applyAttributes(modifier, r.attrs("modifiers"), "Modifier");
            if (!r.strs("places").isEmpty()) {
                modifier.setApplicableCities(String.join(",", r.strs("places")));
            }
            modifier.setHistoricalNotes(r.str("notes"));
            regionModifiers.put(regionKey(modifier.getRegionName(), modifier.getCountryId()), modifier);
        }
        Log.info(Log.DATA_LOADING, "Loaded " + nationalityModifiers.size()
                + " nationality modifiers and " + regionModifiers.size() + " region modifiers");
    }

    private void loadCompetitions(GameData data) {
        for (DataRecord r : data.all(GameData.COMPETITION)) {
            Competition competition = new Competition();
            competition.setId(r.runtimeId());
            competition.setDataId(r.id());
            competition.setName(r.str("name"));
            competition.setFullname(r.str("longName", r.str("name")));
            competition.setUrlSource(r.first("sources"));
            competition.setCompetitionType(r.str("type"));
            competitionAuthorities.put(competition.getDataId(), r.str("authority", null)); // MC-03
            if (r.ref("country") != null) {
                competition.setCountryId(countriesByDataId.get(r.ref("country")).getId()); // MC-01
            }
            competitions.add(competition);
            competitionsByDataId.put(competition.getDataId(), competition);
            if (r.has("founded")) { // SCO-1890: a league founded during the game
                foundedLeagues.add(new com.rndmodgames.futtoboru.system.data.FoundedLeague(r.id(), r.ref("country"),
                        LocalDateTime.parse(r.str("founded")), r.refs("founders"),
                        r.ref("replaces"), // FOUND-DIV3: the league it takes over, or null
                        r.refs("leaguelessClubs"))); // PACK-89: the country's clubs that enter outside it
            }
        }
        Log.info(Log.DATA_LOADING, "Finished loading " + competitions.size() + " Competitions.");
    }

    /** The canonical Person of every record in people.json (birth dates completed from {@code rng.fork("born:" + id)}). */
    private void loadPeople(GameData data, RandomSource rng) {
        List<DataRecord> records = data.all(GameData.PERSON);
        int done = 0;
        for (DataRecord r : records) {
            if (done++ % 250 == 0) {
                LoadProgress.count("load_count_people", done - 1, records.size()); // LOAD-H1: the bar's count
            }
            Person person = new Person();
            person.setId(r.runtimeId());
            person.setDataId(r.id());
            person.setName(r.str("firstName"));
            person.setLastname(r.str("lastName"));
            person.setCountry(countriesByDataId.get(r.ref("country")));
            person.setBirthDate(BirthDates.complete(r.str("born"), rng.fork("born:" + r.id()).asRandom()));
            // R-11a: languages on the person's own fork (never the player's stream: attributes are unchanged)
            LanguageGenerator.assign(person, languageData, data, rng);
            persons.add(person);
            personsByDataId.put(person.getDataId(), person);
            if (done == records.size()) {
                LoadProgress.count("load_count_people", done, records.size());
            }
        }
    }

    /**
     * P2-14 (D30 A9): each season's {@code calendar} rules (engine/temporal/CalendarRules) and its cups' neutral
     * grounds (engine/cup/NeutralVenues), by the season's start year. A season without them keeps the latest
     * earlier season's; none at all = the code defaults.
     */
    private void loadCalendars(GameData data) {
        Map<Integer, com.rndmodgames.futtoboru.engine.temporal.CalendarRules> calendars = new HashMap<>();
        Map<String, Map<Integer, com.rndmodgames.futtoboru.engine.temporal.CalendarRules>> countryCalendars =
                new HashMap<>();
        Map<String, java.util.NavigableMap<Integer, com.rndmodgames.futtoboru.engine.cup.NeutralVenues.Rules>> neutral =
                new HashMap<>();
        java.util.Set<String> base = new java.util.HashSet<>();
        Map<String, Integer[]> earliest = new HashMap<>(); // PACK-91: country -> {first key, its start day's season}
        for (DataRecord r : data.all(GameData.SEASON)) {
            int startYear = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.defaultStartYearOf(
                    LocalDateTime.parse(r.str("start")).toLocalDate());
            if (r.raw("calendar") != null) {
                calendars.put(startYear, com.rndmodgames.futtoboru.engine.temporal.CalendarRules.read(r.raw("calendar"),
                        i -> first(r.refs("calendar.cups[" + i + "].competition"))));
            }
            // MC-03 (D58 rail 3): the calendars of other countries, keyed by the country's own season year
            com.badlogic.gdx.utils.JsonValue own = r.raw("countryCalendars");
            int n = 0;
            for (com.badlogic.gdx.utils.JsonValue c = own == null ? null : own.child; c != null; c = c.next, n++) {
                String country = first(r.refs("countryCalendars[" + n + "].country"));
                // ARG67-04: a regional body's own calendar (`body`, an authority id) is keyed by the body
                String body = c.getString("body", null);
                if (body != null) {
                    country = body;
                }
                if (country == null) {
                    continue; // unknown country (reported by GameData)
                }
                if (shellCalendar(c)) {
                    base.add(country); // D80 DC-03a2: England's explicit entry: its calendar is the seasons' own block
                    // START65-09: an entry with no rules of its own (the 1965-66 England shell, notes only) is no own
                    // calendar: read as one it took the code defaults, FA Cup included, and moved the FA Cup of every
                    // English career (an 1888 start too) onto a country calendar (NationalCups.ownCalendar)
                    continue;
                }
                final int at = n;
                com.rndmodgames.futtoboru.engine.temporal.CalendarRules rules =
                        com.rndmodgames.futtoboru.engine.temporal.CalendarRules.read(c,
                                i -> first(r.refs("countryCalendars[" + at + "].cups[" + i + "].competition")));
                // PACK-91: a northern season record ("1891-92", starting 1 April 1891) gives the country's season of
                // the same name, though its start day still falls in the country's season before (Scotland turns on
                // 1 June); keyed by that day, the 1891-92 Scottish calendar replaced 1890-91's. A calendar-year season
                // (Argentina 1893) is the year of its start day.
                int day = rules.seasonOf(LocalDateTime.parse(r.str("start")).toLocalDate());
                int key = rules.isInverted() ? day : startYear;
                countryCalendars.computeIfAbsent(country, k -> new HashMap<>()).put(key, rules);
                // the country's first calendar also covers the season its start day falls in (as before PACK-91)
                Integer[] first = earliest.computeIfAbsent(country, k -> new Integer[] { key, day });
                if (key < first[0]) {
                    first[0] = key;
                    first[1] = day;
                }
            }
            for (DataRecord e : r.children()) {
                if (e.raw("neutralVenues") != null && e.ref("competition") != null) {
                    neutral.computeIfAbsent(e.ref("competition"), k -> new java.util.TreeMap<>()).put(startYear,
                            com.rndmodgames.futtoboru.engine.cup.NeutralVenues.read(e.raw("neutralVenues"),
                                    i -> e.refs("neutralVenues.rounds[" + i + "].grounds")));
                }
            }
        }
        earliest.forEach((country, first) -> {
            Map<Integer, com.rndmodgames.futtoboru.engine.temporal.CalendarRules> own = countryCalendars.get(country);
            own.putIfAbsent(first[1], own.get(first[0]));
        });
        com.rndmodgames.futtoboru.engine.temporal.CalendarRules.install(calendars, countryCalendars);
        com.rndmodgames.futtoboru.engine.temporal.CalendarRules.installBase(base);
        com.rndmodgames.futtoboru.engine.cup.NeutralVenues.install(neutral);
        useContractYear(data);
        Log.info(Log.DATA_LOADING, "Season calendars: " + calendars.keySet() + "; neutral grounds: " + neutral.keySet());
    }

    /** START65-09: true for a {@code countryCalendars} entry that holds nothing but its country, notes and sources */
    static boolean shellCalendar(com.badlogic.gdx.utils.JsonValue entry) {
        for (com.badlogic.gdx.utils.JsonValue f = entry == null ? null : entry.child; f != null; f = f.next) {
            if (!"country".equals(f.name) && !"notes".equals(f.name) && !"sources".equals(f.name)) {
                return false;
            }
        }
        return true;
    }

    /**
     * ARG-PLAY-1 (D43): the engagements' year of the career this database is built for: the calendar year when the
     * start season's first country plays a calendar-year season (Argentina 1893), the close season the months
     * outside its league; else England's (1 May to 30 April). Set for every build, so a later England build resets it.
     */
    static void useContractYear(GameData data) {
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useEngland();
        DataRecord season = data.startSeason() == null ? null : data.get(GameData.SEASON, data.startSeason());
        List<String> countries = season == null ? List.of() : season.refs("countries");
        String country = countries.isEmpty() ? null : countries.get(0);
        if (!com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)) {
            return;
        }
        java.time.LocalDate start = LocalDateTime.parse(season.str("start")).toLocalDate();
        int year = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(start, country);
        if (!com.rndmodgames.futtoboru.engine.temporal.CalendarRules.forSeason(year, country).isInverted()) {
            return;
        }
        com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar cal =
                com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forSeason(year, country);
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useCalendarYear(country,
                cal.leagueOpening().getMonth(), cal.leagueClosing().getMonth());
        Log.info(Log.DATA_LOADING, "Engagements on the calendar year (" + country + ", league "
                + cal.leagueOpening().getMonth() + "-" + cal.leagueClosing().getMonth() + ")");
    }

    /**
     * ARG-PLAY-7, LD-03: true when a league founded during the game is founded in this career: when the league
     * detail resolver ({@link com.rndmodgames.futtoboru.system.newgame.LeagueDetail#atBuild}) gives it Quick or Full.
     * In the Historical-world preset that is today's rule: the Argentine Association Football League of 21 February
     * 1893 is Scores outside an Argentine career (its AI digest, {@code engine/foreign/ForeignLeagues}) and Full in
     * one (the start country); the Scottish and Irish Leagues and England's Third Division are Full.
     */
    static boolean foundsInThisCareer(GameData data, com.rndmodgames.futtoboru.system.data.FoundedLeague f) {
        return com.rndmodgames.futtoboru.system.newgame.LeagueDetail.atBuild(data, f.competitionDataId(),
                f.countryDataId(), data.competitionLevel(f.competitionDataId())).builds();
    }

    /** ARG-PLAY-7: true when the founded league's country plays calendar-year seasons (Argentina) */
    private static boolean calendarYearCountry(com.rndmodgames.futtoboru.system.data.FoundedLeague f) {
        String country = f.countryDataId();
        if (country == null || !com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)) {
            return false;
        }
        int year = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(f.founded().toLocalDate(),
                country);
        return com.rndmodgames.futtoboru.engine.temporal.CalendarRules.forSeasonOrFirst(year, country).isInverted();
    }

    /**
     * ARG-PLAY-2b: true for a data season whose first country plays a calendar-year season (Argentina 1893): its
     * rules are keyed by its own year
     */
    private static boolean isCalendarYearRecord(DataRecord season) {
        String country = firstCountry(season);
        if (!com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)) {
            return false;
        }
        int year = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(
                LocalDateTime.parse(season.str("start")).toLocalDate(), country);
        return com.rndmodgames.futtoboru.engine.temporal.CalendarRules.forSeason(year, country).isInverted();
    }

    /**
     * ARG-PLAY-2b: the year a data season is keyed by: a calendar-year season's own year ("1893" = 1893), else
     * England's reckoning of its start day ("1892-93" = 1892), whatever the career's calendar
     */
    private static int recordYear(DataRecord season) {
        java.time.LocalDate day = LocalDateTime.parse(season.str("start")).toLocalDate();
        return isCalendarYearRecord(season)
                ? com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(day, firstCountry(season))
                : com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.defaultStartYearOf(day);
    }

    private static String firstCountry(DataRecord season) {
        List<String> ids = season.refs("countries");
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String first(List<String> ids) {
        return ids.isEmpty() ? null : ids.get(0);
    }

    /**
     * P2-14: every ground by data id, for a match's venue. A club's season ground is that club's object; a ground
     * no club plays at (the neutral cup grounds) gets one built from grounds.json with its data number.
     */
    private void loadGrounds(GameData data) {
        int startYear = startSeasonYear(data); // GRD-01: a ground's capacity is that of the save's start season
        for (Club club : clubs) {
            if (club.getStadium() != null && club.getStadium().getDataId() != null) {
                groundsByDataId.putIfAbsent(club.getStadium().getDataId(), club.getStadium());
            }
        }
        for (DataRecord g : data.all(GameData.GROUND)) {
            if (groundsByDataId.containsKey(g.id())) {
                continue;
            }
            Stadium stadium = new Stadium();
            stadium.setId(g.runtimeId());
            stadium.setDataId(g.id());
            stadium.setName(g.str("name"));
            stadium.setBuiltYear(g.integer("opened"));
            stadium.setCapacity(capacityOf(data, g, startYear));
            stadium.setValue(g.decimal("value"));
            stadium.setDescription(g.str("description"));
            stadium.setUrlSource(g.first("sources"));
            stadium.setLandValue(g.decimal("landValue"));
            stadium.setOwned(g.bool("ownedByClub", false));
            stadium.setAnnualRent(g.decimal("annualRent"));
            applyTenure(stadium, g, startYear);
            groundsByDataId.put(g.id(), stadium);
        }
    }

    /**
     * GRD-01: a ground's capacity in the start season; START-89: a ground the data gives none (capacity is optional)
     * holds {@code finances/rules.json} {@code default-ground-capacity} (placeholder), so no reader of
     * {@code Stadium.getCapacity()} meets a null.
     */
    /**
     * ENGREV-13/21: the ground's tenure in the start season, from its dated {@code tenureHistory} (who owns it, the
     * rent, the value and the land at that season's money); a ground with no step that early keeps its record's single
     * figures, as before.
     */
    static void applyTenure(Stadium stadium, DataRecord ground, int startYear) {
        com.rndmodgames.futtoboru.engine.grounds.GroundHistory.Tenure t =
                com.rndmodgames.futtoboru.engine.grounds.GroundHistory.tenureFor(ground, startYear);
        if (t == null) {
            return;
        }
        if (t.owned() != null) {
            stadium.setOwned(t.owned());
        }
        if (t.annualRent() != null) {
            stadium.setAnnualRent(t.annualRent());
        }
        if (t.value() != null) {
            stadium.setValue(t.value());
        }
        if (t.landValue() != null) {
            stadium.setLandValue(t.landValue());
        }
    }

    private static Integer capacityOf(GameData data, DataRecord ground, int startYear) {
        Integer capacity = ground == null ? null // FOUND-DIV3: a club with no ground in the data
                : com.rndmodgames.futtoboru.engine.grounds.GroundHistory.capacityFor(ground, startYear);
        if (capacity != null) {
            return capacity;
        }
        DataRecord rule = data.get(GameData.FINANCE_RULE,
                com.rndmodgames.futtoboru.engine.finances.FinanceRules.DEFAULT_GROUND_CAPACITY);
        return rule != null && rule.has("value") ? rule.decimal("value").intValue() : 10_000;
    }

    /** GRD-01: the start year of the start season (the year of its start date); 1888 when the pack names none */
    private static int startSeasonYear(GameData data) {
        DataRecord season = data.startSeason() == null ? null : data.get(GameData.SEASON, data.startSeason());
        return season == null ? 1888 : com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(
                LocalDateTime.parse(season.str("start")).toLocalDate());
    }

    /** @return a place by data id (aliases followed), or null (PLACE-01) */
    public Place getPlaceByDataId(String dataId) {
        return dataId == null ? null : placesByDataId.get(canonical(GameData.PLACE, dataId));
    }

    /** @return a ground by data id (aliases followed), or null (P2-14: a match's neutral venue) */
    public Stadium getGroundByDataId(String dataId) {
        return dataId == null ? null : groundsByDataId.get(canonical(GameData.GROUND, dataId));
    }

    /**
     * LOAD-02 (docs/design/SEASON_PACKS.md §1, D-2 A): loading is per start season. Every season's rules (wage bands
     * and economies here, calendars and neutral grounds in {@link #loadCalendars}) are read, by start year; only the
     * start season ({@link GameData#startSeason()}) gives the start state: its Season, squads, editions, scripts and
     * League clubs. A later season's squads and edition participants are never built, so they cannot enter a career
     * (D17: the game's own vote decides who sits).
     */
    private void loadSeasons(GameData data, IdAllocator dataIds, RandomSource rng) {
        String start = data.startSeason();
        List<DataRecord> seasonRecords = data.all(GameData.SEASON);
        int seasonsDone = 0;
        for (DataRecord r : seasonRecords) {
            LoadProgress.count("load_count_seasons", seasonsDone++, seasonRecords.size()); // LOAD-H1: the bar's count
            int startYear = recordYear(r);
            // ARG-PLAY-2b: a calendar-year season's rules go to their own key space ("1893"), never over 1892-93's
            boolean calendarYear = isCalendarYearRecord(r);
            java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ContractBand>> bandsByYear =
                    calendarYear ? calendarYearBands : contractBands;
            java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ClubEconomy>> economiesByYear =
                    calendarYear ? calendarYearEconomies : economies;
            List<com.rndmodgames.futtoboru.data.ContractBand> bands = loadContractBands(data, r.id());
            if (!bands.isEmpty()) {
                bandsByYear.put(startYear, bands);
            }
            List<com.rndmodgames.futtoboru.data.ClubEconomy> economy = loadEconomies(data, r.id());
            // START-1892: a start season without its own economy keeps the latest earlier one (as wage bands do)
            if (!economy.isEmpty() || (r.id().equals(start) && economiesByYear.floorEntry(startYear) == null)) {
                economiesByYear.put(startYear, economy);
            }
            if (!r.id().equals(start)) {
                Log.info(Log.DATA_LOADING, "Season " + r.id() + ": rules only (the start season is " + start + ")");
            }
        }
        for (DataRecord r : data.all(GameData.SEASON)) {
            if (!r.id().equals(start)) {
                continue;
            }
            Season season = new Season();
            season.setId(r.runtimeId());
            season.setDataId(r.id());
            season.setName(r.str("name"));
            season.setDescription(r.str("description"));
            season.setUrlSource(r.first("sources"));
            season.setStartDate(LocalDateTime.parse(r.str("start")));
            season.setCountries(new ArrayList<>());
            season.setLeagues(new ArrayList<>());
            season.setClubs(new ArrayList<>());
            for (String countryId : r.refs("countries")) {
                season.getCountries().add(countriesByDataId.get(countryId));
            }
            seasons.add(season);
            seasonsByDataId.put(season.getDataId(), season);

            Log.info(Log.DATA_LOADING, "LOADING SEASON " + season.getName());

            // G-04: the season's wage bands and its league clubs, before the squads' contracts are made
            int startYear = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(season.getStartDate())
                    .getStartYear();
            Set<String> leagueClubs = new HashSet<>();
            for (DataRecord e : r.children()) {
                Competition competition = competitionsByDataId.get(e.ref("competition"));
                if (competition != null && Competition.COMPETITION_LEAGUE.equals(competition.getCompetitionType())) {
                    leagueClubs.addAll(e.refs("participants"));
                }
            }

            seasonLeagueClubs.put(startYear, leagueClubs);

            // SCO-1890: the founders of a league founded after the start (and in no start edition) enter the world
            // on its founding day; their squads are built after the start world (loadLaterClubs)
            Set<String> participants = new HashSet<>();
            for (DataRecord e : r.children()) {
                participants.addAll(e.refs("participants"));
            }
            for (com.rndmodgames.futtoboru.system.data.FoundedLeague f : foundedLeagues) {
                // FOUND-DIV3: a league of a country the start season already plays (the Third Division of 1920)
                // keeps its founders in the start world: they are that country's clubs outside the League
                if (f.founded().isAfter(season.getStartDate()) && !data.playsCountry(r, f.countryDataId())) {
                    for (String club : f.entering()) { // PACK-89: the league-less clubs enter that day too
                        if (!participants.contains(club)) {
                            laterClubs.add(club);
                        }
                    }
                }
            }
            laterSquadSeasons.add(season);

            loadSquads(data, season, dataIds, rng, startYear, leagueClubs, null, season.getStartDate());
            loadFreeAgents(r, season, rng);

            // Editions of this season (participants by runtime club id)
            Map<CompetitionEdition, Competition> editions = new LinkedHashMap<>();
            for (DataRecord e : r.children()) {
                Competition competition = competitionsByDataId.get(e.ref("competition"));
                CompetitionEdition edition = new CompetitionEdition();
                edition.setId(e.runtimeId());
                edition.setDataId(e.id());
                edition.setName(e.str("name"));
                edition.setUrlSource(e.first("sources"));
                List<String> leftOut = new ArrayList<>();
                for (String clubId : e.refs("participants")) {
                    Club club = clubsByDataId.get(clubId);
                    if (club == null) {
                        leftOut.add(clubId);
                        continue;
                    }
                    edition.getParticipantClubsIds().add(club.getId());
                }
                if (namesOnlyRegional(data, competition, leftOut, e, season.getDataId())) {
                    continue; // ARG67-04: a regional division whose clubs are not all in the world: names only
                }
                logLeftOut(e, season.getDataId(), leftOut);
                sourcedQualifying(e, edition);
                startEditions.add(canonical(GameData.EDITION, edition.getDataId()));
                competition.getEditions().add(edition);
                editions.put(edition, competition);
            }

            // Season scripts (league and cup creation) from the editions
            ScriptsLoader.load(season, editions, id -> countriesById(id), c -> authorityFounded(c));
        }
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + seasons.size() + " SEASONS");
        LoadProgress.note(seasons.size() + " SEASONS");
    }

    /**
     * Clubs of a season with their ground, balance and players (squads.json).
     *
     * A person listed in several squads of the season (legacy copied rosters, see docs/data/REVIEW_1888-89.md)
     * keeps today's gameplay: the first squad gets the canonical Person, later squads a runtime copy with the same
     * data id. Lookups by data id return the canonical one.
     */
    /** G-04: the wage bands of a season's {@code contracts.json} (money read in shillings, kept in pounds). */
    private List<com.rndmodgames.futtoboru.data.ContractBand> loadContractBands(GameData data, String season) {
        List<com.rndmodgames.futtoboru.data.ContractBand> bands = new ArrayList<>();
        for (DataRecord r : data.records("contract_band", season)) {
            com.rndmodgames.futtoboru.data.ContractBand b = new com.rndmodgames.futtoboru.data.ContractBand();
            b.setStanding(r.str("standing"));
            b.setCountry(r.str("country")); // WAGE-NOCAP-SCO
            b.setClubs(new ArrayList<>(r.refs("clubs")));
            b.setProfessionalShare(r.decimal("professionalShare").doubleValue());
            b.setSeasonWageMin(com.rndmodgames.futtoboru.data.ContractBand.pounds(r.decimal("seasonWageMin")));
            b.setSeasonWageUncapped(r.isNone("seasonWageMax")); // WAGE-NOCAP: "none" = no maximum at all
            b.setSeasonWageMax(com.rndmodgames.futtoboru.data.ContractBand.pounds(r.decimal("seasonWageMax")));
            b.setSummerWageMin(com.rndmodgames.futtoboru.data.ContractBand.pounds(r.decimal("summerWageMin")));
            b.setSummerWageUncapped(r.isNone("summerWageMax"));
            b.setSummerWageMax(com.rndmodgames.futtoboru.data.ContractBand.pounds(r.decimal("summerWageMax")));
            b.setSummerPayShare(r.decimal("summerPayShare").doubleValue());
            b.setAmateurExpenses(com.rndmodgames.futtoboru.data.ContractBand.pounds(r.decimal("amateurExpenses")));
            b.setMinimumSquad(r.integer("minimumSquad"));
            b.setSquadSize(r.integer("squadSize"));
            b.setConfidence(r.str("confidence"));
            b.setSources(r.strs("sources")); // FILLER-MARK
            bands.add(b);
        }
        return bands;
    }

    /** G-12a: the club economies of a season's {@code economy.json} (admission in pence, money in pounds). */
    private List<com.rndmodgames.futtoboru.data.ClubEconomy> loadEconomies(GameData data, String season) {
        List<com.rndmodgames.futtoboru.data.ClubEconomy> out = new ArrayList<>();
        for (DataRecord r : data.records("economy", season)) {
            com.rndmodgames.futtoboru.data.ClubEconomy e = new com.rndmodgames.futtoboru.data.ClubEconomy();
            e.setStanding(r.str("standing"));
            if (r.has("country")) { // ECO-SCO65: a country's own row of its standing
                e.setCountry(r.str("country"));
            }
            e.setStartingBalance(r.decimal("startingBalance"));
            e.setLeagueAdmissionPence(r.decimal("leagueAdmissionPence").doubleValue());
            e.setCupAdmissionPence(r.decimal("cupAdmissionPence").doubleValue());
            e.setFriendlyAdmissionPence(r.decimal("friendlyAdmissionPence").doubleValue());
            e.setFriendlyCrowd(r.decimal("friendlyCrowd").doubleValue());
            e.setFriendlyCrowdMax(r.integer("friendlyCrowdMax"));
            e.setSubscriptions(r.decimal("subscriptions"));
            e.setOverheads(r.decimal("overheads").doubleValue());
            e.setFriendlyChance(r.decimal("friendlyChance").doubleValue());
            if (r.has("idleFriendlyChance")) { // ARG67R-01
                e.setIdleFriendlyChance(r.decimal("idleFriendlyChance").doubleValue());
            }
            if (r.has("friendlyGuarantee")) {
                e.setFriendlyGuarantee(r.decimal("friendlyGuarantee").doubleValue());
            }
            if (r.has("domesticGuaranteeShare")) {
                e.setDomesticGuaranteeShare(r.decimal("domesticGuaranteeShare").doubleValue());
            }
            if (r.has("friendlyGateShare")) {
                e.setFriendlyGateShare(r.decimal("friendlyGateShare").doubleValue());
            }
            if (r.has("admissionSteps")) {
                java.util.List<Double> steps = new ArrayList<>();
                for (com.badlogic.gdx.utils.JsonValue x = r.raw("admissionSteps").child; x != null; x = x.next) {
                    steps.add(x.asDouble());
                }
                e.setAdmissionSteps(steps.stream().mapToDouble(Double::doubleValue).toArray());
            }
            if (r.has("wageShare")) { // ENG65M-03: the committee's wage share of receipts
                e.setWageShare(r.decimal("wageShare").doubleValue());
            }
            if (r.has("leagueCrowdCarry")) { // CAL-GATE88-B: the clubs' own crowds carried into a season without a curve
                e.setLeagueCrowdCarry(r.bool("leagueCrowdCarry", false));
            }
            if (r.has("leagueCrowdScale")) { // CAL-GATE65b: the League crowd curve on members' money
                java.util.List<Double> levels = new ArrayList<>();
                if (r.has("leagueCrowdLevels")) {
                    for (com.badlogic.gdx.utils.JsonValue x = r.raw("leagueCrowdLevels").child; x != null; x = x.next) {
                        levels.add(x.asDouble());
                    }
                }
                e.setLeagueCrowd(r.decimal("leagueCrowdScale").doubleValue(),
                        r.has("leagueCrowdPull") ? r.decimal("leagueCrowdPull").doubleValue() : 1.0,
                        levels.stream().mapToDouble(Double::doubleValue).toArray());
            }
            e.setConfidence(r.str("confidence"));
            e.setSources(r.strs("sources")); // FILLER-MARK
            out.add(e);
        }
        return out;
    }

    /**
     * FA-QUAL65: a start-season cup edition whose {@code format} dates its qualifying rounds ({@code qualifyingDays})
     * plays them: the edition takes the round count, the days and the clubs entering after the first qualifying round
     * ({@code qualifyingEntry}, start state like the participants). Who comes through is played for (D17).
     */
    private void sourcedQualifying(DataRecord e, CompetitionEdition edition) {
        com.badlogic.gdx.utils.JsonValue f = e.raw("format");
        com.badlogic.gdx.utils.JsonValue days = f != null && f.isObject() ? f.get("qualifyingDays") : null;
        if (days == null || !days.isArray() || days.size == 0) {
            return;
        }
        List<String> out = new ArrayList<>();
        for (com.badlogic.gdx.utils.JsonValue d = days.child; d != null; d = d.next) {
            out.add(d.asString());
        }
        edition.setQualifyingDays(out);
        edition.setQualifyingRounds(f.getInt("qualifyingRounds", out.size()));
        com.badlogic.gdx.utils.JsonValue entry = f.get("qualifyingEntry");
        for (com.badlogic.gdx.utils.JsonValue r = entry != null && entry.isArray() ? entry.child : null; r != null;
                r = r.next) {
            String round = r.getString("round", null);
            com.badlogic.gdx.utils.JsonValue clubs = r.get("clubs");
            for (com.badlogic.gdx.utils.JsonValue c = clubs != null && clubs.isArray() ? clubs.child : null; c != null;
                    c = c.next) {
                Club club = clubsByDataId.get(canonical(GameData.CLUB, c.asString()));
                if (club != null && round != null && edition.getParticipantClubsIds().contains(club.getId())) {
                    edition.getLateEntryIds().add(club.getId());
                    edition.getLateEntryRounds().add(round);
                }
            }
        }
    }

    /** RG-3a: the R a squad rating stands for (R, else the middle of the hand tier), for the man's ceiling. */
    public static double ratingR(GameData.SquadRating rating) {
        return rating.continuous() ? rating.r() : com.rndmodgames.futtoboru.engine.season.Ceiling.tierR(rating.tier());
    }

    /**
     * RG-2: sets a man's reputation from his sourced evidence and rating ({@link com.rndmodgames.futtoboru.system.generators.PlayerFame});
     * a man with no entry gets only the base of his club's band. Deterministic, same value for every club that sees him.
     */
    public static void applyFame(Person person, String standing, GameData.SquadRating rating) {
        applyFame(person, standing, rating, null);
    }

    /** START65-15: as above; a man with no rating entry takes the caps and honours of the squad's {@code fame} table. */
    public static void applyFame(Person person, String standing, GameData.SquadRating rating, GameData.Evidence fame) {
        if (person != null && rating == null && fame != null) {
            com.rndmodgames.futtoboru.system.generators.PlayerFame.Facts facts = new com.rndmodgames.futtoboru.system.generators.PlayerFame.Facts(
                    0, 0, 0, fame.caps() == null ? 0 : fame.caps(),
                    fame.honours() == null ? java.util.List.of() : fame.honours(), false);
            // ARG65-02b (placeholder, D30): a sourced star with no R is credited full strength and a small bonus
            int rep = com.rndmodgames.futtoboru.system.generators.PlayerFame.reputation(standing, facts,
                    com.rndmodgames.futtoboru.system.generators.PlayerFame.FAME_ONLY_STRENGTH);
            person.setReputation(Math.min(com.rndmodgames.futtoboru.system.generators.PlayerFame.MAX,
                    rep + com.rndmodgames.futtoboru.system.generators.PlayerFame.FAME_ONLY_BONUS));
            return;
        }
        if (person == null) {
            return;
        }
        com.rndmodgames.futtoboru.system.generators.PlayerFame.Facts facts = null;
        Double strength = null;
        if (rating != null) {
            GameData.Evidence ev = rating.evidence();
            boolean captain = (ev != null && ev.captain()) || rating.roles().contains("captain-leader");
            facts = new com.rndmodgames.futtoboru.system.generators.PlayerFame.Facts(
                    ev == null || ev.leagueApps() == null ? 0 : ev.leagueApps(),
                    ev == null || ev.leagueGoals() == null ? 0 : ev.leagueGoals(),
                    ev == null || ev.cupApps() == null ? 0 : ev.cupApps(),
                    ev == null || ev.caps() == null ? 0 : ev.caps(),
                    ev == null || ev.honours() == null ? java.util.List.of() : ev.honours(), captain);
            strength = rating.continuous() ? rating.r()
                    : com.rndmodgames.futtoboru.system.generators.PlayerFame.tierStrength(rating.tier());
        }
        int rep = com.rndmodgames.futtoboru.system.generators.PlayerFame.reputation(standing, facts, strength);
        if (fame != null && rating != null && rating.evidence() == null) {
            // FIX-FAST-591B (D31): a banded rating with no evidence is only a filler's (RAT-TOP50 gave the fame-table men
            // one): it never takes a sourced star below what the table credits him (Perfumo under Racing's made-up men)
            applyFame(person, standing, null, fame);
            rep = Math.max(rep, person.getReputation());
        }
        person.setReputation(rep);
    }

    /** RAT-E8 (D46): how a squad rating was made, for the page's "why" line: a hand tier, or the counted evidence. */
    public static com.rndmodgames.futtoboru.data.RatingBasis basisOf(GameData.SquadRating rating) {
        GameData.Evidence ev = rating.evidence();
        // FILL-R: a generated man's banded R has no confidence and no counted facts: no evidence line (as his tier had)
        if (!rating.continuous()) {
            return com.rndmodgames.futtoboru.data.RatingBasis.hand();
        }
        if (ev == null && rating.confidence() == null) { // SEEN-M1: his club's band, an estimate
            return com.rndmodgames.futtoboru.data.RatingBasis.band(rating.r());
        }
        return new com.rndmodgames.futtoboru.data.RatingBasis(com.rndmodgames.futtoboru.data.RatingBasis.Kind.EVIDENCE,
                rating.r(), rating.confidence(), ev == null ? null : ev.leagueApps(),
                ev == null ? null : ev.leagueGoals(), ev == null ? null : ev.cupApps(), ev == null ? null : ev.caps(),
                ev != null && ev.captain());
    }

    /**
     * GD-PACK2: false when the man's moves involve {@code club} but he is registered for the other club on {@code day}
     * (no moves, or a squad of a third club: true).
     */
    public static boolean registeredHere(List<com.rndmodgames.futtoboru.system.data.SquadMove> moves, String club,
            java.time.LocalDate day) {
        if (moves == null || moves.stream().noneMatch(m -> club.equals(m.from()) || club.equals(m.to()))) {
            return true;
        }
        return club.equals(com.rndmodgames.futtoboru.system.data.SquadMove.clubOn(moves, day));
    }

    /**
     * SCO-1890: the squads of the clubs that enter the world on a league's founding day (competitions.json
     * {@code founded}/{@code founders}), built as of that day (ages, engagements to the next 30 April, wages as a
     * league club) after every object of the start world, so the start world's ids and draws never move.
     */
    private void loadLaterClubs(GameData data, IdAllocator dataIds, RandomSource rng) {
        for (Season season : laterSquadSeasons) {
            for (com.rndmodgames.futtoboru.system.data.FoundedLeague f : foundedLeagues) {
                Set<String> only = new HashSet<>(f.founders());
                only.retainAll(laterClubs);
                if (only.isEmpty() || !f.founded().isAfter(season.getStartDate())) {
                    continue;
                }
                // the league's first season (1890-91 for 30 April 1890): engagements to the 30 April after it
                int startYear = com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.firstSeason(
                        f.founded().toLocalDate(), f.countryDataId());
                loadSquads(data, season, dataIds, rng, startYear, only, only, f.founded());
                // PACK-89: then the league-less clubs that enter that day (after the founders: their draws never move),
                // paid as clubs outside the league
                Set<String> outside = new java.util.LinkedHashSet<>(f.leagueless());
                outside.retainAll(laterClubs);
                outside.removeAll(only);
                if (!outside.isEmpty()) {
                    loadSquads(data, season, dataIds, rng, startYear, new HashSet<>(), outside, f.founded());
                }
                // FIX-ENTERS89: entrants with no squad in the start season (11 league-less Scots in an 1889-90 start)
                // are built the way the 1888-89 start builds them, from the latest earlier season that lists them
                Set<String> founders = new java.util.LinkedHashSet<>(f.founders());
                Set<String> unbuilt = new java.util.LinkedHashSet<>(f.entering());
                unbuilt.retainAll(laterClubs);
                unbuilt.removeIf(id -> clubsByDataId.containsKey(canonical(GameData.CLUB, id)));
                List<DataRecord> earlier = new ArrayList<>(data.all(GameData.SEASON));
                java.util.Collections.reverse(earlier);
                for (DataRecord r : earlier) {
                    if (unbuilt.isEmpty()) {
                        break;
                    }
                    if (r.id().equals(season.getDataId())
                            || LocalDateTime.parse(r.str("start")).isAfter(season.getStartDate())) {
                        continue;
                    }
                    Set<String> here = new java.util.LinkedHashSet<>();
                    for (DataRecord sq : data.records("squad", r.id())) {
                        if (unbuilt.contains(sq.ref("club"))) {
                            here.add(sq.ref("club"));
                        }
                    }
                    if (here.isEmpty()) {
                        continue;
                    }
                    Set<String> league = new HashSet<>(here);
                    league.retainAll(founders);
                    Season source = new Season(); // the squads' own season, only to read them (never a season of play)
                    source.setDataId(r.id());
                    source.setClubs(new ArrayList<>());
                    loadSquads(data, source, dataIds, rng, startYear, league, here, f.founded());
                    unbuilt.removeAll(here);
                }
            }
            loadFoundedBeforeStart(data, season, dataIds, rng);
            loadFoundersFromFirstSeason(data, season, dataIds, rng);
            loadCompanions(data, season, dataIds, rng);
        }
    }

    /** FIX-ARG65-WORLD: a companion season starts within this many days of the career's start */
    private static final long COMPANION_REACH_DAYS = 366;

    /**
     * FIX-ARG65-WORLD: a calendar-year start of the modern era (Argentina 1965) that other countries are ticked with
     * takes each such country from its own start season nearest the start day (England and Scotland 1965-66): that
     * season's squads, and its editions as play editions with their creation scripts (kept in
     * {@link #getCompanionScripts()}; the career takes those of the countries it ticks). A country no start season
     * holds near the start has no clubs here, so New Game greys it. After every start id and draw.
     */
    private void loadCompanions(GameData data, Season start, IdAllocator dataIds, RandomSource rng) {
        DataRecord startRecord = data.get(GameData.SEASON, start.getDataId());
        if (startRecord == null || !startRecord.bool("companions", false)
                || !isCalendarYearRecord(startRecord)) {
            return;
        }
        Map<String, DataRecord> nearest = new LinkedHashMap<>();
        Map<String, Long> gaps = new HashMap<>();
        for (DataRecord r : data.all(GameData.SEASON)) {
            if (r.id().equals(start.getDataId()) || !r.has("start") || !data.isStartSeason(r.id())) {
                continue;
            }
            long gap = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(start.getStartDate(),
                    LocalDateTime.parse(r.str("start"))));
            if (gap > COMPANION_REACH_DAYS) {
                continue;
            }
            for (String country : r.refs("countries")) {
                if (startRecord.refs("countries").contains(country) || data.playsCountry(startRecord, country)) {
                    continue;
                }
                if (!nearest.containsKey(country) || gap < gaps.get(country)) {
                    nearest.put(country, r);
                    gaps.put(country, gap);
                }
            }
        }
        for (DataRecord r : new java.util.LinkedHashSet<>(nearest.values())) {
            Set<String> countries = new HashSet<>();
            for (Map.Entry<String, DataRecord> e : nearest.entrySet()) {
                if (e.getValue() == r) {
                    countries.add(e.getKey());
                }
            }
            loadCompanion(data, r, countries, dataIds, rng);
        }
    }

    private void loadCompanion(GameData data, DataRecord r, Set<String> countries, IdAllocator dataIds,
            RandomSource rng) {
        LocalDateTime day = LocalDateTime.parse(r.str("start"));
        int startYear = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(day).getStartYear();
        Season source = new Season(); // the companion's own squads and scripts (never a season of play)
        source.setDataId(r.id());
        source.setStartDate(day);
        source.setClubs(new ArrayList<>());
        source.setCountries(new ArrayList<>());
        for (String country : r.refs("countries")) {
            if (countries.contains(country)) {
                source.getCountries().add(countriesByDataId.get(country));
            }
        }
        for (String country : countries) {
            companionJoins.put(country, day);
        }
        Set<String> leagueClubs = new HashSet<>();
        Map<CompetitionEdition, Competition> editions = new LinkedHashMap<>();
        List<DataRecord> records = new ArrayList<>();
        for (DataRecord e : r.children()) {
            Competition competition = competitionsByDataId.get(e.ref("competition"));
            if (competition == null || competition.getCountryId() == null) {
                continue;
            }
            Country country = countriesById(competition.getCountryId());
            if (country == null || !countries.contains(country.getDataId())) {
                continue;
            }
            records.add(e);
            if (Competition.COMPETITION_LEAGUE.equals(competition.getCompetitionType())) {
                leagueClubs.addAll(e.refs("participants"));
            }
        }
        Set<String> here = new java.util.LinkedHashSet<>();
        for (DataRecord sq : data.records("squad", r.id())) {
            DataRecord club = data.get(GameData.CLUB, sq.ref("club"));
            // FIX-FACUP-252: a club of another country that plays in a ticked country's league (Cardiff in the English
            // divisions) loads with it
            if (club != null && (countries.contains(club.ref("country")) || leagueClubs.contains(club.id()))) {
                here.add(club.id());
            }
        }
        seasonLeagueClubs.computeIfAbsent(startYear, k -> new HashSet<>()).addAll(leagueClubs);
        loadSquads(data, source, dataIds, rng, startYear, leagueClubs, here, day);
        for (DataRecord e : records) {
            Competition competition = competitionsByDataId.get(e.ref("competition"));
            CompetitionEdition edition = new CompetitionEdition();
            edition.setId(e.runtimeId());
            edition.setDataId(e.id());
            edition.setName(e.str("name"));
            edition.setUrlSource(e.first("sources"));
            List<String> leftOut = new ArrayList<>();
            for (String clubId : e.refs("participants")) {
                Club club = clubsByDataId.get(clubId);
                if (club == null) {
                    leftOut.add(clubId);
                    continue;
                }
                edition.getParticipantClubsIds().add(club.getId());
            }
            if (namesOnlyRegional(data, competition, leftOut, e, r.id())) {
                continue; // ARG67-04: names only
            }
            logLeftOut(e, r.id(), leftOut);
            sourcedQualifying(e, edition);
            startEditions.add(canonical(GameData.EDITION, edition.getDataId()));
            companionEditions.add(canonical(GameData.EDITION, edition.getDataId()));
            companionStarts.put(canonical(GameData.EDITION, edition.getDataId()), day);
            competition.getEditions().add(edition);
            editions.put(edition, competition);
        }
        ScriptsLoader.load(source, editions, id -> countriesById(id), c -> authorityFounded(c));
        for (com.rndmodgames.futtoboru.data.scripts.BasicScript script : source.getSeasonScripts()) {
            // FIX-COMPANION-SEASON: the league is made, dated and labelled on its own season (1965-66), never the
            // career's (an Argentine 1 January 1965 start gave England's leagues the 1964-65 calendar)
            script.getScriptValues().put(ScriptsLoader.SEASON_START, day);
        }
        companionScripts.addAll(source.getSeasonScripts());
        Log.info(Log.DATA_LOADING, "Companion season " + r.id() + " for " + countries + ": " + here.size() + " clubs, "
                + editions.size() + " editions");
    }

    /** FIX-ARG65-WORLD: true when the edition came from a companion season (another country's start season) */
    public boolean isCompanionEdition(CompetitionEdition edition) {
        synchronized (DatabaseLoader.class) {
            return edition != null && edition.getDataId() != null
                    && companionEditions.contains(canonical(GameData.EDITION, edition.getDataId()));
        }
    }

    /**
     * FIX-COMPANION-SEASON: the day a companion edition's own season starts (England 1965-66: 1 April 1965), or null
     * for any other edition. A ticked country joins the career on that day: its competitions wait for their scripts.
     */
    public LocalDateTime getCompanionStart(CompetitionEdition edition) {
        synchronized (DatabaseLoader.class) {
            return edition == null || edition.getDataId() == null ? null
                    : companionStarts.get(canonical(GameData.EDITION, edition.getDataId()));
        }
    }

    /**
     * FIX-COMPANION-SEASON: the day a ticked country of a companion season joins the career (England and Scotland:
     * 1 April 1965 in an Argentina 1965 start), or null when the country is no companion. Before it, its clubs play no
     * competition (no charity cup of the season before either).
     */
    public LocalDateTime getCompanionJoin(String countryDataId) {
        synchronized (DatabaseLoader.class) {
            return countryDataId == null ? null : companionJoins.get(countryDataId);
        }
    }

    /** FIX-ARG65-WORLD: the creation scripts of the companion seasons' editions (leagues and cups), data order */
    public List<com.rndmodgames.futtoboru.data.scripts.BasicScript> getCompanionScripts() {
        synchronized (DatabaseLoader.class) {
            return new ArrayList<>(companionScripts);
        }
    }

    /**
     * ARG-PLAY-7: a league founded after the start in a country the start season plays (the Argentine Association
     * Football League of 21 February 1893 in an Argentina 1891 start) whose founders are not in the start world (Lomas,
     * Flores, Quilmes, the English High School were in no 1891 squad): each founder's squad comes from the league's
     * first data season (Argentina 1893), built as of the founding day, so it enters with its own men. After every
     * start id; a career whose start season lists every founder (England's Third Division) reads nothing here.
     */
    private void loadFoundersFromFirstSeason(GameData data, Season start, IdAllocator dataIds, RandomSource rng) {
        DataRecord startRecord = data.get(GameData.SEASON, start.getDataId());
        for (com.rndmodgames.futtoboru.system.data.FoundedLeague f : foundedLeagues) {
            if (!f.founded().isAfter(start.getStartDate()) || !data.playsCountry(startRecord, f.countryDataId())
                    || !calendarYearCountry(f)) { // England's Third Division keeps its rule (founders in the world)
                continue;
            }
            Set<String> missing = new java.util.LinkedHashSet<>();
            for (String id : f.founders()) {
                if (!clubsByDataId.containsKey(canonical(GameData.CLUB, id))) {
                    missing.add(id);
                }
            }
            if (missing.isEmpty()) {
                continue;
            }
            int first = com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.firstSeason(
                    f.founded().toLocalDate(), f.countryDataId());
            String label = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forSeason(first,
                    f.countryDataId()).label();
            if (data.get(GameData.SEASON, label) == null) {
                continue; // no data season: the founders are made from their records on the day (fillShort)
            }
            Set<String> here = new java.util.LinkedHashSet<>();
            for (DataRecord sq : data.records("squad", label)) {
                if (missing.contains(sq.ref("club"))) {
                    here.add(sq.ref("club"));
                }
            }
            if (here.isEmpty()) {
                continue;
            }
            Season source = new Season(); // the squads' own season, only to read them (never a season of play)
            source.setDataId(label);
            source.setClubs(new ArrayList<>());
            loadSquads(data, source, dataIds, rng, first, here, here, f.founded());
            withTheirLeague.addAll(here);
        }
    }

    /**
     * ARG-PLAY-7: true when the club (data id) was built from its founded league's first season and enters the world
     * with that league on its day (New Game leaves it out of the start world even when its country is selected).
     */
    public boolean entersWithItsLeague(String clubDataId) {
        return clubDataId != null && withTheirLeague.contains(clubDataId);
    }

    /**
     * START-1892 (the Scotland gap): a league founded on or before the start day whose founders have no squad in the
     * start season (the Scottish League in an 1892-93 start) gets them from the latest earlier season that lists
     * them, as of the start day, so LeagueFoundingDay.atStart can found it. After every start id; an 1888-89 start
     * has no such league, so its ids never move.
     */
    private void loadFoundedBeforeStart(GameData data, Season start, IdAllocator dataIds, RandomSource rng) {
        int startYear = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(start.getStartDate())
                .getStartYear();
        for (com.rndmodgames.futtoboru.system.data.FoundedLeague f : foundedLeagues) {
            // FOUND-DIV3: a league of a country the start season plays (England's Third Division sections in a
            // 1925-26 start) has its clubs in the start world already, or never had them: nothing to borrow
            // FIX-ARG65-WORLD: nor the 1888 founders of a league the era left behind (LeagueFoundingDay.withinReach)
            if (!com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.withinReach(f, start.getStartDate())
                    || f.founded().isAfter(start.getStartDate())
                    || data.playsCountry(data.get(GameData.SEASON, start.getDataId()), f.countryDataId())) {
                continue;
            }
            Set<String> missing = new java.util.LinkedHashSet<>();
            for (String id : f.founders()) {
                if (!clubsByDataId.containsKey(canonical(GameData.CLUB, id))) {
                    missing.add(id);
                }
            }
            // PACK-89: the league-less clubs too, after the founders, and only from a squad at most
            // LEAGUELESS_SQUAD_YEARS old (an 1890-91 Queen's Park is not borrowed for a 1925 start: it stays out)
            Set<String> outside = new java.util.LinkedHashSet<>();
            for (String id : f.leagueless()) {
                if (!missing.contains(id) && !clubsByDataId.containsKey(canonical(GameData.CLUB, id))) {
                    outside.add(id);
                }
            }
            List<DataRecord> earlier = new ArrayList<>(data.all(GameData.SEASON));
            java.util.Collections.reverse(earlier);
            for (DataRecord r : earlier) {
                if (missing.isEmpty()) {
                    break;
                }
                if (r.id().equals(start.getDataId())
                        || LocalDateTime.parse(r.str("start")).isAfter(start.getStartDate())) {
                    continue;
                }
                Set<String> here = new HashSet<>();
                for (DataRecord sq : data.records("squad", r.id())) {
                    if (missing.contains(sq.ref("club"))) {
                        here.add(sq.ref("club"));
                    }
                }
                if (here.isEmpty()) {
                    continue;
                }
                Season source = new Season(); // the squads' own season, only to read them (never a season of play)
                source.setDataId(r.id());
                source.setClubs(new ArrayList<>());
                loadSquads(data, source, dataIds, rng, startYear, here, here, start.getStartDate());
                missing.removeAll(here);
            }
            for (DataRecord r : earlier) {
                if (outside.isEmpty()) {
                    break;
                }
                LocalDateTime from = LocalDateTime.parse(r.str("start"));
                if (r.id().equals(start.getDataId()) || from.isAfter(start.getStartDate())
                        || from.getYear() < start.getStartDate().getYear() - LEAGUELESS_SQUAD_YEARS) {
                    continue;
                }
                Set<String> here = new java.util.LinkedHashSet<>();
                for (DataRecord sq : data.records("squad", r.id())) {
                    if (outside.contains(sq.ref("club"))) {
                        here.add(sq.ref("club"));
                    }
                }
                if (here.isEmpty()) {
                    continue;
                }
                Season source = new Season();
                source.setDataId(r.id());
                source.setClubs(new ArrayList<>());
                loadSquads(data, source, dataIds, rng, startYear, new HashSet<>(), here, start.getStartDate());
                outside.removeAll(here);
            }
        }
    }

    /** SCO-1890: the leagues founded during the game, in data order. */
    public List<com.rndmodgames.futtoboru.system.data.FoundedLeague> getFoundedLeagues() {
        return java.util.Collections.unmodifiableList(foundedLeagues);
    }

    /**
     * FOUND-DIV3: a founder of a league founded during the game that is not in the world (no squad in the start
     * season: a club of a later pack, such as Aberdare Athletic in a 1919-20 career) is made from its club record on
     * the founding day: name, place, country, the starting balance of a League club, and its ground from the data
     * (the ground of its latest squad on or before the season, else of its earliest later one; none when no season
     * lists one). It has no men: the founding signs them by the rule every club short of men follows. Registered so
     * later lookups by data id find it. No draw.
     *
     * @param dataId the club's data id
     * @param season the start year of the season it enters
     * @param ids    the game's id allocator (a ground another club already plays at gets a new number)
     * @return the club, or null when the data has no record of it
     */
    public Club foundingClubFromRecord(String dataId, int season, IdAllocator ids) {
        GameData data = gameData;
        DataRecord record = data != null ? data.get(GameData.CLUB, dataId) : null;
        if (record == null) {
            return null;
        }
        Club club = new Club();
        club.setId(record.runtimeId());
        club.setDataId(record.id());
        club.setName(com.rndmodgames.futtoboru.system.data.ClubNames.nameIn(data, record, season));
        club.setFullName(record.str("fullName", record.str("name")));
        club.setUrlSource(record.first("sources"));
        club.setYear(record.integer("founded"));
        club.setCountry(countriesByDataId.get(record.ref("country")));
        club.setStateHistory(com.rndmodgames.futtoboru.system.data.StatesByDate.stateHistoryOf(record)); // W65-15
        club.setPlace(placesByDataId.get(record.ref("place")));
        com.rndmodgames.futtoboru.system.data.Provinces.apply(club, record.str("province", null)); // FIX-ASMR-03
        club.setClubBalance(startingBalance(season, club.getDataId(), true));
        DataRecord ground = groundOf(data, record.id(), season);
        if (ground != null) {
            Stadium stadium = new Stadium();
            stadium.setId(squadGrounds.add(ground.id()) ? ground.runtimeId() : ids.nextId());
            stadium.setDataId(ground.id());
            stadium.setName(ground.str("name"));
            stadium.setBuiltYear(ground.integer("opened"));
            stadium.setCapacity(capacityOf(data, ground, season));
            stadium.setValue(ground.decimal("value"));
            stadium.setDescription(ground.str("description"));
            stadium.setUrlSource(ground.first("sources"));
            stadium.setLandValue(ground.decimal("landValue"));
            stadium.setOwned(ground.bool("ownedByClub", false));
            stadium.setAnnualRent(ground.decimal("annualRent"));
            applyTenure(stadium, ground, season);
            stadium.setClubOwnerId(club.getId());
            club.setStadium(stadium);
        } else {
            // no season lists its ground (Stalybridge Celtic): a ground of its own, named for the club, holding the
            // default capacity (finances/rules.json default-ground-capacity, placeholder D30) until research adds one
            Stadium stadium = new Stadium();
            stadium.setId(ids.nextId());
            stadium.setName(club.getName() + " Ground");
            stadium.setCapacity(capacityOf(data, null, season));
            stadium.setClubOwnerId(club.getId());
            club.setStadium(stadium);
        }
        clubs.add(club);
        clubsById.put(club.getId(), club);
        clubsByDataId.put(club.getDataId(), club);
        if (club.getCountry() != null) {
            clubsByCountry.computeIfAbsent(club.getCountry().getId(), k -> new ArrayList<>()).add(club);
        }
        return club;
    }

    /**
     * CLUB-ARRIVALS (WORLD_DIVERGENCE §6): a club a later pack lists that enters a running career as a non-league club:
     * its record (name, place, country), the starting balance of a club outside the League for {@code year}, and the
     * ground of its squad in {@code squadSeason} (else its data ground as {@link #foundingClubFromRecord} finds it,
     * else one named for the club). Not registered in the database: the save's object is the only one (FIX-SOAK175).
     * No men (see {@link #arrivalMen}). No draw.
     *
     * @param inUse true for a stadium id some club of the game already holds (that ground gets a new number)
     * @return the club, or null when the data has no record of it
     */
    public Club arrivalClub(String dataId, String squadSeason, int year, IdAllocator ids,
            java.util.function.LongPredicate inUse) {
        GameData data = gameData;
        DataRecord record = data != null ? data.get(GameData.CLUB, dataId) : null;
        if (record == null) {
            return null;
        }
        Club club = new Club();
        club.setId(record.runtimeId());
        club.setDataId(record.id());
        club.setName(com.rndmodgames.futtoboru.system.data.ClubNames.nameIn(data, record, year));
        club.setFullName(record.str("fullName", record.str("name")));
        club.setUrlSource(record.first("sources"));
        club.setYear(record.integer("founded"));
        club.setCountry(countriesByDataId.get(record.ref("country")));
        club.setStateHistory(com.rndmodgames.futtoboru.system.data.StatesByDate.stateHistoryOf(record)); // W65-15
        club.setPlace(placesByDataId.get(record.ref("place")));
        com.rndmodgames.futtoboru.system.data.Provinces.apply(club, record.str("province", null)); // FIX-ASMR-03
        club.setClubBalance(startingBalance(year, club.getDataId(), false));
        DataRecord ground = null;
        DataRecord squad = squadOf(data, record.id(), squadSeason);
        if (squad != null && squad.ref("ground") != null) {
            ground = data.get(GameData.GROUND, squad.ref("ground"));
        }
        if (ground == null) {
            ground = groundOf(data, record.id(), year);
        }
        Stadium stadium = new Stadium();
        if (ground != null) {
            long id = ground.runtimeId();
            stadium.setId(inUse != null && inUse.test(id) ? ids.nextId() : id);
            stadium.setDataId(ground.id());
            stadium.setName(ground.str("name"));
            stadium.setBuiltYear(ground.integer("opened"));
            stadium.setCapacity(capacityOf(data, ground, year));
            stadium.setValue(ground.decimal("value"));
            stadium.setDescription(ground.str("description"));
            stadium.setUrlSource(ground.first("sources"));
            stadium.setLandValue(ground.decimal("landValue"));
            stadium.setOwned(ground.bool("ownedByClub", false));
            stadium.setAnnualRent(ground.decimal("annualRent"));
            applyTenure(stadium, ground, year);
        } else {
            stadium.setId(ids.nextId());
            stadium.setName(club.getName() + " Ground");
            stadium.setCapacity(capacityOf(data, null, year));
        }
        stadium.setClubOwnerId(club.getId());
        club.setStadium(stadium);
        return club;
    }

    /**
     * CLUB-ARRIVALS: the men of an arriving club's squad in {@code squadSeason} (a pack's {@code squads.json}), as of
     * {@code day}: each a copy of his data person (same id), attributes generated as of that day, his squad position
     * and any sourced rating (RAT-01/RAT-E4). No engagement: the club signs them ({@code ContractManager}). A man
     * {@code skip} names (already in the game: he stays where the save has him, SEASON_PACKS §5), or registered for
     * another club that day (GD-PACK2), is left out. One stream per man, forked from {@code rng}.
     */
    public List<Player> arrivalMen(String clubDataId, String squadSeason, LocalDateTime day,
            java.util.function.Predicate<String> skip, RandomSource rng) {
        List<Player> out = new ArrayList<>();
        GameData data = gameData;
        DataRecord sq = data == null ? null : squadOf(data, clubDataId, squadSeason);
        if (sq == null) {
            return out;
        }
        Map<String, List<com.rndmodgames.futtoboru.system.data.SquadMove>> moves = new HashMap<>();
        for (com.rndmodgames.futtoboru.system.data.SquadMove m : data.squadMoves(squadSeason)) {
            moves.computeIfAbsent(m.person(), k -> new ArrayList<>()).add(m);
        }
        // POS-b: the arriving men are read against the era's usual shape of the club's country that season
        com.rndmodgames.futtoboru.data.TeamShape shape = com.rndmodgames.futtoboru.engine.team.ClubShape.eraShape(
                com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(day.toLocalDate()),
                countryOfClub(data, clubDataId));
        Map<String, Position> positions = data.squadPositions(sq, shape);
        java.util.Set<String> unsourcedIds = data.placeholderPositions(sq); // FIX-CB65
        java.util.Set<Player> unsourced = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        Map<String, GameData.SquadRating> ratings = "off".equals(System.getProperty("futtoboru.ratings"))
                ? java.util.Collections.emptyMap() : data.squadRatings(sq);
        Map<String, GameData.Evidence> fameOf = data.squadFame(sq); // START65-15
        int year = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(day.toLocalDate());
        for (String personId : sq.refs("players")) {
            Person canonical = personsByDataId.get(personId);
            if (canonical == null || canonical.getBirthDate() == null || (skip != null && skip.test(personId))
                    || !registeredHere(moves.get(personId), clubDataId, day.toLocalDate())) {
                continue;
            }
            Person person = copyOf(canonical, canonical.getId());
            Player player = new Player();
            player.setId(person.getId());
            player.setPerson(person);
            RandomSource playerRng = rng.fork("player:" + person.getId());
            new PlayerAttributeGenerator().generatePlayerAttributes(player, person, day, playerRng.fork("attributes"));
            player.setPosition(positions.get(personId));
            if (unsourcedIds.contains(personId)) {
                unsourced.add(player);
            }
            GameData.SquadRating rating = ratings.get(personId);
            if (rating != null && rating.continuous()) {
                DataRecord personRecord = data.get(GameData.PERSON, personId);
                com.rndmodgames.futtoboru.system.generators.RatingProfile.applyContinuous(player, player.getPosition(),
                        rating.r(), com.rndmodgames.futtoboru.system.generators.RatingProfile.ageOn(
                                personRecord == null ? null : personRecord.str("born"), year),
                        rating.roles(), playerRng.fork("rating"));
            } else if (rating != null) {
                com.rndmodgames.futtoboru.system.generators.RatingProfile.apply(player, player.getPosition(),
                        rating.tier(), rating.roles(), playerRng.fork("rating"));
            }
            if (rating != null) {
                player.setRatingBasis(basisOf(rating));
                com.rndmodgames.futtoboru.engine.season.Ceiling.assignSourced(player, ratingR(rating), day.toLocalDate()); // RG-3a
            }
            applyFame(person, com.rndmodgames.futtoboru.data.ContractBand.forClub(getContractBands(year), clubDataId,
                    seasonLeagueClubs.getOrDefault(year, java.util.Set.of()).contains(clubDataId)).getStanding(),
                    rating, fameOf.get(personId)); // RG-2
            out.add(player);
        }
        com.rndmodgames.futtoboru.system.generators.PositionAssigner.fillMissing(out, shape);
        if (com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(year, countryOfClub(data, clubDataId))) {
            com.rndmodgames.futtoboru.system.generators.PositionAssigner.modernBacks(out, unsourced); // FIX-CB65
        }
        return out;
    }

    /** FIX-CB65: a club's country data id (null when unknown) */
    private static String countryOfClub(GameData data, String clubDataId) {
        DataRecord club = data.get(GameData.CLUB, clubDataId);
        return club == null ? null : club.ref("country");
    }

    /** CLUB-ARRIVALS: the club's squad record in a season's squads.json, or null. */
    private static DataRecord squadOf(GameData data, String clubDataId, String season) {
        for (DataRecord sq : data.records("squad", season)) {
            DataRecord club = data.get(GameData.CLUB, sq.ref("club"));
            if (club != null && clubDataId.equals(club.id())) {
                return sq;
            }
        }
        return null;
    }

    /** FOUND-DIV3: the club's ground in the data for a season (see {@link #foundingClubFromRecord}), or null. */
    private static DataRecord groundOf(GameData data, String clubDataId, int season) {
        DataRecord before = null;
        int beforeYear = Integer.MIN_VALUE;
        DataRecord after = null;
        int afterYear = Integer.MAX_VALUE;
        for (DataRecord s : data.all(GameData.SEASON)) {
            if (!s.has("start")) {
                continue;
            }
            int year = recordYear(s);
            for (DataRecord sq : data.records("squad", s.id())) {
                if (!clubDataId.equals(sq.ref("club")) || sq.ref("ground") == null) {
                    continue;
                }
                DataRecord g = data.get(GameData.GROUND, sq.ref("ground"));
                if (g == null) {
                    continue;
                }
                if (year <= season && year > beforeYear) {
                    before = g;
                    beforeYear = year;
                } else if (year > season && year < afterYear) {
                    after = g;
                    afterYear = year;
                }
            }
        }
        return before != null ? before : after;
    }

    /**
     * START65-09: a squad's own posts in the data: the man in its top post, its chairman (both people.json records,
     * sourced or labelled placeholders) and its yearly wage bill in its own money; any of them may be null.
     */
    public record SquadPosts(Person manager, Person president, java.math.BigDecimal wageBill, boolean secretaryRun,
            java.time.LocalDate secretaryRunUntil) {
    }

    /** CLUB-NOMGR: true when the start squad of this club (data id) says it is run by a secretary and committee */
    public boolean isSecretaryRun(String clubDataId) {
        return isSecretaryRun(clubDataId, null);
    }

    /** CLUB-NOMGR-b: as above, but false from the squad's {@code managerPostUntil} day (the board appoints a manager) */
    public boolean isSecretaryRun(String clubDataId, java.time.LocalDate date) {
        SquadPosts p = getSquadPosts(clubDataId);
        return p != null && p.secretaryRun()
                && (date == null || p.secretaryRunUntil() == null || date.isBefore(p.secretaryRunUntil()));
    }

    /** START65-09: the posts the start season's squad of this club (data id) names, or null when it names none */
    public SquadPosts getSquadPosts(String clubDataId) {
        return clubDataId == null ? null : squadPosts.get(clubDataId);
    }

    /** SCO-1890: true when the club (data id) enters the world on a later founding day, not at the start. */
    public boolean entersLater(String clubDataId) {
        return clubDataId != null && laterClubs.contains(clubDataId);
    }

    /**
     * @param only  null: the start world (every squad but the later clubs'); else only these clubs (SCO-1890)
     * @param start the day the squads are built as of (the season's start, or the founding day)
     */
    private void loadSquads(GameData data, Season season, IdAllocator dataIds, RandomSource rng, int startYear,
            Set<String> leagueClubs, Set<String> only, LocalDateTime start) {
        Set<String> listed = squadListed;
        Set<String> usedGrounds = squadGrounds;
        int copies = 0;
        Map<String, List<com.rndmodgames.futtoboru.system.data.SquadMove>> moves = new HashMap<>();
        for (com.rndmodgames.futtoboru.system.data.SquadMove m : data.squadMoves(season.getDataId())) {
            moves.computeIfAbsent(m.person(), k -> new ArrayList<>()).add(m);
        }

        List<DataRecord> squads = data.records("squad", season.getDataId());
        int squadsDone = 0;
        for (DataRecord sq : squads) {
            LoadProgress.count("load_count_squads", squadsDone++, squads.size()); // LOAD-H1: the bar's count
            DataRecord clubRecord = data.get(GameData.CLUB, sq.ref("club"));
            if (only == null ? laterClubs.contains(clubRecord.id()) : !only.contains(clubRecord.id())) {
                continue; // SCO-1890: a later club is built in its own pass
            }
            if (clubsByDataId.containsKey(clubRecord.id())) {
                Log.error(Log.DATA_LOADING, "GameData", sq.where()
                        + ": club `" + clubRecord.id() + "` has a second squad this season, skipped");
                continue;
            }
            Club club = new Club();
            club.setId(clubRecord.runtimeId());
            club.setDataId(clubRecord.id());
            club.setName(com.rndmodgames.futtoboru.system.data.ClubNames.nameIn(data, clubRecord, startYear));
            club.setFullName(clubRecord.str("fullName", clubRecord.str("name")));
            club.setUrlSource(clubRecord.first("sources"));
            club.setYear(clubRecord.integer("founded"));
            club.setCountry(countriesByDataId.get(clubRecord.ref("country")));
            club.setStateHistory(com.rndmodgames.futtoboru.system.data.StatesByDate.stateHistoryOf(clubRecord)); // W65-15
            club.setPlace(placesByDataId.get(clubRecord.ref("place")));
            com.rndmodgames.futtoboru.system.data.Provinces.apply(club, clubRecord.str("province", null)); // FIX-ASMR-03
            // G-12a: a squad's own balance, else its standing's starting balance (economy.json)
            club.setClubBalance(sq.has("balance") ? sq.decimal("balance")
                    : startingBalance(startYear, club.getDataId(), leagueClubs.contains(club.getDataId())));
            // ECO-COVER: only a club with no balance in data at all (no squad balance, no economy row of its standing)
            club.setBalanceFromFallback(!sq.has("balance") && !hasEconomyRow(startYear, club.getDataId(),
                    leagueClubs.contains(club.getDataId())));

            if (sq.has("subscriptions")) { // ECO65-PH2: the club's own members' money (pounds a year)
                club.setSubscriptions(sq.decimal("subscriptions"));
            }
            if (sq.has("leagueCrowdAverage")) { // ENG65C-04: its sourced League home average (people)
                club.setLeagueCrowdAverage(sq.integer("leagueCrowdAverage"));
            }
            if (sq.has("foreignGuarantee")) { // ECO65-PH3: what the club pays a foreign visitor (shillings)
                club.setForeignGuarantee(sq.decimal("foreignGuarantee"));
            }
            // START65-09: the squad's own top post and chairman (people.json), for the start (PackPosts)
            boolean secretaryRun = "secretary".equals(sq.str("managerPost", null));
            if (sq.ref("manager") != null || sq.ref("president") != null || secretaryRun) {
                squadPosts.put(club.getDataId(), new SquadPosts(personsByDataId.get(sq.ref("manager")),
                        personsByDataId.get(sq.ref("president")),
                        sq.has("wageBill") ? sq.decimal("wageBill") : null, secretaryRun,
                        secretaryRun && sq.str("managerPostUntil", null) != null
                                ? java.time.LocalDate.parse(sq.str("managerPostUntil", null)) : null));
            }
            if (sq.ref("currency") != null && sq.has("balance")) { // ARG65-08: books stated in the pack's own money
                packBooks.put(club.getDataId(), new com.rndmodgames.futtoboru.engine.finances.PackBooks.Row(
                        sq.ref("currency"), sq.decimal("balance"), sq.has("wageBill") ? sq.decimal("wageBill") : null,
                        sq.has("socios") ? sq.integer("socios") : 0, sq.ref("president"),
                        "means".equals(sq.str("wageBillFit", null))));
            }

            // Ground
            if (sq.ref("ground") != null) {
                DataRecord g = data.get(GameData.GROUND, sq.ref("ground"));
                Stadium stadium = new Stadium();
                // a ground shared by two clubs: the second club gets its own copy (same data id)
                stadium.setId(usedGrounds.add(g.id()) ? g.runtimeId() : dataIds.nextId());
                stadium.setDataId(g.id());
                stadium.setName(g.str("name"));
                stadium.setBuiltYear(g.integer("opened"));
                stadium.setCapacity(capacityOf(data, g, startYear));
                stadium.setValue(g.decimal("value"));
                stadium.setDescription(g.str("description"));
                stadium.setUrlSource(g.first("sources"));
                stadium.setLandValue(g.decimal("landValue"));
                stadium.setOwned(g.bool("ownedByClub", false));
                stadium.setAnnualRent(g.decimal("annualRent"));
                applyTenure(stadium, g, startYear);
                stadium.setClubOwnerId(club.getId());
                club.setStadium(stadium);
            }

            // Players (E-01: this season's position and any sourced dribbling come from the squad entry)
            // POS-b (D31): a squad is read against the era's usual shape of its country that season (no sheet yet)
            com.rndmodgames.futtoboru.data.TeamShape shape = com.rndmodgames.futtoboru.engine.team.ClubShape.eraShape(
                    startYear, clubRecord.ref("country"));
            Map<String, Position> positions = data.squadPositions(sq, shape);
            java.util.Set<String> unsourcedIds = data.placeholderPositions(sq); // FIX-CB65
            java.util.Set<Player> unsourced = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            Map<String, Integer> dribbling = data.squadDribbling(sq);
            Map<String, Integer> footballIq = data.squadFootballIq(sq); // FUT-03 IQ-03
            // RAT-01 (D39): a sourced rating tier and role notes set the man's attributes; no entry = generated ones.
            // -Dfuttoboru.ratings=off ignores them (to compare with the generated squads)
            Map<String, GameData.SquadRating> ratings = "off".equals(System.getProperty("futtoboru.ratings"))
                    ? java.util.Collections.emptyMap() : data.squadRatings(sq);
            Map<String, GameData.Evidence> fameOf = data.squadFame(sq); // START65-15
            com.rndmodgames.futtoboru.data.ContractBand band = com.rndmodgames.futtoboru.data.ContractBand.forClub(
                    getContractBands(startYear), club.getDataId(), leagueClubs.contains(club.getDataId()));
            // the club's money (economy, starting balance) stays that of its standing, whatever band its wages read
            String economyStanding = band.getStanding();
            // WAGE-NOCAP-SCO: a League club starts on its country's own band when the data gives one (a Scottish
            // League club: the Scottish band; same as ContractManager.bandOf), else the common band (D80: data only)
            if (leagueClubs.contains(club.getDataId()) && club.getCountry() != null) {
                band = com.rndmodgames.futtoboru.data.ContractBand.forStanding(getContractBands(startYear),
                        club.getDataId(), band.getStanding(), club.getCountry().getDataId());
            }
            // WAGE-NOCAP: a band with no maximum starts on the wage band of an ordinary League club (the bill fits it)
            band = com.rndmodgames.futtoboru.engine.contracts.UncappedWages.resolve(band, "middling",
                    start.toLocalDate(), null);
            // RULE-WAGE: a League club's squad starts within the maximum wage (none before 1901)
            band = com.rndmodgames.futtoboru.engine.contracts.WageCap.capped(band,
                    com.rndmodgames.futtoboru.engine.contracts.WageCap.forStanding(band.getStanding(), startYear));
            // ARG-PLAY-3 (D71 Q4): a club under a strictly amateur body starts with members only, no wages
            if (club.getCountry() != null && strictAmateurCountry(club.getCountry().getDataId(), start.toLocalDate())) {
                band = band.amateurOnly();
            }
            Map<Player, String> placeholders = new LinkedHashMap<>();
            // RAT-E5 (D62): a squad with any evidence-scored entry (R) gives its unrated men the c = 0 prior, not the coin
            boolean evidencePack = ratings.values().stream().anyMatch(x -> x.r() != null);
            Map<Player, String> priorMen = new LinkedHashMap<>();
            Map<Player, String> ratedMen = new LinkedHashMap<>();
            for (String personId : sq.refs("players")) {
                // GD-PACK2: a man with a sourced move is registered for the `from` club until its date, then `to`:
                // on the start date only that club's squad holds him (the later date moves him, SquadMoves)
                if (!registeredHere(moves.get(personId), clubRecord.id(), start.toLocalDate())) {
                    continue;
                }
                Person person = personsByDataId.get(personId);
                if (!listed.add(personId)) {
                    person = copyOf(person, dataIds.nextId());
                    copies++;
                }
                Player player = createPlayer(person, club, start, dataIds, rng, startYear, band);
                player.setPosition(positions.get(personId));
                if (unsourcedIds.contains(personId)) {
                    unsourced.add(player);
                }
                GameData.SquadRating rating = ratings.get(personId);
                if (rating != null && rating.continuous()) {
                    // RAT-E4 (D62): scored from evidence, R drives the attributes (age step from a full birth date)
                    DataRecord personRecord = data.get(GameData.PERSON, personId);
                    com.rndmodgames.futtoboru.system.generators.RatingProfile.applyContinuous(player,
                            player.getPosition(), rating.r(),
                            com.rndmodgames.futtoboru.system.generators.RatingProfile.ageOn(
                                    personRecord == null ? null : personRecord.str("born"), startYear),
                            rating.roles(), rng.fork("player:" + person.getId()).fork("rating"));
                } else if (rating != null) {
                    com.rndmodgames.futtoboru.system.generators.RatingProfile.apply(player, player.getPosition(),
                            rating.tier(), rating.roles(), rng.fork("player:" + person.getId()).fork("rating"));
                }
                applyFame(person, economyStanding, rating, fameOf.get(personId)); // RG-2
                if (rating != null) {
                    ratedMen.put(player, personId);
                    player.setRatingBasis(basisOf(rating)); // RAT-E8: the page's "why" line
                    com.rndmodgames.futtoboru.engine.season.Ceiling.assignSourced(player, ratingR(rating), start.toLocalDate()); // RG-3a
                }
                if (rating == null && evidencePack) {
                    priorMen.put(player, personId); // RAT-E5: the c = 0 prior, once positions are filled
                } else if (rating == null && leagueClubs.contains(club.getDataId())
                        && !"off".equals(System.getProperty("futtoboru.ratings"))) {
                    placeholders.put(player, personId);
                }
                if (dribbling.containsKey(personId)) {
                    player.setDribbling(dribbling.get(personId).floatValue());
                }
                if (footballIq.containsKey(personId)) {
                    player.setFootballIq(footballIq.get(personId).floatValue());
                }
                club.getPlayers().add(player);
            }
            // E-01b: a squad player without a positions entry (a validator warning) gets the slot the squad is
            // shortest of, so every squad can field its shape (POS-b: the era's, a 4-2-4 in 1965)
            int filled = com.rndmodgames.futtoboru.system.generators.PositionAssigner.fillMissing(club.getPlayers(),
                    shape);
            if (com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(startYear, clubRecord.ref("country"))) {
                // FIX-CB65: a back four needs centre-halves; only a placeholder position moves
                com.rndmodgames.futtoboru.system.generators.PositionAssigner.modernBacks(club.getPlayers(), unsourced);
            }
            // RAT-02: an unrated man of a League squad takes the tier 2-3 band of his own line (his position is known now)
            for (Map.Entry<Player, String> e : placeholders.entrySet()) {
                Player p = e.getKey();
                com.rndmodgames.futtoboru.system.generators.RatingProfile.applyPlaceholder(p, p.getPosition(),
                        rng.fork("player:" + p.getId()).fork("placeholder"));
                com.rndmodgames.futtoboru.engine.season.Ceiling.assignDerived(p, start.toLocalDate()); // RG-3a: from his new attributes, no dice
                if (dribbling.containsKey(e.getValue())) {
                    p.setDribbling(dribbling.get(e.getValue()).floatValue());
                }
                if (footballIq.containsKey(e.getValue())) {
                    p.setFootballIq(footballIq.get(e.getValue()).floatValue());
                }
            }
            if (!priorMen.isEmpty()) {
                // RAT-E5: club-and-position reserve level from the club's men with evidence (confidence >= 0.5)
                Map<com.rndmodgames.futtoboru.data.Position, List<Double>> lineR = new java.util.HashMap<>();
                for (Map.Entry<Player, String> re : ratedMen.entrySet()) {
                    Player p = re.getKey();
                    GameData.SquadRating sr = ratings.get(re.getValue());
                    if (sr != null && sr.r() != null && sr.confidence() != null && sr.confidence() >= 0.5
                            && p.getPosition() != null) {
                        lineR.computeIfAbsent(p.getPosition(), k -> new ArrayList<>()).add(sr.r());
                    }
                }
                boolean amateur = com.rndmodgames.futtoboru.data.ContractBand.AMATEUR.equals(band.getStanding());
                for (Map.Entry<Player, String> e : priorMen.entrySet()) {
                    Player p = e.getKey();
                    double r = com.rndmodgames.futtoboru.system.generators.RatingProfile.priorR(
                            lineR.get(p.getPosition()), amateur);
                    p.setRatingBasis(com.rndmodgames.futtoboru.data.RatingBasis.prior(r));
                    DataRecord personRecord = data.get(GameData.PERSON, e.getValue());
                    com.rndmodgames.futtoboru.system.generators.RatingProfile.applyContinuous(p, p.getPosition(), r,
                            com.rndmodgames.futtoboru.system.generators.RatingProfile.ageOn(
                                    personRecord == null ? null : personRecord.str("born"), startYear),
                            java.util.Collections.emptyList(), rng.fork("player:" + p.getId()).fork("rating"));
                    com.rndmodgames.futtoboru.engine.season.Ceiling.assignSourced(p, r, start.toLocalDate()); // RG-3a
                    if (dribbling.containsKey(e.getValue())) {
                        p.setDribbling(dribbling.get(e.getValue()).floatValue());
                    }
                    if (footballIq.containsKey(e.getValue())) {
                        p.setFootballIq(footballIq.get(e.getValue()).floatValue());
                    }
                }
            }
            if (filled > 0) {
                Log.warn(Log.DATA_LOADING, "GameData", "season " + season.getDataId() + ": " + filled
                        + " players of " + club.getDataId() + " have no position in the data; assigned a " + shape.label() + " slot");
            }
            // FIX-STOKE: reserves on expenses, a League club's wages within what its ground takes (no draw)
            boolean league = leagueClubs.contains(club.getDataId());
            if (sq.has("wageBill")) { // START65-09: the squad's own yearly bill (1965-66 pack) sets its wages
                com.rndmodgames.futtoboru.engine.contracts.StartingTerms.fitToBill(club, band,
                        billInPounds(data, club, sq.ref("currency"), sq.decimal("wageBill"), start.toLocalDate()));
            } else {
                com.rndmodgames.futtoboru.engine.contracts.StartingTerms.fit(club, band,
                        com.rndmodgames.futtoboru.data.ClubEconomy.forStanding(getEconomies(startYear),
                                economyStanding),
                        league ? leagueClubs.size() - 1 : 0);
            }

            if (only == null) {
                season.getClubs().add(club); // SCO-1890: a later club is no start-season club
            }
            clubs.add(club);
            clubsById.put(club.getId(), club);
            clubsByDataId.put(club.getDataId(), club);
            clubsByCountry.get(club.getCountry().getId()).add(club);
        }

        personCopies += copies;
        if (copies > 0) {
            Log.warn(Log.DATA_LOADING, "GameData", "season "
                    + season.getDataId() + ": " + copies + " squad places are people already listed in another squad;"
                    + " they play as separate copies until the data review (docs/data/REVIEW_1888-89.md)");
        }
        Log.info(Log.DATA_LOADING, "FINISHED LOADING " + season.getClubs().size() + " SEASON CLUBS");
        LoadProgress.note(season.getClubs().size() + " SEASON CLUBS");
    }

    /**
     * START-89b: the men a start season lists as free on its first day (released at the retained lists): players
     * with generated attributes, the slot the free pool is shortest of and the tier 2-3 band of an unrated man; no
     * club and no contract. {@code NewCareerBuilder} puts them among the game's free agents.
     */
    private void loadFreeAgents(DataRecord seasonRecord, Season season, RandomSource rng) {
        for (String personId : seasonRecord.refs("freeAgents")) {
            Person person = personsByDataId.get(personId);
            if (person == null || !squadListed.add(personId)) {
                continue; // unknown man, or one a squad already holds
            }
            Player player = new Player();
            player.setId(person.getId());
            player.setPerson(person);
            RandomSource playerRng = rng.fork("player:" + person.getId());
            new PlayerAttributeGenerator().generatePlayerAttributes(player, person, season.getStartDate(),
                    playerRng.fork("attributes"));
            season.getFreeAgents().add(player);
        }
        com.rndmodgames.futtoboru.system.generators.PositionAssigner.fillMissing(season.getFreeAgents());
        for (Player p : season.getFreeAgents()) {
            com.rndmodgames.futtoboru.system.generators.RatingProfile.applyPlaceholder(p, p.getPosition(),
                    rng.fork("player:" + p.getId()).fork("placeholder"));
            com.rndmodgames.futtoboru.engine.season.Ceiling.assignDerived(p, season.getStartDate() == null ? null : season.getStartDate().toLocalDate()); // RG-3a
        }
    }

    private Person copyOf(Person canonical, long runtimeId) {
        Person copy = new Person();
        copy.setId(runtimeId);
        copy.setDataId(canonical.getDataId());
        copy.setName(canonical.getName());
        copy.setLastname(canonical.getLastname());
        copy.setCountry(canonical.getCountry());
        copy.setBirthDate(canonical.getBirthDate());
        copy.setLanguages(new ArrayList<>(canonical.getLanguages()));
        copy.setHomeLanguage(canonical.getHomeLanguage());
        copy.setBirthArea(canonical.getBirthArea());
        copy.setParentsOrigin(canonical.getParentsOrigin());
        return copy;
    }

    /**
     * A loaded player: attributes, his engagement for the season (G-04: one season to 30 April, terms from the club's
     * wage band) and an occupation.
     */
    private Player createPlayer(Person person, Club club, LocalDateTime start, IdAllocator dataIds, RandomSource rng,
            int startYear, com.rndmodgames.futtoboru.data.ContractBand band) {
        Player player = new Player();

        // one stream per player (runtime ids of data are stable), so load order does not matter
        RandomSource playerRng = rng.fork("player:" + person.getId());

        // players and persons share ids (a Player is the football role of a Person)
        player.setId(person.getId());
        player.setPerson(person);

        // FIX-AGES: the man's age on the season's start date (was birth date + 20 years, so every man was "20" and
        // took the same age adjustment); a season without a date falls back to that old estimate
        LocalDateTime seasonStartDate = start != null ? start
                : person.getBirthDate().plusYears(20);
        new PlayerAttributeGenerator().generatePlayerAttributes(player, person, seasonStartDate,
                playerRng.fork("attributes"));

        // The season's engagement (ids from the data range: they are made at load)
        // ARG-PLAY-1: on the calendar year the engagement is the start day's year (1893 ends 31 December 1893)
        // FIX-CAL-COUNTRY: on the club's country's calendar (an Irish club in an Argentine 1893 career is in its
        // 1892-93 engagements on 1 January 1893, to 30 April)
        String clubCountry = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.countryOf(club);
        int contractSeason = start == null ? startYear
                : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCalendarYear(clubCountry)
                        ? start.getYear()
                        : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCalendarYear()
                                ? com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(clubCountry,
                                        start.toLocalDate())
                                : startYear;
        PlayerContract contract = PlayerContractGenerator.generateSeasonContract(player, club, seasonStartDate,
                contractSeason, band, dataIds, playerRng.fork("contract"));
        if (contract != null) {
            club.addPlayerContract(contract);
        }

        // Professional players won't get occupations (full-time football)
        PlayerProfessionAssigner.assignProfession(player, club, contract != null ? contract.getContractType() : null,
                playerRng.fork("profession"));

        if (person.getCurrentClubId() == null) {
            person.setCurrentClubId(club.getId());
        }
        return player;
    }

    /** Sets {@code set<Attribute><suffix>(Integer)} for each attribute (e.g. setStrengthBonus). */
    private void applyAttributes(Object target, Map<String, Integer> attrs, String suffix) {
        for (Map.Entry<String, Integer> a : attrs.entrySet()) {
            String name = "set" + Character.toUpperCase(a.getKey().charAt(0)) + a.getKey().substring(1) + suffix;
            try {
                Method m = target.getClass().getMethod(name, Integer.class);
                m.invoke(target, a.getValue());
            } catch (ReflectiveOperationException e) {
                Log.error(Log.DATA_LOADING, "GameData",
                        "no " + name + " on " + target.getClass().getSimpleName());
            }
        }
    }

    private String regionKey(String regionName, Long countryId) {
        return (regionName == null ? "" : regionName.toUpperCase(Locale.ROOT)) + "_" + countryId;
    }

    // ------------------------------------------------------------------------------------------------- getters

    /** @return the game data the database was built from (with its error/warning report) */
    public GameData getGameData() {
        return gameData;
    }

    /** R-11a: the languages, rate areas and rates of the data (null before the first load) */
    public LanguageData getLanguageData() {
        return languageData;
    }

    /** NP-04: the regional papers of the data (never null: an empty press reads the fallback paper) */
    public com.rndmodgames.futtoboru.engine.messages.Press getPress() {
        return press != null ? press : com.rndmodgames.futtoboru.engine.messages.Press.none();
    }

    /** R-02: the registration rules, wages, origins and origin clubs of the data (null before the first load) */
    public RecruitmentData getRecruitmentData() {
        return recruitmentData;
    }

    /** @return how many squad places are runtime copies of a person already listed in another squad */
    public int getPersonCopies() {
        return personCopies;
    }

    /**
     * G-04: the wage bands for the season starting in {@code startYear}: those of the latest data season starting
     * on or before it (1889-90 plays on 1888-89's until the data has its own), else the earliest data season's, else
     * the built-in bands.
     */
    /** G-12a: the starting balance of a club of the season starting in {@code startYear}, by its standing */
    private BigDecimal startingBalance(int startYear, String clubDataId, boolean leagueClub) {
        String standing = com.rndmodgames.futtoboru.data.ContractBand.forClub(getContractBands(startYear), clubDataId,
                leagueClub).getStanding();
        return com.rndmodgames.futtoboru.data.ClubEconomy.forStanding(getEconomies(startYear), standing)
                .getStartingBalance();
    }

    /** ECO-COVER: true when the data's economy rows hold a row for the club's standing (its starting balance is data) */
    private boolean hasEconomyRow(int startYear, String clubDataId, boolean leagueClub) {
        String standing = com.rndmodgames.futtoboru.data.ContractBand.forClub(getContractBands(startYear), clubDataId,
                leagueClub).getStanding();
        for (com.rndmodgames.futtoboru.data.ClubEconomy e : getEconomies(startYear)) {
            if (e != null && e.getStanding() != null && e.getStanding().equals(standing)) {
                return true;
            }
        }
        return false;
    }

    /** G-12a: the club economies of the latest data season starting on or before {@code startYear} (may be empty) */
    public List<com.rndmodgames.futtoboru.data.ClubEconomy> getEconomies(int startYear) {
        return getEconomies(startYear, calendarYearRules());
    }

    /**
     * POL-02: the same for a club's own calendar ({@code calendarYear}: the club's country plays on the calendar year,
     * so its rows are the calendar-year season's, not the career's): the rows in force in {@code startYear}, the
     * earlier row when no row starts that year.
     */
    public List<com.rndmodgames.futtoboru.data.ClubEconomy> getEconomies(int startYear, boolean calendarYear) {
        synchronized (DatabaseLoader.class) {
            java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ClubEconomy>> m =
                    calendarYear && !calendarYearEconomies.isEmpty() ? calendarYearEconomies : economies;
            Map.Entry<Integer, List<com.rndmodgames.futtoboru.data.ClubEconomy>> e = m.floorEntry(startYear);
            if (e == null) {
                e = m.firstEntry();
            }
            return e != null ? e.getValue() : java.util.Collections.emptyList();
        }
    }

    /**
     * LOAD-02: true when a career may play this edition: one the game made (no data id) or one of the start season's
     * data editions. A data edition of any other season is reference (D17) and never counts as a season of play.
     */
    public boolean isPlayEdition(CompetitionEdition edition) {
        if (edition == null) {
            return false;
        }
        if (edition.getDataId() == null) {
            return true;
        }
        synchronized (DatabaseLoader.class) {
            return startEditions.contains(canonical(GameData.EDITION, edition.getDataId()));
        }
    }

    /**
     * G-12a: the League clubs (data ids) of the start season (LOAD-02: never a later season's real members). Read
     * only before the game's League has its clubs; after that the save's members decide (ContractManager.standingOf).
     */
    public Set<String> getSeasonLeagueClubs(int startYear) {
        synchronized (DatabaseLoader.class) {
            Map.Entry<Integer, Set<String>> e = seasonLeagueClubs.floorEntry(startYear);
            if (e == null) {
                e = seasonLeagueClubs.firstEntry();
            }
            return e != null ? e.getValue() : java.util.Collections.emptySet();
        }
    }

    /** POL-02: tests put an economy row of a data season in force from {@code startYear} (as the loader does) */
    public void putEconomiesForTest(int startYear, boolean calendarYear,
            List<com.rndmodgames.futtoboru.data.ClubEconomy> rows) {
        synchronized (DatabaseLoader.class) {
            (calendarYear ? calendarYearEconomies : economies).put(startYear, rows);
        }
    }

    /** ARG-PLAY-2b: true when the career runs on a calendar year: its wage bands and economies are keyed "1893" */
    private static boolean calendarYearRules() {
        return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCalendarYear();
    }

    public List<com.rndmodgames.futtoboru.data.ContractBand> getContractBands(int startYear) {
        synchronized (DatabaseLoader.class) {
            java.util.TreeMap<Integer, List<com.rndmodgames.futtoboru.data.ContractBand>> m =
                    calendarYearRules() && !calendarYearBands.isEmpty() ? calendarYearBands : contractBands;
            Map.Entry<Integer, List<com.rndmodgames.futtoboru.data.ContractBand>> e = m.floorEntry(startYear);
            if (e == null) {
                e = m.firstEntry();
            }
            return e != null ? e.getValue() : com.rndmodgames.futtoboru.data.ContractBand.defaults();
        }
    }

    /**
     * @return the complete list of Seasons
     */
    public List<Season> getSeasons() {

        //
        return seasons;
    }

    public List<Authority> getAuthorities() {
        return authorities;
    }

    /**
     * @return the complete list of Continents
     */
    public List<Continent> getContinents(){

        //
        return continents;
    }

    /** @return every country, in data order */
    public List<Country> getCountries() {
        return countries;
    }

    /** @return every club that has a squad, in data order */
    public List<Club> getClubs() {
        return clubs;
    }

    /**
     * @return the complete list of Professions
     */
    public List<Profession> getProfessions() {
        return professions;
    }

    /** @return the canonical loaded people (one per record of people.json) */
    public List<Person> getPersons() {
        return persons;
    }

    public void setPersons(List<Person> persons) {
        this.persons = persons;
    }

    /**
     * @return the List of selectable or not Player Professions
     */
    public List<Profession> getSelectableProfessions() {

        //
        if (selectableProfessions.isEmpty()) {

            for (Profession profession : professions) {

                if (profession.getPlayerSelectable()) {

                    selectableProfessions.add(profession);
                }
            }

        }

        return selectableProfessions;
    }

    public List<Competition> getCompetitionsByAuthority(Authority authority){

        return null;
    }

    public List<Competition> getCompetitionsByCountry(Country country) {

        return null;
    }

    /**
     * Returns a Country by runtime ID or null if doesn't exist
     */
    public Country getCountryById(Long id) {
        return id == null ? null : countriesById.get(id);
    }

    /** @return a Continent by data id (aliases followed) or null */
    public Continent getContinentByDataId(String dataId) {
        return continentsByDataId.get(canonical(GameData.CONTINENT, dataId));
    }

    /** @return an occupation of amateur players by data id (aliases followed) or null */
    public PlayerProfession getPlayerProfessionByDataId(String dataId) {
        return playerProfessionsByDataId.get(canonical(GameData.OCCUPATION, dataId));
    }

    /** @return a Country by data id (e.g. {@code england}, aliases followed) or null */
    public Country getCountryByDataId(String dataId) {
        return countriesByDataId.get(canonical(GameData.COUNTRY, dataId));
    }

    /**
     * @param A Continent
     * @return the list of available Countries by Continent
     */
    public List<Country> getCountriesByContinent(Continent continent){

        //
        return countriesByContinent.get(continent.getId());
    }

    /**
     * @param A Country
     * @return the list of available Leagues by Continent
     */
    public List<League> getLeaguesByCountry(Country country){

        //
        return leaguesByCountry.get(country.getId());
    }

    /**
     * @param a League
     * @return the list of available Clubs by League
     */
    public List<Club> getClubsByLeague(League league) {

        return clubsByLeague.get(league.getId());
    }

    public List<Club> getClubsByCountry(Country country){

        return clubsByCountry.get(country.getId());
    }

    /**
     * @param id
     * @return a Club by runtime ID or null
     */
    public Club getClubById(Long id) {
        return id == null ? null : clubsById.get(id);
    }

    /** @return a Club by data id (aliases followed) or null */
    public Club getClubByDataId(String dataId) {
        return clubsByDataId.get(canonical(GameData.CLUB, dataId));
    }

    /**
     * FIX-START-TERMS-MN (D31): a start squad's yearly wage bill in engine pounds. Contracts are fitted in pounds and
     * {@code BookMoney.assign} turns them into the club's money once; a bill the pack states in its own money (m$n)
     * is divided by that money's rate first, so it is converted once and not twice. Pounds (or no rate) unchanged.
     */
    public static java.math.BigDecimal billInPounds(GameData data, Club club, String currency, java.math.BigDecimal bill,
            java.time.LocalDate day) {
        if (bill == null || currency == null || club.getCountry() == null) {
            return bill;
        }
        java.math.BigDecimal rate = com.rndmodgames.futtoboru.engine.finances.BookMoney
                .perPound(club.getCountry().getDataId(), currency, data, day);
        return rate == null ? bill : bill.divide(rate, 6, java.math.RoundingMode.HALF_UP);
    }

    /** ARG65-08: the books the loaded pack's squads state in their own money, by club data id */
    public Map<String, com.rndmodgames.futtoboru.engine.finances.PackBooks.Row> getPackBooks() {
        return packBooks;
    }

    /** @return the canonical Person with this data id (aliases followed) or null */
    public Person getPersonByDataId(String dataId) {
        return personsByDataId.get(canonical(GameData.PERSON, dataId));
    }

    /** @return a Competition by data id (aliases followed) or null */
    public Competition getCompetitionByDataId(String dataId) {
        return competitionsByDataId.get(canonical(GameData.COMPETITION, dataId));
    }

    /** @return a Season by data id (aliases followed) or null */
    public Season getSeasonByDataId(String dataId) {
        return seasonsByDataId.get(canonical(GameData.SEASON, dataId));
    }

    /**
     * @param id
     * @return a Profession by runtime ID or null
     */
    public Profession getProfessionById(Long id) {
        return id == null ? null : professionsById.get(id);
    }

    /** @return a Profession by data id (e.g. {@link Profession#MANAGER}) or null */
    public Profession getProfessionByDataId(String dataId) {
        return professionsByDataId.get(canonical(GameData.PROFESSION, dataId));
    }

    private String canonical(String kind, String dataId) {
        if (dataId == null) {
            return null;
        }
        String c = gameData != null ? gameData.resolve(kind, dataId) : null;
        return c != null ? c : dataId.toLowerCase(Locale.ROOT);
    }

    /** @return the occupations of amateur players by runtime id (data order) */
    public Map<Long, PlayerProfession> getAllPlayerProfessions() {
        return Collections.unmodifiableMap(playerProfessions);
    }

    /** @return the nationality modifier for a country runtime id, or null */
    public NationalityModifier getNationalityModifier(Long countryId) {
        return nationalityModifiers.get(countryId);
    }

    /** @return the region modifier for a region name (any case) in a country, or null */
    public RegionModifier getRegionModifier(String regionName, Long countryId) {
        return regionModifiers.get(regionKey(regionName, countryId));
    }

    /** @return the first names the generator uses for a country (empty when there are none) */
    public List<String> getFirstNames(Country country) {
        List<String> names = country == null ? null : firstNamesByCountry.get(country.getId());
        return names == null ? Collections.emptyList() : names;
    }

    /**
     * RG-1b: the name pool of a country (core/names/&lt;country&gt;.json), else the default country's
     * (DC-06w, D80: the one {@code transfers/markets.json} flags {@code default: true}), else null (no pools loaded).
     */
    public com.rndmodgames.futtoboru.system.generators.NamePool getNamePool(Country country) {
        com.rndmodgames.futtoboru.system.generators.NamePool pool = country == null ? null : namePools.get(country.getDataId());
        return pool != null ? pool
                : namePools.get(com.rndmodgames.futtoboru.engine.country.CountryContext.economyDefault());
    }

    /** FIX-ARGREV-01: the country's OWN name pool (core/names/&lt;country&gt;.json), null when it has none (no default fallback) */
    public com.rndmodgames.futtoboru.system.generators.NamePool getOwnNamePool(Country country) {
        return country == null ? null : namePools.get(country.getDataId());
    }

    /** @return the last names the generator uses for a country (empty when there are none) */
    public List<String> getLastNames(Country country) {
        List<String> names = country == null ? null : lastNamesByCountry.get(country.getId());
        return names == null ? Collections.emptyList() : names;
    }

    /**
     * Add a Club
     */
    public void addClub(Club club) {

        //
        if (!clubsById.containsKey(club.getId())) {
            clubs.add(club);
            clubsById.put(club.getId(), club);
        }
    }

    public HashMap<Long, List<Club>> getClubsByCountry() {
        return clubsByCountry;
    }

    public void setClubsByCountry(HashMap<Long, List<Club>> clubsByCountry) {
        this.clubsByCountry = clubsByCountry;
    }

    public List<Competition> getCompetitions() {
        return competitions;
    }

    public void setCompetitions(List<Competition> competitions) {
        this.competitions = competitions;
    }

    public Authority getMainAuthority() {
        return mainAuthority;
    }

    public void setMainAuthority(Authority mainAuthority) {
        this.mainAuthority = mainAuthority;
    }

    /**
     * ARG67-04: true for the edition of a regional division (a {@code kind: regional} body's pyramid) that lists a
     * club the world does not hold (no squad): the division is names only that season (a seeded table, no league), so
     * the edition is neither played nor scripted (logged once, not as an error)
     */
    private static boolean namesOnlyRegional(GameData data, Competition competition, List<String> leftOut,
            DataRecord edition, String season) {
        if (leftOut.isEmpty() || competition == null || !com.rndmodgames.futtoboru.engine.season.RegionalLeagues
                .isRegionalDivision(data, competition.getDataId())) {
            return false;
        }
        Log.info(Log.DATA_LOADING, edition.where() + ": regional division " + competition.getDataId() + " is names only in "
                + season + " (" + leftOut.size() + " clubs without a squad)");
        return true;
    }

    /** POL-29: clubs with no squad in a season are left out of its edition: one summary line (log file), never stderr */
    private static void logLeftOut(DataRecord edition, String season, List<String> leftOut) {
        if (!leftOut.isEmpty()) {
            Log.error(Log.DATA_LOADING, "GameData", edition.where() + ": " + leftOut.size() + " clubs have no squad in season "
                    + season + ", left out: " + leftOut);
        }
    }
}

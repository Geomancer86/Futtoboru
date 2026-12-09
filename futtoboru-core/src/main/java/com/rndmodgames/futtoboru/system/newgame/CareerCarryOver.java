package com.rndmodgames.futtoboru.system.newgame;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.ScriptsManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.IdAllocator;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerProfessionAssigner;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;

/**
 * CARRY-89 (producer 4 Dec): New Game, a later start season, "Carry on my career". The start world of the new season
 * (a fresh {@link SaveGame} from the season's data) receives the player's club as it stands in his season-1 save:
 * <ul>
 * <li>the club: its men (attributes, birth dates, contracts, condition, fans), balance and books, ground, committee,
 * supporters, record book, tactics and training, and its played matches; League membership and the new season's
 * fixtures stay those of the fresh world;</li>
 * <li>the secretary: his person (reputation, fame), career record and moves, his notes on men;</li>
 * <li>history: every edition of a season before the new one, as PLAYED in the save (final table, champion, cup
 * winner), replaces the fresh world's (the real results are reference data, D17), and every club's record book is
 * the one the save played; the game's start date is the new season's (CARRY-89b: the world's scripts run from it)
 * and the history screens show the played season from its carried edition, not the real one;</li>
 * <li>the rest of the world (other clubs, AI squads, Alliance, rules) is the fresh world's. A man of the player's club
 * who also stands in an AI squad stays with the player: the AI club loses him and, under eleven, signs a generated
 * local man. The fresh club's own men who were not in the save leave for the free-agent pool.</li>
 * </ul>
 * Ids: data records keep their registry number (the same in both worlds); every game id the save allocated (generated
 * men, contracts, matches, editions) gets a new number from the fresh world's allocator, and every reference to it in
 * what is carried follows. Deterministic: the same two worlds give the same result.
 */
public final class CareerCarryOver {

    private static final String TAG = "CareerCarryOver";

    /** The least men an AI club keeps after losing one to the player's club. */
    public static final int MIN_SQUAD = 11;

    private static final Pattern SEASON = Pattern.compile("(\\d{4})-(\\d{2})");

    /** Club fields that stay the fresh world's: who the club is, its League and the new season's fixtures. */
    private static final Set<String> CLUB_KEEPS = Set.of("id", "dataId", "currentLeague", "proposedMatches",
            "scheduledMatches", "reserveFriendlies");

    /** Static data and world objects a carried object may point at but never owns: never walked for ids. */
    private static final List<Class<?>> NOT_OWNED = List.of(Club.class, Competition.class, League.class,
            Authority.class, Country.class, com.rndmodgames.futtoboru.data.State.class,
            com.rndmodgames.futtoboru.data.City.class, com.rndmodgames.futtoboru.data.Place.class,
            com.rndmodgames.futtoboru.data.Continent.class, com.rndmodgames.futtoboru.data.Profession.class,
            com.rndmodgames.futtoboru.data.Season.class, com.rndmodgames.futtoboru.data.Message.class);

    private CareerCarryOver() {
    }

    /**
     * What the carry-over did (for the New Game screen's summary and the tests). {@code seasonEndSignings}: the men
     * (their ids in the new world) the committee engaged for the club while it finished the save's season (the
     * rollover fills a squad left short, BUG-12): carried as the club's men, like the save's own.
     */
    public record Result(SaveGame game, Club club, Map<Long, Long> remapped, List<Long> takenFromAi,
            List<Long> releasedToFreeAgents, List<Long> generatedForAi, int editionsCarried,
            List<Long> seasonEndSignings) {

        public Result(SaveGame game, Club club, Map<Long, Long> remapped, List<Long> takenFromAi,
                List<Long> releasedToFreeAgents, List<Long> generatedForAi, int editionsCarried) {
            this(game, club, remapped, takenFromAi, releasedToFreeAgents, generatedForAi, editionsCarried, List.of());
        }

        /** This result with the men the committee engaged while it finished the save's season */
        public Result withSeasonEndSignings(List<Long> signed) {
            return new Result(game, club, remapped, takenFromAi, releasedToFreeAgents, generatedForAi,
                    editionsCarried, List.copyOf(signed));
        }
    }

    /**
     * FIX-CARRYOVER: the club's men in {@code club} whose person is not one of {@code before} (the club's men before
     * the committee finished the season), by their id in {@code club}'s world, in squad order.
     */
    public static List<Long> joinedSince(Set<Person> before, Club club) {
        List<Long> out = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && !before.contains(p.getPerson())) {
                out.add(p.getPerson().getId());
            }
        }
        return out;
    }

    /** The persons of {@code club}'s men, by identity (the carry-over moves these very objects) */
    public static Set<Person> menOf(Club club) {
        Set<Person> out = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null) {
                out.add(p.getPerson());
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the whole path

    /**
     * The whole carry-over: finishes the save's season first when it is before the fresh world's season
     * ({@link #finishSeason}, the committee runs the club to the rollover), then {@link #transplant}. The application
     * is left bound to the save; the caller binds the returned game (as New Game does).
     */
    public static Result carryOver(Futtoboru app, SaveGame played, SaveGame fresh) {
        Club mine = played.getCurrentClub();
        Set<Person> before = mine != null ? menOf(mine) : Set.of();
        if (needsSeasonEnd(played, fresh)) {
            finishSeason(app, played);
        }
        Result result = transplant(played, fresh);
        return mine != null ? result.withSeasonEndSignings(joinedSince(before, result.club())) : result;
    }

    /**
     * @return true when the save stands before the rollover (1 May) that closes the season before the fresh world's:
     *         its season must be finished first
     */
    public static boolean needsSeasonEnd(SaveGame played, SaveGame fresh) {
        return needsSeasonEnd(played, fresh.getGameDate());
    }

    /**
     * CARRY-89b: {@link #needsSeasonEnd(SaveGame, SaveGame)} before the fresh world exists (New Game finishes the save's
     * season on its own database, then builds the new season's): {@code freshStart} is the new season's start.
     */
    public static boolean needsSeasonEnd(SaveGame played, LocalDateTime freshStart) {
        LocalDate rollover = SeasonCalendar.forSeason(seasonOf(freshStart) - 1).rolloverDay();
        return played.getGameDate().toLocalDate().isBefore(rollover);
    }

    /**
     * The committee runs the save's club to the end of its season (the 1 May rollover, {@link CommitteeHoliday} with
     * {@link CommitteeHoliday.Until#SEASON_END}): every remaining match is played, the tables close, the cup is won.
     * Binds {@code app} to the save with fresh engine managers; no autosave is written.
     *
     * @throws IllegalStateException when the holiday does not reach the rollover (dismissed, stuck)
     */
    public static void finishSeason(Futtoboru app, SaveGame played) {
        app.startLoadedGame(played);
        ScriptsManager scripts = new ScriptsManager(app);
        AuthorityManager authority = new AuthorityManager(app);
        app.setScriptsManager(scripts);
        app.setGameEngine(new FuttoboruGameEngine(app, scripts, authority));
        app.getGameEngine().getAutosave().setEnabled(false);
        CommitteeHoliday holiday = app.getGameEngine().startHoliday(CommitteeHoliday.Until.SEASON_END, null);
        CommitteeHoliday.End end = holiday.run();
        if (end != CommitteeHoliday.End.REACHED) {
            throw new IllegalStateException("the season did not finish: " + end + " on " + played.getGameDate());
        }
        Log.info(Log.ENGINE_GAME, TAG, "The save's season finished on " + played.getGameDate());
    }

    // ------------------------------------------------------------------------------------------------ the transplant

    /**
     * Moves the player's club, secretary and played history from {@code played} into {@code fresh} (changed in place
     * and returned in the result). {@code played} gives up the carried objects: do not use it afterwards.
     *
     * @throws IllegalArgumentException when the save has no club or the fresh world lacks it
     */
    public static Result transplant(SaveGame played, SaveGame fresh) {
        Person owner = played.getOwner();
        Club from = owner != null && owner.getCurrentClubId() != null ? played.getClubById(owner.getCurrentClubId())
                : null;
        if (from == null) {
            throw new IllegalArgumentException("the save has no club of the player's");
        }
        Club to = findClub(fresh, from);
        if (to == null) {
            throw new IllegalArgumentException("the new season has no " + from.getDataId());
        }
        int freshSeason = seasonOf(fresh.getGameDate());

        // 1. what is carried
        Map<Long, Person> persons = new TreeMap<>();
        persons.put(owner.getId(), owner);
        for (Player p : from.getPlayers()) {
            if (p != null && p.getPerson() != null) {
                persons.put(p.getPerson().getId(), p.getPerson());
            }
        }
        for (Long staffId : from.getStaff().values()) {
            Person staff = personById(played, staffId);
            if (staff != null) {
                persons.put(staff.getId(), staff);
            }
        }
        List<Match> matches = new ArrayList<>(from.getPlayedMatches());
        Map<String, List<CompetitionEdition>> editions = playedEditions(played, freshSeason);

        // 2. new numbers for the save's game ids, in id order (deterministic)
        IdAllocator ids = fresh.getIdAllocator();
        Set<Long> gameIds = new java.util.TreeSet<>();
        for (Person p : persons.values()) {
            gameIds.add(p.getId());
        }
        for (PlayerContract c : from.getPlayerContracts()) {
            gameIds.add(c.getId());
        }
        for (Match m : matches) {
            gameIds.add(m.getId());
        }
        for (List<CompetitionEdition> list : editions.values()) {
            for (CompetitionEdition e : list) {
                gameIds.add(e.getId());
            }
        }
        Map<Long, Long> remap = new LinkedHashMap<>();
        for (Long id : gameIds) {
            if (id != null && id >= IdAllocator.GAME_START) {
                remap.put(id, ids.nextId());
            }
        }

        // 3. the fresh world lets go of the carried men (same data id) and of its own version of the club's squad
        Set<Long> carriedDataIds = new LinkedHashSet<>();
        Set<String> carriedKeys = new LinkedHashSet<>();
        for (Person p : persons.values()) {
            if (p.getId() != null && p.getId() < IdAllocator.GAME_START) {
                carriedDataIds.add(p.getId());
            }
            if (p.getDataId() != null) {
                carriedKeys.add(p.getDataId());
            }
        }
        List<Long> takenFromAi = new ArrayList<>();
        Map<Club, Player> shortClubs = new LinkedHashMap<>();
        for (Club club : fresh.getAllClubs()) {
            if (club == to) {
                continue;
            }
            for (Player p : new ArrayList<>(club.getPlayers())) {
                if (isCarried(p, carriedDataIds, carriedKeys)) {
                    dropFromClub(club, p);
                    takenFromAi.add(p.getId());
                    shortClubs.putIfAbsent(club, p);
                }
            }
        }
        List<Long> released = new ArrayList<>();
        for (Player p : new ArrayList<>(to.getPlayers())) {
            if (!isCarried(p, carriedDataIds, carriedKeys)) {
                dropFromClub(to, p);
                if (p.getPerson() != null) {
                    p.getPerson().setPreviousClubId(to.getId());
                }
                if (!containsSame(fresh.getFreeAgents(), p)) {
                    fresh.getFreeAgents().add(p);
                }
                released.add(p.getId());
            }
        }
        fresh.getFreeAgents().removeIf(p -> isCarried(p, carriedDataIds, carriedKeys));
        fresh.getAllPlayers().removeIf(p -> isCarried(p, carriedDataIds, carriedKeys));
        fresh.getAllPersons().removeIf(p -> p != null && (carriedDataIds.contains(p.getId())
                || (p.getDataId() != null && carriedKeys.contains(p.getDataId()))));
        fresh.getCandidates().removeIf(c -> c != null && isCarried(c.getPlayer(), carriedDataIds, carriedKeys));
        Person freshOwner = fresh.getOwner();
        if (freshOwner != null) {
            fresh.getAllPersons().removeIf(p -> p == freshOwner);
        }

        // 4. the club's state, field by field (the club object stays the fresh world's: Leagues hold it)
        copyClub(from, to);

        // 5. every carried reference to a renumbered id follows
        IdWalker walker = new IdWalker(remap);
        for (Person p : persons.values()) {
            walker.walk(p);
        }
        for (Player p : to.getPlayers()) {
            walker.walk(p);
        }
        walker.walkFields(to, CLUB_KEEPS);
        for (Match m : matches) {
            walker.walk(m);
        }
        for (List<CompetitionEdition> list : editions.values()) {
            for (CompetitionEdition e : list) {
                walker.walk(e);
            }
        }
        for (Player p : to.getPlayers()) {
            if (p.getPerson() != null) {
                p.setId(p.getPerson().getId());
                p.getPerson().setCurrentClubId(to.getId());
            }
        }

        // 6. the carried men and the secretary join the fresh world's lists
        Set<Long> savedPlayers = new java.util.HashSet<>();
        for (Player p : played.getAllPlayers()) {
            if (p != null) {
                savedPlayers.add(p.getId());
            }
        }
        for (Person p : persons.values()) {
            if (!containsSame(fresh.getAllPersons(), p)) {
                fresh.getAllPersons().add(p);
            }
        }
        for (Player p : to.getPlayers()) {
            Long old = reverse(remap, p.getId());
            if ((savedPlayers.contains(p.getId()) || savedPlayers.contains(old))
                    && !containsSame(fresh.getAllPlayers(), p)) {
                fresh.getAllPlayers().add(p);
            }
        }
        owner.setCurrentClubId(to.getId());
        fresh.setOwner(owner);
        fresh.setCareerRecord(played.getCareerRecord());
        walker.walk(fresh.getCareerRecord());
        fresh.getSecretaryMoves().clear();
        fresh.getSecretaryMoves().addAll(played.getSecretaryMoves());
        for (Object move : fresh.getSecretaryMoves()) {
            walker.walk(move);
        }
        carryNotes(played, fresh, to, remap);
        carrySnapshots(played, fresh, to, remap, walker);
        // CARRY-89b: the game's start date stays the fresh world's (its scripts, League founding, fixtures and
        // meetings run from it); the played seasons show in History from their carried editions, not the real ones

        // 7. history: the seasons as played, every club's record book
        int carried = replaceEditions(fresh, editions);
        for (Club club : played.getAllClubs()) {
            Club same = club == from ? null : findClub(fresh, club);
            if (same != null && same != to) {
                ClubRecords records = club.getRecords();
                same.setRecords(records);
            }
        }

        // 8. AI clubs that lost a man and are short sign a local one
        List<Long> generated = topUp(fresh, shortClubs, freshSeason);

        Log.info(Log.ENGINE_GAME, TAG, "Carried " + to.getName() + " (" + to.getPlayers().size() + " men, "
                + remap.size() + " ids renumbered, " + takenFromAi.size() + " taken from AI squads, " + released.size()
                + " released, " + generated.size() + " generated, " + carried + " editions)");
        return new Result(fresh, to, remap, takenFromAi, released, generated, carried);
    }

    // ------------------------------------------------------------------------------------------------ the parts

    /** Every field of the save's club onto the fresh one, but who it is, its League and its new fixtures. */
    static void copyClub(Club from, Club to) {
        for (Class<?> c = Club.class; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || CLUB_KEEPS.contains(f.getName())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    f.set(to, f.get(from));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("cannot copy Club." + f.getName(), e);
                }
            }
        }
        for (PlayerContract contract : to.getPlayerContracts()) {
            contract.setClubId(to.getId());
        }
        if (to.getTeamSheet() != null) {
            to.getTeamSheet().setClubId(to.getId());
        }
    }

    /** The save's editions of the seasons before {@code freshSeason}, by competition data id (league or cup). */
    private static Map<String, List<CompetitionEdition>> playedEditions(SaveGame played, int freshSeason) {
        Map<String, List<CompetitionEdition>> out = new LinkedHashMap<>();
        for (Object comp : competitions(played)) {
            String key = keyOf(comp);
            if (key == null || out.containsKey(key)) {
                continue;
            }
            List<CompetitionEdition> old = new ArrayList<>();
            for (CompetitionEdition e : editionsOf(comp)) {
                if (e != null && seasonOf(e) < freshSeason) {
                    old.add(e);
                }
            }
            out.put(key, old);
        }
        return out;
    }

    /** In every fresh competition the save also has: its editions before the new season become the save's. */
    private static int replaceEditions(SaveGame fresh, Map<String, List<CompetitionEdition>> editions) {
        Set<CompetitionEdition> placed = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Object comp : competitions(fresh)) {
            List<CompetitionEdition> carried = editions.get(keyOf(comp));
            if (carried == null) {
                continue;
            }
            List<CompetitionEdition> list = editionsOf(comp);
            if (carried.isEmpty() && list.isEmpty()) {
                continue;
            }
            int freshSeason = seasonOf(fresh.getGameDate());
            list.removeIf(e -> e == null || seasonOf(e) < freshSeason);
            list.addAll(0, carried);
            placed.addAll(carried);
        }
        return placed.size();
    }

    /** The authority's leagues, then the game's leagues and cups (the same competition may be in two lists). */
    private static List<Object> competitions(SaveGame game) {
        List<Object> out = new ArrayList<>();
        if (game.getMainAuthority() != null && game.getMainAuthority().getLeagues() != null) {
            out.addAll(game.getMainAuthority().getLeagues());
        }
        out.addAll(game.getAllLeagues());
        out.addAll(game.getAllCups());
        return out;
    }

    private static String keyOf(Object comp) {
        if (comp instanceof League l) {
            // a League founded in play has no data id: its name says which it is
            return "L:" + (l.getDataId() != null ? l.getDataId() : l.getName() != null ? l.getName() : l.getId());
        }
        if (comp instanceof Competition c) {
            return "C:" + (c.getDataId() != null ? c.getDataId() : String.valueOf(c.getId()));
        }
        return null;
    }

    private static List<CompetitionEdition> editionsOf(Object comp) {
        if (comp instanceof League l) {
            return l.getEditions();
        }
        return ((Competition) comp).getEditions();
    }

    /** The season an edition belongs to: its name's "1888-89", else its start date's season. */
    static int seasonOf(CompetitionEdition e) {
        Matcher m = e.getName() != null ? SEASON.matcher(e.getName()) : null;
        if (m != null && m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return e.getStartDate() != null ? seasonOf(e.getStartDate()) : Integer.MAX_VALUE;
    }

    private static int seasonOf(LocalDateTime date) {
        return SeasonCalendar.defaultStartYearOf(date.toLocalDate());
    }

    /** The secretary's notes on the carried men, under their new numbers. */
    private static void carryNotes(SaveGame played, SaveGame fresh, Club to, Map<Long, Long> remap) {
        Set<Long> men = new java.util.HashSet<>();
        for (Player p : to.getPlayers()) {
            men.add(p.getId());
        }
        for (Map.Entry<String, String> note : played.getPlayerNotes().entrySet()) {
            Long id = parse(note.getKey());
            Long now = id != null && remap.containsKey(id) ? remap.get(id) : id;
            if (now != null && men.contains(now)) {
                fresh.setPlayerNote(now, note.getValue());
            }
        }
    }

    /** The carried men's attribute history (the development charts), under their new numbers. */
    private static void carrySnapshots(SaveGame played, SaveGame fresh, Club to, Map<Long, Long> remap,
            IdWalker walker) {
        Set<Long> men = new java.util.HashSet<>();
        for (Player p : to.getPlayers()) {
            men.add(p.getId());
        }
        fresh.getPlayerAttributeSnapshots().removeIf(s -> s != null && men.contains(s.getPlayerId()));
        for (PlayerAttributeSnapshot s : played.getPlayerAttributeSnapshots()) {
            if (s == null) {
                continue;
            }
            Long now = remap.getOrDefault(s.getPlayerId(), s.getPlayerId());
            if (men.contains(now)) {
                walker.walk(s);
                fresh.getPlayerAttributeSnapshots().add(s);
            }
        }
    }

    /** Each AI club left under {@link #MIN_SQUAD} signs generated local men (seeded by the world, the club, the count). */
    private static List<Long> topUp(SaveGame fresh, Map<Club, Player> shortClubs, int season) {
        List<Long> out = new ArrayList<>();
        long seed = fresh.getSeed() != null ? fresh.getSeed() : 0L;
        RandomSource root = RandomSource.seeded(seed).fork("carry-over");
        LocalDate day = fresh.getGameDate().toLocalDate();
        List<Club> clubs = new ArrayList<>(shortClubs.keySet());
        clubs.sort(Comparator.comparing(Club::getId));
        for (Club club : clubs) {
            int n = 0;
            while (club.getPlayers().size() < MIN_SQUAD) {
                Player lost = shortClubs.get(club);
                Player man = localMan(fresh, club, day, root.fork("local:" + club.getId() + ":" + n++));
                man.setPosition(lost.getPosition());
                sign(fresh, club, man, season, root.fork("sign:" + club.getId() + ":" + n));
                out.add(man.getId());
            }
        }
        return out;
    }

    private static Player localMan(SaveGame g, Club club, LocalDate day, RandomSource rng) {
        Country country = club.getCountry();
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (country == null || db.getFirstNames(country).size() < 2 || db.getLastNames(country).size() < 2) {
            country = db.getCountryByDataId("england");
        }
        Person person = new Person();
        person.setId(g.getIdAllocator().nextId());
        String[] names = NameGenerator.generateName(country, rng.fork("name"));
        person.setName(names[0]);
        person.setLastname(names[1]);
        person.setCountry(country);
        person.setCurrentCountry(country);
        person.setBirthDate(day.minusYears(18 + rng.nextInt(12)).minusDays(rng.nextInt(365)).atStartOfDay());
        Player player = new Player();
        player.setId(person.getId());
        player.setPerson(person);
        new PlayerAttributeGenerator().generatePlayerAttributes(player, person, day.atStartOfDay(),
                rng.fork("attributes"));
        return player;
    }

    /** An amateur engagement for the season, as the committee signs a local man answering its advertisement. */
    private static void sign(SaveGame g, Club club, Player p, int season, RandomSource rng) {
        PlayerContract c = new PlayerContract();
        c.setId(g.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(club.getId());
        c.setSeason(season);
        c.setStartDate(g.getGameDate());
        c.setEndDate(ContractCalendar.seasonEnd(club, season));
        c.setContractLengthMonths(
                (int) Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(c.getStartDate(), c.getEndDate())));
        c.setContractType(ContractType.AMATEUR);
        c.setWeeklyWage(BigDecimal.ZERO);
        c.setSummerWage(BigDecimal.ZERO);
        c.setIsActive(true);
        club.getPlayers().add(p);
        club.addPlayerContract(c);
        p.getPerson().setCurrentClubId(club.getId());
        g.getAllPersons().add(p.getPerson());
        g.getAllPlayers().add(p);
        PlayerProfessionAssigner.assignProfession(p, club, c.getContractType(), rng.fork("profession"));
        if (p.getPosition() == null) {
            PositionAssigner.fillMissing(club.getPlayers(), com.rndmodgames.futtoboru.engine.team.ClubShape.of(g, club));
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Club findClub(SaveGame game, Club like) {
        Club byId = like.getId() != null ? game.getClubById(like.getId()) : null;
        if (byId != null && (like.getDataId() == null || like.getDataId().equals(byId.getDataId()))) {
            return byId;
        }
        if (like.getDataId() != null) {
            for (Club c : game.getAllClubs()) {
                if (like.getDataId().equals(c.getDataId())) {
                    return c;
                }
            }
        }
        return null;
    }

    private static Person personById(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static boolean isCarried(Player p, Set<Long> dataIds, Set<String> keys) {
        if (p == null) {
            return false;
        }
        Person person = p.getPerson();
        return dataIds.contains(p.getId()) || (person != null && (dataIds.contains(person.getId())
                || (person.getDataId() != null && keys.contains(person.getDataId()))));
    }

    /** He leaves the club: off its squad, its books and its sheets. */
    private static void dropFromClub(Club club, Player p) {
        club.getPlayers().removeIf(x -> x == p);
        club.getPlayerContracts().removeIf(c -> c != null && p.getId() != null && p.getId().equals(c.getPlayerId()));
        clearFromSheet(club.getTeamSheet(), p.getId());
        clearFromSheet(club.getSecondSheet(), p.getId());
        if (p.getPerson() != null && club.getId() != null && club.getId().equals(p.getPerson().getCurrentClubId())) {
            p.getPerson().setCurrentClubId(null);
        }
    }

    private static void clearFromSheet(TeamSheet sheet, Long id) {
        if (sheet == null || id == null) {
            return;
        }
        List<Long> slots = sheet.getPlayerIds();
        if (slots != null) {
            for (int i = 0; i < slots.size(); i++) {
                if (id.equals(slots.get(i))) {
                    slots.set(i, null);
                }
            }
        }
        if (id.equals(sheet.getCaptainId())) {
            sheet.setCaptainId(null);
        }
    }

    private static <T> boolean containsSame(Collection<T> list, T item) {
        for (T t : list) {
            if (t == item) {
                return true;
            }
        }
        return false;
    }

    private static Long reverse(Map<Long, Long> remap, Long now) {
        for (Map.Entry<Long, Long> e : remap.entrySet()) {
            if (e.getValue().equals(now)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static Long parse(String s) {
        try {
            return s != null ? Long.valueOf(s) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ id walker

    /**
     * Walks the carried objects (the game's own model classes, collections and maps) and replaces every
     * {@code Long}/{@code long} value, list element or map key found in the renumbering. Game ids are unique across
     * kinds (one allocator), so a value equal to a renumbered id is a reference to that object. World objects
     * ({@link #NOT_OWNED}) are references, never walked.
     */
    static final class IdWalker {
        private final Map<Long, Long> remap;
        private final Set<Object> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

        IdWalker(Map<Long, Long> remap) {
            this.remap = remap;
        }

        void walk(Object o) {
            if (o == null || remap.isEmpty() || !seen.add(o)) {
                return;
            }
            if (o instanceof List<?> list) {
                walkList(list);
            } else if (o instanceof Map<?, ?> map) {
                walkMap(map);
            } else if (o instanceof Collection<?> col) {
                for (Object e : col) {
                    walk(e);
                }
            } else if (owned(o.getClass())) {
                walkFields(o, Set.of());
            }
        }

        void walkFields(Object o, Set<String> skip) {
            seen.add(o);
            for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    int mod = f.getModifiers();
                    if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || skip.contains(f.getName())) {
                        continue;
                    }
                    try {
                        f.setAccessible(true);
                        Class<?> t = f.getType();
                        if (t == Long.class) {
                            Long v = (Long) f.get(o);
                            if (v != null && remap.containsKey(v)) {
                                f.set(o, remap.get(v));
                            }
                        } else if (t == long.class) {
                            long v = f.getLong(o);
                            if (remap.containsKey(v)) {
                                f.setLong(o, remap.get(v));
                            }
                        } else if (!t.isPrimitive()) {
                            walk(f.get(o));
                        }
                    } catch (IllegalAccessException | RuntimeException e) {
                        // a field the walk cannot reach holds no reference it could follow
                    }
                }
            }
        }

        @SuppressWarnings("unchecked")
        private void walkList(List<?> list) {
            ListIterator<Object> it = (ListIterator<Object>) list.listIterator();
            while (it.hasNext()) {
                Object e = it.next();
                if (e instanceof Long v) {
                    if (remap.containsKey(v)) {
                        it.set(remap.get(v));
                    }
                } else {
                    walk(e);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private void walkMap(Map<?, ?> raw) {
            Map<Object, Object> map = (Map<Object, Object>) raw;
            Map<Object, Object> rebuilt = new LinkedHashMap<>();
            boolean changed = false;
            for (Map.Entry<Object, Object> e : map.entrySet()) {
                Object k = e.getKey();
                Object v = e.getValue();
                if (k instanceof Long lk && remap.containsKey(lk)) {
                    k = remap.get(lk);
                    changed = true;
                }
                if (v instanceof Long lv && remap.containsKey(lv)) {
                    v = remap.get(lv);
                    changed = true;
                } else {
                    walk(v);
                }
                rebuilt.put(k, v);
            }
            if (changed) {
                map.clear();
                map.putAll(rebuilt);
            }
        }

        private static boolean owned(Class<?> c) {
            if (c.isEnum() || c.isArray() || !c.getName().startsWith("com.rndmodgames.")
                    || Number.class.isAssignableFrom(c) || Temporal.class.isAssignableFrom(c)) {
                return false;
            }
            for (Class<?> world : NOT_OWNED) {
                if (world.isAssignableFrom(c)) {
                    return false;
                }
            }
            return true;
        }
    }
}

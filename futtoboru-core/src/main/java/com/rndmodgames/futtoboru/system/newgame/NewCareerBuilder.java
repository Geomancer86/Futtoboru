package com.rndmodgames.futtoboru.system.newgame;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.NewGameClubs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * U-20e: starts a new career from the player's {@link NewCareerChoices} (the logic that sat in the Start Game click
 * listener of the old NewGameOverviewScreen, moved here unchanged: same steps, same order, same random forks, so
 * seeded games keep their results) and answers what the New career screen shows: the seasons, the saved managers,
 * the countries and what each adds, the backgrounds and the clubs a background can start at. No scene2d or VisUI:
 * headless tests and bots use it as the screen does.
 */
public final class NewCareerBuilder {

    private static final String TAG = "NewCareerBuilder";

    /** players counted for a club without real players (they are generated) */
    static final int GENERATED_SQUAD = 20;
    /** the free-agent pool on top of the clubs' players */
    static final float FREE_AGENT_FACTOR = 1.5f;

    /** the date of birth as typed, the same in every language */
    static final DateTimeFormatter BIRTH_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    // validation messages (language keys)
    public static final String ERROR_NAME_EMPTY = "manager_name_validation_empty";
    public static final String ERROR_LAST_NAME_EMPTY = "manager_last_name_validation_empty";
    public static final String ERROR_BIRTH_DATE_EMPTY = "manager_birthdate_cannot_be_empty";
    public static final String ERROR_BIRTH_DATE_INVALID = "manager_birthdate_invalid";
    public static final String ERROR_BIRTH_DATE_AFTER_START = "manager_birthdate_after_start";

    private final Futtoboru app;

    public NewCareerBuilder(Futtoboru app) {
        this.app = app;
    }

    private DatabaseLoader database() {
        return app.getSession() != null && app.getSession().database() != null ? app.getSession().database()
                : DatabaseLoader.getInstance();
    }

    // ------------------------------------------------------------------------------------------------ what to show

    /** A season the career can start in. */
    public record SeasonOption(Season season, String name, String description, LocalDateTime startDate,
            String urlSource, int countries, ResearchDepth.Counts research) {
    }

    /** A country of the world step: its clubs, the competitions they play in and the players they bring. */
    public record CountryOption(Country country, int clubs, int estimatedPlayers, List<String> leagues,
            List<String> cups) {

        /** a country without clubs in the data cannot be simulated */
        public boolean available() {
            return clubs > 0;
        }
    }

    /** A saved manager profile: its file (absolute path), the person read from it and when it was saved. */
    public record SavedManager(String file, Person person, long savedAt) {
    }

    /**
     * START-89: the seasons a career can start in, every {@code pack.json} {@code startSeasons} entry with a
     * {@code season.json}, in load order. The season the database is built for is its own {@link Season}; another is
     * a preview built from its data (name, start, countries) until {@link #useSeason} builds the world for it.
     * Data without declared start seasons (tests, old mods): the database's seasons, as before.
     */
    public List<SeasonOption> seasons() {
        List<SeasonOption> out = new ArrayList<>();
        DatabaseLoader db = database();
        GameData data = db.getGameData();
        List<String> ids = data != null ? data.startableSeasons() : Collections.emptyList();
        List<Season> list = new ArrayList<>();
        if (ids.isEmpty()) {
            list.addAll(db.getSeasons());
        }
        for (String id : ids) {
            Season built = db.getSeasonByDataId(id);
            list.add(built != null ? built : previewSeason(data, id));
        }
        for (Season season : list) {
            out.add(new SeasonOption(season, season.getName(), season.getDescription(), season.getStartDate(),
                    season.getUrlSource(), season.getCountries() != null ? season.getCountries().size() : 0,
                    researchDepth(season)));
        }
        return out;
    }

    /** START-89: a start season the database is not built for, from its {@code season.json} (no clubs, no scripts) */
    private Season previewSeason(GameData data, String id) {
        DataRecord r = data.get(GameData.SEASON, id);
        Season season = new Season();
        season.setId(r.runtimeId());
        season.setDataId(r.id());
        season.setName(r.str("name"));
        season.setDescription(r.str("description"));
        season.setUrlSource(r.first("sources"));
        season.setStartDate(LocalDateTime.parse(r.str("start")));
        season.setCountries(new ArrayList<>());
        for (String country : r.refs("countries")) {
            Country c = database().getCountryByDataId(country);
            if (c != null) {
                season.getCountries().add(c);
            }
        }
        return season;
    }

    /**
     * START-89: builds the world for a picked start season when the database holds another one (the same steps and
     * seed as the main menu's New career, {@link Futtoboru#prepareNewGame(Long, String)}), so the next steps list that
     * season's clubs. Same seed and season = the same world.
     *
     * @return the database's season for it (the one given when nothing was rebuilt or it is not a start season)
     */
    public Season useSeason(Season season) {
        if (season == null || season.getDataId() == null) {
            return season;
        }
        DatabaseLoader db = database();
        GameData data = db.getGameData();
        if (data == null || !data.isStartSeason(season.getDataId())
                || season.getDataId().equalsIgnoreCase(db.getStartSeason()) && db.getSeasonByDataId(season.getDataId()) != null) {
            Season built = db.getSeasonByDataId(season.getDataId());
            return built != null ? built : season;
        }
        app.prepareNewGame(app.getSeed(), season.getDataId());
        Season built = database().getSeasonByDataId(season.getDataId());
        return built != null ? built : season;
    }

    /**
     * START-1892: the shape of a start season's League (the "why" line of its card): how many league editions it
     * opens with and how many clubs play in them, from its {@code season.json}. {0, 0} when the data has none.
     */
    public int[] leagueShape(Season season) {
        GameData data = database().getGameData();
        DataRecord r = data == null || season == null || season.getDataId() == null ? null
                : data.get(GameData.SEASON, season.getDataId());
        int divisions = 0;
        int clubs = 0;
        for (DataRecord e : r == null ? List.<DataRecord>of() : r.children()) {
            DataRecord competition = data.get(GameData.COMPETITION, e.ref("competition"));
            if (competition != null && Competition.COMPETITION_LEAGUE.equalsIgnoreCase(competition.str("type"))) {
                divisions++;
                clubs += e.refs("participants").size();
            }
        }
        return new int[] { divisions, clubs };
    }

    /** NG-WORLD (DIV-03): how well the season's data is researched, from the game data's confidence counts */
    public ResearchDepth.Counts researchDepth(Season season) {
        return ResearchDepth.of(database().getGameData(), season != null ? season.getDataId() : null);
    }

    /**
     * The countries of the world step: every country with clubs in the data (selectable), then the countries the
     * season lists that have none (shown, not selectable). Data order.
     */
    public List<CountryOption> countries(Season season) {
        List<CountryOption> out = new ArrayList<>();
        Set<Country> listed = new LinkedHashSet<>();
        for (Country country : database().getCountries()) {
            if (!clubsOf(country).isEmpty()) {
                listed.add(country);
            }
        }
        if (season != null && season.getCountries() != null) {
            for (Country country : season.getCountries()) {
                if (country != null) {
                    listed.add(country);
                }
            }
        }
        for (Country country : listed) {
            out.add(countryOption(country));
        }
        return out;
    }

    CountryOption countryOption(Country country) {
        List<Club> clubs = clubsOf(country);
        List<String> leagues = new ArrayList<>();
        List<String> cups = new ArrayList<>();
        for (Competition competition : competitionsOf(Collections.singletonList(country))) {
            (Competition.COMPETITION_LEAGUE.equals(competition.getCompetitionType()) ? leagues : cups)
                    .add(competition.getName());
        }
        return new CountryOption(country, clubs.size(), playersOf(clubs), leagues, cups);
    }

    /**
     * The country the new-manager form starts on: the first country of the career (the starting one, England for
     * 1888-89), else the season's first, else the data's default country, else the first in the list.
     */
    public static Country birthCountry(List<Country> chosen, Season season, List<Country> all) {
        if (chosen != null) {
            for (Country country : chosen) {
                if (country != null && all.contains(country)) {
                    return country;
                }
            }
        }
        if (season != null && season.getCountries() != null) {
            for (Country country : season.getCountries()) {
                if (country != null && all.contains(country)) {
                    return country;
                }
            }
        }
        for (Country country : all) {
            if (Boolean.TRUE.equals(country.getDefaultCountry())) {
                return country;
            }
        }
        return all.isEmpty() ? null : all.get(0);
    }

    /**
     * The towns of a country for the place of birth, in data order: the {@code places} of its areas
     * ({@code areas.json}), each once; empty when the data has none.
     */
    public List<String> towns(Country country) {
        if (country == null || country.getDataId() == null) {
            return Collections.emptyList();
        }
        GameData data = database().getGameData();
        if (data == null) {
            return Collections.emptyList();
        }
        Set<String> out = new LinkedHashSet<>();
        for (DataRecord area : data.all(GameData.AREA)) {
            if (country.getDataId().equals(area.ref("country"))) {
                out.addAll(area.strs("places"));
            }
        }
        return new ArrayList<>(out);
    }

    /** the competitions the clubs of these countries play in (a club of the country takes part), data order */
    public List<Competition> competitionsOf(List<Country> countries) {
        List<Competition> out = new ArrayList<>();
        for (Competition competition : database().getCompetitions()) {
            if (competition != null && takesPart(competition, countries)) {
                out.add(competition);
            }
        }
        return out;
    }

    private boolean takesPart(Competition competition, List<Country> countries) {
        if (competition.getEditions() == null) {
            return false;
        }
        for (CompetitionEdition edition : competition.getEditions()) {
            if (edition == null || edition.getParticipantClubsIds() == null) {
                continue;
            }
            for (Long id : edition.getParticipantClubsIds()) {
                Club club = database().getClubById(id);
                if (club != null && club.getCountry() != null && countries.contains(club.getCountry())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** the clubs of the selected countries */
    public int clubCount(List<Country> countries) {
        int clubs = 0;
        for (Country country : countries) {
            clubs += clubsOf(country).size();
        }
        return clubs;
    }

    /**
     * The players of a new game with these countries, as the old overview estimated them: each club's real players
     * ({@value #GENERATED_SQUAD} for a club without), plus the free-agent pool (x{@value #FREE_AGENT_FACTOR}).
     */
    public int estimatePlayers(List<Country> countries) {
        int players = 0;
        for (Country country : countries) {
            players += rawPlayers(clubsOf(country));
        }
        return (int) (players * FREE_AGENT_FACTOR);
    }

    private static int playersOf(List<Club> clubs) {
        return (int) (rawPlayers(clubs) * FREE_AGENT_FACTOR);
    }

    private static int rawPlayers(List<Club> clubs) {
        int players = 0;
        for (Club club : clubs) {
            players += club.getPlayers() == null || club.getPlayers().isEmpty() ? GENERATED_SQUAD
                    : club.getPlayers().size();
        }
        return players;
    }

    private List<Club> clubsOf(Country country) {
        if (country == null) {
            return Collections.emptyList();
        }
        List<Club> clubs = database().getClubsByCountry(country);
        return clubs != null ? clubs : Collections.emptyList();
    }

    /** the backgrounds the player can pick ({@code playerSelectable}), data order */
    public List<Profession> professions() {
        return database().getSelectableProfessions();
    }

    /**
     * Whether a background starts at a club: manager (the 1888 secretary), director, scout and club owner do; a
     * player, retired player, agent or investor has no club.
     */
    public static boolean hasClub(Profession profession) {
        return profession != null && (profession.is(Profession.SECRETARY) || profession.is(Profession.MANAGER) || profession.is(Profession.DIRECTOR)
                || profession.is(Profession.SCOUT) || profession.is(Profession.CLUB_OWNER));
    }

    /**
     * The language key of a background's name ({@code newcareer_bg_manager}); its one-line meaning is the key plus
     * {@code _hint}.
     */
    public static String backgroundKey(Profession profession) {
        if (profession.is(Profession.SECRETARY)) {
            return "new_game_role_secretary";
        }
        return "newcareer_bg_" + profession.getDataId().replace('-', '_');
    }

    /**
     * The clubs a background can start at in a country: every club of the country for a background with a club
     * ({@link #hasClub}), none otherwise (the old overview's rule; TODO there: the lowest selected league too).
     */
    public List<Club> clubsFor(Profession profession, Country country) {
        return hasClub(profession) ? clubsOf(country) : Collections.emptyList();
    }

    // ------------------------------------------------------------------------------------------------ managers

    /** the saved manager profiles, the newest first (a profile that cannot be read is left out) */
    public List<SavedManager> savedManagers() {
        List<SavedManager> out = new ArrayList<>();
        for (String file : SaveLoadSystem.listSavedManagers()) {
            try {
                Person person = SaveLoadSystem.loadPersonFromFile(file);
                if (person != null) {
                    out.add(new SavedManager(file, person, new File(file).lastModified()));
                }
            } catch (RuntimeException e) {
                Log.warn(Log.UI_MENU, TAG + ": manager profile " + new File(file).getName() + " unreadable: "
                        + e.getMessage());
            }
        }
        out.sort((a, b) -> Long.compare(b.savedAt(), a.savedAt()));
        return out;
    }

    /**
     * The form's mistakes as language keys, in form order; empty when it is fine. {@code seasonStart} (may be null):
     * the manager must be born before the career starts.
     */
    public static List<String> validateManager(NewManagerForm form, LocalDateTime seasonStart) {
        List<String> errors = new ArrayList<>();
        if (blank(form.firstName)) {
            errors.add(ERROR_NAME_EMPTY);
        }
        if (blank(form.lastName)) {
            errors.add(ERROR_LAST_NAME_EMPTY);
        }
        if (blank(form.birthDate)) {
            errors.add(ERROR_BIRTH_DATE_EMPTY);
        } else {
            LocalDateTime born = parseBirthDate(form.birthDate);
            if (born == null) {
                errors.add(ERROR_BIRTH_DATE_INVALID);
            } else if (seasonStart != null && !born.isBefore(seasonStart)) {
                errors.add(ERROR_BIRTH_DATE_AFTER_START);
            }
        }
        return errors;
    }

    /** {@code dd/MM/yyyy} as midnight of that day; null when it is not a real date */
    public static LocalDateTime parseBirthDate(String text) {
        try {
            return LocalDate.parse(text.trim(), BIRTH_DATE).atStartOfDay();
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /**
     * The person of a valid form (as the old New Manager screen made it: name, last name, birth date at midnight,
     * country and state of birth).
     *
     * @throws IllegalArgumentException with the first mistake's language key when the form is not valid
     */
    public static Person buildManager(NewManagerForm form, LocalDateTime seasonStart) {
        List<String> errors = validateManager(form, seasonStart);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(errors.get(0));
        }
        Person manager = new Person();
        manager.setName(form.firstName.trim());
        manager.setLastname(form.lastName.trim());
        manager.setBirthDate(parseBirthDate(form.birthDate));
        manager.setCountry(form.country);
        manager.setState(form.state);
        return manager;
    }

    /**
     * Saves a new manager profile (file named after the last name, as before) and reads it back, so the career
     * starts with the profile as saved, the same as picking it from the list.
     */
    public SavedManager saveManager(Person manager) {
        String name = manager.getLastname().toLowerCase(Locale.ROOT);
        SaveLoadSystem.saveManagerDataFile(manager, name);
        Log.info(Log.UI_MENU, TAG + ": manager saved " + manager);
        for (SavedManager saved : savedManagers()) {
            if (new File(saved.file()).getName().equals(name + SaveLoadSystem.SAVE_EXTENSION)) {
                return saved;
            }
        }
        return new SavedManager(null, manager, System.currentTimeMillis());
    }

    private static boolean blank(String text) {
        return text == null || text.trim().isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ start

    /**
     * NG-WORLD (DIV-02): a world seed other than the one the session drew rebuilds the database from it (the same
     * steps as the main menu's New career, {@link Futtoboru#prepareNewGame(Long)}) and points the choices at the
     * rebuilt season, countries, background and club by their data ids. The same seed and choices make the same world.
     */
    void applySeed(NewCareerChoices choices) {
        Long seed = choices.seed();
        Season season = choices.season();
        // START-89: a season other than the one the database is built for rebuilds it too
        String seasonId = season != null ? season.getDataId() : null;
        boolean otherSeason = seasonId != null && database().getGameData() != null
                && database().getGameData().isStartSeason(seasonId)
                && (!seasonId.equalsIgnoreCase(database().getStartSeason())
                        || database().getSeasonByDataId(seasonId) == null);
        boolean otherSeed = seed != null && seed != app.getSeed();
        if (!otherSeed && !otherSeason) {
            return;
        }
        List<Country> countries = new ArrayList<>(choices.countries());
        Country starting = choices.startingCountry();
        Profession profession = choices.profession();
        Club club = choices.club();
        app.prepareNewGame(otherSeed ? seed : app.getSeed(), otherSeason ? seasonId : database().getStartSeason());
        DatabaseLoader db = database();
        if (season != null && season.getDataId() != null && db.getSeasonByDataId(season.getDataId()) != null) {
            choices.season(db.getSeasonByDataId(season.getDataId()));
        }
        List<Country> rebound = new ArrayList<>();
        for (Country c : countries) {
            Country fresh = c.getDataId() != null ? db.getCountryByDataId(c.getDataId()) : null;
            rebound.add(fresh != null ? fresh : c);
        }
        choices.countries(rebound);
        if (starting != null && starting.getDataId() != null) {
            choices.startingCountry(db.getCountryByDataId(starting.getDataId()));
        }
        if (profession != null && profession.getDataId() != null
                && db.getProfessionByDataId(profession.getDataId()) != null) {
            choices.profession(db.getProfessionByDataId(profession.getDataId()));
        }
        if (club != null && club.getDataId() != null && db.getClubByDataId(club.getDataId()) != null) {
            choices.club(db.getClubByDataId(club.getDataId()));
        }
    }

    /**
     * Starts the career: a new {@link SaveGame} becomes the application's current game with the manager as its owner,
     * then the old Start Game steps in their order (authority, countries, owner id, profession and country, dates,
     * competitions and clubs, starting club, season scripts, job system and openings, player attributes, initial
     * snapshots, welcome letter). The caller resets the navigation and opens the game screen.
     *
     * @return the started game
     * @throws IllegalStateException when a choice or the database is missing something (nothing is shown then)
     */
    public SaveGame start(NewCareerChoices choices) {

        applySeed(choices);
        Season startingSeason = choices.season();
        List<Country> selectedCountries = new ArrayList<>(choices.countries());
        Country startingCountry = choices.startingCountry();
        Profession primaryProfession = choices.profession();
        Club startingClub = choices.club();

        if (choices.manager() == null) {
            throw new IllegalStateException("Game owner is null. Manager must be created before starting game.");
        }

        // the old season screen's Start: a new game with the chosen manager as its owner
        SaveGame currentGame = new SaveGame();
        app.setCurrentGame(currentGame);
        currentGame.setOwner(choices.manager());

        DatabaseLoader database = database();

        // Step 2: game authority
        if (database.getMainAuthority() == null) {
            throw new IllegalStateException("MainAuthority is null. Database may not be loaded correctly.");
        }
        currentGame.setMainAuthority(database.getMainAuthority().copyForGame()); // FIX-CUPSHARE: the game's own

        // Step 3: selected countries
        if (selectedCountries.isEmpty()) {
            throw new IllegalStateException("Selected countries list is null or empty.");
        }
        currentGame.setSelectedCountries(selectedCountries);

        // Step 4: owner id (P2-4: always a fresh runtime id from this game's allocator; a manager profile loaded
        // from disk may carry an id from another game), owner in allPersons, profession and country
        currentGame.getOwner().setId(null);
        currentGame.assignId(currentGame.getOwner());
        if (currentGame.getAllPersons() == null) {
            currentGame.setAllPersons(new ArrayList<>());
        }
        boolean ownerInList = false;
        for (Person p : currentGame.getAllPersons()) {
            if (p == currentGame.getOwner()) {
                ownerInList = true;
                break;
            }
        }
        if (!ownerInList) {
            currentGame.getAllPersons().add(currentGame.getOwner());
        }
        if (primaryProfession == null) {
            throw new IllegalStateException("Primary profession is null.");
        }
        if (startingCountry == null) {
            throw new IllegalStateException("Starting country is null.");
        }
        currentGame.getOwner().setPrimaryProfession(primaryProfession);
        currentGame.getOwner().setCurrentCountry(startingCountry);

        // Step 5: dates
        if (startingSeason == null) {
            throw new IllegalStateException("Starting season is null.");
        }
        if (startingSeason.getStartDate() == null) {
            throw new IllegalStateException("Season start date is null.");
        }
        currentGame.setGameStartDate(startingSeason.getStartDate());
        currentGame.setGameDate(startingSeason.getStartDate());
        WorldOptions.record(currentGame, startingSeason, WorldOptions.engineOf(choices.ecsEngine(),
                com.rndmodgames.futtoboru.engine.simulation.MatchEngines.selectedId()));
        WorldOptions.recordSeed(currentGame, choices.seedTyped());
        WorldOptions.recordPreset(currentGame, choices.preset());
        WorldOptions.recordAnachronism(currentGame, choices.anachronism());
        WorldOptions.recordWorldMode(currentGame, choices.worldMode());
        DifficultyOptions.record(currentGame, choices.difficulty(), null); // DIFF-01: Normal leaves no mark
        // W-05: Living History puts every later V law in the schedule as pending (meetings vote them in)
        com.rndmodgames.futtoboru.engine.era.Meetings.ensureSeeded(currentGame);

        // Step 6: competitions, their participants, then the selected countries' clubs (P2-13: each club once)
        currentGame.setAllClubs(new ArrayList<>());
        if (database.getClubsByCountry() == null) {
            throw new IllegalStateException("Clubs by country map is null. Database may not be loaded correctly.");
        }
        NewGameClubs.addTo(currentGame, database.getCompetitions(), selectedCountries);
        Log.info(Log.UI_MENU, TAG, "cups " + currentGame.getAllCups().size() + ", leagues "
                + currentGame.getAllLeagues().size() + ", clubs " + currentGame.getAllClubs().size());

        // Step 7: the starting club (the game's instance, by id); none for a background without a club or unattached
        Club assignedClub = null;
        if (startingClub != null && startingClub.getId() != null && hasClub(primaryProfession)) {
            for (Club club : currentGame.getAllClubs()) {
                if (club != null && startingClub.getId().equals(club.getId())) {
                    // only the id: the club is not written twice in the save
                    currentGame.getOwner().setCurrentClubId(club.getId());
                    // TAC-04: the club's tactic library exists from the first day (the plain 2-3-5, in force)
                    com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.ensure(club, currentGame.getGameDate());
                    assignedClub = startingClub;
                    break;
                }
            }
            if (assignedClub == null) {
                Log.error(Log.UI_MENU, TAG, "Starting club ID " + startingClub.getId() + " not found in loaded clubs!");
            }
        } else {
            currentGame.getOwner().setCurrentClubId(null);
        }
        Log.info(Log.UI_MENU, TAG, "start: " + primaryProfession.getName() + " in " + startingCountry.getCommonName()
                + (assignedClub != null ? " at " + assignedClub.getName() : ", no club"));

        // Step 8: season scripts
        if (startingSeason.getSeasonScripts() == null) {
            throw new IllegalStateException("Season scripts list is null.");
        }
        if (Futtoboru.DEBUG_MODE) {
            logScripts(startingSeason);
        }
        currentGame.getGameScripts().addAll(startingSeason.getSeasonScripts());

        // Step 9: job system
        app.initializeJobSystem();

        // Step 10: initial job openings
        if (app.getJobManager() == null) {
            throw new IllegalStateException("JobManager is null after initialization");
        }
        app.getJobManager().initializeJobOpenings();

        // Step 11: attributes for every player (not fatal: they can be generated later)
        try {
            generateAttributesForAllPlayers(app, currentGame);
        } catch (Exception e) {
            Log.error(Log.UI_MENU, TAG, "ERROR generating player attributes:", e);
        }

        // Step 12: initial attribute snapshots for change tracking (not fatal)
        try {
            createInitialAttributeSnapshots(currentGame);
        } catch (Exception e) {
            Log.error(Log.UI_MENU, TAG, "ERROR creating initial attribute snapshots:", e);
        }

        // Step 12a (START-1892): a league the data founded before the start day (the Scottish League in 1892) exists
        // from the start; none in 1888-89
        com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.atStart(
                new com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay.Context(currentGame, database(),
                        Futtoboru.randomOf(app), null));
        // Step 12b (FIX-RED2): every club's committee from day one (a vote before the first Continue has members)
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensureAll(currentGame, Futtoboru.randomOf(app));
        // Step 12b1 (TAC-11): every AI club's identity, its usual way of playing (sourced, or from its eleven)
        com.rndmodgames.futtoboru.engine.team.AiTactics.ensureAll(currentGame);
        // Step 12b1a (D60 P6): every club's stature, from its standing signals on day one
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(currentGame, database().getGameData());

        // Step 12b2 (START-AUG, D57 Q-G6): an August start plays the close season with the committee in charge of
        // the club (as the AI runs every club), then the career begins on 1 August; April changes nothing here
        AugustStart.Summary closeSeason = null;
        if (choices.startDate() == StartDate.AUGUST) {
            currentGame.getWorld().put(StartDate.WORLD_KEY, StartDate.AUGUST.id());
            closeSeason = AugustStart.playCloseSeason(app, currentGame,
                    StartDate.AUGUST.deskDay(startingSeason.getStartDate()));
        }

        // Step 12c (DESK-PRESET, D57 Q-G2): the desk preset's standing policies for the starting club
        Club deskClub = currentGame.getCurrentClub();
        int handed = choices.deskPreset().apply(currentGame, deskClub, currentGame.getGameStartDate());
        Log.info(Log.UI_MENU, TAG, "desk preset " + choices.deskPreset().id() + ": " + handed + " desks handed on");

        // Step 12d (START-AUG): the committee's letter on what it did in the close season and why
        if (closeSeason != null && app.getGameEngine() != null && app.getGameEngine().getMessageManager() != null) {
            Message summary = AugustStart.letter(currentGame, deskClub, closeSeason);
            if (summary != null) {
                app.getGameEngine().getMessageManager().deliverMessage(summary);
            }
        }

        // Step 13: the welcome letter (not fatal); no club: the unattached letter
        try {
            if (app.getGameEngine() != null && app.getGameEngine().getMessageManager() != null) {
                MessageManager messageManager = app.getGameEngine().getMessageManager();
                Message welcome = messageManager.createWelcomeMessage(currentGame.getOwner(), primaryProfession,
                        startingCountry, assignedClub, currentGame.getGameStartDate());
                if (welcome != null) {
                    messageManager.deliverMessage(welcome);
                }
            } else {
                Log.error(Log.UI_MENU, TAG, "MessageManager not available: no welcome letter");
            }
        } catch (Exception e) {
            Log.error(Log.UI_MENU, TAG, "ERROR creating the welcome letter:", e);
        }

        Log.info(Log.UI_MENU, TAG, "=== NEW CAREER STARTED ===");
        return currentGame;
    }

    private static void logScripts(Season season) {
        for (BasicScript script : season.getSeasonScripts()) {
            if (script == null) {
                continue;
            }
            Log.info(Log.UI_MENU, TAG, "SEASON SCRIPT: " + script.getName() + " - " + script.getDescription());
            if (script.getScriptValues() != null) {
                for (Map.Entry<String, Object> entry : script.getScriptValues().entrySet()) {
                    Log.info(Log.UI_MENU, TAG, "  " + entry.getKey() + " = " + entry.getValue());
                }
            }
        }
    }

    /** Attributes for every player of the game's clubs that has none yet (v1.0), each from its own fork. */
    public static void generateAttributesForAllPlayers(Futtoboru app, SaveGame currentGame) {
        PlayerAttributeGenerator attrGen = new PlayerAttributeGenerator();
        LocalDateTime gameDate = currentGame.getGameDate();
        int playersGenerated = 0;
        for (Club club : currentGame.getAllClubs()) {
            for (Player player : club.getPlayers()) {
                if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                    attrGen.generatePlayerAttributes(player, player.getPerson(), gameDate,
                            app.random().fork("attributes:" + player.getPerson().getId()));
                    playersGenerated++;
                }
            }
        }
        Log.info(Log.UI_MENU, TAG, "Generated attributes for " + playersGenerated + " players");
    }

    /** The INITIAL attribute snapshot of every player with attributes (v1.0: change tracking from day 1). */
    public static void createInitialAttributeSnapshots(SaveGame currentGame) {
        LocalDateTime gameDate = currentGame.getGameDate();
        int snapshotsCreated = 0;
        for (Club club : currentGame.getAllClubs()) {
            for (Player player : club.getPlayers()) {
                if (player != null && player.getPerson() != null && player.getPerson().getId() != null
                        && player.getAcceleration() != null) {
                    PlayerAttributeSnapshot snapshot = PlayerAttributeSnapshot.fromPlayer(player, gameDate, "INITIAL");
                    if (snapshot != null) {
                        currentGame.getPlayerAttributeSnapshots().add(snapshot);
                        snapshotsCreated++;
                    }
                }
            }
        }
        Log.info(Log.UI_MENU, TAG, "Created " + snapshotsCreated + " initial attribute snapshots");
    }
}

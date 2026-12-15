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
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.cup.RouteGoal;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.localization.LanguageModLoader;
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
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.NewGameClubs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveSummary;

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
            List<String> cups, boolean background) {

        public CountryOption(Country country, int clubs, int estimatedPlayers, List<String> leagues,
                List<String> cups) {
            this(country, clubs, estimatedPlayers, leagues, cups, false);
        }

        /** a country without clubs in the data cannot be simulated; a background country is never ticked (WORLD-AIONLY) */
        public boolean available() {
            return clubs > 0 && !background;
        }

        /** the same country shown as an AI-only league in the background of this career */
        public CountryOption asBackground() {
            return new CountryOption(country, clubs, estimatedPlayers, leagues, cups, true);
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
        // FIX-SEASON-YEARS: the cards run in time (the pack load order is not chronological); equal starts keep it
        out.sort(java.util.Comparator.comparing(SeasonOption::startDate,
                java.util.Comparator.nullsLast(java.util.Comparator.<LocalDateTime>naturalOrder())));
        return out;
    }

    /** FIX-SEASON-YEARS: the start seasons that begin in one calendar year, earliest first */
    public record SeasonGroup(int year, List<SeasonOption> options) {
    }

    /** FIX-SEASON-YEARS: {@link #seasons()} grouped by the calendar year each starts in (one card per year) */
    public List<SeasonGroup> seasonGroups() {
        return groupByYear(seasons());
    }

    /** FIX-SEASON-YEARS: options (already in time order) grouped by the calendar year of their start date */
    public static List<SeasonGroup> groupByYear(List<SeasonOption> options) {
        java.util.Map<Integer, List<SeasonOption>> byYear = new java.util.TreeMap<>();
        for (SeasonOption o : options) {
            int year = o.startDate() != null ? o.startDate().getYear() : 0;
            byYear.computeIfAbsent(year, y -> new ArrayList<>()).add(o);
        }
        List<SeasonGroup> out = new ArrayList<>();
        byYear.forEach((y, list) -> out.add(new SeasonGroup(y, list)));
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
        if (needsRebuild(season)) {
            useSeasonSteps(season).runAll();
        }
        Season built = database().getSeasonByDataId(season.getDataId());
        return built != null ? built : season;
    }

    /** FIX-LOADING: true when {@link #useSeason} would rebuild the world for this season (the database holds another) */
    public boolean needsRebuild(Season season) {
        if (season == null || season.getDataId() == null) {
            return false;
        }
        DatabaseLoader db = database();
        GameData data = db.getGameData();
        return data != null && data.isStartSeason(season.getDataId())
                && !(season.getDataId().equalsIgnoreCase(db.getStartSeason())
                        && db.getSeasonByDataId(season.getDataId()) != null);
    }

    /** FIX-LOADING: the rebuild of {@link #useSeason} as steps for a loading overlay (same seed, same world) */
    public LoadProgress useSeasonSteps(Season season) {
        return useSeasonSteps(season, false);
    }

    /** LOAD-H3: {@link #useSeasonSteps(Season)}; {@code offRender}: the build steps off the render thread */
    public LoadProgress useSeasonSteps(Season season, boolean offRender) {
        return app.newGameSteps(app.getSeed(), true, season.getDataId(), offRender);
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
     * season lists that have none (shown, not selectable). Data order; only the states that exist on the start day
     * ({@link com.rndmodgames.futtoboru.system.data.StatesByDate}, W65-02).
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
        // FIX-ARG65-WORLD: an Argentine start of the modern era shows the countries the data has clubs of but no pack
        // holds near its start (Ireland, Wales in 1965), greyed with the no-data line, never their 1888 clubs
        GameData data = database().getGameData();
        if (data != null && calendarYearStart(season) && startDay(season).getYear() >= 1946) {
            for (DataRecord club : data.all(GameData.CLUB)) {
                Country c = club.ref("country") == null ? null : database().getCountryByDataId(club.ref("country"));
                if (c != null) {
                    listed.add(c);
                }
            }
        }
        // W65-02: only the states of the start day (no West Germany in 1888, no Russia beside the USSR in 1965)
        List<Country> offered = com.rndmodgames.futtoboru.system.data.StatesByDate.offered(database().getCountries(),
                startDay(season));
        Set<Country> background = backgroundCountries(season);
        for (Country country : listed) {
            if (offered.contains(country) && !background.contains(country)) {
                CountryOption option = countryOption(country);
                // FIX-FACUP-252: Wales' clubs load inside the English divisions, but Wales has no league of its own in
                // a 1965 world: it stays greyed (no data), never ticked into an empty country
                if (option.available() && ownCompetitions(country) == 0
                        && calendarYearStart(season) && startDay(season).getYear() >= 1946
                        && (season == null || season.getCountries() == null || !season.getCountries().contains(country))) {
                    option = new CountryOption(country, 0, 0, option.leagues(), option.cups());
                }
                out.add(option);
            }
        }
        // WORLD-AIONLY: the countries that only run as background leagues, last, never tickable
        for (Country country : background) {
            if (offered.contains(country)) {
                out.add(countryOption(country).asBackground());
            }
        }
        return out;
    }

    /**
     * WORLD-AIONLY: the countries whose league runs only as an AI background league in this start (the foreign league
     * manifest, from its first year on), those the start season does not hold itself. Empty when the season lists no
     * country (a preview) or the manifest has none yet.
     */
    public Set<Country> backgroundCountries(Season season) {
        Set<Country> out = new LinkedHashSet<>();
        if (season == null || season.getStartDate() == null || season.getCountries() == null
                || season.getCountries().isEmpty()) {
            return out;
        }
        int year = season.getStartDate().getYear();
        for (com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest.Entry e
                : com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest.entries()) {
            Country country = e.country() == null ? null : database().getCountryByDataId(e.country());
            if (country != null && e.firstYear() <= year && !season.getCountries().contains(country)) {
                out.add(country);
            }
        }
        return out;
    }

    /** W65-02: the season's first day, or null when it has none */
    public static java.time.LocalDate startDay(Season season) {
        return season == null || season.getStartDate() == null ? null : season.getStartDate().toLocalDate();
    }

    /**
     * SCOT-PLAY-1: the only countries a career may start in on this start season ({@code season.json}
     * {@code startCountries}: Scotland for 1890-91, the first Scottish League season), in data order; empty when any
     * selected country may be the starting one (every other start).
     */
    public List<Country> startCountries(Season season) {
        GameData data = database().getGameData();
        DataRecord r = data == null || season == null || season.getDataId() == null ? null
                : data.get(GameData.SEASON, season.getDataId());
        List<Country> out = new ArrayList<>();
        if (r == null || !r.has("startCountries")) {
            return out;
        }
        for (String id : r.refs("startCountries")) {
            Country c = database().getCountryByDataId(id);
            if (c != null) {
                out.add(c);
            }
        }
        return out;
    }

    /** POL-14: true when the season's data (startAt "opening") starts a new career on the opening day by default */
    public boolean opensAtOpening(Season season) {
        GameData data = database().getGameData();
        return season != null && season.getDataId() != null && data != null
                && StartDate.opensAtOpening(data.get(GameData.SEASON, season.getDataId()));
    }

    /** POL-14: the starts the New Career step offers for a season, the default first */
    public List<StartDate> startOptions(Season season) {
        return opensAtOpening(season) ? List.of(StartDate.OPENING, StartDate.APRIL, StartDate.AUGUST)
                : List.of(StartDate.APRIL, StartDate.AUGUST);
    }

    /** POL-14: the start a new career gets before the player touches the dial */
    public StartDate defaultStart(Season season) {
        return opensAtOpening(season) ? StartDate.OPENING : StartDate.DEFAULT;
    }

    /**
     * SCOT-PLAY-1: the countries the start step offers as the starting one: the selected countries, only those of
     * {@link #startCountries} when the season names some (Scotland on the 1890-91 card).
     */
    public List<Country> startingCountries(Season season, List<Country> selected) {
        List<Country> only = startCountries(season);
        if (only.isEmpty() || selected == null) {
            return selected == null ? new ArrayList<>() : new ArrayList<>(selected);
        }
        List<Country> out = new ArrayList<>();
        for (Country c : selected) {
            if (only.contains(c)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * FIX-ARG-WORLD: the countries the world step ticks before the player touches it. A calendar-year start
     * (Argentina 1893, {@link #calendarYearStart}) ticks only the start season's own countries: the British clubs
     * loaded by the other packs stay out of the career (the Argentine league abroad runs as background, ARG-AI), so
     * no English cup draw, body or letter reaches it. Any other start ticks every country with clubs, as before.
     */
    public List<Country> defaultCountries(Season season, List<CountryOption> options) {
        List<Country> available = new ArrayList<>();
        for (CountryOption option : options) {
            if (option.available()) {
                available.add(option.country());
            }
        }
        if (!calendarYearStart(season)) {
            return available;
        }
        List<Country> own = new ArrayList<>();
        for (Country country : available) {
            if (season.getCountries().contains(country)) {
                own.add(country);
            }
        }
        return own.isEmpty() ? available : own;
    }

    /**
     * FIX-ARG-WORLD: true when the season's first country plays a calendar-year season on its start date (the same
     * test the loader makes for the engagements' year, {@code DatabaseLoader.useContractYear})
     */
    public static boolean calendarYearStart(Season season) {
        if (season == null || season.getStartDate() == null || season.getCountries() == null
                || season.getCountries().isEmpty() || season.getCountries().get(0) == null) {
            return false;
        }
        String country = season.getCountries().get(0).getDataId();
        if (!com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)) {
            return false;
        }
        int year = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar
                .startYearOf(season.getStartDate().toLocalDate(), country);
        return com.rndmodgames.futtoboru.engine.temporal.CalendarRules.forSeason(year, country).isInverted();
    }

    /** FIX-FACUP-252: the competitions that belong to the country itself (not those its clubs only play in) */
    private int ownCompetitions(Country country) {
        int n = 0;
        for (Competition c : database().getCompetitions()) {
            if (c != null && c.getCountryId() != null && c.getCountryId().equals(country.getId())) {
                n++;
            }
        }
        return n;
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
     * LD-06: the loaded league levels of the chosen countries (LEAGUE_DETAIL Q8: only what this world loads), one per
     * country and level, its divisions' names, the first league's data id and the clubs that take part.
     *
     * @param names the country's shown name on the start day
     */
    public List<LeagueDetailPlan.Level> detailLevels(List<Country> countries,
            java.util.function.Function<Country, String> names) {
        List<LeagueDetailPlan.Level> out = new ArrayList<>();
        GameData data = database().getGameData();
        for (Country country : countries) {
            if (country == null || country.getDataId() == null) {
                continue;
            }
            java.util.TreeMap<Integer, List<Competition>> byLevel = new java.util.TreeMap<>();
            for (Competition c : competitionsOf(Collections.singletonList(country))) {
                if (Competition.COMPETITION_LEAGUE.equals(c.getCompetitionType())) {
                    byLevel.computeIfAbsent(levelOf(data, c), k -> new ArrayList<>()).add(c);
                }
            }
            for (Map.Entry<Integer, List<Competition>> e : byLevel.entrySet()) {
                List<String> divisions = new ArrayList<>();
                Set<Long> clubs = new LinkedHashSet<>();
                for (Competition c : e.getValue()) {
                    divisions.add(c.getName());
                    clubs.addAll(participants(c));
                }
                out.add(new LeagueDetailPlan.Level(country.getDataId(), names.apply(country), e.getKey(), divisions,
                        e.getValue().get(0).getDataId(), clubs.size()));
            }
        }
        return out;
    }

    /**
     * LD-06: the league detail of the World step for these choices: the data's presets and tiers, the start country
     * the resolver uses (FIX-LDSTART: the chosen starting country, else the start season's own), the chosen countries'
     * loaded levels and the start club's level.
     */
    public LeagueDetailPlan leagueDetailPlan(NewCareerChoices choices,
            java.util.function.Function<Country, String> names) {
        GameData data = database().getGameData();
        Country chosen = choices.startingCountry();
        String start = chosen != null && chosen.getDataId() != null ? chosen.getDataId()
                : LeagueDetail.startCountry(data);
        String clubKey = hasClub(choices.profession()) ? detailLevelOf(choices.club()) : null;
        return new LeagueDetailPlan(LeagueDetail.presets(data), choices, start, LeagueDetail.tiers(data),
                detailLevels(choices.countries(), names), clubKey);
    }

    /** LD-06: the level key ({@code england:1}) of the league a club plays in this world, or null (none, no club) */
    public String detailLevelOf(Club club) {
        if (club == null || club.getCountry() == null || club.getCountry().getDataId() == null) {
            return null;
        }
        GameData data = database().getGameData();
        Integer best = null;
        for (Competition c : competitionsOf(Collections.singletonList(club.getCountry()))) {
            if (Competition.COMPETITION_LEAGUE.equals(c.getCompetitionType()) && club.getId() != null
                    && participants(c).contains(club.getId())) {
                int level = levelOf(data, c);
                best = best == null ? level : Math.min(best, level);
            }
        }
        return best == null ? null : club.getCountry().getDataId() + ":" + best;
    }

    /**
     * ARG67-08b (D85, D80): the road of a club outside a split year's top league, as a line for the start step: "plays
     * its {league}; the {target} is reached by ...", read from the qualification graph ({@link RouteGoal#pick}; a fixed
     * place by right is named too). Null for a club in the split league itself, a club with no road, or a season with no
     * rows. No competition id or year is named here: the rows and the split blocks decide.
     */
    public String routeLine(NewCareerChoices choices) {
        Club club = choices != null ? choices.club() : null;
        if (club == null || club.getDataId() == null || club.getId() == null || club.getCountry() == null
                || choices.season() == null) {
            return null;
        }
        int year = startDay(choices.season()).getYear();
        Competition own = null;
        for (Competition c : competitionsOf(Collections.singletonList(club.getCountry()))) {
            if (Competition.COMPETITION_LEAGUE.equals(c.getCompetitionType()) && participants(c).contains(club.getId())) {
                if (ForeignLeagues.split(c.getDataId(), year) != null) {
                    return null; // the split league's own club plays the Metropolitano then the Nacional
                }
                own = own == null ? c : own;
            }
        }
        // ARG67-24: a club the rows name with a history line (the Cordoba place of that year) is told how it got there
        List<String> stories = Qualification.stories(Qualification.rulesAt(year), club.getDataId());
        if (!stories.isEmpty()) {
            List<String> told = new ArrayList<>();
            for (String key : stories) {
                told.add(LanguageModLoader.format(key));
            }
            return String.join(" ", told);
        }
        Road road = roadOf(club.getDataId(), own, year);
        return road == null ? null
                : LanguageModLoader.format("newcareer_route_line",
                        own != null ? own.getName() : LanguageModLoader.format("newcareer_route_regional"),
                        nameOf(road.target()), road.way()) + road.tail();
    }

    /**
     * FIX-ARG67R-C (ARG67R-08): for the club card, whether a club outside a split year's top league is itself an
     * entrant of the qualifier the rows of the year print by name ("Entrant of the Torneo Regional 1967."), or not, and
     * then the places its region held ("In 1967 the two Cordoba places ... went to Racing and Instituto. Talleres is
     * not among them."). Null for a split league's own club, or when no row prints entrants. No competition id or year
     * is named here: the rows and their history lines decide.
     */
    public String entrantLine(Club club, int year) {
        if (club == null || club.getDataId() == null || club.getId() == null || club.getCountry() == null) {
            return null;
        }
        List<Competition> owns = new ArrayList<>();
        for (Competition c : competitionsOf(Collections.singletonList(club.getCountry()))) {
            if (Competition.COMPETITION_LEAGUE.equals(c.getCompetitionType()) && participants(c).contains(club.getId())) {
                if (ForeignLeagues.split(c.getDataId(), year) != null) {
                    return null;
                }
                owns.add(c);
            }
        }
        for (Qualification.Rule r : Qualification.rulesAt(year)) {
            if (!r.closed() || r.to() == null) {
                continue;
            }
            boolean printed = false;
            for (Qualification.Edge e : r.edges()) {
                if (Qualification.INVITATION.equals(e.source()) && e.stage() != null && e.clubs() != null) {
                    printed = true;
                    if (e.clubs().contains(club.getDataId())) {
                        return LanguageModLoader.format("fix_arg67rc_entrant", nameOf(r.to()), year);
                    }
                }
            }
            if (!printed) {
                continue;
            }
            if (!owns.isEmpty() && owns.stream().noneMatch(NewCareerBuilder::isRegional)) {
                return null; // a club of a national or metropolitan league has another road than this qualifier
            }
            for (Qualification.Edge e : r.edges()) { // the places of the club's own region, when a row tells them
                if (e.story() == null || e.storyClubs() == null) {
                    continue;
                }
                for (String told : e.storyClubs()) {
                    if (sameLeague(told, owns)) {
                        return LanguageModLoader.format("fix_arg67rc_region", LanguageModLoader.format(e.story()),
                                club.getName());
                    }
                }
            }
            return LanguageModLoader.format("fix_arg67rc_not_entrant", club.getName(), nameOf(r.to()), year);
        }
        return null;
    }

    /** true when the club of this data id plays in one of these leagues */
    private boolean sameLeague(String clubDataId, List<Competition> leagues) {
        Club other = database().getClubByDataId(clubDataId);
        for (Competition c : leagues) {
            if (other != null && other.getId() != null && participants(c).contains(other.getId())) {
                return true;
            }
        }
        return false;
    }

    /** ARG67-09: true when the league belongs to a regional body's pyramid (kind regional in the data) */
    private static boolean isRegional(Competition league) {
        String pyramid = com.rndmodgames.futtoboru.engine.season.Pyramids.ofDivision(league.getDataId());
        return pyramid != null && com.rndmodgames.futtoboru.engine.season.Pyramids.isRegional(pyramid);
    }

    /** ARG67-09: a road to a national competition in words: the target's data id and the way ("winning the ...") */
    private record Road(String target, String way, String onward) {

        Road(String target, String way) {
            this(target, way, null);
        }

        /** ARG67-22: the sentence after the line naming where the target leads, or "" */
        String tail() {
            return onward == null ? "" : " " + onward;
        }
    }

    /**
     * ARG67-08b/09: the road a club (its data id; "" for a whole league) takes from its league {@code own} (null: none)
     * to a target, read from the qualification rows of {@code year}; null when no row names one.
     */
    private Road roadOf(String clubDataId, Competition own, int year) {
        List<Qualification.Rule> rules = Qualification.rulesAt(year);
        if (rules.isEmpty()) {
            return null;
        }
        // an interior club's regional league is names-only in the data (no member list): the rows name its road
        java.util.Set<String> entered = new java.util.HashSet<>(RouteGoal.enteredBy(rules, clubDataId));
        if (own != null && isRegional(own)) {
            // a regional league's winners play the qualifier the rows name by invitation (the Torneo Regional)
            // ARG67-22: unless a place edge of the row names this league: then its clubs earn the qualifier there
            for (Qualification.Rule r : rules) {
                if (!r.closed() || placeOf(r, own.getDataId())) {
                    continue;
                }
                for (Qualification.Edge e : r.edges()) {
                    if (Qualification.INVITATION.equals(e.source()) && e.stage() != null) {
                        entered.add(r.to());
                    }
                }
            }
        }
        RouteGoal.Goal g = RouteGoal.pick(rules, clubDataId, own != null ? own.getDataId() : null, entered, null,
                true);
        if (g != null) {
            String via = nameOf(g.via());
            String way;
            switch (g.source()) {
            case Qualification.STAGE:
                way = LanguageModLoader.format(Qualification.GROUP_WINNERS.equals(g.stage())
                        ? com.rndmodgames.futtoboru.engine.season.RegionalBracket.at(g.via(), year) != null
                                ? "newcareer_route_bracket" : "newcareer_route_group" // ARG67-28
                        : "newcareer_route_stage", via, g.stage());
                break;
            case Qualification.PLAYOFF: {
                com.rndmodgames.futtoboru.engine.cup.MiniTournament m = g.via() != null
                        ? com.rndmodgames.futtoboru.engine.cup.MiniTournament.at(g.via(), year) : null;
                way = m == null ? LanguageModLoader.format("newcareer_route_playoff")
                        : m.previousChampion() && clubDataId.equals(m.holder()) // ARG67-26: the champion waits for the final
                                ? LanguageModLoader.format("newcareer_route_mini_champion", via, nameOf(g.target()))
                        : LanguageModLoader.format(m.midSeason() ? "newcareer_route_mini" : "newcareer_route_mini_final",
                                via, com.rndmodgames.futtoboru.engine.committee.RouteGoals.countWord(m.places()),
                                nameOf(m.league()), LanguageModLoader.format(m.previousChampion()
                                        ? "mini_champion_previous" : "mini_champion_current"));
                break;
            }
            default:
                if (g.previousSeason()) { // ARG67-22: the place is read in the league's season before the target's
                    way = LanguageModLoader.format(g.place() <= 1 ? "newcareer_route_win_previous"
                            : "newcareer_route_top_previous", via, g.place());
                    break;
                }
                way = LanguageModLoader.format(g.place() <= 1 ? "newcareer_route_win"
                        : g.perSection() ? "newcareer_route_zone" : "newcareer_route_top", via, g.place());
            }
            // ARG67-22: a place earned in the club's league leads to a qualifier: say where that qualifier leads
            String onward = null;
            for (Qualification.Rule next : Qualification.LEAGUE_PLACE.equals(g.source()) ? rules
                    : List.<Qualification.Rule>of()) {
                for (Qualification.Edge e : next.edges()) {
                    if (g.target().equals(e.competition()) && !next.to().equals(g.target())) {
                        onward = LanguageModLoader.format("route_feeder_onward", nameOf(g.target()), nameOf(next.to()));
                    }
                }
            }
            return new Road(g.target(), way, onward);
        }
        for (Qualification.Rule r : rules) {
            for (Qualification.Edge e : r.edges()) {
                if (Qualification.FIXED.equals(e.source()) && e.clubs() != null && e.clubs().contains(clubDataId)
                        && r.closed()) {
                    return new Road(r.to(), LanguageModLoader.format("newcareer_route_fixed"));
                }
            }
        }
        return null;
    }

    /** ARG67-22: true when a {@code LEAGUE_PLACE} edge of the row reads this league's table */
    private static boolean placeOf(Qualification.Rule r, String league) {
        for (Qualification.Edge e : r.edges(Qualification.LEAGUE_PLACE)) {
            if (league != null && league.equals(e.competition())) {
                return true;
            }
        }
        return false;
    }

    /**
     * ARG67-09: how the clubs of a league reach the national competitions, for the league detail row: "{league}: its
     * clubs reach the {target} by {way}." Null when no row of the year names a road for the whole league.
     */
    public String leagueRoad(Competition league, int year) {
        if (league == null || league.getDataId() == null) {
            return null;
        }
        Road road = roadOf("", league, year);
        return road == null ? null
                : LanguageModLoader.format("arg67_league_road", league.getName(), nameOf(road.target()), road.way())
                        + road.tail();
    }

    /**
     * ARG67-09 (D85): the road lines of the regional leagues the start season names (a names-only league has no loaded
     * level of its own), for the league detail of the World step: each line says how its clubs reach the national
     * competitions. Empty when the season names no regional league or no row names a road.
     */
    public List<String> regionalRoads(NewCareerChoices choices) {
        GameData data = database().getGameData();
        Season season = choices.season();
        DataRecord r = data == null || season == null || season.getDataId() == null ? null
                : data.get(GameData.SEASON, season.getDataId());
        List<String> out = new ArrayList<>();
        if (r == null) {
            return out;
        }
        int year = startDay(season).getYear();
        for (DataRecord edition : r.children()) {
            Competition c = edition.ref("competition") != null
                    ? database().getCompetitionByDataId(edition.ref("competition")) : null;
            if (c != null && Competition.COMPETITION_LEAGUE.equals(c.getCompetitionType()) && isRegional(c)
                    && ForeignLeagues.split(c.getDataId(), year) == null) {
                String road = leagueRoad(c, year);
                if (road != null) {
                    out.add(road);
                }
            }
        }
        return out;
    }

    /**
     * ARG67-09: a group of the start step's club list: the league the clubs play on the start day ({@code leagueId}
     * null: none known), its name, level, clubs and the route line of the whole league (null: none).
     */
    public record StartGroup(String leagueId, String name, int level, List<Club> clubs, String route) {
    }

    /**
     * ARG67-09 (D85): the clubs of the start step grouped by the league they play on the start day, top level first,
     * then the clubs of no known league; empty (the step keeps its flat list) unless a regional league's club is among
     * them. The route line is the whole league's road, in the form of {@link #routeLine}.
     */
    public List<StartGroup> startGroups(NewCareerChoices choices, List<Club> clubs) {
        GameData data = database().getGameData();
        Map<String, List<Club>> byLeague = new java.util.LinkedHashMap<>();
        List<Club> none = new ArrayList<>();
        boolean regional = false;
        for (Club club : clubs) {
            String league = leagueAtStart(data, choices, club);
            if (league == null) {
                none.add(club);
            } else {
                byLeague.computeIfAbsent(league, k -> new ArrayList<>()).add(club);
                String pyramid = com.rndmodgames.futtoboru.engine.season.Pyramids.ofDivision(league);
                regional |= pyramid != null && com.rndmodgames.futtoboru.engine.season.Pyramids.isRegional(pyramid);
            }
        }
        if (!regional || choices.season() == null) {
            return List.of();
        }
        int year = startDay(choices.season()).getYear();
        List<StartGroup> out = new ArrayList<>();
        for (Map.Entry<String, List<Club>> e : byLeague.entrySet()) {
            Competition c = database().getCompetitionByDataId(e.getKey());
            String route = null;
            if (c != null && ForeignLeagues.split(c.getDataId(), year) == null) {
                Road road = roadOf("", c, year);
                route = road == null ? null : LanguageModLoader.format("newcareer_route_line", c.getName(),
                        nameOf(road.target()), road.way()) + road.tail();
            }
            out.add(new StartGroup(e.getKey(), c != null ? c.getName() : e.getKey(), c != null ? levelOf(data, c) : 1,
                    e.getValue(), route));
        }
        out.sort(java.util.Comparator.comparingInt(StartGroup::level)); // stable: data order inside a level
        if (!none.isEmpty()) {
            out.add(new StartGroup(null, LanguageModLoader.format("arg67_start_other"), Integer.MAX_VALUE, none, null));
        }
        return out;
    }

    private String nameOf(String competitionDataId) {
        Competition c = competitionDataId != null ? database().getCompetitionByDataId(competitionDataId) : null;
        return c != null && c.getName() != null ? c.getName() : competitionDataId != null ? competitionDataId : "";
    }

    private static int levelOf(GameData data, Competition c) {
        if (c.getLevel() != null) {
            return c.getLevel();
        }
        Integer level = data != null ? data.competitionLevel(c.getDataId()) : null;
        return level != null ? level : 1;
    }

    private static Set<Long> participants(Competition c) {
        Set<Long> out = new LinkedHashSet<>();
        if (c.getEditions() != null) {
            for (CompetitionEdition edition : c.getEditions()) {
                if (edition != null && edition.getParticipantClubsIds() != null) {
                    out.addAll(edition.getParticipantClubsIds());
                }
            }
        }
        return out;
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

    /**
     * LD-05 (D73): the clubs the start step offers: {@link #clubsFor(Profession, Country)} of the starting country,
     * only those whose level is playable in the chosen world ({@link #detailOf}). The Historical world keeps today's
     * list: the starting country plays Full and playable.
     */
    public List<Club> clubsFor(NewCareerChoices choices) {
        List<Club> out = new ArrayList<>();
        for (Club club : clubsFor(choices.profession(), choices.startingCountry())) {
            if (detailOf(club, choices).playable()) {
                out.add(club);
            }
        }
        return out;
    }

    /**
     * LD-05: the "why" lines of the levels the start step leaves out ("Scottish League: AI only in this world"), one
     * per level, in club order; empty when every club of the starting country is offered.
     */
    public List<String> hiddenWhy(NewCareerChoices choices) {
        Set<String> out = new LinkedHashSet<>();
        GameData data = database().getGameData();
        for (Club club : clubsFor(choices.profession(), choices.startingCountry())) {
            if (!detailOf(club, choices).playable()) {
                String league = leagueAtStart(data, choices, club);
                DataRecord c = league != null && data != null ? data.get(GameData.COMPETITION, league) : null;
                String where = c != null ? c.str("name", league)
                        : club.getCountry() != null // W65-15: the state the club plays for on the start day
                                ? com.rndmodgames.futtoboru.system.data.StatesByDate
                                        .stateOf(club, startDay(choices.season())).getNameOn(startDay(choices.season()))
                                : club.getName();
                out.add(LeagueDetail.whyLine(where));
            }
        }
        return new ArrayList<>(out);
    }

    /**
     * LD-05: the league-detail dials of a club's level for a new career with these choices (preset, overrides, the
     * starting country): its league in the start season, else (a club outside every league) its country's top level.
     */
    public LeagueDetail.Value detailOf(Club club, NewCareerChoices choices) {
        GameData data = database().getGameData();
        String league = leagueAtStart(data, choices, club);
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        Integer level = league != null && data != null ? data.competitionLevel(league) : null;
        Country start = choices.startingCountry();
        return LeagueDetail.resolve(LeagueDetail.presets(data), choices.leagueDetail(), choices.leagueDetailOverrides(),
                start != null ? start.getDataId() : null, LeagueDetail.tiers(data),
                new LeagueDetail.Place(league, country, level == null ? 1 : level), LeagueDetail.baseline(league, country));
    }

    /** LD-05: the league (data id) a club plays in on the start season (an edition of a LEAGUE lists it), or null */
    private static String leagueAtStart(GameData data, NewCareerChoices choices, Club club) {
        Season season = choices.season();
        DataRecord r = data == null || season == null || season.getDataId() == null || club.getDataId() == null ? null
                : data.get(GameData.SEASON, season.getDataId());
        if (r == null) {
            return null;
        }
        for (DataRecord edition : r.children()) {
            String competition = edition.ref("competition");
            DataRecord c = competition != null ? data.get(GameData.COMPETITION, competition) : null;
            if (c != null && "LEAGUE".equals(c.str("type", null)) && edition.refs("participants").contains(club.getDataId())) {
                return competition;
            }
        }
        return null;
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
        // CAREER-07: his background and the fame it brings (judging skills follow when his club is known, StaffRoles)
        Backgrounds.Background background = Backgrounds.get(form.background);
        manager.setBackgroundId(Backgrounds.idOrDefault(form.background));
        manager.setReputation(Backgrounds.startFame(background));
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
    /**
     * MGR-10 (D73): the post the chosen start gives the player, for the New Game card: his club's rung on the start
     * day in the chosen world and seed ("Manager" at an English club in 1965, "Secretary" in 1888), or null without a
     * club or for a background that is not a club's top post.
     */
    public com.rndmodgames.futtoboru.engine.club.StartPost.Card startPost(NewCareerChoices choices) {
        if (choices == null || choices.club() == null || choices.season() == null
                || !com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(choices.profession())) {
            return null;
        }
        long seed = choices.seed() != null ? choices.seed() : app.getSeed();
        return com.rndmodgames.futtoboru.engine.club.StartPost.preview(choices.club(), startDay(choices.season()),
                choices.worldMode(), seed);
    }

    public SaveGame start(NewCareerChoices choices) {

        choices.progress().stage(StartRun.SETUP); // FIX-LOADING: the loading view names the stage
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
        // FIX-OWNER-AGE: a profile made for an earlier start season gets an age that fits this one
        com.rndmodgames.futtoboru.system.OwnerAge.fitForStart(choices.manager(),
                startingSeason != null ? startingSeason.getStartDate() : null);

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
        currentGame.setTieRules(com.rndmodgames.futtoboru.engine.cup.TieRules.DATED); // C2-10: a new career reads dated tie rules
        com.rndmodgames.futtoboru.engine.finances.BookMoney.useDay(startingSeason.getStartDate().toLocalDate());
        WorldOptions.record(currentGame, startingSeason, WorldOptions.engineOf(choices.ecsEngine(),
                com.rndmodgames.futtoboru.engine.simulation.MatchEngines.selectedId()));
        WorldOptions.recordSeed(currentGame, choices.seedTyped());
        WorldOptions.recordPreset(currentGame, choices.preset());
        WorldOptions.recordAnachronism(currentGame, choices.anachronism());
        WorldOptions.recordWorldMode(currentGame, choices.worldMode());
        WorldOptions.recordRegens(currentGame, choices.regens(), choices.regenShare()); // RG-7
        WorldOptions.recordYouthDates(currentGame, choices.regens() && choices.youthSourcedOnly()); // RG-19
        WorldOptions.recordRegenArchives(currentGame, choices.regens() ? choices.regenArchives() : null); // RG-11
        WorldOptions.recordHype(currentGame, choices.hype()); // RG-7b
        WorldOptions.recordLeagueDetail(currentGame, choices.leagueDetail(), choices.leagueDetailOverrides(),
                choices.leagueDetailPlayable()); // LD-02, LD-06
        WorldOptions.recordStartCountry(currentGame, startingCountry.getDataId()); // LD-05: the resolver's start country
        DifficultyOptions.record(currentGame, choices.difficulty(), choices.customMods()); // DIFF-01: Normal leaves no mark
        RpgPicks.applyAtStart(currentGame, choices.rpgPicks()); // DIFF-04: Custom only, nothing on any other level
        // W-05: Living History puts every later V law in the schedule as pending (meetings vote them in)
        com.rndmodgames.futtoboru.engine.era.Meetings.ensureSeeded(currentGame);
        // W-11: Sandbox writes the player's rule book into the schedule (nothing in the other settings)
        com.rndmodgames.futtoboru.engine.era.SandboxRules.seed(currentGame, choices.sandboxPicks());

        // Step 6: competitions, their participants, then the selected countries' clubs (P2-13: each club once)
        currentGame.setAllClubs(new ArrayList<>());
        if (database.getClubsByCountry() == null) {
            throw new IllegalStateException("Clubs by country map is null. Database may not be loaded correctly.");
        }
        NewGameClubs.addTo(currentGame, database.getCompetitions(), selectedCountries);
        for (com.rndmodgames.futtoboru.data.Player free : startingSeason.getFreeAgents()) {
            currentGame.getFreeAgents().add(free); // START-89b: the men free on day one
        }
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

        // Step 7a (START65-09, D31): a pack naming its squads' managers puts each in his club's top post (not the
        // player's club: he holds it), before the first day's staff are made; nothing before 1965
        int packPosts = com.rndmodgames.futtoboru.engine.club.PackPosts.topPosts(currentGame);
        if (packPosts > 0) {
            Log.info(Log.UI_MENU, TAG, "top posts from the pack: " + packPosts);
        }

        // Step 8: season scripts
        if (startingSeason.getSeasonScripts() == null) {
            throw new IllegalStateException("Season scripts list is null.");
        }
        if (Futtoboru.DEBUG_MODE) {
            logScripts(startingSeason);
        }
        currentGame.getGameScripts().addAll(startingSeason.getSeasonScripts());
        // FIX-ARG65-WORLD: the creation scripts of a ticked country's own season (England 1965-66 in an Argentine start)
        for (BasicScript script : database.getCompanionScripts()) {
            Object country = script.getScriptValues().get(com.rndmodgames.futtoboru.system.loaders.ScriptsLoader.LEAGUE_COUNTRY);
            if (country == null) {
                country = script.getScriptValues().get(com.rndmodgames.futtoboru.system.loaders.ScriptsLoader.CUP_COUNTRY);
            }
            for (Country c : selectedCountries) {
                if (c != null && c.getId() != null && c.getId().equals(country)) {
                    currentGame.getGameScripts().add(script);
                    break;
                }
            }
        }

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
        // Step 12a1 (FIX-START-LEAGUES, D31): a season script due on the start day (a league older than the start
        // season) runs now, so the first screen has its tables and fixtures; 1888-89's founding waits for 17 April
        if (app.getScriptsManager() != null) {
            app.getScriptsManager().checkGameScripts();
        }
        // FIX-REV3-MONEY (REV3-08): a pack's wage bill scaled to a small league's few home games, before the bands
        com.rndmodgames.futtoboru.engine.contracts.StartingTerms.fitSmallLeagues(currentGame);
        // Step 12b (FIX-RED2): every club's committee from day one (a vote before the first Continue has members)
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ensureAll(currentGame, Futtoboru.randomOf(app));
        // GP-09a: every club's chairman and AI manager get their trait (named draws)
        com.rndmodgames.futtoboru.engine.club.BoardTraits.ensureAll(currentGame, database().getGameData(),
                Futtoboru.randomOf(app));
        // SUCC-05 (D83): the owner's brothers and sisters (named forks of the game's seed: no other stream moves)
        com.rndmodgames.futtoboru.engine.career.FamilyLife.atNewGame(currentGame);
        // START65-09 (D31): a pack naming its squads' presidents gives every committee its chairman by name
        com.rndmodgames.futtoboru.engine.club.PackPosts.chairmen(currentGame);
        // FU-FLOODLIT: a ground whose data says its lights were on by the start day has them built (AI and player)
        com.rndmodgames.futtoboru.engine.grounds.Floodlights.fitAll(currentGame, database().getGameData(),
                currentGame.getGameDate().toLocalDate());
        // Step 12b1 (TAC-11): every AI club's identity, its usual way of playing (sourced, or from its eleven)
        com.rndmodgames.futtoboru.engine.team.AiTactics.ensureAll(currentGame);
        // Step 12b1a (D60 P6): every club's stature, from its standing signals on day one
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(currentGame, database().getGameData());
        // FIX-RED460: the load fitted wages before stature; every club starts within the means its votes will read
        com.rndmodgames.futtoboru.engine.contracts.StartingTerms.refitToMeans(currentGame);
        // ECO88-01 (FIX-RED-1213): every man's ask for the engagement he starts on is the wage he signed for
        com.rndmodgames.futtoboru.engine.contracts.StartingTerms.anchorAsks(currentGame);
        // ECO88-01 (L4-01): every club opens with its close season's pay to the opening day in hand
        com.rndmodgames.futtoboru.engine.contracts.StartingTerms.coverCloseSeason(currentGame);
        // MGR-10 (D73): every club latches its rung on the start day (stature read above); the player starts in his
        // club's rung (a 1965 English club: Manager), every AI top post takes its title too (D31)
        String startRung = com.rndmodgames.futtoboru.engine.club.StartPost.assign(currentGame);
        Log.info(Log.UI_MENU, TAG, "start post: " + (startRung != null ? startRung : "none"));

        // Step 12b2 (START-AUG, D57 Q-G6): an August start plays the close season with the committee in charge of
        // the club (as the AI runs every club), then the career begins on 1 August; April changes nothing here
        AugustStart.Summary closeSeason = null;
        // POL-14: the opening day only where the season's data says so (else the start day, as April)
        StartDate start = choices.startDate() == StartDate.OPENING && !opensAtOpening(startingSeason)
                ? StartDate.APRIL : choices.startDate();
        if (start == StartDate.AUGUST || start == StartDate.OPENING) {
            currentGame.getWorld().put(StartDate.WORLD_KEY, start.id());
            closeSeason = AugustStart.playCloseSeason(app, currentGame, start == StartDate.OPENING
                    ? StartDate.openingDay(startingSeason.getStartDate(),
                            choices.startingCountry() != null ? choices.startingCountry().getDataId() : null)
                    : start.deskDay(startingSeason.getStartDate()), choices.progress());
        }

        // Step 12b3 (NAT-24, D88): a national post the start date's row offers (never a sourced man's), held beside
        // the chosen club or with none
        if (choices.nationalPost() != null) {
            if (com.rndmodgames.futtoboru.engine.internationals.NationalStart.available(
                    com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(), choices.nationalPost(),
                    startDay(startingSeason))
                    && (assignedClub == null || com.rndmodgames.futtoboru.engine.internationals.NationalStart
                            .mayHoldClub(com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(),
                                    choices.nationalPost(), startDay(startingSeason)))) {
                com.rndmodgames.futtoboru.engine.internationals.NationalJob.appoint(currentGame,
                        choices.nationalPost(), currentGame.getGameDate().toLocalDate(), false,
                        app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null);
            } else {
                Log.error(Log.UI_MENU, TAG, "National post " + choices.nationalPost() + " is not open at the start, or its body does not let him hold a club post too");
            }
        }

        choices.progress().stage(StartRun.DESK);
        // Step 12c (DESK-PRESET, D57 Q-G2): the desk preset's standing policies for the starting club
        Club deskClub = currentGame.getCurrentClub();
        com.rndmodgames.futtoboru.engine.inbox.DeskPreset desk = choices.deskPresetFor(startRung);
        int handed = desk.apply(currentGame, deskClub, currentGame.getGameStartDate());
        Log.info(Log.UI_MENU, TAG, "desk preset " + desk.id() + ": " + handed + " desks handed on");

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
                // MGR-10: a top post is welcomed by its title on the start day ("Manager"), not the background
                String post = startRung != null && currentGame.getCurrentClub() != null
                        ? com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, currentGame.getCurrentClub())
                        : null;
                Message welcome = messageManager.createWelcomeMessage(currentGame.getOwner(), primaryProfession,
                        startingCountry, assignedClub, currentGame.getGameStartDate(), post);
                if (welcome != null) {
                    messageManager.deliverMessage(welcome);
                }
                // START65-13: the laws of the season, only for an era that has laws to list (not 1888)
                Message laws = com.rndmodgames.futtoboru.engine.era.SeasonLaws.letter(currentGame.getGameStartDate(),
                        startingCountry != null ? startingCountry.getDataId() : null);
                if (laws != null) {
                    messageManager.deliverMessage(laws);
                }
            } else {
                Log.error(Log.UI_MENU, TAG, "MessageManager not available: no welcome letter");
            }
        } catch (Exception e) {
            Log.error(Log.UI_MENU, TAG, "ERROR creating the welcome letter:", e);
        }

        // ECO-05 (D31): every club, the player's and the AI's, keeps its books in its country's money on the day
        com.rndmodgames.futtoboru.engine.finances.BookMoney.assign(currentGame.getAllClubs(),
                currentGame.getGameDate());
        // ARG65-08: a pack that states its clubs' books in their own money (1965 Argentina, m$n) has them set as written
        DatabaseLoader packDb = DatabaseLoader.getInstance();
        com.rndmodgames.futtoboru.engine.finances.PackBooks.apply(currentGame, packDb.getPackBooks(),
                packDb::getPersonByDataId);
        // SIGN-E2E (D31): each committee's wage band from day one, in its club's own money (a 1965 board read 40s)
        com.rndmodgames.futtoboru.engine.committee.CommitteeManager.startBands(currentGame);

        // FIX-ARGREV-01 (ARGREV-12, D31): the player's club starts with the staff an AI club has (trainer, coaching posts)
        try {
            com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.seedPlayerClub(currentGame,
                    currentGame.getGameDate(), Futtoboru.randomOf(app));
        } catch (RuntimeException e) {
            Log.error(Log.UI_MENU, TAG, "ERROR seeding the club's staff:", e);
        }

        // MGR65-DESK (D78): a manager's first week opens with the chairman's letter on the wage budget and the squad
        try {
            if (app.getGameEngine() != null && app.getGameEngine().getMessageManager() != null) {
                Message chairman = com.rndmodgames.futtoboru.engine.club.ChairmanLetter.letter(currentGame,
                        currentGame.getCurrentClub(), startRung);
                if (chairman != null) {
                    app.getGameEngine().getMessageManager().deliverMessage(chairman);
                }
            }
        } catch (Exception e) {
            Log.error(Log.UI_MENU, TAG, "ERROR creating the chairman's letter:", e);
        }

        // RG-4 (D75): the regen profile pool starts with the record, one profile of every sourced man (source A)
        com.rndmodgames.futtoboru.engine.regen.RegenProfiles.ensure(currentGame, packDb.getGameData());
        // RG-11: then the archives the career opted into (source C), read from the mod folder once, saved with the pool
        if (!WorldOptions.regenArchives(currentGame).isEmpty()) {
            com.rndmodgames.futtoboru.engine.regen.RegenArchives.addTo(currentGame,
                    com.rndmodgames.futtoboru.engine.regen.RegenArchives.chosen(currentGame,
                            com.rndmodgames.futtoboru.engine.regen.RegenArchives.installed()));
        }

        Log.info(Log.UI_MENU, TAG, "=== NEW CAREER STARTED ===");
        return currentGame;
    }

    // ------------------------------------------------------------------------------------------------ carry on

    /** CARRY-89b: why a carry-on could not start (a language key and its one argument, shown in a dialog). */
    public static final class CarryOnException extends RuntimeException {

        private static final long serialVersionUID = 1L;
        private final String key;
        private final String argument;

        public CarryOnException(String key, String argument, String detail) {
            super(key + ": " + detail);
            this.key = key;
            this.argument = argument;
        }

        /** the language key of the message (one {@code {0}}: the save, club or season named) */
        public String key() {
            return key;
        }

        public String argument() {
            return argument;
        }
    }

    public static final String CARRY_ERROR_LOAD = "carry_error_load";
    public static final String CARRY_ERROR_SEASON = "carry_error_season";
    public static final String CARRY_ERROR_NO_CLUB = "carry_error_no_club";
    public static final String CARRY_ERROR_CLUB_MISSING = "carry_error_club_missing";
    public static final String CARRY_ERROR_FINISH = "carry_error_finish";

    /**
     * CARRY-89b: the start season a career can be carried on from into {@code option}: the start season of the year
     * before (1888-89 for 1889-90), or null (the first season, or no start season the year before).
     */
    public static SeasonOption carryFrom(List<SeasonOption> all, SeasonOption option) {
        if (option == null || option.startDate() == null) {
            return null;
        }
        int year = SeasonCalendar.defaultStartYearOf(option.startDate().toLocalDate());
        for (SeasonOption o : all) {
            if (o != option && o.startDate() != null
                    && SeasonCalendar.defaultStartYearOf(o.startDate().toLocalDate()) == year - 1) {
                return o;
            }
        }
        return null;
    }

    /**
     * CARRY-89b: whether a save stands in the season starting {@code year} (from April of that year up to the 1 May
     * rollover that closes it) and can be loaded.
     */
    public static boolean savedIn(SaveSummary save, int year) {
        if (save == null || !save.isLoadable() || save.getGameDate() == null) {
            return false;
        }
        LocalDate day = save.getGameDate().toLocalDate();
        return !day.isBefore(LocalDate.of(year, java.time.Month.APRIL, 1))
                && day.isBefore(SeasonCalendar.forSeason(year).rolloverDay());
    }

    /** CARRY-89b: the saves of the saves folder that stand in the season starting {@code year}, newest first */
    public static List<SaveSummary> carryOverSaves(int year) {
        List<SaveSummary> out = new ArrayList<>();
        for (SaveSummary s : SaveLoadSystem.listSaves()) {
            if (savedIn(s, year)) {
                out.add(s);
            }
        }
        return out;
    }

    /**
     * CARRY-89b (producer 4 Dec): "Carry on my career". Loads the save, lets the committee finish its season when it
     * stands before the rollover (on the save's own database), builds the {@code target} season's start world for the
     * save's club with the save's secretary and background (New Game's own path: {@link Futtoboru#prepareNewGame(Long,
     * String)} with the save's seed, then {@link #start}), moves club, men and history over
     * ({@link CareerCarryOver#carryOver}) and makes the carried game the application's current one with fresh engine
     * managers. The caller resets the navigation and opens the game screen.
     *
     * @throws CarryOnException when the save will not load, is not of the season before, has no club or the new
     *                          season's world lacks the club (the application may be left on another database: New
     *                          Game builds its own again)
     */
    public CareerCarryOver.Result carryOn(File saveFile, Season target) {
        String name = saveFile.getName();
        LoadResult loaded = SaveLoadSystem.loadGame(saveFile);
        if (!loaded.isLoaded() || loaded.getGame() == null) {
            throw new CarryOnException(CARRY_ERROR_LOAD, name, String.valueOf(loaded.getMessage()));
        }
        SaveGame played = loaded.getGame();
        LocalDateTime targetStart = target.getStartDate();
        int year = SeasonCalendar.defaultStartYearOf(targetStart.toLocalDate());
        if (played.getGameDate() == null || played.getGameStartDate() == null
                || SeasonCalendar.defaultStartYearOf(played.getGameStartDate().toLocalDate()) != year - 1
                || !played.getGameDate().toLocalDate().isBefore(SeasonCalendar.forSeason(year - 1).rolloverDay())) {
            throw new CarryOnException(CARRY_ERROR_SEASON, Season.label(year - 1),
                    name + " is not a " + Season.label(year - 1) + " career");
        }
        Person owner = played.getOwner();
        Club club = played.getCurrentClub();
        if (owner == null || club == null) {
            throw new CarryOnException(CARRY_ERROR_NO_CLUB, name, "no club of the player's");
        }
        String clubDataId = club.getDataId();
        String clubName = club.getName();
        String professionId = owner.getPrimaryProfession() != null ? owner.getPrimaryProfession().getDataId() : null;
        String countryId = owner.getCurrentCountry() != null ? owner.getCurrentCountry().getDataId() : null;
        String birthCountryId = owner.getCountry() != null ? owner.getCountry().getDataId() : null;
        List<String> countryIds = new ArrayList<>();
        for (Country c : played.getSelectedCountries()) {
            if (c != null && c.getDataId() != null) {
                countryIds.add(c.getDataId());
            }
        }
        Map<String, String> world = new java.util.TreeMap<>(played.getWorld());

        // the save's season is played out first, on the database it was built from (FIX-CARRYOVER: the men the
        // committee engages on the way, a squad left short at the rollover, are told apart in the result)
        java.util.Set<Person> savedMen = CareerCarryOver.menOf(club);
        if (CareerCarryOver.needsSeasonEnd(played, targetStart)) {
            try {
                CareerCarryOver.finishSeason(app, played);
            } catch (RuntimeException e) {
                throw new CarryOnException(CARRY_ERROR_FINISH, name, String.valueOf(e.getMessage()));
            }
        }

        // the new season's world, from the save's seed
        app.prepareNewGame(played.getSeed() != null ? played.getSeed() : app.getSeed(), target.getDataId());
        DatabaseLoader db = database();
        Season season = db.getSeasonByDataId(target.getDataId());
        Club startClub = clubDataId != null ? db.getClubByDataId(clubDataId) : null;
        if (season == null || startClub == null) {
            throw new CarryOnException(CARRY_ERROR_CLUB_MISSING, clubName, clubDataId + " not in " + target.getDataId());
        }
        Profession profession = professionId != null ? db.getProfessionByDataId(professionId) : null;
        if (profession == null || !hasClub(profession)) {
            Profession secretary = db.getProfessionByDataId(Profession.SECRETARY);
            profession = secretary != null ? secretary : db.getProfessionByDataId(Profession.MANAGER);
        }
        Country starting = countryId != null && db.getCountryByDataId(countryId) != null
                ? db.getCountryByDataId(countryId) : startClub.getCountry();
        List<Country> countries = new ArrayList<>();
        for (String id : countryIds) {
            Country c = db.getCountryByDataId(id);
            if (c != null && !clubsOf(c).isEmpty()) {
                countries.add(c);
            }
        }
        if (countries.isEmpty()) {
            for (CountryOption o : countries(season)) {
                if (o.available()) {
                    countries.add(o.country());
                }
            }
        }
        Country birthCountry = birthCountryId != null && db.getCountryByDataId(birthCountryId) != null
                ? db.getCountryByDataId(birthCountryId) : starting;
        // a stand-in owner for the start (the save's secretary replaces him in the carry-over, keeping his own id)
        Person standIn = new Person();
        standIn.setName(owner.getName());
        standIn.setLastname(owner.getLastname());
        standIn.setBirthDate(owner.getBirthDate());
        standIn.setCountry(birthCountry);
        NewCareerChoices choices = new NewCareerChoices().season(season).manager(standIn).countries(countries)
                .startingCountry(starting).profession(profession).club(startClub)
                .ecsEngine(com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS
                        .equals(world.get(WorldOptions.MATCH_ENGINE)));
        SaveGame fresh = start(choices);
        // the career's own options (engine, preset, difficulty, desk...) stay the save's; the start season is the new one
        for (Map.Entry<String, String> e : world.entrySet()) {
            String key = e.getKey();
            if (!WorldOptions.START_SEASON.equals(key) && !StartDate.WORLD_KEY.equals(key)
                    && !WorldOptions.SEED.equals(key) && !WorldOptions.SEED_TYPED.equals(key)
                    && !WorldOptions.START_COUNTRY.equals(key)) { // LD-05: the new start's own country
                fresh.getWorld().put(key, e.getValue());
            }
        }

        CareerCarryOver.Result result;
        try {
            result = CareerCarryOver.carryOver(app, played, fresh);
        } catch (IllegalArgumentException e) {
            throw new CarryOnException(CARRY_ERROR_CLUB_MISSING, clubName, e.getMessage());
        }
        result = result.withSeasonEndSignings(CareerCarryOver.joinedSince(savedMen, result.club()));
        // the secretary's background and countries are this world's objects
        owner.setPrimaryProfession(profession);
        owner.setCurrentCountry(starting);
        owner.setCountry(birthCountry);
        bindCarried(result.game());
        Log.info(Log.UI_MENU, TAG, "=== CAREER CARRIED ON: " + clubName + " into " + target.getDataId() + " ===");
        return result;
    }

    /** CARRY-89b: the carried game becomes the current one with fresh engine managers (as a loaded game is bound) */
    private void bindCarried(SaveGame game) {
        app.startLoadedGame(game);
        com.rndmodgames.futtoboru.engine.ScriptsManager scripts = new com.rndmodgames.futtoboru.engine.ScriptsManager(app);
        com.rndmodgames.futtoboru.engine.AuthorityManager authority =
                new com.rndmodgames.futtoboru.engine.AuthorityManager(app);
        app.setScriptsManager(scripts);
        app.setGameEngine(new com.rndmodgames.futtoboru.engine.FuttoboruGameEngine(app, scripts, authority));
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

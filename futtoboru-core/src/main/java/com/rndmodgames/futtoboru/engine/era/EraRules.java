package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * G-11: the one place game code asks "which law, ball, kit or league rule holds on this date". It reads the era
 * profile of the loaded game data ({@link GameData#era()}, core + mods); before the database is loaded (unit tests,
 * tools) it falls back to the shipped core files. Rules code reads {@code EraRules.at(date)} instead of a hard-coded
 * year (e.g. goal nets from 1891-92, points per win); the ECS engine can take {@code RulesProfile.fromEra(at(date),
 * year)} the same way. W-03: it reads the profile of the game being played, so a game with its own era schedule
 * (Living History, Sandbox) resolves its own dates; a Historical game reads the loaded profile untouched.
 */
public final class EraRules {

    private static volatile EraProfile shipped;

    /** W-03: the game whose era schedule applies (the application's current game), or null. */
    private static volatile SaveGame game;

    /** Test hook: build the scheduled profile even for an empty schedule (the Historical identity guard). */
    static volatile boolean alwaysScheduled;

    /** Test hook (W-11): the loaded profile of a test, e.g. the shipped events plus a sandbox-only one. */
    static volatile EraProfile testLoaded;

    /** W-03: the last scheduled profile and what it was built from. */
    private record Scheduled(EraProfile base, Map<String, LocalDate> schedule, LocalDate holdAfter,
            boolean ignoreFloors, EraProfile profile) {
    }

    private static volatile Scheduled scheduled;

    private EraRules() {
    }

    /**
     * W-03: the game whose schedule {@link #profile()} follows; {@code Futtoboru.setCurrentGame} calls it, null when
     * no game is played.
     */
    public static void useGame(SaveGame current) {
        game = current;
    }

    /** LD-13: the game {@link #useGame} named (the application's current game), or null. */
    public static SaveGame currentGame() {
        return game;
    }

    /**
     * The era profile of the game being played: the loaded one ({@link #loadedProfile()}) untouched when the game has
     * no era schedule (Historical, older saves), else {@link EraProfile#withSchedule(Map, LocalDate)} of it with the
     * game's schedule; in Living History and Sandbox the V events after the career's start wait for the schedule.
     */
    public static EraProfile profile() {
        EraProfile base = loadedProfile();
        SaveGame g = game;
        if (g == null || (g.getEraSchedule().isEmpty() && !alwaysScheduled)) {
            return base.hasSandboxEvents() ? base.withSchedule(Map.of(), null, false) : base; // W-11: S stays hidden
        }
        Map<String, LocalDate> schedule = EraSchedule.dates(g);
        LocalDate holdAfter = WorldOptions.worldMode(g) == WorldMode.HISTORICAL || g.getGameStartDate() == null
                || g.getEraSchedule().isEmpty() ? null : g.getGameStartDate().toLocalDate();
        boolean floors = SandboxRules.ignoreFloors(g);
        Scheduled s = scheduled;
        if (s != null && s.base == base && s.schedule.equals(schedule) && Objects.equals(s.holdAfter, holdAfter)
                && s.ignoreFloors == floors) {
            return s.profile;
        }
        EraProfile p = base.withSchedule(schedule, holdAfter, floors);
        scheduled = new Scheduled(base, schedule, holdAfter, floors, p);
        return p;
    }

    /** The era profile of the loaded data, or the shipped core one when nothing (valid) is loaded. */
    public static EraProfile loadedProfile() {
        EraProfile forTest = testLoaded;
        if (forTest != null) {
            return forTest;
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null && data.era() != null) {
            return data.era();
        }
        EraProfile p = shipped;
        if (p == null) {
            p = EraProfile.loadDefault();
            shipped = p;
        }
        return p;
    }

    /**
     * Every parameter on {@code date} with every scoped event applied; a null date is the baseline (1888-89).
     * ER65-01: never for a match or competition read (an Italy-only rule would reach an English match): those use
     * {@link #at(LocalDate, String)} or {@link #at(LocalDate, String, String)}.
     */
    public static EraProfile.Resolved at(LocalDate date) {
        EraProfile p = profile();
        return date == null ? p.baseline() : p.at(date);
    }

    /**
     * ER65-01: every parameter on {@code date} for a competition data id, the country taken from the competition's
     * own record ({@code competitions.json} {@code country}); see {@link #at(LocalDate, String, String)}.
     */
    public static EraProfile.Resolved at(LocalDate date, String competition) {
        return at(date, null, competition);
    }

    /**
     * ER65-01 (D73 Q4): every parameter on {@code date} for a match or competition read. A null {@code country} is
     * the competition's own ({@code competitions.json}); still null (a friendly, an unknown id), no country-scoped
     * event applies. An event scoped to competitions reaches {@code competition} and the competitions of its
     * {@code family} ({@code football-league} reaches the Third Divisions); a null competition is not filtered.
     * CONT-12: a competition with its own rule block ({@link CompetitionRules}) has it put over the read.
     */
    public static EraProfile.Resolved at(LocalDate date, String country, String competition) {
        EraProfile p = profile();
        String[] scope = competitionScope(competition);
        LocalDate day = date == null ? p.baselineDate() : date;
        // CONT-12: the competition's own rule block (a continental file's `rules`) holds over the date's events
        return CompetitionRules.apply(p.scoped(day, country != null ? country : scope[0], competition, scope[1],
                id -> competitionScope(id)[0]), competition, day);
    }

    /**
     * POL-01: every parameter on {@code date} for one match. A match of a competition reads that competition's own
     * scope ({@link #at(LocalDate, String)}); a friendly (null competition) reads the era default of
     * {@code homeCountry}, the home club's country (null: none), never a competition-only rule such as the League's
     * substitute rule. Both engines read matches through this scope.
     */
    public static EraProfile.Resolved matchAt(LocalDate date, String competition, String homeCountry) {
        if (competition != null) {
            return at(date, competition);
        }
        EraProfile p = profile();
        return p.friendly(date == null ? p.baselineDate() : date, homeCountry);
    }

    /** DC-04b: the last {@link #on} read, so a loop over one day does not resolve every event again. */
    private record OnRead(EraProfile profile, LocalDate day, String country, EraProfile.Resolved resolved) {
    }

    private static volatile OnRead lastOn;

    /**
     * DC-04b (D80): every parameter on {@code date} for {@code country} (a country data id; null: none), the era
     * default with every competition-only rule left out. A null date is the baseline. Game code reads its dated
     * per-country constants here ({@code league.strikeFrom}...) instead of a hard-coded year.
     */
    public static EraProfile.Resolved on(LocalDate date, String country) {
        EraProfile p = profile();
        LocalDate day = date == null ? p.baselineDate() : date;
        OnRead last = lastOn;
        if (last != null && last.profile == p && last.day.equals(day) && Objects.equals(last.country, country)) {
            return last.resolved;
        }
        EraProfile.Resolved r = p.friendly(day, country);
        lastOn = new OnRead(p, day, country, r);
        return r;
    }

    /** DC-04b: a date parameter (yyyy-mm-dd text) as read by {@link #on}; null when it is empty. */
    public static LocalDate dateParam(LocalDate date, String country, String param) {
        String v = on(date, country).getString(param);
        return v.isEmpty() ? null : LocalDate.parse(v);
    }

    /** POL-01: the club's country data id for a friendly's scope (null when unknown). */
    public static String countryOf(com.rndmodgames.futtoboru.data.Club club) {
        return com.rndmodgames.futtoboru.engine.country.CountryContext.of(club); // DC-02
    }

    /** POL-01: the country data id of {@code match}'s home club in {@code save} (null when unknown). */
    public static String homeCountryOf(SaveGame save, com.rndmodgames.futtoboru.data.Match match) {
        Long id = match != null ? match.getHomeClubId() : null;
        return id == null || save == null ? null : countryOf(save.getClubById(id));
    }

    /** ER65-01: the competition's {@code country} and {@code family} from the loaded data, else the shipped core. */
    public static String[] competitionScope(String competition) {
        if (competition == null) {
            return new String[2];
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null) {
            DataRecord c = data.get(GameData.COMPETITION, competition);
            if (c != null) {
                return new String[] { c.str("country", null), c.str("family", null) };
            }
        }
        String[] shippedScope = shippedCompetitions().get(competition);
        if (shippedScope != null) {
            return shippedScope.clone();
        }
        // ENG-PITCH65: a league made in play with no record in the data (the Football Alliance) takes its country
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues
                .byDataId(game, competition);
        String country = league == null || league.getCountry() == null ? null : league.getCountry().getDataId();
        return new String[] { country, null };
    }

    private static volatile Map<String, String[]> shippedCompetitions;

    /**
     * The shipped {@code competitions.json} of every pack in {@code gamedata/index.txt} (core first; ER65-01b: the
     * season packs too, e.g. the Second Division of 1892-93): id to {country, family} (unit tests, tools: no database).
     */
    private static Map<String, String[]> shippedCompetitions() {
        Map<String, String[]> m = shippedCompetitions;
        if (m != null) {
            return m;
        }
        m = new java.util.HashMap<>();
        String index = resource("gamedata/index.txt");
        java.util.List<String> packs = new java.util.ArrayList<>();
        packs.add("core");
        if (index != null) {
            for (String line : index.split("\\R")) {
                String pack = line.trim();
                if (!pack.isEmpty() && !pack.startsWith("#") && !packs.contains(pack)) {
                    packs.add(pack);
                }
            }
        }
        for (String pack : packs) {
            String json = resource("gamedata/" + pack + "/competitions.json");
            if (json == null) {
                continue;
            }
            JsonValue root = new JsonReader().parse(json);
            for (JsonValue c = root.child; c != null; c = c.next) {
                m.putIfAbsent(c.getString("id"),
                        new String[] { c.getString("country", null), c.getString("family", null) });
            }
        }
        shippedCompetitions = m;
        return m;
    }

    /** A classpath resource as text, or null when absent or unreadable. */
    private static String resource(String path) {
        try (java.io.InputStream in = EraRules.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /**
     * True when goal nets are fitted on {@code date} ({@code rules.goalNets}, from 1891-92): the scoped read with no
     * competition, which no competition scope filters. Match code passes its competition: {@link #goalNets(LocalDate,
     * String)}.
     */
    public static boolean goalNets(LocalDate date) {
        return goalNets(date, null);
    }

    /**
     * ER65-01b: true when goal nets are fitted on {@code date} in {@code competition} (a data id; null: a friendly,
     * not filtered). The League (and its family) and the British cups and leagues have them from 1891-92.
     */
    public static boolean goalNets(LocalDate date, String competition) {
        return at(date, competition).getBoolean("rules.goalNets");
    }

    /** POL-01: as {@link #goalNets(LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static boolean goalNets(LocalDate date, String competition, String homeCountry) {
        return matchAt(date, competition, homeCountry).getBoolean("rules.goalNets");
    }

    /**
     * REV65-06: true when the linesmen (the umpires of the first years) are named neutrally by the league or association
     * on {@code date} ({@code rules.officialsAppointment} NEUTRAL, dated data, a placeholder date); false while each club
     * names one of its own committee men. A null date is the first season: false.
     */
    public static boolean officialsNeutral(LocalDate date, String competition, String homeCountry) {
        return date != null
                && "NEUTRAL".equals(matchAt(date, competition, homeCountry).getString("rules.officialsAppointment"));
    }

    /**
     * REV65-14: true when the league's own committee draws the fixture list on {@code date} ({@code rules.fixtureList}
     * DRAWN, dated data, a placeholder date); false while the clubs arrange it between themselves (1888). A null
     * date is the first season: false.
     */
    public static boolean fixturesDrawn(LocalDate date, String competition) {
        return date != null && "DRAWN".equals(at(date, competition).getString("rules.fixtureList"));
    }

    /** POL-01: as {@link #refereeOnField(LocalDate, String)}; a friendly takes the era default of {@code homeCountry}. */
    public static boolean refereeOnField(LocalDate date, String competition, String homeCountry) {
        return date != null
                && !"UMPIRES_AND_REFEREE".equals(matchAt(date, competition, homeCountry).getString("rules.officials"));
    }

    /**
     * ERA-1891-VIEW: true when the referee is on the field and the umpires are linesmen on {@code date} ({@code
     * rules.officials} not {@code UMPIRES_AND_REFEREE}; IFAB June 1891, from 1891-92). A null date is 1888-89: false.
     */
    public static boolean refereeOnField(LocalDate date) {
        return refereeOnField(date, null);
    }

    /** ER65-01b: {@link #refereeOnField(LocalDate)} for {@code competition}'s country and family (scoped read). */
    public static boolean refereeOnField(LocalDate date, String competition) {
        return date != null && !"UMPIRES_AND_REFEREE".equals(at(date, competition).getString("rules.officials"));
    }

    /** ER65-01b: data id of {@code match}'s competition in the game being played (null: a friendly or no game). */
    public static String competitionOf(com.rndmodgames.futtoboru.data.Match match) {
        return competitionOf(game, match);
    }

    /** ER65-01b: data id of {@code match}'s competition in {@code save} (null: a friendly, no game, no data id). */
    public static String competitionOf(SaveGame save, com.rndmodgames.futtoboru.data.Match match) {
        Long id = match != null ? match.getCompetitionId() : null;
        if (id == null || save == null) {
            return null;
        }
        for (java.util.List<? extends com.rndmodgames.futtoboru.data.Competition> list : java.util.Arrays.asList(
                save.getAllLeagues(), save.getAllCups())) {
            if (list == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.Competition c : list) {
                if (c != null && id.equals(c.getId())) {
                    return c.getDataId();
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------- DC-04a: dated per-country rows

    /**
     * DC-04a (D80): true when the flag era parameter {@code param} holds on {@code date} for {@code country} (data id;
     * null: only rows with no country scope apply). The dated rows live in core/era/events.json, not in code.
     */
    public static boolean on(LocalDate date, String country, String param) {
        if (date == null) {
            return false;
        }
        EraProfile.Resolved r = profile().scoped(date, country, null, null);
        return r.has(param) && r.getBoolean(param);
    }

    /** DC-04a: {@link #on(LocalDate, String, String)} for a competition's country (a data id; null: no country). */
    public static boolean onFor(LocalDate date, String competition, String param) {
        return on(date, competitionScope(competition)[0], param);
    }

    /** DC-04a: the {@code effective} day of the era event {@code id}, or null when no such row is loaded. */
    public static LocalDate eventDate(String id) {
        for (EraProfile.Event e : loadedProfile().events()) {
            if (e.id().equals(id)) {
                return e.effective();
            }
        }
        return null;
    }

    /** DC-04a: the {@code announced} day of the era event {@code id}, or null when no such row is loaded. */
    public static LocalDate eventAnnounced(String id) {
        for (EraProfile.Event e : loadedProfile().events()) {
            if (e.id().equals(id)) {
                return e.announced();
            }
        }
        return null;
    }

    /** RULE-90: the era parameter of the penalty kick proposed but not yet law (McCrum, IFAB June 1890, put off). */
    public static final String PENALTY_KICK_PROPOSED = "rules.penaltyKickProposed";

    /**
     * RULE-90: true when the penalty kick is on the table but not the law on {@code date}: the Irish FA's proposal
     * (William McCrum) was put off by the Board in June 1890, so 1890-91 is played without it while the papers argue
     * for it; false once {@code rules.penaltyKick} holds (1891-92, or a Living History meeting's vote) and before 1890.
     */
    public static boolean penaltyKickDebated(LocalDate date) {
        if (date == null) {
            return false;
        }
        EraProfile.Resolved r = at(date);
        return r.has(PENALTY_KICK_PROPOSED) && r.getBoolean(PENALTY_KICK_PROPOSED)
                && !r.getBoolean("rules.penaltyKick");
    }

    /** RULE-91: the levy the League last called from each member club, in pence (five guineas, September 1891). */
    public static final String LEAGUE_MEMBER_LEVY = "league.memberLevyPence";

    /**
     * RULE-91: the levy every Football League club pays on {@code date}: {@code league.memberLevyPence} on the day it
     * takes a new value above 0 (the League meeting of 19 September 1891 levied five guineas a club towards its
     * expenses), else 0, so a levy is charged once and never again on the days after.
     */
    public static int leagueLevyDuePence(LocalDate date) {
        if (date == null) {
            return 0;
        }
        EraProfile.Resolved today = at(date);
        int levy = today.has(LEAGUE_MEMBER_LEVY) ? today.getInt(LEAGUE_MEMBER_LEVY) : 0;
        if (levy <= 0) {
            return 0;
        }
        EraProfile.Resolved before = at(date.minusDays(1));
        int was = before.has(LEAGUE_MEMBER_LEVY) ? before.getInt(LEAGUE_MEMBER_LEVY) : 0;
        return levy != was ? levy : 0;
    }

    /** RULE-91: the League recognises only the vote of a club's members' majority (Manchester meeting, February 1892). */
    public static final String CLUB_MAJORITY_RULE = "league.clubMajorityRule";

    /**
     * RULE-91: true when the League recognises only the action of a majority of a club's members at a duly-constituted
     * meeting on {@code date} (resolved at Manchester in February 1892 over the Everton dispute); false before.
     */
    public static boolean clubMajorityRule(LocalDate date) {
        if (date == null) {
            return false;
        }
        EraProfile.Resolved r = at(date);
        return r.has(CLUB_MAJORITY_RULE) && r.getBoolean(CLUB_MAJORITY_RULE);
    }

    /**
     * FROST-01: the multiplier on the frozen-ground chance on {@code date} ({@code weather.frostShare}); 1 (off) when
     * the era data sets none, so seeded results do not move outside the 1890-91 hard winter.
     */
    public static double frostShare(LocalDate date) {
        return frostShare(at(date));
    }

    /** The frost multiplier of one resolved date: 1 when absent. */
    public static double frostShare(EraProfile.Resolved r) {
        return r.has("weather.frostShare") ? r.getDouble("weather.frostShare") : 1.0;
    }

    // ---------------------------------------------------------------------------------- RULE-DIV: league shape

    /** The era parameter of the League's divisions (1 until 1892-93, 2 from it, 3 from 1920-21). */
    public static final String DIVISIONS = "league.divisions";
    /** The era parameter of how clubs move between the divisions ({@link Promotion}). */
    public static final String PROMOTION = "league.promotion";
    /** The era parameter of the bottom places that seek re-election. */
    public static final String RE_ELECTION_BOTTOM = "league.reElectionBottom";

    /**
     * RULE-DIV: how clubs move between the League's divisions ({@code league.promotion}): none (one division, or no
     * movement), test matches (1893-98) or automatic promotion and relegation (from 1898-99).
     */
    public enum Promotion {
        NONE, TEST_MATCHES, AUTOMATIC;

        /** The data word ("TEST_MATCHES", "testMatches", "automatic"...); NONE when absent or unknown. */
        public static Promotion parse(String word) {
            if (word == null) {
                return NONE;
            }
            String w = word.trim().replace("_", "").replace("-", "").toUpperCase(java.util.Locale.ROOT);
            for (Promotion p : values()) {
                if (p.name().replace("_", "").equals(w)) {
                    return p;
                }
            }
            return NONE;
        }
    }

    /** RULE-DIV: the League's divisions on a resolved date ({@code league.divisions}, 1 when the era says nothing). */
    public static int divisions(EraProfile.Resolved r) {
        return r != null && r.has(DIVISIONS) ? Math.max(1, r.getInt(DIVISIONS)) : 1;
    }

    /** RULE-DIV: how clubs move between divisions on a resolved date; NONE with one division. */
    public static Promotion promotion(EraProfile.Resolved r) {
        if (r == null || divisions(r) < 2 || !r.has(PROMOTION)) {
            return Promotion.NONE;
        }
        return Promotion.parse(r.getString(PROMOTION));
    }

    /** RULE-DIV: the bottom places that seek re-election on a resolved date, or null when the era says nothing. */
    public static Integer reElectionBottom(EraProfile.Resolved r) {
        return r != null && r.has(RE_ELECTION_BOTTOM) ? Math.max(0, r.getInt(RE_ELECTION_BOTTOM)) : null;
    }
}

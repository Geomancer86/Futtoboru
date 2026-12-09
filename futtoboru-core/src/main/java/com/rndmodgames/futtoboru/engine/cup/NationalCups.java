package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCO-CUP: a national cup played on its own country's calendar (the Scottish Cup on Scotland's), beside the FA Cup on
 * England's. Such a cup is open to its country's clubs only (each club enters its own country's cup), joins a game
 * with them (the Scottish clubs of 30 April 1890) and runs its seasons on that country's calendar
 * ({@code season.json countryCalendars}, its {@code cups}). The FA Cup is not one: its country has no calendar of its
 * own, so every rule here leaves it exactly as it was.
 */
public final class NationalCups {

    private NationalCups() {
    }

    /** The data id of the cup's country, or null */
    public static String countryOf(Competition cup) {
        return CountryContext.of(cup); // DC-03c: the competition's own country, else its record's, else its authority's
    }

    /** True for a cup on its own country's calendar (the Scottish Cup); false for the FA Cup and the charity cups */
    public static boolean ownCalendar(Competition cup) {
        if (cup == null || cup.getDataId() == null || !Competition.COMPETITION_CUP.equals(cup.getCompetitionType())
                || CharityCups.isCharity(cup)) {
            return false;
        }
        String country = countryOf(cup);
        return CalendarRules.hasOwn(country) && CalendarRules.countryListsCup(country, cup.getDataId());
    }

    /**
     * SCO-CUP2: true when the cup was not played in the season starting in {@code startYear} (a war): the competition's
     * data {@code suspendedFrom}..{@code suspendedUntil}, season start years, inclusive. No edition is opened then.
     */
    public static boolean suspended(Competition cup, int startYear) {
        com.rndmodgames.futtoboru.system.data.GameData data = DatabaseLoader.getInstance().getGameData();
        if (cup == null || cup.getDataId() == null || data == null) {
            return false;
        }
        com.rndmodgames.futtoboru.system.data.DataRecord rec = data.get(
                com.rndmodgames.futtoboru.system.data.GameData.COMPETITION, cup.getDataId());
        Integer from = rec != null ? rec.integer("suspendedFrom") : null;
        Integer until = rec != null ? rec.integer("suspendedUntil") : null;
        return from != null && startYear >= from && (until == null || startYear <= until);
    }

    /**
     * ARG67-19: the dated note of a cup edition abandoned after a stage, or null. The competition's data
     * {@code abandoned} rows ({@code season} start year, {@code after} the stage reached: {@code final-first-leg}) say
     * which edition was never finished (the 1970 Copa Argentina: the final's return leg was never played).
     */
    public static String abandonedAfter(Competition cup, int startYear, String stage) {
        com.rndmodgames.futtoboru.system.data.GameData data = DatabaseLoader.getInstance().getGameData();
        com.rndmodgames.futtoboru.system.data.DataRecord rec = cup != null && cup.getDataId() != null && data != null
                ? data.get(com.rndmodgames.futtoboru.system.data.GameData.COMPETITION, cup.getDataId()) : null;
        com.badlogic.gdx.utils.JsonValue rows = rec != null ? rec.raw("abandoned") : null;
        for (com.badlogic.gdx.utils.JsonValue r = rows != null ? rows.child : null; r != null; r = r.next) {
            if (r.getInt("season", Integer.MIN_VALUE) == startYear && stage.equals(r.getString("after", null))) {
                return r.getString("note", "abandoned");
            }
        }
        return null;
    }

    /**
     * C2-18a: true when the cup engine may open an edition of the cup for the season starting in {@code startYear}.
     * A competition with {@code pyramidStage} (the 1893-98 test matches: the pyramid's moves play them) never; one
     * with {@code openFrom} only from that season (the League Cup, the Charity Shield: listed in every English career,
     * played only once their season's format is in the data). Without either field, always (the FA Cup).
     */
    public static boolean opens(Competition cup, int startYear) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        com.rndmodgames.futtoboru.system.data.GameData data = db != null ? db.getGameData() : null;
        if (cup == null || cup.getDataId() == null || data == null) {
            return true;
        }
        com.rndmodgames.futtoboru.system.data.DataRecord rec = data.get(
                com.rndmodgames.futtoboru.system.data.GameData.COMPETITION, cup.getDataId());
        if (rec == null) {
            return true;
        }
        if (Boolean.TRUE.equals(rec.bool("pyramidStage", Boolean.FALSE))) {
            return false;
        }
        Integer from = rec.integer("openFrom");
        return from == null || startYear >= from;
    }

    /**
     * FIX-ARGREV-07 (D31): true when the game holds cups of the club's country and none of them is played in the season
     * starting in {@code startYear} ({@link #opens}, {@link #suspended}): the Copa Argentina before its first edition.
     * A committee then asks for no cup tie. False when the game holds no cup of that country at all (as before).
     */
    public static boolean noneOpen(SaveGame game, Club club, int startYear) {
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        if (game == null || country == null || game.getAllCups() == null) {
            return false;
        }
        boolean any = false;
        for (Competition c : game.getAllCups()) {
            if (c == null || !Competition.COMPETITION_CUP.equals(c.getCompetitionType()) || CharityCups.isCharity(c)
                    || !country.equals(countryOf(c))) {
                continue;
            }
            any = true;
            if (opens(c, startYear) && !suspended(c, startYear)) {
                return false;
            }
        }
        return any;
    }

    /**
     * The season (start year) a date belongs to for the cup: its own country's calendar (D80 DC-03a2: a country with
     * no calendar of its own, England's explicit shell entry included, reads the seasons' base calendar)
     */
    public static int seasonOf(Competition cup, LocalDate date) {
        return SeasonCalendar.startYearOf(date, countryOf(cup));
    }

    /** The cup's calendar of the season starting in {@code startYear} */
    public static SeasonCalendar calendar(Competition cup, int startYear) {
        String id = cup != null ? cup.getDataId() : null;
        return SeasonCalendar.forSeason(startYear, countryOf(cup)).withCup(id);
    }

    /** The cup's calendar of the season a date belongs to (the FA Cup: {@link SeasonCalendar#forCupDate}) */
    public static SeasonCalendar calendarOf(Competition cup, LocalDate date) {
        if (!ownCalendar(cup)) {
            return SeasonCalendar.forCupDate(date).withCup(cup != null ? cup.getDataId() : null);
        }
        return calendar(cup, seasonOf(cup, date));
    }

    /**
     * The calendar a cup match's replay and next round are read from: its cup's own country calendar for a cup on
     * one, else {@link SeasonCalendar#forCupDate} as before (the season's first cup, the FA Cup)
     */
    public static SeasonCalendar calendarOfMatch(SaveGame game, com.rndmodgames.futtoboru.data.Match match,
            LocalDate date) {
        Competition cup = null;
        if (game != null && game.getAllCups() != null && match != null && match.getCompetitionId() != null) {
            for (Competition c : game.getAllCups()) {
                if (c != null && match.getCompetitionId().equals(c.getId())) {
                    cup = c;
                    break;
                }
            }
        }
        if (ownCalendar(cup)) {
            return calendarOf(cup, date);
        }
        // START65-11: a cup listed in England's calendar after the FA Cup (the League Cup) reads its own rules
        return cup != null && cup.getDataId() != null ? SeasonCalendar.forCupDate(date).withCup(cup.getDataId())
                : SeasonCalendar.forCupDate(date);
    }

    /** The season label of a start year for the cup ("1890-91") */
    public static String label(Competition cup, int startYear) {
        return calendar(cup, startYear).label();
    }

    /** True when the club may enter the cup, in the game being played ({@link #member(SaveGame, Competition, Club)}) */
    public static boolean member(Competition cup, Club club) {
        return member(com.rndmodgames.futtoboru.engine.era.EraRules.currentGame(), cup, club);
    }

    /**
     * True when the club may enter the cup. A cup on its own calendar (the Scottish Cup) takes its own country's clubs
     * only. FIX-CUP-MEMBER (D31): any other national cup (the FA Cup) takes its association's clubs: the club's country
     * is the cup's, or the club plays in a league of the cup's country (the Welsh clubs of the Football League in
     * 1965), or the cup's sourced data editions of the season and the five before it list clubs of the club's country
     * (the Irish and Welsh entrants of 1888-90): never another association's clubs (an Argentine club, a Scot whose
     * own cup is in the game). A cup or club of unknown country (tests, legacy saves) is open, as before.
     */
    public static boolean member(SaveGame game, Competition cup, Club club) {
        if (club == null) {
            return false;
        }
        String country = countryOf(cup);
        if (ownCalendar(cup)) {
            return club.getCountry() != null && country != null && country.equals(club.getCountry().getDataId());
        }
        String clubCountry = club.getCountry() != null ? club.getCountry().getDataId() : null;
        if (country == null || clubCountry == null || country.equals(clubCountry)) {
            return true;
        }
        if (game != null) {
            League league = Leagues.of(game, club);
            if (league != null && country.equals(league.getCountryDataId())) {
                return true;
            }
            if (club.getCountry().getId() != null && countriesWithOwnCup(game).contains(club.getCountry().getId())) {
                return false; // SCO-CUP: a club whose country plays its own cup enters that one
            }
        }
        int startYear = game != null && game.getGameDate() != null ? seasonOf(cup, game.getGameDate().toLocalDate())
                : Integer.MAX_VALUE;
        return admittedCountries(cup, startYear).contains(clubCountry);
    }

    /** Years before the season whose sourced cup entrants still admit their countries (D30: placeholder) */
    public static final int ADMIT_YEARS = 5;

    private static final java.util.Map<String, java.util.Set<String>> ADMITTED = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * FIX-CUP-MEMBER: the countries (data ids) of the clubs the cup's sourced data editions list in the season starting
     * in {@code startYear} and the {@link #ADMIT_YEARS} before it; with none in that window, the latest edition before
     * it. The data is the dated admit list; a save's own editions never are (a wrong entry would carry on).
     */
    public static java.util.Set<String> admittedCountries(Competition cup, int startYear) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || cup == null || cup.getDataId() == null || db.getCompetitions() == null) {
            return java.util.Set.of();
        }
        String key = System.identityHashCode(db) + ":" + cup.getDataId() + ":" + startYear;
        return ADMITTED.computeIfAbsent(key, k -> {
            Competition data = null;
            for (Competition c : db.getCompetitions()) {
                if (c != null && cup.getDataId().equals(c.getDataId())) {
                    data = c;
                    break;
                }
            }
            java.util.Set<String> out = new java.util.HashSet<>();
            if (data == null || data.getEditions() == null) {
                return out;
            }
            int latest = Integer.MIN_VALUE;
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : data.getEditions()) {
                int y = startYearOf(e);
                if (y != Integer.MIN_VALUE && y <= startYear && y > latest) {
                    latest = y;
                }
            }
            int from = Math.min(latest, startYear - ADMIT_YEARS);
            for (com.rndmodgames.futtoboru.data.CompetitionEdition e : data.getEditions()) {
                int y = startYearOf(e);
                if (y == Integer.MIN_VALUE || y > startYear || y < from || e.getParticipantClubsIds() == null) {
                    continue;
                }
                for (Long id : e.getParticipantClubsIds()) {
                    Club c = db.getClubById(id);
                    if (c != null && c.getCountry() != null && c.getCountry().getDataId() != null) {
                        out.add(c.getCountry().getDataId());
                    }
                }
            }
            return java.util.Collections.unmodifiableSet(out);
        });
    }

    private static final java.util.regex.Pattern SEASON_LABEL = java.util.regex.Pattern.compile("(\\d{4})-\\d{2,4}");

    /** The start year of a data edition: its start date, else the "1888-89" of its name, else MIN_VALUE */
    private static int startYearOf(com.rndmodgames.futtoboru.data.CompetitionEdition e) {
        if (e == null) {
            return Integer.MIN_VALUE;
        }
        if (e.getName() != null) {
            java.util.regex.Matcher m = SEASON_LABEL.matcher(e.getName());
            if (m.find()) {
                return Integer.parseInt(m.group(1));
            }
        }
        if (e.getStartDate() != null) {
            return SeasonCalendar.defaultStartYearOf(e.getStartDate().toLocalDate());
        }
        return Integer.MIN_VALUE;
    }

    /** The top league of the cup's country in the game (its last table tops up the exempt clubs), or null */
    public static League leagueOf(SaveGame game, Competition cup) {
        String country = countryOf(cup);
        League best = null;
        for (League l : Leagues.all(game)) {
            if (l != null && country != null && country.equals(l.getCountryDataId())
                    && (best == null || Leagues.effectiveLevelOf(game, l) < Leagues.effectiveLevelOf(game, best))) {
                best = l;
            }
        }
        return best;
    }

    /** The countries (runtime ids) whose own cup is in the game: their clubs enter that cup, not another country's */
    public static java.util.Set<Long> countriesWithOwnCup(SaveGame game) {
        java.util.Set<Long> out = new java.util.HashSet<>();
        if (game != null && game.getAllCups() != null) {
            for (Competition c : game.getAllCups()) {
                if (c != null && c.getCountryId() != null && ownCalendar(c)) {
                    out.add(c.getCountryId());
                }
            }
        }
        return out;
    }

    /** True when the game has at least {@code n} clubs that may enter the cup */
    public static boolean hasMembers(SaveGame game, Competition cup, int n) {
        int found = 0;
        for (Club c : game.getAllClubs()) {
            if (member(cup, c) && CupEntry.eligible(c) && ++found >= n) {
                return true;
            }
        }
        return false;
    }

    /**
     * The cups on their own country's calendar that the game lacks and whose country now has clubs in the world join
     * it (the Scottish Cup on 30 April 1890, with Scotland's clubs; at once in a later start or an older save). Their
     * seasons are then opened by rule on their calendar. Nothing is drawn or numbered here.
     */
    public static List<Competition> join(SaveGame game, DatabaseLoader db) {
        List<Competition> out = new ArrayList<>();
        if (game == null || db == null || game.getAllCups() == null || game.getAllClubs() == null) {
            return out;
        }
        for (Competition data : db.getCompetitions()) {
            if (!ownCalendar(data) || inGame(game, data)) {
                continue;
            }
            String country = countryOf(data);
            boolean clubs = false;
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getCountry() != null && country.equals(c.getCountry().getDataId())) {
                    clubs = true;
                    break;
                }
            }
            if (clubs) {
                Competition cup = data.copyForGame();
                cup.getEditions().removeIf(e -> !db.isPlayEdition(e)); // the real editions stay reference (D17)
                game.getAllCups().add(cup);
                out.add(cup);
                Log.info(Log.ENGINE_AUTHORITY, "NationalCups", cup.getName() + " joins the game with " + country
                        + "'s clubs");
            }
        }
        return out;
    }

    private static boolean inGame(SaveGame game, Competition data) {
        for (Competition c : game.getAllCups()) {
            if (c != null && ((c.getId() != null && c.getId().equals(data.getId()))
                    || (c.getDataId() != null && c.getDataId().equals(data.getDataId())))) {
                return true;
            }
        }
        return false;
    }
}

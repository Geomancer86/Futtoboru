package com.rndmodgames.futtoboru.autotest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.cup.CupOptIn;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * PLAY65-01: a 1965-66 career (Liverpool's manager, England and Scotland) driven day by day from its 1 April 1965
 * start, the way the Continue button goes: mandatory letters read, the day's own match played from its preview. Each
 * day it checks that the day moved, every match before it was played once ({@link GameInvariants#matchesPlayedOnce})
 * and every balance is a finite, plausible number; each Monday the live tables ({@link GameInvariants#tables}). What it
 * saw (matches by competition and round, letters, AI contract moves) is kept for the tests to assert.
 * {@link Play1965SliceTest} runs it to 30 September 1965, {@link Season1965BotTest} to the 1 June 1966 rollover.
 */
public final class Career1965 {

    static final long SEED = 1965L;
    static final String SEASON = "1965-66";
    /** a balance beyond this (in the club's own money) is a broken sum, not a 1965 club */
    static final BigDecimal BALANCE_LIMIT = new BigDecimal("100000000");

    final Futtoboru app;
    public final SaveGame game;
    final FuttoboruGameEngine engine;
    /** the problems met, in order (an empty list is a clean run) */
    final List<String> problems = new ArrayList<>();
    /** played matches by competition data id, then round ("?" when it has none): how many */
    final Map<String, Map<String, Integer>> playedByCompetition = new TreeMap<>();
    /** played matches by competition data id: the first day one was played */
    final Map<String, LocalDate> firstPlayed = new TreeMap<>();
    /** the AI clubs' engagements on the first day, by club id */
    private final Map<Long, Set<Long>> startContracts = new HashMap<>();
    private final Set<Long> countedMatches = new HashSet<>();
    private final Map<Long, String> competitionDataIds = new HashMap<>();
    int days;
    /** FIX-LONG1: "no club since <date>: <why>" once the player's club is gone (null while he has one) */
    String noClub;

    private Career1965(Futtoboru app, SaveGame game) {
        this.app = app;
        this.game = game;
        this.engine = app.getGameEngine();
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub()) {
                startContracts.put(c.getId(), contractIds(c));
            }
        }
        dayOneLeagues();
    }

    /**
     * FIX-START-LEAGUES (D31): on the first day every league script due by then has run, and a start after the
     * founding years (1900 on: every league is older than its start season) has its leagues in the main authority
     * with their fixtures; a 1965 Argentine career once had none until 17 April
     */
    private void dayOneLeagues() {
        String where = "day 1 " + today();
        int due = 0;
        for (com.rndmodgames.futtoboru.data.scripts.BasicScript s : game.getGameScripts()) {
            if (s.getScriptType() == com.rndmodgames.futtoboru.data.scripts.BasicScript.LEAGUE_CREATION_SCRIPT
                    && !s.getExecutionTime().isAfter(game.getGameDate())) {
                due++;
                if (!s.getIsExecuted()) {
                    problems.add(where + ": league script not run: " + s.getName());
                }
            }
        }
        int leagues = game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null ? 0
                : game.getMainAuthority().getLeagues().size();
        if (leagues < due || (today().getYear() >= 1900 && leagues == 0)) {
            problems.add(where + ": " + leagues + " leagues in the main authority (" + due + " due)");
        }
        if (leagues > 0 && today().getYear() >= 1900) {
            for (com.rndmodgames.futtoboru.data.League l : game.getMainAuthority().getLeagues()) {
                boolean fixtures = l.getLeagueClubs() != null && l.getLeagueClubs().stream()
                        .anyMatch(c -> c.getScheduledMatches().stream().anyMatch(
                                m -> m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH));
                if (!fixtures) {
                    problems.add(where + ": " + l.getName() + " has no fixtures");
                }
            }
        }
    }

    /** New Game's 1965-66 start, as Liverpool's manager on the instant result (the slice tests the club's systems) */
    public static Career1965 start() {
        return start(SEASON, "england", "liverpool", List.of("england", "scotland"), PlayerBot.onEcs());
    }

    /** LONG-65: any 1965 start: season data id, the manager's country and club, the countries played, the engine */
    public static Career1965 start(String seasonDataId, String startCountry, String clubDataId,
            List<String> countries, boolean ecs) {
        return start(seasonDataId, startCountry, clubDataId, countries, ecs, LocalDateTime.of(1925, 7, 14, 0, 0));
    }

    /** LONG-65: as above, with the manager's birth date (an 1890s start needs an older man) */
    static Career1965 start(String seasonDataId, String startCountry, String clubDataId, List<String> countries,
            boolean ecs, LocalDateTime birth) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonDataId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonDataId);
        Country home = db.getCountryByDataId(startCountry);
        Person owner = new Person();
        owner.setName("Bot");
        owner.setLastname("Manager");
        owner.setBirthDate(birth);
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        for (String c : countries) {
            selected.add(db.getCountryByDataId(c));
        }
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubDataId))
                .ecsEngine(ecs).seed(SEED));
        return new Career1965(app, game);
    }

    public static void finish() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    LocalDate today() {
        return game.getGameDate().toLocalDate();
    }

    /** advances day by day until {@code last} has been played (the date is then the day after), or a problem stops it */
    void playTo(LocalDate last) {
        while (problems.isEmpty() && !today().isAfter(last)) {
            LocalDate day = today();
            try {
                playDay();
                if (problems.isEmpty()) {
                    check(day);
                }
            } catch (RuntimeException | AssertionError e) {
                problems.add(day + ": " + e);
                e.printStackTrace();
            }
        }
    }

    /** presses the main button until the date moves on */
    private void playDay() {
        LocalDateTime before = game.getGameDate();
        for (int press = 0; press < 8; press++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (game.getGameDate().isAfter(before)) {
                days++;
                return;
            }
        }
        problems.add(before.toLocalDate() + ": the day did not move (action " + engine.getNextGameAction() + ")");
    }

    private void check(LocalDate played) {
        if (noClub == null && game.getCurrentClub() == null) {
            noClub = "no club since " + played + ": " + whyNoClub(played);
            System.out.println("LONG65 " + noClub);
            problems.add(noClub); // the bots assert the player keeps his club; this stops the run with the reason
            return;
        }
        String where = "seed " + SEED + ", " + today();
        GameInvariants.matchesPlayedOnce(where, game, today());
        for (Club c : game.getAllClubs()) {
            BigDecimal b = c.getClubBalance();
            GameInvariants.check(b != null && b.abs().compareTo(BALANCE_LIMIT) < 0, where + " " + c.getName(),
                    "balance " + b);
        }
        if (played.getDayOfWeek() == java.time.DayOfWeek.MONDAY) {
            GameInvariants.tables(where, game);
        }
        countPlayed();
    }

    /**
     * FIX-ARG-LONG: the competitions by id, read again whenever a played match names one not met yet (a cup the game
     * creates later, the 1966 Copa Libertadores, was counted as "type-3-..." and the bot saw no Libertadores match)
     */
    private void mapCompetitions() {
        List<Competition> all = new ArrayList<>(game.getAllLeagues());
        all.addAll(game.getAllCups());
        for (Competition c : all) {
            competitionDataIds.put(c.getId(), c.getDataId());
            for (CompetitionEdition e : c.getEditions()) {
                competitionDataIds.put(e.getId(), c.getDataId());
            }
        }
    }

    private String competitionOf(Match m) {
        String comp = m.getCompetitionEditionId() != null ? competitionDataIds.get(m.getCompetitionEditionId()) : null;
        if (comp == null && m.getCompetitionId() != null) {
            comp = competitionDataIds.get(m.getCompetitionId());
        }
        return comp;
    }

    private void countPlayed() {
        if (competitionDataIds.isEmpty()) {
            mapCompetitions();
        }
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (!countedMatches.add(m.getId())) {
                    continue;
                }
                String comp = competitionOf(m);
                if (comp == null && (m.getCompetitionEditionId() != null || m.getCompetitionId() != null)) {
                    mapCompetitions(); // a competition created since the map was read
                    comp = competitionOf(m);
                }
                if (comp == null) {
                    comp = m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH ? "friendly"
                            : "type-" + m.getMatchType() + "-" + m.getCompetitionId();
                }
                String round = m.getRound() == null ? "?" : String.valueOf(m.getRound());
                playedByCompetition.computeIfAbsent(comp, k -> new TreeMap<>()).merge(round, 1, Integer::sum);
                LocalDate d = m.getMatchDateTime() == null ? null : m.getMatchDateTime().toLocalDate();
                if (d != null) {
                    firstPlayed.merge(comp, d, (a, b) -> a.isBefore(b) ? a : b);
                }
            }
        }
    }

    int played(String competitionDataId) {
        return playedByCompetition.getOrDefault(competitionDataId, Map.of()).values().stream().mapToInt(i -> i).sum();
    }

    boolean letter(String type) {
        for (Message m : game.getAllMessages()) {
            if (m != null && type.equals(m.getMessageType())) {
                return true;
            }
        }
        return false;
    }

    boolean lawsLetter() {
        return letter(SeasonLaws.MESSAGE_TYPE);
    }

    boolean optInLetter() {
        return letter(CupOptIn.MSG_LETTER);
    }

    /** the AI clubs with an engagement that was not on their books on the first day (a signing or a new contract) */
    List<String> aiContractMoves() {
        List<String> moved = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            Set<Long> before = startContracts.get(c.getId());
            if (before == null) {
                continue;
            }
            for (Long id : contractIds(c)) {
                if (!before.contains(id)) {
                    moved.add(c.getName());
                    break;
                }
            }
        }
        return moved;
    }

    private static Set<Long> contractIds(Club c) {
        Set<Long> ids = new HashSet<>();
        if (c.getPlayerContracts() != null) {
            for (PlayerContract pc : c.getPlayerContracts()) {
                if (pc != null && pc.getId() != null) {
                    ids.add(pc.getId());
                }
            }
        }
        return ids;
    }

    /** the League matches dated on or before {@code day} that are not played, by club (should be none) */
    List<String> unplayedLeagueFixtures(LocalDate day) {
        List<String> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime() != null
                        && !m.getMatchDateTime().toLocalDate().isAfter(day) && !Boolean.TRUE.equals(m.getIsPlayed())) {
                    out.add(GameInvariants.describe(game, m));
                }
            }
        }
        return out;
    }

    /** LONG-65: the leagues' last final tables: "name: champion pts, goals/game" (leagues with no final table yet are left out) */
    List<String> finalTables() {
        List<String> out = new ArrayList<>();
        if (game.getMainAuthority() == null) {
            return out;
        }
        for (com.rndmodgames.futtoboru.data.League league : game.getMainAuthority().getLeagues()) {
            List<com.rndmodgames.futtoboru.data.LeagueStandingRow> rows = null;
            String season = "";
            for (CompetitionEdition e : league.getEditions()) {
                if (e.getFinalStandings() != null && !e.getFinalStandings().isEmpty()) {
                    rows = e.getFinalStandings();
                    season = e.getStartDate() != null ? " " + e.getStartDate().getYear() : ""; // FIX-ROLL-TABLE
                }
            }
            if (rows == null) {
                continue;
            }
            int played = 0;
            int goals = 0;
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : rows) {
                played += r.getPlayed() == null ? 0 : r.getPlayed();
                goals += r.getGoalsFor() == null ? 0 : r.getGoalsFor();
            }
            Club champion = game.getClubById(rows.get(0).getClubId());
            out.add(String.format(java.util.Locale.ROOT, "%s%s: %s %s pts, %.2f goals/game (%d clubs)", league.getName(),
                    season,
                    champion == null ? "?" : champion.getName(), rows.get(0).getPoints(),
                    played == 0 ? 0.0 : 2.0 * goals / played, rows.size()));
        }
        return out;
    }

    /** FIX-ROLL-TABLE: the league's edition of the season starting in {@code startYear}, or null */
    static CompetitionEdition edition(com.rndmodgames.futtoboru.data.League league, int startYear) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == startYear) {
                return e;
            }
        }
        return null;
    }

    /** FIX-LONG1: the letters of the day the player lost his club (type and title), and his post's state */
    private String whyNoClub(LocalDate day) {
        List<String> letters = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getMessageTime() != null && !m.getMessageTime().toLocalDate().isBefore(day.minusDays(1))) {
                letters.add(m.getMessageType() + " \"" + m.getTitle() + "\"");
            }
        }
        Person me = game.getOwner();
        return "club id " + (me == null ? "?" : me.getCurrentClubId()) + ", committee in charge "
                + game.isCommitteeInCharge() + ", letters " + letters;
    }

    /** the player's club in its league table now: "club Nth of M with P pts" ({@link #noClub} when he has none) */
    String ownPosition() {
        Club own = game.getCurrentClub();
        if (own == null) {
            return noClub != null ? noClub : "no club on " + today();
        }
        for (com.rndmodgames.futtoboru.data.League league : Leagues.all(game)) {
            if (league.getLeagueClubs() != null && league.getLeagueClubs().contains(own)) {
                List<Club> sorted = new ArrayList<>(league.getLeagueClubs());
                sorted.sort((a, b) -> Integer.compare(b.getPoints() == null ? 0 : b.getPoints(),
                        a.getPoints() == null ? 0 : a.getPoints()));
                return own.getName() + " " + (sorted.indexOf(own) + 1) + " of " + sorted.size() + " in "
                        + league.getName();
            }
        }
        return own.getName() + " (no league)";
    }

    /** the League goals per game over everything played so far (a plausible 1965 figure is about 2 to 4) */
    double leagueGoalsPerGame() {
        Set<Long> seen = new HashSet<>();
        int matches = 0;
        int goals = 0;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && seen.add(m.getId())) {
                    matches++;
                    goals += (m.getHomeGoals() == null ? 0 : m.getHomeGoals())
                            + (m.getAwayGoals() == null ? 0 : m.getAwayGoals());
                }
            }
        }
        return matches == 0 ? 0 : goals / (double) matches;
    }

    /** LONG-65: the one-block report the long tier prints (its "LONG65 " lines go to the Jenkins build description) */
    String longReport(String name) {
        return "LONG65 " + name + ": to " + today() + " (" + days + " days), " + ownPosition() + ", "
                + String.format(java.util.Locale.ROOT, "%.2f", leagueGoalsPerGame()) + " goals/game, tables "
                + finalTables() + ", problems " + problems;
    }

    String report() {
        return "PLAY65-01 to " + today() + " (" + days + " days): played " + playedByCompetition + ", first days "
                + firstPlayed + ", laws " + lawsLetter() + ", opt-in " + optInLetter() + ", AI contract moves "
                + aiContractMoves().size() + ", problems " + problems;
    }
}

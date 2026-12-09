package com.rndmodgames.futtoboru.engine.season;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.cup.TieResolver;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892f: the test matches between the divisions (docs/design/LEAGUE_1892.md §4 (b)-(d); first played 22 April
 * 1893). When the era gives the League {@code league.testMatchPairs} k &gt; 0 for the next season (default 0: nothing
 * changes) and both divisions' tables are final, the First Division's n-k+1..n meet the Second's k..1 as 1893 paired
 * them (16th v 1st, 15th v 2nd, 14th v 3rd), one match each on a neutral ground, the Saturday after both tables end.
 * A draw is replayed at the same ground (the Thursday after, else the next day both clubs are free), at most
 * {@link #MAX_REPLAYS} times; after that the First Division club keeps its place (D30: placeholder, no case in
 * history). The winner plays in the First Division next season: a Second Division winner and its First Division
 * loser change divisions through {@link Leagues#join} before either next season is made.
 * <p>
 * Until the ties are decided neither division's next season is generated and neither annual meeting is held; a
 * meeting due before the last tie moves to the day after it. The tests replace the First Division's re-election
 * ({@link #placesFor}: its bottom clubs do not retire); the Second's bottom clubs still seek re-election at its own
 * meeting. The neutral ground is a League club's ground other than the two clubs' (D30: placeholder, "nearest to
 * both" needs places the data does not hold yet), drawn from the game's seeded source. The same path for every club,
 * AI and player alike (D31); the player's club in a tie gets the fixture letter with the reason (its table place),
 * any replay and the outcome; everybody reads the ties and the results in the news.
 */
public final class TestMatches {

    /** The era parameter: the pairs of clubs that meet (0: no test matches). */
    public static final String PAIRS = "league.testMatchPairs";

    public static final String MSG_FIXTURE = "TEST_MATCH_FIXTURE";
    public static final String MSG_REPLAY = "TEST_MATCH_REPLAY";
    public static final String MSG_OUTCOME = "TEST_MATCH_OUTCOME";
    public static final String MSG_ARRANGED = "TEST_MATCHES_ARRANGED";
    public static final String MSG_DECIDED = "TEST_MATCHES_DECIDED";
    /** RULE-DIV: the letter of automatic promotion and relegation. */
    public static final String MSG_AUTOMATIC = "PROMOTION_AUTOMATIC";

    /** Replays of a drawn tie before the First Division club keeps its place (D30: placeholder). */
    static final int MAX_REPLAYS = 2;
    /** Weeks the first match may wait for a Saturday both clubs are free (then it is played anyway). */
    private static final int MAX_WEEKS = 6;

    private final Futtoboru app;
    private BiFunction<League, LocalDate, Integer> pairs = TestMatches::pairsFromEra;
    /** RULE-DIV: the places automatic promotion moves after the season starting in a year (0: none). */
    private BiFunction<League, Integer, Integer> automatic = (l, y) -> automaticFromEra(EraRules.profile(), y);

    public TestMatches(Futtoboru app) {
        this.app = app;
    }

    /** Tests: the pairs the era gives the League for the season that opens on a day (default: the era). */
    public void setPairs(BiFunction<League, LocalDate, Integer> pairs) {
        this.pairs = pairs != null ? pairs : (l, d) -> 0;
    }

    /** Tests: the places automatic promotion moves after the season starting in a year (default: the era). */
    public void setAutomatic(BiFunction<League, Integer, Integer> automatic) {
        this.automatic = automatic != null ? automatic : (l, y) -> 0;
    }

    /** RULE-DIV: the ties when the era says test matches but not how many ({@code league.testMatchPairs}; 1893: 3). */
    public static final int DEFAULT_PAIRS = 3;
    /** RULE-DIV: the era parameter of the places automatic promotion moves each way (1898-99: 2). */
    public static final String AUTOMATIC_PLACES = "league.automaticPlaces";
    /** RULE-DIV: the places moved when the era says automatic promotion but not how many (D30: 1898's two). */
    public static final int DEFAULT_AUTOMATIC_PLACES = 2;

    /**
     * RULE-DIV: the pairs that play after the season before the one opening on {@code day}: test matches only while
     * the era's {@code league.promotion} for the season just played (its opening day) is TEST_MATCHES; then the era's
     * {@code league.testMatchPairs} on {@code day}, else {@link #DEFAULT_PAIRS}. 0 otherwise.
     */
    public static int pairsFromEra(League league, LocalDate day) {
        return pairsFromEra(EraRules.profile(), day);
    }

    /** RULE-DIV: {@link #pairsFromEra(League, LocalDate)} on a given era profile (tests: fixture events). */
    public static int pairsFromEra(EraProfile profile, LocalDate day) {
        if (day == null || profile == null) {
            return 0;
        }
        LocalDate played = AuthorityManager.nextSeasonStart(day.getYear() - 1).toLocalDate();
        if (promotionOf(profile, played) != EraRules.Promotion.TEST_MATCHES) {
            return 0;
        }
        // C2-08: the pyramid's testMatches link gives the pairs (its eraKey read from the era when the era has it)
        PyramidSeason.Mechanism m = mechanism(TEST_MATCHES, day.getYear() - 1);
        return PyramidSeason.size(m, eraInt(profile.at(day, null, Leagues.legacyTop()), m, PAIRS), DEFAULT_PAIRS);
    }

    /** C2-08: England's level 1/2 link kinds, as the era's {@code league.promotion} names them. */
    static final String TEST_MATCHES = "testMatches";
    static final String AUTO = "auto";
    /** The levels this adapter links (the First and Second Divisions). */
    static final int UPPER = 1;
    static final int LOWER = 2;

    /**
     * C2-08: the ties when the data names no {@code tie} words: a draw replayed {@link #MAX_REPLAYS} times on a
     * neutral ground, then the upper club stays (the rule before C2-08).
     */
    static final TieRules FALLBACK_TIE = TieRules.of(1, Integer.MAX_VALUE, "REPLAY:NEUTRAL", "REPLAY:NEUTRAL",
            "UPPER_STAYS");

    /** The level 1/2 link of {@code kind} for the season starting in {@code year} (data), or null. */
    static PyramidSeason.Link link(String kind, int year) {
        return PyramidSeason.moveLink(Leagues.legacyPyramid(), UPPER, LOWER, year, kind);
    }

    /** The first mechanism of {@code kind} on that link, or null. */
    static PyramidSeason.Mechanism mechanism(String kind, int year) {
        PyramidSeason.Link l = link(kind, year);
        return l != null ? l.mechanism(kind) : null;
    }

    /** The era's value of the mechanism's {@code eraKey} (else {@code key}), or null when the era lacks it. */
    private static Integer eraInt(EraProfile.Resolved era, PyramidSeason.Mechanism m, String key) {
        if (m != null && m.eraKey() == null && (m.count() != null || m.pairs() != null)) {
            return null; // LD-13: a link with its own number (a Sandbox link row) moves that many, not the era's
        }
        String k = m != null && m.eraKey() != null ? m.eraKey() : key;
        return era != null && era.has(k) ? era.getInt(k) : null;
    }

    /**
     * RULE-DIV: the places automatic promotion moves each way after the season starting in {@code year}: the era's
     * {@code league.automaticPlaces} (else {@link #DEFAULT_AUTOMATIC_PLACES}) while {@code league.promotion} for that
     * season is AUTOMATIC; 0 otherwise.
     */
    public static int automaticFromEra(EraProfile profile, int year) {
        if (profile == null) {
            return 0;
        }
        LocalDate played = AuthorityManager.nextSeasonStart(year).toLocalDate();
        if (promotionOf(profile, played) != EraRules.Promotion.AUTOMATIC) {
            return 0;
        }
        // C2-08: the pyramid's auto link gives the places (its eraKey read from the era when the era has it)
        PyramidSeason.Mechanism m = mechanism(AUTO, year);
        return PyramidSeason.size(m, eraInt(profile.at(played, null, Leagues.legacyTop()), m, AUTOMATIC_PLACES),
                DEFAULT_AUTOMATIC_PLACES);
    }

    private static EraRules.Promotion promotionOf(EraProfile profile, LocalDate day) {
        return EraRules.promotion(profile.at(day, null, Leagues.legacyTop()));
    }

    private SaveGame save() {
        return app != null ? app.getCurrentGame() : null;
    }

    // ------------------------------------------------------------------------------------------------ the rule

    /**
     * The pairs that play after the season starting in {@code year}: the era's word for the next season, when the
     * Second Division played that season too; never more than half of either division. 0: no test matches.
     */
    public int pairsAfter(int year) {
        SaveGame game = save();
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        League second = SecondDivision.of(game);
        if (fl == null || second == null || second.isLapsed()) {
            return 0;
        }
        CompetitionEdition first = edition(fl, year);
        CompetitionEdition other = edition(second, year);
        if (first == null || other == null) {
            return 0;
        }
        Integer auto = automatic.apply(fl, year);
        if (auto != null && auto > 0) {
            return 0; // RULE-DIV: automatic promotion, no test matches
        }
        Integer n = pairs.apply(fl, AuthorityManager.nextSeasonStart(year + 1).toLocalDate());
        if (n == null || n <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(n, Math.min(size(first) / 2, size(other) / 2)));
    }

    /**
     * RULE-DIV: the places automatic promotion moves each way after the season starting in {@code year} (the era's
     * {@code league.promotion} AUTOMATIC), when the Second Division played that season too; never more than half of
     * either division. 0: no automatic promotion (test matches, re-election or nothing decide).
     */
    public int automaticAfter(int year) {
        SaveGame game = save();
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        League second = SecondDivision.of(game);
        if (fl == null || second == null || second.isLapsed()) {
            return 0;
        }
        CompetitionEdition first = edition(fl, year);
        CompetitionEdition other = edition(second, year);
        if (first == null || other == null) {
            return 0;
        }
        Integer n = automatic.apply(fl, year);
        if (n == null || n <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(n, Math.min(size(first) / 2, size(other) / 2)));
    }

    /** RULE-DIV: the First Division places that change hands after the season: automatic or test-match pairs. */
    public int movesAfter(int year) {
        int auto = automaticAfter(year);
        return auto > 0 ? auto : pairsAfter(year);
    }

    /**
     * The hook of {@link ReElectionManager#open}: the First Division's places the test matches decide for the season
     * that opens on {@code nextOpening} (its bottom clubs then do not seek re-election); 0 for any other league.
     */
    public int placesFor(League league, LocalDate nextOpening) {
        if (league == null || nextOpening == null || !Leagues.isTopOf(save(), league, Leagues.legacyPyramid())) {
            return 0;
        }
        return movesAfter(nextOpening.getYear() - 1);
    }

    /**
     * @return true while test matches stand between this division's finished season and its next one (not yet
     *         arranged, or not yet decided): no next season, no annual meeting
     */
    public boolean blocks(League league) {
        SaveGame game = save();
        if (league == null || game == null) {
            return false;
        }
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        League second = SecondDivision.of(game);
        if (league != fl && league != second) {
            return false;
        }
        int year = finishedYear(fl, second);
        if (year < 0 || movesAfter(year) <= 0) {
            return false;
        }
        // C2-08: the link's blocking flag (no link in the data, as a test's own pairs: it blocks, as before)
        PyramidSeason.Link link = link(automaticAfter(year) > 0 ? AUTO : TEST_MATCHES, year);
        if (link != null && !link.blocks()) {
            return false;
        }
        TestMatchSeries series = edition(fl, year).getTestMatches();
        return series == null || !series.isApplied();
    }

    /** @return the series after the season starting in {@code year}, or null */
    public TestMatchSeries seriesOf(int year) {
        League fl = Leagues.topOf(save(), Leagues.legacyPyramid());
        CompetitionEdition e = edition(fl, year);
        return e != null ? e.getTestMatches() : null;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * Called by the authority every day before the annual meetings: arranges the ties once both tables are final,
     * then follows each tie (a draw is replayed), and once all are decided moves the clubs between the divisions.
     */
    public void daily(LocalDateTime now) {
        SaveGame game = save();
        if (game == null || now == null) {
            return;
        }
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        League second = SecondDivision.of(game);
        int year = finishedYear(fl, second);
        if (year < 0) {
            return;
        }
        CompetitionEdition first = edition(fl, year);
        CompetitionEdition other = edition(second, year);
        int auto = automaticAfter(year);
        if (auto > 0) {
            if (first.getTestMatches() == null && !first.getFinalStandings().isEmpty()
                    && !other.getFinalStandings().isEmpty()) {
                TestMatchSeries moved = automatic(fl, first, other, auto, now);
                first.setTestMatches(moved);
                applyAutomatic(game, fl, second, moved);
            }
            return;
        }
        int n = pairsAfter(year);
        if (n <= 0) {
            return;
        }
        TestMatchSeries series = first.getTestMatches();
        if (series == null) {
            if (first.getFinalStandings().isEmpty() || other.getFinalStandings().isEmpty()) {
                return; // a table is still being played
            }
            series = arrange(game, fl, second, first, other, n, now);
            first.setTestMatches(series);
        }
        if (series.isApplied()) {
            return;
        }
        follow(game, fl, second, series, now);
        if (series.allDecided()) {
            apply(game, fl, second, series);
        }
        meetingsAfterTheLastTie(fl, second, series);
    }

    /** The ties from the two final tables: the First's n-k+1..n v the Second's k..1, all on one Saturday. */
    TestMatchSeries arrange(SaveGame game, League fl, League second, CompetitionEdition first,
            CompetitionEdition other, int n, LocalDateTime now) {
        TestMatchSeries series = new TestMatchSeries(first.getStartDate() != null ? first.getStartDate().getYear()
                : yearOf(fl, now));
        List<LeagueStandingRow> top = other.getFinalStandings();
        List<LeagueStandingRow> bottom = first.getFinalStandings();
        Set<Long> playing = new HashSet<>();
        List<PyramidSeason.Tie<LeagueStandingRow>> ties = PyramidSeason.crossTies(bottom, top, n); // C2-08: pairing cross
        for (int i = 0; i < ties.size(); i++) {
            LeagueStandingRow low = ties.get(i).upper();
            LeagueStandingRow high = ties.get(i).lower();
            TestMatchTie tie = new TestMatchTie(low.getClubId(), place(low, bottom.size() - i), high.getClubId(),
                    place(high, i + 1));
            series.getTies().add(tie);
            playing.add(low.getClubId());
            playing.add(high.getClubId());
        }
        List<String> grounds = grounds(game, fl, second, playing);
        LocalDate today = now.toLocalDate();
        List<Match> made = new ArrayList<>();
        for (TestMatchTie tie : series.getTies()) {
            LocalDate day = firstSaturday(game, tie, today);
            Match m = match(game, tie.getFirstClubId(), tie.getSecondClubId(), day);
            Set<String> taken = new HashSet<>();
            for (Match other2 : made) {
                if (other2.getMatchDateTime().toLocalDate().equals(day) && other2.getVenue() != null) {
                    taken.add(other2.getVenue());
                }
            }
            tie.setVenue(venue(game, grounds, taken, tie, null, m.getId()));
            m.setVenue(tie.getVenue());
            schedule(game, m);
            tie.getMatchIds().add(m.getId());
            made.add(m);
            Log.info(Log.ENGINE_AUTHORITY, "TestMatches", "Test match: " + name(game, tie.getFirstClubId()) + " ("
                    + tie.getFirstPlace() + ") v " + name(game, tie.getSecondClubId()) + " (" + tie.getSecondPlace()
                    + ") on " + day + " at " + (tie.getVenue() != null ? tie.getVenue() : "the home ground"));
        }
        MessageManager messages = messages();
        if (messages != null) {
            messages.deliverMessage(arrangedLetter(game, fl, second, series, n));
            Club own = game.getCurrentClub();
            TestMatchTie mine = own != null ? series.tieOf(own.getId()) : null;
            if (mine != null) {
                messages.deliverMessage(fixtureLetter(game, fl, second, mine, own, n));
            }
        }
        return series;
    }

    /** C2-15: the League's season of {@code now} on its own country's calendar (England's), never the career's */
    static int yearOf(League fl, LocalDateTime now) {
        return SeasonCalendar.startYearOf(now.toLocalDate(), Leagues.calendarCountry(fl));
    }

    /** Each undecided tie: its latest match played decides it, or a draw is replayed (capped). */
    void follow(SaveGame game, League fl, League second, TestMatchSeries series, LocalDateTime now) {
        Club own = game.getCurrentClub();
        MessageManager messages = messages();
        for (TestMatchTie tie : series.getTies()) {
            if (tie.isDecided()) {
                continue;
            }
            Match last = find(game, tie, tie.lastMatchId());
            if (last == null) {
                Log.warn(Log.ENGINE_AUTHORITY, "TestMatches", "Test match " + tie.lastMatchId()
                        + " not found: the First Division club keeps its place");
                tie.setWinnerId(tie.getFirstClubId());
                tie.setDecidedByCommittee(true);
                continue;
            }
            if (!Boolean.TRUE.equals(last.getIsPlayed()) || last.getHomeGoals() == null || last.getAwayGoals() == null) {
                continue;
            }
            int home = last.getHomeGoals();
            int away = last.getAwayGoals();
            // C2-08: the link's tie words decide through C2-10's resolver (side A: the First Division club)
            TieResolver.Decision d = PyramidSeason.decide(mechanism(TEST_MATCHES, series.getYear() != null
                    ? series.getYear() : yearOf(fl, now)),
                    new PyramidSeason.Tie<>(tie.getFirstClubId(), tie.getSecondClubId()), played(game, tie), true,
                    series.getYear() != null ? series.getYear() : 0, FALLBACK_TIE);
            if (d.kind == TieResolver.Kind.DECIDED && !"UPPER_STAYS".equals(d.how)) {
                tie.setWinnerId(d.aWins ? tie.getFirstClubId() : tie.getSecondClubId());
            } else if (d.kind == TieResolver.Kind.REPLAY) {
                LocalDate day = replayDay(game, last, now.toLocalDate());
                Match replay = match(game, last.getAwayClubId(), last.getHomeClubId(), day); // ends swapped, as a cup replay
                Set<String> taken = new HashSet<>();
                String elsewhere = venue(game, grounds(game, fl, second, Set.of(tie.getFirstClubId(), tie.getSecondClubId())), taken, tie,
                        last.getVenue(), replay.getId());
                replay.setVenue(elsewhere != null ? elsewhere : last.getVenue()); // another neutral ground if one is near
                tie.setVenue(replay.getVenue());
                schedule(game, replay);
                tie.getMatchIds().add(replay.getId());
                Log.info(Log.ENGINE_AUTHORITY, "TestMatches", "Test match drawn " + home + "-" + away + ": replay on "
                        + day);
                if (messages != null) {
                    messages.deliverMessage(replayLetter(game, last, replay, tie, own));
                }
            } else {
                tie.setWinnerId(tie.getFirstClubId());
                tie.setDecidedByCommittee(true);
            }
        }
    }

    /**
     * C2-08: the tie's matches for the resolver, side A the First Division club. A match before the last that cannot
     * be read counts as a draw (a replay followed it, so it was one).
     */
    static List<TieResolver.Played> played(SaveGame game, TestMatchTie tie) {
        List<TieResolver.Played> out = new ArrayList<>();
        List<Long> ids = tie.getMatchIds();
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.get(i);
            Match m = find(game, tie, id);
            boolean aHome = m == null || tie.getFirstClubId().equals(m.getHomeClubId());
            if (m == null || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                if (i == ids.size() - 1) {
                    break;
                }
                out.add(new TieResolver.Played(id != null ? id : 0L, aHome, 0, 0, false));
                continue;
            }
            int a = aHome ? m.getHomeGoals() : m.getAwayGoals();
            int b = aHome ? m.getAwayGoals() : m.getHomeGoals();
            out.add(new TieResolver.Played(m.getId() != null ? m.getId() : 0L, aHome, a, b, false));
        }
        return out;
    }

    /** Every tie decided: the Second Division winners and the First Division losers change divisions. */
    void apply(SaveGame game, League fl, League second, TestMatchSeries series) {
        for (TestMatchTie tie : series.getTies()) {
            if (!tie.swaps()) {
                continue;
            }
            Club up = game.getClubById(tie.getSecondClubId());
            Club down = game.getClubById(tie.getFirstClubId());
            if (up != null) {
                Leagues.join(game, fl, up);
            }
            if (down != null) {
                Leagues.join(game, second, down);
            }
            Log.info(Log.ENGINE_AUTHORITY, "TestMatches", (up != null ? up.getName() : tie.getSecondClubId())
                    + " goes up to " + fl.getName() + ", " + (down != null ? down.getName() : tie.getFirstClubId())
                    + " goes down to " + second.getName());
        }
        series.setApplied(true);
        MessageManager messages = messages();
        if (messages != null) {
            messages.deliverMessage(decidedLetter(game, fl, second, series));
            Club own = game.getCurrentClub();
            TestMatchTie mine = own != null ? series.tieOf(own.getId()) : null;
            if (mine != null) {
                messages.deliverMessage(outcomeLetter(game, fl, second, series, mine, own));
            }
        }
    }

    /**
     * RULE-DIV: automatic promotion and relegation: the First Division's bottom n change places with the Second's top
     * n, no match played. Kept as a series of decided ties (marked automatic) so the meetings and the report see it.
     */
    TestMatchSeries automatic(League fl, CompetitionEdition first, CompetitionEdition other, int n, LocalDateTime now) {
        TestMatchSeries series = new TestMatchSeries(first.getStartDate() != null ? first.getStartDate().getYear()
                : yearOf(fl, now));
        series.setAutomatic(true);
        List<LeagueStandingRow> top = other.getFinalStandings();
        List<LeagueStandingRow> bottom = first.getFinalStandings();
        // C2-08: the generic auto moves of the link (n already the era's or the data's count, capped)
        PyramidSeason.Mechanism auto = new PyramidSeason.Mechanism(AUTO, n, null, null);
        PyramidSeason.Link link = new PyramidSeason.Link(series.getYear(), series.getYear(), UPPER, LOWER,
                List.of(auto), List.of(auto));
        List<PyramidSeason.Swap<LeagueStandingRow>> swaps = PyramidSeason.autoMoves(link, bottom, List.of(top), null);
        for (int i = 0; i < swaps.size(); i++) {
            LeagueStandingRow low = swaps.get(i).down();
            LeagueStandingRow high = swaps.get(i).up();
            TestMatchTie tie = new TestMatchTie(low.getClubId(), place(low, bottom.size() - i), high.getClubId(),
                    place(high, i + 1));
            tie.setWinnerId(high.getClubId());
            series.getTies().add(tie);
        }
        return series;
    }

    /** RULE-DIV: the promoted and relegated clubs change divisions; the letters say so (no scores: no matches). */
    void applyAutomatic(SaveGame game, League fl, League second, TestMatchSeries series) {
        List<String> up = new ArrayList<>();
        List<String> down = new ArrayList<>();
        for (TestMatchTie tie : series.getTies()) {
            Club promoted = game.getClubById(tie.getSecondClubId());
            Club relegated = game.getClubById(tie.getFirstClubId());
            if (promoted != null) {
                Leagues.join(game, fl, promoted);
            }
            if (relegated != null) {
                Leagues.join(game, second, relegated);
            }
            up.add(name(game, tie.getSecondClubId()));
            down.add(name(game, tie.getFirstClubId()));
        }
        series.setApplied(true);
        Log.info(Log.ENGINE_AUTHORITY, "TestMatches", "Automatic promotion: " + String.join(", ", up) + " up to "
                + fl.getName() + "; " + String.join(", ", down) + " down to " + second.getName());
        MessageManager messages = messages();
        if (messages == null) {
            return;
        }
        messages.deliverMessage(message(MSG_AUTOMATIC, MessagePriority.NORMAL,
                LanguageModLoader.format("promotion_automatic_title", season(series)),
                LanguageModLoader.format("promotion_automatic_text", String.join(", ", up), fl.getName(),
                        String.join(", ", down), second.getName())));
        Club own = game.getCurrentClub();
        TestMatchTie mine = own != null ? series.tieOf(own.getId()) : null;
        if (mine != null) {
            boolean promoted = own.getId().equals(mine.getSecondClubId());
            messages.deliverMessage(message(MSG_AUTOMATIC, MessagePriority.URGENT,
                    LanguageModLoader.format(promoted ? "promotion_automatic_own_up_title"
                            : "promotion_automatic_own_down_title", own.getName(), season(series)),
                    LanguageModLoader.format(promoted ? "promotion_automatic_own_up_text"
                            : "promotion_automatic_own_down_text", own.getName(), fl.getName(), second.getName())
                            + "\n\n" + whyOwn(series, mine, promoted, fl, second)));
        }
    }

    /** FIX-SQUADTARGET: the why line of the player's own move: the rule (the bottom n down / the top n up) and the place. */
    private static String whyOwn(TestMatchSeries series, TestMatchTie mine, boolean promoted, League fl, League second) {
        int n = series.getTies().size();
        int size = Math.max(1, (promoted ? second : fl).getLeagueClubs().size());
        int place = Math.max(1, promoted ? mine.getSecondPlace() : mine.getFirstPlace());
        String rule = (promoted ? "move_why_up" : "move_why_down") + (n == 1 ? "_one" : "");
        return MoveWhy.line(rule, n == 1 ? 0 : n, place, size);
    }

    /** A pending meeting of either division due on or before the last tie's day moves to the day after it. */
    void meetingsAfterTheLastTie(League fl, League second, TestMatchSeries series) {
        LocalDate last = lastTieDay(save(), series);
        if (last == null || series.getYear() == null) {
            return;
        }
        for (League league : new League[] { fl, second }) {
            CompetitionEdition e = edition(league, series.getYear());
            ReElection vote = e != null ? e.getReElection() : null;
            if (vote != null && !vote.isHeld() && vote.getMeeting() != null
                    && !vote.getMeeting().toLocalDate().isAfter(last)) {
                vote.setMeeting(last.plusDays(1).atStartOfDay());
                Log.info(Log.ENGINE_AUTHORITY, "TestMatches", league.getName() + "'s annual meeting moves to "
                        + vote.getMeeting().toLocalDate() + ", after the last test match");
            }
        }
    }

    /** @return the day of the series' latest match (played or not), or null */
    public static LocalDate lastTieDay(SaveGame game, TestMatchSeries series) {
        LocalDate last = null;
        if (game == null || series == null) {
            return null;
        }
        for (TestMatchTie tie : series.getTies()) {
            for (Long id : tie.getMatchIds()) {
                Match m = find(game, tie, id);
                if (m != null && m.getMatchDateTime() != null
                        && (last == null || m.getMatchDateTime().toLocalDate().isAfter(last))) {
                    last = m.getMatchDateTime().toLocalDate();
                }
            }
        }
        return last;
    }

    // ------------------------------------------------------------------------------------------------ days, grounds

    /** The first Saturday after today both clubs are free (a later one when not, up to {@link #MAX_WEEKS}). */
    static LocalDate firstSaturday(SaveGame game, TestMatchTie tie, LocalDate today) {
        LocalDate d = today.plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.SATURDAY) {
            d = d.plusDays(1);
        }
        for (int week = 0; week < MAX_WEEKS; week++) {
            LocalDate s = d.plusWeeks(week);
            if (SeasonCalendar.isFree(game, tie.getFirstClubId(), s) && SeasonCalendar.isFree(game, tie.getSecondClubId(), s)) {
                return s;
            }
        }
        return d;
    }

    /** The replay: the Thursday after the drawn match, else the next day (not a Sunday) both clubs are free. */
    static LocalDate replayDay(SaveGame game, Match drawn, LocalDate today) {
        LocalDate base = drawn.getMatchDateTime() != null ? drawn.getMatchDateTime().toLocalDate() : today;
        if (base.isBefore(today)) {
            base = today;
        }
        LocalDate d = base.plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.THURSDAY) {
            d = d.plusDays(1);
        }
        for (int i = 0; i < 28; i++) {
            LocalDate t = d.plusDays(i);
            if (t.getDayOfWeek() != DayOfWeek.SUNDAY && SeasonCalendar.isFree(game, drawn.getHomeClubId(), t)
                    && SeasonCalendar.isFree(game, drawn.getAwayClubId(), t)) {
                return t;
            }
        }
        return d;
    }

    /** The League's grounds (both divisions) other than the playing clubs', in table order of the clubs. */
    static List<String> grounds(SaveGame game, League fl, League second, Set<Long> playing) {
        List<String> out = new ArrayList<>();
        for (League l : new League[] { fl, second }) {
            if (l == null || l.getLeagueClubs() == null) {
                continue;
            }
            for (Club c : l.getLeagueClubs()) {
                Stadium s = c != null ? c.getStadium() : null;
                if (s != null && s.getDataId() != null && !s.getDataId().isBlank() && !playing.contains(c.getId())
                        && !out.contains(s.getDataId())) {
                    out.add(s.getDataId());
                }
            }
        }
        // a ground shared with a playing club is not neutral
        for (Long id : playing) {
            Club c = game.getClubById(id);
            if (c != null && c.getStadium() != null) {
                out.remove(c.getStadium().getDataId());
            }
        }
        return out;
    }

    /**
     * The neutral ground for a tie (D30 placeholder rule, era-true): of the League grounds that belong to neither club,
     * the one nearest to both (smallest farther trip of the two, the sum a small tie-break, {@link GroundPlaces}), grounds already used that day
     * left out while another is left; ties (to the km) go to the bigger ground, then to {@code fork("testmatch:venue:" +
     * matchId)}. A replay ({@code notHere} = the ground of the drawn match) goes to the next-nearest ground when that
     * is near (within half as far again, plus 40 km), else stays. Null if the League has no ground.
     */
    private String venue(SaveGame game, List<String> grounds, Set<String> taken, TestMatchTie tie, String notHere,
            Long matchId) {
        String a = ownGround(game, tie.getFirstClubId());
        String b = ownGround(game, tie.getSecondClubId());
        // TM-NEUTRAL: fair grounds first (another town than both clubs, >= MIN_NEUTRAL_KM from each own ground), then the old rule
        List<String> pool = new ArrayList<>();
        for (String g : grounds) {
            if (!taken.contains(g) && !g.equals(a) && !g.equals(b) && fair(g, a, b)) {
                pool.add(g);
            }
        }
        if (pool.isEmpty()) {
            for (String g : grounds) {
                if (!g.equals(a) && !g.equals(b) && fair(g, a, b)) {
                    pool.add(g);
                }
            }
        }
        if (pool.isEmpty()) {
            for (String g : grounds) {
                if (!taken.contains(g) && !g.equals(a) && !g.equals(b)) {
                    pool.add(g);
                }
            }
        }
        if (pool.isEmpty()) {
            for (String g : grounds) {
                if (!g.equals(a) && !g.equals(b)) {
                    pool.add(g);
                }
            }
        }
        if (pool.isEmpty()) {
            return null;
        }
        RandomSource rng = (app != null ? app.random() : RandomSource.seeded(0L)).fork("testmatch:venue:" + matchId);
        String best = nearest(game, pool, a, b, rng);
        if (notHere == null) {
            return best;
        }
        List<String> others = new ArrayList<>(pool);
        others.remove(notHere);
        if (others.isEmpty()) {
            return notHere;
        }
        String next = nearest(game, others, a, b, rng);
        double bestCost = cost(best, a, b);
        return cost(next, a, b) <= bestCost * 1.5 + 40.0 ? next : notHere;
    }

    /** D30 placeholder: a neutral ground is at least this far (km) from each club's own ground. */
    static final double MIN_NEUTRAL_KM = 15.0;

    /**
     * TM-NEUTRAL: the ground is in another town than both clubs' grounds and at least {@link #MIN_NEUTRAL_KM} from each.
     * A ground without a listed place has no town to compare and counts as far (GroundPlaces.UNKNOWN_KM).
     */
    static boolean fair(String ground, String a, String b) {
        GroundPlaces.Place p = GroundPlaces.of(ground);
        for (String own : new String[] { a, b }) {
            GroundPlaces.Place q = GroundPlaces.of(own);
            if (p != null && q != null && p.town().equals(q.town())) {
                return false;
            }
            if (GroundPlaces.km(ground, own) < MIN_NEUTRAL_KM) {
                return false;
            }
        }
        return true;
    }

    private static double cost(String ground, String a, String b) {
        double da = GroundPlaces.km(ground, a);
        double db = GroundPlaces.km(ground, b);
        return Math.max(da, db) + 0.1 * (da + db); // fair to both: the farther club's trip first
    }

    /** The ground with the smallest cost (to the km), then the biggest capacity, then a seeded pick. */
    private static String nearest(SaveGame game, List<String> pool, String a, String b, RandomSource rng) {
        long bestKm = Long.MAX_VALUE;
        int bestCap = -1;
        List<String> tied = new ArrayList<>();
        for (String g : pool) {
            long km = Math.round(cost(g, a, b));
            int cap = capacity(game, g);
            if (km < bestKm || (km == bestKm && cap > bestCap)) {
                bestKm = km;
                bestCap = cap;
                tied.clear();
                tied.add(g);
            } else if (km == bestKm && cap == bestCap) {
                tied.add(g);
            }
        }
        return tied.get(tied.size() == 1 ? 0 : rng.nextInt(tied.size()));
    }

    private static String ownGround(SaveGame game, Long clubId) {
        Club c = clubId != null ? game.getClubById(clubId) : null;
        return c != null && c.getStadium() != null ? c.getStadium().getDataId() : null;
    }

    private static int capacity(SaveGame game, String ground) {
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getStadium() != null && ground.equals(c.getStadium().getDataId())) {
                return c.getStadium().getCapacity() != null ? c.getStadium().getCapacity() : 0;
            }
        }
        return 0;
    }

    /** A test match (cup type, no cup edition) at kick-off on the day; not yet in the clubs' lists. */
    private static Match match(SaveGame game, Long home, Long away, LocalDate day) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.CUP_MATCH);
        m.setTestMatch(true);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
        m.setIsProposed(false);
        m.setIsAccepted(true);
        m.setIsPlayed(false);
        return m;
    }

    private static void schedule(SaveGame game, Match m) {
        for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
            Club c = game.getClubById(id);
            if (c != null) {
                if (c.getScheduledMatches() == null) {
                    c.setScheduledMatches(new ArrayList<>());
                }
                c.getScheduledMatches().add(m);
            }
        }
    }

    /** The tie's match by id, from either club's fixtures or results. */
    public static Match find(SaveGame game, TestMatchTie tie, Long matchId) {
        if (game == null || matchId == null) {
            return null;
        }
        for (Long clubId : new Long[] { tie.getFirstClubId(), tie.getSecondClubId() }) {
            Club c = game.getClubById(clubId);
            if (c == null) {
                continue;
            }
            for (List<Match> list : List.of(nonNull(c.getScheduledMatches()), nonNull(c.getPlayedMatches()))) {
                for (Match m : list) {
                    if (m != null && matchId.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    private static List<Match> nonNull(List<Match> l) {
        return l != null ? l : List.of();
    }

    // ------------------------------------------------------------------------------------------------ seasons

    /** @return the latest start year either division has a final table for, or -1 */
    private static int finishedYear(League fl, League second) {
        int year = -1;
        for (League l : new League[] { fl, second }) {
            if (l == null || l.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : l.getEditions()) {
                if (e != null && e.getStartDate() != null && !e.getFinalStandings().isEmpty()) {
                    year = Math.max(year, e.getStartDate().getYear());
                }
            }
        }
        return year;
    }

    static CompetitionEdition edition(League league, int year) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                    && (DatabaseLoader.getInstance() == null || DatabaseLoader.getInstance().isPlayEdition(e))) {
                return e;
            }
        }
        return null;
    }

    private static int size(CompetitionEdition e) {
        if (!e.getFinalStandings().isEmpty()) {
            return e.getFinalStandings().size();
        }
        return e.getParticipantClubsIds() != null ? e.getParticipantClubsIds().size() : 0;
    }

    private static int place(LeagueStandingRow row, int fallback) {
        return row.getPosition() != null ? row.getPosition() : fallback;
    }

    private MessageManager messages() {
        return app != null && app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }

    /** The ground's name for a letter: the neutral ground's, else the First Division club's own. */
    public static String groundName(SaveGame game, TestMatchTie tie) {
        Stadium s = null;
        if (tie.getVenue() != null) {
            s = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGroundByDataId(tie.getVenue()) : null;
            if (s == null) {
                for (Club c : game.getAllClubs()) {
                    if (c != null && c.getStadium() != null && tie.getVenue().equals(c.getStadium().getDataId())) {
                        s = c.getStadium();
                        break;
                    }
                }
            }
        }
        if (s == null) {
            Club home = game.getClubById(tie.getFirstClubId());
            s = home != null ? home.getStadium() : null;
        }
        return s != null && s.getName() != null ? s.getName() : LanguageModLoader.getValue("test_match_ground_unnamed");
    }

    /** The town of a club's ground (GroundPlaces), else the club's name. */
    static String town(SaveGame game, Long clubId) {
        GroundPlaces.Place p = GroundPlaces.of(ownGround(game, clubId));
        return p != null ? p.town() : name(game, clubId);
    }

    private static String day(Match m) {
        return GameFormat.weekdayDate(m.getMatchDateTime().toLocalDate());
    }

    private static String season(TestMatchSeries series) {
        return Season.label(series.getYear() != null ? series.getYear() : 0);
    }

    Message arrangedLetter(SaveGame game, League fl, League second, TestMatchSeries series, int n) {
        StringBuilder lines = new StringBuilder();
        for (TestMatchTie tie : series.getTies()) {
            Match m = find(game, tie, tie.getMatchIds().get(0));
            lines.append("\n").append(LanguageModLoader.format("test_matches_tie_line", name(game, tie.getFirstClubId()),
                    tie.getFirstPlace(), name(game, tie.getSecondClubId()), tie.getSecondPlace(),
                    groundName(game, tie), m != null ? day(m) : ""));
        }
        return message(MSG_ARRANGED, MessagePriority.NORMAL,
                LanguageModLoader.format("test_matches_arranged_title", season(series)),
                LanguageModLoader.format("test_matches_arranged_text", n, fl.getName(), second.getName()) + "\n"
                        + lines);
    }

    /** The player's club's fixture: the tie, the day and ground, and why (its table place). */
    public static Message fixtureLetter(SaveGame game, League fl, League second, TestMatchTie tie, Club own, int n) {
        Match m = find(game, tie, tie.getMatchIds().get(0));
        boolean first = own.getId().equals(tie.getFirstClubId());
        String opponent = name(game, first ? tie.getSecondClubId() : tie.getFirstClubId());
        String text = LanguageModLoader.format("test_match_fixture_text", own.getName(), opponent,
                groundName(game, tie), m != null ? day(m) : "")
                + " " + LanguageModLoader.format(
                        fair(tie.getVenue(), ownGround(game, tie.getFirstClubId()), ownGround(game, tie.getSecondClubId()))
                                ? "test_match_ground_why" : "test_match_ground_why_near", groundName(game, tie),
                        town(game, tie.getFirstClubId()), town(game, tie.getSecondClubId()))
                + "\n\n" + LanguageModLoader.format(first ? "test_match_why_first" : "test_match_why_second",
                        own.getName(), first ? tie.getFirstPlace() : tie.getSecondPlace(),
                        (first ? fl : second).getName(), n, fl.getName(), second.getName())
                + "\n\n" + LanguageModLoader.format(first ? "test_match_stakes_first" : "test_match_stakes_second",
                        own.getName(), fl.getName(), second.getName());
        Message letter = message(MSG_FIXTURE, MessagePriority.URGENT,
                LanguageModLoader.format("test_match_fixture_title", own.getName(), opponent,
                        m != null ? GameFormat.mediumDate(m.getMatchDateTime().toLocalDate()) : ""), text);
        return letter;
    }

    private static Message replayLetter(SaveGame game, Match drawn, Match replay, TestMatchTie tie, Club own) {
        String text = LanguageModLoader.format("test_match_replay_text", name(game, drawn.getHomeClubId()),
                drawn.getHomeGoals(), drawn.getAwayGoals(), name(game, drawn.getAwayClubId()), day(replay),
                groundName(game, tie));
        if (drawn.getVenue() != null && !drawn.getVenue().equals(replay.getVenue())) {
            text += " " + LanguageModLoader.format("test_match_replay_elsewhere", town(game, tie.getFirstClubId()),
                    town(game, tie.getSecondClubId()));
        }
        boolean mine = own != null && tie.involves(own.getId());
        Message letter = message(MSG_REPLAY, mine ? MessagePriority.URGENT : MessagePriority.NORMAL,
                LanguageModLoader.format("test_match_replay_title", name(game, replay.getHomeClubId()),
                        name(game, replay.getAwayClubId()), GameFormat.mediumDate(replay.getMatchDateTime().toLocalDate())),
                text);
        return letter;
    }

    public static String scores(SaveGame game, TestMatchTie tie) {
        List<String> out = new ArrayList<>();
        for (Long id : tie.getMatchIds()) {
            Match m = find(game, tie, id);
            if (m != null && m.getHomeGoals() != null && m.getAwayGoals() != null) {
                out.add(LanguageModLoader.format("test_matches_score", name(game, m.getHomeClubId()), m.getHomeGoals(),
                        m.getAwayGoals(), name(game, m.getAwayClubId())));
            }
        }
        return String.join("; ", out);
    }

    public static String meaning(SaveGame game, League fl, League second, TestMatchTie tie) {
        if (tie.isDecidedByCommittee()) {
            return LanguageModLoader.format("test_matches_line_committee", name(game, tie.getFirstClubId()),
                    fl.getName());
        }
        if (tie.swaps()) {
            return LanguageModLoader.format("test_matches_line_up", name(game, tie.getSecondClubId()), fl.getName(),
                    name(game, tie.getFirstClubId()), second.getName());
        }
        return LanguageModLoader.format("test_matches_line_stays", name(game, tie.getFirstClubId()), fl.getName(),
                name(game, tie.getSecondClubId()), second.getName());
    }

    Message decidedLetter(SaveGame game, League fl, League second, TestMatchSeries series) {
        StringBuilder lines = new StringBuilder();
        for (TestMatchTie tie : series.getTies()) {
            lines.append("\n").append(scores(game, tie)).append(": ").append(meaning(game, fl, second, tie));
        }
        return message(MSG_DECIDED, MessagePriority.NORMAL,
                LanguageModLoader.format("test_matches_decided_title", season(series)),
                LanguageModLoader.format("test_matches_decided_text", fl.getName(), second.getName()) + "\n" + lines);
    }

    private static Message outcomeLetter(SaveGame game, League fl, League second, TestMatchSeries series,
            TestMatchTie tie, Club own) {
        boolean won = own.getId().equals(tie.getWinnerId());
        boolean first = own.getId().equals(tie.getFirstClubId());
        String key = first ? (won ? "test_match_outcome_first_won" : "test_match_outcome_first_lost")
                : (won ? "test_match_outcome_second_won" : "test_match_outcome_second_lost");
        String text = scores(game, tie) + "\n\n" + LanguageModLoader.format(key, own.getName(), fl.getName(),
                second.getName());
        if (tie.isDecidedByCommittee()) {
            text += "\n\n" + LanguageModLoader.format("test_match_outcome_committee", MAX_REPLAYS);
        }
        Message letter = message(MSG_OUTCOME, MessagePriority.URGENT,
                LanguageModLoader.format(won ? "test_match_outcome_title_won" : "test_match_outcome_title_lost",
                        own.getName(), season(series)), text);
        return letter;
    }

    private static Message message(String type, MessagePriority priority, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}

package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestFactory;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * Nightly soak (D33, INF-01): several seeded games, each played headless through several seasons, with the invariants
 * checked at every season rollover. Not part of any tier: {@code ./mvnw -B verify -Psoak} (Jenkins "Futtoboru Soak",
 * nightly). Knobs: {@code -Dsoak.seeds=16 -Dsoak.seasons=3 -Dsoak.firstSeed=1}. One dynamic test per seed, so the
 * report names every failing seed; {@code target/soak-report.txt} lists them, the first failing seed on top.
 *
 * Invariants per season: every league fixture played once, the table adds up under the league rules, a champion and
 * runner-up, a cup winner and runner-up, finite club money, the save round trip equals the live game (fingerprint) at
 * the rollover, the next season's league edition exists with a fresh table.
 *
 * GATE-01 (D36 review) bounds, numbers {@code placeholder} (D30): solvency (at most {@link #MAX_INSOLVENT_SHARE} of the
 * clubs end a season with a negative balance) and the champion's share of the points it could have won (between
 * {@link #MIN_CHAMPION_SHARE} and {@link #MAX_CHAMPION_SHARE}; Preston's unbeaten 1888-89 was 40 of 44, 0.91).
 * {@code -Dsoak.engine=ecs} plays every match on the ECS engine (the daily verdict's ECS soak; report
 * {@code target/soak-report-ecs.txt}).
 */
@Tag("soak")
class SoakTests extends BaseTest {

    static final int DAY_BUDGET = 800; // as FullSeasonTests: about 385 days to a rollover
    static final BigDecimal MONEY_LIMIT = new BigDecimal("1e12");
    static final List<String> report = new ArrayList<>();
    /** GATE-01 placeholder (D30): the share of clubs that may end a season in debt. */
    static final double MAX_INSOLVENT_SHARE = Double.parseDouble(System.getProperty("soak.maxInsolventShare",
            String.valueOf(SeasonGuards.MAX_INSOLVENT_SHARE)));
    /** GATE-01 placeholder (D30): the champion's points over the most it could have won. */
    static final double MIN_CHAMPION_SHARE = 0.5;
    static final double MAX_CHAMPION_SHARE = 0.97;

    /** {@code -Dsoak.engine}: {@code instant} (default) or {@code ecs}. */
    static String engine() {
        return MatchEngine.ECS.equalsIgnoreCase(System.getProperty("soak.engine", "").trim()) ? MatchEngine.ECS
                : MatchEngine.INSTANT;
    }

    @TestFactory
    Stream<DynamicTest> seeds() {
        int count = Integer.getInteger("soak.seeds", 16);
        int first = Integer.getInteger("soak.firstSeed", 1);
        List<DynamicTest> tests = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long seed = first + i;
            tests.add(DynamicTest.dynamicTest("seed " + seed + " (" + engine() + ")", () -> {
                long t0 = System.currentTimeMillis();
                MatchEngines.select(engine());
                try {
                    playSeed(seed, Integer.getInteger("soak.seasons", 3));
                    note("seed " + seed + " OK " + (System.currentTimeMillis() - t0) / 1000 + " s");
                } catch (Throwable e) {
                    note("seed " + seed + " FAILED: " + e);
                    throw e;
                } finally {
                    MatchEngines.reset();
                }
            }));
        }
        return tests.stream();
    }

    static synchronized void note(String line) {
        report.add(line);
        System.out.println("SOAK " + line);
    }

    @AfterAll
    static void writeReport() throws IOException {
        DatabaseLoader.resetDatabaseLoaderInstance();
        List<String> lines = new ArrayList<>();
        String firstFail = null;
        for (String l : report) {
            if (firstFail == null && l.contains("FAILED")) {
                firstFail = l;
            }
        }
        boolean ecs = MatchEngine.ECS.equals(engine());
        String name = ecs ? "soak (ecs)" : "soak";
        lines.add(firstFail == null ? name + ": all seeds green" : name + ": FIRST FAILING " + firstFail);
        lines.addAll(report);
        Path out = Paths.get("target", ecs ? "soak-report-ecs.txt" : "soak-report.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    static void playSeed(long seed, int seasons) {
        Futtoboru app = new Futtoboru(seed);
        SaveGame game = NewGameFixture.newGameInSession(app); // prepareNewGame: fresh database + engine, the forced seed
        for (int season = 1; season <= seasons; season++) {
            playToSeasonEnd(app, game, "seed " + seed + " season " + season, season - 1);
            String where = "seed " + seed + " season " + season + " (" + game.getGameDate() + ")";
            checkSeason(where, game, season - 1);
            playToMoneyDay(app, game, season - 1);
            where = "seed " + seed + " season " + season + " (" + game.getGameDate() + ")";
            checkMoney(where, game);
            checkSolvency(where, game);
            checkSaveRoundTrip(where, game);
        }
    }

    /**
     * Plays to the season's rollover, then on until every running league of edition {@code index} has its final table
     * and the next editions exist (SOAK-GUARDS: shared with {@link SeasonGuardsSeasonTests}).
     */
    static void playToSeasonEnd(Futtoboru app, SaveGame game, String label, int index) {
        int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
        int day = 0;
        while (app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before) {
            assertTrue(++day <= DAY_BUDGET, label + " did not roll over within " + DAY_BUDGET + " days (now "
                    + game.getGameDate() + ")");
            NewGameFixture.play(app, game, 1, true);
        }
        // the next season's edition is generated after the annual meeting (G-08), some weeks after the rollover
        // POST-01: one league can finish (and roll over) days before another whose last match was rearranged
        // past its closing (FIX-RED: seed 100619, the Alliance on 19 Apr, the League on 21 Apr): wait for all
        for (int extra = 0; extra < 200 && !(nextEditionsExist(game, index) && leaguesFinished(game, index)); extra++) {
            NewGameFixture.play(app, game, 1, true);
        }
    }

    /**
     * FIX-SOAK3: money is judged on a fixed day of the season, the last Sunday before the world's rollover day
     * (1 May): the end of April's last gate week, before Monday's wages, as every check before START-89 fell.
     * From 1889-90 the League closes on 22 Mar, and a check in its closing week missed April's gates (seed
     * 100809: 18 of 35 in debt on 30 Mar 1890); on a weekday the clubs near nothing dip under it by the wage
     * bill (100809, 1889: 14 on Sunday 28 Apr, 18 on Monday 29 Apr)
     */
    static void playToMoneyDay(Futtoboru app, SaveGame game, int index) {
        java.time.LocalDate moneyDay = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar
                .forSeason(finishedSeasonStartYear(game, index)).rolloverDay().minusDays(1)
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY));
        for (int extra = 0; extra < 60 && game.getGameDate().toLocalDate().isBefore(moneyDay); extra++) {
            NewGameFixture.play(app, game, 1, true);
        }
    }

    /** FIX-SOAK3: the start year of the season whose editions {@code index} just finished (the first league's) */
    static int finishedSeasonStartYear(SaveGame game, int index) {
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league != null && league.getEditions().size() > index
                    && league.getEditions().get(index).getStartDate() != null) {
                return league.getEditions().get(index).getStartDate().getYear();
            }
        }
        return game.getGameDate().getYear() - 1;
    }

    /** @return true when no running league's edition {@code index} (started, not lapsed) still lacks its final table */
    static boolean leaguesFinished(SaveGame game, int index) {
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league == null || league.isLapsed() || league.getEditions().size() <= index) {
                continue;
            }
            CompetitionEdition e = league.getEditions().get(index);
            if (e.getFinalStandings().isEmpty() && e.getStartDate() != null
                    && !e.getStartDate().isAfter(game.getGameDate())) {
                return false;
            }
        }
        return true;
    }

    static boolean nextEditionsExist(SaveGame game, int index) {
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league.getEditions().size() > index && !league.getEditions().get(index).getFinalStandings().isEmpty()
                    && league.getEditions().size() <= index + 1) {
                return false;
            }
        }
        return true;
    }

    /** @param index which edition of each league/cup just finished (0 = the first season) */
    static void checkSeason(String where, SaveGame game, int index) {
        int leagues = 0;
        for (League league : game.getMainAuthority().getLeagues()) {
            if (league.getEditions().size() <= index) {
                continue;
            }
            CompetitionEdition edition = league.getEditions().get(index);
            if (edition.getFinalStandings().isEmpty()) {
                continue;
            }
            leagues++;
            checkLeague(where + " " + league.getName(), game, league, edition);
            assertTrue(league.getEditions().size() > index + 1, where + ": the next season's edition exists");
            assertTrue(league.getEditions().get(index + 1).getFinalStandings().isEmpty(),
                    where + ": the next season starts with no final table");
        }
        if (leagues == 0) {
            StringBuilder state = new StringBuilder();
            for (League league : game.getMainAuthority().getLeagues()) {
                state.append(" | ").append(league.getName()).append(league.isLapsed() ? " (lapsed)" : "").append(':');
                for (CompetitionEdition e : league.getEditions()) {
                    state.append(' ').append(e.getStartDate()).append("..").append(e.getEndDate()).append(" final ")
                            .append(e.getFinalStandings().size());
                }
            }
            throw new AssertionError(where + ": a league finished its season" + state);
        }
        int cups = 0;
        for (Competition cup : game.getAllCups()) {
            if (cup.getEditions().size() <= index) {
                continue;
            }
            CompetitionEdition edition = cup.getEditions().get(index);
            // CHARITY-01: a charity cup opens in April and runs on past the season's end (4 rounds and a replay reach
            // into May), so it is held to a winner only once its own last day (the edition's end date) has passed
            if (SeasonGuards.stillRunningCharity(cup, edition, game.getGameDate())) {
                continue;
            }
            assertNotNull(edition.getChampionsId(), where + " " + cup.getName() + ": cup winner");
            assertNotNull(edition.getRunnersUpId(), where + " " + cup.getName() + ": cup runner-up");
            cups++;
        }
        assertTrue(cups > 0, where + ": at least one cup");
    }

    static void checkLeague(String where, SaveGame game, League league, CompetitionEdition edition) {
        List<LeagueStandingRow> table = edition.getFinalStandings();
        int n = table.size();
        CompetitionRules rules = league.getRulesOrDefault();
        assertNotNull(edition.getChampionsId(), where + ": champion");
        assertNotNull(edition.getRunnersUpId(), where + ": runner-up");
        assertEquals(table.get(0).getClubId(), edition.getChampionsId(), where + ": champion tops the table");
        int goalsFor = 0;
        int goalsAgainst = 0;
        Set<Long> clubs = new HashSet<>();
        for (int i = 0; i < n; i++) {
            LeagueStandingRow r = table.get(i);
            assertEquals(2 * (n - 1), r.getPlayed(), where + ": played, club " + r.getClubId());
            assertEquals(r.getPlayed(), r.getWon() + r.getDrawn() + r.getLost(), where + ": W+D+L = P");
            assertEquals(r.getWon() * rules.getPointsForWin() + r.getDrawn() * rules.getPointsForDraw()
                    + r.getLost() * rules.getPointsForLoss(), r.getPoints(), where + ": points from the rules");
            if (i > 0) {
                assertTrue(table.get(i - 1).getPoints() >= r.getPoints(), where + ": table sorted by points");
            }
            goalsFor += r.getGoalsFor();
            goalsAgainst += r.getGoalsAgainst();
            assertTrue(clubs.add(r.getClubId()), where + ": a club twice in the table");
        }
        assertEquals(goalsFor, goalsAgainst, where + ": goals for = goals against");
        checkChampionShare(where, table.get(0).getPoints(), 2 * (n - 1) * rules.getPointsForWin());

        // every fixture of the edition played exactly once, none left scheduled
        Map<Long, Match> played = new HashMap<>();
        for (Club c : game.getAllClubs()) {
            if (!clubs.contains(c.getId())) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && inEdition(m, edition)) {
                    played.put(m.getId(), m);
                }
            }
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && inEdition(m, edition)) {
                    throw new AssertionError(where + ": league match left unplayed: " + m.getId() + " on "
                            + m.getMatchDateTime());
                }
            }
        }
        Set<String> outside = new java.util.TreeSet<>(); // FIX-RED: rearranged matches the edition lost
        for (Club c : game.getAllClubs()) {
            if (clubs.contains(c.getId())) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && !inEdition(m, edition)
                            && m.getPostponedFrom() != null) {
                        outside.add(m.getId() + " on " + m.getMatchDateTime() + " (from " + m.getPostponedFrom() + ")");
                    }
                }
            }
        }
        assertEquals(n * (n - 1), played.size(), where + ": league matches played (edition " + edition.getStartDate()
                + ".." + edition.getEndDate() + "; rearranged outside it: " + outside + ")");
        Set<String> pairs = new HashSet<>();
        for (Match m : played.values()) {
            assertTrue(Boolean.TRUE.equals(m.getIsPlayed()), where + ": match " + m.getId() + " played");
            assertTrue(pairs.add(m.getHomeClubId() + "v" + m.getAwayClubId()), where + ": pairing played twice");
        }
    }

    static boolean inEdition(Match m, CompetitionEdition edition) {
        return m.getMatchDateTime() != null && edition.getStartDate() != null
                && !m.getMatchDateTime().toLocalDate().isBefore(edition.getStartDate().toLocalDate())
                && (edition.getEndDate() == null
                        || !m.getMatchDateTime().toLocalDate().isAfter(edition.getEndDate().toLocalDate()));
    }

    static void checkMoney(String where, SaveGame game) {
        for (Club c : game.getAllClubs()) {
            BigDecimal b = c.getClubBalance();
            assertNotNull(b, where + ": balance of " + c.getName());
            assertTrue(b.abs().compareTo(MONEY_LIMIT) < 0, where + ": balance of " + c.getName() + " is " + b);
        }
    }

    /** GATE-01: the champion's points over the most it could have won stay inside the placeholder band. */
    static void checkChampionShare(String where, int championPoints, int maxPoints) {
        double share = championShare(championPoints, maxPoints);
        note(String.format(Locale.ROOT, "%s: champion %d of %d points (%.2f)", where, championPoints, maxPoints,
                share));
        assertTrue(championShareOk(share), where + ": champion's share of points " + share + " outside "
                + MIN_CHAMPION_SHARE + ".." + MAX_CHAMPION_SHARE);
    }

    static double championShare(int championPoints, int maxPoints) {
        return maxPoints <= 0 ? 0 : (double) championPoints / maxPoints;
    }

    static boolean championShareOk(double share) {
        return share >= MIN_CHAMPION_SHARE && share <= MAX_CHAMPION_SHARE;
    }

    /** GATE-01: at most {@link #MAX_INSOLVENT_SHARE} of the clubs in debt at the rollover. */
    static void checkSolvency(String where, SaveGame game) {
        int clubs = 0;
        int inDebt = 0;
        BigDecimal lowest = null;
        for (Club c : game.getAllClubs()) {
            BigDecimal b = c.getClubBalance();
            if (b == null) {
                continue;
            }
            clubs++;
            if (b.signum() < 0) {
                inDebt++;
            }
            lowest = lowest == null || b.compareTo(lowest) < 0 ? b : lowest;
        }
        note(where + ": " + inDebt + " of " + clubs + " clubs in debt, lowest balance " + lowest);
        assertTrue(insolventShareOk(inDebt, clubs), where + ": " + inDebt + " of " + clubs + " clubs in debt (at most "
                + MAX_INSOLVENT_SHARE + ")");
    }

    static boolean insolventShareOk(int inDebt, int clubs) {
        return inDebt <= SeasonGuards.debtBound(clubs, MAX_INSOLVENT_SHARE); // SOAK-GUARDS: one rule
    }

    static void checkSaveRoundTrip(String where, SaveGame game) {
        String text = SaveCodec.encode(game, "soak", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        // FIX-CLUBREF: the decode bound the database to the copy; the live game plays on, so it gets the lookups back
        SaveCodec.rebind(game);
        assertTrue(back.isLoaded(), where + ": the save loads: " + back);
        assertEquals(GameFingerprint.of(game).toString(), GameFingerprint.of(back.getGame()).toString(),
                where + ": save/load equality");
    }
}

package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ECS-SOAK2: the four seasons of 1.0 (1888-89 to 1891-92) headless with every match (AI clubs' too) on the ECS engine,
 * each seed played twice for determinism. At each season rollover it notes, per season: the save's size (pruned, as the
 * player's save writes it) and the event logs' share of it, Football League goals per game, H/D/A, its biggest win,
 * injuries per match (every match), fixtures left unplayed or played without a stored result, and logged errors; and
 * the drift season over season against season 1 and the E-20 bands of {@link EcsSeasonE19SoakTests} (advisory).
 *
 * <p>It fails only on an exception, an unplayed or unstored fixture, a seed that plays differently twice, a save that
 * does not load back equal, or a save of {@link #CEILING_BYTES} or more. Bands, errors and timing are information.
 *
 * <p>One {@code ECS4-SOAK} line per season and seed, in {@code target/soak-report-ecs4.txt} under a first line
 * {@code soak (ecs 4 seasons): all seeds green} or {@code soak (ecs 4 seasons): FIRST FAILING ...}. Tag {@code soak}
 * and {@code -Decs4.soak=true}: a plain {@code -Psoak} run does not start it; Jenkins runs it in the nightly (cron)
 * verdict only, stage "Soak ECS 4 seasons". A cut-down local check:
 * {@code -Dtest=EcsFourSeasonSoakTests -Decs4.soak=true -Decs4.days=190} (one season cut at day 190; the League starts
 * on day 160), or the season loop on the instant engine: {@code -Decs4.engine=instant -Decs4.seasons=2}.
 *
 * <pre>
 * -Decs4.seeds=1888[,7]  -Decs4.seasons=4  -Decs4.days=0 (no cap) | N (stop after N game days in all)  -Decs4.engine=ecs|instant
 * </pre>
 */
@Tag("soak")
@Tag("slow")
@EnabledIfSystemProperty(named = "ecs4.soak", matches = "true")
class EcsFourSeasonSoakTests extends BaseTest {

    static final int DAY_BUDGET = 800; // as SoakTests: about 385 days to a rollover
    /** {@code placeholder} (D30), as SaveSizeProbeTests: the most a save may weigh, JSON bytes. */
    static final long CEILING_BYTES = 30L * 1024 * 1024;
    static final Path REPORT = Paths.get("target", "soak-report-ecs4.txt");
    static final String NAME = "soak (ecs 4 seasons)";
    static final LocalDateTime SAVED_AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void fourSeasonsOnTheEcsEngine() throws IOException {
        int seasons = Integer.getInteger("ecs4.seasons", 4);
        int dayLimit = Integer.getInteger("ecs4.days", 0);
        String engine = MatchEngine.INSTANT.equalsIgnoreCase(System.getProperty("ecs4.engine", "").trim())
                ? MatchEngine.INSTANT : MatchEngine.ECS;
        List<String> lines = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (String s : System.getProperty("ecs4.seeds", String.valueOf(FullSeasonTests.SEED)).split(",")) {
            long seed = Long.parseLong(s.trim());
            List<Season> first = play(seed, seasons, dayLimit, engine);
            List<Season> second = play(seed, seasons, dayLimit, engine);
            compare(first, second);
            for (Season season : first) {
                String line = season.line(seed, engine, first.get(0));
                lines.add(line);
                System.out.println(line);
                for (String f : season.failures()) {
                    failures.add("seed " + seed + " season " + season.label() + ": " + f);
                }
            }
        }
        Files.createDirectories(REPORT.getParent());
        Files.write(REPORT, report(lines, failures), StandardCharsets.UTF_8);
        assertTrue(failures.isEmpty(), String.join(FullSeasonTests.NL, failures));
    }

    /** The report: the pass word (or the first failure) on top, then the season lines. */
    static List<String> report(List<String> lines, List<String> failures) {
        List<String> out = new ArrayList<>();
        out.add(failures.isEmpty() ? NAME + ": all seeds green" : NAME + ": FIRST FAILING " + failures.get(0));
        out.addAll(lines);
        return out;
    }

    /** Determinism: each season of the second run gave the same results as the first's (a missing one differs). */
    static void compare(List<Season> first, List<Season> second) {
        for (int i = 0; i < first.size(); i++) {
            Season a = first.get(i);
            Season b = i < second.size() ? second.get(i) : null;
            a.deterministic = b != null && a.exception == null && b.exception == null
                    && a.fingerprint.equals(b.fingerprint) && a.saveBytes == b.saveBytes;
        }
    }

    /** One seeded game through {@code seasons} rollovers (or until {@code dayLimit} game days in all). */
    static List<Season> play(long seed, int seasons, int dayLimit, String engine) {
        List<Season> out = new ArrayList<>();
        List<String> errors = Collections.synchronizedList(new ArrayList<>());
        Log.ErrorListener recorder = (category, tag, message, error) -> errors.add(category
                + (tag != null ? "/" + tag : "") + ": " + message + (error != null ? " -> " + error : ""));
        Log.addErrorListener(recorder);
        MatchEngines.select(engine);
        try {
            Futtoboru app = new Futtoboru(seed);
            SaveGame game = NewGameFixture.newGameInSession(app);
            if (MatchEngine.ECS.equals(engine)) {
                game.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.ECS);
            }
            Set<Long> seen = new HashSet<>();
            int totalDays = 0;
            for (int n = 1; n <= seasons; n++) {
                Season season = new Season(n);
                out.add(season);
                int errorsBefore = errors.size();
                long t0 = System.nanoTime();
                try {
                    int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
                    while (app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before) {
                        if (dayLimit > 0 && totalDays >= dayLimit) {
                            season.cutShort = true;
                            break;
                        }
                        assertTrue(++season.days <= DAY_BUDGET, "no rollover within " + DAY_BUDGET + " days (now "
                                + game.getGameDate() + ")");
                        NewGameFixture.play(app, game, 1, true);
                        totalDays++;
                    }
                    season.read(game, seen);
                    season.checkSave(game);
                } catch (AssertionError | RuntimeException e) {
                    season.exception = e.toString();
                }
                season.wallMs = (System.nanoTime() - t0) / 1_000_000;
                synchronized (errors) {
                    season.errors = errors.size() - errorsBefore;
                    season.firstError = season.errors > 0 ? errors.get(errorsBefore) : null;
                }
                if (season.exception != null || season.cutShort) {
                    break;
                }
            }
        } catch (AssertionError | RuntimeException e) { // the new game itself
            Season season = out.isEmpty() ? new Season(1) : out.get(out.size() - 1);
            if (out.isEmpty()) {
                out.add(season);
            }
            season.exception = e.toString();
        } finally {
            Log.removeErrorListener(recorder);
            MatchEngines.reset();
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
        return out;
    }

    /** ECS-SAVE: the {@code eventLog} strings of a save (JSON text), summed: {count, bytes}. */
    static long[] eventLogs(String json) {
        long[] sums = new long[2];
        sumEventLogs(new JsonReader().parse(json), sums);
        return sums;
    }

    private static void sumEventLogs(JsonValue v, long[] sums) {
        for (JsonValue c = v.child; c != null; c = c.next) {
            if (c.isString() && "eventLog".equals(c.name)) {
                sums[0]++;
                sums[1] += c.asString().length();
            } else if (c.child != null) {
                sumEventLogs(c, sums);
            }
        }
    }

    /** What one season measured. */
    static final class Season {
        final int number;
        int days;
        boolean cutShort;
        long wallMs;
        int matches;
        int league;
        /** League matches of the Football League (all League matches when {@link #footballLeagueId} is null). */
        int fl;
        Long footballLeagueId;
        int cup;
        int friendly;
        int leagueGoals;
        int home;
        int draw;
        int away;
        int biggest;
        String biggestScore = "-";
        int injuries;
        int unplayed;
        int unstored;
        int errors;
        String firstError;
        long saveBytes;
        long eventLogCount;
        long eventLogBytes;
        boolean saveLoaded;
        String saveProblem;
        boolean deterministic;
        String exception;
        String fingerprint = "";

        Season(int number) {
            this.number = number;
        }

        /** 1888-89 for season 1, 1889-90 for season 2, and so on. */
        String label() {
            int start = 1887 + number;
            return start + "-" + String.format(Locale.ROOT, "%02d", (start + 1) % 100);
        }

        /** The matches first seen played this season (ids not in {@code seen}), and the fixtures left behind. */
        void read(SaveGame game, Set<Long> seen) {
            LocalDate today = game.getGameDate().toLocalDate();
            footballLeagueId = Leagues.competitionIdOf(game, Leagues.topOf(game, Leagues.ENGLAND_FL));
            Map<Long, Match> fresh = new TreeMap<>();
            Set<Long> left = new HashSet<>();
            for (Club c : game.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.getId() != null && !seen.contains(m.getId())) {
                        fresh.putIfAbsent(m.getId(), m);
                    }
                }
                for (Match m : c.getScheduledMatches()) {
                    if (m.getMatchDateTime() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                            && m.getMatchDateTime().toLocalDate().isBefore(today)) {
                        left.add(m.getId());
                    }
                }
            }
            seen.addAll(fresh.keySet());
            unplayed = left.size();
            StringBuilder fp = new StringBuilder();
            for (Match m : fresh.values()) {
                add(m, fp);
            }
            fingerprint = fp.toString();
        }

        void add(Match m, StringBuilder fp) {
            matches++;
            injuries += m.getHomeInjuries().size() + m.getAwayInjuries().size();
            // goals default to 0 on a new match: a played one without its result never went through MatchSimulator.apply
            if (m.getHomeGoals() == null || m.getAwayGoals() == null || !Boolean.TRUE.equals(m.getIsPlayed())) {
                unstored++;
                return;
            }
            int h = m.getHomeGoals();
            int a = m.getAwayGoals();
            fp.append(m.getId()).append(' ').append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId())
                    .append('v').append(m.getAwayClubId()).append(' ').append(h).append('-').append(a).append(';');
            Integer type = m.getMatchType();
            if (type != null && type == Match.LEAGUE_MATCH) {
                league++;
                if (footballLeagueId != null && !footballLeagueId.equals(m.getCompetitionId())) {
                    return; // another league (from 1889-90): the E-20 bands are the Football League's
                }
                fl++;
                leagueGoals += h + a;
                home += h > a ? 1 : 0;
                draw += h == a ? 1 : 0;
                away += h < a ? 1 : 0;
                if (Math.abs(h - a) > biggest) {
                    biggest = Math.abs(h - a);
                    biggestScore = h + "-" + a;
                }
            } else if (type != null && type == Match.CUP_MATCH) {
                cup++;
            } else {
                friendly++;
            }
        }

        /** The save as the player's save writes it (pruned): its size, its event logs, and a load back equal. */
        void checkSave(SaveGame game) {
            String text = SaveCodec.encode(game, "soak", SAVED_AT);
            saveBytes = text.getBytes(StandardCharsets.UTF_8).length;
            long[] logs = eventLogs(text);
            eventLogCount = logs[0];
            eventLogBytes = logs[1];
            LoadResult back = SaveCodec.decode(text);
            SaveCodec.rebind(game); // FIX-CLUBREF: the live game plays on, so it gets the database lookups back
            if (!back.isLoaded()) {
                saveProblem = "does not load: " + back;
            } else if (!GameFingerprint.of(game).toString().equals(GameFingerprint.of(back.getGame()).toString())) {
                saveProblem = "loads back different (fingerprint)";
            } else {
                saveLoaded = true;
            }
        }

        double pct(int n) {
            return fl == 0 ? 0 : 100.0 * n / fl;
        }

        double goalsPerGame() {
            return fl == 0 ? 0 : leagueGoals / (double) fl;
        }

        double injuriesPerMatch() {
            return matches == 0 ? 0 : injuries / (double) matches;
        }

        double eventLogPct() {
            return saveBytes == 0 ? 0 : 100.0 * eventLogBytes / saveBytes;
        }

        boolean goalsInBand() {
            return Math.abs(goalsPerGame() - EcsSeasonE19SoakTests.GOALS) <= EcsSeasonE19SoakTests.GOALS_BAND;
        }

        boolean hdaInBand() {
            return Math.abs(pct(home) - EcsSeasonE19SoakTests.HOME) <= EcsSeasonE19SoakTests.HOME_BAND
                    && Math.abs(pct(draw) - EcsSeasonE19SoakTests.DRAW) <= EcsSeasonE19SoakTests.DRAW_BAND;
        }

        /** What fails the soak (bands, errors and timing never do). */
        List<String> failures() {
            List<String> out = new ArrayList<>();
            if (exception != null) {
                out.add("exception: " + exception);
            }
            if (unplayed > 0) {
                out.add(unplayed + " fixtures dated before today left unplayed");
            }
            if (unstored > 0) {
                out.add(unstored + " played matches without a stored result");
            }
            if (exception == null && matches == 0) {
                out.add("no match played");
            }
            if (!deterministic) {
                out.add("the same seed twice gave different results or save");
            }
            if (exception == null && !saveLoaded) {
                out.add("save " + (saveProblem != null ? saveProblem : "not checked"));
            }
            if (saveBytes >= CEILING_BYTES) {
                out.add("save " + mb(saveBytes) + " MB, ceiling " + mb(CEILING_BYTES) + " MB");
            }
            return out;
        }

        /** The season's report line; the drift columns read against {@code first} (season 1 of the same seed). */
        String line(long seed, String engine, Season first) {
            return String.format(Locale.ROOT,
                    "ECS4-SOAK seed=%d season=%d label=%s engine=%s mode=%s days=%d wall_s=%.1f matches=%d"
                            + " league=%d fl=%d cup=%d friendly=%d save_mb=%s save_ceiling_mb=%s event_logs=%d"
                            + " event_log_mb=%s"
                            + " event_log_pct=%.1f goals=%.2f goals_d1=%+.2f goals_band=%s hda=%.1f/%.1f/%.1f"
                            + " home_d1=%+.1f draw_d1=%+.1f hda_ref=59/17/24 hda_band=%s biggest=%d biggest_score=%s"
                            + " injuries_per_match=%.3f injuries_d1=%+.3f unplayed=%d unstored=%d errors=%d"
                            + " exception=%s deterministic=%s save=%s result=%s",
                    seed, number, label(), engine, cutShort ? "cut" + days : "full", days, wallMs / 1000.0, matches,
                    league, fl, cup, friendly, mb(saveBytes), mb(CEILING_BYTES), eventLogCount, mb(eventLogBytes),
                    eventLogPct(), goalsPerGame(), goalsPerGame() - first.goalsPerGame(),
                    goalsInBand() ? "IN" : "OUT", pct(home), pct(draw), pct(away), pct(home) - first.pct(first.home),
                    pct(draw) - first.pct(first.draw), hdaInBand() ? "IN" : "OUT", biggest, biggestScore,
                    injuriesPerMatch(), injuriesPerMatch() - first.injuriesPerMatch(), unplayed, unstored, errors,
                    exception == null ? "none" : exceptionName(), deterministic ? "yes" : "no",
                    saveLoaded ? "loaded" : "failed", failures().isEmpty() ? "PASS" : "FAIL");
        }

        /** The exception's simple class name ({@code exception} holds its whole toString). */
        String exceptionName() {
            String head = exception.split(":", 2)[0].trim();
            return head.substring(head.lastIndexOf('.') + 1);
        }

        static String mb(long bytes) {
            return String.format(Locale.ROOT, "%.2f", bytes / (1024.0 * 1024.0));
        }
    }
}

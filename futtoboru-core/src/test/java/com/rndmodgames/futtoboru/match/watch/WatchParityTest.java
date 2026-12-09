package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.IntBuffer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.simulation.WatchedMatch;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTalk;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.view.ViewWeather;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TAC66-02 (CAL-WATCH, TACTICS_MODERN section 5.1): a watched ECS match records exactly what the same fixture records
 * unwatched. Each seeded fixture is saved once and loaded twice (the Load path, {@code startLoadedGame}), so both runs
 * start from the same bytes:
 * <ul>
 * <li>unwatched: the match day's day loop ({@code playMatchAndContinue}: the player's match computed in
 * {@code matches.compute}, then the day), or the Match Result button and the day for a fixture with an order;</li>
 * <li>watched: {@code startWatch}, the real {@link MatchWatchView} rendered headless on a no-op GL at varied frame
 * steps, with pauses, speed changes, the half-time card, overlays, skips and the manager's orders, then
 * {@code finishWatch} as the game screen's end does and Continue for the day.</li>
 * </ul>
 * Asserted: the full match record (every field of the {@link Match}: score, scorers and minutes, event log, orders,
 * tick profile, stats, injuries, substitutions, sheets...), the whole saved game afterwards (ledger, tables, money,
 * letters: the save's own text) and the ECS world's state hash, sampled after every frame of the watched run against
 * the rebuilt match ticked headless ({@code MatchSimulator.replay}: the same fixture, its recorded orders queued). The
 * draw guard is on in the watched run, so a view pass that writes the world fails at once. A fixture with a manager's
 * order compares its record against that headless rebuild (the day loop has no orders to give).
 */
@Tag("slow")
class WatchParityTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final LocalDateTime STAMP = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static boolean loadedVisUi;

    /** What the watcher does: frame steps, controls by match minute, and the manager's orders. */
    private record Script(float[] deltas, double speed, MatchEventLevel level, int skipAtMinute,
            int instructionAtMinute, int subAtMinute, TeamTalk talk, boolean dayLoop) {
    }

    private record Fixture(String name, String text, Long matchId, Script script) {
    }

    @BeforeAll
    static void gl() {
        GL20 gl = noOpGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        if (!UiTheme.isLoaded()) {
            UiTheme.loadDefault();
        }
    }

    @AfterAll
    static void finish() {
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        BaseTest.clearLeftoverGl();
    }

    @Test
    void aWatchedMatchRecordsWhatTheUnwatchedOneRecords() {
        List<String> report = new ArrayList<>();
        List<String> failures = new ArrayList<>();

        // 1888-89: Preston's first League match, the whole match watched at 1x-4x with lag spikes and pauses
        Futtoboru app88 = career("1888-89", "preston-north-end", List.of("england"), LocalDateTime.of(1850, 7, 14, 0, 0));
        advanceToFixtures(app88);
        Fixture league88 = fixture(app88, "1888 League", m -> isLeague(m),
                new Script(new float[] { 1f / 30, 1f / 60, 0.25f, 1f / 144, 0.1f }, 4, MatchEventLevel.FULL, -1, -1,
                        -1, null, true));
        run(app88, league88, report, failures);

        Futtoboru app65 = career("1965-66", "liverpool", List.of("england", "scotland"),
                LocalDateTime.of(1925, 7, 14, 0, 0));
        String base65 = SaveCodec.encode(app65.getCurrentGame(), "parity", STAMP);
        // 1965-66 First Division, key incidents (the world runs ahead between clips), skipped from the 70th minute
        run(app65, fixture(app65, base65, "1965 Div 1", m -> isLeague(m), new Script(
                new float[] { 1f / 30, 0.05f, 1f / 60 }, 2, MatchEventLevel.KEY, 70, -1, -1, null, true)), report,
                failures);
        // a murky day (fog over the ground), full feed, skipped at once after the first half
        run(app65, fixture(app65, base65, "1965 fog", m -> isLeague(m) && foggy(app65, m), new Script(
                new float[] { 1f / 30, 1f / 15 }, 4, MatchEventLevel.EXTENDED, 46, -1, -1, null, true)), report,
                failures);
        // an FA Cup tie (recorded at the whistle, the tie's resolver: replay or extra time)
        run(app65, cupFixture(app65, base65), report, failures);
        // the manager's substitution at the hour and a team talk at the break
        run(app65, fixture(app65, base65, "1965 substitute", m -> isLeague(m), new Script(
                new float[] { 1f / 30, 1f / 60 }, 4, MatchEventLevel.KEY, -1, -1, 60, TeamTalk.ROUSE, false)), report,
                failures);
        // an in-match instruction in the first half
        run(app65, fixture(app65, base65, "1965 order", m -> isLeague(m), new Script(
                new float[] { 1f / 30, 0.2f }, 4, MatchEventLevel.KEY, 80, 25, -1, null, false)), report, failures);

        // TAC66-02b: the club's third League match, its opponent's earlier fixtures passed by and played the same day:
        // the day loop, Match Result and the watched match all record the same game
        Fixture passedBy = passedByFixture(app65, base65, "1965 passed-by", true);
        run(app65, passedBy, report, failures);
        run(app65, passedByFixture(app65, base65, "1965 passed-by MR", false), report, failures);

        report.forEach(System.out::println);
        assertTrue(failures.isEmpty(), String.join(System.lineSeparator(), failures));
    }

    // ---- fixtures ----------------------------------------------------------------------------------------------------

    private static Futtoboru career(String seasonId, String clubId, List<String> countries, LocalDateTime birth) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        Country home = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Parity");
        owner.setLastname("Manager");
        owner.setBirthDate(birth);
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        for (String c : countries) {
            selected.add(db.getCountryByDataId(c));
        }
        // the summer days run on the instant result (fast); the fixture is the ECS engine's (the game's default)
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(SEED));
        assertNotNull(game.getCurrentClub(), clubId);
        return app;
    }

    /** Continue day by day (letters read) until the club's League fixtures are made. */
    private static void advanceToFixtures(Futtoboru app) {
        SaveGame game = app.getCurrentGame();
        for (int day = 0; day < 400 && game.getCurrentClub().getScheduledMatches().stream()
                .noneMatch(WatchParityTest::isLeague); day++) {
            readLetters(game);
            app.getGameEngine().continueGame();
        }
        assertTrue(game.getCurrentClub().getScheduledMatches().stream().anyMatch(WatchParityTest::isLeague),
                "League fixtures by " + game.getGameDate());
    }

    private static void readLetters(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                m.setIsRead(true);
                m.setIsMandatory(false);
            }
        }
    }

    private static boolean isLeague(Match m) {
        return m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && !Boolean.TRUE.equals(m.getIsPlayed())
                && m.getHomeClubId() != null && m.getAwayClubId() != null;
    }

    /** the day's fog over the home ground, as the viewer draws it and the engine's sight reads it */
    private static boolean foggy(Futtoboru app, Match m) {
        Club home = app.getCurrentGame().getClubById(m.getHomeClubId());
        MatchWeather w = MatchWeather.of(Futtoboru.randomOf(app), m.getMatchDateTime().toLocalDate(),
                MatchWeather.groundOf(home));
        return ViewWeather.fog(w.wetness(), w.surface()) > 0;
    }

    private static Fixture fixture(Futtoboru app, String name, Predicate<Match> pick, Script script) {
        return fixture(app, SaveCodec.encode(app.getCurrentGame(), "parity", STAMP), name, pick, script);
    }

    /**
     * The fixture's save: the base loaded, the first club match {@code pick} takes made the next playable one (the club's
     * earlier fixtures leave its list) and the date set to its day, ECS world.
     */
    private static Fixture fixture(Futtoboru app, String base, String name, Predicate<Match> pick, Script script) {
        SaveGame game = load(app, base);
        Match target = prepareTarget(game, pick);
        assertNotNull(target, name + ": no fixture");
        return new Fixture(name, SaveCodec.encode(game, "parity", STAMP), target.getId(), script);
    }

    private static Match prepareTarget(SaveGame game, Predicate<Match> pick) {
        Club club = game.getCurrentClub();
        List<Match> list = new ArrayList<>(club.getScheduledMatches());
        list.sort(Comparator.comparing(Match::getMatchDateTime));
        Match target = list.stream().filter(pick).findFirst().orElse(null);
        if (target == null) {
            return null;
        }
        // the club's earlier fixtures leave every list (so the target is its next playable match)
        List<Match> earlier = new ArrayList<>(club.getScheduledMatches().stream().filter(m -> m != target
                && !Boolean.TRUE.equals(m.getIsPlayed()) && !m.getMatchDateTime().isAfter(target.getMatchDateTime()))
                .toList());
        // TAC66-02b: the opponent's fixtures the date jump passes by stay (played on the day beside the target, every
        // path in one order); only fixtures of neither club leave, for speed (they never touch the target's men)
        Long home = target.getHomeClubId();
        Long away = target.getAwayClubId();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m != target && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                        && m.getMatchDateTime().toLocalDate().isBefore(target.getMatchDateTime().toLocalDate())
                        && !home.equals(m.getHomeClubId()) && !home.equals(m.getAwayClubId())
                        && !away.equals(m.getHomeClubId()) && !away.equals(m.getAwayClubId())) {
                    earlier.add(m);
                }
            }
        }
        for (Club c : game.getAllClubs()) {
            c.getScheduledMatches().removeIf(m -> earlier.stream().anyMatch(e -> e == m
                    || (e.getId() != null && e.getId().equals(m.getId()))));
        }
        game.setGameDate(target.getMatchDateTime().toLocalDate().atTime(10, 0));
        // TAC66-02b: letters due on the days the jump passed by leave too; one left due would stop the day loop from
        // sharing the player's match with the day (canShareDay), so the shared path would never be tested
        if (game.getScheduledMessages() != null) {
            game.getScheduledMessages().removeIf(m -> m != null && m.getScheduledDate() != null
                    && m.getScheduledDate().toLocalDate().isBefore(target.getMatchDateTime().toLocalDate()));
        }
        game.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.ECS);
        readLetters(game);
        return target;
    }

    /** TAC66-02b: the club's third League fixture; its opponent must have a fixture passed by to play that day. */
    private static Fixture passedByFixture(Futtoboru app, String base, String name, boolean dayLoop) {
        int[] seen = { 0 };
        Fixture f = fixture(app, base, name, m -> isLeague(m) && ++seen[0] == 3, new Script(
                new float[] { 1f / 30, 0.1f }, 4, MatchEventLevel.KEY, 60, -1, -1, null, dayLoop));
        SaveGame game = load(app, f.text);
        Match target = matchOf(game, f.matchId);
        Long mine = game.getCurrentClub().getId();
        Long other = mine.equals(target.getHomeClubId()) ? target.getAwayClubId() : target.getHomeClubId();
        boolean passed = game.getClubById(other).getScheduledMatches().stream().anyMatch(m -> m != target
                && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getHomeClubId() != null && m.getAwayClubId() != null
                && (other.equals(m.getHomeClubId()) || other.equals(m.getAwayClubId()))
                && m.getMatchDateTime().toLocalDate().isBefore(target.getMatchDateTime().toLocalDate()));
        assertTrue(passed, name + ": the opponent has a fixture passed by on the day");
        return f;
    }

    /** The club's first League fixture made an FA Cup tie of the season (round 3, a tie of its own). */
    private static Fixture cupFixture(Futtoboru app, String base) {
        SaveGame game = load(app, base);
        Match target = prepareTarget(game, WatchParityTest::isLeague);
        assertNotNull(target);
        Competition fa = game.getAllCups().stream().filter(c -> "fa-cup".equals(c.getDataId())).findFirst()
                .orElseThrow(() -> new AssertionError("no FA Cup"));
        CompetitionEdition edition = fa.getEditions().stream()
                .filter(e -> e.getStartDate() == null || !e.getStartDate().isAfter(target.getMatchDateTime()))
                .reduce((a, b) -> b).orElse(fa.getEditions().get(fa.getEditions().size() - 1));
        target.setMatchType(Match.CUP_MATCH);
        target.setCompetitionId(fa.getId());
        target.setCompetitionEditionId(edition.getId());
        target.setRound(3);
        target.setBracketPath("R3M1");
        target.setBracketPosition(1);
        return new Fixture("1965 FA Cup tie", SaveCodec.encode(game, "parity", STAMP), target.getId(), new Script(
                new float[] { 1f / 30, 1f / 45 }, 4, MatchEventLevel.KEY, 85, -1, -1, null, true));
    }

    private static SaveGame load(Futtoboru app, String text) {
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        app.startLoadedGame(r.getGame());
        return r.getGame();
    }

    // ---- the two paths ------------------------------------------------------------------------------------------------

    private void run(Futtoboru app, Fixture f, List<String> report, List<String> failures) {
        String only = System.getProperty("tac66.only");
        if (only != null && !f.name.contains(only)) {
            return;
        }
        long t0 = System.nanoTime();
        // unwatched: the day loop
        SaveGame a = load(app, f.text);
        Match ma = matchOf(a, f.matchId);
        assertEquals(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, app.getGameEngine().getNextGameAction(), f.name);
        if (f.script.dayLoop) {
            app.getGameEngine().playMatchAndContinue();
        } else {
            app.getGameEngine().getMatchResult();
            readLetters(a);
            app.getGameEngine().continueGame();
        }
        assertTrue(Boolean.TRUE.equals(ma.getIsPlayed()), f.name + ": unwatched match played");
        String recordA = record(ma);
        String saveA = SaveCodec.encode(a, "parity", STAMP);
        long t1 = System.nanoTime();

        // watched: the match screen
        SaveGame b = load(app, f.text);
        assertEquals(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, app.getGameEngine().getNextGameAction(), f.name);
        Watched w = watch(app, f);
        Match mb = matchOf(b, f.matchId);
        assertTrue(Boolean.TRUE.equals(mb.getIsPlayed()), f.name + ": watched match recorded");
        String recordB = record(mb);
        // the rebuilt match ticked headless, its recorded orders queued: the world tick for tick, and its outcome
        String hashes = replayHashes(app, mb, w, f.name, failures);
        readLetters(b);
        app.getGameEngine().continueGame();
        String saveB = SaveCodec.encode(b, "parity", STAMP);
        long t2 = System.nanoTime();

        boolean ordered = f.script.instructionAtMinute >= 0 || f.script.subAtMinute >= 0 || f.script.talk != null;
        if (ordered) {
            assertNotNull(mb.getOrders(), f.name + ": the manager's orders are on the record");
        } else {
            if (!recordA.equals(recordB)) {
                failures.add(f.name + ": the match record differs\n" + keyDiff(recordA, recordB));
            }
            if (!saveA.equals(saveB)) {
                keep(f.name, saveA, saveB);
                failures.add(f.name + ": the saved game differs after the day\n" + bagDiff(saveA, saveB));
            }
        }
        report.add(String.format("TAC66-02 %-16s %s %d-%d (%s) frames %d, ticks sampled %d, unwatched %.1f s, watched %.1f s%s",
                f.name, mb.getMatchDateTime().toLocalDate(), mb.getHomeGoals(), mb.getAwayGoals(),
                Boolean.TRUE.equals(mb.getExtraTime()) ? "a.e.t." : "90'", w.frames, w.samples.size(), (t1 - t0) / 1e9,
                (t2 - t1) / 1e9, hashes));
    }

    /** a failing fixture's two saves in target/tac66 (unwatched / watched), for a diff tool */
    private static void keep(String name, String a, String b) {
        try {
            java.nio.file.Path dir = java.nio.file.Path.of("target", "tac66");
            java.nio.file.Files.createDirectories(dir);
            String file = name.replaceAll("[^A-Za-z0-9]+", "_");
            java.nio.file.Files.writeString(dir.resolve(file + "_unwatched.json"), a);
            java.nio.file.Files.writeString(dir.resolve(file + "_watched.json"), b);
        } catch (java.io.IOException e) {
            System.out.println("TAC66-02 could not keep the saves: " + e);
        }
    }

    private static Match matchOf(SaveGame game, Long id) {
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (id.equals(m.getId())) {
                    return m;
                }
            }
            if (c.getPlayedMatches() != null) {
                for (Match m : c.getPlayedMatches()) {
                    if (id.equals(m.getId())) {
                        return m;
                    }
                }
            }
        }
        throw new AssertionError("match " + id + " not found");
    }

    private static final class Watched {
        int frames;
        /** world tick -> state hash after each frame */
        final Map<Long, Long> samples = new TreeMap<>();
    }

    /** The match screen as the game screen runs it (MainGameScreen.startWatch / endWatch), headless. */
    private static Watched watch(Futtoboru app, Fixture f) {
        FuttoboruGameEngine engine = app.getGameEngine();
        FuttoboruGameEngine.WatchSession session = engine.startWatch();
        assertNotNull(session, f.name + ": the match can be watched");
        EcsMatchEngine.Live live = session.watched().live();
        live.world().setDrawGuard(true); // a draw pass that changes the simulation throws
        MatchWatchView view = new MatchWatchView(app, session, () -> {
        });
        view.resize(1280, 720);
        Script s = f.script;
        view.setFeedLevel(s.level);
        Watched w = new Watched();
        boolean instructed = false;
        boolean subbed = false;
        boolean skipped = false;
        boolean talked = false;
        int pausedFor = 0;
        int frame = 0;
        for (; frame < 400_000 && !view.finished(); frame++) {
            float delta = s.deltas[frame % s.deltas.length];
            int minute = live.events().minuteOf(live.world().tickCount());
            if (frame == 2) {
                view.skipIntro();
            }
            if (frame == 40) {
                view.setSpeed(1);
            } else if (frame == 400) {
                view.setSpeed(s.speed);
            }
            if (frame % 997 == 500) { // a pause now and then, the clock held for a while
                view.setPaused(true);
                pausedFor = 25;
            } else if (pausedFor > 0 && --pausedFor == 0) {
                view.setPaused(false);
            }
            if (frame == 1200) { // the overlays open and close; the orders pop-out pauses and gives the pause back
                view.toggleSheets();
            } else if (frame == 1210) {
                view.toggleSheets();
                view.openOrders();
            } else if (frame == 1220) {
                view.closeOrders();
            }
            if (!instructed && s.instructionAtMinute >= 0 && minute >= s.instructionAtMinute) {
                instructed = true;
                assertTrue(OrderMenu.open(MatchCommand.Kind.INSTRUCTION, false, false));
                view.order(MatchCommand.Kind.INSTRUCTION, TeamInstruction.values().length - 1);
            }
            if (!subbed && s.subAtMinute >= 0 && minute >= s.subAtMinute) {
                subbed = true;
                view.substitute(9, 0);
            }
            if (view.halfTimeActive()) {
                view.skipHalfTime();
            }
            if (view.statsShown()) { // the half-time card: the talk, then back to the second half
                if (!talked && s.talk != null) {
                    talked = true;
                    view.giveTalk(s.talk);
                }
                view.toggleStats();
            }
            if (!skipped && s.skipAtMinute >= 0 && minute >= s.skipAtMinute) {
                skipped = true;
                view.skip();
            }
            view.render(delta);
            w.samples.put(live.world().tickCount(), live.world().stateHash());
        }
        assertTrue(live.finished(), f.name + ": full time in " + frame + " frames");
        // the full-time scenes, then the screen's end (the game screen: dispose, then matchWatched -> finishWatch)
        for (int i = 0; i < 2000 && view.active(); i++) {
            view.skipOutro();
            view.skipShootout();
            view.render(1f / 30);
            view.finish();
        }
        assertTrue(!view.active(), f.name + ": the screen ended");
        view.dispose();
        engine.finishWatch(session);
        w.frames = frame;
        return w;
    }

    /**
     * The recorded match rebuilt and ticked headless (F-07's path: the frozen sheets, its stream, its orders queued at
     * their ticks): its world hash at every tick the watched run sampled, and its outcome against the record.
     */
    private static String replayHashes(Futtoboru app, Match recorded, Watched w, String name, List<String> failures) {
        MatchSimulator.Replay replay = new MatchSimulator(app).replay(recorded);
        assertNotNull(replay, name + ": the record can be rebuilt");
        WatchedMatch twin = replay.start();
        EcsMatchEngine.Live live = twin.live();
        long firstBad = -1;
        String at = "";
        while (true) {
            long t = live.world().tickCount();
            Long watched = w.samples.get(t);
            if (watched != null && firstBad < 0 && watched != live.world().stateHash()) {
                firstBad = t;
                at = " minute " + live.events().minuteOf(t);
            }
            if (live.finished()) {
                break;
            }
            live.tick();
        }
        if (firstBad >= 0) {
            failures.add(name + ": the watched world's state hash leaves the headless one at tick " + firstBad + at);
        }
        MatchOutcome o = twin.outcome();
        String rebuilt = o.homeGoals() + "-" + o.awayGoals() + " " + o.homeScorerIds() + o.awayScorerIds() + " "
                + o.homeGoalMinutes() + o.awayGoalMinutes() + "\nevents " + o.eventLog() + "\norders " + o.orders()
                + "\nstats " + o.stats() + "\nhurt " + dumped(o.homeInjuries()) + dumped(o.awayInjuries()) + "\nsubs "
                + o.substitutions() + "\nclock " + o.tickProfile();
        boolean aet = Boolean.TRUE.equals(recorded.getExtraTime());
        String kept = (aet ? o.homeGoals() + "-" + o.awayGoals()
                : recorded.getHomeGoals() + "-" + recorded.getAwayGoals()) + " " + recorded.getHomeScorerIds()
                + recorded.getAwayScorerIds() + " " + (aet ? o.homeGoalMinutes() + "" + o.awayGoalMinutes()
                        : recorded.getHomeGoalMinutes() + "" + recorded.getAwayGoalMinutes())
                + "\nevents " + recorded.getEventLog() + "\norders " + recorded.getOrders() + "\nstats "
                + recorded.getStats() + "\nhurt " + dumped(recorded.getHomeInjuries()) + dumped(recorded.getAwayInjuries()) + "\nsubs "
                + recorded.getSubstitutions() + "\nclock " + recorded.getTickProfile();
        // the recorder writes the days a man is really out on the match (the trainer's word, S-02), on either path
        rebuilt = rebuilt.replaceAll("\\.daysOut = [^;]*;", "");
        kept = kept.replaceAll("\\.daysOut = [^;]*;", "");
        if (!rebuilt.equals(kept)) {
            failures.add(name + ": the watched record differs from the headless rebuild\n" + diff(rebuilt, kept));
        }
        return firstBad >= 0 ? ", hash differs" : ", hash equal at " + w.samples.size() + " frames";
    }

    // ---- comparison -----------------------------------------------------------------------------------------------------

    /** Every field of the match, nested objects field by field (sorted by name). */
    static String record(Match m) {
        StringBuilder sb = new StringBuilder();
        dump(m, "", sb, new IdentityHashMap<>(), 0);
        return sb.toString();
    }

    private static void dump(Object o, String path, StringBuilder sb, IdentityHashMap<Object, Boolean> seen, int depth) {
        if (o == null || o instanceof CharSequence || o instanceof Number || o instanceof Boolean || o instanceof Enum
                || o instanceof java.time.temporal.Temporal || o instanceof Character || o.getClass().isRecord()
                || depth > 4) {
            sb.append(path).append(" = ").append(o).append('\n');
            return;
        }
        if (seen.put(o, Boolean.TRUE) != null) {
            sb.append(path).append(" = (seen)\n");
            return;
        }
        if (o instanceof Collection<?> c) {
            int i = 0;
            sb.append(path).append(".size = ").append(c.size()).append('\n');
            for (Object e : c) {
                dump(e, path + "[" + i++ + "]", sb, seen, depth + 1);
            }
            return;
        }
        if (o instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new TreeMap<>();
            map.forEach((k, v) -> sorted.put(String.valueOf(k), v));
            sorted.forEach((k, v) -> dump(v, path + "{" + k + "}", sb, seen, depth + 1));
            return;
        }
        if (o.getClass().isArray()) {
            sb.append(path).append(" = ").append(java.util.Arrays.deepToString(new Object[] { o })).append('\n');
            return;
        }
        List<Field> fields = new ArrayList<>();
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field fd : k.getDeclaredFields()) {
                if (!Modifier.isStatic(fd.getModifiers())) {
                    fields.add(fd);
                }
            }
        }
        fields.sort(Comparator.comparing(Field::getName));
        for (Field fd : fields) {
            try {
                fd.setAccessible(true);
                dump(fd.get(o), path + "." + fd.getName(), sb, seen, depth + 1);
            } catch (ReflectiveOperationException | RuntimeException e) {
                sb.append(path).append('.').append(fd.getName()).append(" = ?\n");
            }
        }
    }


    private static String dumped(Object o) {
        StringBuilder sb = new StringBuilder();
        dump(o, "", sb, new IdentityHashMap<>(), 0);
        return sb.toString().replace('\n', ';');
    }

    /** The record's lines by key: each key whose value differs. */
    static String keyDiff(String a, String b) {
        Map<String, String> x = byKey(a);
        Map<String, String> y = byKey(b);
        java.util.TreeSet<String> keys = new java.util.TreeSet<>(x.keySet());
        keys.addAll(y.keySet());
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (String k : keys) {
            if (!java.util.Objects.equals(x.get(k), y.get(k)) && shown++ < 25) {
                sb.append("  ").append(k).append("\n    unwatched: ").append(cut(String.valueOf(x.get(k))))
                        .append("\n    watched:   ").append(cut(String.valueOf(y.get(k)))).append('\n');
            }
        }
        return sb.toString();
    }

    private static Map<String, String> byKey(String s) {
        Map<String, String> out = new TreeMap<>();
        for (String line : s.split("\n")) {
            int i = line.indexOf(" = ");
            out.put(i < 0 ? line : line.substring(0, i), i < 0 ? "" : line.substring(i + 3));
        }
        return out;
    }

    /** The lines one save has more of than the other (as a bag), a few of each. */
    static String bagDiff(String a, String b) {
        Map<String, Integer> count = new java.util.HashMap<>();
        for (String l : a.split("\n")) {
            count.merge(l.trim(), 1, Integer::sum);
        }
        for (String l : b.split("\n")) {
            count.merge(l.trim(), -1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        int ua = 0;
        int wb = 0;
        for (Map.Entry<String, Integer> e : new TreeMap<>(count).entrySet()) {
            if (e.getValue() > 0 && ua++ < 30) {
                sb.append("  unwatched only: ").append(cut(e.getKey())).append('\n');
            } else if (e.getValue() < 0 && wb++ < 30) {
                sb.append("  watched only:   ").append(cut(e.getKey())).append('\n');
            }
        }
        return sb.append("  (").append(ua).append(" / ").append(wb).append(" distinct lines)").toString();
    }

    /** The first lines that differ (by position), a few of them, with the line numbers. */
    static String diff(String a, String b) {
        String[] x = a.split("\n", -1);
        String[] y = b.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < Math.max(x.length, y.length) && shown < 12; i++) {
            String l = i < x.length ? x[i] : "<none>";
            String r = i < y.length ? y[i] : "<none>";
            if (!l.equals(r)) {
                sb.append("  line ").append(i + 1).append("\n    unwatched: ").append(cut(l)).append("\n    watched:   ")
                        .append(cut(r)).append('\n');
                shown++;
            }
        }
        sb.append("  (").append(x.length).append(" / ").append(y.length).append(" lines)");
        return sb.toString();
    }

    private static String cut(String s) {
        return s.length() > 400 ? s.substring(0, 400) + "..." : s;
    }

    // ---- headless GL --------------------------------------------------------------------------------------------------

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    /** a GL that does nothing but lets shaders compile and frame buffers complete (as MatchWatchCaptureTest's) */
    private static GL20 noOpGl() {
        return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                    case "glCreateShader":
                    case "glCreateProgram":
                    case "glGenTexture":
                    case "glGenBuffer":
                    case "glGenFramebuffer":
                    case "glGenRenderbuffer":
                        return 1;
                    case "glCheckFramebufferStatus":
                        return GL20.GL_FRAMEBUFFER_COMPLETE;
                    case "glGetShaderiv":
                    case "glGetProgramiv":
                        int pname = (Integer) args[1];
                        if (pname == GL20.GL_COMPILE_STATUS || pname == GL20.GL_LINK_STATUS) {
                            ((IntBuffer) args[2]).put(0, 1);
                        }
                        return null;
                    case "glGetShaderInfoLog":
                    case "glGetProgramInfoLog":
                    case "glGetString":
                        return "";
                    case "glGetIntegerv":
                        if (args[1] instanceof IntBuffer) {
                            ((IntBuffer) args[1]).put(0, 4096);
                        }
                        return null;
                    default:
                        return dflt(method.getReturnType());
                    }
                });
    }
}

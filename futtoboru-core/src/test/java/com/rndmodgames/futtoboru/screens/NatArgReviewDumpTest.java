package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.DumpStamp;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.internationals.*;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * REV-NAT66: dumps a national-side career (Argentina's manager from 1 April 1965 through the 1966 World Cup, on the instant
 * result) to target/natarg-review/*.txt for a human review, and asserts the small things a reviewer would mock: no raw
 * keys on the national screens, nobody called up who is injured or retired, no impossible dates.
 */
@ReviewDump
class NatArgReviewDumpTest {

    private static final long SEED = 1965L;
    private static final String SIDE = "argentina";
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static Futtoboru application;
    private final List<String> problems = new ArrayList<>();

    @AfterAll
    static void tearDown() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
    }

    @Test
    void dumpArgentinaThroughTheSudamericano() throws Exception {
        ScreenSweepTest.loadBundle();
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        application = new Futtoboru(SEED);
        new HeadlessApplication(application, new HeadlessApplicationConfiguration());
        BaseTest.awaitHeadlessCreate();
        GdxNativesLoader.load();
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
        }
        Futtoboru app = application;
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Path dir = Path.of("target", "natarg-review");
        Files.createDirectories(dir);
        StringBuilder log = new StringBuilder();

        // the New Career list on the opening day, and Argentina's row
        LocalDate day = NewCareerBuilder.startDay(season);
        NationalData data = NationalOffers.loaded();
        log.append("== New Career national posts on ").append(day).append('\n');
        for (NationalStart.Option o : NationalStart.options(data, day)) {
            log.append(o.country()).append(" available=").append(o.available()).append(" | ").append(o.why()).append('\n');
        }

        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        Country england = db.getCountryByDataId("argentina");
        owner.setCountry(england);
        NewCareerChoices choices = new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(england))).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .ecsEngine(false).seed(SEED);
        SaveGame game = new NewCareerBuilder(app).start(choices);
        // Argentina is held by a sourced manager on the opening day: the first finding. The post is taken the way a job offer would
        log.append("Argentina taken from New Career: ").append(NationalStart.available(data, SIDE, day)).append('\n');
        NationalJob.appoint(game, SIDE, game.getGameDate().toLocalDate(), true, app.getGameEngine().getMessageManager());
        app.getSession().navigation().reset();
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate wcEnd = LocalDate.of(1967, 2, 10);
        List<LocalDate> shots = List.of(day.plusDays(1), LocalDate.of(1965, 12, 1), LocalDate.of(1966, 6, 25),
                LocalDate.of(1966, 7, 14), LocalDate.of(1967, 1, 20), wcEnd);
        int shot = 0;
        int guard = 0;
        int seen = 0;
        Set<String> checkedSquads = new HashSet<>();
        while (game.getGameDate().toLocalDate().isBefore(wcEnd.plusDays(1)) && guard++ < 1000) {
            LocalDate today = game.getGameDate().toLocalDate();
            if (shot < shots.size() && !today.isBefore(shots.get(shot))) {
                dumpScreens(app, game, dir.resolve("day-" + shots.get(shot)), log);
                shot++;
            }
            checkSquad(game, today, checkedSquads, log);
            LocalDateTime before = game.getGameDate();
            for (int press = 0; press < 8; press++) {
                for (Message m : game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                try {
                    if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                        engine.playMatchAndContinue();
                    } else if (engine.getNextGameAction() == FuttoboruGameEngine.NATIONAL_MATCH_ACTION) {
                        engine.playNational();
                        engine.continueGame();
                    } else {
                        engine.continueGame();
                    }
                } catch (RuntimeException e) {
                    log.append("CRASH ").append(game.getGameDate()).append(' ').append(e).append('\n');
                    problems.add("crash " + e);
                    guard = 9999;
                    break;
                }
                if (game.getGameDate().isAfter(before)) {
                    break;
                }
            }
            if (!game.getGameDate().isAfter(before)) {
                problems.add("stuck on " + before);
                break;
            }
        }
        log.append("played to ").append(game.getGameDate()).append('\n');
        log.append("== record\n");
        for (NationalRecord.Entry e : NationalRecord.all(game)) {
            log.append(e.date()).append(' ').append(e.competition()).append(' ').append(e.home()).append(' ')
                    .append(e.homeGoals()).append('-').append(e.awayGoals()).append(' ').append(e.away()).append(" @ ")
                    .append(e.venue()).append(" scorers ").append(e.homeScorers()).append(e.awayScorers()).append('\n');
        }
        log.append("== World Cup\n");
        for (Tournament.Result r : Tournament.all(game)) {
            log.append(r.name(wcEnd)).append(" winner=").append(r.winner()).append(" runnerUp=").append(r.runnerUp())
                    .append(" complete=").append(r.complete()).append('\n');
            r.tables().forEach((g, rows) -> {
                log.append(" group ").append(g).append('\n');
                rows.forEach(row -> log.append("  ").append(row).append('\n'));
            });
            for (Tournament.Played p : r.matches()) {
                log.append(" ").append(p.fixture().stage()).append(' ').append(p.fixture().date()).append(' ')
                        .append(p.home()).append(' ').append(p.homeGoals()).append('-').append(p.awayGoals()).append(' ')
                        .append(p.away()).append('\n');
            }
        }
        log.append("== Play like (national rows, Argentina, 1966-06-01)\n");
        com.rndmodgames.futtoboru.engine.tactics.AiLeanings leanings = com.rndmodgames.futtoboru.engine.tactics.AiLeanings.loadDefault();
        for (var en : com.rndmodgames.futtoboru.engine.tactics.PlayLike.entries(leanings, LocalDate.of(1966, 6, 1), SIDE,
                id -> {
                    NationalData.Side s = NationalData.class.cast(data).sides().stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
                    return s == null ? null : new com.rndmodgames.futtoboru.engine.tactics.PlayLike.ClubInfo(CallUps.countryName(s.country()), s.country());
                }, true)) {
            log.append(en.clubName()).append(' ').append(en.from()).append('-').append(en.until()).append(' ').append(en.state()).append('\n');
        }
        StringBuilder inbox = new StringBuilder();
        for (Message m : game.getAllMessages()) {
            if (m != null) {
                inbox.append("[").append(m.getMessageType()).append("] ").append(m.getMessageTime()).append(" | ")
                        .append(m.getTitle()).append(" | ").append(m.getPlainTextMessage()).append("\n---\n");
            }
        }
        DumpStamp.write(dir.resolve("inbox.txt"), inbox);
        com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(game, "NatArg-" + dir.getFileName(), Path.of("target", "review-letters"));
        log.append("PROBLEMS ").append(problems).append('\n');
        DumpStamp.write(dir.resolve("_log.txt"), log);
        long worldCup = NationalRecord.all(game).stream()
                .filter(e -> "world-cup-1966".equals(e.competition()) && (SIDE.equals(e.home()) || SIDE.equals(e.away()))).count();
        assertTrue(worldCup >= 3, "Argentina played its three group games, played " + worldCup);
        assertTrue(problems.isEmpty(), problems.toString());
    }

    /** the men of Argentina called up for a match: none injured, retired, a boy or past 45 (one cheap pass over the clubs) */
    private void checkSquad(SaveGame game, LocalDate today, Set<String> done, StringBuilder log) {
        java.util.Map<String, List<Player>> byMatch = new java.util.TreeMap<>();
        java.util.Map<Player, String> clubOf = new java.util.HashMap<>();
        for (com.rndmodgames.futtoboru.data.Club c : game.getAllClubs()) {
            if (c == null || c.getPlayers() == null) {
                continue;
            }
            for (Player p : c.getPlayers()) {
                if (p != null && p.getCallUpMatch() != null && SIDE.equals(NationalSelection.nationality(p))
) {
                    byMatch.computeIfAbsent(p.getCallUpMatch(), k -> new ArrayList<>()).add(p);
                    clubOf.put(p, c.getName());
                }
            }
        }
        for (var e : byMatch.entrySet()) {
            if (!done.add(e.getKey() + "@" + today.getMonth() + (today.getDayOfMonth() / 4))) {
                continue;
            }
            Matcher dm = Pattern.compile("\\d{4}-\\d{2}-\\d{2}").matcher(e.getKey());
            LocalDate matchDay = dm.find() ? LocalDate.parse(dm.group()) : today;
            long keepers = e.getValue().stream().filter(p -> p.getPosition() != null
                    && p.getPosition().getLine() == com.rndmodgames.futtoboru.data.Position.Line.GOAL).count();
            if (keepers > 2) {
                problems.add(today + ": " + keepers + " goalkeepers in the squad for " + e.getKey());
            }
            log.append("== squad for ").append(e.getKey()).append(" seen ").append(today).append(" (").append(e.getValue().size())
                    .append(")\n");
            for (Player p : e.getValue()) {
                int age = p.getPerson().getBirthDate() == null ? -1
                        : (int) java.time.temporal.ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), today);
                boolean hurt = p.getInjury() != null && p.getInjury().getUntil() != null
                        && p.getInjury().getUntil().toLocalDate().isAfter(matchDay);
                log.append(' ').append(p.getPerson().getName()).append(' ').append(p.getPerson().getLastname()).append(" age ")
                        .append(age).append(" club ").append(clubOf.get(p)).append(hurt ? " INJURED" : "")
                        .append(p.getPerson().isRetired() ? " RETIRED" : "").append('\n');
                if (hurt) {
                    problems.add(today + ": injured man called up " + p.getPerson().getLastname());
                }
                if (p.getPerson().isRetired()) {
                    problems.add(today + ": retired man called up " + p.getPerson().getLastname());
                }
                if (age < 16 || age > 45) {
                    problems.add(today + ": age " + age + " called up " + p.getPerson().getLastname());
                }
            }
        }
    }

    private void dumpScreens(Futtoboru app, SaveGame game, Path dir, StringBuilder log) throws Exception {
        Files.createDirectories(dir);
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(1920, 1080);
        MainGameScreen screen = new MainGameScreen(app);
        try {
            screen.resize(1920, 1080);
            screen.render(1 / 60f);
            NationalDesk desk = NationalDesk.of(game, game.getGameDate().toLocalDate());
            game.getAllMessages();
            List<Object[]> targets = new ArrayList<>();
            for (GameScreenId id : List.of(GameScreenId.NATIONAL_DESK, GameScreenId.NATIONAL_POOL, GameScreenId.NATIONAL_HISTORY,
                    GameScreenId.NATIONAL_MATCH, GameScreenId.WORLD_CUP, GameScreenId.COMPETITIONS, GameScreenId.INBOX,
                    GameScreenId.CALENDAR, GameScreenId.PERSON_DETAILS, GameScreenId.HOME, GameScreenId.FINANCES)) {
                try {
                    screen.menuManager.setSelectedNationalSide(SIDE);
                    screen.menuManager.setActiveMainScreen(id);
                    screen.render(1 / 60f);
                    screen.render(1 / 60f);
                    StringBuilder sb = new StringBuilder();
                    collect(screen.stage().getRoot(), sb);
                    DumpStamp.write(dir.resolve(id.name() + ".txt"), sb);
                    Matcher raw = Pattern.compile("\\b[a-z]+(_[a-z0-9]+)+\\b").matcher(sb);
                    if (raw.find() && id != GameScreenId.INBOX) {
                        problems.add(dir.getFileName() + " " + id + ": raw key " + raw.group());
                    }
                    if (sb.indexOf("null") >= 0) {
                        problems.add(dir.getFileName() + " " + id + ": 'null' on screen");
                    }
                } catch (RuntimeException | AssertionError e) {
                    log.append("SCREEN ").append(id).append(": ").append(e).append('\n');
                    problems.add(dir.getFileName() + " " + id + " " + e);
                }
            }
            // the national tactic sheet (Play like...)
            try {
                CallUps.Fixture next = desk == null ? null : desk.next();
                if (next != null) {
                    NationalMatchDay.Sides sides = NationalMatchDay.sides(game, next);
                    boolean home = SIDE.equals(next.home());
                    com.rndmodgames.futtoboru.data.Club standIn = NationalStandIn.of(SIDE, null, CallUps.countryName(SIDE),
                            home ? sides.home() : sides.away(), null, null, next.date().atTime(15, 0));
                    com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.ensure(standIn, game.getGameDate());
                    screen.menuManager.openNationalTactics(standIn);
                    screen.render(1 / 60f);
                    screen.render(1 / 60f);
                    StringBuilder sb = new StringBuilder();
                    collect(screen.stage().getRoot(), sb);
                    DumpStamp.write(dir.resolve("TACTICS.txt"), sb);
                }
            } catch (RuntimeException | AssertionError e) {
                log.append("SCREEN TACTICS: ").append(e).append('\n');
                problems.add(dir.getFileName() + " TACTICS " + e);
            }
        } finally {
            screen.dispose();
        }
    }

    private static void collect(Actor a, StringBuilder sb) {
        if (!a.isVisible()) {
            return;
        }
        if (a instanceof Label l && l.getText().length() > 0) {
            sb.append(l.getText()).append('\n');
        } else if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton b) {
            sb.append("[button] ").append(b.getText()).append('\n');
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                collect(c, sb);
            }
        }
    }
}

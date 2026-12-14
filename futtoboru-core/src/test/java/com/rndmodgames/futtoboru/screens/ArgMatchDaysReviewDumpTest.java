package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.DumpStamp;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ENG-REV: dumps the text of every main screen and the inbox of three England 1965-66 careers (Liverpool, Hull City, Celtic)
 * months in, to target/eng88-review/*.txt, for a human review of words, era and money. Not an assertion test.
 */
@ReviewDump
class ArgMatchDaysReviewDumpTest {

    private static final long SEED = 1888L;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static Futtoboru application;

    @AfterAll
    static void tearDown() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
    }

    @Test
    void dumpBoca1965MatchDays() throws Exception {
        ScreenSweepTest.loadBundle();
        dump(true, 140, "-ecs");
        if (Boolean.getBoolean("arg.instant")) {
            dump(false, 140, "-instant");
        }
    }

    private void dump(boolean ecs, int maxDays, String suffix) throws Exception {
        String seasonId = "1965";
        String clubId = "boca-juniors";
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        if (application == null) {
            application = new Futtoboru(SEED);
            HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
            config.updatesPerSecond = 30;
            new HeadlessApplication(application, config);
            BaseTest.awaitHeadlessCreate();
            GdxNativesLoader.load();
        }
        Futtoboru app = application;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
        }
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        Country home = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(home))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(ecs).seed(SEED));
        app.getSession().navigation().reset();
        Path dir = Path.of("target", "arg-matchdays", seasonId + "-" + clubId + suffix);
        Files.createDirectories(dir);
        StringBuilder log = new StringBuilder();
        FuttoboruGameEngine engine = app.getGameEngine();
        com.rndmodgames.futtoboru.data.Club mine = game.getCurrentClub();
        int days = 0;
        while (days < maxDays && game.getCurrentClub() != null) {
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
                    } else {
                        engine.continueGame();
                    }
                } catch (RuntimeException e) {
                    log.append("CRASH ").append(game.getGameDate()).append(' ').append(e).append('\n');
                    days = 9999;
                    break;
                }
                if (game.getGameDate().isAfter(before)) {
                    break;
                }
            }
            days++;
        }
        log.append("played to ").append(game.getGameDate()).append(", days ").append(days).append('\n');
        StringBuilder inbox = new StringBuilder();
        for (Message m : game.getAllMessages()) {
            if (m != null) {
                inbox.append("[").append(m.getMessageType()).append("] ").append(m.getMessageTime()).append(" | ")
                        .append(m.getTitle()).append(" | ").append(m.getPlainTextMessage()).append("\n---\n");
            }
        }
        DumpStamp.write(dir.resolve("inbox.txt"), inbox);
        com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(game, "ArgMatchDays-" + dir.getFileName(), Path.of("target", "review-letters"));

        // league-wide numbers: every played match of every club, once
        java.util.Map<com.rndmodgames.futtoboru.data.Match, Boolean> all = new java.util.IdentityHashMap<>();
        for (com.rndmodgames.futtoboru.data.Club c : game.getAllClubs()) {
            for (com.rndmodgames.futtoboru.data.Match m : c.getPlayedMatches()) {
                all.put(m, true);
            }
        }
        int games = 0, goals = 0, withLog = 0, fouls = 0, given = 0, own = 0, goalEvents = 0;
        for (com.rndmodgames.futtoboru.data.Match m : all.keySet()) {
            games++;
            goals += m.getHomeGoals() + m.getAwayGoals();
            com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog el =
                    com.rndmodgames.futtoboru.engine.report.MatchEvents.of(m);
            if (el != null) {
                withLog++;
                for (com.rndmodgames.futtoboru.match.ecs.events.MatchEvent e : el.events()) {
                    switch (e.type()) {
                        case FOUL -> {
                            fouls++;
                            if (e.given()) {
                                given++;
                            }
                        }
                        case GOAL -> {
                            goalEvents++;
                            if (e.ownGoal()) {
                                own++;
                            }
                        }
                        default -> { }
                    }
                }
            }
        }
        log.append(String.format("STATS games=%d goals=%d gpg=%.2f withLog=%d foulAppeals=%d foulsGiven=%d "
                + "foulsGivenPerLoggedMatch=%.1f goalEvents=%d own=%d ownPct=%.1f%n", games, goals,
                games == 0 ? 0 : goals / (double) games, withLog, fouls, given,
                withLog == 0 ? 0 : given / (double) withLog, goalEvents, own,
                goalEvents == 0 ? 0 : 100.0 * own / goalEvents));
        StringBuilder matches = new StringBuilder();
        if (mine != null) {
            for (com.rndmodgames.futtoboru.data.Match m : mine.getPlayedMatches()) {
                if (ecs) {
                    matches.append(com.rndmodgames.futtoboru.match.watch.TickerReplay.dump(game, m));
                } else {
                    matches.append(m.getMatchDateTime()).append(' ').append(game.getClubById(m.getHomeClubId()).getName())
                            .append(' ').append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ')
                            .append(game.getClubById(m.getAwayClubId()).getName()).append(" att ")
                            .append(m.getAttendance()).append('\n');
                }
            }
        }
        DumpStamp.write(dir.resolve("matches_ticker.txt"), matches);
        DumpStamp.write(dir.resolve("_log.txt"), log);
    }
}

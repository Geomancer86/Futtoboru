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
import com.rndmodgames.futtoboru.data.Match;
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
 * REV-ENG65-L4: dumps the text of every main screen and the inbox of a Fourth Division 1965-66 career (Lincoln City, Darlington)
 * months in, to target/eng65-l4/*.txt, for a human review of words, era and money. Not an assertion test.
 */
@ReviewDump
class Eng65L4ReviewTest {

    private static final long SEED = 1965L;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static Futtoboru application;

    @AfterAll
    static void tearDown() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
    }

    @Test
    void dumpFourthDivision() throws Exception {
        ScreenSweepTest.loadBundle();
        dump("1965-66", "england", "lincoln-city", 8);
    }

    private void dump(String seasonId, String countryId, String clubId, int months) throws Exception {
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
        Country home = db.getCountryByDataId(countryId);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(home, db.getCountryByDataId("england"), db.getCountryByDataId("scotland")))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(true).seed(SEED));
        app.getSession().navigation().reset();
        Path dir = Path.of("target", "eng65-l4", seasonId + "-" + clubId);
        Files.createDirectories(dir);
        StringBuilder log = new StringBuilder();
        FuttoboruGameEngine engine = app.getGameEngine();
        com.rndmodgames.futtoboru.data.Club mine = game.getCurrentClub();
        log.append("DAY0 squad ").append(mine.getPlayers().size()).append(" balance ").append(mine.getClubBalance()).append(" staff ").append(mine.getStaff()).append('\n');
        com.rndmodgames.futtoboru.engine.finances.WageBudget wb0 = com.rndmodgames.futtoboru.engine.finances.WageBudget.of(game, mine);
        log.append("DAY0 wagebudget ").append(wb0 == null ? "none" : wb0.budget() + " bill " + wb0.bill() + " basis " + wb0.basisKey()).append('\n');
        log.append("DAY0 budget ").append(mine.getBudget() == null ? "none" : "exGates " + mine.getBudget().getExpectedGates() + " exWages " + mine.getBudget().getExpectedWages() + " exGround " + mine.getBudget().getExpectedGround() + " exOther " + mine.getBudget().getExpectedOther()).append('\n');
        LocalDate stop = game.getGameDate().toLocalDate().plusMonths(months);
        int days = 0;
        while (days < 260 && game.getCurrentClub() != null && game.getGameDate().toLocalDate().isBefore(stop)) {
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
        log.append("END balance ").append(mine.getClubBalance()).append('\n');
        com.rndmodgames.futtoboru.engine.finances.WageBudget wb1 = com.rndmodgames.futtoboru.engine.finances.WageBudget.of(game, mine);
        log.append("END wagebudget ").append(wb1 == null ? "none" : wb1.budget() + " bill " + wb1.bill()).append('\n');
        if (mine.getBudget() != null) {
            log.append("END gates ").append(mine.getBudget().getActualGates()).append(" wages ").append(mine.getBudget().getActualWages()).append(" ground ").append(mine.getBudget().getActualGround()).append(" other ").append(mine.getBudget().getActualOther()).append('\n');
        }
        java.util.Map<Long, Match> seen = new java.util.LinkedHashMap<>();
        for (com.rndmodgames.futtoboru.data.Club c : game.getAllClubs()) {
            if (c.getPlayedMatches() != null) {
                for (Match m : c.getPlayedMatches()) {
                    seen.put(m.getId(), m);
                }
            }
        }
        int n = 0, g = 0;
        for (Match m : seen.values()) {
            if (m.getHomeGoals() != null) {
                n++;
                g += m.getHomeGoals() + m.getAwayGoals();
            }
        }
        log.append("LEAGUEWIDE matches ").append(n).append(" goals/game ").append(n == 0 ? 0 : (double) g / n).append('\n');
        int mm = 0, fouls = 0, goals = 0, own = 0;
        StringBuilder tick = new StringBuilder();
        for (Match m : mine.getPlayedMatches()) {
            log.append("MINE ").append(m.getMatchDateTime()).append(' ').append(m.getCompetitionKind()).append(' ').append(game.getClubById(m.getHomeClubId()).getName()).append(' ').append(m.getHomeGoals()).append('-').append(m.getAwayGoals()).append(' ').append(game.getClubById(m.getAwayClubId()).getName()).append(" att ").append(m.getAttendance()).append('\n');
            com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog el = com.rndmodgames.futtoboru.engine.report.MatchEvents.of(m);
            if (el != null) {
                mm++;
                fouls += el.count(com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.FOUL);
                for (com.rndmodgames.futtoboru.match.ecs.events.MatchEvent e : el.of(com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.GOAL)) {
                    goals++;
                    if ((e.data() & 1) != 0) {
                        own++;
                    }
                }
                if (mm == 1) {
                    tick.append(com.rndmodgames.futtoboru.match.watch.TickerReplay.dump(game, m));
                }
            }
        }
        log.append("ECSMATCHES ").append(mm).append(" foulAppeals ").append(fouls).append(" goals ").append(goals).append(" own ").append(own).append('\n');
        DumpStamp.write(dir.resolve("ticker.txt"), tick);
        StringBuilder inbox = new StringBuilder();
        for (Message m : game.getAllMessages()) {
            if (m != null) {
                inbox.append("[").append(m.getMessageType()).append("] ").append(m.getMessageTime()).append(" | ")
                        .append(m.getTitle()).append(" | ").append(m.getPlainTextMessage()).append("\n---\n");
            }
        }
        DumpStamp.write(dir.resolve("inbox.txt"), inbox);
        com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(game, "Eng65L4-" + dir.getFileName(), Path.of("target", "review-letters"));

        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(1920, 1080);
        MainGameScreen screen = new MainGameScreen(app);
        try {
            screen.resize(1920, 1080);
            screen.render(1 / 60f);
            for (ScreenSweepTest.Target t : ScreenSweepTest.targets(game)) {
                if (t.name().startsWith("letter ")) {
                    continue;
                }
                try {
                    t.open().accept(screen.menuManager);
                    screen.render(1 / 60f);
                    screen.render(1 / 60f);
                    StringBuilder sb = new StringBuilder();
                    collect(screen.stage().getRoot(), sb);
                    DumpStamp.write(dir.resolve(t.name().replaceAll("[^A-Za-z0-9_-]+", "_") + ".txt"), sb);
                } catch (RuntimeException | AssertionError e) {
                    log.append("SCREEN ").append(t.name()).append(": ").append(e).append('\n');
                }
            }
        } finally {
            screen.dispose();
        }
        DumpStamp.write(dir.resolve("_log.txt"), log);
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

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
 * REV-ARG67 (D85): dumps the text of every main screen and the inbox of an Argentine career (Boca 1965, Talleres 1967) a few
 * months in, to target/arg-review/*.txt, for a human review of words, era and money. Not an assertion test.
 */
@ReviewDump
class Arg67InteriorReviewDumpTest {

    private static final long SEED = 1967L;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static Futtoboru application;

    @AfterAll
    static void tearDown() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        com.rndmodgames.localization.LanguageModLoader.useCountry(null);
    }

    @Test
    void dumpTalleres1967ToTheNacional() throws Exception {
        ScreenSweepTest.loadBundle();
        dump("1967", "talleres-cordoba");
    }

    private void dump(String seasonId, String clubId) throws Exception {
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
        Path dir0 = Path.of("target", "arg-review", "interior67-" + clubId);
        Files.createDirectories(dir0);
        StringBuilder card = new StringBuilder();
        try {
            NewCareerScreen ncs = new NewCareerScreen(app, new com.badlogic.gdx.scenes.scene2d.Stage(
                    new com.badlogic.gdx.utils.viewport.ScreenViewport()));
            ncs.buildStepNow(NewCareerScreen.SEASON, false);
            ncs.stage().getRoot().findActor("season:" + seasonId).fire(
                    new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
            ncs.finishLoading();
            ncs.choices().profession(db.getProfessionByDataId(Profession.MANAGER));
            ncs.choices().club(db.getClubByDataId(clubId));
            ncs.buildStepNow(NewCareerScreen.START, false);
            ncs.stage().getViewport().update(1280, 720, true);
            collect(ncs.stage().getRoot(), card);
            ncs.dispose();
        } catch (RuntimeException | AssertionError e) {
            card.append("NEWGAME ").append(e).append('\n');
        }
        DumpStamp.write(dir0.resolve("_newgame_card.txt"), card);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(new ArrayList<>(List.of(home))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(SEED));
        app.getSession().navigation().reset();
        StringBuilder log = new StringBuilder();
        FuttoboruGameEngine engine = app.getGameEngine();
        int days = 0;
        for (String cp : new String[] { "1967-03-06", "1967-06-30", "1967-09-05", "1967-10-20" }) {
        LocalDate stop = LocalDate.parse(cp);
        Path dir = Path.of("target", "arg-review", "interior67-" + clubId, cp);
        Files.createDirectories(dir);
        while (days < 600 && game.getCurrentClub() != null && game.getGameDate().toLocalDate().isBefore(stop)) {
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
        com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(game, "Arg67Interior-" + dir.getFileName(), Path.of("target", "review-letters"));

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
        }
        DumpStamp.write(Path.of("target", "arg-review", "interior67-" + clubId, "_log.txt"), log);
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

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * POL-23: the main screens on a 1965 world (22- and 24-club tables, 20-man squads, long club names, a letter from a
 * long-named sender) at 1280x720, 1920x1080 and 2560x1440: {@link ScreenSweepTest}'s checks (nothing past the stage,
 * no sideways pane, wired buttons, no raw key) plus (f): no label sits in a cell narrower than its text without an
 * ellipsis or wrapping. One England career (Liverpool) and one Argentine (Boca Juniors).
 */
@Tag("slow")
class World1965SweepTest {

    private static final long SEED = 1965L;
    private static final float EPS = 1f;
    private static final String LONG_SENDER = "Club Atlético San Lorenzo de Almagro";
    /** setting, monitor scale, width, height */
    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { UiScale.AUTO, 1f, 1920, 1080 },
            { UiScale.AUTO, 1f, 2560, 1440 } };

    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static boolean loadedVisUi;
    private static Futtoboru application;

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void englandAndArgentina1965Fit() throws Exception {
        ScreenSweepTest.loadBundle();
        List<String> findings = new ArrayList<>();
        sweepCareer("1965-66", "england", "liverpool", List.of("england", "scotland"), false, findings);
        sweepCareer("1965", "argentina", "boca-juniors", List.of("argentina"), false, findings);
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    /**
     * POL-23b: the same careers a few weeks in (England past a cup round, Argentina a few rounds): the full-time panel
     * of the latest, a cup and a substitutes match, the cup pages and draw, the table, the fixtures, the inbox and the
     * player pages with a season's stats.
     */
    @Test
    void englandAndArgentinaMidSeasonFit() throws Exception {
        ScreenSweepTest.loadBundle();
        List<String> findings = new ArrayList<>();
        sweepCareer("1965-66", "england", "liverpool", List.of("england", "scotland"), true, findings);
        sweepCareer("1965", "argentina", "boca-juniors", List.of("argentina"), true, findings);
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private void sweepCareer(String seasonId, String country, String club, List<String> countries, boolean midSeason,
            List<String> findings) throws Exception {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        if (application == null) {
            application = new Futtoboru(SEED);
            HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
            config.updatesPerSecond = 30;
            new HeadlessApplication(application, config);
            BaseTest.awaitHeadlessCreate();
        }
        Futtoboru app = application;
        if (previousGl == null) {
            GdxNativesLoader.load();
            previousGl = Gdx.gl;
            previousGraphics = Gdx.graphics;
        }
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        app.prepareNewGame(SEED, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonId);
        Country home = db.getCountryByDataId(country);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        for (String c : countries) {
            selected.add(db.getCountryByDataId(c));
        }
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(club))
                .ecsEngine(false).seed(SEED));
        app.getSession().navigation().reset();
        if (midSeason) {
            playForward(app, game);
        }
        addLongLetter(game);
        for (float[] size : SIZES) {
            sweep(app, game, seasonId + (midSeason ? " mid-season" : ""), size, midSeason, findings);
        }
    }

    /** the Continue button day by day (letters read, the club's match played from its preview) until a few weeks in */
    private static void playForward(Futtoboru app, SaveGame game) {
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = game.getGameDate().toLocalDate().plusMonths(8);
        int days = 0;
        while (days < 400 && game.getCurrentClub() != null && game.getGameDate().toLocalDate().isBefore(stop)
                && !(days > 20 && played(game, Match.LEAGUE_MATCH) >= 6
                        && (game.getAllCups().isEmpty() || played(game, Match.CUP_MATCH) >= 1))) {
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
                    break;
                }
            }
            days++;
        }
    }

    private static int played(SaveGame game, int type) {
        int n = 0;
        for (Match m : game.getCurrentClub().getPlayedMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == type) {
                n++;
            }
        }
        return n;
    }

    /** the full-time panels, cup pages and player pages of a game some weeks in */
    private static List<ScreenSweepTest.Target> midTargets(SaveGame game) {
        List<ScreenSweepTest.Target> out = new ArrayList<>();
        Club club = game.getCurrentClub();
        out.add(new ScreenSweepTest.Target("mid result latest", MainMenuManager::showLatestMatchResult,
                GameScreenId.MATCH_RESULT));
        Match latestLeague = null;
        Match latestCup = null;
        for (Match m : club.getPlayedMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                latestLeague = m;
            } else if (m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH) {
                latestCup = m;
            }
        }
        Match subs = null;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getSubstitutions() != null && !m.getSubstitutions().isEmpty() && (subs == null || c == club)) {
                    subs = m;
                }
            }
        }
        for (Object[] pair : new Object[][] { { "league", latestLeague }, { "cup", latestCup }, { "subs", subs } }) {
            Match m = (Match) pair[1];
            if (m != null) {
                out.add(new ScreenSweepTest.Target("mid result " + pair[0] + " match", mm -> mm.showMatchResult(m),
                        GameScreenId.MATCH_RESULT));
            }
        }
        for (Competition cup : game.getAllCups()) {
            out.add(new ScreenSweepTest.Target("mid cup " + cup.getName(), m -> {
                m.setSelectedCup(cup);
                m.setActiveMainScreen(GameScreenId.CUP_DETAIL);
            }, GameScreenId.CUP_DETAIL));
            out.add(new ScreenSweepTest.Target("mid cup playoffs " + cup.getName(), m -> {
                m.setSelectedCup(cup);
                m.setActiveMainScreen(GameScreenId.CUP_PLAYOFFS);
            }, GameScreenId.CUP_PLAYOFFS));
        }
        // the players who scored (a season's stats on the page), else the first three
        Set<Long> scorers = new LinkedHashSet<>();
        for (Match m : club.getPlayedMatches()) {
            scorers.addAll(club.getId().equals(m.getHomeClubId()) ? m.getHomeScorerIds() : m.getAwayScorerIds());
        }
        List<Player> pick = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (pick.size() < 3 && p.getPerson() != null && scorers.contains(p.getPerson().getId())) {
                pick.add(p);
            }
        }
        for (Player p : club.getPlayers()) {
            if (pick.size() < 3 && !pick.contains(p)) {
                pick.add(p);
            }
        }
        for (Player p : pick) {
            out.add(new ScreenSweepTest.Target("mid player " + p.getPerson().getLastname(), m -> {
                m.setSelectedPlayer(p);
                m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            }, GameScreenId.PLAYER_DETAIL));
        }
        return out;
    }

    private static void addLongLetter(SaveGame game) {
        Person sender = new Person();
        sender.setName("Club Atlético");
        sender.setLastname("San Lorenzo de Almagro");
        Message m = new Message();
        m.setMessageType("LONG_SENDER");
        m.setRemitent(sender);
        m.setTitle("Wolverhampton Wanderers and Brighton & Hove Albion ask for Gimnasia y Esgrima de La Plata's winger");
        m.setPlainTextMessage("From " + LONG_SENDER + ": " + "a long letter body ".repeat(40));
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(game.getGameDate());
        m.setId(game.nextLetterId());
        game.getAllMessages().add(m);
    }

    private void sweep(Futtoboru app, SaveGame game, String seasonId, float[] size, boolean mid,
            List<String> findings) {
        int width = (int) size[2];
        int height = (int) size[3];
        String config = seasonId + " " + width + "x" + height;
        UiScale.setSetting(size[0]);
        UiScale.setSystemScale(size[1]);
        graphics.set(width, height);
        MainGameScreen screen = new MainGameScreen(app);
        try {
            screen.resize(width, height);
            if (screen.isStale()) {
                screen.dispose();
                screen = new MainGameScreen(app);
                screen.resize(width, height);
            }
            screen.render(1 / 60f);
            List<ScreenSweepTest.Target> targets = new ArrayList<>(ScreenSweepTest.targets(game));
            if (mid) {
                targets.addAll(midTargets(game));
            }
            if (game.getAllCups().isEmpty()) { // POL-23b: the cup screens opened with no cup show an empty state
                for (GameScreenId id : List.of(GameScreenId.CUP_DETAIL, GameScreenId.CUP_PLAYOFFS, GameScreenId.CUP_DRAW)) {
                    targets.add(new ScreenSweepTest.Target("no cup " + id, m -> {
                        m.setSelectedCup(null);
                        m.setActiveMainScreen(id);
                    }, id));
                }
            }
            for (League league : leaguesBySize(game)) {
                targets.add(new ScreenSweepTest.Target("league " + league.getName(), m -> {
                    m.setSelectedLeague(league);
                    m.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                }, GameScreenId.LEAGUE_DETAIL));
            }
            Message letter = game.getAllMessages().stream().filter(x -> "LONG_SENDER".equals(x.getMessageType()))
                    .findFirst().orElse(null);
            targets.add(new ScreenSweepTest.Target("long-sender letter", m -> {
                m.openMenuEntry(GameScreenId.INBOX);
                m.getInboxScreenTable().openLetter(letter);
            }, GameScreenId.INBOX));
            Set<String> seen = new LinkedHashSet<>();
            for (ScreenSweepTest.Target target : targets) {
                String where = config + " " + target.name();
                try {
                    target.open().accept(screen.menuManager);
                    screen.render(1 / 60f);
                    screen.render(1 / 60f);
                } catch (RuntimeException | AssertionError e) {
                    if (seen.add(where)) {
                        findings.add(where + ": (a) " + e);
                    }
                    continue;
                }
                settle(screen.stage().getRoot());
                ScreenSweepTest.check(screen.stage(), where, findings);
                clipped(screen.stage().getRoot(), where, findings, seen);
            }
        } finally {
            screen.dispose();
        }
    }

    /** every layout validated again, as a frame's draw would (the sweep reads sizes after the last frame) */
    private static void settle(Actor actor) {
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout layout) {
            layout.validate();
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                settle(child);
            }
        }
    }

    /** the biggest divisions of the world */
    private static List<League> leaguesBySize(SaveGame game) {
        List<League> all = new ArrayList<>(game.getMainAuthority().getLeagues());
        all.sort(Comparator.comparingInt((League l) -> l.getLeagueClubs() == null ? 0 : l.getLeagueClubs().size())
                .reversed());
        return all.subList(0, Math.min(3, all.size()));
    }

    /** (f) a label in a cell narrower than its text, with neither an ellipsis nor wrapping, runs into its neighbour */
    private static void clipped(Actor actor, String where, List<String> findings, Set<String> seen) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label && label.getWidth() > 0 && !label.getWrap() && !hasEllipsis(label)) {
            float want = label.getPrefWidth();
            if (want > label.getWidth() + EPS) {
                String f = where + ": (f) label cut off (" + Math.round(label.getWidth()) + " of " + Math.round(want)
                        + " px, no ellipsis): \"" + label.getText() + "\" in " + chain(label)
                        + (label.getParent() instanceof com.badlogic.gdx.scenes.scene2d.ui.Table t
                                ? " cell " + t.getCell(label) + " fillX " + t.getCell(label).getFillX() + " pref "
                                        + t.getCell(label).getPrefWidth() + " max " + t.getCell(label).getMaxWidth()
                                        + " cellW " + t.getCell(label).getActorWidth() + " fs " + label.getFontScaleX()
                                : "");
                if (seen.add(f)) {
                    findings.add(f);
                }
            }
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                clipped(child, where, findings, seen);
            }
        }
    }

    private static boolean hasEllipsis(Label label) {
        try {
            Field f = Label.class.getDeclaredField("ellipsis");
            f.setAccessible(true);
            return f.get(label) != null;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static String chain(Actor a) {
        StringBuilder sb = new StringBuilder();
        Actor p = a.getParent();
        for (int i = 0; p != null && i < 4; i++, p = p.getParent()) {
            sb.append(p.getClass().getSimpleName()).append(" [").append(Math.round(p.getWidth())).append('/')
                    .append(p instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout l ? Math.round(l.getPrefWidth()) : -1)
                    .append("] ");
        }
        return sb.toString().trim();
    }
}

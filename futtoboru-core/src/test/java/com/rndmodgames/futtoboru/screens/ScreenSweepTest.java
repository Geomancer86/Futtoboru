package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * TEST-01 (D46): every in-game screen the menu can reach, built headless on the v0.6.1 save (Preston, 18 October
 * 1888) at 1280x720 (UI scale Auto), 2560x1440 at a fixed 1x (a 2560-wide stage) and 2560x1440 with Auto on a 200%
 * monitor. The screens
 * come from {@link MenuEntries} and {@link GameScreenId}: a new screen is swept without touching this test (a new
 * drill-down that needs a selection gets a line in {@link #prepare}). For each screen, after a rendered frame:
 * <ol>
 * <li>(a) it was built and drawn with no exception and no {@code Log.error};</li>
 * <li>(b) nothing visible lies past the stage's left or right edge, and no scroll pane scrolls sideways;</li>
 * <li>(c) every visible button has a listener of the game's, or is disabled with a tooltip (PT1-10, PT1-11);</li>
 * <li>(d) no visible label shows a raw bundle key, {@code ???} or "null".</li>
 * </ol>
 * The settings tabs and one inbox letter of each kind are swept too. Every finding is listed in one failure.
 */
@Tag("slow")
class ScreenSweepTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final float EPS = 1f;

    /** setting, monitor scale, width, height */
    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 },
            { UiScale.AUTO, 2f, 2560, 1440 } };

    /** Screens never swept, each with its reason. */
    static final Map<GameScreenId, String> SKIPPED = Map.of(
            GameScreenId.NONE, "not a screen: the stored number of no screen",
            GameScreenId.LEAGUE, "not used: no case, the menu manager shows Home",
            GameScreenId.WORLD, "not used: no case, the menu manager shows Home",
            GameScreenId.CALENDAR, "QOL2-U4: merged into Fixtures; the old id opens SCHEDULE (swept there)");

    /** Scroll panes meant to scroll sideways inside a screen (the screen itself never does), by content class. */
    static final Map<String, String> SIDEWAYS_BY_DESIGN = Map.of(
            "PlayersListTable", "U-21: the squad's wide attribute table scrolls sideways inside itself",
            "CupPlayoffsTable", "POL-23b: a knockout bracket is one column per round (an FA Cup has eight): the bracket "
                    + "scrolls sideways inside its own pane, the screen never does");

    private static final Pattern KEY_LIKE = Pattern.compile("[a-z][a-z0-9]*(_[a-z0-9]+)+");
    private static final Pattern NULL_WORD = Pattern.compile("(^|\\W)null(\\W|$)");

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static Properties bundle;
    /** every text of the bundle: a label showing one ("none" for no injuries) is a value, not a raw key */
    private static final Set<String> bundleValues = new java.util.HashSet<>();

    private static int buttonsChecked;
    private static int labelsChecked;

    private static final List<String> errors = new ArrayList<>();
    private static final Log.ErrorListener errorListener = (category, tag, message, error) -> {
        synchronized (errors) {
            errors.add(category + " " + (tag == null ? "" : tag + " ") + message
                    + (error == null ? "" : " (" + error + ")"));
        }
    };

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = ScreenSweepTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();

        loadBundle();

        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        Log.addErrorListener(errorListener);
    }

    /** the English bundle and its values, once (the checks need them; other flow tests reuse {@link #check}) */
    static synchronized void loadBundle() throws IOException {
        if (bundle != null) {
            return;
        }
        Properties loaded = new Properties();
        try (InputStream in = ScreenSweepTest.class.getClassLoader()
                .getResourceAsStream("mods/language/BaseBundle_en_us.properties")) {
            assertNotNull(in, "the English bundle");
            loaded.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        for (Object value : loaded.values()) {
            bundleValues.add(String.valueOf(value).trim());
        }
        bundle = loaded;
    }

    @AfterAll
    static void tearDown() {
        Log.removeErrorListener(errorListener);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    /** One way into a screen: its name in the report, how to open it, the screen it must show. */
    record Target(String name, Consumer<MainMenuManager> open, GameScreenId expected) {
    }

    @Test
    void everyInGameScreenBuildsFitsAndIsWired() {
        List<String> findings = new ArrayList<>();
        Set<String> swept = new LinkedHashSet<>();
        for (float[] size : SIZES) {
            sweepGame(size, findings, swept);
            sweepSettings(size, findings, swept);
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s) on " + swept.size() + " screens:\n  " + String.join("\n  ", findings));
        }
        assertTrue(buttonsChecked > 500 && labelsChecked > 5000,
                "the sweep looked at too little: " + buttonsChecked + " buttons, " + labelsChecked + " labels");
    }

    /** the checks themselves catch each kind of bug, and pass a wired screen */
    @Test
    void checksCatchEachKindOfBug() {
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        Batch batch = (Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> method.getReturnType() == boolean.class ? false
                        : method.getReturnType() == int.class ? 0 : method.getReturnType() == float.class ? 0f : null);
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(400, 300, true);
        VisTable root = new VisTable();
        root.setFillParent(true);
        stage.addActor(root);

        VisTextButton wired = new VisTextButton("Wired");
        wired.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                // a listener of the game's
            }
        });
        VisTextButton explained = new VisTextButton("Explained");
        explained.setDisabled(true);
        new Tooltip.Builder("Why not").target(explained).build();
        root.add(wired).row();
        root.add(explained).row();
        root.add(new Label("A proper label", VisUI.getSkin())).row();
        root.validate();
        List<String> findings = new ArrayList<>();
        check(stage, "good", findings);
        assertTrue(findings.isEmpty(), findings.toString());

        root.add(new VisTextButton("Dead")).row();
        VisTextButton greyed = new VisTextButton("Greyed");
        greyed.setDisabled(true);
        root.add(greyed).row();
        root.add(new Label("settings_apply", VisUI.getSkin())).row();
        root.add(new Label("Club: null", VisUI.getSkin())).row();
        root.add(new VisTable()).width(900).height(10).row();
        root.validate();
        check(stage, "bad", findings);
        String all = String.join("\n", findings);
        assertTrue(all.contains("(c) button does nothing: VisTextButton \"Dead\""), all);
        assertTrue(all.contains("(c) button does nothing (disabled, no tooltip): VisTextButton \"Greyed\""), all);
        assertTrue(all.contains("(d) raw bundle key \"settings_apply\""), all);
        assertTrue(all.contains("(d) label shows \"Club: null\""), all);
        assertTrue(all.contains("(b) past the edge"), all);
        stage.dispose();
    }

    /** the screens to open: the menu's entries, then every other screen id, then the extra views */
    static List<Target> targets(SaveGame game) {
        List<Target> targets = new ArrayList<>();
        Set<GameScreenId> covered = EnumSet.noneOf(GameScreenId.class);
        for (MenuEntries.MenuEntry entry : MenuEntries.forProfession(MenuEntries.hasClub(game))) {
            targets.add(new Target("menu " + entry.labelKey(), m -> m.openMenuEntry(entry.screen()), entry.screen()));
            covered.add(entry.screen());
        }
        for (GameScreenId id : GameScreenId.values()) {
            if (covered.contains(id) || SKIPPED.containsKey(id) || skipReason(id, game) != null) {
                continue;
            }
            targets.add(new Target(id.name(), m -> {
                prepare(m, id, game);
                m.setActiveMainScreen(id);
            }, id));
        }
        targets.add(new Target("team sheet", MainMenuManager::openTeamSheet, GameScreenId.MAIN_SQUAD));
        // MD-01a: the preview of Preston's next match is the hub (four steps); its team sheet has the back bar
        targets.add(new Target("match hub", m -> m.showMatchPreview(nextMatch(game)), GameScreenId.MATCH_PREVIEW));
        targets.add(new Target("team sheet from the match hub", m -> {
            m.showMatchPreview(nextMatch(game));
            m.openTeamSheet();
        }, GameScreenId.MAIN_SQUAD));
        targets.add(new Target("match result with ticker", MainMenuManager::showLatestMatchResultWithTicker,
                GameScreenId.MATCH_RESULT));
        Map<String, Message> letters = new LinkedHashMap<>();
        for (Message message : game.getAllMessages()) {
            if (message != null && !Boolean.TRUE.equals(message.getIsDeleted())) {
                letters.putIfAbsent(String.valueOf(message.getMessageType()), message);
            }
        }
        for (Map.Entry<String, Message> letter : letters.entrySet()) {
            targets.add(new Target("letter " + letter.getKey(), m -> {
                m.openMenuEntry(GameScreenId.INBOX);
                m.getInboxScreenTable().openLetter(letter.getValue());
            }, GameScreenId.INBOX));
        }
        return targets;
    }

    /** POL-23b: why a screen has nothing to open on this start (null: it can be swept), e.g. a cup screen with no cup */
    static String skipReason(GameScreenId id, SaveGame game) {
        boolean cupScreen = id == GameScreenId.CUP_DETAIL || id == GameScreenId.CUP_PLAYOFFS
                || id == GameScreenId.CUP_DRAW;
        if (cupScreen && game.getAllCups().isEmpty()) {
            return "no cup in this start: nothing to show on " + id;
        }
        return null;
    }

    /** the club's next match with both sides known, not played (null: none) */
    private static com.rndmodgames.futtoboru.data.Match nextMatch(SaveGame game) {
        // ARG67R-13: a dismissed manager has no club; any club's next match stands in for the hub
        Club mine = game.getCurrentClub() != null ? game.getCurrentClub()
                : game.getAllClubs().stream().filter(c -> c != null && !c.getScheduledMatches().isEmpty()).findFirst()
                        .orElse(null);
        if (mine == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Match m : mine.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                return m;
            }
        }
        return null;
    }

    /** the selection a drill-down needs, as the screen that leads to it sets it */
    static void prepare(MainMenuManager menu, GameScreenId id, SaveGame game) {
        Club club = game.getCurrentClub();
        Competition cup = game.getAllCups().isEmpty() ? null : game.getAllCups().get(0);
        switch (id) {
        case LEAGUE_DETAIL:
        case LEAGUE_DRAW:
            menu.setSelectedLeague(game.getMainAuthority().getLeagues().get(0));
            break;
        case CUP_DETAIL:
        case CUP_PLAYOFFS:
            menu.setSelectedCup(cup);
            break;
        case CUP_DRAW:
            // the draw screen opens from the cup's mandatory draw letter (none is due on 18 October)
            // a cup with an edition (the first cup of a fresh career may have none yet)
            for (Competition c : game.getAllCups()) {
                if (c.getEditions() != null && !c.getEditions().isEmpty()) {
                    cup = c;
                    break;
                }
            }
            if (cup == null || cup.getEditions() == null || cup.getEditions().isEmpty()) {
                break; // no cup edition in this career: the screen shows its empty state
            }
            Message draw = new Message();
            draw.setMessageType("CUP_DRAW");
            draw.setIsMandatory(true);
            draw.setIsRead(true);
            draw.setTitle("FA Cup draw");
            draw.setMessageTime(game.getGameDate());
            draw.setActionData(cup.getEditions().get(cup.getEditions().size() - 1).getId());
            game.getAllMessages().add(draw);
            break;
        case PLAYER_DETAIL:
            menu.setSelectedPlayer((club != null ? club : game.getAllClubs().stream()
                    .filter(c -> c != null && !c.getPlayers().isEmpty()).findFirst().orElseThrow()).getPlayers().get(0));
            break;
        case COUNTRY:
            // the country page opens from a nationality link, which sets the country (none set shows the person page)
            menu.setSelectedCountry(game.getOwner().getCountry());
            break;
        case NATIONAL_HISTORY:
            // NAT-23: a national side's page opens from a link on the desk, which sets the side (none set shows the desk)
            menu.setSelectedNationalSide(game.getOwner().getCountry().getDataId());
            break;
        case CLUB_DETAIL:
            for (Club other : game.getAllClubs()) {
                if (other != club) {
                    menu.setSelectedClubForDetail(other);
                    break;
                }
            }
            break;
        default:
            break;
        }
    }

    private void sweepGame(float[] size, List<String> findings, Set<String> swept) {
        int width = (int) size[2];
        int height = (int) size[3];
        String config = width + "x" + height + (size[0] == UiScale.AUTO ? " auto" : " " + size[0] + "x") + " monitor "
                + size[1];
        UiScale.setSetting(size[0]);
        UiScale.setSystemScale(size[1]);
        graphics.set(width, height);
        clearErrors();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(width, height);
            if (screen.isStale()) {
                screen.dispose();
                screen = new MainGameScreen(application);
                screen.resize(width, height);
            }
            frame(screen);
            takeErrors(config + " game screen", findings);
            for (Target target : targets(game)) {
                String where = config + " " + target.name();
                swept.add(target.name());
                try {
                    target.open().accept(screen.menuManager);
                    frame(screen);
                    frame(screen);
                } catch (RuntimeException | AssertionError e) {
                    findings.add(where + ": (a) " + e);
                    takeErrors(where, findings);
                    continue;
                } finally {
                    game.getAllMessages().removeIf(m -> m != null && m.getId() == null && "CUP_DRAW".equals(m.getMessageType()));
                }
                GameScreenId shown = application.getSession().navigation().current();
                if (shown != target.expected()) {
                    findings.add(where + ": (a) shows " + shown + " instead of " + target.expected()
                            + " (give it a selection in prepare() or a reason in SKIPPED)");
                }
                takeErrors(where, findings);
                check(screen.stage(), where, findings);
            }
        } finally {
            screen.dispose();
        }
    }

    private void sweepSettings(float[] size, List<String> findings, Set<String> swept) {
        int width = (int) size[2];
        int height = (int) size[3];
        String config = width + "x" + height + " monitor " + size[1];
        UiScale.setSetting(size[0]);
        UiScale.setSystemScale(size[1]);
        graphics.set(width, height);
        clearErrors();
        SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
        try {
            settings.resize(width, height);
            for (int tab = 0; tab < settings.tabCount(); tab++) {
                String where = config + " settings tab " + tab;
                swept.add("settings tab " + tab);
                try {
                    settings.showTabNow(tab);
                    settings.resize(width, height);
                    settings.render(1 / 60f);
                    settings.render(1 / 60f);
                } catch (RuntimeException | AssertionError e) {
                    findings.add(where + ": (a) " + e);
                    continue;
                }
                takeErrors(where, findings);
                check(settings.stage(), where, findings);
            }
        } finally {
            settings.dispose();
        }
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }

    private static void clearErrors() {
        synchronized (errors) {
            errors.clear();
        }
    }

    private static void takeErrors(String where, List<String> findings) {
        synchronized (errors) {
            for (String error : errors) {
                findings.add(where + ": (a) error log: " + error);
            }
            errors.clear();
        }
    }

    // ------------------------------------------------------------------ the checks

    /**
     * The checks (b)-(e) on what the stage shows now; each finding is added to {@code findings} (package: the season-end
     * flow reuses them on the screens it walks).
     */
    static void check(Stage stage, String where, List<String> findings) {
        float stageWidth = stage.getWidth();
        List<Actor> visible = new ArrayList<>();
        collectVisible(stage.getRoot(), visible);
        Set<String> seen = new LinkedHashSet<>();
        for (Actor actor : visible) {
            // (b) sideways
            if (actor instanceof ScrollPane) {
                ScrollPane pane = (ScrollPane) actor;
                if (pane.getMaxX() > EPS && !sidewaysByDesign(pane)) {
                    add(findings, seen, where + ": (b) scrolls sideways by " + Math.round(pane.getMaxX()) + " px: "
                            + describe(pane.getActor()));
                }
            }
            if (pastEdge(actor, stageWidth) && !causedAbove(actor, stageWidth)) {
                float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
                float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
                add(findings, seen, where + ": (b) past the edge (" + Math.round(left) + ".." + Math.round(right)
                        + " of " + Math.round(stageWidth) + "): " + describe(actor) + "; widest inside: "
                        + widestInside(actor));
            }
            // (c) buttons
            // a check box holds a choice the button beside it reads (the letter's "handle all of these", the
            // proposal's "Strike"): it ticks by itself, it is not a dead press (ROLL-FLOW)
            if (actor instanceof Button && !(actor instanceof com.badlogic.gdx.scenes.scene2d.ui.CheckBox)
                    && !(actor instanceof com.kotcrab.vis.ui.widget.VisCheckBox)) {
                buttonsChecked++;
                Button button = (Button) actor;
                boolean listened = hasGameListener(button);
                if (!listened && !(button.isDisabled() && hasTooltip(button))) {
                    add(findings, seen, where + ": (c) button does nothing" + (button.isDisabled() ? " (disabled, no tooltip)" : "")
                            + ": " + describe(button));
                }
            }
            // (e) UX-03: a button with a short or iconic label says what it does on hover
            if (actor instanceof VisTextButton && ((VisTextButton) actor).getText().toString().trim().length() <= 3
                    && !((VisTextButton) actor).getText().toString().trim().isEmpty() && !hasTooltip(actor)
                    && !inside(actor, "ShellChoice")) { // the settings choices are their own words
                add(findings, seen, where + ": (e) short-label button without a tooltip: " + describe(actor));
            }
            // (d) labels
            if (actor instanceof Label) {
                labelsChecked++;
                String text = ((Label) actor).getText().toString().trim();
                if (text.contains("???") || NULL_WORD.matcher(text).find()) {
                    add(findings, seen, where + ": (d) label shows \"" + text + "\": " + describe(actor));
                } else if (!bundleValues.contains(text)
                        && (KEY_LIKE.matcher(text).matches()
                                // FIX-CALLUP: a word of running prose (a letter wrapped word by word) may spell a key ("selection")
                                || (bundle.containsKey(text) && !inside(actor, "HorizontalFlowGroup")))) {
                    add(findings, seen, where + ": (d) raw bundle key \"" + text + "\": " + describe(actor));
                }
            }
        }
    }

    private static boolean pastEdge(Actor actor, float stageWidth) {
        if (actor.getWidth() <= 0 || actor.getHeight() <= 0) {
            return false;
        }
        float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
        return left < -EPS || right > stageWidth + EPS;
    }

    /** a parent already past the edge, or a scroll pane above that scrolls sideways (reported once, there) */
    private static boolean causedAbove(Actor actor, float stageWidth) {
        for (Actor parent = actor.getParent(); parent != null; parent = parent.getParent()) {
            if (pastEdge(parent, stageWidth) || (parent instanceof ScrollPane && ((ScrollPane) parent).getMaxX() > EPS)) {
                return true;
            }
        }
        return false;
    }

    /** the chain of widest children below {@code actor}: where the width comes from */
    private static String widestInside(Actor actor) {
        StringBuilder sb = new StringBuilder();
        Actor at = actor;
        for (int depth = 0; depth < 8 && at instanceof Group && ((Group) at).hasChildren(); depth++) {
            Actor widest = null;
            for (Actor child : ((Group) at).getChildren()) {
                if (child.isVisible() && (widest == null || child.getWidth() > widest.getWidth())) {
                    widest = child;
                }
            }
            if (widest == null) {
                break;
            }
            at = widest;
            sb.append(depth > 0 ? " > " : "").append(at.getClass().getSimpleName()).append(' ')
                    .append(Math.round(at.getWidth()));
        }
        String text = textOf(at);
        if (text != null) {
            sb.append(" \"").append(text.length() > 40 ? text.substring(0, 40) + "..." : text).append('"');
        }
        return sb.toString();
    }

    private static boolean sidewaysByDesign(ScrollPane pane) {
        return (pane.getActor() != null && SIDEWAYS_BY_DESIGN.containsKey(pane.getActor().getClass().getSimpleName()))
                || (pane.getParent() != null && SIDEWAYS_BY_DESIGN.containsKey(pane.getParent().getClass().getSimpleName()));
    }

    private static void add(List<String> findings, Set<String> seen, String finding) {
        if (seen.add(finding)) {
            findings.add(finding);
        }
    }

    private static void collectVisible(Actor actor, List<Actor> out) {
        if (!actor.isVisible()) {
            return;
        }
        out.add(actor);
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collectVisible(child, out);
            }
        }
    }

    /** a listener the game added (VisUI and libGDX add their own focus, click and tooltip listeners) */
    private static boolean hasGameListener(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            if (isGame(listener)) {
                return true;
            }
        }
        for (EventListener listener : actor.getCaptureListeners()) {
            if (isGame(listener)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isGame(EventListener listener) {
        String name = listener.getClass().getName();
        return !name.startsWith("com.badlogic.gdx.") && !name.startsWith("com.kotcrab.vis.ui.");
    }

    /** UX-03: whether {@code actor} sits inside a parent of the class {@code simpleName} */
    private static boolean inside(Actor actor, String simpleName) {
        for (Actor a = actor.getParent(); a != null; a = a.getParent()) {
            if (a.getClass().getSimpleName().equals(simpleName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            String name = listener.getClass().getName();
            if (name.contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    /** the actor's kind, its text if it has one, and its parents' kinds */
    private static String describe(Actor actor) {
        StringBuilder sb = new StringBuilder(actor.getClass().getSimpleName());
        String text = textOf(actor);
        if (text != null) {
            sb.append(" \"").append(text.length() > 50 ? text.substring(0, 50) + "..." : text).append('"');
        }
        if (actor.getName() != null) {
            sb.append(" #").append(actor.getName());
        }
        Group up = actor.getParent();
        int index = up == null ? -1 : up.getChildren().indexOf(actor, true);
        if (index > 0) {
            String before = textOf(up.getChildren().get(index - 1));
            if (before != null) {
                sb.append(" after \"").append(before.length() > 30 ? before.substring(0, 30) + "..." : before).append('"');
            }
        }
        sb.append(" in");
        Actor parent = actor.getParent();
        for (int i = 0; parent != null && i < 4; i++, parent = parent.getParent()) {
            sb.append(' ').append(parent.getClass().getName().replaceFirst(".*\\.", ""));
        }
        return sb.toString();
    }

    private static String textOf(Actor actor) {
        if (actor instanceof Label) {
            return ((Label) actor).getText().toString();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                String text = textOf(child);
                if (text != null && !text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }
}

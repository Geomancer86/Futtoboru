package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STARS-01 (D46), headless on the v0.6.1 save (Preston, 18 October 1888) at 1280x720 (UI scale Auto) and 2560x1440 at
 * 1x: the first batch of screens that judged in figures now judges in words and stars. Per screen, with "Show figures"
 * off: the stars are there (with a word beside them or on hover) and no hidden figure shows: the squad list's
 * attributes, the own man's attributes and marks, the match preview's elevens (ours exact), the match ratings, the
 * secretary's reputation and the committee's confidence.
 */
@Tag("slow")
class StarsScreensLayoutTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    /** setting, monitor scale, width, height */
    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };
    /** an attribute or a mark as a figure: "13.4", "6,5" */
    private static final Pattern DECIMAL = Pattern.compile("(^|[^\\d])\\d{1,2}[.,]\\d([^\\d]|$)");
    private static final Pattern WHOLE = Pattern.compile("^\\d{1,3}$");

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        String text;
        try (InputStream raw = StarsScreensLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        GameOptions.setShowFigures(false);
    }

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
    }

    @Test
    void theFirstBatchJudgesInWordsAndStars() {
        Club mine = game.getCurrentClub();
        int squad = mine.getPlayers().size();
        List<String> findings = new ArrayList<>();
        for (float[] size : SIZES) {
            String config = (int) size[2] + "x" + (int) size[3] + " ";
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            graphics.set((int) size[2], (int) size[3]);
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize((int) size[2], (int) size[3]);
                screen.render(1 / 60f);

                // the squad list: thirteen attributes a man, as stars with the word on hover
                List<Actor> shown = open(screen, m -> m.openMenuEntry(GameScreenId.MAIN_SQUAD));
                expectStars(findings, config + "squad", shown, 13 * squad, true);
                noFigure(findings, config + "squad", inside(shown, "PlayersListTable")); // the average age is no judgement

                // our own man: his attributes (word and exact stars) and his marks
                List<Actor> detail = open(screen, m -> {
                    m.setSelectedPlayer(mine.getPlayers().get(0));
                    m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                });
                expectStars(findings, config + "player detail", detail, Perception.ATTRIBUTES.size(), false);
                noFigure(findings, config + "player detail", detail);
                expectWords(findings, config + "player detail", detail, bandWords(), 5);
                for (StarRating s : stars(detail)) {
                    if (!s.rating().exact()) {
                        findings.add(config + "player detail: our own man is fully known, but " + s.rating());
                    }
                }
                noAttributeFigure(findings, config + "player detail", detail);

                // the match preview: both elevens as stars, ours exact, never a figure
                Match next = nextMatch(mine);
                assertNotNull(next, "Preston have a match to come");
                List<Actor> preview = open(screen, m -> m.showMatchPreview(next));
                expectStars(findings, config + "match preview", preview, 22, true);
                noFigure(findings, config + "match preview", preview);
                long exact = stars(preview).stream().filter(s -> s.rating().exact()).count();
                if (exact < 11) {
                    findings.add(config + "match preview: our eleven should be exact stars, " + exact + " are");
                }

                // the match ratings: name, word and stars
                List<Actor> result = open(screen, MainMenuManager::showLatestMatchResult);
                expectStars(findings, config + "match result", result, 22, false);
                noFigure(findings, config + "match result", result);
                expectWords(findings, config + "match result", result, markWords(), 1);

                // the secretary's own page: reputation and confidence in words and stars
                List<Actor> person = open(screen, m -> m.setActiveMainScreen(GameScreenId.PERSON_DETAILS));
                expectStars(findings, config + "person details", person, 2, false);
                for (Label l : labels(person)) {
                    String t = l.getText().toString();
                    if (t.contains("/ 100") || t.matches(".*\\(\\d+\\).*")) {
                        findings.add(config + "person details: a figure shows: \"" + t + "\"");
                    }
                }
                expectWords(findings, config + "person details", person,
                        Set.of(word("pd_reputation_1"), word("pd_reputation_2"), word("pd_reputation_3"),
                                word("pd_reputation_4"), word("pd_reputation_5")), 1);
            } finally {
                screen.dispose();
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    /** with "Show figures" on, the figure comes back beside the word (the debug view keeps numbers) */
    @Test
    void showFiguresBringsTheFigureBack() {
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        graphics.set(2560, 1440);
        MainGameScreen screen = new MainGameScreen(application);
        GameOptions.setShowFigures(true);
        try {
            screen.resize(2560, 1440);
            screen.render(1 / 60f);
            Club mine = game.getCurrentClub();
            List<Actor> detail = open(screen, m -> {
                m.setSelectedPlayer(mine.getPlayers().get(0));
                m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            });
            boolean figure = labels(detail).stream().anyMatch(l -> l.getText().toString().matches(".+ \\(\\d+\\)"));
            assertTrue(figure, "the word with its figure, \"good (16)\"");
        } finally {
            GameOptions.setShowFigures(false);
            screen.dispose();
        }
    }

    private List<Actor> open(MainGameScreen screen, Consumer<MainMenuManager> how) {
        how.accept(screen.menuManager);
        screen.render(1 / 60f);
        screen.render(1 / 60f);
        List<Actor> out = new ArrayList<>();
        collect(screen.stage().getRoot(), out);
        return out;
    }

    private static void collect(Actor a, List<Actor> out) {
        if (!a.isVisible()) {
            return;
        }
        out.add(a);
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }

    /** the actors with an ancestor of this class (simple name) */
    private static List<Actor> inside(List<Actor> actors, String className) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : actors) {
            for (Group p = a.getParent(); p != null; p = p.getParent()) {
                if (p.getClass().getSimpleName().equals(className)) {
                    out.add(a);
                    break;
                }
            }
        }
        return out;
    }

    private static List<StarRating> stars(List<Actor> actors) {
        List<StarRating> out = new ArrayList<>();
        for (Actor a : actors) {
            if (a instanceof StarRating) {
                out.add((StarRating) a);
            }
        }
        return out;
    }

    private static List<Label> labels(List<Actor> actors) {
        List<Label> out = new ArrayList<>();
        for (Actor a : actors) {
            if (a instanceof Label) {
                out.add((Label) a);
            }
        }
        return out;
    }

    /** at least {@code min} stars, each with its words on hover; {@code wordOnHover}: dense rows, the word in the tip */
    private static void expectStars(List<String> findings, String where, List<Actor> actors, int min,
            boolean wordOnHover) {
        List<StarRating> s = stars(actors);
        if (s.size() < min) {
            findings.add(where + ": " + s.size() + " star ratings, expected at least " + min);
        }
        for (StarRating r : s) {
            if (!hasTooltip(r)) {
                findings.add(where + ": stars without their words on hover");
                return;
            }
        }
    }

    private static void noFigure(List<String> findings, String where, List<Actor> actors) {
        for (Label l : labels(actors)) {
            String t = l.getText().toString();
            if (DECIMAL.matcher(t).find() && !t.contains(":")) { // a time "15:30" or a date is not a judgement
                findings.add(where + ": a figure shows: \"" + t + "\"");
            }
        }
    }

    /** an attribute's label ("Speed:") is never followed by a bare figure */
    private static void noAttributeFigure(List<String> findings, String where, List<Actor> actors) {
        Set<String> attributeLabels = new HashSet<>();
        for (Perception.Attr a : Perception.ATTRIBUTES) {
            attributeLabels.add(LanguageModLoader.format("label_with_colon", word("attr_" + a.id())));
        }
        for (Label l : labels(actors)) {
            if (!attributeLabels.contains(l.getText().toString()) || l.getParent() == null) {
                continue;
            }
            Group parent = l.getParent();
            int i = parent.getChildren().indexOf(l, true);
            Actor next = i + 1 < parent.getChildren().size ? parent.getChildren().get(i + 1) : null;
            if (next instanceof Label && WHOLE.matcher(((Label) next).getText().toString().trim()).matches()) {
                findings.add(where + ": " + l.getText() + " " + ((Label) next).getText());
            }
        }
    }

    private static void expectWords(List<String> findings, String where, List<Actor> actors, Set<String> words,
            int min) {
        int n = 0;
        for (Label l : labels(actors)) {
            if (words.contains(l.getText().toString().trim())) {
                n++;
            }
        }
        if (n < min) {
            findings.add(where + ": " + n + " judgement words shown, expected at least " + min);
        }
    }

    private static Set<String> bandWords() {
        Set<String> s = new HashSet<>();
        for (int i = 1; i <= 5; i++) {
            s.add(word("perceive_band_" + i));
        }
        return s;
    }

    private static Set<String> markWords() {
        Set<String> s = new HashSet<>();
        for (PlayerDetailData.MarkWord w : PlayerDetailData.MarkWord.values()) {
            s.add(word(w.key()));
        }
        return s;
    }

    private static String word(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static Match nextMatch(Club club) {
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theSaveIsPrestonsAutumn() {
        assertEquals("Preston North End", game.getCurrentClub().getName());
    }
}

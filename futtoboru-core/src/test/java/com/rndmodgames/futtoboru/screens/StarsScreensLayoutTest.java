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

    /**
     * STARS-02 (D46): the second batch: the preview's side strength (our view of each eleven, not the truth), the
     * condition, spirits and fan love of the squad list, the player detail's spirits, fan love and last-ratings
     * caption, the shortlist's club view, the Training screen's trainer and condition, the Committee's confidence and
     * the fit of an application: stars, with words, and no figure.
     */
    @Test
    void theSecondBatchJudgesInWordsAndStars() {
        Club mine = game.getCurrentClub();
        int squad = mine.getPlayers().size();
        List<String> findings = new ArrayList<>();
        // a candidate on the shortlist, and an application with its fit, for the two lists to show a row
        com.rndmodgames.futtoboru.data.Player listed = null;
        for (com.rndmodgames.futtoboru.data.recruitment.Candidate c : game.getCandidates()) {
            if (c != null && c.getPlayer() != null && c.getPlayer().getId() != null
                    && c.getPlayer().getPerson() != null) {
                listed = c.getPlayer();
                break;
            }
        }
        assertNotNull(listed, "a candidate in the pools");
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.add(game, mine, listed, game.getGameDate());
        com.rndmodgames.futtoboru.data.jobs.JobApplication applied = null;
        if (!game.getActiveJobOpenings().isEmpty()) {
            applied = new com.rndmodgames.futtoboru.data.jobs.JobApplication(game.getOwner(),
                    game.getActiveJobOpenings().get(0));
            applied.setId(Long.MAX_VALUE - 7);
            applied.setMatchPercentage(73);
            game.getAllApplications().add(applied);
        }
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        graphics.set(2560, 1440);
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(2560, 1440);
            screen.render(1 / 60f);

            // the match preview: 22 men and the two sides
            Match next = nextMatch(mine);
            assertNotNull(next, "Preston have a match to come");
            List<Actor> preview = open(screen, m -> m.showMatchPreview(next));
            expectStars(findings, "match preview", preview, 24, true);
            noFigure(findings, "match preview", preview);
            expectWords(findings, "match preview", preview, Set.of(word("preview_strength_weak"),
                    word("preview_strength_ordinary"), word("preview_strength_good"), word("preview_strength_strong"),
                    word("preview_strength_great"), word("perceive_no_opinion")), 2);

            // the squad list: thirteen attributes, condition, spirits and fan love a man
            List<Actor> shown = open(screen, m -> m.openMenuEntry(GameScreenId.MAIN_SQUAD));
            expectStars(findings, "squad", shown, 15 * squad, true);
            noFigure(findings, "squad", inside(shown, "PlayersListTable"));
            for (Label l : labels(inside(shown, "PlayersListTable"))) {
                if (l.getText().toString().matches("^[0-5]$")) {
                    findings.add("squad: a fan tier number shows: \"" + l.getText() + "\"");
                    break;
                }
            }

            // our own man: spirits and fan love with stars, the last ratings labelled in words
            List<Actor> detail = open(screen, m -> {
                m.setSelectedPlayer(mine.getPlayers().get(0));
                m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            });
            expectStars(findings, "player detail", detail, 2, false);
            noFigure(findings, "player detail", detail);
            boolean caption = labels(detail).stream().anyMatch(l -> l.getText().toString()
                    .equals(word("player_spark_none")) || l.getText().toString().contains(" ("));
            if (!caption) {
                findings.add("player detail: the last ratings have no words");
            }

            // the shortlist: the club view per area in words and stars
            List<Actor> shortlist = open(screen, m -> m.setActiveMainScreen(GameScreenId.SHORTLIST));
            expectStars(findings, "shortlist", shortlist, 3, false);
            noFigure(findings, "shortlist", shortlist);

            // Training: the trainer (if any) and the squad's condition
            List<Actor> training = open(screen, m -> m.setActiveMainScreen(GameScreenId.TRAINING));
            expectStars(findings, "training", training, 1, false);
            noFigure(findings, "training", training);

            // the Committee: the confidence chip and its stars
            List<Actor> committee = open(screen, m -> m.setActiveMainScreen(GameScreenId.COMMITTEE));
            expectStars(findings, "committee", committee, 1, false);

            // My applications: the fit in words and stars, never "73%"
            if (applied != null) {
                List<Actor> applications = open(screen, m -> m.setActiveMainScreen(GameScreenId.MY_APPLICATIONS));
                expectStars(findings, "my applications", applications, 1, false);
                expectWords(findings, "my applications", applications, Set.of(word("jobs_fit_4")), 1);
                for (Label l : labels(applications)) {
                    if (l.getText().toString().contains("%")) {
                        findings.add("my applications: a percentage shows: \"" + l.getText() + "\"");
                    }
                }
            }
        } finally {
            screen.dispose();
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.remove(game, mine, listed.getId());
            if (applied != null) {
                game.getAllApplications().remove(applied);
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    /**
     * STARS-03 (D46): clubs by hearsay on the job board and the club browser (a standing column: word and stars), and
     * the player detail's fan meter in words and stars, at both sizes: no figure, no percentage.
     */
    @Test
    void theThirdBatchJudgesInWordsAndStars() {
        Club mine = game.getCurrentClub();
        Set<String> standingWords = new HashSet<>();
        for (int i = 1; i <= 5; i++) {
            standingWords.add(word("club_standing_" + i));
        }
        standingWords.add(word("perceive_no_opinion"));
        Set<String> meterWords = new HashSet<>();
        meterWords.add(word("player_fan_meter_top"));
        for (int i = 1; i <= 5; i++) {
            for (int t = 0; t <= 5; t++) {
                meterWords.add(LanguageModLoader.format("player_fan_meter_" + i, word("fan_tier_" + t)));
            }
        }
        Set<Long> distinct = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null) {
                distinct.add(c.getId());
            }
        }
        // one opening on the board: another club's board post, vacated for the test and restored after
        Club advertiser = null;
        com.rndmodgames.futtoboru.data.Profession post = null;
        for (com.rndmodgames.futtoboru.data.Profession p : application.getSession().database().getProfessions()) {
            if (com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager.isBoardPost(p)) {
                post = p;
                break;
            }
        }
        assertNotNull(post, "a board post");
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId())) {
                advertiser = c;
                break;
            }
        }
        Long holder = advertiser.getStaff().remove(post.getId());
        com.rndmodgames.futtoboru.data.jobs.JobOpening opening = new com.rndmodgames.futtoboru.data.jobs.JobOpening(
                advertiser, post, game.getGameDate());
        opening.setId(Long.MAX_VALUE - 11);
        game.getActiveJobOpenings().add(opening);
        List<String> findings = new ArrayList<>();
        try {
            for (float[] size : SIZES) {
                thirdBatchAt(size, mine, standingWords, meterWords, distinct.size(), findings);
            }
        } finally {
            game.getActiveJobOpenings().remove(opening);
            if (holder != null) {
                advertiser.getStaff().put(post.getId(), holder);
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private void thirdBatchAt(float[] size, Club mine, Set<String> standingWords, Set<String> meterWords,
            int clubs, List<String> findings) {
        {
            String config = (int) size[2] + "x" + (int) size[3] + " ";
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            graphics.set((int) size[2], (int) size[3]);
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize((int) size[2], (int) size[3]);
                screen.render(1 / 60f);

                // the job board: a standing per opening
                List<Actor> board = open(screen, m -> m.setActiveMainScreen(GameScreenId.JOB_BOARD));
                long rows = labels(board).stream().filter(l -> "job-row".equals(l.getName())).count();
                assertTrue(rows > 0, "the opening is on the board");
                expectStars(findings, config + "job board", board, (int) rows, false);
                expectWords(findings, config + "job board", board, standingWords, (int) rows);
                noFigure(findings, config + "job board", board);
                noPercent(findings, config + "job board", board);

                // the club browser: a standing per club
                List<Actor> browser = open(screen, m -> m.setActiveMainScreen(GameScreenId.CLUB_BROWSER));
                expectStars(findings, config + "club browser", browser, clubs, false);
                expectWords(findings, config + "club browser", browser, standingWords, clubs);
                noFigure(findings, config + "club browser", browser);
                noPercent(findings, config + "club browser", browser);

                // the player detail: the fan meter in words and stars, never "37% of the way"
                List<Actor> detail = open(screen, m -> {
                    m.setSelectedPlayer(mine.getPlayers().get(0));
                    m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                });
                expectWords(findings, config + "player detail fan meter", detail, meterWords, 1);
                noPercent(findings, config + "player detail", detail);
            } finally {
                screen.dispose();
            }
        }
    }

    private static void noPercent(List<String> findings, String where, List<Actor> actors) {
        for (Label l : labels(actors)) {
            if (l.getText().toString().matches(".*\\d+\\s?%.*")) {
                findings.add(where + ": a percentage shows: \"" + l.getText() + "\"");
            }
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

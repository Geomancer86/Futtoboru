package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.FiguresMode;
import com.rndmodgames.futtoboru.tables.club.GroundRating;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;

/** STARS-04 (D46): the ground card (Club Info / Club Detail) judges the ground in words and stars in each figures mode. */
@Tag("slow")
class GroundStarsLayoutTest extends BaseTest {

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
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
    }

    @AfterAll
    static void restore() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
    }

    private static Club club(int capacity) {
        Club c = new Club();
        c.setName("Preston");
        Stadium s = new Stadium();
        s.setName("Deepdale");
        s.setDataId("deepdale");
        s.setCapacity(capacity);
        c.setStadium(s);
        return c;
    }

    private static Table card(Club club, Club observer) throws Exception {
        Method m = Class.forName("com.rndmodgames.futtoboru.tables.club.ClubFacts").getDeclaredMethod("stadiumCard",
                Club.class, Club.class);
        m.setAccessible(true);
        Table t = (Table) m.invoke(null, club, observer);
        t.pack();
        t.layout();
        return t;
    }

    private static void texts(Actor a, Set<String> out, int[] stars) {
        if (a instanceof Label l) {
            out.add(l.getText().toString());
        }
        if (a instanceof StarRating s && s.getPrefWidth() > 0f) {
            stars[0]++;
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                texts(c, out, stars);
            }
        }
    }

    @Test
    void theGroundCardJudgesInWordsStarsOrFigures() throws Exception {
        Club mine = club(10000);
        Club other = club(20000);
        other.getStadium().setDataId("wellington");
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
            Set<String> words = new HashSet<>();
            int[] stars = new int[1];
            texts(card(other, mine), words, stars);
            assertTrue(words.contains("Vast") || words.contains("Large"), "a word for the size: " + words);
            assertTrue(words.contains("not known"), "pitch and accommodation are not stored: " + words);
            assertTrue(words.stream().noneMatch(t -> t.contains("20,000") || t.contains("20000")), "no raw figure: " + words);
            assertTrue(stars[0] >= 1, "stars drawn for the size");

            GameOptions.setFiguresMode(FiguresMode.WORDS);
            words.clear();
            stars[0] = 0;
            texts(card(other, mine), words, stars);
            assertEquals(0, stars[0], "words only: no stars");
            assertTrue(words.stream().noneMatch(t -> t.contains("20")), "no figure in words mode: " + words);

            GameOptions.setFiguresMode(FiguresMode.FIGURES);
            words.clear();
            stars[0] = 0;
            texts(card(other, mine), words, stars);
            assertEquals(0, stars[0], "figures: the number, not stars");
            assertTrue(words.stream().anyMatch(t -> t.contains("20,000") || t.contains("20.000")), "the figure: " + words);
        }
    }

    /** WEAR-01 (D46): the pitch line is the turf's condition: a fresh ground reads Fine, a worn one a poorer word. */
    @Test
    void theGroundCardPitchLineFollowsTheTurfAtBothSizes() throws Exception {
        Club mine = club(10000);
        Club other = club(20000);
        other.getStadium().setDataId("wellington");
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
            other.getStadium().setTurf(null);
            Set<String> words = new HashSet<>();
            int[] stars = new int[1];
            texts(card(other, mine), words, stars);
            assertTrue(words.contains("Pitch") && words.contains("Fine"), "a fresh pitch is fine: " + words);
            for (int i = 0; i < 12; i++) {
                com.rndmodgames.futtoboru.engine.grounds.Turf.afterMatch(other.getStadium(),
                        com.rndmodgames.futtoboru.match.ecs.Surface.MUDDY, 1.0);
            }
            words.clear();
            Table t = card(other, mine);
            texts(t, words, stars);
            assertFalse(words.contains("Fine"), "a worn pitch is not fine: " + words);
            assertTrue(words.contains("Rough") || words.contains("Poor"), "a worn word: " + words);
            assertTrue(t.getPrefWidth() < size[0], "the card fits the window");
        }
    }

    @Test
    void textLinesFollowTheDialAndAGroundWithoutCapacityIsNotKnown() {
        Stadium s = club(10000).getStadium();
        GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
        String line = GroundRating.capacityText(s, null);
        assertTrue(line.contains("Sizeable") && line.contains("star"), line);
        GameOptions.setFiguresMode(FiguresMode.WORDS);
        assertEquals("Sizeable", GroundRating.capacityText(s, null));
        GameOptions.setFiguresMode(FiguresMode.FIGURES);
        assertTrue(GroundRating.capacityText(s, null).contains("10"));
        s.setCapacity(null);
        assertFalse(GroundRating.capacityText(s, null).matches(".*\\d.*"));
        assertEquals("not known", GroundRating.capacityText(s, null));
    }

    /** GRD-VIS: the ground card names each built work with its side, season and places, at both window sizes. */
    @Test
    void theGroundCardListsTheBuiltWorksWithTheirSide() throws Exception {
        Club mine = club(11500);
        com.rndmodgames.futtoboru.data.ClubCommittee committee = new com.rndmodgames.futtoboru.data.ClubCommittee();
        java.time.LocalDateTime on = java.time.LocalDateTime.of(1889, 8, 1, 4, 0);
        committee.getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(
                com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND, on.minusWeeks(10), on, 1000, 1500));
        mine.setCommittee(committee);
        mine.getStadium().getBuilt().add(new com.rndmodgames.futtoboru.data.GroundBuilt(
                com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND, "LEFT", 1889, 1500));
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            GameOptions.setFiguresMode(FiguresMode.FIGURES);
            Set<String> words = new HashSet<>();
            texts(card(mine, mine), words, new int[1]);
            assertTrue(words.stream().anyMatch(t -> t.contains("left end") && t.contains("1,500")),
                    "the built stand with its side and places: " + words);
        }
    }
}

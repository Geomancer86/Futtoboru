package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
import com.rndmodgames.futtoboru.tables.club.PitchText;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/** PITCH-01a: the ground card shows the pitch's size and slope in words, at 1280x720 and 2560x1440. */
class GroundPitchLayoutTest extends BaseTest {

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

    private static Club club(String groundId) {
        Club c = new Club();
        c.setName("Villa");
        Stadium s = new Stadium();
        s.setName("Ground");
        s.setDataId(groundId);
        s.setCapacity(20000);
        c.setStadium(s);
        return c;
    }

    private static Table card(Club club) throws Exception {
        Method m = Class.forName("com.rndmodgames.futtoboru.tables.club.ClubFacts").getDeclaredMethod("stadiumCard",
                Club.class, Club.class);
        m.setAccessible(true);
        Table t = (Table) m.invoke(null, club, club);
        t.pack();
        t.layout();
        return t;
    }

    private static void texts(Actor a, Set<String> out) {
        if (a instanceof Label l) {
            out.add(l.getText().toString());
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                texts(c, out);
            }
        }
    }

    @Test
    void theLineNamesSizeAndSlope() {
        assertEquals("110×72 yds, slopes to the country end", PitchText.line(club("wellington-road").getStadium()));
        assertEquals("110×72 yds, level", PitchText.line(club("anfield").getStadium()));
        assertNull(PitchText.line(club("not-a-ground").getStadium()));
        assertNull(PitchText.line((Stadium) null));
        assertNotNull(LanguageModLoader.getValue("ground_pitch_shape"));
    }

    @Test
    void theGroundCardShowsThePitchLineAtBothSizes() throws Exception {
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            Set<String> words = new HashSet<>();
            Table t = card(club("wellington-road"));
            texts(t, words);
            assertTrue(words.contains("110×72 yds, slopes to the country end"), "the size and slope: " + words);
            assertTrue(words.contains(LanguageModLoader.getValue("ground_pitch_shape")), "its label: " + words);
            assertTrue(t.getPrefWidth() < size[0], "the card fits the window");
            assertTrue(t.getPrefHeight() < size[1], "the card fits the window height");
            words.clear();
            texts(card(club("not-a-ground")), words);
            assertTrue(words.stream().noneMatch(w -> w.contains("yds")), "no pitch line without an entry: " + words);
        }
    }
}

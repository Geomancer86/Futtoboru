package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.travel.AirTravel;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.AirTravelLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * CONT-13 (D46 headless): the travel-choice letter before a continental away leg shows both departures with cost, days
 * away and freshness, the why line and the default; a choice greys its button and drops the default; once flown, one
 * line. It lays out inside 1280x720 and 960x540; other letters get no actions.
 */
class AirTravelLetterLayoutTest extends BaseTest {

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

    private static void texts(Actor a, List<String> out) {
        if (a instanceof Label l) {
            out.add(l.getText().toString());
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                texts(c, out);
            }
        }
    }

    private static String all(Actor a) {
        List<String> lines = new ArrayList<>();
        texts(a, lines);
        return String.join(" | ", lines);
    }

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        c.setStadium(new Stadium());
        c.setClubBalance(BigDecimal.valueOf(100));
        return c;
    }

    private SaveGame save;
    private Match tie;
    private Message letter;

    private void setUp() {
        save = new SaveGame();
        Club mine = club(1, "Liverpool");
        Club home = club(2, "Internazionale");
        save.getAllClubs().add(mine);
        save.getAllClubs().add(home);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        save.setOwner(owner);
        save.setGameDate(LocalDateTime.of(1965, 10, 1, 9, 0));
        tie = new Match();
        tie.setId(50L);
        tie.setHomeClubId(2L);
        tie.setAwayClubId(1L);
        tie.setMatchType(Match.CUP_MATCH);
        tie.setCompetitionKind(CompetitionKind.CONTINENTAL);
        tie.setMatchDateTime(LocalDateTime.of(1965, 10, 20, 19, 30));
        mine.getScheduledMatches().add(tie);
        letter = AirTravel.dated(save, tie, TravelRules.CODE);
        assertNotNull(letter);
    }

    private VisTable laidOut(int w, int h) {
        graphics.set(w, h);
        VisTable t = AirTravelLetterActions.of(save, letter, TravelRules.CODE, () -> {
        });
        assertNotNull(t, "the travel actions");
        t.pack();
        t.layout();
        assertTrue(t.getPrefWidth() > 0 && t.getPrefHeight() > 0);
        assertTrue(t.getPrefWidth() <= w, "fits the " + w + " window: " + t.getPrefWidth());
        assertTrue(t.getPrefHeight() <= h, "fits the " + h + " height: " + t.getPrefHeight());
        return t;
    }

    @Test
    void bothDeparturesWithWhyAndTheChoiceGreysItsButton() {
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            setUp();
            VisTable t = laidOut(size[0], size[1]);
            String text = all(t);
            assertTrue(text.contains("days away"), text);
            assertNotNull(t.findActor(AirTravelLetterActions.WHY_NAME));
            assertNotNull(t.findActor(AirTravelLetterActions.DEFAULT_NAME));
            Button early = t.findActor(AirTravelLetterActions.BUTTON_NAME + 2);
            assertNotNull(early);
            assertNotNull(t.findActor(AirTravelLetterActions.BUTTON_NAME + 1));
            early.toggle();
            assertEquals(AirTravel.Departure.TWO_DAYS_BEFORE.code(), tie.getAwayTravel());
            assertTrue(letter.getIsRead());
            VisTable again = laidOut(size[0], size[1]);
            Button chosen = again.findActor(AirTravelLetterActions.BUTTON_NAME + 2);
            assertTrue(chosen.isDisabled(), "the chosen departure is greyed");
            assertNull(again.findActor(AirTravelLetterActions.DEFAULT_NAME), "no default once chosen");
        }
    }

    @Test
    void onceFlownOneLineAndOtherLettersNothing() {
        setUp();
        AirTravel.choose(tie, AirTravel.Departure.DAY_BEFORE);
        tie.setAwayTravelPence(1000);
        VisTable t = laidOut(960, 540);
        assertNotNull(t.findActor(AirTravelLetterActions.DONE_NAME));
        assertNull(t.findActor(AirTravelLetterActions.BUTTON_NAME + 1));
        assertTrue(all(t).contains("Fly the day before"), all(t));
        Message other = new Message();
        other.setMessageType("OTHER");
        assertNull(AirTravelLetterActions.of(save, other, TravelRules.CODE, null));
    }
}

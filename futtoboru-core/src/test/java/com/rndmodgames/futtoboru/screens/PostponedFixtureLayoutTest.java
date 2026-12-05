package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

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
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;

/**
 * POST-01 (D46 headless): the Calendar's upcoming fixtures list shows a match put off by frost on its new day, with
 * "Rearranged (put off <day>: frost)"; a fixture never put off still reads "Fixed".
 */
class PostponedFixtureLayoutTest extends BaseTest {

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

    private static Match league(long id, Club home, Club away, LocalDate day) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void theUpcomingListShowsARearrangedMatchOnItsNewDay() throws Exception {
        SaveGame save = new SaveGame();
        Club mine = new Club("Preston North End");
        mine.setId(1L);
        mine.setShortName("Preston");
        Club other = new Club("Bolton Wanderers");
        other.setId(2L);
        other.setShortName("Bolton");
        save.getAllClubs().add(mine);
        save.getAllClubs().add(other);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        save.setOwner(owner);
        save.setGameDate(LocalDateTime.of(1889, 1, 13, 9, 0));

        Match putOff = league(10L, mine, other, LocalDate.of(1889, 1, 16));
        putOff.setPostponedFrom(LocalDateTime.of(1889, 1, 12, 15, 0));
        putOff.setPostponements(1);
        putOff.setPostponedWhy("frost");
        league(11L, other, mine, LocalDate.of(1889, 1, 26));

        Method m = Class.forName("com.rndmodgames.futtoboru.tables.schedule.MonthView").getDeclaredMethod(
                "upcomingCard", SaveGame.class, ShellSkin.class, Consumer.class);
        m.setAccessible(true);
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            Table card = (Table) m.invoke(null, save, null, null);
            card.pack();
            card.layout();
            List<String> lines = new ArrayList<>();
            texts(card, lines);
            String all = String.join(" | ", lines);
            String was = GameFormat.mediumDate(LocalDate.of(1889, 1, 12));
            assertTrue(lines.stream().anyMatch(s -> s.contains("Rearranged") && s.contains(was) && s.contains("frost")),
                    "the rearranged line: " + all);
            assertTrue(lines.stream().anyMatch(s -> s.contains("Fixed")), "the other fixture is fixed: " + all);
            int rearranged = -1;
            int fixed = -1;
            for (int i = 0; i < lines.size(); i++) {
                rearranged = rearranged < 0 && lines.get(i).contains("Rearranged") ? i : rearranged;
                fixed = fixed < 0 && lines.get(i).contains("Fixed") ? i : fixed;
            }
            assertTrue(rearranged < fixed, "the rearranged midweek match comes first, on its new day: " + all);
            assertTrue(card.getPrefWidth() > 0 && card.getPrefHeight() > 0);
        }
    }

    /** W-10b: a match put off after a death at a club says so, not "frost". */
    @Test
    void aMatchPutOffForADeathSaysWhy() throws Exception {
        SaveGame save = new SaveGame();
        Club mine = new Club("Preston North End");
        mine.setId(1L);
        mine.setShortName("Preston");
        Club other = new Club("Bolton Wanderers");
        other.setId(2L);
        other.setShortName("Bolton");
        save.getAllClubs().add(mine);
        save.getAllClubs().add(other);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        save.setOwner(owner);
        save.setGameDate(LocalDateTime.of(1889, 1, 13, 9, 0));
        Match putOff = league(10L, mine, other, LocalDate.of(1889, 1, 16));
        putOff.setPostponedFrom(LocalDateTime.of(1889, 1, 12, 15, 0));
        putOff.setPostponements(1);
        putOff.setPostponedWhy("bereavement");
        Method m = Class.forName("com.rndmodgames.futtoboru.tables.schedule.MonthView").getDeclaredMethod(
                "upcomingCard", SaveGame.class, ShellSkin.class, Consumer.class);
        m.setAccessible(true);
        for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set((int) size[0], (int) size[1]);
            Table card = (Table) m.invoke(null, save, null, null);
            card.pack();
            card.layout();
            List<String> lines = new ArrayList<>();
            texts(card, lines);
            assertTrue(lines.stream().anyMatch(s -> s.contains("Rearranged") && s.contains("a death at a club")),
                    String.join(" | ", lines));
            assertTrue(card.getPrefWidth() > 0 && card.getPrefHeight() > 0);
        }
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * CONT-07 (D46 headless): a continental tie in the Calendar's upcoming fixtures reads "Continental cup" with the
 * Continental badge (never "FA Cup" or the Cup badge), a domestic cup tie keeps its Cup badge, and the row with the
 * badge stays inside a narrow side column at 1280x720 and 960x540.
 */
class ContinentalFixtureLayoutTest extends BaseTest {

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

    private static Label find(Actor a, String text) {
        if (a instanceof Label l && l.getText().toString().equals(text)) {
            return l;
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                Label found = find(c, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Match cupTie(long id, Club home, Club away, LocalDate day, boolean continental) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.CUP_MATCH);
        m.setRound(1);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(19, 30));
        if (continental) {
            m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        }
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    private static SaveGame save() {
        SaveGame save = new SaveGame();
        Club mine = new Club("Liverpool");
        mine.setId(1L);
        mine.setShortName("Liverpool");
        Club other = new Club("Internazionale");
        other.setId(2L);
        other.setShortName("Inter");
        save.getAllClubs().add(mine);
        save.getAllClubs().add(other);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        save.setOwner(owner);
        save.setGameDate(LocalDateTime.of(1965, 9, 1, 9, 0));
        cupTie(10L, mine, other, LocalDate.of(1965, 9, 22), true);
        cupTie(11L, other, mine, LocalDate.of(1965, 10, 6), false);
        return save;
    }

    @Test
    void theContinentalTieShowsItsBadgeInsideANarrowColumn() throws Exception {
        Method m = Class.forName("com.rndmodgames.futtoboru.tables.schedule.MonthView").getDeclaredMethod(
                "upcomingCard", SaveGame.class, ShellSkin.class, Consumer.class);
        m.setAccessible(true);
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            graphics.set(size[0], size[1]);
            Table card = (Table) m.invoke(null, save(), null, null);
            float column = size[0] * 0.25f; // the calendar's side column
            card.setSize(column, card.getPrefHeight());
            card.validate();
            List<String> lines = new ArrayList<>();
            texts(card, lines);
            String all = String.join(" | ", lines);
            assertTrue(lines.stream().anyMatch(s -> s.contains("Continental cup")), "the kind line: " + all);
            assertTrue(lines.contains("Continental"), "the Continental badge: " + all);
            assertTrue(lines.contains("Cup"), "the domestic tie keeps its Cup badge: " + all);
            assertFalse(lines.stream().filter(s -> s.contains("FA Cup")).count() > 1,
                    "only the domestic tie reads FA Cup: " + all);

            Label badge = find(card, "Continental");
            assertNotNull(badge);
            Vector2 right = badge.localToActorCoordinates(card, new Vector2(badge.getWidth(), 0));
            assertTrue(right.x <= column + 0.5f,
                    size[0] + "x" + size[1] + ": the badge ends at " + right.x + " past the column " + column);
            assertTrue(badge.getWidth() > 0, "the badge word has room");
        }
    }
}

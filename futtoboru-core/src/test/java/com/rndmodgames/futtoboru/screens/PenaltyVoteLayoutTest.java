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
import org.junit.jupiter.api.Tag;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.era.PenaltyVote;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.PenaltyVoteActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * VOTE-91 (D46 headless): the penalty-kick letter's choice shows the "why" line, For / Against buttons that record the
 * position (the chosen one greyed) and the Standing; once decided it shows the outcome, and the result letter its
 * "why" line. It lays out at 1280x720 and 2560x1440; other letters get no actions.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PenaltyVoteLayoutTest extends BaseTest {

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

    private static SaveGame game(WorldMode mode) {
        SaveGame save = new SaveGame();
        Club mine = new Club("Preston North End");
        mine.setId(1L);
        mine.setClubBalance(BigDecimal.TEN);
        save.getAllClubs().add(mine);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        save.setOwner(owner);
        save.setGameStartDate(LocalDateTime.of(1890, 8, 1, 9, 0));
        save.setGameDate(LocalDateTime.of(1891, 3, 2, 9, 0));
        WorldOptions.recordWorldMode(save, mode);
        save.getDelegateBook().put("penalty-vote letter", "1891-03-02");
        save.getDelegateBook().put("penalty-vote clubs",
                "2:for:Bolton Wanderers:more of its men hurt than most|3:against:Aston Villa:near the top, resists a levelling rule");
        return save;
    }

    private static Message letter(String type) {
        Message m = new Message();
        m.setMessageType(type);
        m.setIsRead(false);
        return m;
    }

    private static VisTable laidOut(SaveGame save, Message m) {
        VisTable t = PenaltyVoteActions.of(save, m, () -> {
        });
        assertNotNull(t, "the penalty-vote actions");
        t.pack();
        t.layout();
        assertTrue(t.getPrefWidth() > 0 && t.getPrefHeight() > 0);
        assertTrue(t.getPrefWidth() <= 1280, "fits the 1280 window: " + t.getPrefWidth());
        return t;
    }

    private static String all(Actor a) {
        List<String> lines = new ArrayList<>();
        texts(a, lines);
        return String.join(" | ", lines);
    }

    @Test
    void theChoiceShowsWhyAndRecordsThePosition() {
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set(size[0], size[1]);
            SaveGame save = game(WorldMode.LIVING_HISTORY);
            Message m = letter(PenaltyVote.MSG_LETTER);
            VisTable t = laidOut(save, m);
            String text = all(t);
            assertTrue(text.contains("1 lean for the kick and 1 against"), text);
            assertNotNull(t.findActor(PenaltyVoteActions.WHY_NAME));
            Button against = t.findActor(PenaltyVoteActions.CHOICE_NAME + Delegate.Choice.AGAINST.name());
            assertNotNull(against);
            assertNotNull(t.findActor(PenaltyVoteActions.CHOICE_NAME + Delegate.Choice.FOR.name()));
            against.toggle();
            assertEquals(Delegate.Choice.AGAINST, PenaltyVote.choice(save));
            assertTrue(m.getIsRead());
            VisTable again = laidOut(save, m);
            Button chosen = again.findActor(PenaltyVoteActions.CHOICE_NAME + Delegate.Choice.AGAINST.name());
            assertTrue(chosen.isDisabled(), "the chosen position is greyed");
        }
    }

    @Test
    void historicalWhyLineSaysTheDecisionIsHistory() {
        graphics.set(1280, 720);
        String text = all(laidOut(game(WorldMode.HISTORICAL), letter(PenaltyVote.MSG_LETTER)));
        assertTrue(text.contains("history"), text);
    }

    @Test
    void decidedLetterShowsTheOutcomeAndTheResultItsWhy() {
        graphics.set(1280, 720);
        SaveGame save = game(WorldMode.LIVING_HISTORY);
        PenaltyVote.choose(save, Delegate.Choice.FOR);
        save.getDelegateBook().put("penalty-vote result", PenaltyVote.Outcome.FAILED.name());
        VisTable t = laidOut(save, letter(PenaltyVote.MSG_LETTER));
        assertNull(t.findActor(PenaltyVoteActions.CHOICE_NAME + Delegate.Choice.FOR.name()), "no buttons once decided");
        assertTrue(all(t).contains("put the kick off another year"), all(t));
        String why = all(laidOut(save, letter(PenaltyVote.MSG_RESULT)));
        assertTrue(why.startsWith("Why:") && why.contains("You spoke for the kick."), why);
        assertNull(PenaltyVoteActions.of(save, letter("OTHER"), null), "other letters get no actions");
    }
}

package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.ExpansionCampaign;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.ExpansionCampaignActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ELECT-92 (D46 headless): the canvass letter shows the likely votes, one button per act with its why line (a taken act
 * greyed); the ballot letter one Back button per candidate (three at most, then the rest greyed). Both lay out at
 * 1280x720 and 2560x1440; other letters get no actions.
 */
class ExpansionCampaignLayoutTest extends BaseTest {

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static final LocalDate DAY = LocalDate.of(1892, 3, 23);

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

    private static final class Inbox extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Inbox() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private SaveGame save;
    private List<Club> members;
    private List<Club> outsiders;

    private Message letter(long ownId) {
        save = new SaveGame();
        save.setGameStartDate(LocalDateTime.of(1891, 8, 1, 9, 0));
        save.setGameDate(DAY.atTime(9, 0));
        WorldOptions.recordWorldMode(save, WorldMode.LIVING_HISTORY);
        members = new ArrayList<>();
        outsiders = new ArrayList<>();
        for (long i = 1; i <= 14; i++) {
            Club c = new Club("Member Club " + i);
            c.setId(i);
            c.setClubBalance(new BigDecimal("500"));
            members.add(c);
        }
        for (long i = 21; i <= 32; i++) {
            Club c = new Club("Alliance Club " + i);
            c.setId(i);
            c.setClubBalance(new BigDecimal("300"));
            outsiders.add(c);
        }
        List<Club> all = new ArrayList<>(members);
        all.addAll(outsiders);
        save.setAllClubs(all);
        Person owner = new Person();
        owner.setCurrentClubId(ownId);
        save.setOwner(owner);
        Inbox inbox = new Inbox();
        ExpansionCampaign.daily(save, DAY, RandomSource.seeded(5), inbox, this::field);
        assertEquals(1, inbox.got.size());
        return inbox.got.get(0);
    }

    private ExpansionCampaign.Field field() {
        return new ExpansionCampaign.Field(10, 6, 12, outsiders, members, members.subList(10, 14),
                c -> c.getId() <= 14 ? 0.5 : 0.9 - 0.05 * (c.getId() - 21));
    }

    private VisTable laidOut(Message m) {
        VisTable t = ExpansionCampaignActions.of(save, m, this::field, () -> {
        });
        assertNotNull(t);
        t.pack();
        t.layout();
        assertTrue(t.getPrefWidth() > 0 && t.getPrefHeight() > 0);
        assertTrue(t.getPrefWidth() <= 1280, "fits the 1280 window: " + t.getPrefWidth());
        return t;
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

    @Test
    void canvassShowsTheOutlookAndTakesAnAct() {
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            graphics.set(size[0], size[1]);
            Message m = letter(30);
            VisTable t = laidOut(m);
            assertNotNull(t.findActor(ExpansionCampaignActions.OUTLOOK_NAME));
            String text = all(t);
            assertTrue(text.contains("votes in the first ballot") && text.contains("Why:"), text);
            Button visits = t.findActor(ExpansionCampaignActions.ACT_NAME + ExpansionCampaign.VISITS);
            assertNotNull(visits);
            assertFalse(visits.isDisabled());
            visits.toggle();
            assertTrue(ExpansionCampaign.actsOf(save, 30L).contains(ExpansionCampaign.VISITS));
            assertTrue(m.getIsRead());
            VisTable again = laidOut(m);
            Button done = again.findActor(ExpansionCampaignActions.ACT_NAME + ExpansionCampaign.VISITS);
            assertTrue(done.isDisabled(), "a taken act is greyed");
            assertTrue(all(again).contains("Members visited"), all(again));
        }
    }

    @Test
    void ballotBacksThreeThenGreysTheRest() {
        graphics.set(1280, 720);
        Message m = letter(2);
        VisTable t = laidOut(m);
        List<ExpansionCampaign.Candidate> list = ExpansionCampaign.candidatesOf(save, m);
        assertEquals(8, list.size());
        for (int i = 0; i < 3; i++) {
            Button b = laidOut(m).findActor(ExpansionCampaignActions.BACK_NAME + list.get(i).clubId());
            b.toggle();
        }
        assertEquals(3, ExpansionCampaign.backed(save).size());
        VisTable after = laidOut(m);
        Button fourth = after.findActor(ExpansionCampaignActions.BACK_NAME + list.get(3).clubId());
        assertTrue(fourth.isDisabled(), "three at most");
        assertTrue(all(after).contains("Withdraw"), all(after));
        assertTrue(all(t).contains("Alliance Club 21"), all(t));
        assertNull(ExpansionCampaignActions.of(save, new Message(), null, null), "other letters get no actions");
    }
}

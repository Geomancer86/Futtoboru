package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.club.ClubFrontPage;
import com.rndmodgames.futtoboru.tables.inbox.DelegateLetterActions;

/**
 * W-13 (D46): headless on the v0.6.1 autumn save. The delegate's letter shows each motion's words + stars with For /
 * Against / Abstain buttons that record the answer; in Living History it also offers the laws that may be tabled, and a
 * click tables one; in Historical it is ceremonial (no tabling, a note says so); the club page shows the Standing in
 * words and stars. Everything fits the 1280x720 window.
 */
@Tag("slow")
class DelegateLetterLayoutTest extends SaveScreenHarness {

    private static final String LAW = "fa-test-law";

    private static EraProfile era(String pressure, String effective) throws IOException {
        String ev = "{\"id\":\"" + LAW + "\",\"kind\":\"rule\",\"authority\":\"fa\",\"announced\":\"1892-06-01\","
                + "\"effective\":\"" + effective + "\",\"effects\":[],\"message\":{\"key\":\"era.test\"},"
                + "\"confidence\":\"placeholder\",\"activation\":\"V\",\"pressure\":\"" + pressure + "\",\"coded\":true}";
        try (InputStream in = DelegateLetterLayoutTest.class.getClassLoader()
                .getResourceAsStream("gamedata/core/era/baseline.json")) {
            return EraProfile.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), List.of("[" + ev + "]"));
        }
    }

    private static LivingHistoryData data() {
        LivingHistoryData d = LivingHistoryData.loadDefault();
        return new LivingHistoryData(Map.of("fa", d.body("fa")), d.constants());
    }

    private static Message letter() {
        Message m = new Message();
        m.setMessageType(Delegate.MSG_BRIEF);
        m.setActionData("fa|1889");
        m.setIsRead(false);
        return m;
    }

    private void place(VisTable actions) {
        stage().addActor(actions);
        actions.pack();
        actions.setPosition(20, 20);
        frame();
    }

    private Button find(VisTable t, String name) {
        Actor a = t.findActor(name);
        assertNotNull(a, name + " in the letter");
        return (Button) a;
    }

    @Test
    void aHistoricalLetterIsCeremonialAndTheVoteIsRecorded() throws IOException {
        EraProfile era = era("crowd-safety", "1889-09-01");
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        openScreen(1280, 720);
        Delegate.Brief b = Delegate.brief(game, data(), era, "fa", 1889);
        assertNotNull(b, "the club has a seat at the FA");
        assertTrue(b.ceremonial());
        VisTable actions = DelegateLetterActions.of(game, letter(), b, () -> {
        });
        place(actions);
        assertNull(actions.findActor(DelegateLetterActions.TABLE_BUTTON_NAME + LAW), "no tabling in Historical");
        for (Delegate.Choice c : Delegate.Choice.values()) {
            assertNotNull(actions.findActor(DelegateLetterActions.VOTE_NAME + LAW + "-" + c.name()), c + " is offered");
        }
        press(find(actions, DelegateLetterActions.VOTE_NAME + LAW + "-" + Delegate.Choice.FOR.name()));
        assertEquals(Delegate.Choice.FOR, Delegate.choice(game, "fa", 1889, LAW));
        assertSound("the delegate's letter, Historical");
    }

    @Test
    void aLivingLetterOffersTablingAndAClickTablesTheMotion() throws IOException {
        EraProfile era = era("solvency", "1892-09-01");
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.getEraSchedule().clear();
        Meetings.ensureSeeded(game, era, data());
        openScreen(1280, 720);
        Delegate.Brief b = Delegate.brief(game, data(), era, "fa", 1889);
        assertNotNull(b);
        assertEquals(List.of(), b.motions().stream().map(Delegate.Item::eventId).toList(), "nothing formed yet");
        assertEquals(LAW, b.tableable().get(0).eventId());
        VisTable actions = DelegateLetterActions.of(game, letter(), b, () -> {
        });
        place(actions);
        Button table = find(actions, DelegateLetterActions.TABLE_BUTTON_NAME + LAW);
        assertNotNull(actions.findActor(DelegateLetterActions.STANDING_NAME), "the Standing line");
        assertSound("the delegate's letter, Living");
        press(table);
        assertEquals(LAW, Delegate.tabledEvent(game, 1889));
        assertEquals(LocalDate.of(1889, 6, 1), data().body("fa").meeting(1889));
    }

    @Test
    void theClubPageShowsTheStandingInWordsAndStars() {
        game.setDelegateStanding(70);
        openScreen(1280, 720);
        screen.menuManager.setSelectedClubForDetail(game.getCurrentClub());
        open(GameScreenId.CLUB_DETAIL);
        assertNotNull(find(ClubFrontPage.DELEGATE_STANDING_NAME), "the Standing row");
        assertTrue(text(stage().getRoot()).contains("Respected"), text(stage().getRoot()));
        assertSound("the club page with a Standing");
    }
}

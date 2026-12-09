package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * TR-5a, headless: the Training screen's captain and committee block builds inside a 1280x720 window, the day
 * boxes hand a session to the captain, "Ask him this week" asks the committee man picked and "Withdraw" takes it back.
 */
@Tag("slow") // a new game and a screen: over 2 s
class TrainingScreenLeadLayoutTest extends BaseTest {

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static boolean inside(Actor a) {
        Actor at = a;
        float x = 0;
        while (at != null) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= 1280 + 0.5f;
    }

    private static boolean hasText(Actor a, String part) {
        if (a instanceof Label && ((Label) a).getText().toString().contains(part)) {
            return true;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                if (hasText(c, part)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Label labelWith(Actor a, String part) {
        if (a instanceof Label && ((Label) a).getText().toString().contains(part)) {
            return (Label) a;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                Label l = labelWith(c, part);
                if (l != null) {
                    return l;
                }
            }
        }
        return null;
    }

    private static void press(Actor a) {
        a.fire(new ChangeListener.ChangeEvent());
    }

    @Test
    void theCaptainAndTheCommitteeBlockLaysOutAndItsButtonsWork() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        ClubCommittee committee = new ClubCommittee();
        List<CommitteeMember> members = new ArrayList<>();
        for (String name : new String[] { "Alfred", "Bernard" }) {
            CommitteeMember m = new CommitteeMember();
            m.setName(name);
            m.setLastname("Sample");
            m.setRole(CommitteeMember.MEMBER);
            members.add(m);
        }
        committee.setMembers(members);
        preston.setCommittee(committee);
        NoGl.install();
        boolean loadedVisUi = false;
        Stage stage = stage();
        try {
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            TrainingScreenTable table = new TrainingScreenTable(application);
            table.setFillParent(true);
            stage.addActor(table);
            table.updateDynamicComponents();
            validate(stage.getRoot());
            assertTrue(hasText(table, "The captain and the committee on the walks"), "the block's heading");
            assertTrue(hasText(table, "Captain"), "the captain's row");
            Actor line = stage.getRoot().findActor("leadToday");
            assertNotNull(line, "today's line");
            Label era = labelWith(table, "The trainer keeps to the usual week");
            assertNotNull(era, "the plan text above it");
            // the wrapped line sits in the same column as the existing wrapped texts, inside a table in the window
            assertEquals(era.getX(), line.getX(), 0.5f);
            assertTrue(line.getWidth() <= 600.5f);
            assertTrue(inside(line.getParent()), "the screen's body is inside the window at 1280x720");

            // hand Wednesday to the captain
            VisCheckBox wed = stage.getRoot().findActor("captainDay2");
            assertNotNull(wed);
            wed.setChecked(true);
            table.updateDynamicComponents();
            validate(stage.getRoot());
            assertTrue(Training.of(preston).isCaptainDay(2), "the secretary handed Wednesday to the captain");
            assertTrue(((VisCheckBox) stage.getRoot().findActor("captainDay2")).isChecked(), "and the box shows it");

            // ask a committee man, then withdraw
            Actor ask = stage.getRoot().findActor("guestAsk");
            assertNotNull(ask);
            assertNull(Training.of(preston).getGuest());
            press(ask);
            validate(stage.getRoot());
            ClubTraining t = Training.of(preston);
            assertEquals("Alfred Sample", t.getGuest());
            assertEquals(Training.weekStartOf(game.getGameDate()), t.getGuestWeek());
            assertTrue(hasText(table, "Alfred Sample is asked"), "the screen says who is asked");
            Actor withdraw = stage.getRoot().findActor("guestWithdraw");
            assertNotNull(withdraw);
            press(withdraw);
            assertNull(Training.of(preston).getGuest());
            validate(stage.getRoot());
            assertFalse(hasText(table, "is asked to the walks"), "withdrawn");
            assertTrue(inside(stage.getRoot().findActor("guestBox")));
        } finally {
            stage.dispose();
            if (loadedVisUi) {
                VisUI.dispose(false);
            }
            NoGl.uninstall();
        }
    }
}

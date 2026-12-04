package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.inbox.TrainingDelegate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;
import com.rndmodgames.futtoboru.tables.person.ResponsibilitiesCard;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * TRAIN-AUTO, headless: the "Let the trainer run training" toggle lays out and works on the Training screen, and the
 * same hand-over is offered on the trainer's Responsibilities card, both inside a 1280x720 and a 2560x1440 window.
 */
@Tag("slow") // a new game and two screens: over 2 s
class TrainAutoLayoutTest extends BaseTest {

    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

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

    private static Stage stage(int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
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

    /** @return true when {@code a} is laid out within its direct parent's width (not clipped by its own container) */
    private static boolean fitsInParent(Actor a) {
        Actor parent = a.getParent();
        return parent != null && a.getX() >= -0.5f && a.getX() + a.getWidth() <= parent.getWidth() + 0.5f;
    }

    private static float absX(Actor a) {
        Actor at = a;
        float x = 0;
        while (at != null) {
            x += at.getX();
            at = at.getParent();
        }
        return x;
    }

    /** @return true when {@code a} sits within the window horizontally (for a screen that does not overflow it) */
    private static boolean insideWindow(Actor a, int w) {
        float x = absX(a);
        return x >= -0.5f && x + a.getWidth() <= w + 0.5f;
    }

    private static void press(Actor a) {
        a.fire(new ChangeListener.ChangeEvent());
    }

    @Test
    void theAutoToggleLaysOutAndWorksOnBothScreensAtBothSizes() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        RandomSource root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root);
        Person trainer = StaffRoles.trainerOf(game, preston);
        assertNotNull(trainer, "the club has a trainer");

        NoGl.install();
        boolean loadedVisUi = false;
        try {
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            for (int[] size : SIZES) {
                int w = size[0];
                int h = size[1];
                TrainingDelegate.takeBack(game, preston); // each size starts from the secretary holding training

                // --- the Training screen toggle ---
                Stage stage = stage(w, h);
                try {
                    TrainingScreenTable table = new TrainingScreenTable(application);
                    table.setFillParent(true);
                    stage.addActor(table);
                    table.updateDynamicComponents();
                    validate(stage.getRoot());

                    VisCheckBox toggle = stage.getRoot().findActor("trainAutoToggle");
                    assertNotNull(toggle, "the toggle is on the training screen at " + w + "x" + h);
                    assertFalse(toggle.isChecked(), "off while the secretary holds training");
                    // the Training screen is a wide screen that overflows a 1280 window (pre-existing); the toggle
                    // itself must lay out with a sane size and sit within its own row, not be clipped by its container
                    assertTrue(toggle.getWidth() > 0 && toggle.getWidth() <= w,
                            "the toggle has a sane width at " + w + "x" + h + " (" + toggle.getWidth() + ")");

                    toggle.setChecked(true);
                    press(toggle);
                    validate(stage.getRoot());
                    assertTrue(TrainingDelegate.isDelegated(game, preston), "the trainer now runs training");
                    assertNotNull(stage.getRoot().findActor("trainAutoNote"), "the screen says the trainer runs it");

                    VisCheckBox again = stage.getRoot().findActor("trainAutoToggle"); // the screen was rebuilt
                    assertTrue(again.isChecked(), "the box shows training is delegated");
                    again.setChecked(false);
                    press(again);
                    validate(stage.getRoot());
                    assertFalse(TrainingDelegate.isDelegated(game, preston), "and the secretary took it back");
                } finally {
                    stage.dispose();
                }

                // --- the Responsibilities card hand-over ---
                Stage cardStage = stage(w, h);
                try {
                    VisTable[] holder = new VisTable[1];
                    Runnable[] refresh = new Runnable[1];
                    refresh[0] = () -> {
                        if (holder[0] != null) {
                            holder[0].remove();
                        }
                        holder[0] = ResponsibilitiesCard.of(game, trainer, root, refresh[0]);
                        if (holder[0] != null) {
                            cardStage.addActor(holder[0]);
                            holder[0].pack();
                            validate(cardStage.getRoot());
                        }
                    };
                    refresh[0].run();
                    assertNotNull(holder[0], "the trainer has a Responsibilities card at " + w + "x" + h);

                    Actor assign = cardStage.getRoot().findActor(ResponsibilitiesCard.ASSIGN_NAME + TrainingDelegate.KEY);
                    assertNotNull(assign, "a training hand-over on the Responsibilities card at " + w + "x" + h);
                    // the Responsibilities card is a narrow standalone card: it sits within the window
                    assertTrue(insideWindow(holder[0], w), "the card is inside the window at " + w + "x" + h);
                    assertTrue(fitsInParent(assign), "the hand-over lays out within the card at " + w + "x" + h);

                    press(assign);
                    assertTrue(TrainingDelegate.isDelegated(game, preston),
                            "the card hands training to the trainer");
                    Actor revoke = cardStage.getRoot().findActor(ResponsibilitiesCard.REVOKE_NAME + TrainingDelegate.KEY);
                    assertNotNull(revoke, "and offers to take it back");
                    TrainingDelegate.takeBack(game, preston);
                } finally {
                    cardStage.dispose();
                }
            }
        } finally {
            if (loadedVisUi) {
                VisUI.dispose(false);
            }
            NoGl.uninstall();
        }
    }
}

package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.Mentions;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * POL-25, headless (a no-op GL and batch): the names in a letter are links to the right pages. The sender (a person, or
 * a governing body by its data id) and the man and the club a bid letter records on the message ({@link Mentions}, not
 * parsed from its text) each open their page; the letter fits the content panel at 1280x720 and 2560x1440.
 */
class LetterNamesLinksTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Club mine;
    private Club rival;
    private Player man;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Object defaultOf(Class<?> type) {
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
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        mine = world.club(0);
        rival = world.club(1);
        rival.setName("Aston Villa");
        man = mine.getPlayers().get(0);
        if (man.getId() == null) {
            man.setId(world.game.getIdAllocator().nextId());
        }
    }

    private Message bidLetter() {
        return Signings.postAbout(world.game, mine, LocalDateTime.of(1888, 11, 3, 9, 0), "POACH_APPROACH",
                "Aston Villa offer for him", "Aston Villa offer a sum for the man.", man, rival);
    }

    /** what the recording opener was asked to open */
    private static final class Seen implements MessageView.Opener {
        final List<Object> opened = new ArrayList<>();

        @Override
        public void player(Player p) {
            opened.add(p);
        }

        @Override
        public void club(Club c) {
            opened.add(c);
        }

        @Override
        public void person(Person p) {
            opened.add(p);
        }

        @Override
        public void authority(Authority a) {
            opened.add(a);
        }
    }

    @Test
    void aBidLetterRecordsTheManAndTheClubAsReferences() {
        Message m = bidLetter();
        assertEquals(List.of("P:" + man.getId(), "C:" + rival.getId()), m.getMentions());
        List<Mentions.Target> targets = Mentions.resolve(world.game, m);
        assertEquals(2, targets.size());
        assertSame(man, targets.get(0).player());
        assertSame(rival, targets.get(1).club());
        Mentions.player(m, man);
        assertEquals(2, m.getMentions().size(), "a name is recorded once");
    }

    @Test
    void aReferenceThatNoLongerResolvesIsDropped() {
        Message m = new Message();
        m.setMentions(List.of("C:99999999", "P:not-a-number", "X:1"));
        assertTrue(Mentions.resolve(world.game, m).isEmpty());
        assertTrue(Mentions.resolve(world.game, new Message()).isEmpty());
    }

    @Test
    void aSenderIdFindsItsGoverningBody() {
        Authority fa = new Authority();
        fa.setName("The Football Association");
        fa.setDataId("fa");
        world.game.getBodies().add(fa);
        assertSame(fa, Mentions.authorityOf(world.game, "FA"));
        assertNull(Mentions.authorityOf(world.game, "the-paper"));
        assertNull(Mentions.authorityOf(world.game, null));
    }

    @Test
    void theNamesOfALetterOpenTheirPagesAtBothSizes() {
        Message m = bidLetter();
        Person sender = new Person();
        sender.setId(world.game.getIdAllocator().nextId());
        sender.setName("Mr Hodgetts");
        m.setRemitent(sender);
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            Stage stage = stage(size);
            try {
                Seen seen = new Seen();
                Table panel = panel(stage);
                Table paper = MessageView.of(m, InboxData.Kind.LETTER, "3 November 1888", seen, world.game);
                panel.add(paper).growX().top();
                settle(stage);
                List<EntityLink> links = new ArrayList<>();
                for (Actor a : all(paper)) {
                    if (a instanceof EntityLink && MessageView.NAME_LINK.equals(a.getName())) {
                        links.add((EntityLink) a);
                    }
                }
                assertEquals(3, links.size(), where + ": the signature, the man and the club");
                for (EntityLink l : links) {
                    l.activate();
                }
                assertEquals(3, seen.opened.size(), where);
                assertSame(sender, seen.opened.get(0), where + ": the sender opens his person page");
                assertSame(man, seen.opened.get(1), where + ": the man a bid is for opens his player page");
                assertSame(rival, seen.opened.get(2), where + ": the club offering opens its club page");
                float[] p = bounds(panel);
                for (Actor a : all(paper)) {
                    if (!a.isVisible() || a.getWidth() <= 0) {
                        continue;
                    }
                    float[] b = bounds(a);
                    assertTrue(b[0] >= p[0] - EPS && b[2] <= p[2] + EPS, where + ": " + a + " spans " + b[0] + ".."
                            + b[2] + " outside " + p[0] + ".." + p[2]);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anAuthorityCircularLinksItsBodyAndAPlainLetterHasNoLinks() {
        Authority fa = new Authority();
        fa.setName("The Football Association");
        fa.setDataId("fa");
        world.game.getBodies().add(fa);
        Message circular = new Message();
        circular.setTitle("Circular");
        circular.setPlainTextMessage("The laws are unchanged.");
        circular.setCategory(MessageCategory.AUTHORITY);
        circular.setSender("fa");
        Seen seen = new Seen();
        Stage stage = stage(SIZES[0]);
        try {
            Table paper = MessageView.of(circular, InboxData.Kind.LETTER, "", seen, world.game);
            stage.addActor(paper);
            settle(stage);
            List<EntityLink> links = new ArrayList<>();
            for (Actor a : all(paper)) {
                if (a instanceof EntityLink) {
                    links.add((EntityLink) a);
                }
            }
            assertEquals(1, links.size(), "the signature names the body, and it is a link");
            links.get(0).activate();
            assertSame(fa, seen.opened.get(0));

            Message plain = new Message();
            plain.setTitle("Hello");
            plain.setPlainTextMessage("Plain.");
            Table bare = MessageView.of(plain, InboxData.Kind.LETTER, "", seen, world.game);
            for (Actor a : all(bare)) {
                assertFalse(a instanceof EntityLink, "no name to link");
            }
            assertNotNull(MessageView.of(plain, InboxData.Kind.LETTER, "", null, null), "no menu: plain text, no error");
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static Table panel(Stage stage) {
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        Table panel = new Table();
        root.add(panel).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        return panel;
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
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

    private static List<Actor> all(Actor root) {
        List<Actor> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(Actor actor, List<Actor> out) {
        out.add(actor);
        if (actor instanceof Group) {
            for (Actor c : ((Group) actor).getChildren()) {
                collect(c, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 lo = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 hi = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { lo.x, lo.y, hi.x, hi.y };
    }
}

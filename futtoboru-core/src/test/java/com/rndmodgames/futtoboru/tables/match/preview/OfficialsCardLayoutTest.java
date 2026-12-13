package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REF-01, headless (a no-op GL and batch): the match preview's officials card in the game's content panel at
 * 1280x720 and 2560x1440 (UI scale 1 and 2): a heading, the referee and both clubs' umpires, each with his name, his
 * manner, stars and his eye; our committee man marked as ours; the card inside the panel; no raw key.
 */
class OfficialsCardLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };
    private static final Pattern RAW = Pattern.compile("[a-z]+_[a-z_0-9]+|\\{\\d\\}");

    private static boolean loadedVisUi;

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

    @Test
    void theCardShowsTheThreeOfficialsInWordsAndStarsAndFits() {
        GameOptions.reset();
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setName("Preston North End Football and Athletic Club"); // a long name in the umpire's label
        away.setName("Everton");
        ClubCommittee committee = new ClubCommittee();
        CommitteeMember man = new CommitteeMember();
        man.setName("Robert");
        man.setLastname("Holmes");
        man.setRole(CommitteeMember.MEMBER);
        committee.getMembers().add(man);
        home.setCommittee(committee);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        MatchOfficials.Crew crew = MatchOfficials.of(world.game, match);

        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                VisTable card = OfficialsCard.card(world.game, match);
                Table panel = panel(stage);
                panel.add(card).center().top();
                settle(stage);
                String all = text(card);
                assertTrue(all.contains(LanguageModLoader.getValue("official_heading")), where);
                assertTrue(all.contains(crew.referee().name()) && all.contains(crew.referee().town()), where + ": " + all);
                assertTrue(all.contains("R. Holmes"), where + ": our committee man stands for us: " + all);
                assertTrue(all.contains(LanguageModLoader.getValue("official_umpire_own")), where);
                assertTrue(all.contains(crew.awayUmpire().name()), where);
                // POL-25: an official has no page, so his name carries a hover card (name, town, matches this season)
                List<Actor> nameLabels = named(card, OfficialsCard.NAME_LABEL);
                assertEquals(3, nameLabels.size(), where);
                for (Actor n : nameLabels) {
                    boolean tip = false;
                    for (com.badlogic.gdx.scenes.scene2d.EventListener l : n.getListeners()) {
                        tip |= l.getClass().getName().contains("Tooltip");
                    }
                    assertTrue(tip, where + ": a hover card on " + n);
                }
                assertTrue(OfficialsCard.cardText(crew.referee(), 3).contains(crew.referee().town()), where);
                assertTrue(OfficialsCard.cardText(crew.referee(), 3).contains("3"), where);
                assertFalse(OfficialsCard.cardText(crew.awayUmpire(), 0).contains("null"), where);
                List<Actor> lines = named(card, OfficialsCard.LINE_NAME);
                assertEquals(3, lines.size(), where);
                for (Actor l : lines) {
                    assertEquals(1, collect(l, StarRating.class).size(), where + ": stars on each line");
                }
                StarRating own = collect(lines.get(1), StarRating.class).get(0);
                assertTrue(own.rating().exact(), where + ": our own umpire is known exactly");
                for (Label l : collect(card, Label.class)) {
                    assertFalse(RAW.matcher(l.getText().toString()).find(), where + ": raw key " + l.getText());
                }
                float[] p = bounds(panel);
                for (Actor a : collect(card, Actor.class)) {
                    if (!a.isVisible() || a.getWidth() <= 0) {
                        continue;
                    }
                    float[] b = bounds(a);
                    assertTrue(b[0] >= p[0] - EPS && b[2] <= p[2] + EPS, where + ": " + a + " spans " + b[0] + ".."
                            + b[2] + " outside " + p[0] + ".." + p[2]);
                }
                assertTrue(((Layout) card).getPrefWidth() <= p[2] - p[0] + EPS, where + ": the card is too wide");
            } finally {
                stage.dispose();
            }
        }
    }

    /** MATCHREV-05: in 1965 the linesmen are neutral, so the preview card and the result's facts name no club for them. */
    @Test
    void the1965CardReadsNeutral() {
        GameOptions.reset();
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setName("Manchester United");
        away.setName("Liverpool");
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 8, 28, 15, 0));
        MatchOfficials.Crew crew = MatchOfficials.of(world.game, match);
        assertTrue(crew.neutral());
        Stage stage = stage(SIZES[0]);
        try {
            VisTable card = OfficialsCard.card(world.game, match);
            panel(stage).add(card).center().top();
            settle(stage);
            String all = text(card);
            assertTrue(all.contains("First linesman") && all.contains("Second linesman"), all);
            assertFalse(all.contains("Liverpool") || all.contains("Manchester United"), all);
            assertFalse(all.contains("umpire"), all);
            assertFalse(all.contains(LanguageModLoader.getValue("official_umpire_own")), "no club man: " + all);
            // the result screen builds its facts rows with the same label function
            assertEquals("Second linesman", OfficialsCard.umpireLabel(away, crew, 2));
        } finally {
            stage.dispose();
        }
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        return stage;
    }

    /** the game's content panel: the stage less the navigation and the gaps */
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

    private static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append(' ');
        }
        return sb.toString();
    }

    private static List<Actor> named(Group root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor c : ((Group) actor).getChildren()) {
                collect(c, type, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 lo = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 hi = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { lo.x, lo.y, hi.x, hi.y };
    }
}

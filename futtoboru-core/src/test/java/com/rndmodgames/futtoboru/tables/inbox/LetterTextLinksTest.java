package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.junit.jupiter.api.Tag;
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
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.ResultsDigest;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * LINK-ALL-01: the names a letter builder marks in its text (LetterTokens) become the plain text plus spans, the spans
 * resolve to the right entities, the message view draws them as EntityLinks that open the right page, and a letter
 * without spans (an old save) is plain text. Headless layout at 1280x720 and 960x540.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class LetterTextLinksTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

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

        @Override
        public void league(League l) {
            opened.add(l);
        }

        @Override
        public void cup(Competition c) {
            opened.add(c);
        }
    }

    private Message marked() {
        Message m = new Message();
        m.setTitle("Letter");
        String text = "Dear Sir,\nWe hear that " + LetterTokens.club(rival) + " want " + LetterTokens.player(man, "Ross")
                + " and will pay a good fee, which the committee of " + LetterTokens.club(mine) + " should weigh with care before the "
                + "end of the week, as they have asked for an answer, and not made the bid again.";
        LetterTokens.set(m, text);
        return m;
    }

    @Test
    void tokensBecomePlainTextAndSpansThatResolveToTheRightEntities() {
        Message m = marked();
        assertFalse(m.getPlainTextMessage().contains("\u0001"), "no marker is left in the text");
        assertTrue(m.getPlainTextMessage().startsWith("Dear Sir,\nWe hear that Aston Villa want Ross and"));
        List<LetterTokens.Span> spans = LetterTokens.resolve(world.game, m);
        assertEquals(3, spans.size());
        assertEquals("Aston Villa", m.getPlainTextMessage().substring(spans.get(0).start(), spans.get(0).end()));
        assertSame(rival, spans.get(0).target().club());
        assertEquals("Ross", m.getPlainTextMessage().substring(spans.get(1).start(), spans.get(1).end()));
        assertSame(man, spans.get(1).target().player());
        assertSame(mine, spans.get(2).target().club());
        assertEquals(mine.getName(), m.getPlainTextMessage().substring(spans.get(2).start(), spans.get(2).end()));
    }

    @Test
    void anEntityWithoutAnIdStaysPlainAndAppendKeepsEarlierSpans() {
        Message m = new Message();
        LetterTokens.set(m, "From " + LetterTokens.club(null, "Nowhere") + " and " + LetterTokens.club(rival));
        assertEquals("From Nowhere and Aston Villa", m.getPlainTextMessage());
        assertEquals(1, m.getTextLinks().size());
        LetterTokens.append(m, "\n" + LetterTokens.club(mine));
        List<LetterTokens.Span> spans = LetterTokens.resolve(world.game, m);
        assertEquals(2, spans.size());
        assertSame(rival, spans.get(0).target().club());
        assertSame(mine, spans.get(1).target().club());
        assertEquals(mine.getName(), m.getPlainTextMessage().substring(spans.get(1).start(), spans.get(1).end()));
        assertEquals("Aston Villa", LetterTokens.strip(LetterTokens.club(rival)));
    }

    @Test
    void aSpanThatNoLongerResolvesStaysPlain() {
        Message m = new Message();
        m.setPlainTextMessage("Aston Villa");
        m.setTextLinks(List.of("0:11:C:99999999", "x:y:C:1", "0:99:C:" + rival.getId(), "garbage"));
        assertTrue(LetterTokens.resolve(world.game, m).isEmpty());
        assertTrue(LetterTokens.resolve(world.game, new Message()).isEmpty());
    }

    @Test
    void theRecruitmentBuilderTakesTokensFromItsCaller() {
        Message m = Signings.postAbout(world.game, mine, LocalDateTime.of(1888, 11, 3, 9, 0), "POACH_APPROACH", "Offer",
                LetterTokens.club(rival) + " offer a sum for " + LetterTokens.player(man, "Ross") + ".", man, rival);
        assertEquals("Aston Villa offer a sum for Ross.", m.getPlainTextMessage());
        List<LetterTokens.Span> spans = LetterTokens.resolve(world.game, m);
        assertSame(rival, spans.get(0).target().club());
        assertSame(man, spans.get(1).target().player());
    }

    @Test
    void theResultsDigestLinesNameTheirClubsAndLeagueAsLinksAndKeepEarlierLines() {
        Match match = new Match();
        match.setHomeGoals(3);
        match.setAwayGoals(1);
        League league = world.league;
        league.setId(world.game.getIdAllocator().nextId());
        Competition comp = new Competition();
        comp.setId(world.game.getIdAllocator().nextId());
        comp.setName(league.getName() != null ? league.getName() : "The League");
        comp.setDataId(league.getDataId());
        world.game.getAllLeagues().add(comp);
        match.setCompetitionId(comp.getId());
        Message digest = new Message();
        digest.setPlainTextMessage("Results.");
        LetterTokens.append(digest, "\n" + ResultsDigest.markedLine(world.game, match, mine, rival));
        LetterTokens.append(digest, "\n" + ResultsDigest.markedLine(world.game, match, rival, mine));
        assertTrue(digest.getPlainTextMessage().contains(mine.getName() + " 3"), digest.getPlainTextMessage());
        List<LetterTokens.Span> spans = LetterTokens.resolve(world.game, digest);
        int clubs = 0;
        for (LetterTokens.Span s : spans) {
            if (s.target().club() != null) {
                clubs++;
                assertEquals(s.target().club().getName(), digest.getPlainTextMessage().substring(s.start(), s.end()));
            }
        }
        assertEquals(4, clubs, "two clubs on each of the two lines");
    }

    @Test
    void theViewDrawsMarkedNamesAsLinksThatOpenTheirPagesAtBothSizes() {
        Message m = marked();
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
                    if (a instanceof EntityLink && MessageView.TEXT_LINK.equals(a.getName())) {
                        links.add((EntityLink) a);
                    }
                }
                assertEquals(3, links.size(), where);
                for (EntityLink l : links) {
                    l.activate();
                }
                assertSame(rival, seen.opened.get(0), where);
                assertSame(man, seen.opened.get(1), where);
                assertSame(mine, seen.opened.get(2), where);
                float[] p = bounds(panel);
                float lowest = Float.MAX_VALUE;
                for (Actor a : all(paper)) {
                    if (!a.isVisible() || a.getWidth() <= 0) {
                        continue;
                    }
                    float[] b = bounds(a);
                    lowest = Math.min(lowest, b[1]);
                    assertTrue(b[0] >= p[0] - EPS && b[2] <= p[2] + EPS, where + ": " + a + " spans " + b[0] + ".."
                            + b[2] + " outside " + p[0] + ".." + p[2]);
                }
                assertTrue(paper.getHeight() > 100, where + ": the paragraph has a real height");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aLetterWithoutSpansIsPlainTextAndTelegramAndCircularStillDraw() {
        Message plain = new Message();
        plain.setTitle("Old");
        plain.setPlainTextMessage("Aston Villa want Ross.");
        Seen seen = new Seen();
        for (InboxData.Kind kind : InboxData.Kind.values()) {
            Table paper = MessageView.of(plain, kind, "", seen, world.game);
            for (Actor a : all(paper)) {
                assertFalse(a instanceof EntityLink && MessageView.TEXT_LINK.equals(a.getName()), "no span, no link");
            }
            Table rich = MessageView.of(marked(), kind, "", seen, world.game);
            int n = 0;
            for (Actor a : all(rich)) {
                if (a instanceof EntityLink && MessageView.TEXT_LINK.equals(a.getName())) {
                    n++;
                }
            }
            assertEquals(3, n, kind.name());
        }
        Table noMenu = MessageView.of(marked(), InboxData.Kind.LETTER, "", null, null);
        for (Actor a : all(noMenu)) {
            assertFalse(a instanceof EntityLink, "no menu: plain text");
        }
    }

    @Test
    void theSpansSurviveASaveAndAnOldSaveWithoutThemLoadsAsPlainText() {
        Message m = marked();
        world.game.getAllMessages().add(m);
        Message old = new Message();
        old.setId(world.game.nextLetterId());
        old.setTitle("Old");
        old.setPlainTextMessage("Aston Villa want Ross.");
        world.game.getAllMessages().add(old);
        m.setId(world.game.nextLetterId());
        String text = SaveCodec.encode(world.game, "LINK-ALL-01", LocalDateTime.of(2026, 12, 10, 12, 0));
        JsonValue root = new JsonReader().parse(text);
        assertTrue(text.contains("textLinks"));
        LoadResult back = SaveCodec.decode(root.toJson(OutputType.json));
        SaveCodec.rebind(world.game);
        assertTrue(back.isLoaded(), back.toString());
        Message loaded = null;
        Message loadedOld = null;
        for (Message x : back.getGame().getAllMessages()) {
            if ("Letter".equals(x.getTitle())) {
                loaded = x;
            } else if ("Old".equals(x.getTitle())) {
                loadedOld = x;
            }
        }
        assertEquals(m.getTextLinks(), loaded.getTextLinks());
        assertEquals(3, LetterTokens.resolve(back.getGame(), loaded).size());
        assertNull(loadedOld.getTextLinks());
        assertTrue(LetterTokens.resolve(back.getGame(), loadedOld).isEmpty());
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

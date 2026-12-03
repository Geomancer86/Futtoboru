package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * STANDS-01: the view-side stands descriptor loads and refuses unknown grounds, kinds and shares that do not add up;
 * the gate goes into each section by its share (covered first on a wet day); the crowd seats each structure's share;
 * a ground without an entry keeps the generic crowd; the same seed draws the same crowd and the same picture.
 */
class GroundStandsTest {

    static final String[] LEAGUE_1888 = { "deepdale", "wellington-road", "dudley-road", "leamington-road",
            "pikes-lane", "stoney-lane", "thorneyholme-road", "anfield", "turf-moor", "racecourse-ground",
            "trent-bridge", "victoria-ground" };

    private static String ground(String id, String body) {
        return "{\"schemaVersion\":1,\"grounds\":{\"" + id + "\":" + body + "}}";
    }

    private static final String SIMPLE = "{\"status\":\"placeholder\","
            + "\"far\":{\"open\":\"ropes\",\"openShare\":0.2,\"structures\":[{\"kind\":\"grandstand\",\"at\":0,\"length\":40,\"share\":0.2}]},"
            + "\"near\":{\"open\":\"ropes\",\"openShare\":0.2},"
            + "\"left\":{\"open\":\"bank\",\"openShare\":0.2},\"right\":{\"open\":\"bank\",\"openShare\":0.2}}";

    // ---- the descriptor ---------------------------------------------------------------------------------------------

    @Test
    void shippedDescriptorLoadsWithEveryLeagueGround() {
        GroundStands stands = GroundStands.load();
        for (String id : LEAGUE_1888) {
            GroundStands.Layout l = stands.layout(id);
            assertNotNull(l, id + " has stands");
            double total = 0;
            for (GroundStands.Section s : l.sections()) {
                total += s.share;
            }
            assertEquals(1, total, GroundStands.SHARE_TOLERANCE, id + " shares");
        }
        assertTrue(stands.layout("anfield").structures(GroundStands.Side.FAR).get(0).covered, "Oakfield Road stand");
        assertTrue(stands.layout("trent-bridge").hasPavilion(), "the 1886 pavilion");
        assertTrue(stands.layout("pikes-lane").structures(GroundStands.Side.FAR).isEmpty(), "Pikes Lane: banks only");
        assertNull(stands.layout("no-such-ground"), "no entry: the generic crowd");
        assertNull(stands.layout(null));
    }

    @Test
    void unknownGroundKindSideOrBadSharesFailTheLoad() {
        Set<String> known = Set.of("deepdale");
        assertNotNull(GroundStands.parse(ground("deepdale", SIMPLE), known).layout("deepdale"));
        assertThrows(IllegalArgumentException.class, () -> GroundStands.parse(ground("atlantis", SIMPLE), known),
                "an id the game does not know");
        assertThrows(IllegalArgumentException.class,
                () -> GroundStands.parse(ground("deepdale", SIMPLE.replace("grandstand", "skybox")), known));
        assertThrows(IllegalArgumentException.class,
                () -> GroundStands.parse(ground("deepdale", SIMPLE.replace("\"right\"", "\"middle\"")), known));
        assertThrows(IllegalArgumentException.class,
                () -> GroundStands.parse(ground("deepdale", SIMPLE.replace("\"openShare\":0.2}}", "\"openShare\":0.5}}")),
                        known), "shares add up to 1.3");
        assertThrows(IllegalArgumentException.class, () -> GroundStands.parse(ground("deepdale",
                SIMPLE.replace("\"status\":\"placeholder\"", "\"status\":\"sourced\"")), known), "sourced needs a source");
        assertThrows(IllegalArgumentException.class, () -> GroundStands.parse(ground("deepdale", SIMPLE.replace(
                "\"share\":0.2}]", "\"share\":0.1},{\"kind\":\"pavilion\",\"at\":0.1,\"length\":20,\"share\":0.1}]")),
                known), "overlapping structures");
        assertThrows(IllegalArgumentException.class, () -> GroundStands.parse("{\"schemaVersion\":1,\"grounds\":{},\"x\":1}",
                known));
    }

    @Test
    void shippedIdsAreAllCoreGrounds() {
        // the load itself checks this; a direct read keeps the message clear if grounds.json renames one
        GroundStands stands = GroundStands.load();
        assertTrue(stands.groundIds().size() >= LEAGUE_1888.length);
    }

    // ---- who stands where -------------------------------------------------------------------------------------------

    @Test
    void theGateGoesIntoEachSectionByItsShare() {
        GroundStands.Layout anfield = GroundStands.load().layout("anfield");
        int cap = 20000;
        double[] full = GroundStands.fills(anfield, cap, cap, false);
        for (double f : full) {
            assertEquals(1, f, 1e-9, "a full ground fills every section");
        }
        double[] over = GroundStands.people(anfield, 30000, cap, false);
        for (GroundStands.Section s : anfield.sections()) {
            assertEquals(s.share * cap, over[s.index], 1e-6, "never more than a section's share of the capacity");
        }
        for (int gate : new int[] { 1500, 6000, 12000 }) {
            double[] people = GroundStands.people(anfield, gate, cap, false);
            double sum = 0;
            for (GroundStands.Section s : anfield.sections()) {
                assertTrue(people[s.index] <= s.share * cap + 1e-6, "section " + s.index + " over its places");
                sum += people[s.index];
            }
            assertEquals(gate, sum, 1e-6, "everyone who paid is somewhere");
        }
        assertArrayEquals(new double[anfield.sections().size()], GroundStands.fills(anfield, 0, cap, false), 1e-12,
                "an empty ground");
    }

    @Test
    void coveredPlacesFillFirstOnAWetDay() {
        GroundStands.Layout anfield = GroundStands.load().layout("anfield");
        int cap = 20000;
        double coveredPlaces = 0;
        for (GroundStands.Section s : anfield.sections()) {
            coveredPlaces += s.covered ? s.share * cap : 0;
        }
        int gate = (int) (coveredPlaces * 0.8);
        double[] wet = GroundStands.people(anfield, gate, cap, true);
        double[] dry = GroundStands.people(anfield, gate, cap, false);
        double wetOpen = 0;
        double dryOpen = 0;
        for (GroundStands.Section s : anfield.sections()) {
            if (!s.covered) {
                wetOpen += wet[s.index];
                dryOpen += dry[s.index];
            }
        }
        assertEquals(0, wetOpen, 1e-6, "rain: nobody stands in the open while there is room under a roof");
        assertTrue(dryOpen > 0, "a dry day: the banks fill too");
        double[] rainFull = GroundStands.fills(anfield, (int) coveredPlaces + 2000, cap, true);
        for (GroundStands.Section s : anfield.sections()) {
            if (s.covered) {
                assertEquals(1, rainFull[s.index], 1e-9, "covered places full before the open ones take people");
            }
        }
    }

    // ---- the crowd ---------------------------------------------------------------------------------------------------

    static MatchWorld world(Surface surface, double wetness) {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(surface, wetness),
                RandomSource.seeded(1888L).fork("match:view"));
        MatchSystems.installSimulation(w);
        for (int i = 0; i < 22; i++) {
            w.spawn(i < 11 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
        }
        w.spawn(SpawnRole.BALL).add(BallComponent.atRest(0, 0, w.params().ballDryMassKg));
        return w;
    }

    static MatchViewer viewer(MatchWorld w, Batch batch, String ground, int gate, int capacity) {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        frame.setBatch(batch);
        frame.setCrowdSize(gate);
        frame.setCrowdCapacity(capacity);
        frame.setCrowdSeed(42);
        frame.setStands(ground == null ? null : GroundStands.load().layout(ground));
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L),
                new StandInPlayers(w, frame.pitch().halfLength(), frame.pitch().halfWidth()));
        v.view().viewCamera().resize(1280, 720);
        return v;
    }

    @Test
    void theCrowdSeatsEachStructuresShare() {
        MatchWorld w = world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = viewer(w, null, "deepdale", 10000, 10000);
        v.frame(1.0 / 60);
        CrowdPass far = w.engine().getSystem(CrowdPass.class);
        CrowdPass near = w.engine().getSystem(CrowdPass.Near.class);
        GroundStands.Layout deepdale = v.view().stands();
        int[] bySection = new int[deepdale.sections().size()];
        for (CrowdPass p : new CrowdPass[] { far, near }) {
            for (int i = 0; i < p.figures(); i++) {
                assertTrue(p.section(i) >= 0, "every figure belongs to a section");
                GroundStands.Section s = deepdale.sections().get(p.section(i));
                assertEquals(s.side.crowdStand(), p.stand(i), "the moments see the right stand");
                bySection[p.section(i)]++;
            }
        }
        for (GroundStands.Section s : deepdale.sections()) {
            assertTrue(bySection[s.index] > 0, "a full ground: section " + s.kind + " " + s.side + " is full");
        }
        GroundStands.Section grand = deepdale.structures(GroundStands.Side.FAR).get(0);
        int rows = grand.maxRows();
        int places = (int) Math.ceil((grand.to(v.view().pitch()) - grand.from(v.view().pitch())) / CrowdPass.PLACE_M);
        assertTrue(bySection[grand.index] > 0.8 * rows * places, "the grandstand is full: " + bySection[grand.index]);

        // a thin wet gate at Anfield: only the covered stands have people
        MatchWorld wet = world(Surface.WET, 0.6);
        MatchViewer rainy = viewer(wet, null, "anfield", 3000, 20000);
        rainy.frame(1.0 / 60);
        CrowdPass rainFar = wet.engine().getSystem(CrowdPass.class);
        assertTrue(rainFar.builtWet());
        GroundStands.Layout anfield = rainy.view().stands();
        assertTrue(rainFar.figures() > 0);
        for (int i = 0; i < rainFar.figures(); i++) {
            assertTrue(anfield.sections().get(rainFar.section(i)).covered, "rain: under the roofs");
        }
    }

    @Test
    void aGroundWithoutStandsKeepsTheGenericCrowd() {
        MatchWorld w = world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = viewer(w, null, null, 9000, 10000);
        v.frame(1.0 / 60);
        CrowdPass far = w.engine().getSystem(CrowdPass.class);
        float[] before = positions(far);
        assertEquals(0, far.sectionFills().length);
        assertEquals(-1, far.section(0), "generic crowd: no sections");
        assertEquals(0, w.engine().getSystem(StandsPass.class).pieces(), "no structures drawn");

        v.view().setStands(GroundStands.load().layout("anfield"));
        v.frame(1.0 / 60);
        assertNotEquals(far.figures(), before.length / 2, "Anfield's stands seat a different crowd");
        assertTrue(w.engine().getSystem(StandsPass.class).pieces() > 0);

        v.view().setStands(GroundStands.load().layout("no-such-ground"));
        v.frame(1.0 / 60);
        assertArrayEquals(before, positions(far), "back to the generic crowd, place for place");
    }

    @Test
    void sameSeedSameCrowdAndDeepdaleIsNotAnfield() {
        float[] a = crowd("deepdale");
        float[] b = crowd("deepdale");
        assertArrayEquals(a, b, "same ground, same seed: the same crowd");
        assertFalse(java.util.Arrays.equals(a, crowd("anfield")), "Deepdale does not look like Anfield");
    }

    private static float[] crowd(String ground) {
        MatchWorld w = world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = viewer(w, null, ground, 8000, 10000);
        v.frame(1.0 / 60);
        return positions(w.engine().getSystem(CrowdPass.class));
    }

    private static float[] positions(CrowdPass p) {
        float[] out = new float[p.figures() * 2];
        for (int i = 0; i < p.figures(); i++) {
            out[2 * i] = p.figureX(i);
            out[2 * i + 1] = p.figureY(i);
        }
        return out;
    }

    // ---- the picture (headless A/A) ------------------------------------------------------------------------------------

    /** A batch that folds every draw call's arguments into a hash (SpriteBatch needs a real GL). */
    static final class HashBatch {
        long hash = 17;
        int draws;
        final Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("draw") || method.getName().equals("setColor")) {
                        draws += method.getName().equals("draw") ? 1 : 0;
                        hash = hash * 31 + method.getName().hashCode();
                        if (args != null) {
                            for (Object o : args) {
                                if (o instanceof Number n) {
                                    hash = hash * 31 + Float.floatToIntBits(n.floatValue());
                                }
                            }
                        }
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == float.class) {
                        return 0f;
                    }
                    if (type == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private static long render(String ground, int[] standDraws) {
        MatchWorld w = world(Surface.DRY, PitchConditions.DRY);
        HashBatch hb = new HashBatch();
        MatchViewer v = viewer(w, hb.batch, ground, 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        for (int i = 0; i < 30; i++) {
            v.frame(1.0 / 60);
        }
        standDraws[0] = w.engine().getSystem(StandsPass.class).draws()
                + w.engine().getSystem(StandsPass.Front.class).draws();
        v.dispose();
        return hb.hash;
    }

    @Test
    void headlessRenderIsTheSameTwiceAndDrawsTheStands() {
        NoGl.install();
        try {
            int[] n = new int[1];
            long a = render("anfield", n);
            assertTrue(n[0] > 50, "Anfield's roofs, walls and posts drawn: " + n[0]);
            long b = render("anfield", n);
            assertEquals(a, b, "A/A: the same match draws the same picture");
            assertNotEquals(a, render("deepdale", n), "Deepdale draws a different ground");
            render(null, n);
            assertEquals(0, n[0], "no entry: no structures");
        } finally {
            NoGl.uninstall();
        }
    }
}
